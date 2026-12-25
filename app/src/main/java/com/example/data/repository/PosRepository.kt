package com.example.data.repository

import com.example.data.local.PosDatabase
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.MovementType
import com.example.data.model.ProductEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.ShiftStatus
import com.example.data.model.StockMovementEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncStatus
import com.example.data.model.TransactionEntity
import com.example.data.remote.FirestoreSyncService
import com.example.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class PosRepository(
    private val database: PosDatabase,
    private val remote: FirestoreSyncService,
    private val userId: String
) {
    private val productDao = database.productDao()
    private val customerDao = database.customerDao()
    private val transactionDao = database.transactionDao()
    private val movementDao = database.stockMovementDao()
    private val expenseDao = database.expenseDao()
    private val shiftDao = database.shiftDao()
    private val settingsDao = database.storeSettingsDao()

    private val syncMutex = Mutex()

    fun observeProducts(): Flow<List<ProductEntity>> = productDao.observeProducts(userId)
    fun observeCustomers(): Flow<List<CustomerEntity>> = customerDao.observeCustomers(userId)
    fun observeTransactions(): Flow<List<TransactionEntity>> = transactionDao.observeTransactions(userId)
    fun observeMovements(): Flow<List<StockMovementEntity>> = movementDao.observeMovements(userId)
    fun observeExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeExpenses(userId)
    fun observeShifts(): Flow<List<ShiftEntity>> = shiftDao.observeShifts(userId)
    fun observeActiveShift(): Flow<ShiftEntity?> = shiftDao.observeActiveShift(userId)
    fun observeSettings(): Flow<StoreSettingsEntity> = settingsDao.observeSettings(userId).map {
        it ?: StoreSettingsEntity(ownerUid = userId)
    }

    suspend fun getSettings(): StoreSettingsEntity =
        settingsDao.getSettings(userId) ?: StoreSettingsEntity(ownerUid = userId)

    // --- Products ---
    suspend fun saveProduct(product: ProductEntity, initialMovement: Boolean = false): ProductEntity {
        val now = System.currentTimeMillis()
        val id = product.id.ifBlank { "prod_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val saved = product.copy(
            id = id,
            ownerUid = userId,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name,
            deletedLocally = false
        )
        productDao.upsertProduct(saved)
        if (initialMovement && saved.stock > 0) {
            recordMovementInternal(
                productId = saved.id,
                productName = saved.name,
                type = MovementType.IN,
                quantity = saved.stock,
                unitCost = saved.costPrice,
                note = "Stok awal produk",
                reference = saved.sku
            )
        }
        return saved
    }

    suspend fun deleteProduct(productId: String) {
        productDao.markProductDeleted(userId, productId, System.currentTimeMillis())
    }

    // --- Stock Movements (Create / Edit / Delete with automatic stock delta rollback) ---
    suspend fun adjustStock(
        product: ProductEntity,
        type: MovementType,
        quantity: Int,
        unitCost: Double,
        note: String,
        reference: String = ""
    ) {
        if (quantity <= 0) return
        val newStock = when (type) {
            MovementType.IN -> product.stock + quantity
            MovementType.OUT -> (product.stock - quantity).coerceAtLeast(0)
            MovementType.ADJUST -> quantity.coerceAtLeast(0)
        }
        val updated = product.copy(
            stock = newStock,
            costPrice = if (type == MovementType.IN && unitCost > 0) unitCost else product.costPrice,
            updatedAtMillis = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        productDao.upsertProduct(updated)
        recordMovementInternal(
            productId = product.id,
            productName = product.name,
            type = type,
            quantity = quantity,
            unitCost = unitCost.coerceAtLeast(0.0),
            note = note.ifBlank { type.label },
            reference = reference
        )
    }

    suspend fun updateStockMovement(
        original: StockMovementEntity,
        newType: MovementType,
        newQuantity: Int,
        newUnitCost: Double,
        newNote: String,
        newReference: String
    ) {
        if (newQuantity <= 0) return
        val now = System.currentTimeMillis()
        // Reconcile product stock delta cleanly when editing IN/OUT movements
        val product = productDao.getProductById(userId, original.productId)
        if (product != null && !product.deletedLocally) {
            val oldDelta = when (MovementType.safeValueOf(original.movementType)) {
                MovementType.IN -> original.quantity
                MovementType.OUT -> -original.quantity
                MovementType.ADJUST -> 0
            }
            val newDelta = when (newType) {
                MovementType.IN -> newQuantity
                MovementType.OUT -> -newQuantity
                MovementType.ADJUST -> 0
            }
            val netDelta = newDelta - oldDelta
            if (netDelta != 0) {
                productDao.upsertProduct(
                    product.copy(
                        stock = (product.stock + netDelta).coerceAtLeast(0),
                        updatedAtMillis = now,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
        }
        movementDao.upsertMovement(
            original.copy(
                movementType = newType.name,
                quantity = newQuantity,
                unitCost = newUnitCost.coerceAtLeast(0.0),
                note = newNote.trim().ifBlank { newType.label },
                reference = newReference.trim(),
                updatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name,
                deletedLocally = false
            )
        )
    }

    suspend fun deleteStockMovement(movement: StockMovementEntity, revertStock: Boolean = true) {
        val now = System.currentTimeMillis()
        if (revertStock) {
            val product = productDao.getProductById(userId, movement.productId)
            if (product != null && !product.deletedLocally) {
                val rollback = when (MovementType.safeValueOf(movement.movementType)) {
                    MovementType.IN -> -movement.quantity
                    MovementType.OUT -> movement.quantity
                    MovementType.ADJUST -> 0
                }
                if (rollback != 0) {
                    productDao.upsertProduct(
                        product.copy(
                            stock = (product.stock + rollback).coerceAtLeast(0),
                            updatedAtMillis = now,
                            syncStatus = SyncStatus.PENDING.name
                        )
                    )
                }
            }
        }
        movementDao.markMovementDeleted(userId, movement.id, now)
    }

    // --- Customers ---
    suspend fun saveCustomer(customer: CustomerEntity): CustomerEntity {
        val now = System.currentTimeMillis()
        val id = customer.id.ifBlank { "cust_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val saved = customer.copy(
            id = id,
            ownerUid = userId,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name,
            deletedLocally = false
        )
        customerDao.upsertCustomer(saved)
        return saved
    }

    suspend fun deleteCustomer(customerId: String) {
        customerDao.markCustomerDeleted(userId, customerId, System.currentTimeMillis())
    }

    // --- Expenses (Pengeluaran & Laba Rugi) ---
    suspend fun saveExpense(expense: ExpenseEntity): ExpenseEntity {
        val now = System.currentTimeMillis()
        val id = expense.id.ifBlank { "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val saved = expense.copy(
            id = id,
            ownerUid = userId,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name,
            deletedLocally = false
        )
        expenseDao.upsertExpense(saved)
        return saved
    }

    suspend fun deleteExpense(expenseId: String) {
        expenseDao.markExpenseDeleted(userId, expenseId, System.currentTimeMillis())
    }

    // --- Shifts (Open Shift / Tutup Shift & Uang Laci vs Sistem) ---
    suspend fun openShift(cashierName: String, openingCash: Double, notes: String): ShiftEntity {
        val now = System.currentTimeMillis()
        val shift = ShiftEntity(
            id = "shift_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            ownerUid = userId,
            cashierName = cashierName.trim().ifBlank { "Kasir" },
            status = ShiftStatus.OPEN.name,
            openingCash = openingCash.coerceAtLeast(0.0),
            expectedCash = openingCash.coerceAtLeast(0.0),
            actualCash = 0.0,
            cashSales = 0.0,
            nonCashSales = 0.0,
            drawerExpenses = 0.0,
            variance = 0.0,
            txCount = 0,
            notes = notes.trim(),
            openedAtMillis = now,
            closedAtMillis = 0L,
            dateYmd = Formatters.todayYmd(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name,
            deletedLocally = false
        )
        shiftDao.upsertShift(shift)
        return shift
    }

    suspend fun closeShift(
        activeShift: ShiftEntity,
        cashSales: Double,
        nonCashSales: Double,
        drawerExpenses: Double,
        txCount: Int,
        actualCash: Double,
        notes: String
    ): ShiftEntity {
        val now = System.currentTimeMillis()
        val expected = (activeShift.openingCash + cashSales - drawerExpenses).coerceAtLeast(0.0)
        val variance = actualCash - expected
        val closed = activeShift.copy(
            status = ShiftStatus.CLOSED.name,
            cashSales = cashSales,
            nonCashSales = nonCashSales,
            drawerExpenses = drawerExpenses,
            expectedCash = expected,
            actualCash = actualCash.coerceAtLeast(0.0),
            variance = variance,
            txCount = txCount,
            notes = notes.trim().ifBlank { activeShift.notes },
            closedAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name
        )
        shiftDao.upsertShift(closed)
        return closed
    }

    // --- Settings ---
    suspend fun saveSettings(settings: StoreSettingsEntity): StoreSettingsEntity {
        val now = System.currentTimeMillis()
        val saved = settings.copy(
            id = "store_config",
            ownerUid = userId,
            paperWidthMm = if (settings.paperWidthMm >= 80) 80 else 58,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name
        )
        settingsDao.upsertSettings(saved)
        return saved
    }

    // --- Checkout ---
    suspend fun commitCheckout(
        tx: TransactionEntity,
        selectedCustomer: CustomerEntity?
    ): TransactionEntity {
        val now = System.currentTimeMillis()
        val today = Formatters.todayYmd()
        val todayReceipts = transactionDao.getTodayReceiptNumbers(userId, today)
        val seq = Formatters.nextOrderSequence(todayReceipts)
        val txId = tx.id.ifBlank { "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val receiptNo = tx.receiptNumber.ifBlank { Formatters.generateReceiptNumber(seq) }

        val savedTx = tx.copy(
            id = txId,
            ownerUid = userId,
            receiptNumber = receiptNo,
            dateYmd = today,
            monthYm = Formatters.currentMonthYm(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name
        )
        transactionDao.upsertTransaction(savedTx)

        val lineItems = Formatters.decodeLineItems(savedTx.itemsJson)
        lineItems.forEach { line ->
            if (!line.productId.startsWith("custom_")) {
                val currentProduct = productDao.getProductById(userId, line.productId)
                if (currentProduct != null) {
                    val updatedStock = (currentProduct.stock - line.quantity).coerceAtLeast(0)
                    productDao.upsertProduct(
                        currentProduct.copy(
                            stock = updatedStock,
                            updatedAtMillis = now,
                            syncStatus = SyncStatus.PENDING.name
                        )
                    )
                }
                recordMovementInternal(
                    productId = line.productId,
                    productName = line.productName,
                    type = MovementType.OUT,
                    quantity = line.quantity,
                    unitCost = line.unitCostPrice,
                    note = "Penjualan POS",
                    reference = receiptNo
                )
            }
        }

        if (selectedCustomer != null) {
            val fresh = customerDao.getCustomerById(userId, selectedCustomer.id) ?: selectedCustomer
            val earnedPoints = (savedTx.totalAmount / 10_000.0).toInt().coerceAtLeast(0)
            customerDao.upsertCustomer(
                fresh.copy(
                    points = fresh.points + earnedPoints,
                    totalSpent = fresh.totalSpent + savedTx.totalAmount,
                    updatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }

        return savedTx
    }

    private suspend fun recordMovementInternal(
        productId: String,
        productName: String,
        type: MovementType,
        quantity: Int,
        unitCost: Double,
        note: String,
        reference: String
    ) {
        val now = System.currentTimeMillis()
        val mov = StockMovementEntity(
            id = "mov_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            ownerUid = userId,
            productId = productId,
            productName = productName,
            movementType = type.name,
            quantity = quantity.coerceAtLeast(1),
            unitCost = unitCost.coerceAtLeast(0.0),
            note = note,
            reference = reference,
            dateYmd = Formatters.todayYmd(),
            monthYm = Formatters.currentMonthYm(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.PENDING.name,
            deletedLocally = false
        )
        movementDao.upsertMovement(mov)
    }

    suspend fun countPendingItems(): Int {
        val p = productDao.getPendingProducts(userId).size
        val c = customerDao.getPendingCustomers(userId).size
        val t = transactionDao.getPendingTransactions(userId).size
        val m = movementDao.getPendingMovements(userId).size
        val e = expenseDao.getPendingExpenses(userId).size
        val sh = shiftDao.getPendingShifts(userId).size
        val s = if (settingsDao.getSettings(userId)?.syncStatus == SyncStatus.PENDING.name) 1 else 0
        return p + c + t + m + e + sh + s
    }

    suspend fun syncAll(): Result<Int> = syncMutex.withLock {
        try {
            var syncedCount = 0
            val errors = mutableListOf<String>()

            productDao.getPendingProducts(userId).forEach { prod ->
                remote.pushProduct(userId, prod)
                    .onSuccess {
                        if (prod.deletedLocally) productDao.hardDeleteProduct(userId, prod.id)
                        else productDao.updateSyncStatus(userId, prod.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        productDao.updateSyncStatus(userId, prod.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron produk")
                    }
            }

            customerDao.getPendingCustomers(userId).forEach { cust ->
                remote.pushCustomer(userId, cust)
                    .onSuccess {
                        if (cust.deletedLocally) customerDao.hardDeleteCustomer(userId, cust.id)
                        else customerDao.updateSyncStatus(userId, cust.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        customerDao.updateSyncStatus(userId, cust.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron pelanggan")
                    }
            }

            transactionDao.getPendingTransactions(userId).forEach { tx ->
                remote.pushTransaction(userId, tx)
                    .onSuccess {
                        transactionDao.updateSyncStatus(userId, tx.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        transactionDao.updateSyncStatus(userId, tx.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron transaksi")
                    }
            }

            movementDao.getPendingMovements(userId).forEach { mov ->
                remote.pushStockMovement(userId, mov)
                    .onSuccess {
                        if (mov.deletedLocally) movementDao.hardDeleteMovement(userId, mov.id)
                        else movementDao.updateSyncStatus(userId, mov.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        movementDao.updateSyncStatus(userId, mov.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron mutasi stok")
                    }
            }

            expenseDao.getPendingExpenses(userId).forEach { exp ->
                remote.pushExpense(userId, exp)
                    .onSuccess {
                        if (exp.deletedLocally) expenseDao.hardDeleteExpense(userId, exp.id)
                        else expenseDao.updateSyncStatus(userId, exp.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        expenseDao.updateSyncStatus(userId, exp.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron biaya")
                    }
            }

            shiftDao.getPendingShifts(userId).forEach { sh ->
                remote.pushShift(userId, sh)
                    .onSuccess {
                        if (sh.deletedLocally) shiftDao.hardDeleteShift(userId, sh.id)
                        else shiftDao.updateSyncStatus(userId, sh.id, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        shiftDao.updateSyncStatus(userId, sh.id, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron shift")
                    }
            }

            val localSettings = settingsDao.getSettings(userId)
            if (localSettings != null && localSettings.syncStatus != SyncStatus.SYNCED.name) {
                remote.pushSettings(userId, localSettings)
                    .onSuccess {
                        settingsDao.updateSyncStatus(userId, SyncStatus.SYNCED.name)
                        syncedCount++
                    }
                    .onFailure {
                        settingsDao.updateSyncStatus(userId, SyncStatus.FAILED.name)
                        errors.add(it.message ?: "Gagal sinkron pengaturan")
                    }
            }

            // Pull cloud changes for clean local records
            val pendingProdIds = productDao.getPendingProducts(userId).map { it.id }.toSet()
            remote.pullProducts(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingProdIds }
                if (toMerge.isNotEmpty()) productDao.upsertProducts(toMerge)
            }

            val pendingCustIds = customerDao.getPendingCustomers(userId).map { it.id }.toSet()
            remote.pullCustomers(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingCustIds }
                if (toMerge.isNotEmpty()) customerDao.upsertCustomers(toMerge)
            }

            val pendingTxIds = transactionDao.getPendingTransactions(userId).map { it.id }.toSet()
            remote.pullTransactions(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingTxIds }
                if (toMerge.isNotEmpty()) transactionDao.upsertTransactions(toMerge)
            }

            val pendingMovIds = movementDao.getPendingMovements(userId).map { it.id }.toSet()
            remote.pullMovements(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingMovIds }
                if (toMerge.isNotEmpty()) movementDao.upsertMovements(toMerge)
            }

            val pendingExpIds = expenseDao.getPendingExpenses(userId).map { it.id }.toSet()
            remote.pullExpenses(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingExpIds }
                if (toMerge.isNotEmpty()) expenseDao.upsertExpenses(toMerge)
            }

            val pendingShiftIds = shiftDao.getPendingShifts(userId).map { it.id }.toSet()
            remote.pullShifts(userId).onSuccess { list ->
                val toMerge = list.filter { it.id !in pendingShiftIds }
                if (toMerge.isNotEmpty()) shiftDao.upsertShifts(toMerge)
            }

            if (localSettings == null || localSettings.syncStatus == SyncStatus.SYNCED.name) {
                remote.pullSettings(userId).onSuccess { cloudSettings ->
                    if (cloudSettings != null) settingsDao.upsertSettings(cloudSettings)
                }
            }

            if (errors.isNotEmpty()) Result.failure(IllegalStateException(errors.first()))
            else Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
