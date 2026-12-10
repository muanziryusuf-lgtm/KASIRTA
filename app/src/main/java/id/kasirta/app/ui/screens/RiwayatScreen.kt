package id.kasirta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.K
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dayFmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))

@Composable
fun RiwayatScreen(vm: AppViewModel) {
    val txns by vm.recent.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TopBar("Struk 7 hari terakhir", onBack = null)
        if (txns.isEmpty()) {
            Text("Belum ada transaksi.", color = K.Redup, modifier = Modifier.padding(20.dp))
            return@Column
        }
        val groups = txns.groupBy { dayFmt.format(Date(it.createdAt)) }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            groups.forEach { (day, list) ->
                item(key = day) {
                    KCard(padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                        Column {
                            Text(day, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
                            list.forEachIndexed { i, t ->
                                if (i > 0) HorizontalDivider(color = K.Garis)
                                TxnRow(t) { vm.go(Screen.Struk(t.id, fresh = false)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VerifikasiScreen(vm: AppViewModel) {
    val pending by vm.pending.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TopBar("Cocokkan QRIS", onBack = { vm.back() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Buka aplikasi bank/e-wallet toko dan cocokkan nominal serta jamnya. Tandai \"Gagal\" kalau dana tidak masuk; stok akan dikembalikan.",
                    fontSize = 13.sp, color = K.Redup,
                )
            }
            if (pending.isEmpty()) item { Text("Semua QRIS sudah dicocokkan.", fontWeight = FontWeight.SemiBold) }
            items(pending, key = { it.id }) { t ->
                KCard(padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.receiptNo, fontWeight = FontWeight.SemiBold)
                                Text(SimpleDateFormat("d MMM HH.mm", Locale("id", "ID")).format(Date(t.createdAt)) + " · " + t.cashierName, fontSize = 12.sp, color = K.Redup)
                            }
                            Text(Money.rp(t.total), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryButton("Dana masuk", { vm.resolvePending(t.id, true, null) }, Modifier.weight(1f), height = 44)
                            PrimaryButton(
                                "Gagal", { vm.resolvePending(t.id, false, null) }, Modifier.weight(1f),
                                container = K.MerahMuda, content = K.MerahTua, height = 44,
                            )
                        }
                    }
                }
            }
        }
    }
}
