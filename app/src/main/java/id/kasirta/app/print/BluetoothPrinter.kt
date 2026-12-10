package id.kasirta.app.print

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import id.kasirta.app.logic.Align
import id.kasirta.app.logic.RLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.UUID

data class PairedPrinter(val name: String, val address: String)

/**
 * Cetak ke printer thermal Bluetooth (ESC/POS) lewat profil SPP.
 * Izin BLUETOOTH_CONNECT (Android 12+) harus sudah diberikan sebelum memanggil fungsi di sini.
 */
class BluetoothPrinter(private val context: Context) {
    private val spp: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private fun adapter(): BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<PairedPrinter> {
        val a = adapter() ?: return emptyList()
        if (!a.isEnabled) return emptyList()
        return a.bondedDevices.orEmpty().map { PairedPrinter(it.name ?: it.address, it.address) }
            .sortedBy { it.name }
    }

    fun isBluetoothOn(): Boolean = adapter()?.isEnabled == true

    @SuppressLint("MissingPermission")
    suspend fun print(address: String, lines: List<RLine>, cols: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val a = adapter() ?: error("Perangkat ini tidak punya Bluetooth")
            if (!a.isEnabled) error("Bluetooth mati. Nyalakan dulu.")
            val device = a.getRemoteDevice(address)
            a.cancelDiscovery()
            val socket = device.createRfcommSocketToServiceRecord(spp)
            try {
                socket.connect()
                socket.outputStream.write(encode(lines, cols))
                socket.outputStream.flush()
                Thread.sleep(400) // beri waktu printer menerima data sebelum koneksi ditutup
            } finally {
                runCatching { socket.close() }
            }
        }
    }

    companion object {
        private val ESC = 0x1B.toByte()
        private val GS = 0x1D.toByte()
        private val charset: Charset = Charsets.US_ASCII

        fun encode(lines: List<RLine>, cols: Int): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(byteArrayOf(ESC, '@'.code.toByte())) // init
            for (l in lines) {
                out.write(byteArrayOf(ESC, 'a'.code.toByte(), if (l.align == Align.CENTER) 1 else 0))
                out.write(byteArrayOf(ESC, 'E'.code.toByte(), if (l.bold) 1 else 0))
                out.write(byteArrayOf(GS, '!'.code.toByte(), if (l.big) 0x01 else 0x00)) // tinggi ganda
                val text = sanitize(l.text).take(cols)
                out.write(text.toByteArray(charset))
                out.write('\n'.code)
            }
            out.write(byteArrayOf(ESC, 'a'.code.toByte(), 0))
            out.write(byteArrayOf(ESC, 'E'.code.toByte(), 0))
            out.write(byteArrayOf(GS, '!'.code.toByte(), 0))
            out.write(byteArrayOf(ESC, 'd'.code.toByte(), 4)) // feed 4 baris
            out.write(byteArrayOf(GS, 'V'.code.toByte(), 66, 0)) // potong (diabaikan printer tanpa cutter)
            return out.toByteArray()
        }

        /** Printer ESC/POS murah umumnya hanya ASCII; ganti karakter khusus. */
        fun sanitize(s: String): String = s
            .replace('−', '-').replace('–', '-').replace('—', '-')
            .replace('·', '-').replace('’', '\'').replace('“', '"').replace('”', '"')
            .map { if (it.code in 32..126) it else '?' }.joinToString("")
    }
}
