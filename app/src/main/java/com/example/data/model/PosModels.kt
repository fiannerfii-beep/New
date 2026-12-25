package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import androidx.annotation.Keep

enum class SyncStatus {
    PENDING,
    SYNCED,
    FAILED
}

enum class MemberTier(val label: String, val defaultDiscount: Double) {
    REGULER("Reguler", 0.0),
    SILVER("Silver", 5.0),
    GOLD("Gold", 10.0),
    PLATINUM("Platinum", 15.0);

    companion object {
        fun safeValueOf(raw: String): MemberTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: REGULER
    }
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    TUNAI("Tunai", "Tunai"),
    QRIS("QRIS", "QRIS"),
    TRANSFER("Transfer Bank", "Transfer"),
    E_WALLET("E-Wallet", "E-Wallet"),
    KARTU_DEBIT("Kartu Debit", "Debit"),
    KARTU_KREDIT("Kartu Kredit", "Kredit");

    companion object {
        fun safeValueOf(raw: String): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TUNAI
    }
}

enum class MovementType(val label: String) {
    IN("Barang Masuk"),
    OUT("Barang Keluar"),
    ADJUST("Penyesuaian");

    companion object {
        fun safeValueOf(raw: String): MovementType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADJUST
    }
}

enum class ShiftStatus(val label: String) {
    OPEN("Shift Buka"),
    CLOSED("Shift Tutup");

    companion object {
        fun safeValueOf(raw: String): ShiftStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLOSED
    }
}

enum class ExpenseCategory(val label: String, val emoji: String) {
    BELI_STOK("Beli Stok Habis", "📦"),
    IURAN("Iuran Bulanan", "🧾"),
    LISTRIK("Listrik", "⚡"),
    AIR_GAS("Air & Gas", "💧"),
    GAJI("Gaji Karyawan", "👥"),
    SEWA("Sewa Tempat", "🏠"),
    INTERNET("Internet / WiFi", "📶"),
    KEMASAN("Kemasan", "🛍️"),
    TRANSPORT("Transportasi", "🛵"),
    OPERASIONAL("Operasional Lain", "🔧");

    companion object {
        fun emojiFor(categoryLabel: String): String =
            entries.firstOrNull {
                it.label.equals(categoryLabel, ignoreCase = true) ||
                    it.name.equals(categoryLabel, ignoreCase = true)
            }?.emoji ?: "💸"
    }
}

// --- Room Local Entities (Offline-first SSOT with Sync Tracking) ---

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val sku: String,
    val name: String,
    val category: String,
    val unit: String = "pcs",
    val costPrice: Double,
    val sellPrice: Double,
    val discountPercent: Double = 0.0,
    val stock: Int,
    val minStock: Int = 5,
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val deletedLocally: Boolean = false
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val phone: String,
    val tier: String = MemberTier.REGULER.name,
    val discountPercent: Double = 0.0,
    val points: Int = 0,
    val totalSpent: Double = 0.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val deletedLocally: Boolean = false
)

data class TransactionLineItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val unitSellPrice: Double = 0.0,
    val unitCostPrice: Double = 0.0,
    val discountPercent: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val receiptNumber: String,
    val customerId: String = "",
    val customerName: String = "Pelanggan Umum",
    val customerPhone: String = "",
    val itemsJson: String,
    val itemCount: Int,
    val subtotal: Double,
    val productDiscount: Double,
    val memberDiscount: Double,
    val manualDiscount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val taxInclusive: Boolean,
    val totalAmount: Double,
    val costOfGoodsTotal: Double,
    val grossProfit: Double,
    val paymentMethod: String,
    val amountPaid: Double,
    val changeAmount: Double,
    val notes: String = "",
    val dateYmd: String,
    val monthYm: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name
)

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val productId: String,
    val productName: String,
    val movementType: String, // IN, OUT, ADJUST
    val quantity: Int,
    val unitCost: Double,
    val note: String,
    val reference: String = "",
    val dateYmd: String,
    val monthYm: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val deletedLocally: Boolean = false
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val title: String,
    val category: String,
    val amount: Double,
    val note: String = "",
    val paidFromDrawer: Boolean = true,
    val dateYmd: String,
    val monthYm: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val deletedLocally: Boolean = false
)

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val cashierName: String,
    val status: String = ShiftStatus.OPEN.name,
    val openingCash: Double = 0.0,
    val expectedCash: Double = 0.0,
    val actualCash: Double = 0.0,
    val cashSales: Double = 0.0,
    val nonCashSales: Double = 0.0,
    val drawerExpenses: Double = 0.0,
    val variance: Double = 0.0,
    val txCount: Int = 0,
    val notes: String = "",
    val openedAtMillis: Long = System.currentTimeMillis(),
    val closedAtMillis: Long = 0L,
    val dateYmd: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val deletedLocally: Boolean = false
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: String = "store_config",
    val ownerUid: String,
    val storeName: String = "KasirKita Store",
    val storeAddress: String = "Indonesia",
    val storePhone: String = "",
    val receiptFooter: String = "Terima kasih telah berbelanja!",
    val taxEnabled: Boolean = false,
    val taxPercent: Double = 11.0,
    val taxInclusive: Boolean = false,
    val globalDiscountPercent: Double = 0.0,
    val paperWidthMm: Int = 58,
    val printerName: String = "",
    val printerAddress: String = "",
    val themeKey: String = "EMERALD",
    val fontKey: String = "JAKARTA",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name
)

