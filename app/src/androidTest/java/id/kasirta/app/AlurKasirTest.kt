package id.kasirta.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Uji alur utama di emulator: buka shift, jual tunai, lihat struk, tutup shift.
 * Tangkapan layar disimpan di files/shots aplikasi untuk ditarik CI.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AlurKasirTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(rule.activity.filesDir, "shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun click(text: String) {
        rule.waitForIdle()
        val node = rule.onNode(hasText(text) and hasClickAction())
        runCatching { node.performScrollTo() } // tidak semua tombol ada di dalam area gulir
        node.performClick()
        rule.waitForIdle()
    }

    private fun waitText(text: String, substring: Boolean = false) =
        rule.waitUntilAtLeastOneExists(hasText(text, substring = substring), timeoutMillis = 10_000)

    @Test fun jualTunaiSampaiTutupShift() {
        try {
            alur()
        } catch (t: Throwable) {
            runCatching { shot("zz-gagal") }
            throw t
        }
    }

    private fun alur() {
        waitText("Buka shift")
        shot("00-buka-shift")
        rule.onNodeWithText("Nama kasir").performTextInput("Rina")
        rule.onNodeWithText("Modal awal").performTextInput("200000")
        Espresso.closeSoftKeyboard()
        click("Buka shift")
        waitText("Isi laci kas seharusnya")
        shot("01-laci")

        click("Mulai transaksi")
        waitText("Es teh manis")
        click("Es teh manis")
        click("Es teh manis")
        click("Air mineral 600 ml")
        shot("02-kasir")

        click("Bayar")
        waitText("Kembalian")
        click("50.000")
        waitText("Rp36.000")
        shot("03-bayar")

        click("Selesai")
        waitText("Kembalian Rp36.000")
        shot("04-struk")

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitText("Rp214.000")
        shot("05-laci-setelah-jual")

        click("Tutup shift")
        waitText("Koin & pecahan lain (total)")
        rule.onNodeWithText("Koin & pecahan lain (total)").performTextInput("214000")
        Espresso.closeSoftKeyboard()
        click("Lihat rekap")
        waitText("Pas")
        shot("06-rekap")

        click("Tutup shift")
        waitText("Shift ditutup.")
        shot("07-shift-ditutup")
    }
}
