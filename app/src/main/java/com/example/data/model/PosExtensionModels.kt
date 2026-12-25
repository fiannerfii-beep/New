package com.example.data.model

import java.util.UUID

/**
 * Manual or automatic UI form-factor mode so users can comfortably operate
 * KasirKita on Android phones, Tablets, or PC/Desktop landscape screens.
 */
enum class DisplayMode(val label: String, val shortLabel: String, val emoji: String) {
    AUTO("Otomatis", "Auto", "🔄"),
    ANDROID("HP Android", "HP", "📱"),
    TABLET("Tablet", "Tab", "📲"),
    PC("PC Desktop", "PC", "🖥️");

    companion object {
        fun safeValueOf(raw: String?): DisplayMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class PrinterConnectionType(val label: String, val emoji: String) {
    BLUETOOTH("Bluetooth", "📶"),
    LAN("LAN / WiFi", "🌐"),
    USB("USB OTG", "🔌");

    companion object {
        fun safeValueOf(raw: String?): PrinterConnectionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BLUETOOTH
    }
}

data class PrinterConfig(
    val connectionType: PrinterConnectionType = PrinterConnectionType.BLUETOOTH,
    val name: String = "",
    val btAddress: String = "",
    val lanHost: String = "",
    val lanPort: Int = 9100,
    val usbDeviceName: String = "",
    val paperWidthMm: Int = 58,
    val enabled: Boolean = true
) {
    val isConfigured: Boolean
        get() = when (connectionType) {
            PrinterConnectionType.BLUETOOTH -> btAddress.isNotBlank()
            PrinterConnectionType.LAN -> lanHost.isNotBlank() && lanPort in 1..65535
            PrinterConnectionType.USB -> usbDeviceName.isNotBlank()
        }

    val summaryLabel: String
        get() = when (connectionType) {
            PrinterConnectionType.BLUETOOTH ->
                name.ifBlank { btAddress.ifBlank { "Belum dipilih" } }
            PrinterConnectionType.LAN ->
                if (lanHost.isNotBlank()) "$lanHost:$lanPort" else "IP belum diisi"
            PrinterConnectionType.USB ->
                name.ifBlank { usbDeviceName.ifBlank { "USB belum dipilih" } }
        }
}

data class MultiPrinterSettings(
    val cashierPrinter: PrinterConfig = PrinterConfig(),
    val kitchenPrinter: PrinterConfig = PrinterConfig(enabled = false),
    val autoPrintKitchenOnOrder: Boolean = false,
    val autoPrintKitchenOnCheckout: Boolean = false,
    val separateKitchenFromCashier: Boolean = true
)

enum class KitchenTicketStatus(val label: String, val emoji: String) {
    NEW("Baru", "🆕"),
    COOKING("Dimasak", "🔥"),
    READY("Siap Saji", "✅"),
    SERVED("Selesai", "🍽️");

    fun next(): KitchenTicketStatus? = when (this) {
        NEW -> COOKING
        COOKING -> READY
        READY -> SERVED
        SERVED -> null
    }

    companion object {
        fun safeValueOf(raw: String?): KitchenTicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

data class KitchenTicketItem(
    val productId: String,
    val productName: String,
    val quantity: Int,
    val note: String = "",
    val category: String = "Umum"
)

data class KitchenTicket(
    val id: String = "kds_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val ticketNumber: String,
    val orderNumber: String,
    val tableOrGuest: String,
    val orderType: String, // "OPEN BILL", "TAMBAHAN", "BAYAR LANGSUNG"
    val items: List<KitchenTicketItem>,
    val note: String = "",
    val status: KitchenTicketStatus = KitchenTicketStatus.NEW,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val dateYmd: String = ""
) {
    val totalQty: Int get() = items.sumOf { it.quantity }
}

data class OpenBill(
    val id: String = "bill_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val billNumber: String,
    val tableOrGuest: String,
    val items: List<CartItem>,
    /** Snapshot of quantity per productId already sent to the kitchen (KDS). */
    val sentQtyByProductId: Map<String, Int> = emptyMap(),
    val customerId: String = "",
    val customerName: String = "",
    val note: String = "",
    val manualDiscount: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val estimatedTotal: Double get() = items.sumOf { it.netLine }
}

data class ValuePackageItem(
    val productId: String,
    val productName: String,
    val quantity: Int,
    val normalUnitPrice: Double,
    val unitCostPrice: Double
)

data class ValuePackage(
    val id: String = "pkg_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val name: String,
    val description: String = "",
    val emoji: String = "🍱",
    val items: List<ValuePackageItem> = emptyList(),
    val bundlePrice: Double,
    val enabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val normalTotal: Double get() = items.sumOf { it.normalUnitPrice * it.quantity }
    val totalCostPrice: Double get() = items.sumOf { it.unitCostPrice * it.quantity }
    val savingsAmount: Double get() = (normalTotal - bundlePrice).coerceAtLeast(0.0)
    val savingsPercent: Double
        get() = if (normalTotal > 0.0) ((savingsAmount / normalTotal) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val contentsSummary: String
        get() = items.joinToString(" + ") { "${it.quantity}x ${it.productName}" }
}
