package com.dokansuite.app.data

import kotlinx.serialization.Serializable

@Serializable
data class DokanKhataBackup(
    val formatVersion: Int = 3,
    val exportDateMillis: Long = System.currentTimeMillis(),
    val exportDateFormatted: String = "",
    val recordCounts: RecordCounts = RecordCounts(),
    val appSettings: AppSettingsBackup? = null,
    val customers: List<CustomerBackup> = emptyList(),
    val transactions: List<TransactionBackup> = emptyList(),
    val products: List<ProductBackup> = emptyList(),
    val purchaseLists: List<PurchaseListBackup> = emptyList(),
    val purchaseListItems: List<PurchaseListItemBackup> = emptyList(),
    val dailyBusinessEntries: List<DailyBusinessEntryBackup> = emptyList(),
    val monthlyStocks: List<MonthlyStockBackup> = emptyList()
)

@Serializable
data class RecordCounts(
    val customersCount: Int = 0,
    val transactionsCount: Int = 0,
    val productsCount: Int = 0,
    val purchaseListsCount: Int = 0,
    val purchaseListItemsCount: Int = 0,
    val dailyBusinessEntriesCount: Int = 0,
    val monthlyStocksCount: Int = 0
)

@Serializable
data class AppSettingsBackup(
    val storeName: String,
    val darkMode: Boolean,
    val customUnits: List<String>
)

@Serializable
data class CustomerBackup(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val isDummy: Boolean = false
)

@Serializable
data class TransactionBackup(
    val id: Long,
    val customerId: Long,
    val type: String,
    val amountTaka: Long,
    val dateMillis: Long,
    val note: String? = null,
    val hasTime: Boolean = false,
    val isDummy: Boolean = false
)

@Serializable
data class ProductBackup(
    val id: Long,
    val name: String,
    val unitPriceTaka: Long,
    val stockQuantity: Double,
    val unitType: String,
    val isDummy: Boolean = false
)

@Serializable
data class PurchaseListBackup(
    val id: Long,
    val title: String,
    val dateMillis: Long,
    val totalCostTaka: Long,
    val isDummy: Boolean = false,
    val name: String? = null
)

@Serializable
data class PurchaseListItemBackup(
    val id: Long,
    val listId: Long,
    val productId: Long? = null,
    val productName: String,
    val unitPriceTaka: Long,
    val unitType: String,
    val quantity: Double,
    val itemTotalTaka: Long,
    val isPurchased: Boolean = false,
    val isDummy: Boolean = false
)

@Serializable
data class DailyBusinessEntryBackup(
    val id: Long,
    val dateMillis: Long,
    val entryType: String,
    val expenseCategory: String? = null,
    val amountTaka: Long,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isDummy: Boolean = false
)

@Serializable
data class MonthlyStockBackup(
    val id: Long,
    val yearMonth: String,
    val openingStockTaka: Long? = null,
    val closingStockTaka: Long? = null,
    val isDummy: Boolean = false
)
