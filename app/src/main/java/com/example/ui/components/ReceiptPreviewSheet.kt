package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KitchenTicket
import com.example.data.model.KitchenTicketItem
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.PrinterConnectionType
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import com.example.ui.theme.ReceiptMonoFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.EscPosPrinter
import com.example.util.Formatters
import com.example.util.MultiPrinterManager
import com.example.util.ReceiptShareHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreviewSheet(
    transaction: TransactionEntity,
    settings: StoreSettingsEntity,
    multiPrinterSettings: MultiPrinterSettings = MultiPrinterSettings(),
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isKitchenTab by remember { mutableStateOf(false) }
    var previewWidthMm by remember(settings.paperWidthMm) { mutableIntStateOf(settings.paperWidthMm) }
    var waPhone by remember(transaction.customerPhone) { mutableStateOf(transaction.customerPhone) }
    var isPrinting by remember { mutableStateOf(false) }

    val effectiveSettings = remember(settings, previewWidthMm) {
        settings.copy(paperWidthMm = previewWidthMm)
    }
    val kitchenTicketFromTx = remember(transaction) {
        KitchenTicket(
            ticketNumber = "KOT-${transaction.receiptNumber.takeLast(4)}",
            orderNumber = transaction.receiptNumber,
            tableOrGuest = transaction.customerName,
            orderType = "DAPUR",
            items = Formatters.decodeLineItems(transaction.itemsJson).map {
                KitchenTicketItem(it.productId, it.productName, it.quantity)
            },
            note = transaction.notes,
            createdAtMillis = transaction.createdAtMillis,
            dateYmd = transaction.dateYmd
        )
    }
    val receiptText = remember(transaction, effectiveSettings, isKitchenTab, kitchenTicketFromTx) {
        if (isKitchenTab) Formatters.formatKitchenTicket(kitchenTicketFromTx, effectiveSettings, previewWidthMm)
        else Formatters.formatThermalReceipt(transaction, effectiveSettings)
    }
    val activePrinterConfig = remember(multiPrinterSettings, isKitchenTab, previewWidthMm, settings) {
        val base = if (isKitchenTab && multiPrinterSettings.separateKitchenFromCashier && multiPrinterSettings.kitchenPrinter.enabled && multiPrinterSettings.kitchenPrinter.isConfigured) {
            multiPrinterSettings.kitchenPrinter
        } else {
            val cash = multiPrinterSettings.cashierPrinter
            if (cash.connectionType == PrinterConnectionType.BLUETOOTH && cash.btAddress.isBlank() && settings.printerAddress.isNotBlank()) {
                cash.copy(btAddress = settings.printerAddress, name = settings.printerName)
            } else cash
        }
        base.copy(paperWidthMm = previewWidthMm)
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isPrinting = true
            scope.launch {
                val res = if (isKitchenTab) {
                    MultiPrinterManager.printKitchenTicket(context, kitchenTicketFromTx, effectiveSettings, activePrinterConfig)
                } else {
                    MultiPrinterManager.printCustomerReceipt(context, transaction, effectiveSettings, activePrinterConfig)
                }
                isPrinting = false
                res.onSuccess(onNotify).onFailure { onNotify(it.message ?: "Gagal mencetak struk.") }
            }
        } else {
            onNotify("Izin Bluetooth diperlukan untuk mencetak ke printer thermal.")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (isKitchenTab) "Pratinjau Tiket Dapur" else "Pratinjau Struk Pembeli",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${transaction.receiptNumber} • ${activePrinterConfig.connectionType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Separate Customer Receipt vs Kitchen Ticket switcher
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = !isKitchenTab,
                    onClick = { isKitchenTab = false },
                    label = { Text("🧾 Struk Pembeli") },
                    modifier = Modifier.weight(1f).testTag("preview_customer_tab")
                )
                FilterChip(
                    selected = isKitchenTab,
                    onClick = { isKitchenTab = true },
                    label = { Text("👨‍🍳 Struk Dapur (KOT)") },
                    modifier = Modifier.weight(1f).testTag("preview_kitchen_tab")
                )
            }

            Spacer(Modifier.height(6.dp))

            // 58mm / 80mm paper toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = previewWidthMm == 58,
                    onClick = { previewWidthMm = 58 },
                    label = { Text("Thermal 58mm") },
                    modifier = Modifier.testTag("preview_58mm_chip")
                )
                FilterChip(
                    selected = previewWidthMm == 80,
                    onClick = { previewWidthMm = 80 },
                    label = { Text("Thermal 80mm") },
                    modifier = Modifier.testTag("preview_80mm_chip")
                )
            }

            Spacer(Modifier.height(12.dp))

            // Paper thermal preview card
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color(0xFFFFFDF8),
                    contentColor = Color(0xFF1A1F1D),
                    shape = RoundedCornerShape(6.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth(if (previewWidthMm >= 80) 1f else 0.88f)
                        .border(1.dp, Color(0xFFE2E6E4), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = receiptText,
                        fontFamily = ReceiptMonoFamily,
                        fontSize = if (previewWidthMm >= 80) 9.sp else 10.sp,
                        lineHeight = if (previewWidthMm >= 80) 13.sp else 14.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!isKitchenTab) {
                OutlinedTextField(
                    value = waPhone,
                    onValueChange = { waPhone = it },
                    label = { Text("No. WhatsApp Pelanggan (opsional)") },
                    placeholder = { Text("0812xxxxxxxx") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_wa_phone_input")
                )
                Spacer(Modifier.height(14.dp))
            }

            // Action 1: Print Thermal via Bluetooth / LAN / USB
            Button(
                onClick = {
                    val needsBt = activePrinterConfig.connectionType == PrinterConnectionType.BLUETOOTH &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !EscPosPrinter.hasBluetoothPermission(context)
                    if (needsBt) {
                        btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    } else {
                        isPrinting = true
                        scope.launch {
                            val res = if (isKitchenTab) {
                                MultiPrinterManager.printKitchenTicket(context, kitchenTicketFromTx, effectiveSettings, activePrinterConfig)
                            } else {
                                MultiPrinterManager.printCustomerReceipt(context, transaction, effectiveSettings, activePrinterConfig)
                            }
                            isPrinting = false
                            res.onSuccess(onNotify).onFailure { onNotify(it.message ?: "Gagal mencetak.") }
                        }
                    }
                },
                enabled = !isPrinting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("print_bluetooth_button")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                val targetLabel = if (isKitchenTab) "Tiket Dapur" else "Struk"
                Text(if (isPrinting) "Mencetak..." else "Cetak $targetLabel ${previewWidthMm}mm (${activePrinterConfig.connectionType.label})")
            }

            Spacer(Modifier.height(8.dp))

            if (!isKitchenTab) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Action 2: WhatsApp Business
                    Button(
                        onClick = {
                            ReceiptShareHelper.shareToWhatsAppBusiness(
                                context,
                                transaction,
                                effectiveSettings,
                                phoneOverride = waPhone
                            ).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Gagal membuka WA") }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1)
                    }

                    // Action 3: Export PDF
                    OutlinedButton(
                        onClick = {
                            ReceiptShareHelper.exportAndShareReceiptPdf(
                                context,
                                transaction,
                                effectiveSettings
                            ).onSuccess {
                                onNotify("Struk PDF siap dibagikan / disimpan.")
                            }.onFailure {
                                onNotify(it.message ?: "Gagal membuat PDF")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_receipt_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unduh PDF", maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
