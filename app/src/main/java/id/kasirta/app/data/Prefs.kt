package id.kasirta.app.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Pengaturan toko dan perangkat, disimpan lokal. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("kasirta", Context.MODE_PRIVATE)

    var storeName: String
        get() = sp.getString("storeName", "Toko Saya")!!
        set(v) = sp.edit().putString("storeName", v).apply()
    var storeAddress: String
        get() = sp.getString("storeAddress", "")!!
        set(v) = sp.edit().putString("storeAddress", v).apply()
    var storeWa: String
        get() = sp.getString("storeWa", "")!!
        set(v) = sp.edit().putString("storeWa", v).apply()
    var receiptFooter: String
        get() = sp.getString("receiptFooter", "Terima kasih, sampai jumpa lagi!")!!
        set(v) = sp.edit().putString("receiptFooter", v).apply()

    /** Kode outlet untuk nomor struk, mis. WMK -> WMK-261210-0001. */
    var outletCode: String
        get() = sp.getString("outletCode", "KSR")!!
        set(v) = sp.edit().putString("outletCode", v.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(6).ifEmpty { "KSR" }).apply()

    var supervisorPin: String
        get() = sp.getString("supervisorPin", "1234")!!
        set(v) = sp.edit().putString("supervisorPin", v).apply()
    var ownerPin: String
        get() = sp.getString("ownerPin", "0000")!!
        set(v) = sp.edit().putString("ownerPin", v).apply()
    val pinsAreDefault: Boolean get() = supervisorPin == "1234" || ownerPin == "0000"

    var lastCashier: String
        get() = sp.getString("lastCashier", "")!!
        set(v) = sp.edit().putString("lastCashier", v).apply()

    var printerAddress: String?
        get() = sp.getString("printerAddress", null)
        set(v) = sp.edit().putString("printerAddress", v).apply()
    var printerName: String?
        get() = sp.getString("printerName", null)
        set(v) = sp.edit().putString("printerName", v).apply()
    /** Lebar kertas: 58 mm (32 kolom) atau 80 mm (48 kolom). */
    var paperWidth: Int
        get() = sp.getInt("paperWidth", 58)
        set(v) = sp.edit().putInt("paperWidth", v).apply()

    val deviceId: String
        get() = sp.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
            sp.edit().putString("deviceId", it).apply()
        }

    /** Nomor struk berformat OUTLET-YYMMDD-NNNN, urut per hari di perangkat ini. */
    @Synchronized
    fun nextReceiptNo(now: Long = System.currentTimeMillis()): String {
        val day = SimpleDateFormat("yyMMdd", Locale.ROOT).format(Date(now))
        val n = if (sp.getString("receiptDay", "") == day) sp.getInt("receiptSeq", 0) + 1 else 1
        sp.edit().putString("receiptDay", day).putInt("receiptSeq", n).commit()
        return "$outletCode-$day-${n.toString().padStart(4, '0')}"
    }
}
