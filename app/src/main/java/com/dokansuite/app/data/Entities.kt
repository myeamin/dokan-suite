package com.dokansuite.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index(value = ["customerId", "type"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val customerId: Long,
    val type: String, // "DUE" (বাকি) or "PAYMENT" (জমা)
    val amountTaka: Long, // Exact integer Taka
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String? = null,
    @ColumnInfo(defaultValue = "1")
    val hasTime: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val unitPriceTaka: Long,
    val stockQuantity: Double, // e.g. 45.0
    val unitType: String, // কেজি, গ্রাম, লিটার, মিলি, পিস, ডজন, প্যাকেট, বস্তা
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)

@Entity(tableName = "purchase_lists")
data class PurchaseListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String, // e.g. "২৩ ডিসেম্বর ২০২৬"
    val dateMillis: Long = System.currentTimeMillis(),
    val totalCostTaka: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false,
    @ColumnInfo(defaultValue = "NULL")
    val name: String? = null
)

@Entity(
    tableName = "purchase_list_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class PurchaseListItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val listId: Long,
    val productId: Long? = null,
    val productName: String,
    val unitPriceTaka: Long,
    val unitType: String,
    val quantity: Double,
    val itemTotalTaka: Long,
    val isPurchased: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)
