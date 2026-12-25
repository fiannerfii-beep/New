package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ProductEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.StockMovementEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE ownerUid = :uid AND deletedLocally = 0 ORDER BY name ASC")
    fun observeProducts(uid: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE ownerUid = :uid AND id = :id LIMIT 1")
    suspend fun getProductById(uid: String, id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingProducts(uid: String): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    @Query("UPDATE products SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :now WHERE ownerUid = :uid AND id = :id")
    suspend fun markProductDeleted(uid: String, id: String, now: Long)

    @Query("DELETE FROM products WHERE ownerUid = :uid AND id = :id")
    suspend fun hardDeleteProduct(uid: String, id: String)

    @Query("UPDATE products SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE ownerUid = :uid AND deletedLocally = 0 ORDER BY name ASC")
    fun observeCustomers(uid: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE ownerUid = :uid AND id = :id LIMIT 1")
    suspend fun getCustomerById(uid: String, id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingCustomers(uid: String): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Query("UPDATE customers SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :now WHERE ownerUid = :uid AND id = :id")
    suspend fun markCustomerDeleted(uid: String, id: String, now: Long)

    @Query("DELETE FROM customers WHERE ownerUid = :uid AND id = :id")
    suspend fun hardDeleteCustomer(uid: String, id: String)

    @Query("UPDATE customers SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE ownerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeTransactions(uid: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingTransactions(uid: String): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE ownerUid = :uid AND dateYmd = :dateYmd")
    suspend fun countTodayTransactions(uid: String, dateYmd: String): Int

    @Query("SELECT receiptNumber FROM transactions WHERE ownerUid = :uid AND dateYmd = :dateYmd")
    suspend fun getTodayReceiptNumbers(uid: String, dateYmd: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements WHERE ownerUid = :uid AND deletedLocally = 0 ORDER BY createdAtMillis DESC")
    fun observeMovements(uid: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE ownerUid = :uid AND id = :id LIMIT 1")
    suspend fun getMovementById(uid: String, id: String): StockMovementEntity?

    @Query("SELECT * FROM stock_movements WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingMovements(uid: String): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovement(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovements(movements: List<StockMovementEntity>)

    @Query("UPDATE stock_movements SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :now WHERE ownerUid = :uid AND id = :id")
    suspend fun markMovementDeleted(uid: String, id: String, now: Long)

    @Query("DELETE FROM stock_movements WHERE ownerUid = :uid AND id = :id")
    suspend fun hardDeleteMovement(uid: String, id: String)

    @Query("UPDATE stock_movements SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE ownerUid = :uid AND deletedLocally = 0 ORDER BY createdAtMillis DESC")
    fun observeExpenses(uid: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingExpenses(uid: String): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    @Query("UPDATE expenses SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :now WHERE ownerUid = :uid AND id = :id")
    suspend fun markExpenseDeleted(uid: String, id: String, now: Long)

    @Query("DELETE FROM expenses WHERE ownerUid = :uid AND id = :id")
    suspend fun hardDeleteExpense(uid: String, id: String)

    @Query("UPDATE expenses SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface ShiftDao {
    @Query("SELECT * FROM shifts WHERE ownerUid = :uid AND deletedLocally = 0 ORDER BY openedAtMillis DESC")
    fun observeShifts(uid: String): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts WHERE ownerUid = :uid AND deletedLocally = 0 AND status = 'OPEN' ORDER BY openedAtMillis DESC LIMIT 1")
    fun observeActiveShift(uid: String): Flow<ShiftEntity?>

    @Query("SELECT * FROM shifts WHERE ownerUid = :uid AND syncStatus != 'SYNCED'")
    suspend fun getPendingShifts(uid: String): List<ShiftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShift(shift: ShiftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShifts(shifts: List<ShiftEntity>)

    @Query("UPDATE shifts SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :now WHERE ownerUid = :uid AND id = :id")
    suspend fun markShiftDeleted(uid: String, id: String, now: Long)

    @Query("DELETE FROM shifts WHERE ownerUid = :uid AND id = :id")
    suspend fun hardDeleteShift(uid: String, id: String)

    @Query("UPDATE shifts SET syncStatus = :status WHERE ownerUid = :uid AND id = :id")
    suspend fun updateSyncStatus(uid: String, id: String, status: String)
}

@Dao
interface StoreSettingsDao {
    @Query("SELECT * FROM store_settings WHERE ownerUid = :uid AND id = 'store_config' LIMIT 1")
    fun observeSettings(uid: String): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE ownerUid = :uid AND id = 'store_config' LIMIT 1")
    suspend fun getSettings(uid: String): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: StoreSettingsEntity)

    @Query("UPDATE store_settings SET syncStatus = :status WHERE ownerUid = :uid AND id = 'store_config'")
    suspend fun updateSyncStatus(uid: String, status: String)
}
