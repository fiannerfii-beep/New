package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.OpenBill
import com.example.data.model.StoreSettingsEntity
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters
import com.example.util.MultiPrinterManager
import kotlinx.coroutines.launch

/**
 * Sheet to manage active Open Bills (running dine-in / customer tabs):
 * - Create new Open Bill from current cart
 * - Add more items to an existing Open Bill (sends ONLY new items as TAMBAHAN to KDS!)
 * - Print Pre-Bill (tagihan sementara)
 * - Close Bill & proceed to Checkout payment
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenBillsSheet(
    openBills: List<OpenBill>,
    hasActiveCart: Boolean,
    activeItemCount: Int,
    activeOpenBillId: String?,
    settings: StoreSettingsEntity,
    printerSettings: MultiPrinterSettings,
    onCreateOpenBill: (tableOrGuest: String, note: String, sendToKitchen: Boolean) -> Unit,
    onEditAddItems: (OpenBill) -> Unit,
    onCloseBillToCheckout: (OpenBill) -> Unit,
    onDeleteBill: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tableInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var sendKitchen by remember { mutableStateOf(true) }
    var preBillPreview by remember { mutableStateOf<OpenBill?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "📋 Open Bill & Close Bill",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pelanggan masih bisa menambah menu lain kapan saja & bayar sekaligus saat selesai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Create new Open Bill from active cart (only when not already editing one)
            if (hasActiveCart && activeOpenBillId == null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Buka Open Bill baru dari keranjang ($activeItemCount item)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = FreshBlue
                        )
                        OutlinedTextField(
                            value = tableInput,
                            onValueChange = { if (it.length <= 40) tableInput = it },
                            label = { Text("No. Meja / Nama Tamu *") },
                            placeholder = { Text("cth: Meja 5 / Pak Budi") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_bill_table_input")
                        )
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Catatan Dapur / Pesanan (opsional)") },
                            placeholder = { Text("cth: Pedas sedang, es sedikit") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Otomatis kirim ke Dapur (KDS)",
                                style = MaterialTheme.typography.labelMedium,
                                color = FreshBlue
                            )
                            Switch(checked = sendKitchen, onCheckedChange = { sendKitchen = it })
                        }
                        Button(
                            onClick = {
                                onCreateOpenBill(tableInput, noteInput, sendKitchen)
                                tableInput = ""
                                noteInput = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_create_open_bill_button")
                        ) {
                            Icon(Icons.Rounded.TableRestaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Open Bill", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Bill Aktif Saat Ini (${openBills.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            if (openBills.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Belum ada Open Bill aktif. Tambahkan menu ke keranjang lalu buka bill.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(openBills, key = { it.id }) { bill ->
                        val isCurrentlyEditing = bill.id == activeOpenBillId
                        Surface(
                            color = if (isCurrentlyEditing) EmeraldContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isCurrentlyEditing) 1.5.dp else 1.dp,
                                color = if (isCurrentlyEditing) EmeraldOnContainer else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "🍽️ ${bill.tableOrGuest}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isCurrentlyEditing) {
                                                Surface(
                                                    color = EmeraldContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        "Sedang diedit",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = EmeraldOnContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${bill.billNumber} • Buka ${Formatters.formatTime(bill.createdAtMillis)} • ${bill.itemCount} item",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = bill.items.joinToString(", ") { "${it.quantity}x ${it.product.name}" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.rupiah(bill.estimatedTotal),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FreshBlue
                                        )
                                        IconButton(onClick = { onDeleteBill(bill.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Batalkan Bill",
                                                tint = ErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { preBillPreview = bill },
                                        modifier = Modifier.weight(0.75f)
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bill", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onEditAddItems(bill) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("add_menu_bill_${bill.id}")
                                    ) {
                                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("+ Menu", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = { onCloseBillToCheckout(bill) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FreshPink),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("close_bill_${bill.id}")
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Close Bill", maxLines = 1, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

    if (preBillPreview != null) {
        val target = preBillPreview!!
        val formatted = remember(target, settings, printerSettings.cashierPrinter.paperWidthMm) {
            Formatters.formatOpenBillPreBill(target, settings, printerSettings.cashierPrinter.paperWidthMm)
        }
        AlertDialog(
            onDismissRequest = { preBillPreview = null },
            title = { Text("Bill Sementara — ${target.tableOrGuest}", fontWeight = FontWeight.Bold) },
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
                            MultiPrinterManager.printPreBill(
                                context = context,
                                bill = target,
                                settings = settings,
                                config = printerSettings.cashierPrinter
                            ).onSuccess(onNotify)
                                .onFailure { onNotify(it.message ?: "Gagal mencetak bill sementara.") }
                        }
                    }
                ) {
                    Text("Cetak (${printerSettings.cashierPrinter.connectionType.label})")
                }
            },
            dismissButton = {
                TextButton(onClick = { preBillPreview = null }) { Text("Tutup") }
            }
        )
    }
}
