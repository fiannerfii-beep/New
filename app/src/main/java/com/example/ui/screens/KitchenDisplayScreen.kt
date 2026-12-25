package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DisplayMode
import com.example.data.model.KitchenTicket
import com.example.data.model.KitchenTicketStatus
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.StoreSettingsEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters
import com.example.util.MultiPrinterManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun KitchenDisplayScreen(
    tickets: List<KitchenTicket>,
    settings: StoreSettingsEntity,
    printerSettings: MultiPrinterSettings,
    displayMode: DisplayMode,
    onUpdateStatus: (ticketId: String, nextStatus: KitchenTicketStatus) -> Unit,
    onDeleteTicket: (ticketId: String) -> Unit,
    onClearServed: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf("Aktif") } // Aktif, NEW, COOKING, READY, SERVED
    var previewTicket by remember { mutableStateOf<KitchenTicket?>(null) }

    // Tick every 15 seconds to keep elapsed wait timers fresh
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val newCount = remember(tickets) { tickets.count { it.status == KitchenTicketStatus.NEW } }
    val cookingCount = remember(tickets) { tickets.count { it.status == KitchenTicketStatus.COOKING } }
    val readyCount = remember(tickets) { tickets.count { it.status == KitchenTicketStatus.READY } }
    val servedCount = remember(tickets) { tickets.count { it.status == KitchenTicketStatus.SERVED } }

    val filteredTickets = remember(tickets, selectedFilter) {
        when (selectedFilter) {
            "Aktif" -> tickets.filter { it.status != KitchenTicketStatus.SERVED }
            KitchenTicketStatus.NEW.name -> tickets.filter { it.status == KitchenTicketStatus.NEW }
            KitchenTicketStatus.COOKING.name -> tickets.filter { it.status == KitchenTicketStatus.COOKING }
            KitchenTicketStatus.READY.name -> tickets.filter { it.status == KitchenTicketStatus.READY }
            KitchenTicketStatus.SERVED.name -> tickets.filter { it.status == KitchenTicketStatus.SERVED }
            else -> tickets
        }
    }

    val kitchenTargetPrinter = remember(printerSettings) {
        if (printerSettings.separateKitchenFromCashier && printerSettings.kitchenPrinter.enabled && printerSettings.kitchenPrinter.isConfigured) {
            printerSettings.kitchenPrinter
        } else {
            printerSettings.cashierPrinter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "👨‍🍳 Kitchen Display (KDS)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Printer Dapur: ${kitchenTargetPrinter.connectionType.label} • ${kitchenTargetPrinter.summaryLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (servedCount > 0) {
                OutlinedButton(
                    onClick = onClearServed,
                    modifier = Modifier.testTag("kds_clear_served_button")
                ) {
                    Text("Bersihkan Selesai", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // KPI Status Summary Cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            KdsSummaryChip("Baru", newCount, FreshBlueSoft, FreshBlue, Modifier.weight(1f)) {
                selectedFilter = KitchenTicketStatus.NEW.name
            }
            KdsSummaryChip("Dimasak", cookingCount, AmberContainer, AmberOnContainer, Modifier.weight(1f)) {
                selectedFilter = KitchenTicketStatus.COOKING.name
            }
            KdsSummaryChip("Siap", readyCount, EmeraldContainer, EmeraldOnContainer, Modifier.weight(1f)) {
                selectedFilter = KitchenTicketStatus.READY.name
            }
            KdsSummaryChip("Selesai", servedCount, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f)) {
                selectedFilter = KitchenTicketStatus.SERVED.name
            }
        }

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "Aktif" to "🔥 Aktif (${newCount + cookingCount + readyCount})",
                KitchenTicketStatus.NEW.name to "🆕 Baru ($newCount)",
                KitchenTicketStatus.COOKING.name to "🍳 Dimasak ($cookingCount)",
                KitchenTicketStatus.READY.name to "✅ Siap Saji ($readyCount)",
                KitchenTicketStatus.SERVED.name to "🍽️ Selesai ($servedCount)"
            )
            items(filters, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("kds_filter_${key.lowercase()}")
                )
            }
        }

        if (filteredTickets.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = FreshBlueSoft,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = FreshBlue,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (selectedFilter == "Aktif") "Semua Pesanan Selesai! 🎉" else "Tidak Ada Tiket di Filter Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tiket dapur otomatis muncul saat kasir membuat Open Bill, menambah menu, atau menyelesaikan transaksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val minCardWidth = when (displayMode) {
                    DisplayMode.PC -> 260.dp
                    DisplayMode.TABLET -> 280.dp
                    DisplayMode.ANDROID -> 320.dp
                    DisplayMode.AUTO -> if (maxWidth >= 900.dp) 260.dp else 300.dp
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCardWidth),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredTickets, key = { it.id }) { ticket ->
                        KitchenTicketCard(
                            ticket = ticket,
                            nowMillis = nowMillis,
                            onAdvance = {
                                ticket.status.next()?.let { next ->
                                    onUpdateStatus(ticket.id, next)
                                }
                            },
                            onPreview = { previewTicket = ticket },
                            onPrintKitchen = {
                                scope.launch {
                                    MultiPrinterManager.printKitchenTicket(
                                        context = context,
                                        ticket = ticket,
                                        settings = settings,
                                        config = kitchenTargetPrinter
                                    ).onSuccess(onNotify)
                                        .onFailure { onNotify(it.message ?: "Gagal cetak tiket dapur.") }
                                }
                            },
                            onDelete = { onDeleteTicket(ticket.id) }
                        )
                    }
                }
            }
        }
    }

    if (previewTicket != null) {
        val target = previewTicket!!
        val formatted = remember(target, settings, kitchenTargetPrinter.paperWidthMm) {
            Formatters.formatKitchenTicket(target, settings, kitchenTargetPrinter.paperWidthMm)
        }
        AlertDialog(
            onDismissRequest = { previewTicket = null },
            title = { Text("🧾 Tiket Dapur ${target.ticketNumber}", fontWeight = FontWeight.Bold) },
            text = {
                Surface(
                    color = Color(0xFFFFFDF8),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = Color(0xFF1A1F1D),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            MultiPrinterManager.printKitchenTicket(
                                context = context,
                                ticket = target,
                                settings = settings,
                                config = kitchenTargetPrinter
                            ).onSuccess(onNotify)
                                .onFailure { onNotify(it.message ?: "Gagal cetak tiket dapur.") }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak (${kitchenTargetPrinter.connectionType.label})")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewTicket = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun KdsSummaryChip(
    label: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KitchenTicketCard(
    ticket: KitchenTicket,
    nowMillis: Long,
    onAdvance: () -> Unit,
    onPreview: () -> Unit,
    onPrintKitchen: () -> Unit,
    onDelete: () -> Unit
) {
    val elapsedMins = ((nowMillis - ticket.createdAtMillis) / 60_000L).coerceAtLeast(0L)
    val timerColor = when {
        ticket.status == KitchenTicketStatus.SERVED -> MaterialTheme.colorScheme.onSurfaceVariant
        elapsedMins >= 20 -> ErrorRed
        elapsedMins >= 10 -> AmberOnContainer
        else -> EmeraldOnContainer
    }
    val headerBg = when (ticket.status) {
        KitchenTicketStatus.NEW -> FreshBlueSoft
        KitchenTicketStatus.COOKING -> AmberContainer
        KitchenTicketStatus.READY -> EmeraldContainer
        KitchenTicketStatus.SERVED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val headerFg = when (ticket.status) {
        KitchenTicketStatus.NEW -> FreshBlue
        KitchenTicketStatus.COOKING -> AmberOnContainer
        KitchenTicketStatus.READY -> EmeraldOnContainer
        KitchenTicketStatus.SERVED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (ticket.status == KitchenTicketStatus.NEW) 1.5.dp else 1.dp,
            color = if (ticket.status == KitchenTicketStatus.NEW) FreshBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kds_ticket_${ticket.id}")
    ) {
        Column {
            // Colored ticket header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${ticket.status.emoji} ${ticket.tableOrGuest}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = headerFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${ticket.ticketNumber} • ${ticket.orderType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = headerFg.copy(alpha = 0.85f)
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (elapsedMins == 0L) "Baru" else "${elapsedMins} mnt",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = timerColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Items list (NO prices — pure kitchen view)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                ticket.items.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = FreshPinkSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${item.quantity}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FreshPink,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.note.isNotBlank()) {
                                Text(
                                    text = "↳ ${item.note}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }

                if (ticket.note.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text(
                        text = "Catatan: ${ticket.note}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Action Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onPreview) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = "Lihat Tiket Dapur", tint = FreshBlue)
                    }
                    IconButton(onClick = onPrintKitchen) {
                        Icon(Icons.Rounded.Print, contentDescription = "Cetak Struk Dapur", tint = FreshBlue)
                    }
                    val nextStatus = ticket.status.next()
                    if (nextStatus != null) {
                        Button(
                            onClick = onAdvance,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (nextStatus) {
                                    KitchenTicketStatus.COOKING -> Color(0xFFD97706)
                                    KitchenTicketStatus.READY -> Color(0xFF059669)
                                    KitchenTicketStatus.SERVED -> FreshBlue
                                    else -> FreshBlue
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("kds_advance_${ticket.id}")
                        ) {
                            Icon(
                                imageVector = when (nextStatus) {
                                    KitchenTicketStatus.COOKING -> Icons.Rounded.LocalFireDepartment
                                    else -> Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (nextStatus) {
                                    KitchenTicketStatus.COOKING -> "Masak"
                                    KitchenTicketStatus.READY -> "Siap!"
                                    KitchenTicketStatus.SERVED -> "Selesai"
                                    else -> nextStatus.label
                                },
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Tiket", tint = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}
