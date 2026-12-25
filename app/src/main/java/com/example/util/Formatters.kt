package com.example.util

import com.example.data.model.PaymentMethod
import com.example.data.model.StoreProfileExtras
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionLineItem
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
    @Volatile
    var activeProfileExtras: StoreProfileExtras = StoreProfileExtras.EMPTY

    private val localeId = Locale("in", "ID")
    private val rupiahFormat = NumberFormat.getNumberInstance(localeId).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun rupiah(amount: Double): String {
        val rounded = amount.roundToLong()
        val prefix = if (rounded < 0) "-Rp " else "Rp "
        return prefix + rupiahFormat.format(kotlin.math.abs(rounded))
    }

    fun rupiahCompact(amount: Double): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000 -> "${sign}${String.format(localeId, "%.1f", abs / 1_000_000_000.0)}M"
            abs >= 1_000_000 -> "${sign}${String.format(localeId, "%.1f", abs / 1_000_000.0)}jt"
            abs >= 1_000 -> "${sign}${String.format(localeId, "%.0f", abs / 1_000.0)}rb"
            else -> "${sign}${abs.roundToLong()}"
        }
    }

    fun number(value: Int): String = rupiahFormat.format(value)

    fun percent(value: Double): String {
        return if (value % 1.0 == 0.0) "${value.toInt()}%" else String.format(localeId, "%.1f%%", value)
    }

    fun todayYmd(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentMonthYm(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun formatDateTime(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(Date(millis))

    fun formatTime(millis: Long): String =
        SimpleDateFormat("HH:mm", localeId).format(Date(millis))

    fun formatShortDate(ymd: String): String = try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd)
        if (parsed != null) SimpleDateFormat("dd/MM", localeId).format(parsed) else ymd.takeLast(5)
    } catch (_: Exception) {
        ymd.takeLast(5)
    }

    fun formatMonthLabel(ym: String): String = try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym)
        if (parsed != null) SimpleDateFormat("MMM", localeId).format(parsed) else ym
    } catch (_: Exception) {
        ym
    }

    fun formatMonthYearLong(ym: String): String = try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym)
        if (parsed != null) SimpleDateFormat("MMMM yyyy", localeId).format(parsed) else ym
    } catch (_: Exception) {
        ym
    }

    fun lastNDaysYmd(days: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        return List(days) {
            val d = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            d
        }
    }

    fun lastNMonthsYm(months: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, -(months - 1))
        return List(months) {
            val m = fmt.format(cal.time)
            cal.add(Calendar.MONTH, 1)
            m
        }
    }

    fun todayOrderPrefix(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    fun generateReceiptNumber(sequenceHint: Int, date: Date = Date()): String {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(date)
        val seq = sequenceHint.coerceAtLeast(1).toString().padStart(4, '0')
        return "$stamp--$seq"
    }

    fun nextOrderSequence(existingReceiptNumbers: List<String>, date: Date = Date()): Int {
        val prefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(date) + "--"
        val maxExisting = existingReceiptNumbers
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .maxOrNull() ?: 0
        val countToday = existingReceiptNumbers.count { it.startsWith(prefix) }
        return maxOf(maxExisting, countToday) + 1
    }

    fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun encodeLineItems(items: List<TransactionLineItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("quantity", item.quantity)
                    put("unitSellPrice", item.unitSellPrice)
                    put("unitCostPrice", item.unitCostPrice)
                    put("discountPercent", item.discountPercent)
                    put("lineTotal", item.lineTotal)
                }
            )
        }
        return arr.toString()
    }

    fun decodeLineItems(json: String): List<TransactionLineItem> = try {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            TransactionLineItem(
                productId = obj.optString("productId", ""),
                productName = obj.optString("productName", "Produk"),
                quantity = obj.optInt("quantity", 1),
                unitSellPrice = obj.optDouble("unitSellPrice", 0.0),
                unitCostPrice = obj.optDouble("unitCostPrice", 0.0),
                discountPercent = obj.optDouble("discountPercent", 0.0),
                lineTotal = obj.optDouble("lineTotal", 0.0)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun normalizeIndonesianPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.isNotEmpty() -> "62$digits"
            else -> ""
        }
    }

    /** Formats a neat monospaced thermal receipt text obeying 58mm (32 cols) or 80mm (48 cols). */
    fun formatThermalReceipt(
        tx: TransactionEntity,
        settings: StoreSettingsEntity,
        profileExtras: StoreProfileExtras = activeProfileExtras
    ): String {
        val cols = if (settings.paperWidthMm >= 80) 48 else 32
        val sep = "-".repeat(cols)
        val eq = "=".repeat(cols)
        val items = decodeLineItems(tx.itemsJson)
        val sb = StringBuilder()

        fun center(text: String): String {
            val clean = text.take(cols)
            val pad = ((cols - clean.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + clean
        }

        fun pair(left: String, right: String): String {
            val avail = cols - right.length
            val l = if (avail <= 1) left.take(1) else left.take(avail - 1)
            val spaces = (cols - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(center(settings.storeName.uppercase(localeId)))
        if (profileExtras.tagline.isNotBlank()) {
            profileExtras.tagline.chunked(cols).forEach { sb.appendLine(center(it)) }
        }
        if (settings.storeAddress.isNotBlank()) {
            settings.storeAddress.chunked(cols).forEach { sb.appendLine(center(it)) }
        }
        if (settings.storePhone.isNotBlank()) {
            sb.appendLine(center("Telp/WA: ${settings.storePhone}"))
        }
        if (profileExtras.operatingHours.isNotBlank()) {
            sb.appendLine(center("Buka: ${profileExtras.operatingHours}"))
        }
        if (profileExtras.instagram.isNotBlank()) {
            sb.appendLine(center("IG: ${profileExtras.instagram}"))
        }
        if (profileExtras.email.isNotBlank()) {
            sb.appendLine(center(profileExtras.email))
        }
        if (profileExtras.website.isNotBlank()) {
            sb.appendLine(center(profileExtras.website))
        }
        if (profileExtras.npwp.isNotBlank()) {
            sb.appendLine(center("NPWP/NIB: ${profileExtras.npwp}"))
        }
        if (profileExtras.receiptHeaderNote.isNotBlank()) {
            profileExtras.receiptHeaderNote.chunked(cols).forEach { sb.appendLine(center(it)) }
        }
        sb.appendLine(eq)
        sb.appendLine(pair("No Struk", tx.receiptNumber))
        sb.appendLine(pair("Tanggal", formatDateTime(tx.createdAtMillis)))
        sb.appendLine(pair("Pelanggan", tx.customerName))
        sb.appendLine(pair("Metode", PaymentMethod.safeValueOf(tx.paymentMethod).label))
        sb.appendLine(sep)

        items.forEach { item ->
            sb.appendLine(item.productName.take(cols))
            val qtyDetail = "${item.quantity} x ${rupiah(item.unitSellPrice)}" +
                if (item.discountPercent > 0) " (-${percent(item.discountPercent)})" else ""
            sb.appendLine(pair(qtyDetail, rupiah(item.lineTotal)))
        }

        sb.appendLine(sep)
        sb.appendLine(pair("Subtotal", rupiah(tx.subtotal)))
        val totalDisc = tx.productDiscount + tx.memberDiscount + tx.manualDiscount
        if (tx.productDiscount > 0) sb.appendLine(pair("Diskon Produk", "-${rupiah(tx.productDiscount)}"))
        if (tx.memberDiscount > 0) sb.appendLine(pair("Diskon Member", "-${rupiah(tx.memberDiscount)}"))
        if (tx.manualDiscount > 0) sb.appendLine(pair("Diskon Tambahan", "-${rupiah(tx.manualDiscount)}"))
        if (tx.taxAmount > 0) {
            val taxLabel = "PPN ${percent(tx.taxPercent)}" + if (tx.taxInclusive) " (incl)" else ""
            sb.appendLine(pair(taxLabel, rupiah(tx.taxAmount)))
        }
        if (totalDisc > 0 && tx.taxAmount == 0.0) {
            // already itemized above
        }
        sb.appendLine(eq)
        sb.appendLine(pair("TOTAL", rupiah(tx.totalAmount)))
        sb.appendLine(pair("Bayar", rupiah(tx.amountPaid)))
        sb.appendLine(pair("Kembali", rupiah(tx.changeAmount)))
        sb.appendLine(sep)
        if (tx.notes.isNotBlank()) {
            sb.appendLine("Catatan: ${tx.notes}".take(cols))
            sb.appendLine(sep)
        }
        settings.receiptFooter.chunked(cols).forEach { sb.appendLine(center(it)) }
        sb.appendLine(center("Powered by KasirKita"))
        return sb.toString()
    }

    /** Formats a clean, friendly WhatsApp Business digital receipt message. */
    fun formatWhatsAppReceipt(
        tx: TransactionEntity,
        settings: StoreSettingsEntity,
        profileExtras: StoreProfileExtras = activeProfileExtras
    ): String {
        val items = decodeLineItems(tx.itemsJson)
        val sb = StringBuilder()
        sb.appendLine("🧾 *STRUK PEMBAYARAN*")
        sb.appendLine("*${settings.storeName}*")
        if (profileExtras.tagline.isNotBlank()) sb.appendLine("_${profileExtras.tagline}_")
        if (settings.storeAddress.isNotBlank()) sb.appendLine(settings.storeAddress)
        if (settings.storePhone.isNotBlank()) sb.appendLine("Telp/WA: ${settings.storePhone}")
        if (profileExtras.operatingHours.isNotBlank()) sb.appendLine("Jam Buka: ${profileExtras.operatingHours}")
        if (profileExtras.instagram.isNotBlank()) sb.appendLine("IG: ${profileExtras.instagram}")
        if (profileExtras.email.isNotBlank()) sb.appendLine("Email: ${profileExtras.email}")
        if (profileExtras.website.isNotBlank()) sb.appendLine("Web: ${profileExtras.website}")
        if (profileExtras.npwp.isNotBlank()) sb.appendLine("NPWP/NIB: ${profileExtras.npwp}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine("No. Struk : `${tx.receiptNumber}`")
        sb.appendLine("Tanggal   : ${formatDateTime(tx.createdAtMillis)}")
        sb.appendLine("Pelanggan : ${tx.customerName}")
        sb.appendLine("Bayar via : ${PaymentMethod.safeValueOf(tx.paymentMethod).label}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine("*Daftar Belanja:*")
        items.forEachIndexed { idx, item ->
            sb.appendLine("${idx + 1}. ${item.productName}")
            val discTag = if (item.discountPercent > 0) " (Disc ${percent(item.discountPercent)})" else ""
            sb.appendLine("   ${item.quantity} x ${rupiah(item.unitSellPrice)}$discTag = *${rupiah(item.lineTotal)}*")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine("Subtotal        : ${rupiah(tx.subtotal)}")
        if (tx.productDiscount > 0) sb.appendLine("Diskon Produk   : -${rupiah(tx.productDiscount)}")
        if (tx.memberDiscount > 0) sb.appendLine("Diskon Member   : -${rupiah(tx.memberDiscount)}")
        if (tx.manualDiscount > 0) sb.appendLine("Diskon Tambahan : -${rupiah(tx.manualDiscount)}")
        if (tx.taxAmount > 0) {
            val taxNote = if (tx.taxInclusive) " (termasuk)" else ""
            sb.appendLine("PPN ${percent(tx.taxPercent)}$taxNote : ${rupiah(tx.taxAmount)}")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine("*TOTAL BAYAR : ${rupiah(tx.totalAmount)}*")
        sb.appendLine("Tunai/Bayar  : ${rupiah(tx.amountPaid)}")
        if (tx.changeAmount > 0) sb.appendLine("Kembalian    : ${rupiah(tx.changeAmount)}")
        if (tx.notes.isNotBlank()) {
            sb.appendLine()
            sb.appendLine("Catatan: _${tx.notes}_")
        }
        sb.appendLine()
        sb.appendLine(settings.receiptFooter)
        return sb.toString()
    }

    /** Generates a compact live preview of the receipt header & footer for SettingsScreen. */
    fun formatReceiptPreviewSample(
        settings: StoreSettingsEntity,
        profileExtras: StoreProfileExtras
    ): String {
        val sampleItems = listOf(
            TransactionLineItem(
                productId = "sample_1",
                productName = "Kopi Susu Gula Aren",
                quantity = 2,
                unitSellPrice = 18000.0,
                unitCostPrice = 9000.0,
                lineTotal = 36000.0
            )
        )
        val sampleTx = TransactionEntity(
            id = "sample",
            ownerUid = settings.ownerUid,
            receiptNumber = generateReceiptNumber(1),
            customerName = "Pelanggan Umum",
            itemsJson = encodeLineItems(sampleItems),
            itemCount = 2,
            subtotal = 36000.0,
            productDiscount = 0.0,
            memberDiscount = 0.0,
            manualDiscount = 0.0,
            taxPercent = if (settings.taxEnabled) settings.taxPercent else 0.0,
            taxAmount = if (settings.taxEnabled) 36000.0 * settings.taxPercent / 100.0 else 0.0,
            taxInclusive = settings.taxInclusive,
            totalAmount = if (settings.taxEnabled && !settings.taxInclusive) 36000.0 * (1.0 + settings.taxPercent / 100.0) else 36000.0,
            costOfGoodsTotal = 18000.0,
            grossProfit = 18000.0,
            paymentMethod = PaymentMethod.QRIS.name,
            amountPaid = if (settings.taxEnabled && !settings.taxInclusive) 36000.0 * (1.0 + settings.taxPercent / 100.0) else 36000.0,
            changeAmount = 0.0,
            dateYmd = todayYmd(),
            monthYm = currentMonthYm()
        )
        return formatThermalReceipt(sampleTx, settings, profileExtras)
    }

    /** Formats a dedicated Kitchen Ticket (KOT) without prices for kitchen staff / printer. */
    fun formatKitchenTicket(
        ticket: com.example.data.model.KitchenTicket,
        settings: StoreSettingsEntity,
        paperWidthMm: Int = settings.paperWidthMm
    ): String {
        val cols = if (paperWidthMm >= 80) 48 else 32
        val eq = "=".repeat(cols)
        val sep = "-".repeat(cols)
        val sb = StringBuilder()

        fun center(text: String): String {
            val clean = text.take(cols)
            val pad = ((cols - clean.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + clean
        }

        fun pair(left: String, right: String): String {
            val avail = cols - right.length
            val l = if (avail <= 1) left.take(1) else left.take(avail - 1)
            val spaces = (cols - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(eq)
        sb.appendLine(center("*** TIKET DAPUR / KOT ***"))
        sb.appendLine(center("[ ${ticket.orderType.uppercase(localeId)} ]"))
        sb.appendLine(eq)
        sb.appendLine(pair("No. Tiket", ticket.ticketNumber))
        sb.appendLine(pair("No. Order", ticket.orderNumber))
        sb.appendLine(pair("Meja/Tamu", ticket.tableOrGuest.ifBlank { "Umum" }))
        sb.appendLine(pair("Waktu", formatDateTime(ticket.createdAtMillis)))
        sb.appendLine(pair("Status", ticket.status.label.uppercase(localeId)))
        sb.appendLine(sep)
        sb.appendLine("DAFTAR PESANAN (${ticket.totalQty} ITEM):")
        sb.appendLine(sep)
        ticket.items.forEach { item ->
            sb.appendLine("[ ] ${item.quantity}x  ${item.productName}".take(cols))
            if (item.note.isNotBlank()) {
                sb.appendLine("    >> Catatan: ${item.note}".take(cols))
            }
        }
        sb.appendLine(sep)
        if (ticket.note.isNotBlank()) {
            sb.appendLine("CATATAN ORDER:")
            ticket.note.chunked(cols).forEach { sb.appendLine(it) }
            sb.appendLine(sep)
        }
        sb.appendLine(center(settings.storeName))
        sb.appendLine(center("STRUK DAPUR • BUKAN BUKTI BAYAR"))
        sb.appendLine(eq)
        return sb.toString()
    }

    /** Formats a temporary Open Bill / Pre-Bill check before the customer finishes dining. */
    fun formatOpenBillPreBill(
        bill: com.example.data.model.OpenBill,
        settings: StoreSettingsEntity,
        paperWidthMm: Int = settings.paperWidthMm
    ): String {
        val cols = if (paperWidthMm >= 80) 48 else 32
        val eq = "=".repeat(cols)
        val sep = "-".repeat(cols)
        val sb = StringBuilder()

        fun center(text: String): String {
            val clean = text.take(cols)
            val pad = ((cols - clean.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + clean
        }

        fun pair(left: String, right: String): String {
            val avail = cols - right.length
            val l = if (avail <= 1) left.take(1) else left.take(avail - 1)
            val spaces = (cols - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(center(settings.storeName.uppercase(localeId)))
        sb.appendLine(center("BILL SEMENTARA (OPEN BILL)"))
        sb.appendLine(eq)
        sb.appendLine(pair("No. Bill", bill.billNumber))
        sb.appendLine(pair("Meja/Tamu", bill.tableOrGuest))
        sb.appendLine(pair("Buka Jam", formatTime(bill.createdAtMillis)))
        sb.appendLine(sep)
        bill.items.forEach { ci ->
            sb.appendLine(ci.product.name.take(cols))
            sb.appendLine(pair("${ci.quantity} x ${rupiah(ci.product.sellPrice)}", rupiah(ci.netLine)))
        }
        sb.appendLine(sep)
        val estSubtotal = bill.items.sumOf { it.netLine }
        sb.appendLine(pair("Estimasi Total", rupiah(estSubtotal)))
        sb.appendLine(eq)
        sb.appendLine(center("BELUM LUNAS • TAGIHAN SEMENTARA"))
        sb.appendLine(center("Terima kasih atas kunjungan Anda"))
        return sb.toString()
    }
}
