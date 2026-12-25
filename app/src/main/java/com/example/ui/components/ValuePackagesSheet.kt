package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductEntity
import com.example.data.model.ValuePackage
import com.example.data.model.ValuePackageItem
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkSoft
import com.example.util.Formatters

/**
 * Manager sheet for "Paket Hemat" (Value Combo Deals):
 * - Master ON/OFF switch for the entire Paket Hemat menu on Cashier
 * - Individual ON/OFF switch per package
 * - Add / Edit / Delete bundle packages with automatic savings calculation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValuePackagesManagerSheet(
    packages: List<ValuePackage>,
    products: List<ProductEntity>,
    packagesFeatureEnabled: Boolean,
    onToggleFeatureEnabled: (Boolean) -> Unit,
    onTogglePackageEnabled: (packageId: String, enabled: Boolean) -> Unit,
    onSavePackage: (ValuePackage) -> Unit,
    onDeletePackage: (packageId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingPkg by remember { mutableStateOf<ValuePackage?>(null) }
    var showEditor by remember { mutableStateOf(false) }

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
                        text = "🎁 Kelola Paket Hemat",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Buat menu bundling, hapus, atau aktif/nonaktifkan kapan saja.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Master Feature ON/OFF Switch
            Surface(
                color = if (packagesFeatureEnabled) FreshBlueSoft else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (packagesFeatureEnabled) "Menu Paket Hemat: AKTIF (ON)" else "Menu Paket Hemat: NONAKTIF (OFF)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (packagesFeatureEnabled) FreshBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (packagesFeatureEnabled)
                                "Ditampilkan di layar Kasir untuk pemesanan cepat."
                            else
                                "Disembunyikan dari Kasir. Data paket tetap tersimpan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = packagesFeatureEnabled,
                        onCheckedChange = onToggleFeatureEnabled,
                        modifier = Modifier.testTag("toggle_paket_hemat_master")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = {
                    editingPkg = null
                    showEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_paket_hemat_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah Paket Hemat Baru", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            if (packages.isEmpty()) {
                Text(
                    text = "Belum ada Paket Hemat. Klik tombol di atas untuk membuat paket combo pertama Anda!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(packages, key = { it.id }) { pkg ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (pkg.enabled) FreshPink.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${pkg.emoji} ${pkg.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (pkg.savingsAmount > 0) {
                                            Surface(
                                                color = EmeraldContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Hemat ${Formatters.rupiahCompact(pkg.savingsAmount)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldOnContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    val desc = pkg.contentsSummary.ifBlank { pkg.description }
                                    if (desc.isNotBlank()) {
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (pkg.normalTotal > pkg.bundlePrice) {
                                            Text(
                                                text = Formatters.rupiah(pkg.normalTotal),
                                                style = MaterialTheme.typography.labelSmall,
                                                textDecoration = TextDecoration.LineThrough,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = Formatters.rupiah(pkg.bundlePrice),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FreshPink
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = pkg.enabled,
                                        onCheckedChange = { onTogglePackageEnabled(pkg.id, it) }
                                    )
                                    IconButton(onClick = {
                                        editingPkg = pkg
                                        showEditor = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Paket", tint = FreshBlue, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeletePackage(pkg.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Paket", tint = ErrorRed, modifier = Modifier.size(18.dp))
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

    if (showEditor) {
        ValuePackageEditorDialog(
            initial = editingPkg,
            products = products,
            onSave = { saved ->
                onSavePackage(saved)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ValuePackageEditorDialog(
    initial: ValuePackage?,
    products: List<ProductEntity>,
    onSave: (ValuePackage) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var bundlePriceText by remember(initial) {
        mutableStateOf(if ((initial?.bundlePrice ?: 0.0) > 0) initial!!.bundlePrice.toLong().toString() else "")
    }
    var selectedEmoji by remember(initial) { mutableStateOf(initial?.emoji ?: "🍱") }
    var enabled by remember(initial) { mutableStateOf(initial?.enabled ?: true) }
    val selectedItems = remember(initial) {
        mutableStateListOf<ValuePackageItem>().apply {
            if (initial != null) addAll(initial.items)
        }
    }

    val normalTotal = selectedItems.sumOf { it.normalUnitPrice * it.quantity }
    val bundlePrice = bundlePriceText.toDoubleOrNull() ?: 0.0
    val savings = (normalTotal - bundlePrice).coerceAtLeast(0.0)
    val emojis = listOf("🍱", "🍔", "☕", "🍜", "🍕", "🥗", "🎁", "⭐")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "➕ Tambah Paket Hemat" else "✏️ Edit Paket Hemat", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Paket *") },
                    placeholder = { Text("cth: Paket Hemat Berdua") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("paket_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Keterangan / Isi Singkat") },
                    placeholder = { Text("cth: Nasi Goreng + Es Teh + Kerupuk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    emojis.forEach { emoji ->
                        FilterChip(
                            selected = selectedEmoji == emoji,
                            onClick = { selectedEmoji = emoji },
                            label = { Text(emoji) }
                        )
                    }
                }
                OutlinedTextField(
                    value = bundlePriceText,
                    onValueChange = { bundlePriceText = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Paket Hemat (Rp) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("paket_price_input")
                )

                if (products.isNotEmpty()) {
                    Text(
                        text = "Pilih Produk Isi Paket (opsional):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        products.take(12).forEach { prod ->
                            val existing = selectedItems.firstOrNull { it.productId == prod.id }
                            FilterChip(
                                selected = existing != null,
                                onClick = {
                                    if (existing != null) {
                                        selectedItems.remove(existing)
                                    } else {
                                        selectedItems.add(
                                            ValuePackageItem(
                                                productId = prod.id,
                                                productName = prod.name,
                                                quantity = 1,
                                                normalUnitPrice = prod.sellPrice,
                                                unitCostPrice = prod.costPrice
                                            )
                                        )
                                    }
                                },
                                label = { Text(prod.name, maxLines = 1) }
                            )
                        }
                    }

                    if (selectedItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            selectedItems.forEachIndexed { idx, item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${item.productName} (${Formatters.rupiahCompact(item.normalUnitPrice)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            if (item.quantity <= 1) selectedItems.removeAt(idx)
                                            else selectedItems[idx] = item.copy(quantity = item.quantity - 1)
                                        }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(16.dp))
                                        }
                                        Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                        IconButton(onClick = {
                                            selectedItems[idx] = item.copy(quantity = item.quantity + 1)
                                        }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (normalTotal > 0.0) {
                    Surface(
                        color = if (savings > 0) EmeraldContainer else FreshPinkSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Harga Normal: ${Formatters.rupiah(normalTotal)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (savings > 0) EmeraldOnContainer else FreshPink
                            )
                            Text(
                                text = if (savings > 0) "Pelanggan Hemat: ${Formatters.rupiah(savings)}" else "Atur harga paket lebih murah agar hemat",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (savings > 0) EmeraldOnContainer else FreshPink
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pkg = (initial ?: ValuePackage(name = "", bundlePrice = 0.0)).copy(
                        name = name.trim(),
                        description = description.trim(),
                        emoji = selectedEmoji,
                        items = selectedItems.toList(),
                        bundlePrice = bundlePrice,
                        enabled = enabled
                    )
                    onSave(pkg)
                },
                enabled = name.isNotBlank() && bundlePrice > 0.0,
                modifier = Modifier.testTag("save_paket_hemat_button")
            ) {
                Text("Simpan Paket")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
