package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BestSellingProduct
import com.example.data.model.DailySalesPoint
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PnLSummary
import com.example.data.model.ShiftEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import com.example.ui.components.CloseShiftDialog
import com.example.ui.components.DailySalesBarChart
import com.example.ui.components.OpenShiftDialog
import com.example.ui.components.ShiftHistoryCard
import com.example.ui.components.ShiftStatusBannerCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters
import com.example.util.ReceiptShareHelper
import com.example.viewmodel.LiveShiftSnapshot

@Composable
fun ReportsScreen(
    settings: StoreSettingsEntity,
    pnlToday: PnLSummary,
    pnlMonth: PnLSummary,
    dailySales: List<DailySalesPoint>,
    transactions: List<TransactionEntity>,
    expenses: List<ExpenseEntity>,
    shifts: List<ShiftEntity>,
    liveShiftSnapshot: LiveShiftSnapshot?,
    topProductsToday: List<BestSellingProduct>,
    topProductsMonth: List<BestSellingProduct>,
    topProductsAll: List<BestSellingProduct>,
    onSaveExpense: (
        existingId: String,
        title: String,
        category: String,
        amount: Double,
        note: String,
        paidFromDrawer: Boolean
    ) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenShift: (cashierName: String, openingCash: Double, notes: String) -> Unit,
    onCloseShift: (actualCash: Double, notes: String) -> Unit,
    onOpenReceipt: (TransactionEntity) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMonthly by remember { mutableStateOf(false) }
    var bestPeriod by remember { mutableIntStateOf(0) } // 0=Today, 1=Month, 2=All
    var txSearchQuery by remember { mutableStateOf("") }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showOpenShiftDialog by remember { mutableStateOf(false) }
    var showCloseShiftDialog by remember { mutableStateOf(false) }

    val activePnl = if (showMonthly) pnlMonth else pnlToday
    val activeTx = remember(transactions, showMonthly) {
        if (showMonthly) {
            val ym = Formatters.currentMonthYm()
            transactions.filter { it.monthYm == ym }
        } else {
            val ymd = Formatters.todayYmd()
            transactions.filter { it.dateYmd == ymd }
        }
    }
    val filteredTx = remember(activeTx, txSearchQuery) {
        if (txSearchQuery.isBlank()) activeTx
        else activeTx.filter { tx ->
            tx.receiptNumber.contains(txSearchQuery, ignoreCase = true) ||
                tx.customerName.contains(txSearchQuery, ignoreCase = true) ||
                PaymentMethod.safeValueOf(tx.paymentMethod).label.contains(txSearchQuery, ignoreCase = true)
        }
    }
    val activeBestForExport = if (showMonthly) topProductsMonth else topProductsToday
    val activeExpenses = remember(expenses, showMonthly) {
        if (showMonthly) {
            val ym = Formatters.currentMonthYm()
            expenses.filter { it.monthYm == ym }
        } else {
            val ymd = Formatters.todayYmd()
            expenses.filter { it.dateYmd == ymd }
        }
    }

    fun triggerCsvDownload(txList: List<TransactionEntity>, topList: List<BestSellingProduct>, label: String) {
        ReceiptShareHelper.exportAndDownloadSalesCsv(
            context = context,
            settings = settings,
            dateLabel = label,
            transactions = txList,
            bestSelling = topList
        ).onSuccess { msg ->
            onNotify("📥 $msg")
        }.onFailure { err ->
            onNotify(err.message ?: "Gagal mengunduh CSV laporan.")
        }
    }

    fun triggerPdfDownload() {
        val label = if (showMonthly) Formatters.currentMonthYm() else Formatters.todayYmd()
        ReceiptShareHelper.exportAndShareDailyReportPdf(
            context = context,
            settings = settings,
            dateLabel = label,
            transactions = activeTx,
            pnl = activePnl,
            bestSelling = activeBestForExport
        ).onSuccess {
            onNotify("📄 Laporan PDF tersimpan & siap dibagikan.")
        }.onFailure {
            onNotify(it.message ?: "Gagal ekspor PDF laporan.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header with CSV & PDF download actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📊 Laporan",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Laba rugi, terlaris, biaya & shift",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val label = if (showMonthly) Formatters.currentMonthYm() else Formatters.todayYmd()
                            triggerCsvDownload(activeTx, activeBestForExport, label)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("export_sales_csv_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { triggerPdfDownload() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("export_daily_report_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Laba Rugi", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("reports_tab_pnl")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Terlaris", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("reports_tab_bestseller")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Biaya", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("reports_tab_expenses")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Shift", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("reports_tab_shifts")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showMonthly,
                                    onClick = { showMonthly = false },
                                    label = { Text("📅 Harian (${Formatters.formatShortDate(Formatters.todayYmd())})") }
                                )
                                FilterChip(
                                    selected = showMonthly,
                                    onClick = { showMonthly = true },
                                    label = { Text("🗓️ Bulanan (${Formatters.formatMonthLabel(Formatters.currentMonthYm())})") }
                                )
                            }
                        }

                        // Automated Profit & Loss Card
                        item {
                            val isProfit = activePnl.netProfit >= 0
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.large,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "💰 Laba Rugi Otomatis",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = if (isProfit) EmeraldContainer else ErrorContainer,
                                            shape = RoundedCornerShape(50.dp)
                                        ) {
                                            Text(
                                                text = activePnl.periodLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isProfit) EmeraldOnContainer else ErrorRed,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    PnLRow("Omzet Kotor", Formatters.rupiah(activePnl.grossRevenue))
                                    PnLRow("Total Diskon", "-${Formatters.rupiah(activePnl.totalDiscounts)}")
                                    PnLRow("Penjualan Bersih", Formatters.rupiah(activePnl.netSales), bold = true)
                                    PnLRow("HPP (Modal Barang)", "-${Formatters.rupiah(activePnl.costOfGoodsSold)}")
                                    PnLRow(
                                        "Laba Kotor",
                                        Formatters.rupiah(activePnl.grossProfit),
                                        bold = true,
                                        valueColor = MaterialTheme.colorScheme.primary
                                    )
                                    PnLRow(
                                        "Biaya Operasional",
                                        "-${Formatters.rupiah(activePnl.operatingExpenses)}",
                                        valueColor = ErrorRed
                                    )
                                    if (activePnl.taxCollected > 0) {
                                        PnLRow("Pajak PPN Terkumpul", Formatters.rupiah(activePnl.taxCollected))
                                    }
                                    HorizontalDivider()
                                    PnLRow(
                                        label = if (isProfit) "🎉 LABA BERSIH" else "⚠️ RUGI BERSIH",
                                        value = Formatters.rupiah(activePnl.netProfit),
                                        bold = true,
                                        valueColor = if (isProfit) EmeraldOnContainer else ErrorRed
                                    )
                                }
                            }
                        }

                        // Daily Sales Bar Chart
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "📊 Penjualan Harian (7 Hari)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    DailySalesBarChart(points = dailySales)
                                }
                            }
                        }

                        // Receipt History List with Search & Download CSV
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = "🧾 Riwayat Struk (${filteredTx.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = {
                                            val label = if (showMonthly) Formatters.currentMonthYm() else Formatters.todayYmd()
                                            triggerCsvDownload(filteredTx, activeBestForExport, label)
                                        },
                                        enabled = filteredTx.isNotEmpty()
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Unduh CSV")
                                    }
                                }
                                OutlinedTextField(
                                    value = txSearchQuery,
                                    onValueChange = { txSearchQuery = it },
                                    placeholder = { Text("Cari no order (20261225--0001) / nama...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (txSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { txSearchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("reports_tx_search_input")
                                )
                            }
                        }

                        if (filteredTx.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = if (activeTx.isEmpty())
                                                "Belum ada transaksi penjualan pada periode ini."
                                            else
                                                "Tidak ada transaksi yang cocok dengan \"$txSearchQuery\".",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredTx, key = { it.id }) { tx ->
                                Surface(
                                    onClick = { onOpenReceipt(tx) },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${tx.receiptNumber}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FreshBlue
                                            )
                                            Text(
                                                "${tx.customerName} • ${PaymentMethod.safeValueOf(tx.paymentMethod).label} • ${Formatters.formatDateTime(tx.createdAtMillis)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.rupiah(tx.totalAmount),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Laba ${Formatters.rupiahCompact(tx.grossProfit)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldOnContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }

                // Tab 1: Best-Selling Products Report
                1 -> {
                    val activeTop = when (bestPeriod) {
                        0 -> topProductsToday
                        1 -> topProductsMonth
                        else -> topProductsAll
                    }
                    val periodLabel = when (bestPeriod) {
                        0 -> "Hari Ini"
                        1 -> Formatters.formatMonthLabel(Formatters.currentMonthYm())
                        else -> "Semua Waktu"
                    }
                    val periodTx = when (bestPeriod) {
                        0 -> transactions.filter { it.dateYmd == Formatters.todayYmd() }
                        1 -> transactions.filter { it.monthYm == Formatters.currentMonthYm() }
                        else -> transactions
                    }
                    val maxQty = activeTop.maxOfOrNull { it.totalQtySold }?.coerceAtLeast(1) ?: 1

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = bestPeriod == 0,
                                    onClick = { bestPeriod = 0 },
                                    label = { Text("Hari Ini") }
                                )
                                FilterChip(
                                    selected = bestPeriod == 1,
                                    onClick = { bestPeriod = 1 },
                                    label = { Text("Bulan Ini") }
                                )
                                FilterChip(
                                    selected = bestPeriod == 2,
                                    onClick = { bestPeriod = 2 },
                                    label = { Text("Semua") }
                                )
                            }
                        }

                        if (activeTop.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        Text("🏆", style = MaterialTheme.typography.headlineLarge)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Belum ada data barang terlaris",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Selesaikan transaksi di Kasir POS agar peringkat produk terlaris muncul otomatis.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            // Champion #1 highlight card
                            item {
                                val champ = activeTop.first()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(FreshBlue, FreshPink)
                                            )
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "👑 PALING LARIS #1 • $periodLabel",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = Color.White.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(50.dp)
                                            ) {
                                                Text(
                                                    text = "${champ.totalQtySold} pcs",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = champ.productName,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Omzet ${Formatters.rupiah(champ.totalRevenue)} • Laba ${Formatters.rupiah(champ.totalProfit)} • ${Formatters.percent(champ.sharePercent)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "🔥 Peringkat Produk (${activeTop.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = { triggerCsvDownload(periodTx, activeTop, "Terlaris_$periodLabel") }
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("CSV")
                                    }
                                }
                            }

                            items(activeTop.withIndex().toList(), key = { it.value.productKey }) { (idx, prod) ->
                                val medal = when (idx) {
                                    0 -> "🥇"
                                    1 -> "🥈"
                                    2 -> "🥉"
                                    else -> "#${idx + 1}"
                                }
                                val barFraction = (prod.totalQtySold.toFloat() / maxQty.toFloat()).coerceIn(0.05f, 1f)
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    color = if (idx < 3) FreshPinkSoft else FreshBlueSoft,
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text(
                                                        text = medal,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (idx < 3) FreshPink else FreshBlue,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = prod.productName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${prod.category} • Porsi ${Formatters.percent(prod.sharePercent)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "${prod.totalQtySold} pcs",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = FreshBlue
                                                )
                                                Text(
                                                    text = Formatters.rupiahCompact(prod.totalRevenue),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldOnContainer
                                                )
                                            }
                                        }
                                        // Proportional share bar
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(50.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(FreshBlue, FreshPink)
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }

                2 -> {
                    val totalExp = activeExpenses.sumOf { it.amount }
                    val drawerExp = activeExpenses.filter { it.paidFromDrawer }.sumOf { it.amount }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showMonthly,
                                    onClick = { showMonthly = false },
                                    label = { Text("📅 Harian") }
                                )
                                FilterChip(
                                    selected = showMonthly,
                                    onClick = { showMonthly = true },
                                    label = { Text("🗓️ Bulanan") }
                                )
                            }
                        }

                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "💸 Total Pengeluaran",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.rupiah(totalExp),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ErrorRed
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "🗄️ Dari Laci Kasir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.rupiah(drawerExp),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AmberOnContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (activeExpenses.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        Text("🧾", style = MaterialTheme.typography.headlineLarge)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Belum ada pengeluaran tercatat",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Catat pembelian stok habis, iuran bulanan, listrik, gaji, sewa, dll.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { editingExpense = null; showExpenseDialog = true },
                                            modifier = Modifier.testTag("add_expense_empty_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Catat Pengeluaran")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(activeExpenses, key = { it.id }) { exp ->
                                ExpenseRowCard(
                                    expense = exp,
                                    onEdit = { editingExpense = exp; showExpenseDialog = true },
                                    onDelete = { onDeleteExpense(exp.id) }
                                )
                            }
                        }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            ShiftStatusBannerCard(
                                snapshot = liveShiftSnapshot,
                                onOpenShiftClick = { showOpenShiftDialog = true },
                                onCloseShiftClick = { showCloseShiftDialog = true }
                            )
                        }

                        if (liveShiftSnapshot != null) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "🏦 Rincian Uang Sistem vs Laci",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        PnLRow("Modal Awal Laci", Formatters.rupiah(liveShiftSnapshot.shift.openingCash))
                                        PnLRow("Penjualan Tunai", "+${Formatters.rupiah(liveShiftSnapshot.cashSales)}", valueColor = EmeraldOnContainer)
                                        PnLRow("Pengeluaran dari Laci", "-${Formatters.rupiah(liveShiftSnapshot.drawerExpenses)}", valueColor = ErrorRed)
                                        PnLRow("Penjualan Non-Tunai (QRIS/Bank)", Formatters.rupiah(liveShiftSnapshot.nonCashSales))
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                        PnLRow(
                                            "Seharusnya Ada di Laci",
                                            Formatters.rupiah(liveShiftSnapshot.expectedCash),
                                            bold = true,
                                            valueColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "📜 Riwayat Shift (${shifts.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (shifts.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Belum ada riwayat shift. Tekan \"Buka Shift\" di atas untuk mulai memantau uang laci vs sistem.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(shifts, key = { it.id }) { shift ->
                                ShiftHistoryCard(shift = shift)
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }

        if (selectedTab == 2) {
            FloatingActionButton(
                onClick = { editingExpense = null; showExpenseDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_expense_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Pengeluaran")
            }
        }
    }

    if (showExpenseDialog) {
        ExpenseFormDialog(
            initial = editingExpense,
            onSave = { title, cat, amount, note, paidFromDrawer ->
                onSaveExpense(
                    editingExpense?.id.orEmpty(),
                    title,
                    cat,
                    amount,
                    note,
                    paidFromDrawer
                )
                showExpenseDialog = false
            },
            onDismiss = { showExpenseDialog = false }
        )
    }

    if (showOpenShiftDialog) {
        OpenShiftDialog(
            onConfirm = { name, cash, note ->
                onOpenShift(name, cash, note)
                showOpenShiftDialog = false
            },
            onDismiss = { showOpenShiftDialog = false }
        )
    }

    if (showCloseShiftDialog && liveShiftSnapshot != null) {
        CloseShiftDialog(
            snapshot = liveShiftSnapshot,
            onConfirm = { actual, note ->
                onCloseShift(actual, note)
                showCloseShiftDialog = false
            },
            onDismiss = { showCloseShiftDialog = false }
        )
    }
}

