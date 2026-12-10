package id.kasirta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.data.PayMethod
import id.kasirta.app.logic.DENOMINATIONS
import id.kasirta.app.logic.Money
import id.kasirta.app.logic.RLine
import id.kasirta.app.logic.ReceiptFormatter
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.RupiahField
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.SecondaryButton
import id.kasirta.app.ui.SectionTitle
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.Angka
import id.kasirta.app.ui.theme.K

@Composable
fun TutupShiftScreen(vm: AppViewModel) {
    val sum by vm.summary.collectAsState()
    val counts = remember { mutableStateListOf(*Array(DENOMINATIONS.size) { 0 }) }
    var coins by remember { mutableLongStateOf(0L) }
    var step by remember { mutableIntStateOf(0) } // 0 hitung, 1 rekap, 2 selesai
    var note by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("") }
    var report by remember { mutableStateOf<List<RLine>?>(null) }
    val ctx = LocalContext.current
    val counted = DENOMINATIONS.indices.sumOf { DENOMINATIONS[it] * counts[it] } + coins

    Column(Modifier.fillMaxSize()) {
        TopBar("Tutup shift", onBack = if (step == 2) null else ({ if (step == 1) { step = 0 } else { vm.back() } }))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (step) {
                0 -> {
                    Text(
                        "Hitung uang fisik di laci per pecahan. Angka seharusnya baru ditampilkan setelah hitungan selesai, supaya hitungan jujur.",
                        fontSize = 13.sp, color = K.Redup,
                    )
                    KCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DENOMINATIONS.forEachIndexed { i, d ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(Money.plain(d), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                                    Stepper("−") { if (counts[i] > 0) counts[i]-- }
                                    OutlinedTextField(
                                        value = if (counts[i] == 0) "" else counts[i].toString(),
                                        onValueChange = { counts[i] = it.filter(Char::isDigit).take(4).toIntOrNull() ?: 0 },
                                        placeholder = { Text("0") }, singleLine = true,
                                        textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.width(72.dp),
                                    )
                                    Stepper("+") { counts[i]++ }
                                    Text(Money.plain(d * counts[i]), modifier = Modifier.weight(1f), textAlign = TextAlign.End, color = K.Redup)
                                }
                            }
                            RupiahField(coins, { coins = it }, "Koin & pecahan lain (total)")
                        }
                    }
                    KCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total terhitung", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(Money.rp(counted), style = Angka, fontSize = 24.sp)
                        }
                    }
                }
                1 -> {
                    val s = sum ?: return@Column
                    val diff = counted - s.expectedCash
                    val needsOwner = kotlin.math.abs(diff) > vm.differenceThreshold
                    KCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionTitle("Kas tunai")
                            Line("Modal awal", Money.rp(s.openingCash))
                            Line("Penjualan tunai", "+" + Money.plain(s.cashSales))
                            Line("Kas masuk", "+" + Money.plain(s.cashIn))
                            Line("Kas keluar", (if (s.cashOut > 0) "−" else "") + Money.plain(s.cashOut))
                            Line("Seharusnya", Money.rp(s.expectedCash), bold = true)
                            Line("Terhitung", Money.rp(counted), bold = true)
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(if (diff == 0L) K.HijauMuda else K.MerahMuda).padding(12.dp),
                            ) {
                                Text("Selisih", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Text(
                                    if (diff == 0L) "Pas" else (if (diff > 0) "Lebih " else "Kurang ") + Money.rp(kotlin.math.abs(diff)),
                                    fontWeight = FontWeight.ExtraBold, color = if (diff == 0L) K.HijauTua else K.MerahTua,
                                )
                            }
                        }
                    }
                    KCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionTitle("Penjualan shift")
                            Line("Transaksi", s.txnCount.toString())
                            Line("Omzet bersih", Money.rp(s.netSales))
                            s.byMethod.forEach { Line("${PayMethod.label(it.method)} (${it.count})", Money.rp(it.amount)) }
                            if (s.pendingCount > 0) Line("QRIS menunggu (${s.pendingCount})", Money.rp(s.pendingAmount))
                            Line("Void", "${s.voidCount} · ${Money.rp(s.voidAmount)}")
                        }
                    }
                    if (diff != 0L) {
                        OutlinedTextField(note, { note = it.take(80) }, label = { Text("Alasan selisih (wajib)") }, modifier = Modifier.fillMaxWidth())
                    }
                    if (needsOwner) {
                        Alert("Selisih di atas ${Money.rp(vm.differenceThreshold)} butuh persetujuan pemilik.", K.MerahMuda, K.MerahTua)
                        OutlinedTextField(
                            ownerPin, { ownerPin = it.filter(Char::isDigit).take(8) }, label = { Text("PIN pemilik") },
                            singleLine = true, visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                else -> {
                    Text("Shift ditutup.", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = K.HijauTua)
                    report?.let { ReceiptPaper(it) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(K.Putih).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (step) {
                0 -> PrimaryButton("Lihat rekap", { step = 1 }, Modifier.fillMaxWidth())
                1 -> PrimaryButton("Tutup shift", {
                    vm.closeShift(counted, note, ownerPin.ifBlank { null }) { lines -> report = lines; step = 2 }
                }, Modifier.fillMaxWidth())
                else -> {
                    val lines = report.orEmpty()
                    val print = rememberPrintAction(vm) { vm.print(lines) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Cetak rekap", print, Modifier.weight(1f))
                        SecondaryButton("Kirim WA", { shareWhatsApp(ctx, ReceiptFormatter.plainText(lines)) }, Modifier.weight(1f))
                    }
                    PrimaryButton("Selesai", { vm.goRoot(Screen.Laci) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(K.Isi).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Line(label: String, value: String, bold: Boolean = false) {
    Row {
        Text(label, modifier = Modifier.weight(1f), color = if (bold) K.Tinta else K.Redup, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
    }
}
