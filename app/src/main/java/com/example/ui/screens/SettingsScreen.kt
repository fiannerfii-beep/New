package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DisplayMode
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.StoreProfileExtras
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncBadgeState
import com.example.ui.components.MultiPrinterConfigCard
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.ThemeAndFontSelectorContent
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.util.EscPosPrinter
import com.example.util.Formatters
import com.example.util.PairedPrinter
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: StoreSettingsEntity,
    profileExtras: StoreProfileExtras,
    syncState: SyncBadgeState,
    userEmail: String,
    currentTheme: AppTheme,
    currentFont: AppFont,
    displayMode: DisplayMode = DisplayMode.AUTO,
    multiPrinterSettings: MultiPrinterSettings = MultiPrinterSettings(),
    packagesFeatureEnabled: Boolean = true,
    onDisplayModeChange: (DisplayMode) -> Unit = {},
    onUpdateMultiPrinter: (MultiPrinterSettings) -> Unit = {},
    onTogglePackagesFeature: (Boolean) -> Unit = {},
    onThemeChange: (AppTheme) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onSaveSettings: (StoreSettingsEntity) -> Unit,
    onSaveProfileExtras: (StoreProfileExtras) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeName by remember(settings.storeName) { mutableStateOf(settings.storeName) }
    var storeAddress by remember(settings.storeAddress) { mutableStateOf(settings.storeAddress) }
    var storePhone by remember(settings.storePhone) { mutableStateOf(settings.storePhone) }
    var footer by remember(settings.receiptFooter) { mutableStateOf(settings.receiptFooter) }

    var tagline by remember(profileExtras.tagline) { mutableStateOf(profileExtras.tagline) }
    var operatingHours by remember(profileExtras.operatingHours) { mutableStateOf(profileExtras.operatingHours) }
    var instagram by remember(profileExtras.instagram) { mutableStateOf(profileExtras.instagram) }
    var email by remember(profileExtras.email) { mutableStateOf(profileExtras.email) }
    var website by remember(profileExtras.website) { mutableStateOf(profileExtras.website) }
    var npwp by remember(profileExtras.npwp) { mutableStateOf(profileExtras.npwp) }
    var headerNote by remember(profileExtras.receiptHeaderNote) { mutableStateOf(profileExtras.receiptHeaderNote) }
    var showReceiptPreview by remember { mutableStateOf(false) }

    var taxEnabled by remember(settings.taxEnabled) { mutableStateOf(settings.taxEnabled) }
    var taxPercent by remember(settings.taxPercent) { mutableStateOf(settings.taxPercent.toString()) }
    var taxInclusive by remember(settings.taxInclusive) { mutableStateOf(settings.taxInclusive) }
    var globalDiscount by remember(settings.globalDiscountPercent) { mutableStateOf(settings.globalDiscountPercent.toString()) }

    var paperWidthMm by remember(settings.paperWidthMm) { mutableIntStateOf(settings.paperWidthMm) }
    var printerName by remember(settings.printerName) { mutableStateOf(settings.printerName) }
    var printerAddress by remember(settings.printerAddress) { mutableStateOf(settings.printerAddress) }

    var showDevicePicker by remember { mutableStateOf(false) }
    var pairedDevices by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var isTestingPrint by remember { mutableStateOf(false) }

    fun loadPairedPrinters() {
        EscPosPrinter.getPairedPrinters(context)
            .onSuccess { list ->
                pairedDevices = list
                showDevicePicker = true
                if (list.isEmpty()) onNotify("Belum ada printer Bluetooth terpasang di Pengaturan HP.")
            }
            .onFailure { onNotify(it.message ?: "Gagal membaca perangkat Bluetooth.") }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadPairedPrinters()
        else onNotify("Izin Bluetooth diperlukan untuk memilih printer thermal.")
    }

    fun buildCurrentSettings(): StoreSettingsEntity = settings.copy(
        storeName = storeName.trim().ifBlank { "KasirKita Store" },
        storeAddress = storeAddress.trim(),
        storePhone = storePhone.trim(),
        receiptFooter = footer.trim().ifBlank { "Terima kasih telah berbelanja!" },
        taxEnabled = taxEnabled,
        taxPercent = (taxPercent.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
        taxInclusive = taxInclusive,
        globalDiscountPercent = (globalDiscount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
        paperWidthMm = paperWidthMm,
        printerName = printerName,
        printerAddress = printerAddress,
        themeKey = currentTheme.key,
        fontKey = currentFont.key
    )

    fun buildCurrentProfileExtras(): StoreProfileExtras = StoreProfileExtras(
        tagline = tagline.trim(),
        email = email.trim(),
        instagram = instagram.trim(),
        website = website.trim(),
        npwp = npwp.trim(),
        operatingHours = operatingHours.trim(),
        receiptHeaderNote = headerNote.trim()
    )

    fun saveAll() {
        onSaveProfileExtras(buildCurrentProfileExtras())
        onSaveSettings(buildCurrentSettings())
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "⚙️ Pengaturan",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userEmail.ifBlank { "Akun Toko KasirKita" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SyncStatusPill(state = syncState, onClick = onSyncNow)
            }
        }

        // Section 1: Store & Business Identity (Promoted to top for easy editing!)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("🏪 Profil Usaha & Struk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { showReceiptPreview = !showReceiptPreview }) {
                            Text(if (showReceiptPreview) "Tutup Preview" else "Preview Struk", color = FreshBlue)
                        }
                    }
                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        label = { Text("Nama Usaha / Toko *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_store_name_input")
                    )
                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it },
                        label = { Text("Tagline / Slogan Usaha") },
                        placeholder = { Text("cth: Kopi & Roti Hangat Setiap Hari") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storeAddress,
                        onValueChange = { storeAddress = it },
                        label = { Text("Alamat Lengkap Usaha") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_store_address_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = storePhone,
                            onValueChange = { storePhone = it.filter { c -> c.isDigit() || c == '+' } },
                            label = { Text("Telp / WA Usaha") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = operatingHours,
                            onValueChange = { operatingHours = it },
                            label = { Text("Jam Buka") },
                            placeholder = { Text("08:00-22:00") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = instagram,
                            onValueChange = { instagram = it },
                            label = { Text("Instagram / Sosmed") },
                            placeholder = { Text("@namausaha") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = npwp,
                            onValueChange = { npwp = it },
                            label = { Text("NPWP / NIB") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Usaha") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = website,
                            onValueChange = { website = it },
                            label = { Text("Website") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = headerNote,
                        onValueChange = { headerNote = it },
                        label = { Text("Pesan Header Struk (opsional)") },
                        placeholder = { Text("cth: Halal & Higienis • Gratis WiFi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = footer,
                        onValueChange = { footer = it },
                        label = { Text("Pesan Footer Struk") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showReceiptPreview) {
                        Surface(
                            color = FreshBlueSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Pratinjau Struk Thermal (${paperWidthMm}mm)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FreshBlue
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = Formatters.formatReceiptPreviewSample(
                                        buildCurrentSettings(),
                                        buildCurrentProfileExtras()
                                    ),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = if (paperWidthMm >= 80) 9.sp else 10.sp,
                                    lineHeight = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { saveAll() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_business_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan Identitas Usaha", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section 2: Tampilan Mode Layar (Auto / HP Android / Tablet / PC) + Tema & Font
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "🖥️ Mode Tampilan Perangkat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pilih tata letak yang paling nyaman untuk HP Android, Tablet, atau PC Desktop.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        DisplayMode.entries.forEach { mode ->
                            FilterChip(
                                selected = displayMode == mode,
                                onClick = { onDisplayModeChange(mode) },
                                label = { Text("${mode.emoji} ${mode.shortLabel}", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("settings_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🎁 Tampilkan Menu Paket Hemat", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("ON/OFF cepat menu bundling di layar Kasir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = packagesFeatureEnabled,
                            onCheckedChange = onTogglePackagesFeature,
                            modifier = Modifier.testTag("settings_toggle_paket_hemat")
                        )
                    }
                }
            }
        }

        // Section 3: Tampilan Tema Warna & Font (Live Preview)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "🎨 Tampilan: Tema & Font",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    ThemeAndFontSelectorContent(
                        currentTheme = currentTheme,
                        currentFont = currentFont,
                        onSelectTheme = onThemeChange,
                        onSelectFont = onFontChange
                    )
                }
            }
        }

        // Section 4: Multi-Printer (Bluetooth, LAN/WiFi, USB OTG) for Kasir & Dapur
        item {
            MultiPrinterConfigCard(
                settings = buildCurrentSettings(),
                multiPrinterSettings = multiPrinterSettings,
                onUpdateMultiPrinter = { updated ->
                    onUpdateMultiPrinter(updated)
                    if (updated.cashierPrinter.paperWidthMm != paperWidthMm) {
                        paperWidthMm = updated.cashierPrinter.paperWidthMm
                    }
                    if (updated.cashierPrinter.btAddress.isNotBlank()) {
                        printerName = updated.cashierPrinter.name
                        printerAddress = updated.cashierPrinter.btAddress
                    }
                },
                onNotify = onNotify
            )
        }

        // Section 2: Tax & Global Discount Settings
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Percent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("🏷️ Pajak (PPN) & Diskon Fleksibel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aktifkan Pajak / PPN", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Otomatis dihitung pada checkout kasir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
                    }

                    if (taxEnabled) {
                        OutlinedTextField(
                            value = taxPercent,
                            onValueChange = { taxPercent = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Tarif Pajak (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Harga Sudah Termasuk Pajak", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Inklusif (tidak menambah total tagihan)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
                        }
                    }

                    OutlinedTextField(
                        value = globalDiscount,
                        onValueChange = { globalDiscount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Diskon Promo Global (%)") },
                        supportingText = { Text("Berlaku otomatis pada semua produk selain diskon per item & member.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Save Settings CTA
        item {
            Button(
                onClick = { saveAll() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan Semua Pengaturan", fontWeight = FontWeight.Bold)
            }
        }

        // Cloud Sync & Account
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Sinkronisasi Cloud Otomatis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${syncState.pendingCount} antrean lokal • ${syncState.lastSyncLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onSyncNow, modifier = Modifier.weight(1f)) {
                            Text("Sinkron Sekarang")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.weight(1f).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Keluar Akun")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showDevicePicker) {
        AlertDialog(
            onDismissRequest = { showDevicePicker = false },
            title = { Text("Pilih Printer Bluetooth") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pairedDevices.isEmpty()) {
                        Text(
                            "Tidak ada perangkat terpasang. Buka Pengaturan Bluetooth Android dan pasangkan printer thermal Anda terlebih dahulu.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        pairedDevices.forEach { dev ->
                            Surface(
                                onClick = {
                                    printerName = dev.name
                                    printerAddress = dev.address
                                    showDevicePicker = false
                                    onSaveSettings(buildCurrentSettings().copy(printerName = dev.name, printerAddress = dev.address))
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(dev.name, fontWeight = FontWeight.Bold)
                                    Text(dev.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDevicePicker = false }) { Text("Tutup") }
            }
        )
    }
}
