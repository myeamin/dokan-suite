package com.dokansuite.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CustomerWithBalance(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val totalDue: Long?,
    val totalPayment: Long?,
    val lastTransactionDate: Long?
) {
    val netBalance: Long
        get() = (totalDue ?: 0L) - (totalPayment ?: 0L)
}

data class CustomerSummary(
    val totalReceivable: Long,
    val totalPayable: Long
)

object BalanceCalculator {
    fun calculateSummary(customers: List<CustomerWithBalance>): CustomerSummary {
        var receivable = 0L
        var payable = 0L
        for (customer in customers) {
            val balance = customer.netBalance
            if (balance > 0) {
                receivable += balance
            } else if (balance < 0) {
                payable += kotlin.math.abs(balance)
            }
        }
        return CustomerSummary(
            totalReceivable = receivable,
            totalPayable = payable
        )
    }
}

@Dao
interface CustomerDao {
    @Query("""
        SELECT c.*, 
               (SELECT SUM(amountTaka) FROM transactions WHERE customerId = c.id AND type = 'DUE') as totalDue,
               (SELECT SUM(amountTaka) FROM transactions WHERE customerId = c.id AND type = 'PAYMENT') as totalPayment,
               (SELECT MAX(dateMillis) FROM transactions WHERE customerId = c.id) as lastTransactionDate
        FROM customers c
        WHERE c.name LIKE '%' || :query || '%'
        ORDER BY lastTransactionDate DESC, c.id DESC
    """)
    fun getCustomersWithBalance(query: String = ""): Flow<List<CustomerWithBalance>>



    @Query("SELECT COUNT(*) FROM customers")
    fun getCustomerCount(): Flow<Int>

    @Query("SELECT COUNT(*) > 0 FROM customers WHERE isDummy = 1")
    suspend fun hasDummyCustomers(): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()

    @Query("UPDATE customers SET isDummy = 0 WHERE isDummy = 1 AND id IN (SELECT DISTINCT customerId FROM transactions WHERE isDummy = 0)")
    suspend fun unmarkDummyCustomersWithRealTransactions()

    @Query("DELETE FROM customers WHERE isDummy = 1 AND id NOT IN (SELECT DISTINCT customerId FROM transactions WHERE isDummy = 0)")
    suspend fun deleteDummyCustomers()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE customerId = :customerId ORDER BY dateMillis DESC, id DESC")
    fun getTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM transactions WHERE isDummy = 1")
    suspend fun deleteDummyTransactions()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun getProducts(query: String = ""): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    fun getProductCount(): Flow<Int>

    @Query("SELECT COUNT(*) > 0 FROM products WHERE isDummy = 1")
    suspend fun hasDummyProducts(): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("SELECT * FROM products")
    suspend fun getAllProducts(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    @Query("DELETE FROM products WHERE isDummy = 1")
    suspend fun deleteDummyProducts()



    @Query("SELECT * FROM products WHERE unitType = :unit")
    suspend fun getProductsUsingUnit(unit: String): List<ProductEntity>
}

data class PurchaseListWithItems(
    @androidx.room.Embedded val list: PurchaseListEntity,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "listId"
    )
    val items: List<PurchaseListItemEntity>
)

@Dao
interface PurchaseListDao {
    @Query("SELECT * FROM purchase_lists ORDER BY dateMillis DESC, id DESC")
    fun getSavedPurchaseLists(): Flow<List<PurchaseListEntity>>

    @Transaction
    @Query("SELECT * FROM purchase_lists ORDER BY dateMillis DESC, id DESC")
    fun getSavedPurchaseListsWithItems(): Flow<List<PurchaseListWithItems>>

    @Query("SELECT * FROM purchase_list_items WHERE listId = :listId")
    fun getItemsForList(listId: Long): Flow<List<PurchaseListItemEntity>>

    @Query("SELECT COUNT(*) > 0 FROM purchase_lists WHERE isDummy = 1")
    suspend fun hasDummyPurchaseLists(): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseList(list: PurchaseListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseListItems(items: List<PurchaseListItemEntity>)

    @Transaction
    suspend fun savePurchaseListWithItems(list: PurchaseListEntity, items: List<PurchaseListItemEntity>): Long {
        val total = items.sumOf { it.itemTotalTaka }
        val correctedList = list.copy(totalCostTaka = total)
        val listId = insertPurchaseList(correctedList)
        deleteItemsForList(listId)
        val itemsWithListId = items.map { it.copy(listId = listId) }
        insertPurchaseListItems(itemsWithListId)
        return listId
    }

    @Query("DELETE FROM purchase_list_items WHERE listId = :listId")
    suspend fun deleteItemsForList(listId: Long)

    @Query("DELETE FROM purchase_lists WHERE id = :listId")
    suspend fun deletePurchaseList(listId: Long)

    @Transaction
    @Query("""
        UPDATE purchase_lists 
        SET totalCostTaka = (
            SELECT COALESCE(SUM(itemTotalTaka), 0) 
            FROM purchase_list_items 
            WHERE listId = purchase_lists.id
        )
    """)
    suspend fun correctAllSavedTotals()

    @Query("SELECT * FROM purchase_lists")
    suspend fun getAllPurchaseLists(): List<PurchaseListEntity>

    @Query("SELECT * FROM purchase_list_items")
    suspend fun getAllPurchaseListItems(): List<PurchaseListItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseLists(lists: List<PurchaseListEntity>)

    @Query("DELETE FROM purchase_lists")
    suspend fun deleteAllPurchaseLists()

    @Query("DELETE FROM purchase_list_items")
    suspend fun deleteAllPurchaseListItems()

    @Query("DELETE FROM purchase_list_items WHERE isDummy = 1")
    suspend fun deleteDummyPurchaseListItems()

    @Query("UPDATE purchase_lists SET isDummy = 0 WHERE isDummy = 1 AND id IN (SELECT DISTINCT listId FROM purchase_list_items WHERE isDummy = 0)")
    suspend fun unmarkDummyPurchaseListsWithRealItems()

    @Query("DELETE FROM purchase_lists WHERE isDummy = 1 AND id NOT IN (SELECT DISTINCT listId FROM purchase_list_items WHERE isDummy = 0)")
    suspend fun deleteDummyPurchaseLists()



    @Query("SELECT * FROM purchase_list_items WHERE unitType = :unit")
    suspend fun getItemsUsingUnit(unit: String): List<PurchaseListItemEntity>

    @Update
    suspend fun updatePurchaseListItem(item: PurchaseListItemEntity)
}
