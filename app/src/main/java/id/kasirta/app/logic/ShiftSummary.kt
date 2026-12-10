package id.kasirta.app.logic

import id.kasirta.app.data.CashKind
import id.kasirta.app.data.CashMovement
import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.PayStatus
import id.kasirta.app.data.PaymentRow
import id.kasirta.app.data.Txn
import id.kasirta.app.data.TxnStatus

data class MethodTotal(val method: String, val count: Int, val amount: Long)

data class ShiftSummary(
    val openingCash: Long,
    val cashSales: Long,
    val cashIn: Long,
    val cashOut: Long,
    val txnCount: Int,
    val grossSales: Long,
    val discounts: Long,
    val netSales: Long,
    val byMethod: List<MethodTotal>,
    val pendingCount: Int,
    val pendingAmount: Long,
    val voidCount: Int,
    val voidAmount: Long,
) {
    /** Kas seharusnya = modal awal + penjualan tunai + kas masuk - kas keluar. */
    val expectedCash: Long get() = openingCash + cashSales + cashIn - cashOut
    val avgTicket: Long get() = if (txnCount == 0) 0 else netSales / txnCount

    companion object {
        fun compute(
            openingCash: Long,
            txns: List<Txn>,
            payments: List<PaymentRow>,
            moves: List<CashMovement>,
        ): ShiftSummary {
            val paid = txns.filter { it.status == TxnStatus.LUNAS }
            val okPayments = payments.filter { it.status == PayStatus.LUNAS && it.txnStatus == TxnStatus.LUNAS }
            val byMethod = okPayments.groupBy { it.method }.map { (m, list) ->
                MethodTotal(m, list.map { it.transactionId }.distinct().size, list.sumOf { it.amount })
            }.sortedByDescending { it.amount }
            val pending = txns.filter { it.status == TxnStatus.MENUNGGU }
            val voids = txns.filter { it.status == TxnStatus.VOID }
            return ShiftSummary(
                openingCash = openingCash,
                cashSales = okPayments.filter { it.method == PayMethod.TUNAI }.sumOf { it.amount },
                cashIn = moves.filter { it.kind == CashKind.MASUK }.sumOf { it.amount },
                cashOut = moves.filter { it.kind == CashKind.KELUAR }.sumOf { it.amount },
                txnCount = paid.size,
                grossSales = paid.sumOf { it.subtotal },
                discounts = paid.sumOf { it.discount },
                netSales = paid.sumOf { it.total },
                byMethod = byMethod,
                pendingCount = pending.size,
                pendingAmount = pending.sumOf { it.total },
                voidCount = voids.size,
                voidAmount = voids.sumOf { it.total },
            )
        }
    }
}

/** Pecahan uang untuk hitung laci saat tutup shift. */
val DENOMINATIONS = listOf(100_000L, 50_000L, 20_000L, 10_000L, 5_000L, 2_000L, 1_000L)
