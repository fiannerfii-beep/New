package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.BestSellingProduct
import com.example.data.model.PaymentMethod
import com.example.data.model.PnLSummary
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import java.io.File
import java.io.FileOutputStream

object ReceiptShareHelper {

    /**
     * Sends neatly formatted receipt text directly via WhatsApp Business (preferred),
     * falling back to standard WhatsApp or Android share sheet.
     */
    fun shareToWhatsAppBusiness(
        context: Context,
        tx: TransactionEntity,
        settings: StoreSettingsEntity,
        phoneOverride: String = ""
    ): Result<String> {
        return try {
            val message = Formatters.formatWhatsAppReceipt(tx, settings)
            val phone = Formatters.normalizeIndonesianPhone(
                phoneOverride.ifBlank { tx.customerPhone }
            )
            val pm = context.packageManager
            val hasWaBusiness = isPackageInstalled(pm, "com.whatsapp.w4b")
            val hasWa = isPackageInstalled(pm, "com.whatsapp")

            if (phone.isNotBlank() && (hasWaBusiness || hasWa)) {
                val uri = Uri.parse(
                    "https://api.whatsapp.com/send?phone=$phone&text=${Uri.encode(message)}"
                )
                val targetPackage = if (hasWaBusiness) "com.whatsapp.w4b" else "com.whatsapp"
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(targetPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                val appLabel = if (hasWaBusiness) "WhatsApp Business" else "WhatsApp"
                Result.success("Membuka $appLabel ke $phone")
            } else {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    if (hasWaBusiness) setPackage("com.whatsapp.w4b")
                    else if (hasWa) setPackage("com.whatsapp")
                }
                val chooser = Intent.createChooser(intent, "Kirim Struk via WhatsApp Business").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                Result.success("Membuka menu kirim struk")
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Tidak dapat membuka WhatsApp: ${e.localizedMessage}"))
        }
    }

    /** Generates a clean customer receipt PDF styled to match 58mm/80mm width and shares it. */
    fun exportAndShareReceiptPdf(
        context: Context,
        tx: TransactionEntity,
        settings: StoreSettingsEntity
    ): Result<File> {
        return try {
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safeNo = tx.receiptNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "Struk_${safeNo}.pdf")

            val lines = Formatters.formatThermalReceipt(tx, settings).lines()
            val pageWidth = if (settings.paperWidthMm >= 80) 320 else 240
            val lineHeight = 14
            val pageHeight = (lines.size * lineHeight + 60).coerceAtLeast(320)

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            // Header accent bar (Fresh Blue → Pink)
            val barPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, pageWidth.toFloat(), 0f,
                    Color.parseColor("#2563EB"),
                    Color.parseColor("#EC4899"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 10f, barPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = if (settings.paperWidthMm >= 80) 8.6f else 8.2f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }

            var y = 34f
            lines.forEach { line ->
                val isBoldLine = line.contains("TOTAL") || line.contains(settings.storeName.uppercase())
                textPaint.typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    if (isBoldLine) Typeface.BOLD else Typeface.NORMAL
                )
                canvas.drawText(line, 14f, y, textPaint)
                y += lineHeight
            }

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            shareFile(context, file, "application/pdf", "Bagikan Struk PDF - ${tx.receiptNumber}")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal membuat PDF struk: ${e.localizedMessage}"))
        }
    }

    /**
     * Downloads sales history + best-selling summary as CSV.
     * Saves directly to Downloads/KasirKita on Android 10+ (MediaStore) and opens share sheet.
     */
    fun exportAndDownloadSalesCsv(
        context: Context,
        settings: StoreSettingsEntity,
        dateLabel: String,
        transactions: List<TransactionEntity>,
        bestSelling: List<BestSellingProduct> = emptyList()
    ): Result<String> {
        return try {
            val safeDate = dateLabel.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "Riwayat_Penjualan_${safeDate}.csv"
            val csv = buildString {
                // UTF-8 BOM for clean Excel opening
                append("\uFEFF")
                appendLine("LAPORAN RIWAYAT PENJUALAN - ${settings.storeName} ($dateLabel)")
                appendLine("No Order,Tanggal,Waktu,Pelanggan,No HP,Jumlah Item,Metode Bayar,Subtotal,Total Diskon,Pajak,Total Bayar,HPP,Laba Kotor,Catatan,Detail Produk")
                transactions.forEach { tx ->
                    val items = Formatters.decodeLineItems(tx.itemsJson)
                    val itemsSummary = items.joinToString("; ") { "${it.productName} x${it.quantity}" }
                    val totalDisc = tx.productDiscount + tx.memberDiscount + tx.manualDiscount
                    appendLine(
                        listOf(
                            tx.receiptNumber,
                            tx.dateYmd,
                            Formatters.formatTime(tx.createdAtMillis),
                            tx.customerName,
                            tx.customerPhone,
                            tx.itemCount.toString(),
                            PaymentMethod.safeValueOf(tx.paymentMethod).label,
                            tx.subtotal.toLong().toString(),
                            totalDisc.toLong().toString(),
                            tx.taxAmount.toLong().toString(),
                            tx.totalAmount.toLong().toString(),
                            tx.costOfGoodsTotal.toLong().toString(),
                            tx.grossProfit.toLong().toString(),
                            tx.notes,
                            itemsSummary
                        ).joinToString(",") { Formatters.csvCell(it) }
                    )
                }
                if (bestSelling.isNotEmpty()) {
                    appendLine()
                    appendLine("LAPORAN PRODUK PALING BANYAK TERJUAL")
                    appendLine("Peringkat,Produk,Kategori,Qty Terjual,Omzet,Laba Kotor,Persentase")
                    bestSelling.forEachIndexed { idx, prod ->
                        appendLine(
                            listOf(
                                (idx + 1).toString(),
                                prod.productName,
                                prod.category,
                                prod.totalQtySold.toString(),
                                prod.totalRevenue.toLong().toString(),
                                prod.totalProfit.toLong().toString(),
                                String.format(java.util.Locale.US, "%.1f%%", prod.sharePercent)
                            ).joinToString(",") { Formatters.csvCell(it) }
                        )
                    }
                }
            }

            // Save to cache for sharing
            val cacheDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val cacheFile = File(cacheDir, fileName)
            cacheFile.writeText(csv, Charsets.UTF_8)

            // Save directly into Downloads/KasirKita on Android 10+ (zero permission needed via MediaStore)
            val savedLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KasirKita")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                        "Tersimpan di Unduhan/KasirKita/$fileName"
                    } else null
                } catch (_: Exception) {
                    null
                }
            } else null

            shareFile(context, cacheFile, "text/csv", "Unduh / Bagikan CSV Riwayat Penjualan")
            Result.success(savedLocation ?: "CSV siap disimpan: $fileName")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal mengunduh CSV: ${e.localizedMessage}"))
        }
    }

    /** Generates a multi-page A4 Daily/Monthly PDF report including P&L, Best-Selling Products, and ALL transactions. */
    fun exportAndShareDailyReportPdf(
        context: Context,
        settings: StoreSettingsEntity,
        dateLabel: String,
        transactions: List<TransactionEntity>,
        pnl: PnLSummary,
        bestSelling: List<BestSellingProduct> = emptyList()
    ): Result<File> {
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeDate = dateLabel.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "Laporan_KasirKita_${safeDate}.pdf"
            val file = File(dir, fileName)

            val pageWidth = 595
            val pageHeight = 842
            val doc = PdfDocument()

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, pageWidth.toFloat(), 0f,
                    Color.parseColor("#2563EB"),
                    Color.parseColor("#EC4899"),
                    Shader.TileMode.CLAMP
                )
            }
            val lightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F7FF") }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCE7F3")
                textSize = 11f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#374151")
                textSize = 10f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            fun finishAndStartNextPage() {
                canvas.drawText(
                    "KasirKita POS • Hal $pageNumber • ${Formatters.formatDateTime(System.currentTimeMillis())}",
                    32f, 818f, labelPaint
                )
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
            }

            // Header Banner (Page 1)
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, headerPaint)
            canvas.drawText(settings.storeName, 32f, 40f, titlePaint)
            canvas.drawText("Laporan Penjualan, Terlaris & Laba Rugi — $dateLabel", 32f, 62f, subWhite)
            canvas.drawText("Total Transaksi: ${transactions.size} order", 32f, 78f, subWhite)

            // P&L Summary Card
            var y = 112f
            canvas.drawRoundRect(32f, y, pageWidth - 32f, y + 170f, 12f, 12f, lightBg)
            y += 24f
            canvas.drawText("RINGKASAN LABA RUGI OTOMATIS (${pnl.periodLabel})", 48f, y, boldPaint)
            y += 20f

            fun drawRow(label: String, value: String, bold: Boolean = false) {
                val p = if (bold) boldPaint else labelPaint
                canvas.drawText(label, 48f, y, p)
                val valWidth = p.measureText(value)
                canvas.drawText(value, pageWidth - 48f - valWidth, y, p)
                y += 17f
            }

            drawRow("Penjualan Kotor (Omzet)", Formatters.rupiah(pnl.grossRevenue))
            drawRow("Total Diskon (Produk + Member + Manual)", "-${Formatters.rupiah(pnl.totalDiscounts)}")
            drawRow("Penjualan Bersih", Formatters.rupiah(pnl.netSales), bold = true)
            drawRow("HPP / Harga Pokok Penjualan", "-${Formatters.rupiah(pnl.costOfGoodsSold)}")
            drawRow("Laba Kotor", Formatters.rupiah(pnl.grossProfit), bold = true)
            drawRow("Biaya Operasional", "-${Formatters.rupiah(pnl.operatingExpenses)}")
            canvas.drawLine(48f, y - 8f, pageWidth - 48f, y - 8f, linePaint)
            drawRow("LABA BERSIH", Formatters.rupiah(pnl.netProfit), bold = true)

            // Top Selling Products Section
            if (bestSelling.isNotEmpty()) {
                y += 28f
                canvas.drawText("PRODUK PALING BANYAK TERJUAL (TOP 10)", 32f, y, boldPaint)
                y += 16f
                canvas.drawLine(32f, y - 5f, pageWidth - 32f, y - 5f, linePaint)
                canvas.drawText("#", 32f, y + 8f, boldPaint)
                canvas.drawText("Produk", 56f, y + 8f, boldPaint)
                canvas.drawText("Terjual", 300f, y + 8f, boldPaint)
                canvas.drawText("Omzet", 375f, y + 8f, boldPaint)
                canvas.drawText("Porsi", 495f, y + 8f, boldPaint)
                y += 24f

                bestSelling.take(10).forEachIndexed { idx, prod ->
                    if (y > 780f) {
                        finishAndStartNextPage()
                        y = 48f
                    }
                    canvas.drawText("${idx + 1}", 32f, y, labelPaint)
                    canvas.drawText(prod.productName.take(36), 56f, y, labelPaint)
                    canvas.drawText("${prod.totalQtySold} pcs", 300f, y, labelPaint)
                    canvas.drawText(Formatters.rupiah(prod.totalRevenue), 375f, y, labelPaint)
                    canvas.drawText(Formatters.percent(prod.sharePercent), 495f, y, labelPaint)
                    y += 16f
                }
            }

            // Full Transaction History Table (Multi-page!)
            y += 26f
            if (y > 730f) {
                finishAndStartNextPage()
                y = 48f
            }

            fun drawTxTableHeader() {
                canvas.drawText("RIWAYAT PENJUALAN (${transactions.size} ORDER)", 32f, y, boldPaint)
                y += 16f
                canvas.drawLine(32f, y - 5f, pageWidth - 32f, y - 5f, linePaint)
                canvas.drawText("No Order", 32f, y + 8f, boldPaint)
                canvas.drawText("Jam", 155f, y + 8f, boldPaint)
                canvas.drawText("Pelanggan", 205f, y + 8f, boldPaint)
                canvas.drawText("Metode", 365f, y + 8f, boldPaint)
                canvas.drawText("Total", 465f, y + 8f, boldPaint)
                y += 24f
            }

            drawTxTableHeader()

            transactions.forEach { tx ->
                if (y > 785f) {
                    finishAndStartNextPage()
                    y = 48f
                    drawTxTableHeader()
                }
                canvas.drawText(tx.receiptNumber.take(18), 32f, y, labelPaint)
                canvas.drawText(Formatters.formatTime(tx.createdAtMillis), 155f, y, labelPaint)
                canvas.drawText(tx.customerName.take(22), 205f, y, labelPaint)
                canvas.drawText(PaymentMethod.safeValueOf(tx.paymentMethod).shortLabel, 365f, y, labelPaint)
                canvas.drawText(Formatters.rupiah(tx.totalAmount), 465f, y, labelPaint)
                y += 16f
            }

            canvas.drawText(
                "KasirKita POS • Hal $pageNumber • ${Formatters.formatDateTime(System.currentTimeMillis())}",
                32f, 818f, labelPaint
            )

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            // Also save a copy in Downloads/KasirKita on Android 10+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KasirKita")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        }
                    }
                } catch (_: Exception) {
                    // Cache share still works even if MediaStore copy is unavailable
                }
            }

            shareFile(context, file, "application/pdf", "Unduh / Bagikan Laporan PDF")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal membuat PDF laporan: ${e.localizedMessage}"))
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun isPackageInstalled(pm: android.content.pm.PackageManager, pkg: String): Boolean = try {
        pm.getPackageInfo(pkg, 0)
        true
    } catch (_: Exception) {
        false
    }
}
