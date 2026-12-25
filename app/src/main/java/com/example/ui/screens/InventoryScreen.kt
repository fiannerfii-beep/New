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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MonthlyMovementPoint
import com.example.data.model.MovementType
import com.example.data.model.ProductEntity
import com.example.data.model.StockMovementEntity
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.ManageCategoriesDialog
import com.example.ui.components.MonthlyMovementGroupedBarChart
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.util.Formatters

@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    movements: List<StockMovementEntity>,
    monthlyPoints: List<MonthlyMovementPoint>,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveProduct: (
        existingId: String,
        sku: String,
        name: String,
        category: String,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        discountPercent: Double,
        stock: Int,
        minStock: Int
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onAdjustStock: (ProductEntity, MovementType, Int, Double, String) -> Unit,
    onUpdateMovement: (StockMovementEntity, MovementType, Int, Double, String, String) -> Unit,
    onDeleteMovement: (StockMovementEntity, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var editingMovement by remember { mutableStateOf<StockMovementEntity?>(null) }
    var deletingMovement by remember { mutableStateOf<StockMovementEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📦 Stok & Inventaris",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${products.size} produk • Aset HPP ${Formatters.rupiahCompact(products.sumOf { it.costPrice * it.stock })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showManageCategories = true },
                    modifier = Modifier.testTag("inventory_manage_categories_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kategori")
                }
            }

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("🛍️ Produk & Stok") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("🔄 Keluar / Masuk") }
                )
            }

            if (selectedTab == 0) {
                if (products.isEmpty()) {
                    EmptyStateIllustrated(
                        drawableRes = R.drawable.img_empty_cart,
                        title = "Belum Ada Produk",
                        subtitle = "Tambahkan produk beserta HPP, harga jual, diskon, dan stok minimum untuk memantau laba rugi otomatis.",
                        action = {
                            Button(
                                onClick = {
                                    editingProduct = null
                                    showProductDialog = true
                                }
                            ) { Text("Tambah Produk") }
                        }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(products, key = { it.id }) { prod ->
                            InventoryProductRow(
                                product = prod,
                                onAdjust = { adjustTarget = prod },
                                onEdit = {
                                    editingProduct = prod
                                    showProductDialog = true
                                },
                                onDelete = { onDeleteProduct(prod.id) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Grafik Barang Masuk & Keluar (6 Bulan)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ringkasan unit masuk (supplier) vs keluar (penjualan/manual)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                MonthlyMovementGroupedBarChart(points = monthlyPoints)
                            }
                        }
                    }

                    item {
                        Text(
                            text = "📋 Riwayat Mutasi Stok (${movements.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (movements.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada riwayat barang masuk atau keluar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(movements.take(50), key = { it.id }) { mov ->
                            val isIn = mov.movementType == MovementType.IN.name
                            val isOut = mov.movementType == MovementType.OUT.name
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        isIn -> EmeraldContainer
                                                        isOut -> ErrorContainer
                                                        else -> AmberContainer
                                                    }
                                                )
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isIn -> Icons.Rounded.ArrowDownward
                                                    isOut -> Icons.Rounded.ArrowUpward
                                                    else -> Icons.Rounded.SwapVert
                                                },
                                                contentDescription = mov.movementType,
                                                tint = when {
                                                    isIn -> EmeraldOnContainer
                                                    isOut -> ErrorRed
                                                    else -> AmberOnContainer
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mov.productName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${mov.note.ifBlank { MovementType.safeValueOf(mov.movementType).label }} • ${Formatters.formatDateTime(mov.createdAtMillis)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = when {
                                                isIn -> "+${mov.quantity}"
                                                isOut -> "-${mov.quantity}"
                                                else -> "=${mov.quantity}"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isIn -> EmeraldOnContainer
                                                isOut -> ErrorRed
                                                else -> AmberOnContainer
                                            }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val refLabel = buildString {
                                            append(
                                                when {
                                                    isIn -> "📥 Masuk"
                                                    isOut -> "📤 Keluar"
                                                    else -> "⚖️ Atur"
                                                }
                                            )
                                            if (mov.reference.isNotBlank()) append(" • Ref: ${mov.reference}")
                                            if (mov.unitCost > 0) append(" • ${Formatters.rupiahCompact(mov.unitCost)}/u")
                                        }
                                        Text(
                                            text = refLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row {
                                            IconButton(
                                                onClick = { editingMovement = mov },
                                                modifier = Modifier.testTag("edit_movement_${mov.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = "Edit Mutasi Stok",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { deletingMovement = mov },
                                                modifier = Modifier.testTag("delete_movement_${mov.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus Mutasi Stok",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showProductDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_product_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Produk")
            }
        }
    }

    if (showProductDialog) {
        ProductFormDialog(
            initial = editingProduct,
            categories = categories,
            onOpenManageCategories = { showManageCategories = true },
            onSave = { sku, name, cat, unit, cost, sell, disc, stock, minStock ->
                onSaveProduct(
                    editingProduct?.id.orEmpty(),
                    sku, name, cat, unit, cost, sell, disc, stock, minStock
                )
                showProductDialog = false
            },
            onDismiss = { showProductDialog = false }
        )
    }

    if (showManageCategories) {
        ManageCategoriesDialog(
            categories = categories,
            products = products,
            onAddCategory = onAddCategory,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showManageCategories = false }
        )
    }

    if (adjustTarget != null) {
        val target = adjustTarget!!
        StockAdjustDialog(
            product = target,
            onConfirm = { type, qty, cost, note ->
                onAdjustStock(target, type, qty, cost, note)
                adjustTarget = null
            },
            onDismiss = { adjustTarget = null }
        )
    }

    if (editingMovement != null) {
        val targetMov = editingMovement!!
        EditStockMovementDialog(
            movement = targetMov,
            onConfirm = { newType, newQty, newCost, newNote, newRef ->
                onUpdateMovement(targetMov, newType, newQty, newCost, newNote, newRef)
                editingMovement = null
            },
            onDismiss = { editingMovement = null }
        )
    }

    if (deletingMovement != null) {
        val targetMov = deletingMovement!!
        DeleteMovementConfirmDialog(
            movement = targetMov,
            onConfirm = { revertStock ->
                onDeleteMovement(targetMov, revertStock)
                deletingMovement = null
            },
            onDismiss = { deletingMovement = null }
        )
    }
}

@Composable
private fun InventoryProductRow(
    product: ProductEntity,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isLow = product.stock <= product.minStock
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (product.discountPercent > 0) {
                            Surface(color = AmberContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "-${Formatters.percent(product.discountPercent)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberOnContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${product.sku} • ${product.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (isLow) ErrorContainer else EmeraldContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${product.stock} ${product.unit}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isLow) ErrorRed else EmeraldOnContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Jual: ${Formatters.rupiah(product.sellPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "HPP: ${Formatters.rupiah(product.costPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onAdjust) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Atur Stok", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Produk")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Produk", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductFormDialog(
    initial: ProductEntity?,
    categories: List<String>,
    onOpenManageCategories: () -> Unit,
    onSave: (String, String, String, String, Double, Double, Double, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty().ifBlank { categories.firstOrNull() ?: "Umum" }) }
    var unit by remember { mutableStateOf(initial?.unit.orEmpty().ifBlank { "pcs" }) }
    var cost by remember { mutableStateOf(initial?.costPrice?.toLong()?.toString().orEmpty()) }
    var sell by remember { mutableStateOf(initial?.sellPrice?.toLong()?.toString().orEmpty()) }
    var discount by remember { mutableStateOf(initial?.discountPercent?.let { if (it > 0) it.toString() else "" }.orEmpty()) }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "10") }
    var minStock by remember { mutableStateOf(initial?.minStock?.toString() ?: "5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Produk" else "Edit Produk") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Produk *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Sub Kategori") }, singleLine = true)
                if (categories.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category.equals(cat, ignoreCase = true),
                                onClick = { category = cat },
                                label = { Text(cat, maxLines = 1) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = onOpenManageCategories,
                            label = { Text("+ Kelola") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cost, onValueChange = { cost = it.filter { c -> c.isDigit() } },
                        label = { Text("HPP (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sell, onValueChange = { sell = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga Jual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Diskon Produk (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock, onValueChange = { stock = it.filter { c -> c.isDigit() } },
                        label = { Text("Stok") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStock, onValueChange = { minStock = it.filter { c -> c.isDigit() } },
                        label = { Text("Stok Min.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        sku,
                        name,
                        category,
                        unit,
                        cost.toDoubleOrNull() ?: 0.0,
                        sell.toDoubleOrNull() ?: 0.0,
                        discount.toDoubleOrNull() ?: 0.0,
                        stock.toIntOrNull() ?: 0,
                        minStock.toIntOrNull() ?: 5
                    )
                },
                enabled = name.isNotBlank() && (sell.toDoubleOrNull() ?: 0.0) >= 0.0
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun StockAdjustDialog(
    product: ProductEntity,
    onConfirm: (MovementType, Int, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(MovementType.IN) }
    var qtyText by remember { mutableStateOf("10") }
    var unitCostText by remember { mutableStateOf(product.costPrice.toLong().toString()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mutasi Stok: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Stok saat ini: ${product.stock} ${product.unit}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MovementType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = {
                                Text(
                                    when (t) {
                                        MovementType.IN -> "Masuk"
                                        MovementType.OUT -> "Keluar"
                                        MovementType.ADJUST -> "Atur"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text(if (type == MovementType.ADJUST) "Stok Baru" else "Jumlah Unit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                if (type == MovementType.IN) {
                    OutlinedTextField(
                        value = unitCostText,
                        onValueChange = { unitCostText = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga Beli / HPP per unit (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan (supplier / alasan)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        type,
                        qtyText.toIntOrNull() ?: 0,
                        unitCostText.toDoubleOrNull() ?: product.costPrice,
                        note
                    )
                },
                enabled = (qtyText.toIntOrNull() ?: 0) > 0
            ) {
                Text("Catat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EditStockMovementDialog(
    movement: StockMovementEntity,
    onConfirm: (MovementType, Int, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(MovementType.safeValueOf(movement.movementType)) }
    var qtyText by remember { mutableStateOf(movement.quantity.toString()) }
    var unitCostText by remember { mutableStateOf(movement.unitCost.toLong().toString()) }
    var note by remember { mutableStateOf(movement.note) }
    var reference by remember { mutableStateOf(movement.reference) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("✏️ Edit Mutasi Stok") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = movement.productName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Stok produk akan otomatis disesuaikan sesuai selisih perubahan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MovementType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = {
                                Text(
                                    when (t) {
                                        MovementType.IN -> "📥 Masuk"
                                        MovementType.OUT -> "📤 Keluar"
                                        MovementType.ADJUST -> "⚖️ Atur"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Jumlah Unit *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_movement_qty_input")
                )
                OutlinedTextField(
                    value = unitCostText,
                    onValueChange = { unitCostText = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga / HPP per unit (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan / Alasan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("No. Referensi / Nota (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        type,
                        qtyText.toIntOrNull() ?: 0,
                        unitCostText.toDoubleOrNull() ?: 0.0,
                        note.trim(),
                        reference.trim()
                    )
                },
                enabled = (qtyText.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.testTag("confirm_edit_movement_button")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun DeleteMovementConfirmDialog(
    movement: StockMovementEntity,
    onConfirm: (revertStock: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var revertStock by remember { mutableStateOf(true) }
    val typeLabel = MovementType.safeValueOf(movement.movementType).label

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🗑️ Hapus Riwayat Mutasi?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hapus catatan $typeLabel sebanyak ${movement.quantity} unit untuk \"${movement.productName}\"?",
                    style = MaterialTheme.typography.bodyMedium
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
                                text = "Sesuaikan stok produk",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Otomatis kembalikan dampak jumlah stok ke produk.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = revertStock, onCheckedChange = { revertStock = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(revertStock) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ErrorRed),
                modifier = Modifier.testTag("confirm_delete_movement_button")
            ) {
                Text("Hapus")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
