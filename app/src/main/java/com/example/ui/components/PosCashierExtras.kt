package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.ExpenseCategory
import com.example.data.model.ParkedOrder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters

/**
 * Bottom sheet to park/hold the active cart (e.g., customer at Table 4 paying later)
 * and resume or delete previously parked bills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkedOrdersSheet(
    parkedOrders: List<ParkedOrder>,
    hasActiveCart: Boolean,
    activeItemCount: Int,
    onParkCurrent: (label: String) -> Unit,
    onResume: (orderId: String) -> Unit,
    onDelete: (orderId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var billLabel by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "⏸️ Tahan Bill / Pesanan Tertunda",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Simpan sementara keranjang aktif agar kasir bisa melayani pelanggan lain dulu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hasActiveCart) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Simpan keranjang aktif ($activeItemCount item)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = FreshBlue
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = billLabel,
                                onValueChange = { if (it.length <= 36) billLabel = it },
                                placeholder = { Text("cth: Meja 4 / Kak Rina") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("park_bill_label_input")
                            )
                            Button(
                                onClick = {
                                    onParkCurrent(billLabel)
                                    billLabel = ""
                                },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("confirm_park_bill_button")
                            ) {
                                Text("Simpan")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Daftar Bill Tersimpan (${parkedOrders.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            if (parkedOrders.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PauseCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Belum ada bill tertahan.",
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
                        .heightIn(max = 320.dp)
                ) {
                    items(parkedOrders, key = { it.id }) { order ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = order.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${order.itemCount} item • ${Formatters.rupiah(order.estimatedTotal)} • ${Formatters.formatTime(order.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (order.customerName.isNotBlank()) {
                                        Text(
                                            text = "Member: ${order.customerName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreshPink
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onResume(order.id) },
                                        modifier = Modifier.testTag("resume_bill_${order.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Lanjutkan Bill",
                                            tint = FreshBlue
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDelete(order.id) },
                                        modifier = Modifier.testTag("delete_bill_${order.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus Bill",
                                            tint = ErrorRed
                                        )
                                    }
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

/**
 * Dialog to add an ad-hoc / manual item or service fee (e.g., Ongkir, Bungkus Kado, Jasa Pasang)
 * directly to the cashier cart without creating a catalog SKU.
 */
@Composable
fun CustomItemDialog(
    onAdd: (name: String, sellPrice: Double, costPrice: Double, qty: Int, discountPct: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var discText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("➕ Tambah Item Manual", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Cocok untuk jasa, ongkir, atau produk dadakan yang belum terdaftar di stok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Item / Jasa *") },
                    placeholder = { Text("cth: Ongkir Kurir, Jasa Bungkus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_item_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga Jual *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("custom_item_price_input")
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter { c -> c.isDigit() } },
                        label = { Text("Modal/HPP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discText,
                        onValueChange = { discText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Diskon (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        name,
                        sellText.toDoubleOrNull() ?: 0.0,
                        costText.toDoubleOrNull() ?: 0.0,
                        (qtyText.toIntOrNull() ?: 1).coerceAtLeast(1),
                        (discText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                    )
                },
                enabled = name.isNotBlank() && (sellText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_add_custom_item_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Masukkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Dialog to apply an extra per-item discount (%) directly inside the POS Checkout sheet.
 */
@Composable
fun ItemDiscountDialog(
    item: CartItem,
    onApply: (extraDiscountPct: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var discText by remember {
        mutableStateOf(if (item.extraDiscountPercent > 0) item.extraDiscountPercent.toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🏷️ Diskon Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Diskon bawaan produk: ${Formatters.percent(item.product.discountPercent)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = discText,
                    onValueChange = { discText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Tambahan Diskon Item (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("item_discount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15, 25).forEach { pct ->
                        FilterChip(
                            selected = (discText.toDoubleOrNull() ?: 0.0) == pct.toDouble(),
                            onClick = { discText = if (pct == 0) "" else pct.toString() },
                            label = { Text("$pct%") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply((discText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0))
                },
                modifier = Modifier.testTag("confirm_item_discount_button")
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Fast cash-out expense recording dialog accessible directly from the Kasir POS quick strip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCashExpenseDialog(
    onSave: (title: String, category: String, amount: Double, note: String, paidFromDrawer: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.BELI_STOK.label) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var fromDrawer by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("💸 Kas Keluar Cepat", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Keperluan *") },
                    placeholder = { Text("cth: Beli es batu, token listrik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quick_expense_title_input")
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal (Rp) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quick_expense_amount_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpenseCategory.entries.take(6).forEach { cat ->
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
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = FreshPinkSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ambil dari laci kasir", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = FreshPink)
                            Text("Otomatis potong uang sistem shift", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = fromDrawer, onCheckedChange = { fromDrawer = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, amount.toDoubleOrNull() ?: 0.0, note, fromDrawer) },
                enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = FreshPink),
                modifier = Modifier.testTag("confirm_quick_expense_button")
            ) {
                Text("Catat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
