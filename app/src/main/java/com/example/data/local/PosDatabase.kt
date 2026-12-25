package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ProductEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.StockMovementEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        TransactionEntity::class,
        StockMovementEntity::class,
        ExpenseEntity::class,
        ShiftEntity::class,
        StoreSettingsEntity::class,
    ],
    version = 2,
    exportSchema = false
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun shiftDao(): ShiftDao
    abstract fun storeSettingsDao(): StoreSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: PosDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE stock_movements ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE stock_movements ADD COLUMN deletedLocally INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE expenses ADD COLUMN paidFromDrawer INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE store_settings ADD COLUMN themeKey TEXT NOT NULL DEFAULT 'EMERALD'"
                )
                db.execSQL(
                    "ALTER TABLE store_settings ADD COLUMN fontKey TEXT NOT NULL DEFAULT 'JAKARTA'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shifts (
                        id TEXT NOT NULL PRIMARY KEY,
                        ownerUid TEXT NOT NULL,
                        cashierName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        openingCash REAL NOT NULL,
                        expectedCash REAL NOT NULL,
                        actualCash REAL NOT NULL,
                        cashSales REAL NOT NULL,
                        nonCashSales REAL NOT NULL,
                        drawerExpenses REAL NOT NULL,
                        variance REAL NOT NULL,
                        txCount INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        openedAtMillis INTEGER NOT NULL,
                        closedAtMillis INTEGER NOT NULL,
                        dateYmd TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        syncStatus TEXT NOT NULL,
                        deletedLocally INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java,
                    "kasirkita_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
