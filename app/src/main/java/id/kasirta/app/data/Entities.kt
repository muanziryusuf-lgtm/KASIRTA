package id.kasirta.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Semua nominal disimpan dalam rupiah utuh (Long), tanpa desimal. */

@Entity(tableName = "products", indices = [Index("barcode")])
data class Product(
    @PrimaryKey val id: String,
    val name: String,
    val price: Long,
    val stock: Int,
    val barcode: String? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "shifts")
data class Shift(
    @PrimaryKey val id: String,
    val cashierName: String,
    val deviceId: String,
    val openedAt: Long,
    val openingCash: Long,
    val closedAt: Long? = null,
    val countedCash: Long? = null,
    val expectedCash: Long? = null,
    val difference: Long? = null,
    val note: String? = null,
    val approvedBy: String? = null,
)

object TxnStatus {
    const val LUNAS = "lunas"
    const val MENUNGGU = "menunggu"
    const val VOID = "void"
    const val GAGAL = "gagal"
}

@Entity(tableName = "transactions", indices = [Index("shiftId"), Index("createdAt")])
data class Txn(
    @PrimaryKey val id: String,
    val receiptNo: String,
    val shiftId: String,
    val cashierName: String,
    val subtotal: Long,
    val discount: Long,
    val total: Long,
    val status: String,
    val createdAt: Long,
    val voidReason: String? = null,
    val voidedAt: Long? = null,
    val voidApprovedBy: String? = null,
    val synced: Boolean = false,
)

@Entity(tableName = "transaction_items", indices = [Index("transactionId")])
data class TxnItem(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val transactionId: String,
    val productId: String?,
    val name: String,
    val qty: Int,
    val price: Long,
    val discount: Long = 0,
    val kind: String = "barang",
)

object PayMethod {
    const val TUNAI = "tunai"
    const val QRIS_STATIS = "qris_statis"

    fun label(m: String) = when (m) {
        TUNAI -> "Tunai"
        QRIS_STATIS -> "QRIS"
        else -> m
    }
}

object PayStatus {
    const val MENUNGGU = "menunggu"
    const val LUNAS = "lunas"
    const val GAGAL = "gagal"
    const val DIBATALKAN = "dibatalkan"
}

@Entity(tableName = "payments", indices = [Index("transactionId")])
data class Payment(
    @PrimaryKey val id: String,
    val transactionId: String,
    val method: String,
    /** Nominal yang dipakai untuk melunasi tagihan. */
    val amount: Long,
    /** Uang tunai yang diterima dari pembeli (hanya tunai). */
    val received: Long,
    val change: Long,
    val status: String,
    val externalRef: String? = null,
    val mdrFee: Long = 0,
    val paidAt: Long,
)

object CashKind {
    const val MASUK = "masuk"
    const val KELUAR = "keluar"
}

@Entity(tableName = "cash_movements", indices = [Index("shiftId")])
data class CashMovement(
    @PrimaryKey val id: String,
    val shiftId: String,
    val kind: String,
    val amount: Long,
    val note: String,
    val createdAt: Long,
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actor: String,
    val action: String,
    val objectId: String?,
    val detail: String,
    val approvedBy: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
