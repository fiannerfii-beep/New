package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.CustomerEntity
import com.example.data.model.DisplayMode
import com.example.data.model.MemberTier
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.OpenBill
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.ParkedOrder
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncBadgeState
import com.example.data.model.TransactionEntity
import com.example.data.model.ValuePackage
import com.example.ui.components.CloseShiftDialog
import com.example.ui.components.CustomItemDialog
import com.example.ui.components.DisplayModeSwitchButton
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.ItemDiscountDialog
import com.example.ui.components.ManageCategoriesDialog
import com.example.ui.components.OpenBillsSheet
import com.example.ui.components.OpenShiftDialog
import com.example.ui.components.ParkedOrdersSheet
import com.example.ui.components.QuickCashExpenseDialog
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.TodayHistoryBottomSheet
import com.example.ui.components.ValuePackagesManagerSheet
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
import com.example.util.ReceiptShareHelper
import com.example.viewmodel.CartTotals
import com.example.viewmodel.LiveShiftSnapshot

@Composable
fun PosCashierScreen(
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    cart: List<CartItem>,
    cartTotals: CartTotals,
    selectedCustomer: CustomerEntity?,
    manualDiscount: Double,
    settings: StoreSettingsEntity,
    syncState: SyncBadgeState,
    nextOrderNumber: String,
    todayTransactions: List<TransactionEntity>,
    parkedOrders: List<ParkedOrder>,
    liveShiftSnapshot: LiveShiftSnapshot?,
    categories: List<String>,
    displayMode: DisplayMode = DisplayMode.AUTO,
    effectiveMode: DisplayMode = DisplayMode.ANDROID,
    multiPrinterSettings: MultiPrinterSettings = MultiPrinterSettings(),
    openBills: List<OpenBill> = emptyList(),
    activeOpenBillId: String? = null,
    activeKdsCount: Int = 0,
    valuePackages: List<ValuePackage> = emptyList(),
    packagesFeatureEnabled: Boolean = true,
    onDisplayModeChange: (DisplayMode) -> Unit = {},
    onCreateOpenBill: (tableOrGuest: String, note: String, sendToKitchen: Boolean) -> Unit = { _, _, _ -> },
    onEditOpenBill: (OpenBill) -> Unit = {},
    onSaveOpenBillUpdates: () -> Unit = {},
    onCancelOpenBillEdit: () -> Unit = {},
    onLoadOpenBillForClose: (OpenBill) -> Unit = {},
    onDeleteOpenBill: (String) -> Unit = {},
    onTogglePackagesFeature: (Boolean) -> Unit = {},
    onTogglePackageEnabled: (String, Boolean) -> Unit = { _, _ -> },
    onSavePackage: (ValuePackage) -> Unit = {},
    onDeletePackage: (String) -> Unit = {},
    onAddPackageToCart: (ValuePackage) -> Unit = {},
    onNavigateKds: () -> Unit = {},
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onParkCart: (label: String) -> Unit,
    onResumeParkedOrder: (orderId: String) -> Unit,
    onDeleteParkedOrder: (orderId: String) -> Unit,
    onAddCustomItem: (name: String, sellPrice: Double, costPrice: Double, qty: Int, discountPct: Double) -> Unit,
    onUpdateItemDiscount: (productId: String, extraDiscountPct: Double) -> Unit,
    onQuickExpense: (title: String, category: String, amount: Double, note: String, paidFromDrawer: Boolean) -> Unit,
    onOpenShift: (cashierName: String, openingCash: Double, notes: String) -> Unit,
    onCloseShift: (actualCash: Double, notes: String) -> Unit,
    onOpenReceipt: (TransactionEntity) -> Unit,
    onNotify: (String) -> Unit,
    onSyncClick: () -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onSelectCustomer: (CustomerEntity?) -> Unit,
    onSetManualDiscount: (Double) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: (PaymentMethod, Double, String, String) -> Unit,
    onNavigateInventory: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var stockFilter by remember { mutableStateOf("Semua") } // Semua, Tersedia, Promo, Menipis
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }
    var showTodayHistory by remember { mutableStateOf(false) }
    var showParkedSheet by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }
    var showOpenShiftDialog by remember { mutableStateOf(false) }
    var showCloseShiftDialog by remember { mutableStateOf(false) }
    var showOpenBillsSheet by remember { mutableStateOf(false) }
    var showPackagesSheet by remember { mutableStateOf(false) }
    var discountTargetItem by remember { mutableStateOf<CartItem?>(null) }

    val activeOpenBill = remember(openBills, activeOpenBillId) {
        activeOpenBillId?.let { id -> openBills.firstOrNull { it.id == id } }
    }
    val enabledPackages = remember(valuePackages, packagesFeatureEnabled) {
        if (packagesFeatureEnabled) valuePackages.filter { it.enabled } else emptyList()
    }
    val isSplitPane = effectiveMode == DisplayMode.TABLET || effectiveMode == DisplayMode.PC

    // Shared quick payment & nominal state visible directly on Cashier screen and synced into Checkout sheet
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var paidCashText by remember { mutableStateOf("") }
    LaunchedEffect(cartTotals.grandTotal) {
        if (cartTotals.grandTotal > 0.0) {
            val currentVal = paidCashText.toDoubleOrNull() ?: 0.0
            if (currentVal <= 0.0 || currentVal < cartTotals.grandTotal) {
                paidCashText = cartTotals.grandTotal.toLong().toString()
            }
        } else {
            paidCashText = ""
        }
    }

    val filterCategories = remember(categories) {
        listOf("Semua") + categories
    }
    LaunchedEffect(categories) {
        if (selectedCategory != "Semua" && selectedCategory !in categories) {
            selectedCategory = "Semua"
        }
    }

    val filtered = remember(products, searchQuery, selectedCategory, stockFilter) {
        products.filter { prod ->
            val matchStock = when (stockFilter) {
                "Tersedia" -> prod.stock > 0
                "Promo" -> prod.discountPercent > 0.0
                "Menipis" -> prod.stock <= prod.minStock
                else -> true
            }
            prod.active &&
                matchStock &&
                (selectedCategory == "Semua" || prod.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    prod.name.contains(searchQuery, ignoreCase = true) ||
                    prod.sku.contains(searchQuery, ignoreCase = true))
        }
    }
    val cartQtyMap = remember(cart) { cart.associate { it.product.id to it.quantity } }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header with live Order Number + Display Mode Switch + Sync Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🛒 Kasir POS",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "🖨️ ${multiPrinterSettings.cashierPrinter.connectionType.label} ${settings.paperWidthMm}mm • " +
                            if (settings.taxEnabled) "PPN ${Formatters.percent(settings.taxPercent)}" else "Tanpa Pajak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DisplayModeSwitchButton(
                    currentMode = displayMode,
                    onSelectMode = onDisplayModeChange
                )
                SyncStatusPill(state = syncState, onClick = onSyncClick)
            }

            // Active Open Bill Editing Banner
            if (activeOpenBill != null) {
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🍽️ Edit Open Bill: ${activeOpenBill.tableOrGuest}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldOnContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tambah menu lalu klik Simpan (tambahan dikirim ke Dapur).",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOnContainer.copy(alpha = 0.85f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = onCancelOpenBillEdit) {
                                Text("Batal", color = ErrorRed)
                            }
                            Button(onClick = onSaveOpenBillUpdates) {
                                Text("Update")
                            }
                        }
                    }
                }
            }

            // Live Sequential Order Number & Today's History Quick Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            ) {
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pos_order_number_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "No. Order:",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshBlue
                        )
                        Text(
                            text = "#$nextOrderNumber",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FreshBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { showTodayHistory = true },
                    color = FreshPinkSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pos_today_history_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = "Riwayat Transaksi Hari Ini",
                            tint = FreshPink,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Riwayat (${todayTransactions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FreshPink,
                            maxLines = 1
                        )
                    }
                }
            }

            // Complete POS Cashier Quick Menu Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                item(key = "menu_open_bill") {
                    PosQuickMenuPill(
                        label = if (openBills.isNotEmpty()) "📋 Open Bill (${openBills.size})" else "📋 Open Bill",
                        highlighted = openBills.isNotEmpty(),
                        onClick = { showOpenBillsSheet = true },
                        testTag = "pos_open_bill_button"
                    )
                }
                item(key = "menu_kds") {
                    PosQuickMenuPill(
                        label = if (activeKdsCount > 0) "👨‍🍳 Dapur ($activeKdsCount)" else "👨‍🍳 Dapur",
                        highlighted = activeKdsCount > 0,
                        onClick = onNavigateKds,
                        testTag = "pos_kds_shortcut_button"
                    )
                }
                item(key = "menu_paket_hemat") {
                    PosQuickMenuPill(
                        label = if (packagesFeatureEnabled) "🎁 Paket Hemat" else "🎁 Paket (OFF)",
                        highlighted = packagesFeatureEnabled && enabledPackages.isNotEmpty(),
                        onClick = { showPackagesSheet = true },
                        testTag = "pos_paket_hemat_button"
                    )
                }
                item(key = "menu_hold") {
                    PosQuickMenuPill(
                        label = if (parkedOrders.isNotEmpty()) "⏸️ Tahan (${parkedOrders.size})" else "⏸️ Tahan Bill",
                        highlighted = parkedOrders.isNotEmpty(),
                        onClick = { showParkedSheet = true },
                        testTag = "pos_hold_bill_button"
                    )
                }
                item(key = "menu_custom_item") {
                    PosQuickMenuPill(
                        label = "➕ Item Manual",
                        highlighted = false,
                        onClick = { showCustomItemDialog = true },
                        testTag = "pos_custom_item_button"
                    )
                }
                item(key = "menu_quick_expense") {
                    PosQuickMenuPill(
                        label = "💸 Kas Keluar",
                        highlighted = false,
                        onClick = { showQuickExpenseDialog = true },
                        testTag = "pos_quick_expense_button"
                    )
                }
                item(key = "menu_shift") {
                    val isShiftOpen = liveShiftSnapshot != null
                    PosQuickMenuPill(
                        label = if (isShiftOpen) "🟢 Tutup Shift" else "🔐 Buka Shift",
                        highlighted = isShiftOpen,
                        onClick = {
                            if (isShiftOpen) showCloseShiftDialog = true else showOpenShiftDialog = true
                        },
                        testTag = "pos_shift_menu_button"
                    )
                }
                item(key = "menu_store_settings") {
                    PosQuickMenuPill(
                        label = "⚙️ Profil Usaha",
                        highlighted = false,
                        onClick = onNavigateSettings,
                        testTag = "pos_store_settings_button"
                    )
                }
            }

            // Search + Member Quick Select Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari produk / SKU...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pos_search_input")
                )
                Surface(
                    onClick = { showCustomerPicker = true },
                    color = if (selectedCustomer != null) AmberContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("pos_member_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedCustomer != null) Icons.Rounded.Badge else Icons.Rounded.PersonAdd,
                            contentDescription = "Pilih Member",
                            tint = if (selectedCustomer != null) AmberOnContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (selectedCustomer != null) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "-${Formatters.percent(selectedCustomer.discountPercent)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberOnContainer
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Category Chips + Sub-Category Manage button
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(filterCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
                item(key = "manage_categories_chip") {
                    FilterChip(
                        selected = false,
                        onClick = { showManageCategories = true },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = FreshPink,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("+ / Hapus", color = FreshPink, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("pos_manage_categories_chip")
                    )
                }
            }

            // Quick Stock Status Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            ) {
                val stockFilters = listOf(
                    "Semua" to "Semua",
                    "Tersedia" to "✅ Tersedia",
                    "Promo" to "🏷️ Promo",
                    "Menipis" to "⚠️ Menipis"
                )
                items(stockFilters, key = { it.first }) { (key, label) ->
                    Surface(
                        onClick = { stockFilter = key },
                        color = if (stockFilter == key) FreshBlueSoft else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(50.dp),
                        tonalElevation = if (stockFilter == key) 0.dp else 1.dp,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (stockFilter == key) FontWeight.Bold else FontWeight.Medium,
                            color = if (stockFilter == key) FreshBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Live Paket Hemat (Value Combo Deals) Strip when ON
            if (enabledPackages.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                ) {
                    items(enabledPackages, key = { it.id }) { pkg ->
                        Surface(
                            onClick = { onAddPackageToCart(pkg) },
                            color = FreshPinkSoft,
                            border = BorderStroke(1.dp, FreshPink.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("paket_card_${pkg.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(pkg.emoji, style = MaterialTheme.typography.titleMedium)
                                Column {
                                    Text(
                                        text = pkg.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FreshPink,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = Formatters.rupiah(pkg.bundlePrice) +
                                            if (pkg.savingsAmount > 0) " • Hemat ${Formatters.rupiahCompact(pkg.savingsAmount)}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Product Grid
            if (filtered.isEmpty()) {
                EmptyStateIllustrated(
                    drawableRes = R.drawable.img_empty_cart,
                    title = if (products.isEmpty()) "Katalog Produk Kosong" else "Produk Tidak Ditemukan",
                    subtitle = if (products.isEmpty())
                        "Tambahkan produk pertamamu di tab Stok untuk mulai bertransaksi di kasir."
                    else "Coba ubah kata kunci pencarian atau pilih kategori lain.",
                    action = if (products.isEmpty()) {
                        {
                            Button(onClick = onNavigateInventory) {
                                Text("Tambah Produk Pertama")
                            }
                        }
                    } else null
                )
            } else {
                val gridMinSize = when (effectiveMode) {
                    DisplayMode.PC -> 136.dp
                    DisplayMode.TABLET -> 148.dp
                    else -> 152.dp
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = gridMinSize),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = if (!isSplitPane && cart.isNotEmpty()) 218.dp else 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { product ->
                        val qty = cartQtyMap[product.id] ?: 0
                        PosProductCard(
                            product = product,
                            inCartQty = qty,
                            onAdd = { onAddToCart(product) },
                            onIncrement = { onUpdateCartQty(product.id, 1) },
                            onDecrement = { onUpdateCartQty(product.id, -1) }
                        )
                    }
                }
            }
        }

        // Sticky Floating Payment Selector + Quick Cash Nominal Strip + Checkout Bar (Android phone mode)
        androidx.compose.animation.AnimatedVisibility(
            visible = !isSplitPane && cart.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val inlinePaidVal = if (selectedPaymentMethod == PaymentMethod.TUNAI) {
                paidCashText.toDoubleOrNull() ?: cartTotals.grandTotal
            } else {
                cartTotals.grandTotal
            }
            val inlineChange = (inlinePaidVal - cartTotals.grandTotal).coerceAtLeast(0.0)
            val inlineShort = (cartTotals.grandTotal - inlinePaidVal).coerceAtLeast(0.0)
            val quickNominals = remember(cartTotals.grandTotal) {
                listOf(
                    cartTotals.grandTotal.toLong() to "Uang Pas",
                    10000L to "10.000",
                    20000L to "20.000",
                    50000L to "50.000",
                    100000L to "100.000",
                    150000L to "150.000",
                    200000L to "200.000",
                    500000L to "500.000"
                ).distinctBy { it.first to it.second }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 8.dp,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: Direct Payment Method Pills (Cash, QRIS, Transfer, E-Wallet, Debit, Kredit)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().testTag("inline_payment_methods_row")
                    ) {
                        items(PaymentMethod.entries, key = { it.name }) { pm ->
                            val isSelected = selectedPaymentMethod == pm
                            val label = when (pm) {
                                PaymentMethod.TUNAI -> "💵 Cash"
                                PaymentMethod.QRIS -> "📱 QRIS"
                                PaymentMethod.TRANSFER -> "🏦 Transfer"
                                PaymentMethod.E_WALLET -> "👛 E-Wallet"
                                PaymentMethod.KARTU_DEBIT -> "💳 Debit"
                                PaymentMethod.KARTU_KREDIT -> "💎 Kredit"
                            }
                            Surface(
                                onClick = { selectedPaymentMethod = pm },
                                color = if (isSelected) FreshBlueSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = if (isSelected) BorderStroke(1.5.dp, FreshBlue) else null,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("inline_pay_${pm.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) FreshBlue else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Row 2: Quick Cash Nominal Strip (Uang Pas, 10k, 20k, 50k, 100k, 150k, 200k, 500k)
                    if (selectedPaymentMethod == PaymentMethod.TUNAI) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().testTag("inline_quick_cash_row")
                        ) {
                            items(quickNominals, key = { "${it.second}_${it.first}" }) { (amt, label) ->
                                val isSelected = paidCashText.toLongOrNull() == amt
                                Surface(
                                    onClick = { paidCashText = amt.toString() },
                                    color = if (isSelected) FreshPinkSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (isSelected) BorderStroke(1.5.dp, FreshPink) else null,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_cash_${label.replace(" ", "_").replace(".", "").lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) FreshPink else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Row 3: Primary Bayar Bar
                    Surface(
                        onClick = { showCheckoutSheet = true },
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_checkout_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    val subLine = when {
                                        selectedPaymentMethod != PaymentMethod.TUNAI ->
                                            "${cartTotals.itemCount} item • ${selectedPaymentMethod.label}"
                                        inlineShort > 0.0 ->
                                            "${cartTotals.itemCount} item • Kurang ${Formatters.rupiahCompact(inlineShort)}"
                                        inlineChange > 0.0 ->
                                            "${cartTotals.itemCount} item • Kembali ${Formatters.rupiahCompact(inlineChange)}"
                                        else ->
                                            "${cartTotals.itemCount} item • Cash Uang Pas"
                                    }
                                    Text(
                                        text = subLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = Formatters.rupiah(cartTotals.grandTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "Bayar →",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Docked Right Cashier Panel for Tablet & PC Desktop modes
    if (isSplitPane) {
        val sideWidth = if (effectiveMode == DisplayMode.PC) 340.dp else 292.dp
        val quickNominalsSide = remember(cartTotals.grandTotal) {
            listOf(
                cartTotals.grandTotal.toLong() to "Uang Pas",
                20000L to "20.000",
                50000L to "50.000",
                100000L to "100.000",
                200000L to "200.000"
            ).distinctBy { it.first to it.second }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .width(sideWidth)
                .fillMaxSize()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (activeOpenBill != null) "🧾 ${activeOpenBill.tableOrGuest}" else "🧾 Keranjang (${cartTotals.itemCount})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (cart.isNotEmpty()) {
                        TextButton(onClick = onClearCart) {
                            Text("Kosongkan", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                HorizontalDivider()
                if (cart.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Pilih menu di sebelah kiri", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        items(cart, key = { it.product.id }) { ci ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ci.product.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(Formatters.rupiah(ci.netLine), style = MaterialTheme.typography.labelSmall, color = FreshBlue)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onUpdateCartQty(ci.product.id, -1) }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Kurang", modifier = Modifier.size(16.dp))
                                        }
                                        Text("${ci.quantity}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = { onUpdateCartQty(ci.product.id, 1) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    // Inline Payment Method pills
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaymentMethod.entries, key = { it.name }) { pm ->
                            val isSel = selectedPaymentMethod == pm
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedPaymentMethod = pm },
                                label = { Text(pm.shortLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    // Quick cash nominal pills
                    if (selectedPaymentMethod == PaymentMethod.TUNAI) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickNominalsSide, key = { "${it.second}_${it.first}" }) { (amt, lbl) ->
                                val isSel = paidCashText.toLongOrNull() == amt
                                Surface(
                                    onClick = { paidCashText = amt.toString() },
                                    color = if (isSel) FreshPinkSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (isSel) BorderStroke(1.dp, FreshPink) else null,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (isSel) FreshPink else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(Formatters.rupiah(cartTotals.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FreshBlue)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        if (activeOpenBill == null) {
                            OutlinedButton(
                                onClick = { showOpenBillsSheet = true },
                                modifier = Modifier.weight(0.9f).height(46.dp)
                            ) {
                                Text("Open Bill", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSaveOpenBillUpdates,
                                modifier = Modifier.weight(0.9f).height(46.dp)
                            ) {
                                Text("Simpan Bill", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Button(
                            onClick = { showCheckoutSheet = true },
                            modifier = Modifier.weight(1.2f).height(46.dp)
                        ) {
                            Text("Bayar →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    }

    if (showCustomerPicker) {
        CustomerPickerSheet(
            customers = customers,
            selected = selectedCustomer,
            onSelect = {
                onSelectCustomer(it)
                showCustomerPicker = false
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    if (showCheckoutSheet) {
        CheckoutModalSheet(
            orderNumber = nextOrderNumber,
            cart = cart,
            totals = cartTotals,
            selectedCustomer = selectedCustomer,
            manualDiscount = manualDiscount,
            settings = settings,
            initialMethod = selectedPaymentMethod,
            initialPaidText = paidCashText,
            onMethodChanged = { selectedPaymentMethod = it },
            onPaidTextChanged = { paidCashText = it },
            onUpdateQty = onUpdateCartQty,
            onEditItemDiscount = { ci -> discountTargetItem = ci },
            onSetManualDiscount = onSetManualDiscount,
            onOpenCustomerPicker = { showCustomerPicker = true },
            onParkCart = {
                showCheckoutSheet = false
                showParkedSheet = true
            },
            onClearCart = {
                onClearCart()
                paidCashText = ""
                selectedPaymentMethod = PaymentMethod.TUNAI
                showCheckoutSheet = false
            },
            onConfirmPay = { method, paid, note, guestName ->
                onCheckout(method, paid, note, guestName)
                paidCashText = ""
                selectedPaymentMethod = PaymentMethod.TUNAI
                showCheckoutSheet = false
            },
            onDismiss = { showCheckoutSheet = false }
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

    if (showTodayHistory) {
        TodayHistoryBottomSheet(
            transactions = todayTransactions,
            nextOrderNumber = nextOrderNumber,
            onOpenReceipt = onOpenReceipt,
            onDownloadCsv = {
                ReceiptShareHelper.exportAndDownloadSalesCsv(
                    context = context,
                    settings = settings,
                    dateLabel = Formatters.todayYmd(),
                    transactions = todayTransactions
                ).onSuccess { msg ->
                    onNotify("📥 $msg")
                }.onFailure { err ->
                    onNotify(err.message ?: "Gagal mengunduh CSV riwayat.")
                }
            },
            onDismiss = { showTodayHistory = false }
        )
    }

    if (showParkedSheet) {
        ParkedOrdersSheet(
            parkedOrders = parkedOrders,
            hasActiveCart = cart.isNotEmpty(),
            activeItemCount = cartTotals.itemCount,
            onParkCurrent = { label ->
                onParkCart(label)
                showParkedSheet = false
            },
            onResume = { id ->
                onResumeParkedOrder(id)
                showParkedSheet = false
            },
            onDelete = onDeleteParkedOrder,
            onDismiss = { showParkedSheet = false }
        )
    }

    if (showCustomItemDialog) {
        CustomItemDialog(
            onAdd = { name, price, cost, qty, disc ->
                onAddCustomItem(name, price, cost, qty, disc)
                showCustomItemDialog = false
            },
            onDismiss = { showCustomItemDialog = false }
        )
    }

    if (showQuickExpenseDialog) {
        QuickCashExpenseDialog(
            onSave = { title, cat, amt, note, fromDrawer ->
                onQuickExpense(title, cat, amt, note, fromDrawer)
                showQuickExpenseDialog = false
            },
            onDismiss = { showQuickExpenseDialog = false }
        )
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

    if (discountTargetItem != null) {
        val target = discountTargetItem!!
        ItemDiscountDialog(
            item = target,
            onApply = { pct ->
                onUpdateItemDiscount(target.product.id, pct)
                discountTargetItem = null
            },
            onDismiss = { discountTargetItem = null }
        )
    }

    if (showOpenBillsSheet) {
        OpenBillsSheet(
            openBills = openBills,
            hasActiveCart = cart.isNotEmpty(),
            activeItemCount = cartTotals.itemCount,
            activeOpenBillId = activeOpenBillId,
            settings = settings,
            printerSettings = multiPrinterSettings,
            onCreateOpenBill = { table, note, sendKitchen ->
                onCreateOpenBill(table, note, sendKitchen)
                showOpenBillsSheet = false
            },
            onEditAddItems = { bill ->
                onEditOpenBill(bill)
                showOpenBillsSheet = false
            },
            onCloseBillToCheckout = { bill ->
                onLoadOpenBillForClose(bill)
                showOpenBillsSheet = false
                showCheckoutSheet = true
            },
            onDeleteBill = onDeleteOpenBill,
            onNotify = onNotify,
            onDismiss = { showOpenBillsSheet = false }
        )
    }

    if (showPackagesSheet) {
        ValuePackagesManagerSheet(
            packages = valuePackages,
            products = products,
            packagesFeatureEnabled = packagesFeatureEnabled,
            onToggleFeatureEnabled = onTogglePackagesFeature,
            onTogglePackageEnabled = onTogglePackageEnabled,
            onSavePackage = onSavePackage,
            onDeletePackage = onDeletePackage,
            onDismiss = { showPackagesSheet = false }
        )
    }
}

@Composable
private fun PosQuickMenuPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) EmeraldContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = if (highlighted) 0.dp else 1.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) EmeraldOnContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun PosProductCard(
    product: ProductEntity,
    inCartQty: Int,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val hasDisc = product.discountPercent > 0.0
    val discountedPrice = product.sellPrice * (1.0 - product.discountPercent / 100.0)
    val outOfStock = product.stock <= 0

    Surface(
        onClick = { if (!outOfStock) onAdd() },
        color = if (inCartQty > 0) EmeraldContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = if (inCartQty > 0) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
                if (hasDisc) {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "-${Formatters.percent(product.discountPercent)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberOnContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            if (hasDisc) {
                Text(
                    text = Formatters.rupiah(product.sellPrice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough
                )
            }
            Text(
                text = Formatters.rupiah(discountedPrice),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (outOfStock) "Habis" else "Stok: ${product.stock}",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        outOfStock || product.stock <= product.minStock -> ErrorRed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.SemiBold
                )

                if (inCartQty > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clickable(onClick = onDecrement)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "$inCartQty",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clickable(onClick = onIncrement)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerPickerSheet(
    customers: List<CustomerEntity>,
    selected: CustomerEntity?,
    onSelect: (CustomerEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Pilih Pelanggan / Member",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Diskon member diterapkan otomatis saat checkout.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(280.dp)
            ) {
                item {
                    Surface(
                        onClick = { onSelect(null) },
                        color = if (selected == null) EmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text("Pelanggan Umum (Non-Member)", fontWeight = FontWeight.SemiBold)
                            Text("0%", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                items(customers, key = { it.id }) { cust ->
                    Surface(
                        onClick = { onSelect(cust) },
                        color = if (selected?.id == cust.id) AmberContainer else MaterialTheme.colorScheme.surface,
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
                                Text(cust.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${MemberTier.safeValueOf(cust.tier).label} • ${cust.phone.ifBlank { "-" }} • ${cust.points} poin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Disc ${Formatters.percent(cust.discountPercent)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CheckoutModalSheet(
    orderNumber: String,
    cart: List<CartItem>,
    totals: CartTotals,
    selectedCustomer: CustomerEntity?,
    manualDiscount: Double,
    settings: StoreSettingsEntity,
    initialMethod: PaymentMethod,
    initialPaidText: String,
    onMethodChanged: (PaymentMethod) -> Unit,
    onPaidTextChanged: (String) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onEditItemDiscount: (CartItem) -> Unit,
    onSetManualDiscount: (Double) -> Unit,
    onOpenCustomerPicker: () -> Unit,
    onParkCart: () -> Unit,
    onClearCart: () -> Unit,
    onConfirmPay: (PaymentMethod, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var method by remember(initialMethod) { mutableStateOf(initialMethod) }
    var paidText by remember(totals.grandTotal, initialPaidText) {
        mutableStateOf(initialPaidText.ifBlank { totals.grandTotal.toLong().toString() })
    }
    var manualDiscText by remember { mutableStateOf(if (manualDiscount > 0) manualDiscount.toLong().toString() else "") }
    var guestName by remember { mutableStateOf("") }
    var paymentRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val paidValue = if (method == PaymentMethod.TUNAI) paidText.toDoubleOrNull() ?: 0.0 else totals.grandTotal
    val change = (paidValue - totals.grandTotal).coerceAtLeast(0.0)
    val shortage = (totals.grandTotal - paidValue).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Checkout Pembayaran",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "No. Order: #$orderNumber",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FreshBlue
                    )
                }
                Row {
                    TextButton(onClick = onParkCart) {
                        Text("⏸️ Tahan", color = FreshBlue, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onClearCart) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = ErrorRed)
                    }
                }
            }

            // Cart items summary with per-item discount tap
            cart.forEach { ci ->
                val totalItemDisc = (ci.product.discountPercent + ci.extraDiscountPercent).coerceIn(0.0, 100.0)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ci.product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${ci.quantity} x ${Formatters.rupiah(ci.product.sellPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { onEditItemDiscount(ci) },
                                color = if (totalItemDisc > 0) AmberContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (totalItemDisc > 0) "-${Formatters.percent(totalItemDisc)}" else "+Disc%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalItemDisc > 0) AmberOnContainer else FreshBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUpdateQty(ci.product.id, -1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurang")
                        }
                        Text("${ci.quantity}", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onUpdateQty(ci.product.id, 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Member row
            Surface(
                onClick = onOpenCustomerPicker,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text("Member", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = selectedCustomer?.let { "${it.name} (${Formatters.percent(it.discountPercent)})" }
                                ?: "Pelanggan Umum • Ketuk pilih",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (selectedCustomer == null) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it },
                    label = { Text("Nama Pembeli / No. Meja (opsional)") },
                    placeholder = { Text("cth: Meja 4 / Kak Budi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_guest_name_input")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Manual discount input
            OutlinedTextField(
                value = manualDiscText,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() }
                    manualDiscText = cleaned
                    onSetManualDiscount(cleaned.toDoubleOrNull() ?: 0.0)
                },
                label = { Text("Diskon Tambahan Manual (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // Payment Method Selection — Bold 3x2 Card Grid (Cash, QRIS, Transfer, E-Wallet, Debit, Kredit)
            Text(
                text = "Pilih Metode Pembayaran",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            PaymentMethod.entries.chunked(3).forEach { rowMethods ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    rowMethods.forEach { pm ->
                        val isSelected = method == pm
                        val (pmEmoji, pmTitle) = when (pm) {
                            PaymentMethod.TUNAI -> "💵" to "Cash"
                            PaymentMethod.QRIS -> "📱" to "QRIS"
                            PaymentMethod.TRANSFER -> "🏦" to "Transfer"
                            PaymentMethod.E_WALLET -> "👛" to "E-Wallet"
                            PaymentMethod.KARTU_DEBIT -> "💳" to "Debit"
                            PaymentMethod.KARTU_KREDIT -> "💎" to "Kredit"
                        }
                        Surface(
                            onClick = {
                                method = pm
                                onMethodChanged(pm)
                            },
                            color = if (isSelected) FreshBlueSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) FreshBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pay_method_${pm.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(pmEmoji, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = pmTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) FreshBlue else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (method == PaymentMethod.TUNAI) {
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = paidText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { c -> c.isDigit() }
                        paidText = cleaned
                        onPaidTextChanged(cleaned)
                    },
                    label = { Text("Uang Diterima / Cash (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_cash_input")
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Pilih Nominal Cepat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                val presetGrid = listOf(
                    listOf(
                        totals.grandTotal.toLong() to "Uang Pas",
                        10000L to "10.000",
                        20000L to "20.000",
                        50000L to "50.000"
                    ),
                    listOf(
                        100000L to "100.000",
                        150000L to "150.000",
                        200000L to "200.000",
                        500000L to "500.000"
                    )
                )
                presetGrid.forEach { rowPresets ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        rowPresets.forEach { (amt, label) ->
                            val isSelected = paidText.toLongOrNull() == amt
                            val isExact = label == "Uang Pas"
                            val isEnough = amt.toDouble() >= totals.grandTotal
                            Surface(
                                onClick = {
                                    paidText = amt.toString()
                                    onPaidTextChanged(amt.toString())
                                },
                                color = when {
                                    isSelected -> FreshPinkSoft
                                    isExact -> FreshBlueSoft
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isEnough) 0.65f else 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> FreshPink
                                        isExact -> FreshBlue.copy(alpha = 0.5f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("checkout_cash_preset_${label.replace(" ", "_").replace(".", "").lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected || isExact) FontWeight.Bold else FontWeight.SemiBold,
                                    color = when {
                                        isSelected -> FreshPink
                                        isExact -> FreshBlue
                                        isEnough -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
                Surface(
                    color = if (shortage > 0.0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    else EmeraldContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (shortage > 0.0) "⚠️ Uang Kurang" else "✅ Kembalian",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (shortage > 0.0) ErrorRed else EmeraldOnContainer
                        )
                        Text(
                            text = Formatters.rupiah(if (shortage > 0.0) shortage else change),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (shortage > 0.0) ErrorRed else EmeraldOnContainer
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = FreshBlueSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (method) {
                                PaymentMethod.QRIS -> "📱 Pembayaran QRIS"
                                PaymentMethod.TRANSFER -> "🏦 Transfer Bank"
                                PaymentMethod.E_WALLET -> "👛 E-Wallet (GoPay/OVO/DANA/ShopeePay)"
                                PaymentMethod.KARTU_DEBIT -> "💳 Kartu Debit / EDC"
                                else -> "💎 Kartu Kredit / EDC"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = FreshBlue
                        )
                        Text(
                            text = "Tagih nominal pas sebesar ${Formatters.rupiah(totals.grandTotal)}. Pastikan dana sudah masuk sebelum menyelesaikan transaksi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = paymentRef,
                            onValueChange = { paymentRef = it },
                            label = { Text("No. Referensi / Bukti (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("checkout_payment_ref_input")
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Struk (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            // Breakdown Summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TotalRow("Subtotal", Formatters.rupiah(totals.subtotal))
                    if (totals.productDiscount > 0) TotalRow("Diskon Produk/Global", "-${Formatters.rupiah(totals.productDiscount)}", color = AmberOnContainer)
                    if (totals.memberDiscount > 0) TotalRow("Diskon Member", "-${Formatters.rupiah(totals.memberDiscount)}", color = AmberOnContainer)
                    if (totals.manualDiscount > 0) TotalRow("Diskon Manual", "-${Formatters.rupiah(totals.manualDiscount)}", color = AmberOnContainer)
                    if (settings.taxEnabled && totals.taxAmount > 0) {
                        val tLabel = "PPN ${Formatters.percent(totals.taxPercent)}" + if (totals.taxInclusive) " (incl)" else ""
                        TotalRow(tLabel, Formatters.rupiah(totals.taxAmount))
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    TotalRow("TOTAL BAYAR", Formatters.rupiah(totals.grandTotal), bold = true, color = MaterialTheme.colorScheme.primary)
                    if (method == PaymentMethod.TUNAI) {
                        TotalRow("Kembalian", Formatters.rupiah(change), bold = true)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val combinedNotes = remember(notes, paymentRef, method) {
                buildString {
                    if (paymentRef.isNotBlank() && method != PaymentMethod.TUNAI) {
                        append("Ref ${method.shortLabel}: ${paymentRef.trim()}")
                    }
                    if (notes.isNotBlank()) {
                        if (isNotEmpty()) append(" | ")
                        append(notes.trim())
                    }
                }
            }

            Button(
                onClick = { onConfirmPay(method, paidValue, combinedNotes, guestName) },
                enabled = method != PaymentMethod.TUNAI || paidValue >= totals.grandTotal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_checkout_button")
            ) {
                Text(
                    text = "Selesaikan Transaksi • ${Formatters.rupiah(totals.grandTotal)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TotalRow(
    label: String,
    value: String,
    bold: Boolean = false,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) color else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = color
        )
    }
}
