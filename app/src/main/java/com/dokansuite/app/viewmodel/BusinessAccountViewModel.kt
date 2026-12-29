package com.dokansuite.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.DailyBusinessEntryEntity
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.MonthlyStockEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DateFilterType(val title: String) {
    TODAY("আজ"),
    YESTERDAY("গতকাল"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    CUSTOM("তারিখ বাছাই")
}

data class FilterDateRange(
    val startMillis: Long,
    val endMillis: Long,
    val label: String,
    val comparisonName: String,
    val prevStartMillis: Long,
    val prevEndMillis: Long,
    val yearMonthKey: String
)

data class BusinessSummary(
    val totalSales: Long = 0L,
    val totalPurchases: Long = 0L,
    val totalExpenses: Long = 0L,
    val totalCashIn: Long = 0L,
    val totalCashOut: Long = 0L,
    val cashDifference: Long = 0L,
    val openingStock: Long? = null,
    val closingStock: Long? = null,
    val netProfit: Long? = null,
    val hasStockValues: Boolean = false
) {
    val calculatedValue: Long
        get() = netProfit ?: cashDifference
}

data class PeriodComparison(
    val diffSales: Long,
    val isIncrease: Boolean,
    val isNoChange: Boolean,
    val hasPreviousData: Boolean,
    val percentageText: String?
)

data class ChartBarData(
    val label: String,
    val sales: Long,
    val purchases: Long,
    val expenses: Long = 0L
)

data class AllTimeCashSummary(
    val totalMoneyAdded: Long = 0L,
    val openingCash: Long = 0L,
    val additionalMoneyAdded: Long = 0L,
    val totalPurchases: Long = 0L,
    val totalSales: Long = 0L,
    val cashInHand: Long = 0L,
    val totalMoneyWithdrawn: Long = 0L,
    val totalOldExpensesAndPayments: Long = 0L
)

object BusinessDateUtils {

    fun formatDateRangeLabel(startMillis: Long, endMillis: Long): String {
        val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val endCal = Calendar.getInstance().apply { timeInMillis = endMillis }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        val sDay = startCal.get(Calendar.DAY_OF_MONTH)
        val sMonth = startCal.get(Calendar.MONTH)
        val sYear = startCal.get(Calendar.YEAR)

        val eDay = endCal.get(Calendar.DAY_OF_MONTH)
        val eMonth = endCal.get(Calendar.MONTH)
        val eYear = endCal.get(Calendar.YEAR)

        // Single Day
        if (sDay == eDay && sMonth == eMonth && sYear == eYear) {
            val pattern = if (sYear == currentYear) "dd MMMM" else "dd MMMM yyyy"
            val sdf = SimpleDateFormat(pattern, Locale.forLanguageTag("bn-BD"))
            return BanglaUtils.toBanglaNumber(sdf.format(Date(startMillis)))
        }

        // Range across dates
        val sPattern = if (sYear == currentYear && sYear == eYear) "dd MMMM" else "dd MMMM yyyy"
        val ePattern = if (eYear == currentYear) "dd MMMM" else "dd MMMM yyyy"

        val sSdf = SimpleDateFormat(sPattern, Locale.forLanguageTag("bn-BD"))
        val eSdf = SimpleDateFormat(ePattern, Locale.forLanguageTag("bn-BD"))

        val startStr = BanglaUtils.toBanglaNumber(sSdf.format(Date(startMillis)))
        val endStr = BanglaUtils.toBanglaNumber(eSdf.format(Date(endMillis)))

        return "$startStr – $endStr"
    }

    fun getFilterDateRange(
        filterType: DateFilterType,
        customRange: Pair<Long, Long>?,
        referenceTime: Long = System.currentTimeMillis()
    ): FilterDateRange {
        val cal = Calendar.getInstance(Locale.getDefault()).apply { timeInMillis = referenceTime }

        return when (filterType) {
            DateFilterType.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis

                // Previous period: Yesterday
                val prevCal = cal.clone() as Calendar
                prevCal.add(Calendar.DAY_OF_MONTH, -1)
                prevCal.set(Calendar.HOUR_OF_DAY, 0)
                prevCal.set(Calendar.MINUTE, 0)
                prevCal.set(Calendar.SECOND, 0)
                prevCal.set(Calendar.MILLISECOND, 0)
                val prevStart = prevCal.timeInMillis

                prevCal.set(Calendar.HOUR_OF_DAY, 23)
                prevCal.set(Calendar.MINUTE, 59)
                prevCal.set(Calendar.SECOND, 59)
                prevCal.set(Calendar.MILLISECOND, 999)
                val prevEnd = prevCal.timeInMillis

                val yearMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
                val label = formatDateRangeLabel(start, end)

                FilterDateRange(start, end, label, "গতকালের চেয়ে", prevStart, prevEnd, yearMonthKey)
            }

            DateFilterType.YESTERDAY -> {
                cal.add(Calendar.DAY_OF_MONTH, -1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis

                // Previous period: Day before yesterday
                val prevCal = cal.clone() as Calendar
                prevCal.add(Calendar.DAY_OF_MONTH, -1)
                prevCal.set(Calendar.HOUR_OF_DAY, 0)
                prevCal.set(Calendar.MINUTE, 0)
                prevCal.set(Calendar.SECOND, 0)
                prevCal.set(Calendar.MILLISECOND, 0)
                val prevStart = prevCal.timeInMillis

                prevCal.set(Calendar.HOUR_OF_DAY, 23)
                prevCal.set(Calendar.MINUTE, 59)
                prevCal.set(Calendar.SECOND, 59)
                prevCal.set(Calendar.MILLISECOND, 999)
                val prevEnd = prevCal.timeInMillis

                val yearMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
                val label = formatDateRangeLabel(start, end)

                FilterDateRange(start, end, label, "গত পরশুর চেয়ে", prevStart, prevEnd, yearMonthKey)
            }

            DateFilterType.THIS_WEEK -> {
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
                val daysSinceSaturday = (dayOfWeek - Calendar.SATURDAY + 7) % 7
                cal.add(Calendar.DAY_OF_MONTH, -daysSinceSaturday)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                val endCal = cal.clone() as Calendar
                endCal.add(Calendar.DAY_OF_MONTH, 6)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)
                val end = endCal.timeInMillis

                // Number of days elapsed in this week so far
                val elapsedDays = daysSinceSaturday + 1

                // Previous week comparison: same number of elapsed days in previous week
                val prevStartCal = cal.clone() as Calendar
                prevStartCal.add(Calendar.WEEK_OF_YEAR, -1)
                val prevStart = prevStartCal.timeInMillis

                val prevEndCal = prevStartCal.clone() as Calendar
                prevEndCal.add(Calendar.DAY_OF_MONTH, elapsedDays - 1)
                prevEndCal.set(Calendar.HOUR_OF_DAY, 23)
                prevEndCal.set(Calendar.MINUTE, 59)
                prevEndCal.set(Calendar.SECOND, 59)
                prevEndCal.set(Calendar.MILLISECOND, 999)
                val prevEnd = prevEndCal.timeInMillis

                val yearMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
                val label = formatDateRangeLabel(start, end)

                FilterDateRange(start, end, label, "গত সপ্তাহের চেয়ে", prevStart, prevEnd, yearMonthKey)
            }

            DateFilterType.THIS_MONTH -> {
                val todayDay = cal.get(Calendar.DAY_OF_MONTH)

                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, maxDay)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis

                // Previous month comparison: same number of days (1 to todayDay) in previous month
                val prevStartCal = cal.clone() as Calendar
                prevStartCal.add(Calendar.MONTH, -1)
                prevStartCal.set(Calendar.DAY_OF_MONTH, 1)
                prevStartCal.set(Calendar.HOUR_OF_DAY, 0)
                prevStartCal.set(Calendar.MINUTE, 0)
                prevStartCal.set(Calendar.SECOND, 0)
                prevStartCal.set(Calendar.MILLISECOND, 0)
                val prevStart = prevStartCal.timeInMillis

                val prevMaxDay = prevStartCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val prevCompareDay = minOf(todayDay, prevMaxDay)
                val prevEndCal = prevStartCal.clone() as Calendar
                prevEndCal.set(Calendar.DAY_OF_MONTH, prevCompareDay)
                prevEndCal.set(Calendar.HOUR_OF_DAY, 23)
                prevEndCal.set(Calendar.MINUTE, 59)
                prevEndCal.set(Calendar.SECOND, 59)
                prevEndCal.set(Calendar.MILLISECOND, 999)
                val prevEnd = prevEndCal.timeInMillis

                val yearMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
                val label = formatDateRangeLabel(start, end)

                FilterDateRange(start, end, label, "গত মাসের চেয়ে", prevStart, prevEnd, yearMonthKey)
            }

            DateFilterType.CUSTOM -> {
                val sMillis = customRange?.first ?: referenceTime
                val eMillis = customRange?.second ?: referenceTime

                val startCal = Calendar.getInstance().apply { timeInMillis = sMillis }
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)
                val start = startCal.timeInMillis

                val endCal = Calendar.getInstance().apply { timeInMillis = eMillis }
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)
                val end = endCal.timeInMillis

                // Duration in milliseconds
                val durationMs = end - start + 1L

                val prevEnd = start - 1L
                val prevStart = prevEnd - durationMs + 1L

                val yearMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
                val label = formatDateRangeLabel(start, end)

                FilterDateRange(start, end, label, "পূর্ববর্তী সময়ের চেয়ে", prevStart, prevEnd, yearMonthKey)
            }
        }
    }

    fun calculateSummary(
        entries: List<DailyBusinessEntryEntity>,
        stockEntity: MonthlyStockEntity?
    ): BusinessSummary {
        var sales = 0L
        var purchases = 0L
        var expenses = 0L
        var cashIn = 0L
        var cashOut = 0L

        for (e in entries) {
            when (e.entryType) {
                "SALES" -> sales += e.amountTaka
                "PURCHASE" -> purchases += e.amountTaka
                "EXPENSE" -> expenses += e.amountTaka
                "CASH_IN" -> cashIn += e.amountTaka
                "CASH_OUT" -> cashOut += e.amountTaka
            }
        }

        val cashDiff = sales - purchases - expenses
        val openStock = stockEntity?.openingStockTaka
        val closeStock = stockEntity?.closingStockTaka

        val hasStock = openStock != null && closeStock != null
        val netProfit = if (hasStock) {
            sales - (openStock + purchases - closeStock) - expenses
        } else {
            null
        }

        return BusinessSummary(
            totalSales = sales,
            totalPurchases = purchases,
            totalExpenses = expenses,
            totalCashIn = cashIn,
            totalCashOut = cashOut,
            cashDifference = cashDiff,
            openingStock = openStock,
            closingStock = closeStock,
            netProfit = netProfit,
            hasStockValues = hasStock
        )
    }

    fun calculateAllTimeCash(
        entries: List<DailyBusinessEntryEntity>,
        transactions: List<com.dokansuite.app.data.TransactionEntity>
    ): AllTimeCashSummary {
        data class CashEvent(
            val timestamp: Long,
            val id: Long,
            val type: String,
            val amount: Long,
            val note: String?
        )

        val events = mutableListOf<CashEvent>()
        for (e in entries) {
            events.add(CashEvent(e.dateMillis, e.id, e.entryType, e.amountTaka, e.note))
        }
        for (tx in transactions) {
            if (tx.type == "PAYMENT") {
                events.add(CashEvent(tx.dateMillis, tx.id, "PAYMENT", tx.amountTaka, tx.note))
            }
        }
        events.sortWith(compareBy<CashEvent> { it.timestamp }.thenBy { it.id })

        var totalMoneyAdded = 0L
        var openingCash = 0L
        var additionalMoneyAdded = 0L
        var totalPurchases = 0L
        var totalSales = 0L
        var totalMoneyWithdrawn = 0L
        var totalOldExpensesAndPayments = 0L

        val cashInEntries = events.filter { it.type == "CASH_IN" }
        if (cashInEntries.isNotEmpty()) {
            val openingEntry = cashInEntries.find { it.note?.contains("প্রারম্ভিক") == true } ?: cashInEntries.first()
            openingCash = openingEntry.amount
            totalMoneyAdded = cashInEntries.sumOf { it.amount }
            additionalMoneyAdded = totalMoneyAdded - openingCash
        }

        var investmentCashPool = 0L
        var salesCashPool = 0L

        for (ev in events) {
            when (ev.type) {
                "CASH_IN" -> {
                    investmentCashPool += ev.amount
                }
                "SALES" -> {
                    totalSales += ev.amount
                    salesCashPool += ev.amount
                }
                "PAYMENT" -> {
                    totalSales += ev.amount
                    salesCashPool += ev.amount
                }
                "PURCHASE" -> {
                    totalPurchases += ev.amount
                    val paidFromInvestment = minOf(ev.amount, maxOf(0L, investmentCashPool))
                    investmentCashPool -= paidFromInvestment

                    val remainingForSales = ev.amount - paidFromInvestment
                    val paidFromSales = minOf(remainingForSales, maxOf(0L, salesCashPool))
                    salesCashPool -= paidFromSales
                }
                "EXPENSE", "SUPPLIER_PAYMENT" -> {
                    totalOldExpensesAndPayments += ev.amount
                    val fromSales = minOf(ev.amount, maxOf(0L, salesCashPool))
                    salesCashPool -= fromSales
                    val remaining = ev.amount - fromSales
                    investmentCashPool -= remaining
                }
                "CASH_OUT" -> {
                    totalMoneyWithdrawn += ev.amount
                    val fromSales = minOf(ev.amount, maxOf(0L, salesCashPool))
                    salesCashPool -= fromSales
                    val remaining = ev.amount - fromSales
                    investmentCashPool -= remaining
                }
            }
        }

        val cashInHand = investmentCashPool + salesCashPool

        return AllTimeCashSummary(
            totalMoneyAdded = totalMoneyAdded,
            openingCash = openingCash,
            additionalMoneyAdded = additionalMoneyAdded,
            totalPurchases = totalPurchases,
            totalSales = totalSales,
            cashInHand = cashInHand,
            totalMoneyWithdrawn = totalMoneyWithdrawn,
            totalOldExpensesAndPayments = totalOldExpensesAndPayments
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BusinessAccountViewModel(application: Application) : AndroidViewModel(application) {
    private val database = DokanDatabase.getDatabase(application)
    private val dailyBusinessDao = database.dailyBusinessDao()
    private val monthlyStockDao = database.monthlyStockDao()
    private val transactionDao = database.transactionDao()

    val allTimeCashSummary: StateFlow<AllTimeCashSummary> = combine(
        dailyBusinessDao.getAllEntriesFlow(),
        transactionDao.getAllTransactionsFlow()
    ) { entries, txs ->
        BusinessDateUtils.calculateAllTimeCash(entries, txs)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AllTimeCashSummary())

    fun setOpeningCashBalance(amount: Long, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val entries = dailyBusinessDao.getAllEntries()
            val openingEntry = entries.find { it.entryType == "CASH_IN" && (it.note == "প্রারম্ভিক নগদ" || it.note?.contains("প্রারম্ভিক") == true) }
            if (openingEntry != null) {
                dailyBusinessDao.updateEntry(openingEntry.copy(amountTaka = amount))
            } else {
                val earliestMillis = entries.minOfOrNull { it.dateMillis } ?: System.currentTimeMillis()
                dailyBusinessDao.insertEntry(
                    DailyBusinessEntryEntity(
                        dateMillis = earliestMillis,
                        entryType = "CASH_IN",
                        amountTaka = amount,
                        note = "প্রারম্ভিক নগদ"
                    )
                )
            }
            onComplete()
        }
    }

    fun addPurchaseWithShortfall(
        dateMillis: Long,
        amountTaka: Long,
        note: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentCash = allTimeCashSummary.value.cashInHand
            val shortfall = amountTaka - currentCash
            if (shortfall > 0) {
                dailyBusinessDao.insertEntry(
                    DailyBusinessEntryEntity(
                        dateMillis = dateMillis,
                        entryType = "CASH_IN",
                        amountTaka = shortfall,
                        note = "মাল কেনাকাটায় ঘাটতি সমন্বয় (নিজের টাকা)"
                    )
                )
            }
            dailyBusinessDao.insertEntry(
                DailyBusinessEntryEntity(
                    dateMillis = dateMillis,
                    entryType = "PURCHASE",
                    amountTaka = amountTaka,
                    note = note?.ifBlank { null }
                )
            )
            onComplete()
        }
    }

    fun handlePurchaseWithShortfall(
        dateMillis: Long,
        amountTaka: Long,
        note: String?,
        coverWithOwnMoney: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentCash = allTimeCashSummary.value.cashInHand
            if (coverWithOwnMoney && amountTaka > currentCash) {
                val shortfall = amountTaka - currentCash
                dailyBusinessDao.insertEntry(
                    DailyBusinessEntryEntity(
                        dateMillis = dateMillis,
                        entryType = "CASH_IN",
                        amountTaka = shortfall,
                        note = "মাল কেনাকাটায় ঘাটতি সমন্বয় (নিজের টাকা)"
                    )
                )
            }
            val cashToPay = if (coverWithOwnMoney) amountTaka else minOf(amountTaka, maxOf(0L, currentCash))
            val purchaseNote = if (!coverWithOwnMoney && amountTaka > currentCash) {
                val duePart = amountTaka - cashToPay
                listOfNotNull(note?.ifBlank { null }, "সাপ্লায়ার বাকি: ${BanglaUtils.formatTaka(duePart)}").joinToString(" - ")
            } else {
                note?.ifBlank { null }
            }

            dailyBusinessDao.insertEntry(
                DailyBusinessEntryEntity(
                    dateMillis = dateMillis,
                    entryType = "PURCHASE",
                    amountTaka = amountTaka,
                    note = purchaseNote
                )
            )
            onComplete()
        }
    }

    private val _selectedFilter = MutableStateFlow(DateFilterType.TODAY)
    val selectedFilter: StateFlow<DateFilterType> = _selectedFilter.asStateFlow()

    private val _customRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customRange: StateFlow<Pair<Long, Long>?> = _customRange.asStateFlow()

    val currentDateRange: StateFlow<FilterDateRange> = combine(_selectedFilter, _customRange) { filter, range ->
        BusinessDateUtils.getFilterDateRange(filter, range)
    }.flowOn(Dispatchers.Default)
     .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BusinessDateUtils.getFilterDateRange(DateFilterType.TODAY, null)
    )

    val currentEntries: StateFlow<List<DailyBusinessEntryEntity>> = currentDateRange.flatMapLatest { range ->
        dailyBusinessDao.getEntriesBetween(range.startMillis, range.endMillis)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentStock: StateFlow<MonthlyStockEntity?> = currentDateRange.flatMapLatest { range ->
        monthlyStockDao.getStockForMonthFlow(range.yearMonthKey)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentSummary: StateFlow<BusinessSummary> = combine(currentEntries, currentStock) { entries, stock ->
        BusinessDateUtils.calculateSummary(entries, stock)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSummary())

    val previousEntries: StateFlow<List<DailyBusinessEntryEntity>> = currentDateRange.flatMapLatest { range ->
        dailyBusinessDao.getEntriesBetween(range.prevStartMillis, range.prevEndMillis)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val previousSummary: StateFlow<BusinessSummary> = combine(previousEntries, currentStock) { entries, stock ->
        BusinessDateUtils.calculateSummary(entries, stock)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSummary())

    val periodComparison: StateFlow<PeriodComparison> = combine(currentSummary, previousSummary, previousEntries) { current, prev, pEntries ->
        val hasPrevData = pEntries.isNotEmpty()
        val diff = current.totalSales - prev.totalSales
        val isNoChange = hasPrevData && diff == 0L
        val isIncrease = diff > 0L

        val pctText = if (hasPrevData && prev.totalSales > 0L && diff != 0L) {
            val pct = (kotlin.math.abs(diff).toDouble() / prev.totalSales.toDouble()) * 100.0
            String.format(Locale.US, "%.1f%%", pct)
        } else null

        PeriodComparison(
            diffSales = diff,
            isIncrease = isIncrease,
            isNoChange = isNoChange,
            hasPreviousData = hasPrevData,
            percentageText = pctText
        )
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PeriodComparison(0L, false, true, false, null))

    val chartData: StateFlow<List<ChartBarData>> = combine(currentEntries, currentDateRange, _selectedFilter) { entries, range, filter ->
        when (filter) {
            DateFilterType.THIS_WEEK -> {
                val dayNames = arrayOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র")
                val cal = Calendar.getInstance().apply { timeInMillis = range.startMillis }
                val bars = mutableListOf<ChartBarData>()

                for (i in 0..6) {
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val dayStart = cal.timeInMillis

                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    val dayEnd = cal.timeInMillis

                    val dayEntries = entries.filter { it.dateMillis in dayStart..dayEnd }
                    val s = dayEntries.filter { it.entryType == "SALES" }.sumOf { it.amountTaka }
                    val p = dayEntries.filter { it.entryType == "PURCHASE" }.sumOf { it.amountTaka }

                    bars.add(ChartBarData(dayNames[i], s, p, 0L))
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
                bars
            }
            else -> {
                val sales = entries.filter { it.entryType == "SALES" }.sumOf { it.amountTaka }
                val purchases = entries.filter { it.entryType == "PURCHASE" }.sumOf { it.amountTaka }
                listOf(
                    ChartBarData("বিক্রি", sales, 0L, 0L),
                    ChartBarData("মাল কেনা", 0L, purchases, 0L)
                )
            }
        }
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(filter: DateFilterType) {
        _selectedFilter.value = filter
    }

    fun setCustomRange(startMillis: Long, endMillis: Long) {
        _customRange.value = Pair(startMillis, endMillis)
        _selectedFilter.value = DateFilterType.CUSTOM
    }

    fun addOrUpdateEntry(
        id: Long = 0L,
        dateMillis: Long,
        entryType: String,
        expenseCategory: String?,
        amountTaka: Long,
        note: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = DailyBusinessEntryEntity(
                id = id,
                dateMillis = dateMillis,
                entryType = entryType,
                expenseCategory = if (entryType == "EXPENSE") expenseCategory else null,
                amountTaka = amountTaka,
                note = note?.ifBlank { null }
            )
            dailyBusinessDao.insertEntry(entity)
            onComplete()
        }
    }

    fun deleteEntry(entry: DailyBusinessEntryEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            dailyBusinessDao.deleteEntry(entry)
            onComplete()
        }
    }

    fun updateMonthlyStock(
        yearMonth: String,
        openingStock: Long?,
        closingStock: Long?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = monthlyStockDao.getStockForMonth(yearMonth)
            val stockEntity = MonthlyStockEntity(
                id = existing?.id ?: 0L,
                yearMonth = yearMonth,
                openingStockTaka = openingStock,
                closingStockTaka = closingStock
            )
            monthlyStockDao.insertStock(stockEntity)
            onComplete()
        }
    }
}
