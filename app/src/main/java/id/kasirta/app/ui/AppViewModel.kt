package id.kasirta.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kasirta.app.data.AppDb
import id.kasirta.app.data.AuditLog
import id.kasirta.app.data.CashMovement
import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.PayStatus
import id.kasirta.app.data.Payment
import id.kasirta.app.data.Prefs
import id.kasirta.app.data.Product
import id.kasirta.app.data.Shift
import id.kasirta.app.data.Txn
import id.kasirta.app.data.TxnItem
import id.kasirta.app.data.TxnStatus
import id.kasirta.app.logic.Money
import id.kasirta.app.logic.RLine
import id.kasirta.app.logic.ReceiptFormatter
import id.kasirta.app.logic.ShiftReportFormatter
import id.kasirta.app.logic.ShiftSummary
import id.kasirta.app.logic.StoreInfo
import id.kasirta.app.print.BluetoothPrinter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class CartLine(val key: String, val productId: String?, val name: String, val price: Long, val qty: Int) {
    val subtotal: Long get() = price * qty
}

data class ReceiptData(val txn: Txn, val items: List<TxnItem>, val payments: List<Payment>)

sealed interface Screen {
    data object Laci : Screen
    data object Kasir : Screen
    data object Bayar : Screen
    data class Struk(val txnId: String, val fresh: Boolean) : Screen
    data object Riwayat : Screen
    data object TutupShift : Screen
    data object Produk : Screen
    data object Setelan : Screen
    data object Verifikasi : Screen
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    val prefs = Prefs(app)
    val printer = BluetoothPrinter(app)

    // ---------- Navigasi sederhana ----------
    val stack = mutableStateListOf<Screen>(Screen.Laci)
    val current: Screen get() = stack.last()
    fun go(s: Screen) { stack.add(s) }
    fun goRoot(s: Screen) { stack.clear(); stack.add(Screen.Laci); if (s != Screen.Laci) stack.add(s) }
    fun back(): Boolean = if (stack.size > 1) { stack.removeAt(stack.lastIndex); true } else false

    /** Pesan singkat untuk snackbar. */
    var toast by mutableStateOf<String?>(null)

    /** Dinaikkan setiap pengaturan berubah supaya UI membaca ulang Prefs. */
    var settingsVersion by mutableLongStateOf(0L)
        private set
    fun settingsChanged() { settingsVersion++ }

