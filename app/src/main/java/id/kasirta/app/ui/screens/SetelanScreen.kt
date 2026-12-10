package id.kasirta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.BuildConfig
import id.kasirta.app.logic.Align
import id.kasirta.app.logic.RLine
import id.kasirta.app.print.PairedPrinter
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.SecondaryButton
import id.kasirta.app.ui.SectionTitle
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.K

@Composable
fun SetelanScreen(vm: AppViewModel) {
    val p = vm.prefs
    var name by remember { mutableStateOf(p.storeName) }
    var address by remember { mutableStateOf(p.storeAddress) }
    var wa by remember { mutableStateOf(p.storeWa) }
    var footer by remember { mutableStateOf(p.receiptFooter) }
    var outlet by remember { mutableStateOf(p.outletCode) }
    var supPin by remember { mutableStateOf(p.supervisorPin) }
    var ownPin by remember { mutableStateOf(p.ownerPin) }
    var width by remember { mutableIntStateOf(p.paperWidth) }
    var printers by remember { mutableStateOf<List<PairedPrinter>?>(null) }
    var printerName by remember { mutableStateOf(p.printerName) }

    val loadPrinters = rememberPrintAction(vm) {
        if (!vm.printer.isBluetoothOn()) vm.toast = "Nyalakan Bluetooth dan pasangkan printer di pengaturan HP dulu"
        printers = vm.printer.pairedDevices()
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Setelan", onBack = null)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Toko")
                    Field(name, { name = it.take(40) }, "Nama toko")
                    Field(address, { address = it.take(80) }, "Alamat")
                    Field(wa, { wa = it.filter { c -> c.isDigit() || c == '+' }.take(16) }, "Nomor WA toko", KeyboardType.Phone)
                    Field(outlet, { outlet = it.uppercase().filter(Char::isLetterOrDigit).take(6) }, "Kode outlet (untuk nomor struk)")
                    Field(footer, { footer = it.take(120) }, "Catatan kaki struk")
                }
            }
            KCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("PIN otorisasi")
                    Text("PIN supervisor untuk void. PIN pemilik untuk void dan selisih kas besar.", fontSize = 12.sp, color = K.Redup)
                    PinField(supPin, { supPin = it }, "PIN supervisor")
                    PinField(ownPin, { ownPin = it }, "PIN pemilik")
                }
            }
            PrimaryButton("Simpan setelan", {
                if (supPin.length < 4 || ownPin.length < 4) { vm.toast = "PIN minimal 4 angka"; return@PrimaryButton }
                p.storeName = name.ifBlank { "Toko Saya" }; p.storeAddress = address; p.storeWa = wa
                p.receiptFooter = footer; p.outletCode = outlet; p.supervisorPin = supPin; p.ownerPin = ownPin
                vm.settingsChanged(); vm.toast = "Setelan disimpan"
            }, Modifier.fillMaxWidth())

            KCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Printer thermal Bluetooth")
                    Text(
                        "Pasangkan (pair) printer di pengaturan Bluetooth HP, lalu pilih di sini.",
                        fontSize = 12.sp, color = K.Redup,
                    )
                    Text("Terpilih: ${printerName ?: "belum ada"}", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(58, 80).forEach { w ->
                            val sel = w == width
                            Text(
                                "$w mm", textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                                color = if (sel) K.Putih else K.Tinta,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) K.Tinta else K.Isi)
                                    .clickable { width = w; p.paperWidth = w }.padding(12.dp),
                            )
                        }
                    }
                    SecondaryButton("Cari printer yang sudah dipasangkan", loadPrinters, Modifier.fillMaxWidth())
                    printers?.let { list ->
                        if (list.isEmpty()) Text("Tidak ada perangkat terpasang.", color = K.Redup, fontSize = 13.sp)
                        list.forEach { d ->
                            Text(
                                "${d.name}\n${d.address}", fontSize = 13.sp,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(if (d.address == p.printerAddress) K.KuningMuda else K.Isi)
                                    .clickable {
                                        p.printerAddress = d.address; p.printerName = d.name; printerName = d.name
                                        vm.toast = "Printer ${d.name} dipilih"
                                    }.padding(12.dp),
                            )
                        }
                    }
                    val testPrint = rememberPrintAction(vm) {
                        vm.print(
                            listOf(
                                RLine(p.storeName, Align.CENTER, bold = true, big = true),
                                RLine("Tes printer KASIRTA", Align.CENTER),
                                RLine("-".repeat(vm.cols())),
                                RLine("Kalau tulisan ini rapi,"),
                                RLine("printer siap dipakai."),
                            )
                        )
                    }
                    SecondaryButton("Tes cetak", testPrint, Modifier.fillMaxWidth(), enabled = printerName != null)
                }
            }
            Text(
                "KASIRTA ${BuildConfig.VERSION_NAME} · data tersimpan di HP ini",
                fontSize = 12.sp, color = K.Redup, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, type: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value, { onChange(it.filter(Char::isDigit).take(8)) }, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth(),
    )
}
