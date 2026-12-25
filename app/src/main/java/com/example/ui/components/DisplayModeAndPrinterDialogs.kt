package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DisplayMode
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.PrinterConfig
import com.example.data.model.PrinterConnectionType
import com.example.data.model.StoreSettingsEntity
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.EscPosPrinter
import com.example.util.MultiPrinterManager
import com.example.util.PairedPrinter
import com.example.util.UsbPrinterInfo
import kotlinx.coroutines.launch

/**
 * Compact switch badge allowing instant switching between Auto, HP Android, Tablet, and PC Desktop modes.
 */
@Composable
fun DisplayModeSwitchButton(
    currentMode: DisplayMode,
    onSelectMode: (DisplayMode) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Surface(
        onClick = { showDialog = true },
        color = FreshBlueSoft,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("display_mode_switch_button")
    ) {
        Text(
            text = "${currentMode.emoji} ${currentMode.shortLabel}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = FreshBlue,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }

    if (showDialog) {
        DisplayModePickerDialog(
            currentMode = currentMode,
            onSelectMode = {
                onSelectMode(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun DisplayModePickerDialog(
    currentMode: DisplayMode,
    onSelectMode: (DisplayMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🖥️ Pilih Mode Tampilan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sesuaikan tata letak aplikasi agar nyaman dipakai di HP Android, Tablet, atau PC Desktop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DisplayMode.entries.forEach { mode ->
                    val selected = mode == currentMode
                    val desc = when (mode) {
                        DisplayMode.AUTO -> "Ikuti lebar layar perangkat secara otomatis"
                        DisplayMode.ANDROID -> "Navigasi bawah & kartu 2 kolom ramah jempol"
                        DisplayMode.TABLET -> "Panel samping & Kasir split-screen 2 kolom"
                        DisplayMode.PC -> "Sidebar lengkap & grid padat ala POS Desktop"
                    }
                    Surface(
                        onClick = { onSelectMode(mode) },
                        color = if (selected) FreshBlueSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (selected) BorderStroke(1.5.dp, FreshBlue) else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${mode.emoji} ${mode.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) FreshBlue else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FreshBlue)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

/**
 * Multi-printer configuration panel supporting Bluetooth, LAN/WiFi TCP, and USB OTG
 * for both Cashier (Struk Pembeli) and Kitchen (Struk Dapur / KOT) printers.
 */
@Composable
fun MultiPrinterConfigCard(
    settings: StoreSettingsEntity,
    multiPrinterSettings: MultiPrinterSettings,
    onUpdateMultiPrinter: (MultiPrinterSettings) -> Unit,
    onNotify: (String) -> Unit
) {
    var editingKitchen by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "🖨️ Multi-Printer (BT / LAN / USB)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Tab switcher: Printer Kasir vs Printer Dapur
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = !editingKitchen,
                    onClick = { editingKitchen = false },
                    label = { Text("🧾 Printer Kasir") },
                    modifier = Modifier.weight(1f).testTag("tab_printer_kasir")
                )
                FilterChip(
                    selected = editingKitchen,
                    onClick = { editingKitchen = true },
                    label = { Text("👨‍🍳 Printer Dapur") },
                    modifier = Modifier.weight(1f).testTag("tab_printer_dapur")
                )
            }

            if (!editingKitchen) {
                PrinterEndpointEditor(
                    roleLabel = "Kasir / Pembeli",
                    config = multiPrinterSettings.cashierPrinter,
                    settings = settings,
                    onConfigChange = { next ->
                        onUpdateMultiPrinter(multiPrinterSettings.copy(cashierPrinter = next))
                    },
                    onNotify = onNotify
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pisahkan Printer Dapur", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Jika nonaktif, tiket dapur akan dicetak lewat printer kasir.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = multiPrinterSettings.separateKitchenFromCashier,
                        onCheckedChange = {
                            onUpdateMultiPrinter(multiPrinterSettings.copy(separateKitchenFromCashier = it))
                        }
                    )
                }

                if (multiPrinterSettings.separateKitchenFromCashier) {
                    PrinterEndpointEditor(
                        roleLabel = "Dapur (KOT)",
                        config = multiPrinterSettings.kitchenPrinter.copy(enabled = true),
                        settings = settings,
                        onConfigChange = { next ->
                            onUpdateMultiPrinter(multiPrinterSettings.copy(kitchenPrinter = next.copy(enabled = true)))
                        },
                        onNotify = onNotify
                    )
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Cetak saat Open Bill", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Kirim tiket otomatis ke dapur saat open bill / tambah menu.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = multiPrinterSettings.autoPrintKitchenOnOrder,
                        onCheckedChange = {
                            onUpdateMultiPrinter(multiPrinterSettings.copy(autoPrintKitchenOnOrder = it))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrinterEndpointEditor(
    roleLabel: String,
    config: PrinterConfig,
    settings: StoreSettingsEntity,
    onConfigChange: (PrinterConfig) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lanHostText by remember(config.lanHost) { mutableStateOf(config.lanHost) }
    var lanPortText by remember(config.lanPort) { mutableStateOf(config.lanPort.toString()) }
    var showBtDialog by remember { mutableStateOf(false) }
    var btDevices by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var showUsbDialog by remember { mutableStateOf(false) }
    var usbDevices by remember { mutableStateOf<List<UsbPrinterInfo>>(emptyList()) }
    var testing by remember { mutableStateOf(false) }

    fun loadBt() {
        EscPosPrinter.getPairedPrinters(context)
            .onSuccess {
                btDevices = it
                showBtDialog = true
            }
            .onFailure { onNotify(it.message ?: "Gagal membaca perangkat Bluetooth.") }
    }

    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) loadBt() else onNotify("Izin Bluetooth diperlukan.")
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Connection type chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PrinterConnectionType.entries.forEach { type ->
                FilterChip(
                    selected = config.connectionType == type,
                    onClick = { onConfigChange(config.copy(connectionType = type)) },
                    label = { Text("${type.emoji} ${type.label}", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Paper width chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = config.paperWidthMm == 58,
                onClick = { onConfigChange(config.copy(paperWidthMm = 58)) },
                label = { Text("58mm (32 kol)") }
            )
            FilterChip(
                selected = config.paperWidthMm == 80,
                onClick = { onConfigChange(config.copy(paperWidthMm = 80)) },
                label = { Text("80mm (48 kol)") }
            )
        }

        when (config.connectionType) {
            PrinterConnectionType.BLUETOOTH -> {
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(config.name.ifBlank { "Belum ada Bluetooth dipilih" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FreshBlue)
                            Text(config.btAddress.ifBlank { "Pasangkan printer di Pengaturan Android" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = FreshBlue)
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !EscPosPrinter.hasBluetoothPermission(context)) {
                            btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            loadBt()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih Printer Bluetooth")
                }
            }

            PrinterConnectionType.LAN -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = lanHostText,
                        onValueChange = {
                            lanHostText = it
                            onConfigChange(config.copy(lanHost = it.trim()))
                        },
                        label = { Text("IP Printer LAN/WiFi") },
                        placeholder = { Text("192.168.1.100") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lanPortText,
                        onValueChange = { raw ->
                            val clean = raw.filter { c -> c.isDigit() }
                            lanPortText = clean
                            val p = clean.toIntOrNull() ?: 9100
                            onConfigChange(config.copy(lanPort = p))
                        },
                        label = { Text("Port") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(88.dp)
                    )
                }
                Surface(color = FreshPinkSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                        Icon(Icons.Rounded.Lan, contentDescription = null, tint = FreshPink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Pastikan HP/Tablet/PC berada di jaringan WiFi/LAN yang sama dengan printer thermal (port standar 9100).",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshPink
                        )
                    }
                }
            }

            PrinterConnectionType.USB -> {
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(config.name.ifBlank { "Belum ada USB OTG dipilih" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FreshBlue)
                            Text(config.usbDeviceName.ifBlank { "Hubungkan kabel USB OTG printer lalu pindai" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Usb, contentDescription = null, tint = FreshBlue)
                    }
                }
                OutlinedButton(
                    onClick = {
                        usbDevices = MultiPrinterManager.getConnectedUsbPrinters(context)
                        showUsbDialog = true
                        if (usbDevices.isEmpty()) {
                            onNotify("Tidak ada printer USB OTG terdeteksi. Pastikan kabel tersambung.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Usb, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pindai Printer USB OTG")
                }
            }
        }

        Button(
            onClick = {
                testing = true
                scope.launch {
                    MultiPrinterManager.printTestPage(context, settings, config, roleLabel)
                        .onSuccess(onNotify)
                        .onFailure { onNotify(it.message ?: "Gagal tes cetak $roleLabel.") }
                    testing = false
                }
            },
            enabled = !testing && config.isConfigured,
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text(if (testing) "Mencetak..." else "Tes Cetak $roleLabel (${config.connectionType.label})")
        }
    }

    if (showBtDialog) {
        AlertDialog(
            onDismissRequest = { showBtDialog = false },
            title = { Text("Pilih Bluetooth ($roleLabel)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (btDevices.isEmpty()) {
                        Text("Belum ada printer Bluetooth terpasang di perangkat ini.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        btDevices.forEach { dev ->
                            Surface(
                                onClick = {
                                    onConfigChange(config.copy(connectionType = PrinterConnectionType.BLUETOOTH, name = dev.name, btAddress = dev.address))
                                    showBtDialog = false
                                    onNotify("✅ Printer $roleLabel diset ke ${dev.name}")
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(dev.name, fontWeight = FontWeight.Bold)
                                    Text(dev.address, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBtDialog = false }) { Text("Tutup") } }
        )
    }

    if (showUsbDialog) {
        AlertDialog(
            onDismissRequest = { showUsbDialog = false },
            title = { Text("Pilih USB OTG ($roleLabel)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (usbDevices.isEmpty()) {
                        Text("Tidak ada perangkat USB terdeteksi. Hubungkan printer lewat kabel OTG lalu pindai ulang.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        usbDevices.forEach { dev ->
                            Surface(
                                onClick = {
                                    MultiPrinterManager.requestUsbPermission(context, dev.deviceName)
                                    onConfigChange(config.copy(connectionType = PrinterConnectionType.USB, name = dev.displayName, usbDeviceName = dev.deviceName))
                                    showUsbDialog = false
                                    onNotify("✅ Printer USB $roleLabel diset ke ${dev.displayName}")
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(dev.displayName, fontWeight = FontWeight.Bold)
                                    Text("VID:${dev.vendorId} PID:${dev.productId} • ${if (dev.hasPermission) "Siap" else "Perlu izin"}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUsbDialog = false }) { Text("Tutup") } }
        )
    }
}
