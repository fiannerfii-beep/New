package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.TransactionEntity
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters

/**
 * Reusable dialog to add or delete product sub-categories directly from Kasir POS or Inventaris.
 * Protects "Umum" as the safe fallback category when deleting others.
 */
@Composable
fun ManageCategoriesDialog(
    categories: List<String>,
    products: List<ProductEntity>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var deleteConfirmTarget by remember { mutableStateOf<String?>(null) }

    val counts = remember(products) {
        products.groupingBy { it.category }.eachCount()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🏷️ Kelola Sub Kategori", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tambah atau hapus sub kategori produk untuk memudahkan filter kasir & stok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { if (it.length <= 32) newCategoryName = it },
                        placeholder = { Text("cth: Kopi, Snack, Dessert") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_category_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = newCategoryName.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddCategory(trimmed)
                                newCategoryName = ""
                            }
                        },
                        enabled = newCategoryName.trim().isNotEmpty(),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("add_category_confirm_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Kategori", modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(categories, key = { it }) { cat ->
                        val count = counts[cat] ?: 0
                        val isProtected = cat.equals("Umum", ignoreCase = true)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isProtected) FreshBlue else FreshPink)
                                    )
                                    Column {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$count produk" + if (isProtected) " • Default" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!isProtected) {
                                    IconButton(
                                        onClick = { deleteConfirmTarget = cat },
                                        modifier = Modifier.testTag("delete_category_$cat")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus $cat",
                                            tint = ErrorRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.size(48.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Selesai", fontWeight = FontWeight.Bold)
            }
        }
    )

    if (deleteConfirmTarget != null) {
        val target = deleteConfirmTarget!!
        val count = counts[target] ?: 0
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("Hapus Sub Kategori?") },
            text = {
                Text(
                    if (count > 0)
                        "Sub kategori \"$target\" dipakai oleh $count produk. Produk tersebut akan dipindahkan otomatis ke kategori \"Umum\"."
                    else
                        "Yakin ingin menghapus sub kategori \"$target\"?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(target)
                        deleteConfirmTarget = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

/**
 * Scrollable bottom sheet on the POS Cashier screen showing ALL transactions recorded today
 * (no item limit), with search by order number (yyyymmdd--0001), customer, or payment method,
 * plus one-tap CSV download.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayHistoryBottomSheet(
    transactions: List<TransactionEntity>,
    nextOrderNumber: String,
    onOpenReceipt: (TransactionEntity) -> Unit,
    onDownloadCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(transactions, query) {
        if (query.isBlank()) transactions
        else transactions.filter { tx ->
            tx.receiptNumber.contains(query, ignoreCase = true) ||
                tx.customerName.contains(query, ignoreCase = true) ||
                PaymentMethod.safeValueOf(tx.paymentMethod).label.contains(query, ignoreCase = true)
        }
    }

    val totalOmzet = remember(filtered) { filtered.sumOf { it.totalAmount } }
    val totalProfit = remember(filtered) { filtered.sumOf { it.grossProfit } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🧾 Riwayat Kasir Hari Ini",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Order berikutnya: #$nextOrderNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreshBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = onDownloadCsv,
                    enabled = transactions.isNotEmpty(),
                    modifier = Modifier.testTag("today_history_download_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Summary strip (Blue + Pink fresh tint)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Total Order",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshBlue
                        )
                        Text(
                            text = "${filtered.size} trx",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FreshBlue
                        )
                    }
                }
                Surface(
                    color = FreshPinkSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Omzet • Laba",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshPink
                        )
                        Text(
                            text = Formatters.rupiahCompact(totalOmzet),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FreshPink
                        )
                        Text(
                            text = "Laba ${Formatters.rupiahCompact(totalProfit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari no order (20261225--0001), nama, bayar...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_history_search_input")
            )

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (transactions.isEmpty())
                                "Belum ada transaksi hari ini. Selesaikan checkout untuk melihat riwayat."
                            else
                                "Tidak ditemukan transaksi yang cocok dengan \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .testTag("today_history_list")
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        val pm = PaymentMethod.safeValueOf(tx.paymentMethod)
                        Surface(
                            onClick = {
                                onOpenReceipt(tx)
                                onDismiss()
                            },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${tx.receiptNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FreshBlue
                                    )
                                    Text(
                                        text = "${tx.customerName} • ${tx.itemCount} item • ${pm.shortLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "🕒 ${Formatters.formatTime(tx.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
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
                                        text = "Ketuk struk →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreshPink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
