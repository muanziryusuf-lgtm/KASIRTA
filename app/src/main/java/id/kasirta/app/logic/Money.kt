package id.kasirta.app.logic

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object Money {
    private val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val fmt = DecimalFormat("#,##0", symbols)

    /** 1245500 -> "1.245.500" */
    fun plain(v: Long): String = (if (v < 0) "−" else "") + fmt.format(kotlin.math.abs(v))

    /** 1245500 -> "Rp1.245.500" */
    fun rp(v: Long): String = (if (v < 0) "−" else "") + "Rp" + fmt.format(kotlin.math.abs(v))

    /** Ambil angka saja dari input pengguna: "Rp 12.500" -> 12500. */
    fun parse(s: String): Long = s.filter { it.isDigit() }.take(13).toLongOrNull() ?: 0L

    /**
     * Tombol nominal cepat untuk tunai: pecahan terdekat di atas sisa tagihan.
     * Contoh sisa 37.500 -> [38.000, 40.000, 50.000, 100.000]. "Uang pas" ditampilkan terpisah.
     */
    fun quickNominals(due: Long, max: Int = 4): List<Long> {
        if (due <= 0) return emptyList()
        val steps = longArrayOf(1_000, 2_000, 5_000, 10_000, 20_000, 50_000, 100_000)
        val out = sortedSetOf<Long>()
        for (step in steps) {
            val c = ceilTo(due, step)
            if (c > due) out.add(c)
        }
        // Untuk tagihan besar, tambahkan kelipatan 100.000 berikutnya.
        val big = ceilTo(due, 100_000)
        if (big > due) out.add(big) else out.add(due + 100_000)
        return out.take(max)
    }

    fun ceilTo(v: Long, step: Long): Long = ((v + step - 1) / step) * step

    /** Kembalian = tunai diterima - (total - non-tunai lunas). Tidak pernah negatif. */
    fun change(cashReceived: Long, total: Long, nonCashPaid: Long = 0): Long =
        maxOf(0L, cashReceived - (total - nonCashPaid))
}
