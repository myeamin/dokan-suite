package com.dokansuite.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupRepository(
    private val context: Context,
    private val database: DokanDatabase,
    private val settingsRepository: SettingsRepository
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 3
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun createBackup(): DokanKhataBackup {
        val customers = database.customerDao().getAllCustomers()
        val transactions = database.transactionDao().getAllTransactions()
        val products = database.productDao().getAllProducts()
        val purchaseLists = database.purchaseListDao().getAllPurchaseLists()
        val purchaseListItems = database.purchaseListDao().getAllPurchaseListItems()
        val dailyEntries = database.dailyBusinessDao().getAllEntries()
        val monthlyStocks = database.monthlyStockDao().getAllStocks()
        val appSettings = settingsRepository.getAppSettings()

        val dateFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        return DokanKhataBackup(
            formatVersion = CURRENT_FORMAT_VERSION,
            exportDateMillis = System.currentTimeMillis(),
            exportDateFormatted = dateFormatted,
            recordCounts = RecordCounts(
                customersCount = customers.size,
                transactionsCount = transactions.size,
                productsCount = products.size,
                purchaseListsCount = purchaseLists.size,
                purchaseListItemsCount = purchaseListItems.size,
                dailyBusinessEntriesCount = dailyEntries.size,
                monthlyStocksCount = monthlyStocks.size
            ),
            appSettings = AppSettingsBackup(
                storeName = appSettings.storeName,
                darkMode = appSettings.darkMode,
                customUnits = appSettings.customUnits
            ),
            customers = customers.map { CustomerBackup(it.id, it.name, it.createdAt, it.isDummy) },
            transactions = transactions.map { TransactionBackup(it.id, it.customerId, it.type, it.amountTaka, it.dateMillis, it.note, it.hasTime, it.isDummy) },
            products = products.map { ProductBackup(it.id, it.name, it.unitPriceTaka, it.stockQuantity, it.unitType, it.isDummy) },
            purchaseLists = purchaseLists.map { PurchaseListBackup(it.id, it.title, it.dateMillis, it.totalCostTaka, it.isDummy, it.name) },
            purchaseListItems = purchaseListItems.map { PurchaseListItemBackup(it.id, it.listId, it.productId, it.productName, it.unitPriceTaka, it.unitType, it.quantity, it.itemTotalTaka, it.isPurchased, it.isDummy) },
            dailyBusinessEntries = dailyEntries.map { DailyBusinessEntryBackup(it.id, it.dateMillis, it.entryType, it.expenseCategory, it.amountTaka, it.note, it.createdAt, it.isDummy) },
            monthlyStocks = monthlyStocks.map { MonthlyStockBackup(it.id, it.yearMonth, it.openingStockTaka, it.closingStockTaka, it.isDummy) }
        )
    }

    fun exportBackupToJsonString(backup: DokanKhataBackup): String {
        return json.encodeToString(backup)
    }

    suspend fun exportToFile(uri: Uri): Result<RecordCounts> {
        return try {
            val backup = createBackup()
            val jsonString = exportBackupToJsonString(backup)
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("ফাইল রাইট করার স্ট্রিম পাওয়া যায়নি।")
            Result.success(backup.recordCounts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseAndValidateBackup(jsonString: String): Result<DokanKhataBackup> {
        return try {
            val jsonElement = json.parseToJsonElement(jsonString)
            if (jsonElement !is JsonObject) {
                return Result.failure(
                    IllegalArgumentException("ফাইলটি সঠিক ব্যাকআপ ফাইল নয় বা ফাইলটি ক্ষতিগ্রস্ত।")
                )
            }
            val jsonObj = jsonElement.jsonObject
            if (!jsonObj.containsKey("formatVersion") || !jsonObj.containsKey("exportDateMillis")) {
                return Result.failure(
                    IllegalArgumentException("ফাইলটি সঠিক ব্যাকআপ ফাইল নয় বা ফাইলটি ক্ষতিগ্রস্ত।")
                )
            }

            val backup = json.decodeFromString<DokanKhataBackup>(jsonString)
            if (backup.formatVersion > CURRENT_FORMAT_VERSION) {
                return Result.failure(
                    IllegalArgumentException("এই ব্যাকআপ ফাইলটি অ্যাপের নতুন সংস্করণে তৈরি করা হয়েছে (ভার্সন ${backup.formatVersion})। অনুগ্রহ করে অ্যাপটি আপডেট করুন।")
                )
            }

            if (jsonObj.containsKey("recordCounts")) {
                val counts = backup.recordCounts
                val matches = counts.customersCount == backup.customers.size &&
                        counts.transactionsCount == backup.transactions.size &&
                        counts.productsCount == backup.products.size &&
                        counts.purchaseListsCount == backup.purchaseLists.size &&
                        counts.purchaseListItemsCount == backup.purchaseListItems.size &&
                        counts.dailyBusinessEntriesCount == backup.dailyBusinessEntries.size &&
                        counts.monthlyStocksCount == backup.monthlyStocks.size
                if (!matches) {
                    return Result.failure(
                        IllegalArgumentException("ফাইলটি সঠিক ব্যাকআপ ফাইল নয় বা ফাইলটি ক্ষতিগ্রস্ত।")
                    )
                }
            }

            Result.success(backup)
        } catch (_: Exception) {
            Result.failure(
                IllegalArgumentException("ফাইলটি সঠিক ব্যাকআপ ফাইল নয় বা ফাইলটি ক্ষতিগ্রস্ত।")
            )
        }
    }

    suspend fun readBackupFromUri(uri: Uri): Result<DokanKhataBackup> {
        return try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } ?: throw IllegalStateException("ফাইল পড়ার স্ট্রিম পাওয়া যায়নি।")
            parseAndValidateBackup(jsonString)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(backup: DokanKhataBackup): Result<Unit> {
        return try {
            database.withTransaction {
                // Delete existing data in correct FK order
                database.transactionDao().deleteAllTransactions()
                database.customerDao().deleteAllCustomers()
                database.purchaseListDao().deleteAllPurchaseListItems()
                database.purchaseListDao().deleteAllPurchaseLists()
                database.productDao().deleteAllProducts()
                database.dailyBusinessDao().deleteAllEntries()
                database.monthlyStockDao().deleteAllStocks()

                // Insert restored entities preserving original IDs
                database.customerDao().insertCustomers(
                    backup.customers.map { CustomerEntity(it.id, it.name, it.createdAt, it.isDummy) }
                )
                database.transactionDao().insertTransactions(
                    backup.transactions.map { TransactionEntity(it.id, it.customerId, it.type, it.amountTaka, it.dateMillis, it.note, it.hasTime, it.isDummy) }
                )
                database.productDao().insertProducts(
                    backup.products.map { ProductEntity(it.id, it.name, it.unitPriceTaka, it.stockQuantity, it.unitType, it.isDummy) }
                )
                database.purchaseListDao().insertPurchaseLists(
                    backup.purchaseLists.map { PurchaseListBackup(it.id, it.title, it.dateMillis, it.totalCostTaka, it.isDummy, it.name) }
                        .map { PurchaseListEntity(it.id, it.title, it.dateMillis, it.totalCostTaka, it.isDummy, it.name) }
                )
                database.purchaseListDao().insertPurchaseListItems(
                    backup.purchaseListItems.map { PurchaseListItemEntity(it.id, it.listId, it.productId, it.productName, it.unitPriceTaka, it.unitType, it.quantity, it.itemTotalTaka, it.isPurchased, it.isDummy) }
                )
                database.dailyBusinessDao().insertEntries(
                    backup.dailyBusinessEntries.map { DailyBusinessEntryEntity(it.id, it.dateMillis, it.entryType, it.expenseCategory, it.amountTaka, it.note, it.createdAt, it.isDummy) }
                )
                database.monthlyStockDao().insertStocks(
                    backup.monthlyStocks.map { MonthlyStockEntity(it.id, it.yearMonth, it.openingStockTaka, it.closingStockTaka, it.isDummy) }
                )
            }

            backup.appSettings?.let { settings ->
                try {
                    settingsRepository.restoreAppSettings(
                        AppSettingsData(
                            storeName = settings.storeName,
                            darkMode = settings.darkMode,
                            customUnits = settings.customUnits
                        )
                    )
                } catch (_: Exception) {
                    // Settings fail gracefully without crashing or invalidating committed database restoration
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
