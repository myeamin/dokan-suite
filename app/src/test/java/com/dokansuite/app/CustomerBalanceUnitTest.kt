package com.dokansuite.app

import com.dokansuite.app.data.BalanceCalculator
import com.dokansuite.app.data.CustomerWithBalance
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerBalanceUnitTest {

    @Test
    fun testCustomerBalancesSummaryCalculation() {
        // Balances: +850, +1000 and -1000
        val customers = listOf(
            CustomerWithBalance(
                id = 1L,
                name = "Customer 1",
                createdAt = 1000L,
                totalDue = 850L,
                totalPayment = 0L,
                lastTransactionDate = 1000L
            ),
            CustomerWithBalance(
                id = 2L,
                name = "Customer 2",
                createdAt = 1000L,
                totalDue = 1000L,
                totalPayment = 0L,
                lastTransactionDate = 1000L
            ),
            CustomerWithBalance(
                id = 3L,
                name = "Customer 3",
                createdAt = 1000L,
                totalDue = 0L,
                totalPayment = 1000L,
                lastTransactionDate = 1000L
            )
        )

        val summary = BalanceCalculator.calculateSummary(customers)

        // Verify numeric values: পাবো = 1850, দেবো = 1000
        assertEquals(1850L, summary.totalReceivable)
        assertEquals(1000L, summary.totalPayable)

        // Verify Bangla formatted strings: পাবো ৳১,৮৫০ and দেবো ৳১,০০০
        val formattedPabo = BanglaUtils.formatTaka(summary.totalReceivable)
        val formattedDebo = BanglaUtils.formatTaka(summary.totalPayable)

        assertEquals("৳ ১,৮৫০", formattedPabo)
        assertEquals("৳ ১,০০০", formattedDebo)
    }
}
