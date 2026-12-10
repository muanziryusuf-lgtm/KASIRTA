package id.kasirta.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.ui.AppViewModel
import id.kasirta.app.ui.Screen
import id.kasirta.app.ui.screens.BayarScreen
import id.kasirta.app.ui.screens.KasirScreen
import id.kasirta.app.ui.screens.LaciScreen
import id.kasirta.app.ui.screens.ProdukScreen
import id.kasirta.app.ui.screens.RiwayatScreen
import id.kasirta.app.ui.screens.SetelanScreen
import id.kasirta.app.ui.screens.StrukScreen
import id.kasirta.app.ui.screens.TutupShiftScreen
import id.kasirta.app.ui.screens.VerifikasiScreen
import id.kasirta.app.ui.theme.K
import id.kasirta.app.ui.theme.KasirtaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(0xFFECEEE8.toInt(), 0xFF14201C.toInt()),
        )
        setContent {
            KasirtaTheme { App(vm) }
        }
    }
}

@Composable
fun App(vm: AppViewModel) {
    val snack = remember { SnackbarHostState() }
    val msg = vm.toast
    LaunchedEffect(msg) {
        if (msg != null) {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(msg)
            vm.toast = null
        }
    }
    BackHandler(enabled = vm.stack.size > 1) { vm.back() }

    val screen = vm.current
    val showNav = screen in listOf(Screen.Laci, Screen.Riwayat, Screen.Produk, Screen.Setelan)

    Box(Modifier.fillMaxSize().background(K.Kertas)) {
        Column(Modifier.fillMaxSize().background(K.Tinta).statusBarsPadding().background(K.Kertas).navigationBarsPadding().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (screen) {
                    Screen.Laci -> LaciScreen(vm)
                    Screen.Kasir -> KasirScreen(vm)
                    Screen.Bayar -> BayarScreen(vm)
                    is Screen.Struk -> StrukScreen(vm, screen.txnId, screen.fresh)
                    Screen.Riwayat -> RiwayatScreen(vm)
                    Screen.TutupShift -> TutupShiftScreen(vm)
                    Screen.Produk -> ProdukScreen(vm)
                    Screen.Setelan -> SetelanScreen(vm)
                    Screen.Verifikasi -> VerifikasiScreen(vm)
                }
            }
            if (showNav) BottomNav(vm, screen)
        }
        // Di atas: menutupi judul sebentar, bukan tombol aksi utama di bawah.
        SnackbarHost(snack, Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }
}

@Composable
private fun BottomNav(vm: AppViewModel, current: Screen) {
    Row(
        Modifier.fillMaxWidth().background(K.Kertas)
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp)
            .clip(RoundedCornerShape(22.dp)).background(K.Tinta).height(68.dp).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavItem("Laci", Icons.Filled.Home, current == Screen.Laci) { vm.goRoot(Screen.Laci) }
        NavItem("Struk", Icons.Filled.List, current == Screen.Riwayat) { vm.goRoot(Screen.Riwayat) }
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(K.Kunyit)
                .clickable(role = Role.Button, onClickLabel = "Mulai transaksi") { vm.go(Screen.Kasir) },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Add, contentDescription = "Mulai transaksi", tint = K.Tinta) }
        NavItem("Produk", Icons.Filled.ShoppingCart, current == Screen.Produk) { vm.goRoot(Screen.Produk) }
        NavItem("Setelan", Icons.Filled.Settings, current == Screen.Setelan) { vm.goRoot(Screen.Setelan) }
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val c = if (selected) K.Kunyit else androidx.compose.ui.graphics.Color(0xFFC4CCC6)
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = c, modifier = Modifier.size(22.dp))
        Text(label, color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
