package id.kasirta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.data.CashKind
import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.Txn
import id.kasirta.app.data.TxnStatus
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.Badge
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.RupiahField
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.SectionTitle
import id.kasirta.app.ui.theme.Angka
import id.kasirta.app.ui.theme.Bricolage
import id.kasirta.app.ui.theme.K
import id.kasirta.app.ui.theme.Sobekan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hariFmt = SimpleDateFormat("EEEE, d MMM", Locale("id", "ID"))
private val jamFmt = SimpleDateFormat("HH.mm", Locale("id", "ID"))

@Composable
fun LaciScreen(vm: AppViewModel) {
    val shift by vm.openShift.collectAsState()
    val sum by vm.summary.collectAsState()
    val txns by vm.shiftTxns.collectAsState()
    val pending by vm.pending.collectAsState()
    val todayNet by vm.todayNet.collectAsState()
    @Suppress("UNUSED_VARIABLE") val sv = vm.settingsVersion
    var showKas by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---------- KEPALA: LACI KAS ----------
        Column(
            Modifier.fillMaxWidth().background(K.Tinta).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(K.Kunyit),
                    contentAlignment = Alignment.Center,
                ) { Text(vm.prefs.storeName.take(1).uppercase(), fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = K.Tinta) }
                Column(Modifier.weight(1f)) {
                    Text(vm.prefs.storeName, color = K.KepalaTeks, fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(hariFmt.format(Date()), color = K.KepalaSub, fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Offline-first · tersimpan di HP", dot = K.Hijau)
                shift?.let { Chip("${it.cashierName} · sejak ${jamFmt.format(Date(it.openedAt))}") }
            }

            if (shift == null) {
                BukaShift(vm)
            } else {
                val s = sum
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Isi laci kas seharusnya", color = K.KepalaSub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(Money.rp(s?.expectedCash ?: shift!!.openingCash), style = Angka, fontSize = 44.sp, color = K.KepalaTeks, lineHeight = 46.sp)
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(K.PanelGaris),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Stat("Modal awal", Money.plain(s?.openingCash ?: 0), K.KepalaTeks, Modifier.weight(1f))
                    Stat("Tunai masuk", "+" + Money.plain((s?.cashSales ?: 0) + (s?.cashIn ?: 0)), K.Hijau, Modifier.weight(1f))
                    Stat("Kas keluar", (if ((s?.cashOut ?: 0L) > 0L) "−" else "") + Money.plain(s?.cashOut ?: 0), K.Merah, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showKas = true }, modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp), border = BorderStroke(1.5.dp, Color(0xFF4C5E57)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    ) { Text("Kas keluar/masuk", color = K.KepalaTeks, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    PrimaryButton(
                        "Tutup shift", { vm.go(Screen.TutupShift) }, Modifier.weight(1f),
                        container = K.KepalaTeks, content = K.Tinta, height = 44,
                    )
                }
            }
        }
        Sobekan()

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // ---------- AKSI UTAMA ----------
            Row(
                Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(20.dp)).background(K.Kunyit)
                    .clickable(role = Role.Button) {
                        if (shift == null) vm.toast = "Buka shift dulu sebelum transaksi" else vm.go(Screen.Kasir)
                    }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(K.Tinta), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, null, tint = K.Kunyit)
                }
                Column(Modifier.weight(1f)) {
                    Text("Mulai transaksi", fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = K.Tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Tunai · QRIS", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = K.Tinta)
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = K.Tinta)
            }

            if (vm.prefs.pinsAreDefault) {
                Alert(
                    "PIN supervisor/pemilik masih bawaan (1234 / 0000). Ganti di Setelan sebelum dipakai di toko.",
                    K.KuningMuda, K.KuningTua,
                ) { vm.goRoot(Screen.Setelan) }
            }

            // ---------- OMZET ----------
            KCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Omzet bersih hari ini", color = K.Redup, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(Money.rp(todayNet), style = Angka, fontSize = 30.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStat((sum?.txnCount ?: 0).toString(), "transaksi shift", Modifier.weight(1f))
                        MiniStat(Money.plain(sum?.avgTicket ?: 0), "per struk", Modifier.weight(1f))
                        MiniStat((sum?.voidCount ?: 0).toString(), "void", Modifier.weight(1f))
                    }
                }
            }

            // ---------- UANG MASUK LEWAT ----------
            val s = sum
            if (s != null && s.byMethod.isNotEmpty()) {
                KCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle("Uang masuk lewat", Modifier.weight(1f))
                        }
                        val total = s.byMethod.sumOf { it.amount }.coerceAtLeast(1L)
                        Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(8.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            s.byMethod.forEach {
                                Box(Modifier.weight((it.amount.toFloat() / total).coerceAtLeast(0.01f)).fillMaxSize().background(methodColor(it.method)))
                            }
                        }
                        s.byMethod.forEach {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(methodColor(it.method)))
                                Column(Modifier.weight(1f)) {
                                    Text(PayMethod.label(it.method), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(
                                        "${it.count} transaksi" + if (it.method == PayMethod.TUNAI) " · masuk laci" else " · cek mutasi bank",
                                        color = K.Redup, fontSize = 12.sp,
                                    )
                                }
                                Text(Money.rp(it.amount), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // ---------- PERLU DICEK ----------
            if (pending.isNotEmpty()) {
                SectionTitle("Perlu dicek", Modifier.padding(horizontal = 4.dp))
                KCard(padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(K.KuningMuda), contentAlignment = Alignment.Center) {
                            Text("QR", color = K.KuningTua, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("${pending.size} QRIS menunggu verifikasi", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${Money.rp(pending.sumOf { it.total })} · cek notifikasi bank", color = K.Redup, fontSize = 12.sp)
                        }
                        PrimaryButton("Cocokkan", { vm.go(Screen.Verifikasi) }, container = K.Tinta, content = K.Putih, height = 40)
                    }
                }
            }

            // ---------- STRUK TERAKHIR ----------
            KCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Struk terakhir", Modifier.weight(1f))
                        TextButton(onClick = { vm.goRoot(Screen.Riwayat) }) { Text("Semua", color = K.Tinta, fontWeight = FontWeight.SemiBold) }
                    }
                    if (txns.isEmpty()) {
                        Text(
                            if (shift == null) "Belum ada shift yang buka." else "Belum ada transaksi di shift ini.",
                            color = K.Redup, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    txns.take(5).forEach { TxnRow(it) { vm.go(Screen.Struk(it.id, fresh = false)) } }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showKas) KasDialog(onDismiss = { showKas = false }) { kind, amt, note ->
        vm.addCashMovement(kind, amt, note); showKas = false
    }
}

@Composable
private fun BukaShift(vm: AppViewModel) {
    var name by remember { mutableStateOf(vm.prefs.lastCashier) }
    var modal by remember { mutableLongStateOf(0L) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(K.Putih).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Buka shift", fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("Hitung uang receh di laci sebagai modal awal.", color = K.Redup, fontSize = 13.sp)
        OutlinedTextField(name, { name = it.take(30) }, label = { Text("Nama kasir") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        RupiahField(modal, { modal = it }, "Modal awal")
        PrimaryButton("Buka shift", { vm.openShift(name, modal) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
    }
}

@Composable
private fun Chip(text: String, dot: Color? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(99.dp)).background(K.Chip).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(dot))
        Text(text, color = K.KepalaTeks, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.background(K.Panel).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = K.KepalaSub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(K.Isi).padding(10.dp)) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, fontSize = 11.sp, color = K.Redup)
    }
}

@Composable
fun Alert(text: String, bg: Color, fg: Color, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Filled.Warning, null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text, color = fg, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

fun methodColor(m: String): Color = when (m) {
    PayMethod.TUNAI -> K.Tinta
    PayMethod.QRIS_STATIS -> K.Kunyit
    else -> K.Biru
}

@Composable
fun TxnRow(t: Txn, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(jamFmt.format(Date(t.createdAt)), modifier = Modifier.width(44.dp), color = K.Redup, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Column(Modifier.weight(1f)) {
            Text(t.receiptNo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(t.cashierName, fontSize = 12.sp, color = K.Redup)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(Money.rp(t.total), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            StatusBadge(t.status)
        }
    }
}

@Composable
fun StatusBadge(status: String) = when (status) {
    TxnStatus.LUNAS -> Badge("Lunas", K.HijauMuda, K.HijauTua)
    TxnStatus.MENUNGGU -> Badge("Menunggu", K.KuningMuda, K.KuningTua)
    TxnStatus.VOID -> Badge("Dibatalkan", K.MerahMuda, K.MerahTua)
    TxnStatus.GAGAL -> Badge("Gagal", K.MerahMuda, K.MerahTua)
    else -> Badge(status, K.Isi, K.Redup)
}

@Composable
private fun KasDialog(onDismiss: () -> Unit, onSave: (String, Long, String) -> Unit) {
    var kind by remember { mutableStateOf(CashKind.KELUAR) }
    var amount by remember { mutableLongStateOf(0L) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kas keluar / masuk") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CashKind.KELUAR to "Keluar", CashKind.MASUK to "Masuk").forEach { (k, l) ->
                        val sel = k == kind
                        Text(
                            l, color = if (sel) K.Putih else K.Tinta, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (sel) K.Tinta else K.Isi).clickable { kind = k }.padding(12.dp),
                        )
                    }
                }
                RupiahField(amount, { amount = it }, "Nominal")
                OutlinedTextField(note, { note = it.take(60) }, label = { Text("Keterangan (wajib)") }, placeholder = { Text("mis. beli es batu") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(kind, amount, note) }, enabled = amount > 0 && note.isNotBlank()) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
