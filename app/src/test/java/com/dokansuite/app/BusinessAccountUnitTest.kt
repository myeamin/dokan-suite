package com.dokansuite.app

import com.dokansuite.app.data.DailyBusinessEntryEntity
import com.dokansuite.app.data.MonthlyStockEntity
import com.dokansuite.app.viewmodel.BusinessDateUtils
import com.dokansuite.app.viewmodel.DateFilterType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BusinessAccountUnitTest {

    @Test
    fun testCalculateSummaryWithoutStock() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "SALES", amountTaka = 5000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "SALES", amountTaka = 3000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "PURCHASE", amountTaka = 4000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "EXPENSE", expenseCategory = "ভাড়া", amountTaka = 1000L)
        )

        val summary = BusinessDateUtils.calculateSummary(entries, null)

        assertEquals(8000L, summary.totalSales)
        assertEquals(4000L, summary.totalPurchases)
        assertEquals(1000L, summary.totalExpenses)
        // Cash Difference = 8000 - 4000 - 1000 = 3000
        assertEquals(3000L, summary.cashDifference)
        assertNull(summary.netProfit)
        assertFalse(summary.hasStockValues)
    }

    @Test
    fun testCalculateSummaryWithStockProfit() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "SALES", amountTaka = 15000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "PURCHASE", amountTaka = 10000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "EXPENSE", expenseCategory = "বিদ্যুৎ", amountTaka = 1000L)
        )

        val stockEntity = MonthlyStockEntity(
            yearMonth = "2026-12",
            openingStockTaka = 50000L,
            closingStockTaka = 58000L
        )

        val summary = BusinessDateUtils.calculateSummary(entries, stockEntity)

        assertEquals(15000L, summary.totalSales)
        assertEquals(10000L, summary.totalPurchases)
        assertEquals(1000L, summary.totalExpenses)
        assertTrue(summary.hasStockValues)
        assertEquals(12000L, summary.netProfit)
    }

    @Test
    fun testCalculateSummaryWithStockLoss() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "SALES", amountTaka = 5000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "PURCHASE", amountTaka = 8000L),
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "EXPENSE", expenseCategory = "বেতন", amountTaka = 2000L)
        )

        val stockEntity = MonthlyStockEntity(
            yearMonth = "2026-12",
            openingStockTaka = 20000L,
            closingStockTaka = 21000L
        )

        val summary = BusinessDateUtils.calculateSummary(entries, stockEntity)

        assertEquals(5000L, summary.totalSales)
        assertEquals(8000L, summary.totalPurchases)
        assertEquals(2000L, summary.totalExpenses)
        assertTrue(summary.hasStockValues)
        assertEquals(-4000L, summary.netProfit)
    }

    @Test
    fun testUserScenarioCashFlowAndProfit() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "PURCHASE", amountTaka = 15000L, note = "প্রথম স্টক ক্রয়"),
            DailyBusinessEntryEntity(dateMillis = 2000L, entryType = "SALES", amountTaka = 1500L, note = "বিক্রি ১"),
            DailyBusinessEntryEntity(dateMillis = 3000L, entryType = "PURCHASE", amountTaka = 2500L, note = "দ্বিতীয় স্টক ক্রয়"),
            DailyBusinessEntryEntity(dateMillis = 4000L, entryType = "SALES", amountTaka = 3000L, note = "বিক্রি ২")
        )

        val summaryNoStock = BusinessDateUtils.calculateSummary(entries, null)
        assertEquals(4500L, summaryNoStock.totalSales)
        assertEquals(17500L, summaryNoStock.totalPurchases)
        assertEquals(0L, summaryNoStock.totalExpenses)
        assertEquals(-13000L, summaryNoStock.cashDifference)
        assertNull(summaryNoStock.netProfit)

        val newBusinessStockEntity = MonthlyStockEntity(
            yearMonth = "2026-12",
            openingStockTaka = 0L,
            closingStockTaka = 14500L
        )
        val summaryNewBusiness = BusinessDateUtils.calculateSummary(entries, newBusinessStockEntity)
        assertEquals(4500L, summaryNewBusiness.totalSales)
        assertEquals(17500L, summaryNewBusiness.totalPurchases)
        assertTrue(summaryNewBusiness.hasStockValues)
        assertEquals(1500L, summaryNewBusiness.netProfit)
    }

    @Test
    fun testStreamlinedSalesAndPurchaseModel() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "SALES", amountTaka = 6000L, note = "নগদ ও বাকি বিক্রি"),
            DailyBusinessEntryEntity(dateMillis = 2000L, entryType = "PURCHASE", amountTaka = 4000L, note = "পণ্য ক্রয়")
        )

        val summary = BusinessDateUtils.calculateSummary(entries, null)

        assertEquals(6000L, summary.totalSales)
        assertEquals(4000L, summary.totalPurchases)
        assertEquals(2000L, summary.cashDifference)
    }

    @Test
    fun testCalculateAllTimeCashAndNewEntryTypes() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "CASH_IN", amountTaka = 50000L, note = "প্রারম্ভিক নগদ"),
            DailyBusinessEntryEntity(dateMillis = 2000L, entryType = "SALES", amountTaka = 10000L),
            DailyBusinessEntryEntity(dateMillis = 3000L, entryType = "PURCHASE", amountTaka = 20000L),
            DailyBusinessEntryEntity(dateMillis = 4000L, entryType = "EXPENSE", amountTaka = 2000L),
            DailyBusinessEntryEntity(dateMillis = 5000L, entryType = "CASH_OUT", amountTaka = 5000L),
            DailyBusinessEntryEntity(dateMillis = 6000L, entryType = "SUPPLIER_PAYMENT", amountTaka = 3000L)
        )

        val allTimeCash = BusinessDateUtils.calculateAllTimeCash(entries)
        assertEquals(30000L, allTimeCash.cashInHand)
        assertEquals(50000L, allTimeCash.totalMoneyAdded)
        assertEquals(5000L, allTimeCash.totalMoneyWithdrawn)
    }

    @Test
    fun testCalculateAllTimeCash_excludesCustomerPaymentTransactions() {
        val entries = listOf(
            DailyBusinessEntryEntity(dateMillis = 1000L, entryType = "CASH_IN", amountTaka = 10000L, note = "প্রারম্ভিক নগদ"),
            DailyBusinessEntryEntity(dateMillis = 2000L, entryType = "PURCHASE", amountTaka = 5000L)
        )

        val summary = BusinessDateUtils.calculateAllTimeCash(entries)
        assertEquals(5000L, summary.cashInHand)
        assertEquals(0L, summary.totalSales)
    }

    @Test
    fun testCustomerPaymentsCannotAffectHishabTotals() {
        // Adding customer DUE or PAYMENT transactions (e.g. ৳20 বাকি, ৳10 জমা) without daily business entries
        // must not affect total sales (মোট বিক্রি) or cash in hand (হাতে নগদ) in হিসাব totals.
        val entries = emptyList<DailyBusinessEntryEntity>()
        val allTimeCash = BusinessDateUtils.calculateAllTimeCash(entries)
        val summary = BusinessDateUtils.calculateSummary(entries, null)

        assertEquals(0L, allTimeCash.totalSales)
        assertEquals(0L, allTimeCash.cashInHand)
        assertEquals(0L, summary.totalSales)
        assertEquals(0L, summary.cashDifference)
    }

    @Test
    fun testUserScenarioSalesPurchasesAndInvestment() {
        val entries = listOf(
            DailyBusinessEntryEntity(id = 1L, dateMillis = 1000L, entryType = "CASH_IN", amountTaka = 15000L),
            DailyBusinessEntryEntity(id = 2L, dateMillis = 2000L, entryType = "PURCHASE", amountTaka = 15000L),
            DailyBusinessEntryEntity(id = 3L, dateMillis = 3000L, entryType = "SALES", amountTaka = 5000L),
            DailyBusinessEntryEntity(id = 4L, dateMillis = 4000L, entryType = "PURCHASE", amountTaka = 3000L),
            DailyBusinessEntryEntity(id = 5L, dateMillis = 5000L, entryType = "SALES", amountTaka = 2000L),
            DailyBusinessEntryEntity(id = 6L, dateMillis = 6000L, entryType = "CASH_IN", amountTaka = 1000L),
            DailyBusinessEntryEntity(id = 7L, dateMillis = 6001L, entryType = "PURCHASE", amountTaka = 5000L)
        )

        val summary = BusinessDateUtils.calculateAllTimeCash(entries)

        assertEquals(16000L, summary.totalMoneyAdded)
        assertEquals(23000L, summary.totalPurchases)
        assertEquals(7000L, summary.totalSales)
        assertEquals(0L, summary.cashInHand)
    }

    @Test
    fun testDateFilterRanges() {
        val refTime = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 25, 14, 30, 0)
        }.timeInMillis

        // Test TODAY
        val todayRange = BusinessDateUtils.getFilterDateRange(DateFilterType.TODAY, null, refTime)
        assertNotNull(todayRange.label)
        assertEquals("গতকালের চেয়ে", todayRange.comparisonName)

        // Test YESTERDAY
        val yestRange = BusinessDateUtils.getFilterDateRange(DateFilterType.YESTERDAY, null, refTime)
        assertEquals("গত পরশুর চেয়ে", yestRange.comparisonName)

        // Test THIS_WEEK
        val weekRange = BusinessDateUtils.getFilterDateRange(DateFilterType.THIS_WEEK, null, refTime)
        assertEquals("গত সপ্তাহের চেয়ে", weekRange.comparisonName)

        // Test THIS_MONTH
        val monthRange = BusinessDateUtils.getFilterDateRange(DateFilterType.THIS_MONTH, null, refTime)
        assertEquals("গত মাসের চেয়ে", monthRange.comparisonName)

        // Test CUSTOM
        val customStart = Calendar.getInstance().apply { set(2025, Calendar.DECEMBER, 25, 0, 0, 0) }.timeInMillis
        val customEnd = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 5, 23, 59, 59) }.timeInMillis
        val customRange = BusinessDateUtils.getFilterDateRange(DateFilterType.CUSTOM, Pair(customStart, customEnd), refTime)
        assertEquals("পূর্ববর্তী সময়ের চেয়ে", customRange.comparisonName)
        assertTrue(customRange.label.contains("–"))
    }
}
