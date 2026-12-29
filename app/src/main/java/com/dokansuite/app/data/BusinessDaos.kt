package com.dokansuite.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyBusinessDao {
    @Query("SELECT * FROM daily_business_entries WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis ORDER BY dateMillis DESC, id DESC")
    fun getEntriesBetween(startMillis: Long, endMillis: Long): Flow<List<DailyBusinessEntryEntity>>

    @Query("SELECT * FROM daily_business_entries ORDER BY dateMillis DESC, id DESC")
    fun getAllEntriesFlow(): Flow<List<DailyBusinessEntryEntity>>

    @Query("SELECT * FROM daily_business_entries")
    suspend fun getAllEntries(): List<DailyBusinessEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DailyBusinessEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: DailyBusinessEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: DailyBusinessEntryEntity)

    @Query("DELETE FROM daily_business_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<DailyBusinessEntryEntity>)

    @Query("DELETE FROM daily_business_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM daily_business_entries WHERE isDummy = 1")
    suspend fun deleteDummyEntries()

    @Query("SELECT COUNT(*) > 0 FROM daily_business_entries WHERE isDummy = 1")
    suspend fun hasDummyEntries(): Boolean
}

@Dao
interface MonthlyStockDao {
    @Query("SELECT * FROM monthly_stocks WHERE yearMonth = :yearMonth LIMIT 1")
    fun getStockForMonthFlow(yearMonth: String): Flow<MonthlyStockEntity?>

    @Query("SELECT * FROM monthly_stocks WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun getStockForMonth(yearMonth: String): MonthlyStockEntity?

    @Query("SELECT * FROM monthly_stocks")
    suspend fun getAllStocks(): List<MonthlyStockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStock(stock: MonthlyStockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStocks(stocks: List<MonthlyStockEntity>)

    @Query("DELETE FROM monthly_stocks")
    suspend fun deleteAllStocks()

    @Query("DELETE FROM monthly_stocks WHERE isDummy = 1")
    suspend fun deleteDummyStocks()

    @Query("SELECT COUNT(*) > 0 FROM monthly_stocks WHERE isDummy = 1")
    suspend fun hasDummyStocks(): Boolean
}
