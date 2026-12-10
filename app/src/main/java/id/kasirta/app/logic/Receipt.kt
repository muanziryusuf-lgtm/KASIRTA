package id.kasirta.app.logic

import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.PayStatus
import id.kasirta.app.data.Payment
import id.kasirta.app.data.Txn
import id.kasirta.app.data.TxnItem
import id.kasirta.app.data.TxnStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StoreInfo(val name: String, val address: String, val wa: String, val footer: String)

enum class Align { LEFT, CENTER }

data class RLine(val text: String, val align: Align = Align.LEFT, val bold: Boolean = false, val big: Boolean = false)

/** Menyusun struk sebagai baris teks lebar tetap, dipakai untuk printer thermal dan WhatsApp. */
object ReceiptFormatter {
    private val dateFmt = SimpleDateFormat("dd/MM/yy HH:mm", Locale("id", "ID"))

    fun build(
        store: StoreInfo,
        txn: Txn,
        items: List<TxnItem>,
        payments: List<Payment>,
        cols: Int,
        copy: Boolean,
    ): List<RLine> {
        val out = mutableListOf<RLine>()
        val sep = "-".repeat(cols)
        out += RLine(store.name, Align.CENTER, bold = true, big = true)
        if (store.address.isNotBlank()) wrap(store.address, cols).forEach { out += RLine(it, Align.CENTER) }
        if (store.wa.isNotBlank()) out += RLine("WA ${store.wa}", Align.CENTER)
        when {
            txn.status == TxnStatus.VOID -> out += RLine("*** DIBATALKAN ***", Align.CENTER, bold = true)
            copy -> out += RLine("*** SALINAN ***", Align.CENTER, bold = true)
        }
        out += RLine(sep)
        out += RLine(txn.receiptNo)
        out += RLine(lr(dateFmt.format(Date(txn.createdAt)), "Kasir: ${txn.cashierName}", cols))
        out += RLine(sep)
        for (it in items) {
            wrap(it.name, cols).forEach { line -> out += RLine(line) }
            out += RLine(lr("  ${it.qty} x ${Money.plain(it.price)}", Money.plain(it.qty * it.price - it.discount), cols))
            if (it.discount > 0) out += RLine(lr("  Diskon", "-" + Money.plain(it.discount), cols))
        }
        out += RLine(sep)
        out += RLine(lr("Subtotal", Money.plain(txn.subtotal), cols))
        if (txn.discount > 0) out += RLine(lr("Diskon", "-" + Money.plain(txn.discount), cols))
        out += RLine(lr("TOTAL", Money.rp(txn.total), cols), bold = true)
        for (p in payments) {
            val label = PayMethod.label(p.method) + when (p.status) {
                PayStatus.MENUNGGU -> " (menunggu)"
                PayStatus.DIBATALKAN -> " (batal)"
                PayStatus.GAGAL -> " (gagal)"
                else -> ""
            }
            if (p.method == PayMethod.TUNAI) {
                out += RLine(lr(label, Money.plain(p.received), cols))
                out += RLine(lr("Kembali", Money.plain(p.change), cols))
            } else {
                out += RLine(lr(label, Money.plain(p.amount), cols))
                p.externalRef?.takeIf { it.isNotBlank() }?.let { out += RLine("  Ref: $it") }
            }
        }
        if (txn.status == TxnStatus.VOID) {
            out += RLine(sep)
            out += RLine("Alasan batal: ${txn.voidReason ?: "-"}")
        }
        out += RLine(sep)
        wrap(store.footer, cols).forEach { out += RLine(it, Align.CENTER) }
        return out
    }

    /** Teks polos untuk dikirim lewat WhatsApp. */
    fun plainText(lines: List<RLine>): String = lines.joinToString("\n") { it.text.trimEnd() }

    fun lr(left: String, right: String, cols: Int): String {
        val space = cols - left.length - right.length
        return if (space >= 1) left + " ".repeat(space) + right
        else left.take(maxOf(0, cols - right.length - 1)) + " " + right
    }

    fun wrap(text: String, cols: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var cur = StringBuilder()
        for (w0 in words) {
            var w = w0
            while (w.length > cols) {
                if (cur.isNotEmpty()) { lines += cur.toString(); cur = StringBuilder() }
                lines += w.take(cols); w = w.drop(cols)
            }
            if (cur.isEmpty()) cur.append(w)
            else if (cur.length + 1 + w.length <= cols) cur.append(' ').append(w)
            else { lines += cur.toString(); cur = StringBuilder(w) }
        }
        if (cur.isNotEmpty()) lines += cur.toString()
        return lines
    }
}

/** Rekap tutup shift dalam bentuk baris struk. */
object ShiftReportFormatter {
    private val dateFmt = SimpleDateFormat("dd/MM/yy HH:mm", Locale("id", "ID"))

    fun build(
        store: StoreInfo,
        cashier: String,
        openedAt: Long,
        closedAt: Long,
        s: ShiftSummary,
        counted: Long,
        note: String?,
        cols: Int,
    ): List<RLine> {
        val sep = "-".repeat(cols)
        val lr = { l: String, r: String -> RLine(ReceiptFormatter.lr(l, r, cols)) }
        val out = mutableListOf<RLine>()
        out += RLine(store.name, Align.CENTER, bold = true, big = true)
        out += RLine("REKAP TUTUP SHIFT", Align.CENTER, bold = true)
        out += RLine(sep)
        out += lr("Kasir", cashier)
        out += lr("Buka", dateFmt.format(Date(openedAt)))
        out += lr("Tutup", dateFmt.format(Date(closedAt)))
        out += RLine(sep)
        out += lr("Transaksi", s.txnCount.toString())
        out += lr("Omzet kotor", Money.plain(s.grossSales))
        out += lr("Diskon", Money.plain(s.discounts))
        out += lr("Omzet bersih", Money.plain(s.netSales))
        out += RLine(sep)
        out += RLine("Per metode", bold = true)
        if (s.byMethod.isEmpty()) out += RLine("  (belum ada)")
        s.byMethod.forEach { out += lr("  ${PayMethod.label(it.method)} (${it.count})", Money.plain(it.amount)) }
        if (s.pendingCount > 0) out += lr("  QRIS menunggu (${s.pendingCount})", Money.plain(s.pendingAmount))
        out += RLine(sep)
        out += RLine("Kas tunai", bold = true)
        out += lr("  Modal awal", Money.plain(s.openingCash))
        out += lr("  Penjualan tunai", Money.plain(s.cashSales))
        out += lr("  Kas masuk", Money.plain(s.cashIn))
        out += lr("  Kas keluar", "-" + Money.plain(s.cashOut))
        out += lr("  Seharusnya", Money.plain(s.expectedCash))
        out += lr("  Terhitung", Money.plain(counted))
        out += RLine(ReceiptFormatter.lr("  Selisih", Money.plain(counted - s.expectedCash), cols), bold = true)
        if (!note.isNullOrBlank()) out += RLine("  Catatan: $note")
        out += RLine(sep)
        out += lr("Void", "${s.voidCount} (${Money.plain(s.voidAmount)})")
        return out
    }
}
