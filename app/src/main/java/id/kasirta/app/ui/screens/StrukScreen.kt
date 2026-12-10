package id.kasirta.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.TxnStatus
import id.kasirta.app.logic.Align
import id.kasirta.app.logic.Money
import id.kasirta.app.logic.RLine
import id.kasirta.app.logic.ReceiptFormatter
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.PinDialog
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.ReceiptData
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.SecondaryButton
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.K
import id.kasirta.app.ui.theme.Mono
import id.kasirta.app.ui.theme.Sobekan
import java.net.URLEncoder

val VOID_REASONS = listOf("Salah input", "Pelanggan batal", "Barang rusak", "Lainnya")

@Composable
fun StrukScreen(vm: AppViewModel, txnId: String, fresh: Boolean) {
    val txnFlow = remember(txnId) { vm.observeTxn(txnId) }
    val txn by txnFlow.collectAsState(initial = null)
    var data by remember { mutableStateOf<ReceiptData?>(null) }
    var showVoid by remember { mutableStateOf(false) }
    val shift by vm.openShift.collectAsState()
    val ctx = LocalContext.current

    LaunchedEffect(txn) { data = vm.loadReceipt(txnId) }
    val d = data ?: return
    val lines = vm.receiptLines(d, copy = !fresh)
    val print = rememberPrintAction(vm) { vm.print(lines) }

    Column(Modifier.fillMaxSize()) {
        TopBar(d.txn.receiptNo, onBack = { vm.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (fresh && d.txn.status == TxnStatus.LUNAS) {
                val cash = d.payments.firstOrNull { it.method == PayMethod.TUNAI }
                Text(
                    if (cash != null && cash.change > 0) "Kembalian ${Money.rp(cash.change)}" else "Transaksi lunas",
                    fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = K.HijauTua,
                )
            }
            if (d.txn.status == TxnStatus.MENUNGGU) {
                Alert("QRIS belum diverifikasi. Cocokkan dengan notifikasi bank.", K.KuningMuda, K.KuningTua)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Sudah diterima", { vm.resolvePending(txnId, true, null) }, Modifier.weight(1f), height = 48)
                    SecondaryButton("Gagal", { vm.resolvePending(txnId, false, null) }, Modifier.weight(1f))
                }
            }
            ReceiptPaper(lines)
        }
        Column(
            Modifier.fillMaxWidth().background(K.Putih).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cetak", print, Modifier.weight(1f))
                SecondaryButton("WhatsApp", { shareWhatsApp(ctx, ReceiptFormatter.plainText(lines)) }, Modifier.weight(1f))
                val canVoid = shift?.id == d.txn.shiftId && (d.txn.status == TxnStatus.LUNAS || d.txn.status == TxnStatus.MENUNGGU)
                if (canVoid) SecondaryButton("Void", { showVoid = true }, Modifier.weight(1f))
            }
            if (fresh) PrimaryButton("Transaksi baru", { vm.goRoot(Screen.Kasir) }, Modifier.fillMaxWidth())
        }
    }

    if (showVoid) {
        PinDialog(
            title = "Batalkan ${d.txn.receiptNo}?",
            message = "Stok dikembalikan dan ${Money.rp(d.txn.total)} keluar dari hitungan laci. Butuh PIN supervisor atau pemilik.",
            reasons = VOID_REASONS,
            onDismiss = { showVoid = false },
        ) { pin, reason -> vm.voidTxn(txnId, pin, reason) { showVoid = false } }
    }
}

@Composable
fun ReceiptPaper(lines: List<RLine>) {
    Column(Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
        Sobekan(K.Putih, pointingDown = false)
        Column(Modifier.fillMaxWidth().background(K.Putih).padding(horizontal = 14.dp, vertical = 8.dp)) {
            lines.forEach { l ->
                Text(
                    l.text, style = Mono,
                    fontWeight = if (l.bold) FontWeight.Bold else FontWeight.Normal,
                    fontSize = if (l.big) 16.sp else 12.sp,
                    textAlign = if (l.align == Align.CENTER) TextAlign.Center else TextAlign.Start,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Sobekan(K.Putih)
    }
}

/** Minta izin Bluetooth (Android 12+) sebelum mencetak. */
@Composable
fun rememberPrintAction(vm: AppViewModel, action: () -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) action() else vm.toast = "Izin Bluetooth dibutuhkan untuk mencetak"
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        else action()
    }
}

fun shareWhatsApp(ctx: Context, text: String, phone: String? = null) {
    val number = phone?.filter { it.isDigit() }?.let { if (it.startsWith("0")) "62" + it.drop(1) else it }.orEmpty()
    val url = "https://wa.me/$number?text=" + URLEncoder.encode(text, "UTF-8")
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
            ctx.startActivity(Intent.createChooser(send, "Kirim struk"))
        }
}
