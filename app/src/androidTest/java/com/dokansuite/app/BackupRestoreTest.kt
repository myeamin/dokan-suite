package com.dokansuite.app

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dokansuite.app.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreTest {
    private lateinit var database: DokanDatabase
    private lateinit var context: Context
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var backupRepository: BackupRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DokanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepository = SettingsRepository(context)
        backupRepository = BackupRepository(context, database, settingsRepository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testBackupAndRestoreRoundTrip() = runBlocking {
        // 1. Insert initial sample data with full date+time (including same-day ordering) and mixed hasTime
        val customerDao = database.customerDao()
        val transactionDao = database.transactionDao()
        val productDao = database.productDao()
        val purchaseListDao = database.purchaseListDao()

        val customerId1 = customerDao.insertCustomer(CustomerEntity(id = 1L, name = "রহিম ভাই", createdAt = 1000L))
        // Two transactions on the same day at different times + one date-only transaction
        val tx1 = TransactionEntity(id = 1L, customerId = customerId1, type = "DUE", amountTaka = 500L, dateMillis = 1766466000000L, note = "সকালের বাকি", hasTime = true)
        val tx2 = TransactionEntity(id = 2L, customerId = customerId1, type = "DUE", amountTaka = 350L, dateMillis = 1766487600000L, note = "বিকালের বাকি", hasTime = true)
        val tx3 = TransactionEntity(id = 3L, customerId = customerId1, type = "PAYMENT", amountTaka = 200L, dateMillis = 1766400000000L, note = "আগের দিনের জমা", hasTime = false)
        transactionDao.insertTransactions(listOf(tx1, tx2, tx3))

        val customerId2 = customerDao.insertCustomer(CustomerEntity(id = 2L, name = "করিম এন্টারপ্রাইজ", createdAt = 1000L))
        transactionDao.insertTransaction(TransactionEntity(id = 4L, customerId = customerId2, type = "DUE", amountTaka = 1000L, dateMillis = 1766470000000L, note = "তেল বাকি", hasTime = true))

        val customerId3 = customerDao.insertCustomer(CustomerEntity(id = 3L, name = "সফিক ট্রেডার্স", createdAt = 1000L))
        transactionDao.insertTransaction(TransactionEntity(id = 5L, customerId = customerId3, type = "PAYMENT", amountTaka = 1000L, dateMillis = 1766475000000L, note = "অগ্রিম জমা", hasTime = true))

        val productId = productDao.insertProduct(ProductEntity(id = 1L, name = "চিনি", unitPriceTaka = 120L, stockQuantity = 50.0, unitType = "কেজি"))

        val listId = purchaseListDao.insertPurchaseList(PurchaseListEntity(id = 1L, title = "বাজার লিস্ট ১", dateMillis = 3000L, totalCostTaka = 600L))
        purchaseListDao.insertPurchaseListItems(listOf(
            PurchaseListItemEntity(id = 1L, listId = listId, productId = productId, productName = "চিনি", unitPriceTaka = 120L, unitType = "কেজি", quantity = 5.0, itemTotalTaka = 600L, isPurchased = true)
        ))

        // Capture initial order, balances, and totals: পাবো = (500+350-200) + 1000 = 1650, দেবো = 1000
        val initialTxOrder = transactionDao.getTransactionsForCustomer(customerId1).first()
        val initialCustomersWithBalance = customerDao.getCustomersWithBalance("").first()
        val initialBalances = initialCustomersWithBalance.associate { it.id to it.netBalance }
        val initialSummary = BalanceCalculator.calculateSummary(initialCustomersWithBalance)
        assertEquals(1650L, initialSummary.totalReceivable)
        assertEquals(1000L, initialSummary.totalPayable)

        // 2. Export backup to JSON string
        val backup = backupRepository.createBackup()
        assertEquals(BackupRepository.CURRENT_FORMAT_VERSION, backup.formatVersion)
        val jsonString = backupRepository.exportBackupToJsonString(backup)
        assertNotNull(jsonString)
        assertTrue(jsonString.contains("\"formatVersion\": 2"))
        assertTrue(jsonString.contains("\"hasTime\": true"))
        assertTrue(jsonString.contains("\"hasTime\": false"))
        assertTrue(jsonString.contains("\"dateMillis\": 1766487600000"))
        assertTrue(jsonString.contains("রহিম ভাই"))
        assertTrue(jsonString.contains("করিম এন্টারপ্রাইজ"))
        assertTrue(jsonString.contains("সফিক ট্রেডার্স"))
        assertTrue(jsonString.contains("চিনি"))

        // 3. Clear database completely
        database.withTransaction {
            transactionDao.deleteAllTransactions()
            customerDao.deleteAllCustomers()
            purchaseListDao.deleteAllPurchaseListItems()
            purchaseListDao.deleteAllPurchaseLists()
            productDao.deleteAllProducts()
        }

        // Verify database is empty and totals are 0
        assertTrue(customerDao.getAllCustomers().isEmpty())
        assertTrue(transactionDao.getAllTransactions().isEmpty())
        assertTrue(productDao.getAllProducts().isEmpty())
        assertTrue(purchaseListDao.getAllPurchaseLists().isEmpty())
        val clearedCustomersWithBalance = customerDao.getCustomersWithBalance("").first()
        val clearedSummary = BalanceCalculator.calculateSummary(clearedCustomersWithBalance)
        assertEquals(0L, clearedSummary.totalReceivable)
        assertEquals(0L, clearedSummary.totalPayable)

        // 4. Parse and import backup from JSON string
        val parseResult = backupRepository.parseAndValidateBackup(jsonString)
        assertTrue(parseResult.isSuccess)
        val restoredBackup = parseResult.getOrThrow()

        val restoreResult = backupRepository.restoreBackup(restoredBackup)
        assertTrue(restoreResult.isSuccess)

        // 5. Compare restored data, transaction order, date/time, balances, and totals
        val restoredCustomers = customerDao.getAllCustomers()
        val restoredProducts = productDao.getAllProducts()
        val restoredLists = purchaseListDao.getAllPurchaseLists()
        val restoredItems = purchaseListDao.getAllPurchaseListItems()

        assertEquals(3, restoredCustomers.size)
        assertEquals("রহিম ভাই", restoredCustomers[0].name)
        assertEquals(1L, restoredCustomers[0].id)

        // Verify exact transaction order, dateMillis, hasTime, and formatted date/time
        val restoredTxOrder = transactionDao.getTransactionsForCustomer(customerId1).first()
        assertEquals(initialTxOrder.map { it.id }, restoredTxOrder.map { it.id })
        assertEquals(initialTxOrder, restoredTxOrder)
        for ((original, restored) in initialTxOrder.zip(restoredTxOrder)) {
            assertEquals(original.dateMillis, restored.dateMillis)
            assertEquals(original.hasTime, restored.hasTime)
            assertEquals(
                BanglaUtils.formatDateTime(original.dateMillis, original.hasTime),
                BanglaUtils.formatDateTime(restored.dateMillis, restored.hasTime)
            )
        }
        assertTrue(BanglaUtils.formatDateTime(restoredTxOrder[0].dateMillis, restoredTxOrder[0].hasTime).contains(":"))
        assertFalse(BanglaUtils.formatDateTime(restoredTxOrder[2].dateMillis, restoredTxOrder[2].hasTime).contains(":"))

        assertEquals(1, restoredProducts.size)
        assertEquals("চিনি", restoredProducts[0].name)
        assertEquals(120L, restoredProducts[0].unitPriceTaka)

        assertEquals(1, restoredLists.size)
        assertEquals("বাজার লিস্ট ১", restoredLists[0].title)

        assertEquals(1, restoredItems.size)
        assertEquals("চিনি", restoredItems[0].productName)
        assertEquals(5.0, restoredItems[0].quantity, 0.001)
        assertTrue(restoredItems[0].isPurchased)

        // Verify individual customer balances and both totals match original values
        val restoredCustomersWithBalance = customerDao.getCustomersWithBalance("").first()
        val restoredBalances = restoredCustomersWithBalance.associate { it.id to it.netBalance }
        assertEquals(initialBalances, restoredBalances)
        val restoredSummary = BalanceCalculator.calculateSummary(restoredCustomersWithBalance)
        assertEquals(initialSummary.totalReceivable, restoredSummary.totalReceivable)
        assertEquals(initialSummary.totalPayable, restoredSummary.totalPayable)
    }

    @Test
    fun testRestoreOldV1BackupWithoutHasTime() = runBlocking {
        val oldV1Json = """
            {
              "formatVersion": 1,
              "exportDateMillis": 1700000000000,
              "exportDateFormatted": "2023-11-14 22:13:20",
              "recordCounts": {
                "customersCount": 2,
                "transactionsCount": 3,
                "productsCount": 0,
                "purchaseListsCount": 0,
                "purchaseListItemsCount": 0
              },
              "appSettings": {
                "storeName": "পুরানো দোকান",
                "darkMode": false,
                "customUnits": []
              },
              "customers": [
                { "id": 1, "name": "রহিম ভাই", "createdAt": 1700000000000 },
                { "id": 2, "name": "সফিক ট্রেডার্স", "createdAt": 1700000000000 }
              ],
              "transactions": [
                { "id": 1, "customerId": 1, "type": "DUE", "amountTaka": 800, "dateMillis": 1700000000000, "note": "পুরানো বাকি" },
                { "id": 2, "customerId": 1, "type": "PAYMENT", "amountTaka": 300, "dateMillis": 1700086400000, "note": "পুরানো জমা" },
                { "id": 3, "customerId": 2, "type": "PAYMENT", "amountTaka": 450, "dateMillis": 1700000000000, "note": "অগ্রিম" }
              ],
              "products": [],
              "purchaseLists": [],
              "purchaseListItems": []
            }
        """.trimIndent()

        val parseResult = backupRepository.parseAndValidateBackup(oldV1Json)
        assertTrue("Old v1 backup should parse successfully", parseResult.isSuccess)
        val parsedBackup = parseResult.getOrThrow()
        assertEquals(1, parsedBackup.formatVersion)

        val restoreResult = backupRepository.restoreBackup(parsedBackup)
        assertTrue("Old v1 backup should restore successfully", restoreResult.isSuccess)

        val customerDao = database.customerDao()
        val transactionDao = database.transactionDao()

        val allTransactions = transactionDao.getAllTransactions()
        assertEquals(3, allTransactions.size)

        // Every restored transaction from v1 must have hasTime == false and show only date (no fake time)
        for (tx in allTransactions) {
            assertFalse("Transaction ${tx.id} from v1 backup must have hasTime=false", tx.hasTime)
            val displayed = BanglaUtils.formatDateTime(tx.dateMillis, tx.hasTime)
            assertEquals(BanglaUtils.formatDate(tx.dateMillis), displayed)
            assertFalse("Displayed date must not contain time separator", displayed.contains(":"))
        }

        // Verify order (dateMillis DESC, id DESC)
        val rahimTx = transactionDao.getTransactionsForCustomer(1L).first()
        assertEquals(listOf(2L, 1L), rahimTx.map { it.id })

        // Verify customer balances and both totals: পাবো = 800 - 300 = 500, দেবো = 450
        val customersWithBalance = customerDao.getCustomersWithBalance("").first()
        val balances = customersWithBalance.associate { it.id to it.netBalance }
        assertEquals(mapOf(1L to 500L, 2L to -450L), balances)
        val summary = BalanceCalculator.calculateSummary(customersWithBalance)
        assertEquals(500L, summary.totalReceivable)
        assertEquals(450L, summary.totalPayable)
    }

    @Test
    fun testDummyDataSeeder_coversAllUnits_preventsDuplicates_andRemovesOnlyDummyRecords() = runBlocking {
        val seeder = DatabaseSeeder(database)
        assertFalse(seeder.hasDummyData())

        // Add real customer first to verify removeDummyData only removes dummy records
        val realCustomerId = database.customerDao().insertCustomer(
            CustomerEntity(name = "আসল গ্রাহক", isDummy = false)
        )
        database.transactionDao().insertTransaction(
            TransactionEntity(customerId = realCustomerId, type = "DUE", amountTaka = 2500L, isDummy = false)
        )

        // 1. Populate dummy data
        seeder.populateDummyData()
        assertTrue(seeder.hasDummyData())

        // 2. Verify products cover all standard units
        val products = database.productDao().getAllProducts()
        val unitsPresent = products.map { it.unitType }.toSet()
        val requiredUnits = setOf("কেজি", "গ্রাম", "লিটার", "মিলি", "পিস", "প্যাকেট", "বক্স", "ব্যাগ", "বস্তা", "ডজন")
        assertEquals(requiredUnits, unitsPresent)

        // Verify at least one advance customer exists (net balance < 0)
        val customersWithBalance = database.customerDao().getCustomersWithBalance("").first()
        val advanceCustomer = customersWithBalance.find { it.netBalance < 0 }
        assertNotNull("Should have at least one advance payment customer (debo)", advanceCustomer)

        // 3. Tapping twice doesn't create duplicates
        val customerCountAfterFirst = database.customerDao().getAllCustomers().size
        val productCountAfterFirst = products.size
        seeder.populateDummyData()
        assertEquals(customerCountAfterFirst, database.customerDao().getAllCustomers().size)
        assertEquals(productCountAfterFirst, database.productDao().getAllProducts().size)

        // 4. Remove dummy data removes ONLY dummy records, leaving real customer intact
        seeder.removeDummyData()
        assertFalse(seeder.hasDummyData())
        val remainingCustomers = database.customerDao().getAllCustomers()
        assertEquals(1, remainingCustomers.size)
        assertEquals("আসল গ্রাহক", remainingCustomers[0].name)
        assertFalse(remainingCustomers[0].isDummy)

        val remainingTx = database.transactionDao().getAllTransactions()
        assertEquals(1, remainingTx.size)
        assertEquals(2500L, remainingTx[0].amountTaka)
    }

    @Test
    fun testFullFlow_loadDummyData_export_clear_import_compareCountsBalancesTotals() = runBlocking {
        val seeder = DatabaseSeeder(database)

        // 1. Load dummy data
        seeder.populateDummyData()

        val initialCustomers = database.customerDao().getAllCustomers()
        val initialTransactions = database.transactionDao().getAllTransactions()
        val initialProducts = database.productDao().getAllProducts()
        val initialLists = database.purchaseListDao().getAllPurchaseLists()
        val initialItems = database.purchaseListDao().getAllPurchaseListItems()

        val initialSummary = BalanceCalculator.calculateSummary(database.customerDao().getCustomersWithBalance("").first())

        // 2. Export backup
        val backup = backupRepository.createBackup()
        val jsonString = backupRepository.exportBackupToJsonString(backup)

        // 3. Clear database completely
        database.withTransaction {
            database.transactionDao().deleteAllTransactions()
            database.customerDao().deleteAllCustomers()
            database.purchaseListDao().deleteAllPurchaseListItems()
            database.purchaseListDao().deleteAllPurchaseLists()
            database.productDao().deleteAllProducts()
        }

        // Verify empty
        val clearedSummary = BalanceCalculator.calculateSummary(database.customerDao().getCustomersWithBalance("").first())
        assertEquals(0L, clearedSummary.totalReceivable)
        assertEquals(0L, clearedSummary.totalPayable)

        // 4. Import backup
        val parseResult = backupRepository.parseAndValidateBackup(jsonString)
        assertTrue(parseResult.isSuccess)
        val restoredBackup = parseResult.getOrThrow()
        val restoreResult = backupRepository.restoreBackup(restoredBackup)
        assertTrue(restoreResult.isSuccess)

        // 5. Compare counts, balances, and totals
        val restoredCustomers = database.customerDao().getAllCustomers()
        val restoredTransactions = database.transactionDao().getAllTransactions()
        val restoredProducts = database.productDao().getAllProducts()
        val restoredLists = database.purchaseListDao().getAllPurchaseLists()
        val restoredItems = database.purchaseListDao().getAllPurchaseListItems()

        assertEquals(initialCustomers.size, restoredCustomers.size)
        assertEquals(initialTransactions.size, restoredTransactions.size)
        assertEquals(initialProducts.size, restoredProducts.size)
        assertEquals(initialLists.size, restoredLists.size)
        assertEquals(initialItems.size, restoredItems.size)

        val restoredSummary = BalanceCalculator.calculateSummary(database.customerDao().getCustomersWithBalance("").first())
        assertEquals(initialSummary.totalReceivable, restoredSummary.totalReceivable)
        assertEquals(initialSummary.totalPayable, restoredSummary.totalPayable)
    }

    @Test
    fun testRemoveDummyData_preservesDummyCustomer_whenRealTransactionIsAdded() = runBlocking {
        val seeder = DatabaseSeeder(database)
        seeder.populateDummyData()

        val dummyCustomers = database.customerDao().getAllCustomers().filter { it.isDummy }
        assertTrue(dummyCustomers.isNotEmpty())
        val targetDummyCustomer = dummyCustomers.first()

        // Add a real (non-dummy) transaction under this dummy customer
        database.transactionDao().insertTransaction(
            TransactionEntity(
                customerId = targetDummyCustomer.id,
                type = "PAYMENT",
                amountTaka = 500L,
                isDummy = false
            )
        )

        seeder.removeDummyData()

        // The customer and the real transaction must be preserved
        val remainingCustomers = database.customerDao().getAllCustomers()
        assertTrue(remainingCustomers.any { it.id == targetDummyCustomer.id })

        val remainingTx = database.transactionDao().getAllTransactions()
        assertEquals(1, remainingTx.size)
        assertEquals(500L, remainingTx[0].amountTaka)
        assertFalse(remainingTx[0].isDummy)
    }

    @Test
    fun testDatabaseSeeder_noFutureTimestamps_nonNegativeCashAndStock_andMatchesHishabScreen() = runBlocking {
        val seeder = DatabaseSeeder(database)
        val result = seeder.populateDummyData()

        assertTrue("matchesHishabScreen must be true", result.matchesHishabScreen)
        assertTrue("cashInHand must be non-negative", result.cashInHand >= 0L)

        val now = System.currentTimeMillis()
        val allEntries = database.dailyBusinessDao().getAllEntries()
        for (e in allEntries) {
            assertTrue("Entry timestamp ${e.dateMillis} must not be in the future relative to $now", e.dateMillis <= now)
        }

        val allProducts = database.productDao().getAllProducts()
        for (p in allProducts) {
            assertTrue("Product stock ${p.stockQuantity} must not be negative", p.stockQuantity >= 0.0)
        }
    }

    @Test
    fun testParseAndValidateBackup_validations() {
        // Empty JSON object {} must be rejected
        val emptyResult = backupRepository.parseAndValidateBackup("{}")
        assertTrue(emptyResult.isFailure)

        // Missing required keys must be rejected
        val missingVersionResult = backupRepository.parseAndValidateBackup("""{"exportDateMillis": 1000}""")
        assertTrue(missingVersionResult.isFailure)

        val missingDateResult = backupRepository.parseAndValidateBackup("""{"formatVersion": 3}""")
        assertTrue(missingDateResult.isFailure)

        // Record counts mismatch must be rejected
        val mismatchJson = """
            {
              "formatVersion": 3,
              "exportDateMillis": 1700000000000,
              "recordCounts": {
                "customersCount": 5,
                "transactionsCount": 0,
                "productsCount": 0,
                "purchaseListsCount": 0,
                "purchaseListItemsCount": 0,
                "dailyBusinessEntriesCount": 0,
                "monthlyStocksCount": 0
              },
              "customers": []
            }
        """.trimIndent()
        val mismatchResult = backupRepository.parseAndValidateBackup(mismatchJson)
        assertTrue(mismatchResult.isFailure)

        // Genuine backup must pass
        val genuineJson = """
            {
              "formatVersion": 3,
              "exportDateMillis": 1700000000000,
              "exportDateFormatted": "2023-11-14 22:13:20",
              "recordCounts": {
                "customersCount": 1,
                "transactionsCount": 0,
                "productsCount": 0,
                "purchaseListsCount": 0,
                "purchaseListItemsCount": 0,
                "dailyBusinessEntriesCount": 0,
                "monthlyStocksCount": 0
              },
              "customers": [
                { "id": 1, "name": "রহিম ভাই", "createdAt": 1700000000000 }
              ]
            }
        """.trimIndent()
        val genuineResult = backupRepository.parseAndValidateBackup(genuineJson)
        assertTrue(genuineResult.isSuccess)
        assertEquals(1, genuineResult.getOrThrow().customers.size)
    }
}
