package id.kasirta.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class PaymentRow(
    val transactionId: String,
    val method: String,
    val amount: Long,
    val status: String,
    val txnStatus: String,
)

@Dao
interface KasirDao {
    // ---------- Produk ----------
    @Query("SELECT * FROM products WHERE active = 1 ORDER BY name COLLATE NOCASE")
    fun observeProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE active = 1 AND barcode = :code LIMIT 1")
    suspend fun productByBarcode(code: String): Product?

    @Upsert
    suspend fun upsertProduct(p: Product)

    @Query("UPDATE products SET active = 0 WHERE id = :id")
    suspend fun deactivateProduct(id: String)

    @Query("UPDATE products SET stock = stock + :delta WHERE id = :id")
    suspend fun adjustStock(id: String, delta: Int)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun productCount(): Int

    // ---------- Shift ----------
    @Query("SELECT * FROM shifts WHERE closedAt IS NULL ORDER BY openedAt DESC LIMIT 1")
    fun observeOpenShift(): Flow<Shift?>

    @Query("SELECT * FROM shifts WHERE id = :id")
    suspend fun shift(id: String): Shift?

    @Insert
    suspend fun insertShift(s: Shift)

    @Update
    suspend fun updateShift(s: Shift)

    // ---------- Transaksi ----------
    @Query("SELECT * FROM transactions WHERE shiftId = :shiftId ORDER BY createdAt DESC")
    fun observeTxnsForShift(shiftId: String): Flow<List<Txn>>

    @Query("SELECT * FROM transactions ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentTxns(limit: Int): Flow<List<Txn>>

    @Query("SELECT * FROM transactions WHERE createdAt >= :from ORDER BY createdAt DESC")
    fun observeTxnsSince(from: Long): Flow<List<Txn>>

    @Query("SELECT * FROM transactions WHERE status = 'menunggu' ORDER BY createdAt")
    fun observePendingTxns(): Flow<List<Txn>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun txn(id: String): Txn?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeTxn(id: String): Flow<Txn?>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :id ORDER BY rowId")
    suspend fun items(id: String): List<TxnItem>

    @Query("SELECT * FROM payments WHERE transactionId = :id ORDER BY paidAt")
    suspend fun payments(id: String): List<Payment>

    @Query("SELECT * FROM payments WHERE transactionId = :id ORDER BY paidAt")
    fun observePayments(id: String): Flow<List<Payment>>

    @Query(
        """
        SELECT p.transactionId, p.method, p.amount, p.status, t.status AS txnStatus
        FROM payments p JOIN transactions t ON t.id = p.transactionId
        WHERE t.shiftId = :shiftId
        """
    )
    fun observePaymentRows(shiftId: String): Flow<List<PaymentRow>>

    @Insert
    suspend fun insertTxn(t: Txn)

    @Update
    suspend fun updateTxn(t: Txn)

    @Insert
    suspend fun insertItems(items: List<TxnItem>)

    @Insert
    suspend fun insertPayment(p: Payment)

    @Update
    suspend fun updatePayment(p: Payment)

    // ---------- Kas keluar / masuk ----------
    @Query("SELECT * FROM cash_movements WHERE shiftId = :shiftId ORDER BY createdAt DESC")
    fun observeCashMovements(shiftId: String): Flow<List<CashMovement>>

    @Insert
    suspend fun insertCashMovement(m: CashMovement)

    // ---------- Audit ----------
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(a: AuditLog)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT :limit")
    fun observeAudit(limit: Int): Flow<List<AuditLog>>

    // ---------- Operasi gabungan ----------
    @Transaction
    suspend fun saveSale(t: Txn, items: List<TxnItem>, payment: Payment) {
        insertTxn(t)
        insertItems(items)
        insertPayment(payment)
        items.forEach { it.productId?.let { pid -> adjustStock(pid, -it.qty) } }
    }

    @Transaction
    suspend fun voidSale(t: Txn, payments: List<Payment>, items: List<TxnItem>, log: AuditLog) {
        updateTxn(t)
        payments.forEach { updatePayment(it.copy(status = PayStatus.DIBATALKAN)) }
        items.forEach { it.productId?.let { pid -> adjustStock(pid, it.qty) } }
        insertAudit(log)
    }
}