    // ---------- Data ----------
    val products: StateFlow<List<Product>> = dao.observeProducts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val openShift: StateFlow<Shift?> = dao.observeOpenShift()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val shiftTxns: StateFlow<List<Txn>> = openShift.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else dao.observeTxnsForShift(s.id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val summary: StateFlow<ShiftSummary?> = openShift.flatMapLatest { s ->
        if (s == null) flowOf(null)
        else combine(
            dao.observeTxnsForShift(s.id),
            dao.observePaymentRows(s.id),
            dao.observeCashMovements(s.id),
        ) { t, p, m -> ShiftSummary.compute(s.openingCash, t, p, m) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val cashMoves: StateFlow<List<CashMovement>> = openShift.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else dao.observeCashMovements(s.id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pending: StateFlow<List<Txn>> = dao.observePendingTxns()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recent: StateFlow<List<Txn>> = dao.observeTxnsSince(startOfDay(System.currentTimeMillis() - 6L * 86_400_000))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayNet: StateFlow<Long> = dao.observeTxnsSince(startOfDay(System.currentTimeMillis()))
        .map { l -> l.filter { it.status == TxnStatus.LUNAS }.sumOf { it.total } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    init {
        viewModelScope.launch {
            if (dao.productCount() == 0) seedProducts()
        }
    }

    private suspend fun seedProducts() {
        listOf(
            "Es teh manis" to 5_000L, "Kopi susu" to 8_000L, "Nasi goreng" to 15_000L,
            "Mie goreng" to 13_000L, "Air mineral 600 ml" to 4_000L, "Gorengan" to 1_500L,
        ).forEach { (n, p) ->
            dao.upsertProduct(Product(id = uuid(), name = n, price = p, stock = 50))
        }
    }

    // ---------- Shift ----------
    fun openShift(cashier: String, openingCash: Long) = viewModelScope.launch {
        prefs.lastCashier = cashier
        dao.insertShift(
            Shift(
                id = uuid(), cashierName = cashier.trim(), deviceId = prefs.deviceId,
                openedAt = System.currentTimeMillis(), openingCash = openingCash,
            )
        )
        dao.insertAudit(AuditLog(actor = cashier, action = "buka_shift", objectId = null, detail = "Modal ${Money.rp(openingCash)}"))
        toast = "Shift dibuka. Selamat bekerja, $cashier!"
    }

    fun addCashMovement(kind: String, amount: Long, note: String) = viewModelScope.launch {
        val s = openShift.value ?: return@launch
        dao.insertCashMovement(
            CashMovement(id = uuid(), shiftId = s.id, kind = kind, amount = amount, note = note.trim(), createdAt = System.currentTimeMillis())
        )
        dao.insertAudit(AuditLog(actor = s.cashierName, action = "kas_$kind", objectId = s.id, detail = "${Money.rp(amount)} · $note"))
        toast = "Kas $kind ${Money.rp(amount)} dicatat"
    }

    /** Selisih di atas ambang ini butuh PIN pemilik. */
    val differenceThreshold = 10_000L

    fun closeShift(counted: Long, note: String, ownerPin: String?, onDone: (List<RLine>) -> Unit) = viewModelScope.launch {
        val s = openShift.value ?: return@launch
        val sum = summary.value ?: return@launch
        val diff = counted - sum.expectedCash
        val needsOwner = kotlin.math.abs(diff) > differenceThreshold
        if (needsOwner && ownerPin != prefs.ownerPin) { toast = "PIN pemilik salah"; return@launch }
        if (diff != 0L && note.isBlank()) { toast = "Isi alasan selisih dulu"; return@launch }
        val now = System.currentTimeMillis()
        dao.updateShift(
            s.copy(
                closedAt = now, countedCash = counted, expectedCash = sum.expectedCash, difference = diff,
                note = note.ifBlank { null }, approvedBy = if (needsOwner) "pemilik" else null,
            )
        )
        dao.insertAudit(
            AuditLog(
                actor = s.cashierName, action = "tutup_shift", objectId = s.id,
                detail = "Seharusnya ${Money.rp(sum.expectedCash)}, terhitung ${Money.rp(counted)}, selisih ${Money.rp(diff)}",
                approvedBy = if (needsOwner) "pemilik" else null,
            )
        )
        val lines = ShiftReportFormatter.build(store(), s.cashierName, s.openedAt, now, sum, counted, note, cols())
        onDone(lines)
    }

    // ---------- Keranjang ----------
    val cart = mutableStateListOf<CartLine>()
    var cartDiscount by mutableLongStateOf(0L)
    val cartSubtotal: Long get() = cart.sumOf { it.subtotal }
    val cartTotal: Long get() = maxOf(0L, cartSubtotal - cartDiscount)
    val cartCount: Int get() = cart.sumOf { it.qty }

    fun addToCart(p: Product) {
        val i = cart.indexOfFirst { it.productId == p.id }
        if (i >= 0) cart[i] = cart[i].copy(qty = cart[i].qty + 1)
        else cart.add(CartLine(key = p.id, productId = p.id, name = p.name, price = p.price, qty = 1))
    }

    fun addManual(name: String, price: Long) {
        cart.add(CartLine(key = uuid(), productId = null, name = name.ifBlank { "Item manual" }, price = price, qty = 1))
    }

    fun changeQty(key: String, delta: Int) {
        val i = cart.indexOfFirst { it.key == key }
        if (i < 0) return
        val q = cart[i].qty + delta
        if (q <= 0) cart.removeAt(i) else cart[i] = cart[i].copy(qty = q)
    }

    fun clearCart() { cart.clear(); cartDiscount = 0 }

    suspend fun findByBarcode(code: String): Product? = dao.productByBarcode(code.trim())

    // ---------- Bayar ----------
    /**
     * Simpan transaksi. Tunai dan QRIS yang sudah dikonfirmasi langsung lunas;
     * QRIS "cek nanti" disimpan sebagai menunggu verifikasi.
     */
    fun checkout(method: String, cashReceived: Long, ref: String?, qrisConfirmed: Boolean, onSaved: (String) -> Unit) =
        viewModelScope.launch {
            val s = openShift.value ?: run { toast = "Buka shift dulu"; return@launch }
            if (cart.isEmpty()) return@launch
            val total = cartTotal
            val now = System.currentTimeMillis()
            val txnId = uuid()
            val isCash = method == PayMethod.TUNAI
            if (isCash && cashReceived < total) { toast = "Uang diterima kurang dari total"; return@launch }
            val paid = isCash || qrisConfirmed
            val txn = Txn(
                id = txnId, receiptNo = prefs.nextReceiptNo(now), shiftId = s.id, cashierName = s.cashierName,
                subtotal = cartSubtotal, discount = minOf(cartDiscount, cartSubtotal), total = total,
                status = if (paid) TxnStatus.LUNAS else TxnStatus.MENUNGGU, createdAt = now,
            )
            val items = cart.map {
                TxnItem(transactionId = txnId, productId = it.productId, name = it.name, qty = it.qty, price = it.price)
            }
            val payment = Payment(
                id = uuid(), transactionId = txnId, method = method, amount = total,
                received = if (isCash) cashReceived else total,
                change = if (isCash) Money.change(cashReceived, total) else 0,
                status = if (paid) PayStatus.LUNAS else PayStatus.MENUNGGU,
                externalRef = ref?.trim()?.ifBlank { null }, paidAt = now,
            )
            dao.saveSale(txn, items, payment)
            clearCart()
            onSaved(txnId)
        }

    /** Verifikasi QRIS statis yang tadi dicatat "menunggu". */
    fun resolvePending(txnId: String, received: Boolean, ref: String?) = viewModelScope.launch {
        val t = dao.txn(txnId) ?: return@launch
        val ps = dao.payments(txnId)
        val actor = openShift.value?.cashierName ?: t.cashierName
        if (received) {
            ps.forEach { dao.updatePayment(it.copy(status = PayStatus.LUNAS, externalRef = ref?.ifBlank { null } ?: it.externalRef)) }
            dao.updateTxn(t.copy(status = TxnStatus.LUNAS))
            dao.insertAudit(AuditLog(actor = actor, action = "qris_diterima", objectId = txnId, detail = "${t.receiptNo} ${Money.rp(t.total)}"))
            toast = "${t.receiptNo} lunas"
        } else {
            ps.forEach { dao.updatePayment(it.copy(status = PayStatus.GAGAL)) }
            dao.updateTxn(t.copy(status = TxnStatus.GAGAL))
            dao.items(txnId).forEach { it.productId?.let { pid -> dao.adjustStock(pid, it.qty) } }
            dao.insertAudit(AuditLog(actor = actor, action = "qris_gagal", objectId = txnId, detail = "${t.receiptNo} ${Money.rp(t.total)}"))
            toast = "${t.receiptNo} ditandai gagal, stok dikembalikan"
        }
    }

    // ---------- Void ----------
    fun voidTxn(txnId: String, pin: String, reason: String, onDone: () -> Unit) = viewModelScope.launch {
        if (pin != prefs.supervisorPin && pin != prefs.ownerPin) { toast = "PIN salah"; return@launch }
        if (reason.isBlank()) { toast = "Pilih alasan"; return@launch }
        val t = dao.txn(txnId) ?: return@launch
        val s = openShift.value
        if (s == null || s.id != t.shiftId) { toast = "Void hanya untuk transaksi di shift yang sedang buka"; return@launch }
        if (t.status != TxnStatus.LUNAS && t.status != TxnStatus.MENUNGGU) { toast = "Transaksi ini tidak bisa di-void"; return@launch }
        val approver = if (pin == prefs.ownerPin) "pemilik" else "supervisor"
        dao.voidSale(
            t.copy(status = TxnStatus.VOID, voidReason = reason, voidedAt = System.currentTimeMillis(), voidApprovedBy = approver),
            dao.payments(txnId), dao.items(txnId),
            AuditLog(actor = s.cashierName, action = "void", objectId = txnId, detail = "${t.receiptNo} ${Money.rp(t.total)} · $reason", approvedBy = approver),
        )
        toast = "${t.receiptNo} dibatalkan"
        onDone()
    }

    // ---------- Struk ----------
    fun observeTxn(id: String) = dao.observeTxn(id)

    suspend fun loadReceipt(id: String): ReceiptData? {
        val t = dao.txn(id) ?: return null
        return ReceiptData(t, dao.items(id), dao.payments(id))
    }

    fun store() = StoreInfo(prefs.storeName, prefs.storeAddress, prefs.storeWa, prefs.receiptFooter)
    fun cols() = if (prefs.paperWidth >= 80) 48 else 32

    fun receiptLines(d: ReceiptData, copy: Boolean): List<RLine> =
        ReceiptFormatter.build(store(), d.txn, d.items, d.payments, cols(), copy)

    fun print(lines: List<RLine>) = viewModelScope.launch {
        val addr = prefs.printerAddress
        if (addr == null) { toast = "Pilih printer dulu di Setelan"; return@launch }
        toast = "Mencetak…"
        printer.print(addr, lines, cols())
            .onSuccess { toast = "Struk tercetak" }
            .onFailure { toast = "Gagal cetak: ${it.message ?: "printer tidak terhubung"}" }
    }

    // ---------- Produk ----------
    fun saveProduct(id: String?, name: String, price: Long, stock: Int, barcode: String?) = viewModelScope.launch {
        val existing = id?.let { pid -> products.value.firstOrNull { it.id == pid } }
        dao.upsertProduct(
            (existing ?: Product(id = uuid(), name = name, price = price, stock = stock)).copy(
                name = name.trim(), price = price, stock = stock, barcode = barcode?.trim()?.ifBlank { null },
            )
        )
        toast = "Produk disimpan"
    }

    fun deleteProduct(id: String) = viewModelScope.launch {
        dao.deactivateProduct(id)
        toast = "Produk dihapus"
    }

    companion object {
        fun uuid() = UUID.randomUUID().toString()
        fun startOfDay(t: Long): Long = Calendar.getInstance().apply {
            timeInMillis = t
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