@Composable
private fun ExpenseRowCard(
    expense: ExpenseEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val emoji = ExpenseCategory.emojiFor(expense.category)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = expense.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Surface(
                        color = if (expense.paidFromDrawer) AmberContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (expense.paidFromDrawer) "🗄️ Laci" else "💳 Non-Laci",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (expense.paidFromDrawer) AmberOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (expense.note.isNotBlank()) {
                    Text(
                        text = expense.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-${Formatters.rupiahCompact(expense.amount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_expense_${expense.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Biaya", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_expense_${expense.id}")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Biaya", tint = ErrorRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PnLRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseFormDialog(
    initial: ExpenseEntity?,
    onSave: (String, String, Double, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: ExpenseCategory.BELI_STOK.label) }
    var amount by remember { mutableStateOf(initial?.amount?.toLong()?.toString().orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var paidFromDrawer by remember { mutableStateOf(initial?.paidFromDrawer ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "💸 Catat Pengeluaran" else "✏️ Edit Pengeluaran") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Pengeluaran *") },
                    placeholder = { Text("cth: Beli kopi bubuk / Token listrik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                Text(
                    text = "Kategori Pengeluaran",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.label,
                            onClick = {
                                category = cat.label
                                if (title.isBlank()) title = cat.label
                            },
                            label = { Text("${cat.emoji} ${cat.label}", maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal (Rp) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (supplier / no. tagihan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🗄️ Ambil dari uang laci kasir",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Otomatis mengurangi uang sistem pada shift aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = paidFromDrawer, onCheckedChange = { paidFromDrawer = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, category, amount.toDoubleOrNull() ?: 0.0, note, paidFromDrawer)
                },
                enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_save_expense_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
