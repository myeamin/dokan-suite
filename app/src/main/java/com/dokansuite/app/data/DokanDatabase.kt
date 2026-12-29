package com.dokansuite.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN `hasTime` INTEGER NOT NULL DEFAULT 1")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE customers ADD COLUMN `isDummy` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE transactions ADD COLUMN `isDummy` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE products ADD COLUMN `isDummy` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE purchase_lists ADD COLUMN `isDummy` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE purchase_list_items ADD COLUMN `isDummy` INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE purchase_lists ADD COLUMN `name` TEXT")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_business_entries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `dateMillis` INTEGER NOT NULL,
                `entryType` TEXT NOT NULL,
                `expenseCategory` TEXT,
                `amountTaka` INTEGER NOT NULL,
                `note` TEXT,
                `createdAt` INTEGER NOT NULL,
                `isDummy` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `monthly_stocks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `yearMonth` TEXT NOT NULL,
                `openingStockTaka` INTEGER,
                `closingStockTaka` INTEGER,
                `isDummy` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_monthly_stocks_yearMonth` ON `monthly_stocks` (`yearMonth`)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_business_entries_dateMillis` ON `daily_business_entries` (`dateMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_customerId_type` ON `transactions` (`customerId`, `type`)")
    }
}

@Database(
    entities = [
        CustomerEntity::class,
        TransactionEntity::class,
        ProductEntity::class,
        PurchaseListEntity::class,
        PurchaseListItemEntity::class,
        DailyBusinessEntryEntity::class,
        MonthlyStockEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class DokanDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun productDao(): ProductDao
    abstract fun purchaseListDao(): PurchaseListDao
    abstract fun dailyBusinessDao(): DailyBusinessDao
    abstract fun monthlyStockDao(): MonthlyStockDao

    companion object {
        @Volatile
        private var INSTANCE: DokanDatabase? = null

        fun getDatabase(context: Context): DokanDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DokanDatabase::class.java,
                    "dokan_khata_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
