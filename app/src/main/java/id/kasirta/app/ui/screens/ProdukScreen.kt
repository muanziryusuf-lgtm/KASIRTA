package id.kasirta.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.data.Product
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.KCard
import id.kasirta.app.ui.RupiahField
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.K

@Composable
fun ProdukScreen(vm: AppViewModel) {
    val products by vm.products.collectAsState()
    var editing by remember { mutableStateOf<Product?>(null) }
    var adding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopBar("Produk", onBack = null) {
            IconButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, "Tambah produk", tint = K.KepalaTeks) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (products.isEmpty()) item { Text("Belum ada produk. Ketuk + untuk menambah.", color = K.Redup) }
            items(products, key = { it.id }) { p ->
                KCard(Modifier.clickable { editing = p }, padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                "Stok ${p.stock}" + (p.barcode?.let { " · $it" } ?: ""),
                                fontSize = 12.sp, color = if (p.stock <= 0) K.MerahTua else K.Redup,
                            )
                        }
                        Text(Money.rp(p.price), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        ProductDialog(
            initial = editing,
            onDismiss = { adding = false; editing = null },
            onDelete = editing?.let { p -> { vm.deleteProduct(p.id); editing = null } },
        ) { name, price, stock, barcode ->
            vm.saveProduct(editing?.id, name, price, stock, barcode)
            adding = false; editing = null
        }
    }
}

@Composable
private fun ProductDialog(
    initial: Product?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, Long, Int, String?) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var price by remember { mutableLongStateOf(initial?.price ?: 0L) }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "0") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Produk baru" else "Ubah produk") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RupiahField(price, { price = it }, "Harga jual")
                OutlinedTextField(
                    stock, { stock = it.filter { c -> c.isDigit() || c == '-' }.take(6) }, label = { Text("Stok") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(barcode, { barcode = it.trim().take(32) }, label = { Text("Barcode (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (onDelete != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.padding(top = 4.dp)) { Text("Hapus produk", color = K.MerahTua) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, price, stock.toIntOrNull() ?: 0, barcode) },
                enabled = name.isNotBlank() && price > 0,
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
