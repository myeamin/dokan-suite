package com.dokansuite.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity for daily business transactions: Sales (বেচাকেনা), Stock Purchase (মাল কেনা), Shop Expense (দোকান খরচ),
 * Money Added (টাকা যোগ), Cash Withdrawal (টাকা তোলা), and Supplier Payment (সাপ্লায়ার পরিশোধ).
 */
@Entity(
    tableName = "daily_business_entries",
    indices = [Index("dateMillis")]
)
data class DailyBusinessEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateMillis: Long,
    val entryType: String, // "SALES", "PURCHASE", "EXPENSE", "CASH_IN", "CASH_OUT", "SUPPLIER_PAYMENT"
    val expenseCategory: String? = null, // "দোকান ভাড়া", "বিদ্যুৎ বিল", "কর্মচারীর বেতন", "পরিবহন খরচ", "অন্যান্য"
    val amountTaka: Long,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)

/**
 * Entity for estimated monthly stock values (Opening stock at month start & Closing stock at month end).
 */
@Entity(
    tableName = "monthly_stocks",
    indices = [Index(value = ["yearMonth"], unique = true)]
)
data class MonthlyStockEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val yearMonth: String, // Format: "YYYY-MM" (e.g. "2026-12")
    val openingStockTaka: Long? = null,
    val closingStockTaka: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val isDummy: Boolean = false
)