// --- Firestore Read DTOs (with @Keep, @IgnoreExtraProperties, @DocumentId, default values) ---

@Keep
@IgnoreExtraProperties
data class FsProduct(
    @DocumentId val id: String = "",
    val sku: String = "",
    val name: String = "",
    val category: String = "",
    val unit: String = "pcs",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val discountPercent: Double = 0.0,
    val stock: Long = 0L,
    val minStock: Long = 5L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCustomer(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val tier: String = MemberTier.REGULER.name,
    val discountPercent: Double = 0.0,
    val points: Long = 0L,
    val totalSpent: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStoreSettings(
    @DocumentId val id: String = "store_config",
    val storeName: String = "KasirKita Store",
    val storeAddress: String = "",
    val storePhone: String = "",
    val receiptFooter: String = "Terima kasih telah berbelanja!",
    val taxEnabled: Boolean = false,
    val taxPercent: Double = 11.0,
    val taxInclusive: Boolean = false,
    val globalDiscountPercent: Double = 0.0,
    val paperWidthMm: Long = 58L,
    val printerName: String = "",
    val printerAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- UI & Analytics Models ---

data class CartItem(
    val product: ProductEntity,
    val quantity: Int = 1,
    val extraDiscountPercent: Double = 0.0
) {
    val grossLine: Double get() = product.sellPrice * quantity
    val effectiveDiscountPercent: Double
        get() = (product.discountPercent + extraDiscountPercent).coerceIn(0.0, 100.0)
    val productDiscountAmount: Double get() = grossLine * (effectiveDiscountPercent / 100.0)
    val netLine: Double get() = (grossLine - productDiscountAmount).coerceAtLeast(0.0)
    val costLine: Double get() = product.costPrice * quantity
}

data class DailySalesPoint(
    val dateYmd: String,
    val shortLabel: String,
    val revenue: Double,
    val profit: Double,
    val txCount: Int
)

data class MonthlyMovementPoint(
    val monthYm: String,
    val shortLabel: String,
    val qtyIn: Int,
    val qtyOut: Int
)

data class PaymentBreakdown(
    val method: PaymentMethod,
    val amount: Double,
    val count: Int
)

data class BestSellingProduct(
    val productKey: String,
    val productName: String,
    val category: String,
    val totalQtySold: Int,
    val totalRevenue: Double,
    val totalProfit: Double,
    val sharePercent: Double
)

data class PnLSummary(
    val periodLabel: String,
    val grossRevenue: Double,
    val totalDiscounts: Double,
    val taxCollected: Double,
    val netSales: Double,
    val costOfGoodsSold: Double,
    val grossProfit: Double,
    val operatingExpenses: Double,
    val netProfit: Double
)

data class SyncBadgeState(
    val online: Boolean = true,
    val syncing: Boolean = false,
    val pendingCount: Int = 0,
    val lastSyncLabel: String = "Belum sinkron",
    val lastError: String? = null
)

data class StoreProfileExtras(
    val tagline: String = "",
    val email: String = "",
    val instagram: String = "",
    val website: String = "",
    val npwp: String = "",
    val operatingHours: String = "",
    val receiptHeaderNote: String = ""
) {
    companion object {
        val EMPTY = StoreProfileExtras()
    }
}

data class ParkedOrder(
    val id: String,
    val label: String,
    val createdAtMillis: Long,
    val items: List<CartItem>,
    val customerId: String = "",
    val customerName: String = "",
    val guestName: String = "",
    val manualDiscount: Double = 0.0
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val estimatedTotal: Double get() = items.sumOf { it.netLine }
}

