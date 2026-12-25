package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BestSellingProduct
import com.example.data.model.DailySalesPoint
import com.example.data.model.PaymentBreakdown
import com.example.data.model.PaymentMethod
import com.example.data.model.PnLSummary
import com.example.data.model.ProductEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncBadgeState
import com.example.data.model.TransactionEntity
import com.example.ui.components.CloseShiftDialog
import com.example.ui.components.DailySalesBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.OpenShiftDialog
import com.example.ui.components.PaymentMethodDonutChart
import com.example.ui.components.ShiftStatusBannerCard
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.ThemeFontQuickSheet
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.LocalAppTheme
import com.example.util.Formatters
import com.example.viewmodel.LiveShiftSnapshot

@Composable
fun DashboardScreen(
    settings: StoreSettingsEntity,
    syncState: SyncBadgeState,
    pnlToday: PnLSummary,
    pnlMonth: PnLSummary,
    dailySales: List<DailySalesPoint>,
    paymentBreakdown: List<PaymentBreakdown>,
    topProductsToday: List<BestSellingProduct>,
    products: List<ProductEntity>,
    recentTransactions: List<TransactionEntity>,
    customerCount: Int,
    liveShiftSnapshot: LiveShiftSnapshot?,
    currentTheme: AppTheme,
    currentFont: AppFont,
    onThemeChange: (AppTheme) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onOpenShift: (cashierName: String, openingCash: Double, notes: String) -> Unit,
    onCloseShift: (actualCash: Double, notes: String) -> Unit,
    onSyncClick: () -> Unit,
    onNavigatePos: () -> Unit,
    onNavigateInventory: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateSettings: () -> Unit,
    onOpenReceipt: (TransactionEntity) -> Unit
) {
    val activeTheme = LocalAppTheme.current
    val lowStock = products.filter { it.stock <= it.minStock }.sortedBy { it.stock }
    val todayTxCount = dailySales.lastOrNull()?.txCount ?: 0

    var showOpenShiftDialog by remember { mutableStateOf(false) }
    var showCloseShiftDialog by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Store Header + Theme Picker + Sync Pill
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeTheme.emoji} Halo, ${settings.storeName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${syncState.lastSyncLabel} • Semoga laris hari ini ✨",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showThemeSheet = true },
                    modifier = Modifier.testTag("dashboard_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Ganti Tema & Font",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                SyncStatusPill(state = syncState, onClick = onSyncClick)
            }
        }

        // Theme-reactive Hero Revenue Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(activeTheme.primaryDeep, activeTheme.primary, activeTheme.primaryBright)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "💰 Omzet Bersih Hari Ini",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "🧾 $todayTxCount Trx",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = Formatters.rupiah(pnlToday.netSales),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "📈 Laba Hari Ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = Formatters.rupiah(pnlToday.netProfit),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🏆 Laba Bulan Ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = Formatters.rupiah(pnlMonth.netProfit),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Active Shift & Drawer Card (Open Shift / Tutup Shift)
        item {
            ShiftStatusBannerCard(
                snapshot = liveShiftSnapshot,
                onOpenShiftClick = { showOpenShiftDialog = true },
                onCloseShiftClick = { showCloseShiftDialog = true }
            )
        }

        // Friendly Emoji Quick Action Shortcuts
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    emoji = "🛒",
                    label = "Kasir",
                    onClick = onNavigatePos,
                    modifier = Modifier.weight(1f).testTag("quick_pos")
                )
                QuickActionTile(
                    emoji = "📦",
                    label = "Stok",
                    onClick = onNavigateInventory,
                    modifier = Modifier.weight(1f).testTag("quick_stock")
                )
                QuickActionTile(
                    emoji = "🤝",
                    label = "Member",
                    onClick = onNavigateCustomers,
                    modifier = Modifier.weight(1f).testTag("quick_customers")
                )
                QuickActionTile(
                    emoji = "🎨",
                    label = "Tema",
                    onClick = { showThemeSheet = true },
                    modifier = Modifier.weight(1f).testTag("quick_theme")
                )
            }
        }

        // 2x2 KPI Grid
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    title = "Laba Kotor",
                    value = Formatters.rupiahCompact(pnlToday.grossProfit),
                    subtitle = "Setelah HPP hari ini",
                    icon = Icons.Rounded.TrendingUp,
                    tint = activeTheme.primary,
                    containerTint = activeTheme.container,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateReports
                )
                KpiMetricCard(
                    title = "Pengeluaran",
                    value = Formatters.rupiahCompact(pnlToday.operatingExpenses),
                    subtitle = "Stok, listrik & lainnya",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = AmberSecondary,
                    containerTint = AmberContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateReports
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    title = "Total Produk",
                    value = "${products.size}",
                    subtitle = "${lowStock.size} stok menipis",
                    icon = Icons.Rounded.Inventory2,
                    tint = InfoBlue,
                    containerTint = InfoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateInventory
                )
                KpiMetricCard(
                    title = "Member Aktif",
                    value = "$customerCount",
                    subtitle = "Diskon loyalitas",
                    icon = Icons.Rounded.Groups,
                    tint = activeTheme.primary,
                    containerTint = activeTheme.container,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateCustomers
                )
            }
        }

        // 7-Day Sales Analytics Chart
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Column {
                        Text(
                            text = "📊 Penjualan 7 Hari Terakhir",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total minggu ini: ${Formatters.rupiah(dailySales.sumOf { it.revenue })}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    DailySalesBarChart(points = dailySales)
                }
            }
        }

        // Payment Method Donut Breakdown
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "💳 Metode Pembayaran Hari Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    PaymentMethodDonutChart(items = paymentBreakdown)
                }
            }
        }

        // Top 3 Best-Selling Products Today Preview
        if (topProductsToday.isNotEmpty()) {
            item {
                Surface(
                    onClick = onNavigateReports,
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_top_products_card")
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
                                text = "🏆 Barang Terlaris Hari Ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Detail →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FreshPink
                            )
                        }
                        topProductsToday.take(3).forEachIndexed { idx, prod ->
                            val medal = when (idx) {
                                0 -> "🥇"
                                1 -> "🥈"
                                else -> "🥉"
                            }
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
                                        color = if (idx == 0) FreshPinkSoft else FreshBlueSoft,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = medal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = prod.productName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${prod.totalQtySold} pcs • ${Formatters.rupiahCompact(prod.totalRevenue)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FreshBlue
                                )
                            }
                        }
                    }
                }
            }
        }

        // Low Stock Alert Section
        if (lowStock.isNotEmpty()) {
            item {
                Surface(
                    color = ErrorContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Stok menipis",
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "⚠️ Stok Menipis (${lowStock.size} produk)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ErrorRed
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        lowStock.take(4).forEach { prod ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Text(
                                    text = prod.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Sisa ${prod.stock} ${prod.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🧾 Transaksi Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lihat Semua →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNavigateReports)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (recentTransactions.isEmpty()) {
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
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Belum ada transaksi. Buka tab Kasir untuk mulai mencatat penjualan! 🚀",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentTransactions.take(5), key = { it.id }) { tx ->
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
                                text = tx.receiptNumber,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${tx.customerName} • ${PaymentMethod.safeValueOf(tx.paymentMethod).shortLabel} • ${Formatters.formatTime(tx.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.rupiah(tx.totalAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Settings shortcut card
        item {
            Surface(
                onClick = onNavigateSettings,
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().testTag("quick_settings")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "🖨️ Pengaturan Printer ${settings.paperWidthMm}mm, Pajak & Toko",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Atur →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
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

    if (showThemeSheet) {
        ThemeFontQuickSheet(
            currentTheme = currentTheme,
            currentFont = currentFont,
            onSelectTheme = onThemeChange,
            onSelectFont = onFontChange,
            onDismiss = { showThemeSheet = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
