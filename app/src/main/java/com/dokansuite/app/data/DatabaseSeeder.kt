package com.dokansuite.app.data

import androidx.room.withTransaction
import com.dokansuite.app.viewmodel.AllTimeCashSummary
import com.dokansuite.app.viewmodel.BusinessDateUtils
import java.util.Calendar
import java.util.Random

data class DummyGenerationResult(
    val totalInvestment: Long,
    val totalPurchases: Long,
    val totalSales: Long,
    val totalWithdrawals: Long,
    val cashInHand: Long,
    val matchesHishabScreen: Boolean
)

class DatabaseSeeder(private val database: DokanDatabase) {

    suspend fun isDatabaseEmpty(): Boolean {
        val c = database.customerDao().getAllCustomers().size
        val p = database.productDao().getAllProducts().size
        val pl = database.purchaseListDao().getAllPurchaseLists().size
        val e = database.dailyBusinessDao().getAllEntries().size
        val t = database.transactionDao().getAllTransactions().size
        return c == 0 && p == 0 && pl == 0 && e == 0 && t == 0
    }

    suspend fun hasDummyData(): Boolean {
        return database.customerDao().hasDummyCustomers() ||
                database.productDao().hasDummyProducts() ||
                database.purchaseListDao().hasDummyPurchaseLists() ||
                database.dailyBusinessDao().hasDummyEntries() ||
                database.monthlyStockDao().hasDummyStocks()
    }

