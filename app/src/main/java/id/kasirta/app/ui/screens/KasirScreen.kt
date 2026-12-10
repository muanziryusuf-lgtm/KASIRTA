package id.kasirta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.data.Product
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.PrimaryButton
import id.kasirta.app.ui.RupiahField
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.TopBar
import id.kasirta.app.ui.theme.Angka
import id.kasirta.app.ui.theme.K
import kotlinx.coroutines.launch

@Composable
fun KasirScreen(vm: AppViewModel) {
    val products by vm.products.collectAsState()
    var query by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }
    var showDiscount by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val filtered = remember(products, query) {
        val q = query.trim()
        if (q.isEmpty()) products
        else products.filter { it.name.contains(q, ignoreCase = true) || it.barcode == q }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Transaksi baru", onBack = { vm.back() }) {
            if (vm.cart.isNotEmpty()) {
                IconButton(onClick = { vm.clearCart() }) { Icon(Icons.Filled.Delete, "Kosongkan keranjang", tint = K.KepalaTeks) }
            }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Cari nama atau scan barcode") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                // Pemindai barcode USB/Bluetooth mengetik kode lalu Enter.
                scope.launch {
                    val p = vm.findByBarcode(query)
                    if (p != null) { vm.addToCart(p); query = "" }
                    else if (filtered.size == 1) { vm.addToCart(filtered.first()); query = "" }
                }
            }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = K.Putih, unfocusedContainerColor = K.Putih),
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(
                    Modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(16.dp)).background(K.Isi)
                        .clickable(role = Role.Button) { showManual = true }.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.Add, null, tint = K.Tinta)
                    Text("Item manual", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Nama + harga bebas", color = K.Redup, fontSize = 12.sp)
                }
            }
            items(filtered, key = { it.id }) { p -> ProductTile(p, vm.cart.firstOrNull { it.productId == p.id }?.qty ?: 0) { vm.addToCart(p) } }
        }

        CartPanel(vm, onDiscount = { showDiscount = true })
    }

    if (showManual) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableLongStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("Item manual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it.take(40) }, label = { Text("Nama item") }, singleLine = true)
                    RupiahField(price, { price = it }, "Harga")
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.addManual(name, price); showManual = false }, enabled = price > 0) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { showManual = false }) { Text("Batal") } },
        )
    }
    if (showDiscount) {
        var d by remember { mutableLongStateOf(vm.cartDiscount) }
        AlertDialog(
            onDismissRequest = { showDiscount = false },
            title = { Text("Diskon transaksi") },
            text = { RupiahField(d, { d = minOf(it, vm.cartSubtotal) }, "Potongan") },
            confirmButton = { TextButton(onClick = { vm.cartDiscount = d; showDiscount = false }) { Text("Pakai") } },
            dismissButton = { TextButton(onClick = { vm.cartDiscount = 0; showDiscount = false }) { Text("Hapus diskon") } },
        )
    }
}

@Composable
private fun ProductTile(p: Product, inCart: Int, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(16.dp))
            .background(if (inCart > 0) K.KuningMuda else K.Putih)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(Money.rp(p.price), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                if (p.stock <= 0) "Stok habis" else "Stok ${p.stock}",
                color = if (p.stock <= 0) K.MerahTua else K.Redup, fontSize = 11.sp,
            )
        }
        if (inCart > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).size(26.dp).clip(RoundedCornerShape(13.dp)).background(K.Tinta),
                contentAlignment = Alignment.Center,
            ) { Text(inCart.toString(), color = K.Putih, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun CartPanel(vm: AppViewModel, onDiscount: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(K.Putih)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (vm.cart.isEmpty()) {
            Text("Keranjang kosong. Ketuk produk untuk menambah.", color = K.Redup, fontSize = 13.sp)
        } else {
            LazyColumn(Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(vm.cart, key = { it.key }) { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${Money.plain(line.price)} × ${line.qty}", fontSize = 12.sp, color = K.Redup)
                        }
                        QtyButton("−", "Kurangi ${line.name}") { vm.changeQty(line.key, -1) }
                        Text(line.qty.toString(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        QtyButton("+", "Tambah ${line.name}") { vm.changeQty(line.key, 1) }
                        Text(Money.plain(line.subtotal), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDiscount) {
                    Text(if (vm.cartDiscount > 0) "Diskon −${Money.plain(vm.cartDiscount)}" else "+ Diskon", color = K.Biru, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Total · ${vm.cartCount} item", color = K.Redup, fontSize = 12.sp)
                Text(Money.rp(vm.cartTotal), style = Angka, fontSize = 26.sp)
            }
            PrimaryButton("Bayar", { vm.go(Screen.Bayar) }, enabled = vm.cart.isNotEmpty(), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun QtyButton(label: String, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(K.Isi)
            .clickable(role = Role.Button, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}
