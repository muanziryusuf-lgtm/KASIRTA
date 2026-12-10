package id.kasirta.app.logic

import id.kasirta.app.data.CashKind
import id.kasirta.app.data.CashMovement
import id.kasirta.app.data.PayMethod
import id.kasirta.app.data.PayStatus
import id.kasirta.app.data.PaymentRow
import id.kasirta.app.data.Txn
import id.kasirta.app.data.TxnStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    @Test fun formatRupiah() {
        assertEquals("Rp1.245.500", Money.rp(1_245_500))
        assertEquals("0", Money.plain(0))
        assertEquals("−Rp5.000", Money.rp(-5_000))
    }

    @Test fun parseIgnoresNonDigits() {
        assertEquals(12_500L, Money.parse("Rp 12.500"))
        assertEquals(0L, Money.parse(""))
    }

    @Test fun quickNominalsAboveDue() {
        // Contoh di dokumen konsep: sisa 37.500 -> 40.000, 50.000, 100.000
        val q = Money.quickNominals(37_500)
        assertEquals(listOf(38_000L, 40_000L, 50_000L, 100_000L), q)
        assertTrue(Money.quickNominals(100_000).all { it > 100_000 })
        assertTrue(Money.quickNominals(0).isEmpty())
    }

    @Test fun changeFormula() {
        assertEquals(12_500L, Money.change(50_000, 37_500))
        assertEquals(0L, Money.change(30_000, 37_500))
        // Split: total 125.000, QRIS 50.000 lunas, tunai 100.000 -> kembali 25.000
        assertEquals(25_000L, Money.change(100_000, 125_000, 50_000))
    }

    private fun txn(id: String, total: Long, status: String) = Txn(
        id = id, receiptNo = id, shiftId = "s", cashierName = "Rina", subtotal = total, discount = 0,
        total = total, status = status, createdAt = 0,
    )

    @Test fun shiftSummaryExpectedCash() {
        val txns = listOf(
            txn("a", 20_000, TxnStatus.LUNAS),
            txn("b", 30_000, TxnStatus.LUNAS),
            txn("c", 15_000, TxnStatus.VOID),
            txn("d", 40_000, TxnStatus.MENUNGGU),
        )
        val pays = listOf(
            PaymentRow("a", PayMethod.TUNAI, 20_000, PayStatus.LUNAS, TxnStatus.LUNAS),
            PaymentRow("b", PayMethod.QRIS_STATIS, 30_000, PayStatus.LUNAS, TxnStatus.LUNAS),
            PaymentRow("c", PayMethod.TUNAI, 15_000, PayStatus.DIBATALKAN, TxnStatus.VOID),
            PaymentRow("d", PayMethod.QRIS_STATIS, 40_000, PayStatus.MENUNGGU, TxnStatus.MENUNGGU),
        )
        val moves = listOf(
            CashMovement("m1", "s", CashKind.KELUAR, 5_000, "es batu", 0),
            CashMovement("m2", "s", CashKind.MASUK, 10_000, "tambah receh", 0),
        )
        val s = ShiftSummary.compute(100_000, txns, pays, moves)
        assertEquals(20_000L, s.cashSales)
        assertEquals(100_000L + 20_000 + 10_000 - 5_000, s.expectedCash)
        assertEquals(2, s.txnCount)
        assertEquals(50_000L, s.netSales)
        assertEquals(1, s.pendingCount)
        assertEquals(1, s.voidCount)
    }

    @Test fun receiptColumnsFit() {
        val line = ReceiptFormatter.lr("TOTAL", "Rp1.245.500", 32)
        assertEquals(32, line.length)
        val wrapped = ReceiptFormatter.wrap("Nasi goreng spesial telur dadar ekstra pedas level lima", 32)
        assertTrue(wrapped.all { it.length <= 32 })
    }
}