    suspend fun populateDummyData(): DummyGenerationResult {
        val customerDao = database.customerDao()
        val transactionDao = database.transactionDao()
        val productDao = database.productDao()
        val dailyBusinessDao = database.dailyBusinessDao()

        val random = Random(42L) // Deterministic seed for realistic test data

        var resultSummary = AllTimeCashSummary()

        database.withTransaction {
            // 1. Base Products (Bangla grocery items)
            val products = listOf(
                ProductEntity(name = "নাজিরশাইল চাল", unitPriceTaka = 75L, stockQuantity = 0.0, unitType = "কেজি", isDummy = true),
                ProductEntity(name = "মসুর ডাল", unitPriceTaka = 140L, stockQuantity = 0.0, unitType = "কেজি", isDummy = true),
                ProductEntity(name = "সয়াবিন তেল (১ লিটার)", unitPriceTaka = 170L, stockQuantity = 0.0, unitType = "পিস", isDummy = true),
                ProductEntity(name = "চিনি", unitPriceTaka = 135L, stockQuantity = 0.0, unitType = "কেজি", isDummy = true),
                ProductEntity(name = "লবণ", unitPriceTaka = 40L, stockQuantity = 0.0, unitType = "কেজি", isDummy = true),
                ProductEntity(name = "আটা (২ কেজি প্যাক)", unitPriceTaka = 115L, stockQuantity = 0.0, unitType = "প্যাকেট", isDummy = true),
                ProductEntity(name = "ডিম", unitPriceTaka = 150L, stockQuantity = 0.0, unitType = "ডজন", isDummy = true),
                ProductEntity(name = "চা পাতা (২০০ গ্রাম)", unitPriceTaka = 120L, stockQuantity = 0.0, unitType = "প্যাকেট", isDummy = true),
                ProductEntity(name = "সাবান", unitPriceTaka = 50L, stockQuantity = 0.0, unitType = "পিস", isDummy = true),
                ProductEntity(name = "ডিটারজেন্ট পাউডার", unitPriceTaka = 130L, stockQuantity = 0.0, unitType = "প্যাকেট", isDummy = true)
            )
            val productIds = products.map { productDao.insertProduct(it) }
            val productStockMap = mutableMapOf<Long, Double>()
            productIds.forEach { id -> productStockMap[id] = 0.0 }

            // 2. Customers
            val customers = listOf(
                CustomerEntity(name = "আব্দুল কুদ্দুস (বাসা ৩)", isDummy = true),
                CustomerEntity(name = "মোরশেদ আলম (মাস্টার)", isDummy = true),
                CustomerEntity(name = "রাশেদা বেগম", isDummy = true),
                CustomerEntity(name = "জাহাঙ্গীর আলম (চা দোকান)", isDummy = true)
            )
            val customerIds = customers.map { customerDao.insertCustomer(it) }
            val customerDueMap = mutableMapOf<Long, Long>()
            customerIds.forEach { id -> customerDueMap[id] = 0L }

            // 3. 3-Month Timestamps Setup (90 days ending today)
            val now = System.currentTimeMillis()
            val dayMillis = 86_400_000L
            val startMillis = now - (89L * dayMillis)

            var cashInHand = 0L

            // --- DAY 1 (90 days ago, 9:00 AM) ---
            val day1Time = minOf(startMillis + (9 * 3600_000L), now)

            // CASH_IN ৳15,000
            dailyBusinessDao.insertEntry(
                DailyBusinessEntryEntity(
                    dateMillis = day1Time,
                    entryType = "CASH_IN",
                    amountTaka = 15000L,
                    note = "প্রারম্ভিক মূলধন যোগ",
                    isDummy = true
                )
            )
            cashInHand += 15000L

            // PURCHASE ৳15,000
            val initialPurTime = minOf(day1Time + 1800_000L, now)
            dailyBusinessDao.insertEntry(
                DailyBusinessEntryEntity(
                    dateMillis = initialPurTime,
                    entryType = "PURCHASE",
                    amountTaka = 15000L,
                    note = "দোকানের প্রারম্ভিক স্টক ক্রয়",
                    isDummy = true
                )
            )
            cashInHand -= 15000L

            // Initial product stock levels
            val initialStockQty = listOf(100.0, 40.0, 30.0, 40.0, 50.0, 30.0, 20.0, 25.0, 50.0, 30.0)
            productIds.forEachIndexed { idx, pId ->
                productStockMap[pId] = initialStockQty[idx]
            }

            // --- SIMULATION LOOP (Days 0 to 89) ---
            for (d in 0..89) {
                val cal = Calendar.getInstance().apply { timeInMillis = startMillis + (d * dayMillis) }
                val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                val dayStartMillis = cal.apply {
                    set(Calendar.HOUR_OF_DAY, 8)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                if (dayStartMillis > now) break

                // 1. Regular Owner Withdrawals (weekly or when cashInHand accumulates)
                if ((d % 7 == 0 || cashInHand > 8000L) && cashInHand >= 2000L) {
                    val withdrawAmt = minOf(cashInHand - 1000L, 1500L + random.nextInt(3) * 500L)
                    if (withdrawAmt > 0L) {
                        val outTime = minOf(dayStartMillis + (4 * 3600_000L), now)
                        dailyBusinessDao.insertEntry(
                            DailyBusinessEntryEntity(
                                dateMillis = outTime,
                                entryType = "CASH_OUT",
                                amountTaka = withdrawAmt,
                                note = "মালিকের ব্যক্তিগত উত্তোলন",
                                isDummy = true
                            )
                        )
                        cashInHand -= withdrawAmt
                    }
                }

                // 2. Customer Due Payments
                customerIds.forEach { cId ->
                    val currentDue = customerDueMap[cId] ?: 0L
                    if (currentDue > 0L && random.nextInt(100) < 30) {
                        val payAmt = minOf(currentDue, (100L + random.nextInt(5) * 100L))
                        val payTime = minOf(dayStartMillis + ((6 + random.nextInt(6)) * 3600_000L), now)
                        transactionDao.insertTransaction(
                            TransactionEntity(
                                customerId = cId,
                                type = "PAYMENT",
                                amountTaka = payAmt,
                                dateMillis = payTime,
                                note = "নগদ জমা",
                                isDummy = true
                            )
                        )
                        customerDueMap[cId] = currentDue - payAmt
                    }
                }

                // 3. Restock Purchases (every 3 to 5 days)
                if (d > 0 && d % 4 == 0) {
                    // Occasionally add own money (CASH_IN)
                    if (random.nextInt(100) < 25) {
                        val ownAmt = if (random.nextBoolean()) 1000L else 1500L
                        val cashInTime = minOf(dayStartMillis + (2 * 3600_000L), now)
                        dailyBusinessDao.insertEntry(
                            DailyBusinessEntryEntity(
                                dateMillis = cashInTime,
                                entryType = "CASH_IN",
                                amountTaka = ownAmt,
                                note = "নিজের টাকা যোগ (স্টক ক্রয়ের জন্য)",
                                isDummy = true
                            )
                        )
                        cashInHand += ownAmt
                    }

                    if (cashInHand >= 1500L) {
                        val purAmt = minOf(cashInHand - 300L, (2000L + random.nextInt(5) * 500L))
                        if (purAmt > 0L) {
                            val purTime = minOf(dayStartMillis + (3 * 3600_000L), now)
                            dailyBusinessDao.insertEntry(
                                DailyBusinessEntryEntity(
                                    dateMillis = purTime,
                                    entryType = "PURCHASE",
                                    amountTaka = purAmt,
                                    note = "পাইকারি বাজার থেকে চাল, ডাল ও তেল কেনা",
                                    isDummy = true
                                )
                            )
                            cashInHand -= purAmt

                            // Restock product stock map
                            productIds.forEach { pId ->
                                productStockMap[pId] = (productStockMap[pId] ?: 0.0) + (10.0 + random.nextInt(15))
                            }
                        }
                    }
                }

                // 4. Daily Sales (3 to 8 sales; higher on Friday)
                val numSales = if (isFriday) 6 + random.nextInt(4) else 3 + random.nextInt(5)
                for (s in 0 until numSales) {
                    val hourOffset = 8 + (s * 13 / maxOf(1, numSales))
                    val saleTime = minOf(dayStartMillis + (hourOffset * 3600_000L) + (random.nextInt(50) * 60_000L), now)
                    val saleAmount = (50L + random.nextInt(15) * 50L)

                    val isCredit = random.nextInt(100) < 10
                    if (isCredit) {
                        val cId = customerIds[random.nextInt(customerIds.size)]
                        transactionDao.insertTransaction(
                            TransactionEntity(
                                customerId = cId,
                                type = "DUE",
                                amountTaka = saleAmount,
                                dateMillis = saleTime,
                                note = "নগদ বাকি বিক্রি",
                                isDummy = true
                            )
                        )
                        customerDueMap[cId] = (customerDueMap[cId] ?: 0L) + saleAmount
                    } else {
                        dailyBusinessDao.insertEntry(
                            DailyBusinessEntryEntity(
                                dateMillis = saleTime,
                                entryType = "SALES",
                                amountTaka = saleAmount,
                                note = "দৈনিক খুচরা বিক্রি",
                                isDummy = true
                            )
                        )
                        cashInHand += saleAmount
                    }

                    // Reduce stock for sold products
                    val pId = productIds[random.nextInt(productIds.size)]
                    val currentStock = productStockMap[pId] ?: 0.0
                    if (currentStock > 1.0) {
                        productStockMap[pId] = maxOf(0.0, currentStock - 1.0)
                    }
                }
            }

            // Sync stock quantities back to ProductEntities
            productIds.forEach { pId ->
                val currentP = productDao.getAllProducts().find { it.id == pId }
                if (currentP != null) {
                    val finalQty = maxOf(5.0, productStockMap[pId] ?: 10.0)
                    productDao.updateProduct(currentP.copy(stockQuantity = finalQty))
                }
            }

            // Final Verification Check
            val allEntries = dailyBusinessDao.getAllEntries()
            val allTransactions = transactionDao.getAllTransactions()
            resultSummary = BusinessDateUtils.calculateAllTimeCash(allEntries, allTransactions)
        }

        val expectedBalance = resultSummary.totalMoneyAdded + resultSummary.totalSales -
                resultSummary.totalPurchases - resultSummary.totalMoneyWithdrawn -
                resultSummary.totalOldExpensesAndPayments

        val matches = (resultSummary.cashInHand == expectedBalance) && (resultSummary.cashInHand >= 0L)

        return DummyGenerationResult(
            totalInvestment = resultSummary.totalMoneyAdded,
            totalPurchases = resultSummary.totalPurchases,
            totalSales = resultSummary.totalSales,
            totalWithdrawals = resultSummary.totalMoneyWithdrawn,
            cashInHand = resultSummary.cashInHand,
            matchesHishabScreen = matches
        )
    }

    suspend fun removeDummyData() {
        database.withTransaction {
            database.transactionDao().deleteDummyTransactions()
            database.customerDao().unmarkDummyCustomersWithRealTransactions()
            database.customerDao().deleteDummyCustomers()
            database.purchaseListDao().deleteDummyPurchaseListItems()
            database.purchaseListDao().unmarkDummyPurchaseListsWithRealItems()
            database.purchaseListDao().deleteDummyPurchaseLists()
            database.productDao().deleteDummyProducts()
            database.dailyBusinessDao().deleteDummyEntries()
            database.monthlyStockDao().deleteDummyStocks()
        }
    }
}
