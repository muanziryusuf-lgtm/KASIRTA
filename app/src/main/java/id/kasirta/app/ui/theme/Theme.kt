package id.kasirta.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.R

/** Palet "Laci & Struk". */
object K {
    val Tinta = Color(0xFF14201C)
    val Kertas = Color(0xFFECEEE8)
    val Kunyit = Color(0xFFF2A900)
    val Putih = Color(0xFFFFFFFF)
    val Redup = Color(0xFF56615B)
    val Garis = Color(0xFFEBEDE8)
    val KepalaTeks = Color(0xFFF4F5F1)
    val KepalaSub = Color(0xFFB7C0BA)
    val Panel = Color(0xFF1B2A25)
    val Chip = Color(0xFF22322D)
    val PanelGaris = Color(0xFF33443E)
    val Hijau = Color(0xFF8FE3B1)
    val HijauTua = Color(0xFF17663F)
    val HijauMuda = Color(0xFFE3F4EA)
    val Merah = Color(0xFFFFB59A)
    val MerahTua = Color(0xFF9A3412)
    val MerahMuda = Color(0xFFFBE6DE)
    val KuningMuda = Color(0xFFFFF0C7)
    val KuningTua = Color(0xFF6B4E00)
    val Biru = Color(0xFF3346D3)
    val BiruMuda = Color(0xFFE6E9FC)
    val Isi = Color(0xFFF3F4F0)
}

val Bricolage = FontFamily(
    Font(R.font.bricolage_700, FontWeight.Bold),
    Font(R.font.bricolage_800, FontWeight.ExtraBold),
)

val Inter = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

private val base = Typography()
private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold),
    displayMedium = base.displayMedium.copy(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold),
    displaySmall = base.displaySmall.copy(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Bricolage, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Bricolage, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = Bricolage, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Inter),
    bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
    bodySmall = base.bodySmall.copy(fontFamily = Inter),
    labelLarge = base.labelLarge.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
)

/** Gaya angka besar (kas laci, total). */
val Angka = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
val Mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 17.sp, color = K.Tinta)

@Composable
fun KasirtaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = K.Tinta,
            onPrimary = K.Putih,
            secondary = K.Kunyit,
            onSecondary = K.Tinta,
            background = K.Kertas,
            onBackground = K.Tinta,
            surface = K.Putih,
            onSurface = K.Tinta,
            surfaceVariant = K.Isi,
            onSurfaceVariant = K.Redup,
            outline = Color(0xFFCDD2CA),
            error = K.MerahTua,
        ),
        typography = typography,
        content = content,
    )
}

/** Tepi bawah bergerigi seperti sobekan struk. */
@Composable
fun Sobekan(color: Color = K.Tinta, modifier: Modifier = Modifier, pointingDown: Boolean = true) {
    Canvas(modifier.fillMaxWidth().height(9.dp)) {
        val w = 16.dp.toPx()
        val h = size.height
        val path = Path()
        if (pointingDown) {
            path.moveTo(0f, 0f)
            var x = 0f
            while (x < size.width) {
                path.lineTo(x + w / 2, h)
                path.lineTo(x + w, 0f)
                x += w
            }
            path.close()
        } else {
            path.moveTo(0f, h)
            var x = 0f
            while (x < size.width) {
                path.lineTo(x + w / 2, 0f)
                path.lineTo(x + w, h)
                x += w
            }
            path.close()
        }
        drawPath(path, color)
        drawLine(color, Offset(0f, if (pointingDown) 0f else h), Offset(size.width, if (pointingDown) 0f else h))
    }
}
