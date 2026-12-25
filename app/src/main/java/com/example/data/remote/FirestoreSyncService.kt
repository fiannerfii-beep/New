package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.MemberTier
import com.example.data.model.MovementType
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.ShiftStatus
import com.example.data.model.StockMovementEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionLineItem
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreSyncService(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna belum masuk dengan Google.")
        check(current == expectedUid) { "Akun aktif berubah; sinkronisasi dibatalkan." }
        return current
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    suspend fun pushProduct(uid: String, item: ProductEntity): Result<Unit> {
        val path = "users/$uid/products/${item.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("products").document(item.id)
            if (item.deletedLocally) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            val existingSnap = docRef.get().await()
            val common = mapOf(
                "sku" to item.sku.take(40).ifBlank { "SKU" },
                "name" to item.name.take(120).ifBlank { "Produk" },
                "category" to item.category.take(60).ifBlank { "Umum" },
                "unit" to item.unit.take(24).ifBlank { "pcs" },
                "costPrice" to item.costPrice.coerceAtLeast(0.0),
                "sellPrice" to item.sellPrice.coerceAtLeast(0.0),
                "discountPercent" to item.discountPercent.coerceIn(0.0, 100.0),
                "stock" to item.stock.coerceAtLeast(0).toLong(),
                "minStock" to item.minStock.coerceAtLeast(0).toLong(),
                "active" to item.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushCustomer(uid: String, item: CustomerEntity): Result<Unit> {
        val path = "users/$uid/customers/${item.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("customers").document(item.id)
            if (item.deletedLocally) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            val existingSnap = docRef.get().await()
            val common = mapOf(
                "name" to item.name.take(120).ifBlank { "Pelanggan" },
                "phone" to item.phone.take(30),
                "tier" to MemberTier.safeValueOf(item.tier).name,
                "discountPercent" to item.discountPercent.coerceIn(0.0, 100.0),
                "points" to item.points.coerceAtLeast(0).toLong(),
                "totalSpent" to item.totalSpent.coerceAtLeast(0.0),
                "notes" to item.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushTransaction(uid: String, tx: TransactionEntity): Result<Unit> {
        val path = "users/$uid/transactions/${tx.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("transactions").document(tx.id)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "notes" to tx.notes.take(500),
                        "customerName" to tx.customerName.take(120),
                        "customerPhone" to tx.customerPhone.take(30),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val nativeItems = Formatters.decodeLineItems(tx.itemsJson).take(100).map { line ->
                    mapOf(
                        "productId" to line.productId,
                        "productName" to line.productName.take(120),
                        "quantity" to line.quantity.toLong(),
                        "unitSellPrice" to line.unitSellPrice,
                        "unitCostPrice" to line.unitCostPrice,
                        "discountPercent" to line.discountPercent,
                        "lineTotal" to line.lineTotal,
                    )
                }
                docRef.set(
                    mapOf(
                        "receiptNumber" to tx.receiptNumber.take(60),
                        "customerId" to tx.customerId.take(128),
                        "customerName" to tx.customerName.take(120),
                        "customerPhone" to tx.customerPhone.take(30),
                        "items" to nativeItems,
                        "itemCount" to tx.itemCount.coerceAtLeast(1).toLong(),
                        "subtotal" to tx.subtotal.coerceAtLeast(0.0),
                        "productDiscount" to tx.productDiscount.coerceAtLeast(0.0),
                        "memberDiscount" to tx.memberDiscount.coerceAtLeast(0.0),
                        "manualDiscount" to tx.manualDiscount.coerceAtLeast(0.0),
                        "taxPercent" to tx.taxPercent.coerceIn(0.0, 100.0),
                        "taxAmount" to tx.taxAmount.coerceAtLeast(0.0),
                        "taxInclusive" to tx.taxInclusive,
                        "totalAmount" to tx.totalAmount.coerceAtLeast(0.0),
                        "costOfGoodsTotal" to tx.costOfGoodsTotal.coerceAtLeast(0.0),
                        "grossProfit" to tx.grossProfit,
                        "paymentMethod" to PaymentMethod.safeValueOf(tx.paymentMethod).name,
                        "amountPaid" to tx.amountPaid.coerceAtLeast(0.0),
                        "changeAmount" to tx.changeAmount.coerceAtLeast(0.0),
                        "notes" to tx.notes.take(500),
                        "dateYmd" to tx.dateYmd,
                        "monthYm" to tx.monthYm,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushStockMovement(uid: String, mov: StockMovementEntity): Result<Unit> {
        val path = "users/$uid/stock_movements/${mov.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("stock_movements").document(mov.id)
            if (mov.deletedLocally) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "productName" to mov.productName.take(120),
                        "movementType" to MovementType.safeValueOf(mov.movementType).name,
                        "quantity" to mov.quantity.coerceAtLeast(1).toLong(),
                        "unitCost" to mov.unitCost.coerceAtLeast(0.0),
                        "note" to mov.note.take(300),
                        "reference" to mov.reference.take(80),
                        "dateYmd" to mov.dateYmd,
                        "monthYm" to mov.monthYm,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to mov.productId.take(128),
                        "productName" to mov.productName.take(120),
                        "movementType" to MovementType.safeValueOf(mov.movementType).name,
                        "quantity" to mov.quantity.coerceAtLeast(1).toLong(),
                        "unitCost" to mov.unitCost.coerceAtLeast(0.0),
                        "note" to mov.note.take(300),
                        "reference" to mov.reference.take(80),
                        "dateYmd" to mov.dateYmd,
                        "monthYm" to mov.monthYm,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushExpense(uid: String, exp: ExpenseEntity): Result<Unit> {
        val path = "users/$uid/expenses/${exp.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("expenses").document(exp.id)
            if (exp.deletedLocally) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            val existingSnap = docRef.get().await()
            val common = mapOf(
                "title" to exp.title.take(120),
                "category" to exp.category.take(60),
                "amount" to exp.amount.coerceAtLeast(0.0),
                "note" to exp.note.take(400),
                "paidFromDrawer" to exp.paidFromDrawer,
                "dateYmd" to exp.dateYmd,
                "monthYm" to exp.monthYm,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushShift(uid: String, shift: ShiftEntity): Result<Unit> {
        val path = "users/$uid/shifts/${shift.id}"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("shifts").document(shift.id)
            if (shift.deletedLocally) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            val existingSnap = docRef.get().await()
            val common = mapOf(
                "cashierName" to shift.cashierName.take(80).ifBlank { "Kasir" },
                "status" to ShiftStatus.safeValueOf(shift.status).name,
                "openingCash" to shift.openingCash.coerceAtLeast(0.0),
                "expectedCash" to shift.expectedCash.coerceAtLeast(0.0),
                "actualCash" to shift.actualCash.coerceAtLeast(0.0),
                "cashSales" to shift.cashSales.coerceAtLeast(0.0),
                "nonCashSales" to shift.nonCashSales.coerceAtLeast(0.0),
                "drawerExpenses" to shift.drawerExpenses.coerceAtLeast(0.0),
                "variance" to shift.variance,
                "txCount" to shift.txCount.coerceAtLeast(0).toLong(),
                "notes" to shift.notes.take(400),
                "closedAtMillis" to shift.closedAtMillis.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(
                    common + mapOf(
                        "openedAtMillis" to shift.openedAtMillis.coerceAtLeast(0L),
                        "dateYmd" to shift.dateYmd,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushSettings(uid: String, settings: StoreSettingsEntity): Result<Unit> {
        val path = "users/$uid/settings/store_config"
        return try {
            requireUid(uid)
            val docRef = userRoot(uid).collection("settings").document("store_config")
            val validWidth = if (settings.paperWidthMm >= 80) 80L else 58L
            val validTheme = AppTheme.fromKey(settings.themeKey).key
            val validFont = AppFont.fromKey(settings.fontKey).key
            val existingSnap = docRef.get().await()
            val common = mapOf(
                "storeName" to settings.storeName.take(100).ifBlank { "KasirKita Store" },
                "storeAddress" to settings.storeAddress.take(240),
                "storePhone" to settings.storePhone.take(30),
                "receiptFooter" to settings.receiptFooter.take(240),
                "taxEnabled" to settings.taxEnabled,
                "taxPercent" to settings.taxPercent.coerceIn(0.0, 100.0),
                "taxInclusive" to settings.taxInclusive,
                "globalDiscountPercent" to settings.globalDiscountPercent.coerceIn(0.0, 100.0),
                "paperWidthMm" to validWidth,
                "printerName" to settings.printerName.take(100),
                "printerAddress" to settings.printerAddress.take(64),
                "themeKey" to validTheme,
                "fontKey" to validFont,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PULL Helpers ---

    suspend fun pullProducts(uid: String): Result<List<ProductEntity>> = pullList(uid, "products") { doc ->
        val d = doc.data ?: return@pullList null
        ProductEntity(
            id = doc.id,
            ownerUid = uid,
            sku = (d["sku"] as? String).orEmpty(),
            name = (d["name"] as? String).orEmpty(),
            category = (d["category"] as? String).orEmpty(),
            unit = (d["unit"] as? String).orEmpty().ifBlank { "pcs" },
            costPrice = (d["costPrice"] as? Number)?.toDouble() ?: 0.0,
            sellPrice = (d["sellPrice"] as? Number)?.toDouble() ?: 0.0,
            discountPercent = (d["discountPercent"] as? Number)?.toDouble() ?: 0.0,
            stock = (d["stock"] as? Number)?.toInt() ?: 0,
            minStock = (d["minStock"] as? Number)?.toInt() ?: 5,
            active = d["active"] as? Boolean ?: true,
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name,
            deletedLocally = false
        )
    }

    suspend fun pullCustomers(uid: String): Result<List<CustomerEntity>> = pullList(uid, "customers") { doc ->
        val d = doc.data ?: return@pullList null
        CustomerEntity(
            id = doc.id,
            ownerUid = uid,
            name = (d["name"] as? String).orEmpty(),
            phone = (d["phone"] as? String).orEmpty(),
            tier = MemberTier.safeValueOf((d["tier"] as? String).orEmpty()).name,
            discountPercent = (d["discountPercent"] as? Number)?.toDouble() ?: 0.0,
            points = (d["points"] as? Number)?.toInt() ?: 0,
            totalSpent = (d["totalSpent"] as? Number)?.toDouble() ?: 0.0,
            notes = (d["notes"] as? String).orEmpty(),
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name,
            deletedLocally = false
        )
    }

    suspend fun pullTransactions(uid: String): Result<List<TransactionEntity>> = pullList(uid, "transactions") { doc ->
        val d = doc.data ?: return@pullList null
        val rawItems = d["items"] as? List<*> ?: emptyList<Any>()
        val items = rawItems.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            TransactionLineItem(
                productId = (m["productId"] as? String).orEmpty(),
                productName = (m["productName"] as? String).orEmpty(),
                quantity = (m["quantity"] as? Number)?.toInt() ?: 1,
                unitSellPrice = (m["unitSellPrice"] as? Number)?.toDouble() ?: 0.0,
                unitCostPrice = (m["unitCostPrice"] as? Number)?.toDouble() ?: 0.0,
                discountPercent = (m["discountPercent"] as? Number)?.toDouble() ?: 0.0,
                lineTotal = (m["lineTotal"] as? Number)?.toDouble() ?: 0.0,
            )
        }
        TransactionEntity(
            id = doc.id,
            ownerUid = uid,
            receiptNumber = (d["receiptNumber"] as? String).orEmpty(),
            customerId = (d["customerId"] as? String).orEmpty(),
            customerName = (d["customerName"] as? String).orEmpty().ifBlank { "Pelanggan Umum" },
            customerPhone = (d["customerPhone"] as? String).orEmpty(),
            itemsJson = Formatters.encodeLineItems(items),
            itemCount = (d["itemCount"] as? Number)?.toInt() ?: items.sumOf { it.quantity },
            subtotal = (d["subtotal"] as? Number)?.toDouble() ?: 0.0,
            productDiscount = (d["productDiscount"] as? Number)?.toDouble() ?: 0.0,
            memberDiscount = (d["memberDiscount"] as? Number)?.toDouble() ?: 0.0,
            manualDiscount = (d["manualDiscount"] as? Number)?.toDouble() ?: 0.0,
            taxPercent = (d["taxPercent"] as? Number)?.toDouble() ?: 0.0,
            taxAmount = (d["taxAmount"] as? Number)?.toDouble() ?: 0.0,
            taxInclusive = d["taxInclusive"] as? Boolean ?: false,
            totalAmount = (d["totalAmount"] as? Number)?.toDouble() ?: 0.0,
            costOfGoodsTotal = (d["costOfGoodsTotal"] as? Number)?.toDouble() ?: 0.0,
            grossProfit = (d["grossProfit"] as? Number)?.toDouble() ?: 0.0,
            paymentMethod = PaymentMethod.safeValueOf((d["paymentMethod"] as? String).orEmpty()).name,
            amountPaid = (d["amountPaid"] as? Number)?.toDouble() ?: 0.0,
            changeAmount = (d["changeAmount"] as? Number)?.toDouble() ?: 0.0,
            notes = (d["notes"] as? String).orEmpty(),
            dateYmd = (d["dateYmd"] as? String).orEmpty().ifBlank { Formatters.todayYmd() },
            monthYm = (d["monthYm"] as? String).orEmpty().ifBlank { Formatters.currentMonthYm() },
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name
        )
    }

    suspend fun pullMovements(uid: String): Result<List<StockMovementEntity>> = pullList(uid, "stock_movements") { doc ->
        val d = doc.data ?: return@pullList null
        StockMovementEntity(
            id = doc.id,
            ownerUid = uid,
            productId = (d["productId"] as? String).orEmpty(),
            productName = (d["productName"] as? String).orEmpty(),
            movementType = MovementType.safeValueOf((d["movementType"] as? String).orEmpty()).name,
            quantity = (d["quantity"] as? Number)?.toInt() ?: 1,
            unitCost = (d["unitCost"] as? Number)?.toDouble() ?: 0.0,
            note = (d["note"] as? String).orEmpty(),
            reference = (d["reference"] as? String).orEmpty(),
            dateYmd = (d["dateYmd"] as? String).orEmpty().ifBlank { Formatters.todayYmd() },
            monthYm = (d["monthYm"] as? String).orEmpty().ifBlank { Formatters.currentMonthYm() },
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name,
            deletedLocally = false
        )
    }

    suspend fun pullExpenses(uid: String): Result<List<ExpenseEntity>> = pullList(uid, "expenses") { doc ->
        val d = doc.data ?: return@pullList null
        ExpenseEntity(
            id = doc.id,
            ownerUid = uid,
            title = (d["title"] as? String).orEmpty(),
            category = (d["category"] as? String).orEmpty(),
            amount = (d["amount"] as? Number)?.toDouble() ?: 0.0,
            note = (d["note"] as? String).orEmpty(),
            paidFromDrawer = d["paidFromDrawer"] as? Boolean ?: true,
            dateYmd = (d["dateYmd"] as? String).orEmpty().ifBlank { Formatters.todayYmd() },
            monthYm = (d["monthYm"] as? String).orEmpty().ifBlank { Formatters.currentMonthYm() },
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name,
            deletedLocally = false
        )
    }

    suspend fun pullShifts(uid: String): Result<List<ShiftEntity>> = pullList(uid, "shifts") { doc ->
        val d = doc.data ?: return@pullList null
        ShiftEntity(
            id = doc.id,
            ownerUid = uid,
            cashierName = (d["cashierName"] as? String).orEmpty().ifBlank { "Kasir" },
            status = ShiftStatus.safeValueOf((d["status"] as? String).orEmpty()).name,
            openingCash = (d["openingCash"] as? Number)?.toDouble() ?: 0.0,
            expectedCash = (d["expectedCash"] as? Number)?.toDouble() ?: 0.0,
            actualCash = (d["actualCash"] as? Number)?.toDouble() ?: 0.0,
            cashSales = (d["cashSales"] as? Number)?.toDouble() ?: 0.0,
            nonCashSales = (d["nonCashSales"] as? Number)?.toDouble() ?: 0.0,
            drawerExpenses = (d["drawerExpenses"] as? Number)?.toDouble() ?: 0.0,
            variance = (d["variance"] as? Number)?.toDouble() ?: 0.0,
            txCount = (d["txCount"] as? Number)?.toInt() ?: 0,
            notes = (d["notes"] as? String).orEmpty(),
            openedAtMillis = (d["openedAtMillis"] as? Number)?.toLong() ?: doc.timestampMillis("createdAt"),
            closedAtMillis = (d["closedAtMillis"] as? Number)?.toLong() ?: 0L,
            dateYmd = (d["dateYmd"] as? String).orEmpty().ifBlank { Formatters.todayYmd() },
            createdAtMillis = doc.timestampMillis("createdAt"),
            updatedAtMillis = doc.timestampMillis("updatedAt"),
            syncStatus = SyncStatus.SYNCED.name,
            deletedLocally = false
        )
    }

    suspend fun pullSettings(uid: String): Result<StoreSettingsEntity?> {
        val path = "users/$uid/settings/store_config"
        return try {
            requireUid(uid)
            val doc = userRoot(uid).collection("settings").document("store_config").get().await()
            if (!doc.exists()) return Result.success(null)
            val d = doc.data ?: return Result.success(null)
            Result.success(
                StoreSettingsEntity(
                    id = "store_config",
                    ownerUid = uid,
                    storeName = (d["storeName"] as? String).orEmpty().ifBlank { "KasirKita Store" },
                    storeAddress = (d["storeAddress"] as? String).orEmpty(),
                    storePhone = (d["storePhone"] as? String).orEmpty(),
                    receiptFooter = (d["receiptFooter"] as? String).orEmpty().ifBlank { "Terima kasih telah berbelanja!" },
                    taxEnabled = d["taxEnabled"] as? Boolean ?: false,
                    taxPercent = (d["taxPercent"] as? Number)?.toDouble() ?: 11.0,
                    taxInclusive = d["taxInclusive"] as? Boolean ?: false,
                    globalDiscountPercent = (d["globalDiscountPercent"] as? Number)?.toDouble() ?: 0.0,
                    paperWidthMm = ((d["paperWidthMm"] as? Number)?.toInt() ?: 58).let { if (it >= 80) 80 else 58 },
                    printerName = (d["printerName"] as? String).orEmpty(),
                    printerAddress = (d["printerAddress"] as? String).orEmpty(),
                    themeKey = AppTheme.fromKey((d["themeKey"] as? String).orEmpty()).key,
                    fontKey = AppFont.fromKey((d["fontKey"] as? String).orEmpty()).key,
                    createdAtMillis = doc.timestampMillis("createdAt"),
                    updatedAtMillis = doc.timestampMillis("updatedAt"),
                    syncStatus = SyncStatus.SYNCED.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private suspend fun <T> pullList(
        uid: String,
        collection: String,
        mapper: (DocumentSnapshot) -> T?
    ): Result<List<T>> {
        val path = "users/$uid/$collection"
        return try {
            requireUid(uid)
            val snap = userRoot(uid).collection(collection).get().await()
            Result.success(snap.documents.mapNotNull(mapper))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.timestampMillis(field: String): Long {
        val ts = getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ts?.toDate()?.time ?: System.currentTimeMillis()
    }
}
