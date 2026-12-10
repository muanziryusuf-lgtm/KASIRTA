package id.kasirta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.data.PayMethod
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.RupiahField
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.SecondaryButton
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.Angka
import id.kasirta.app.ui.theme.K
import id.kasirta.app.ui.theme.Sobekan

@Composable
fun BayarScreen(vm: AppViewModel) {
    val total = vm.cartTotal
    var method by remember { mutableStateOf(PayMethod.TUNAI) }
    var received by remember { mutableLongStateOf(0L) }
    var ref by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun done(method: String, cash: Long, confirmed: Boolean) {
        if (saving) return
        saving = true
        vm.checkout(method, cash, ref, confirmed) { id -> vm.goRoot(Screen.Struk(id, fresh = true)) }
        saving = false
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Bayar", onBack = { vm.back() })
        Column(Modifier.fillMaxWidth().background(K.Tinta).padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Text("Total tagihan", color = K.KepalaSub, fontSize = 13.sp)
            Text(Money.rp(total), style = Angka, fontSize = 40.sp, color = K.KepalaTeks)
            if (vm.cartDiscount > 0) Text("Sudah dipotong diskon ${Money.rp(vm.cartDiscount)}", color = K.KepalaSub, fontSize = 12.sp)
        }
        Sobekan()

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(K.Putih).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(PayMethod.TUNAI to "Tunai", PayMethod.QRIS_STATIS to "QRIS").forEach { (m, l) ->
                    val sel = m == method
                    Text(
                        l, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (sel) K.Putih else K.Tinta,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) K.Tinta else K.Putih)
                            .clickable(role = Role.Tab) { method = m }.padding(vertical = 14.dp),
                    )
                }
            }

            if (method == PayMethod.TUNAI) {
                val change = Money.change(received, total)
                KCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("Kembalian", color = K.Redup, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (received >= total) Money.rp(change) else "—",
                            style = Angka, fontSize = 48.sp,
                            color = if (received >= total) K.HijauTua else K.Redup,
                        )
                        Text(
                            if (received == 0L) "Pilih nominal uang yang diterima"
                            else if (received < total) "Kurang ${Money.rp(total - received)}"
                            else "Diterima ${Money.rp(received)}",
                            color = if (received in 1 until total) K.MerahTua else K.Redup, fontSize = 13.sp,
                        )
                    }
                }
                val quick = listOf(total) + Money.quickNominals(total)
                quick.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { v ->
                            val sel = v == received
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) K.Kunyit else K.Putih)
                                    .clickable(role = Role.Button) { received = v }.padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (v == total) Text("Uang pas", fontSize = 11.sp, color = K.Redup)
                                Text(Money.plain(v), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                RupiahField(received, { received = it }, "Nominal lain")
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    "Selesai", { done(PayMethod.TUNAI, received, true) },
                    Modifier.fillMaxWidth(), enabled = received >= total && !saving, height = 60,
                )
            } else {
                KCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("QRIS statis", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "1. Minta pembeli scan stiker QRIS toko dan masukkan ${Money.rp(total)}.\n" +
                                "2. Cek notifikasi dana masuk di aplikasi bank/e-wallet toko.\n" +
                                "3. Tekan \"Sudah diterima\". Kalau belum bisa dicek, simpan sebagai \"Cek nanti\".",
                            fontSize = 13.sp, lineHeight = 19.sp, color = K.Redup,
                        )
                    }
                }
                OutlinedTextField(
                    ref, { ref = it.take(40) }, label = { Text("No. referensi / nama pengirim (opsional)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton("Sudah diterima", { done(PayMethod.QRIS_STATIS, total, true) }, Modifier.fillMaxWidth(), enabled = !saving, height = 60)
                SecondaryButton("Cek nanti (menunggu verifikasi)", { done(PayMethod.QRIS_STATIS, total, false) }, Modifier.fillMaxWidth(), enabled = !saving)
                Text(
                    "Transaksi \"menunggu\" muncul di Laci > Perlu dicek, dan belum dihitung sebagai omzet sampai dicocokkan.",
                    fontSize = 12.sp, color = K.Redup,
                )
            }
        }
    }
}
