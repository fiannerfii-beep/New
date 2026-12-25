package com.example.viewmodel

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BestSellingProduct
import com.example.data.model.CartItem
import com.example.data.model.CustomerEntity
import com.example.data.model.DailySalesPoint
import com.example.data.model.DisplayMode
import com.example.data.model.ExpenseEntity
import com.example.data.model.KitchenTicket
import com.example.data.model.KitchenTicketItem
import com.example.data.model.KitchenTicketStatus
import com.example.data.model.MemberTier
import com.example.data.model.MonthlyMovementPoint
import com.example.data.model.MovementType
import com.example.data.model.MultiPrinterSettings
import com.example.data.model.OpenBill
import com.example.data.model.ParkedOrder
import com.example.data.model.PaymentBreakdown
import com.example.data.model.PaymentMethod
import com.example.data.model.PnLSummary
import com.example.data.model.PrinterConfig
import com.example.data.model.PrinterConnectionType
import com.example.data.model.ProductEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.StockMovementEntity
import com.example.data.model.StoreProfileExtras
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.SyncBadgeState
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionLineItem
import com.example.data.model.ValuePackage
import com.example.data.model.ValuePackageItem
import com.example.data.repository.PosRepository
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.util.ConnectivityObserver
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CartTotals(
    val subtotal: Double = 0.0,
    val productDiscount: Double = 0.0,
    val memberDiscount: Double = 0.0,
    val manualDiscount: Double = 0.0,
    val taxPercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val taxInclusive: Boolean = false,
    val grandTotal: Double = 0.0,
    val costOfGoodsTotal: Double = 0.0,
    val grossProfit: Double = 0.0,
    val itemCount: Int = 0
)

data class LiveShiftSnapshot(
    val shift: ShiftEntity,
    val cashSales: Double,
    val nonCashSales: Double,
    val drawerExpenses: Double,
    val txCount: Int,
    val expectedCash: Double
)

class PosViewModel(
    private val repository: PosRepository,
    private val connectivity: ConnectivityObserver,
    val currentUserId: String,
    private val categoryPrefs: SharedPreferences? = null
) : ViewModel() {

    val products: StateFlow<List<ProductEntity>> = repository.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.observeCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<StockMovementEntity>> = repository.observeMovements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.observeExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shifts: StateFlow<List<ShiftEntity>> = repository.observeShifts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeShift: StateFlow<ShiftEntity?> = repository.observeActiveShift()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<StoreSettingsEntity> = repository.observeSettings()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StoreSettingsEntity(ownerUid = currentUserId)
        )

    // Live calculation of current open shift cash drawer vs system
    val liveShiftSnapshot: StateFlow<LiveShiftSnapshot?> = combine(
        activeShift,
        transactions,
        expenses
    ) { shift, txList, expList ->
        if (shift == null) return@combine null
        val shiftTxs = txList.filter { it.createdAtMillis >= shift.openedAtMillis }
        val cashSales = shiftTxs
            .filter { PaymentMethod.safeValueOf(it.paymentMethod) == PaymentMethod.TUNAI }
            .sumOf { it.totalAmount }
        val nonCashSales = shiftTxs
            .filter { PaymentMethod.safeValueOf(it.paymentMethod) != PaymentMethod.TUNAI }
            .sumOf { it.totalAmount }
        val drawerExpenses = expList
            .filter { it.paidFromDrawer && it.createdAtMillis >= shift.openedAtMillis }
            .sumOf { it.amount }
        val expected = (shift.openingCash + cashSales - drawerExpenses).coerceAtLeast(0.0)
        LiveShiftSnapshot(
            shift = shift,
            cashSales = cashSales,
            nonCashSales = nonCashSales,
            drawerExpenses = drawerExpenses,
            txCount = shiftTxs.size,
            expectedCash = expected
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    private val _manualDiscountAmount = MutableStateFlow(0.0)
    val manualDiscountAmount: StateFlow<Double> = _manualDiscountAmount.asStateFlow()

    val cartTotals: StateFlow<CartTotals> = combine(
        _cart,
        _selectedCustomer,
        _manualDiscountAmount,
        settings
    ) { items, customer, manualDisc, storeSettings ->
        calculateTotals(items, customer, manualDisc, storeSettings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartTotals())

    private val _previewReceipt = MutableStateFlow<TransactionEntity?>(null)
    val previewReceipt: StateFlow<TransactionEntity?> = _previewReceipt.asStateFlow()

    private val _syncState = MutableStateFlow(
        SyncBadgeState(online = connectivity.isCurrentlyOnline())
    )
    val syncState: StateFlow<SyncBadgeState> = _syncState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val dailySales7Days: StateFlow<List<DailySalesPoint>> = transactions.combine(
        MutableStateFlow(Unit)
    ) { txList, _ ->
        val days = Formatters.lastNDaysYmd(7)
        val grouped = txList.groupBy { it.dateYmd }
        days.map { ymd ->
            val list = grouped[ymd].orEmpty()
            DailySalesPoint(
                dateYmd = ymd,
                shortLabel = Formatters.formatShortDate(ymd),
                revenue = list.sumOf { it.totalAmount },
                profit = list.sumOf { it.grossProfit },
                txCount = list.size
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyMovements6Months: StateFlow<List<MonthlyMovementPoint>> = movements.combine(
        MutableStateFlow(Unit)
    ) { movList, _ ->
        val months = Formatters.lastNMonthsYm(6)
        val grouped = movList.groupBy { it.monthYm }
        months.map { ym ->
            val list = grouped[ym].orEmpty()
            val qtyIn = list.filter { it.movementType == MovementType.IN.name }.sumOf { it.quantity }
            val qtyOut = list.filter { it.movementType == MovementType.OUT.name }.sumOf { it.quantity }
            MonthlyMovementPoint(
                monthYm = ym,
                shortLabel = Formatters.formatMonthLabel(ym),
                qtyIn = qtyIn,
                qtyOut = qtyOut
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentBreakdownToday: StateFlow<List<PaymentBreakdown>> = transactions.combine(
        MutableStateFlow(Unit)
    ) { txList, _ ->
        val today = Formatters.todayYmd()
        txList.filter { it.dateYmd == today }
            .groupBy { PaymentMethod.safeValueOf(it.paymentMethod) }
            .map { (method, list) ->
                PaymentBreakdown(
                    method = method,
                    amount = list.sumOf { it.totalAmount },
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pnlToday: StateFlow<PnLSummary> = combine(transactions, expenses) { txList, expList ->
        val today = Formatters.todayYmd()
        buildPnL("Hari Ini", txList.filter { it.dateYmd == today }, expList.filter { it.dateYmd == today })
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PnLSummary("Hari Ini", 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    val pnlCurrentMonth: StateFlow<PnLSummary> = combine(transactions, expenses) { txList, expList ->
        val ym = Formatters.currentMonthYm()
        buildPnL(
            Formatters.formatMonthYearLong(ym),
            txList.filter { it.monthYm == ym },
            expList.filter { it.monthYm == ym }
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PnLSummary("Bulan Ini", 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    // --- Today Transactions (unlimited scrollable list) & Next Sequential Order Number (yyyymmdd--0001) ---
    val todayTransactions: StateFlow<List<TransactionEntity>> = transactions.combine(
        MutableStateFlow(Unit)
    ) { txList, _ ->
        val today = Formatters.todayYmd()
        txList.filter { it.dateYmd == today }.sortedByDescending { it.createdAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nextOrderNumber: StateFlow<String> = todayTransactions.combine(
        MutableStateFlow(Unit)
    ) { todayList, _ ->
        val seq = Formatters.nextOrderSequence(todayList.map { it.receiptNumber })
        Formatters.generateReceiptNumber(seq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        Formatters.generateReceiptNumber(1)
    )

    // --- Best-Selling Products Analytics (Today / Current Month / All-Time) ---
    val topProductsToday: StateFlow<List<BestSellingProduct>> = combine(transactions, products) { txList, prodList ->
        val today = Formatters.todayYmd()
        computeBestSelling(txList.filter { it.dateYmd == today }, prodList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topProductsMonth: StateFlow<List<BestSellingProduct>> = combine(transactions, products) { txList, prodList ->
        val ym = Formatters.currentMonthYm()
        computeBestSelling(txList.filter { it.monthYm == ym }, prodList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topProductsAll: StateFlow<List<BestSellingProduct>> = combine(transactions, products) { txList, prodList ->
        computeBestSelling(txList, prodList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Custom Sub-Categories (Add & Delete persisted locally per account) ---
    private val _customCategories = MutableStateFlow<Set<String>>(loadCategorySet("custom_categories"))
    private val _hiddenCategories = MutableStateFlow<Set<String>>(loadCategorySet("hidden_categories"))

    val categories: StateFlow<List<String>> = combine(
        products,
        _customCategories,
        _hiddenCategories
    ) { prodList, customSet, hiddenSet ->
        val fromProducts = prodList.map { it.category.trim() }.filter { it.isNotBlank() }.toSet()
        val defaults = setOf("Makanan", "Minuman", "Snack", "Umum")
        ((defaults + fromProducts + customSet) - hiddenSet)
            .filter { it.isNotBlank() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Makanan", "Minuman", "Snack", "Umum"))

    // --- Extended Business Profile (Tagline, Email, IG, Web, NPWP, Operating Hours, Header Note) ---
    private val _storeProfileExtras = MutableStateFlow(loadProfileExtras())
    val storeProfileExtras: StateFlow<StoreProfileExtras> = _storeProfileExtras.asStateFlow()

    // --- Parked Orders / Hold Bill (persisted locally per user) ---
    private val _parkedOrders = MutableStateFlow<List<ParkedOrder>>(loadParkedOrders())
    val parkedOrders: StateFlow<List<ParkedOrder>> = _parkedOrders.asStateFlow()

    // --- Display Mode (Auto / HP Android / Tablet / PC Desktop) ---
    private val _displayMode = MutableStateFlow(
        DisplayMode.safeValueOf(categoryPrefs?.getString("display_mode", DisplayMode.AUTO.name))
    )
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    // --- Multi-Printer Settings (Bluetooth, LAN/WiFi, USB OTG for Kasir & Dapur) ---
    private val _multiPrinterSettings = MutableStateFlow(loadMultiPrinterSettings())
    val multiPrinterSettings: StateFlow<MultiPrinterSettings> = _multiPrinterSettings.asStateFlow()

    // --- Kitchen Display System (KDS) Tickets ---
    private val _kitchenTickets = MutableStateFlow<List<KitchenTicket>>(loadKitchenTickets())
    val kitchenTickets: StateFlow<List<KitchenTicket>> = _kitchenTickets.asStateFlow()

    // --- Open Bill & Close Bill ---
    private val _openBills = MutableStateFlow<List<OpenBill>>(loadOpenBills())
    val openBills: StateFlow<List<OpenBill>> = _openBills.asStateFlow()

    private val _activeOpenBillId = MutableStateFlow<String?>(null)
    val activeOpenBillId: StateFlow<String?> = _activeOpenBillId.asStateFlow()

    // --- Paket Hemat (Value Combo Deals: Add / Edit / Delete / Master & Per-Item ON-OFF) ---
    private val _packagesFeatureEnabled = MutableStateFlow(
        categoryPrefs?.getBoolean("paket_hemat_enabled", true) ?: true
    )
    val packagesFeatureEnabled: StateFlow<Boolean> = _packagesFeatureEnabled.asStateFlow()

    private val _valuePackages = MutableStateFlow<List<ValuePackage>>(loadValuePackages())
    val valuePackages: StateFlow<List<ValuePackage>> = _valuePackages.asStateFlow()

    init {
        Formatters.activeProfileExtras = _storeProfileExtras.value
        observeConnectivityAndAutoSync()
        refreshPendingCount()
    }

    private fun observeConnectivityAndAutoSync() {
        viewModelScope.launch {
            connectivity.isOnlineFlow.collect { isOnline ->
                _syncState.update { it.copy(online = isOnline) }
                if (isOnline) triggerSync(silent = true)
            }
        }
    }

    private fun refreshPendingCount() {
        viewModelScope.launch {
            val count = repository.countPendingItems()
            _syncState.update { it.copy(pendingCount = count) }
        }
    }

    fun triggerSync(silent: Boolean = false) {
        if (!_syncState.value.online) {
            if (!silent) showMessage("📴 Mode offline. Data aman lokal & otomatis sinkron saat online.")
            return
        }
        if (_syncState.value.syncing) return

        viewModelScope.launch {
            _syncState.update { it.copy(syncing = true, lastError = null) }
            val result = repository.syncAll()
            val remaining = repository.countPendingItems()
            val timeStr = Formatters.formatTime(System.currentTimeMillis())
            result.onSuccess { count ->
                _syncState.update {
                    it.copy(
                        syncing = false,
                        pendingCount = remaining,
                        lastSyncLabel = "Sinkron $timeStr",
                        lastError = null
                    )
                }
                if (!silent) {
                    showMessage(
                        if (count > 0) "✅ Berhasil sinkron $count perubahan ke cloud!"
                        else "☁️ Semua data sudah terbaru."
                    )
                }
            }.onFailure { err ->
                _syncState.update {
                    it.copy(syncing = false, pendingCount = remaining, lastError = err.message)
                }
                if (!silent) showMessage("⚠️ Sinkronisasi tertunda: ${err.message ?: "periksa koneksi"}")
            }
        }
    }

    private fun autoSyncAfterWrite() {
        refreshPendingCount()
        if (_syncState.value.online) triggerSync(silent = true)
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun openReceiptPreview(tx: TransactionEntity) {
        _previewReceipt.value = tx
    }

    fun closeReceiptPreview() {
        _previewReceipt.value = null
    }

    // --- Cart ---
    fun addToCart(product: ProductEntity) {
        if (product.stock <= 0) {
            showMessage("⚠️ Stok ${product.name} sedang habis.")
            return
        }
        _cart.update { list ->
            val existing = list.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                if (existing.quantity >= product.stock) {
                    showMessage("Jumlah melebihi stok (${product.stock}).")
                    list
                } else {
                    list.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
                }
            } else {
                list + CartItem(product = product, quantity = 1)
            }
        }
    }

    fun addCustomCartItem(
        name: String,
        sellPrice: Double,
        costPrice: Double = 0.0,
        quantity: Int = 1,
        discountPercent: Double = 0.0
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || sellPrice <= 0.0 || quantity <= 0) {
            showMessage("Nama item dan harga wajib diisi.")
            return
        }
        val customProduct = ProductEntity(
            id = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            ownerUid = currentUserId,
            sku = "MANUAL",
            name = cleanName,
            category = "Manual",
            unit = "item",
            costPrice = costPrice.coerceAtLeast(0.0),
            sellPrice = sellPrice.coerceAtLeast(0.0),
            discountPercent = discountPercent.coerceIn(0.0, 100.0),
            stock = 99999,
            minStock = 0,
            active = true
        )
        _cart.update { it + CartItem(product = customProduct, quantity = quantity) }
        showMessage("➕ Item manual \"$cleanName\" masuk keranjang.")
    }

    fun updateCartItemDiscount(productId: String, extraDiscountPercent: Double) {
        val safe = extraDiscountPercent.coerceIn(0.0, 100.0)
        _cart.update { list ->
            list.map { item ->
                if (item.product.id == productId) item.copy(extraDiscountPercent = safe) else item
            }
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        _cart.update { list ->
            list.mapNotNull { item ->
                if (item.product.id != productId) return@mapNotNull item
                val next = item.quantity + delta
                val isCustom = item.product.id.startsWith("custom_")
                when {
                    next <= 0 -> null
                    !isCustom && next > item.product.stock -> {
                        showMessage("Maksimal stok ${item.product.stock} ${item.product.unit}.")
                        item
                    }
                    else -> item.copy(quantity = next)
                }
            }
        }
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
    }

    fun setManualDiscount(amount: Double) {
        _manualDiscountAmount.value = amount.coerceAtLeast(0.0)
    }

    fun clearCart() {
        _cart.value = emptyList()
        _selectedCustomer.value = null
        _manualDiscountAmount.value = 0.0
    }

    fun parkCurrentCart(label: String, guestName: String = "") {
        val current = _cart.value
        if (current.isEmpty()) {
            showMessage("Keranjang kosong, tidak ada bill yang ditahan.")
            return
        }
        val customer = _selectedCustomer.value
        val billLabel = label.trim().ifBlank {
            guestName.trim().ifBlank {
                customer?.name ?: "Bill #${_parkedOrders.value.size + 1}"
            }
        }
        val parked = ParkedOrder(
            id = "hold_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            label = billLabel,
            createdAtMillis = System.currentTimeMillis(),
            items = current,
            customerId = customer?.id.orEmpty(),
            customerName = customer?.name.orEmpty(),
            guestName = guestName.trim(),
            manualDiscount = _manualDiscountAmount.value
        )
        val updated = listOf(parked) + _parkedOrders.value
        _parkedOrders.value = updated
        persistParkedOrders(updated)
        clearCart()
        showMessage("⏸️ Bill \"$billLabel\" disimpan sementara!")
    }

    fun resumeParkedOrder(orderId: String) {
        val target = _parkedOrders.value.firstOrNull { it.id == orderId } ?: return
        _cart.value = target.items
        _selectedCustomer.value = if (target.customerId.isNotBlank()) {
            customers.value.firstOrNull { it.id == target.customerId }
        } else null
        _manualDiscountAmount.value = target.manualDiscount

        val remaining = _parkedOrders.value.filterNot { it.id == orderId }
        _parkedOrders.value = remaining
        persistParkedOrders(remaining)
        showMessage("▶️ Bill \"${target.label}\" dimuat ke keranjang.")
    }

    fun deleteParkedOrder(orderId: String) {
        val remaining = _parkedOrders.value.filterNot { it.id == orderId }
        _parkedOrders.value = remaining
        persistParkedOrders(remaining)
        showMessage("🗑️ Bill tertahan dihapus.")
    }

    private fun calculateTotals(
        items: List<CartItem>,
        customer: CustomerEntity?,
        manualDiscount: Double,
        storeSettings: StoreSettingsEntity
    ): CartTotals {
        if (items.isEmpty()) return CartTotals()
        val subtotal = items.sumOf { it.grossLine }
        val productDiscount = items.sumOf {
            val baseRate = (it.product.discountPercent + it.extraDiscountPercent + storeSettings.globalDiscountPercent)
                .coerceIn(0.0, 100.0)
            it.grossLine * (baseRate / 100.0)
        }
        val afterProductDisc = (subtotal - productDiscount).coerceAtLeast(0.0)
        val memberDiscRate = customer?.discountPercent?.coerceIn(0.0, 100.0) ?: 0.0
        val memberDiscount = afterProductDisc * (memberDiscRate / 100.0)
        val afterMemberDisc = (afterProductDisc - memberDiscount).coerceAtLeast(0.0)
        val safeManual = manualDiscount.coerceIn(0.0, afterMemberDisc)
        val netBeforeTax = (afterMemberDisc - safeManual).coerceAtLeast(0.0)

        val taxPct = if (storeSettings.taxEnabled) storeSettings.taxPercent.coerceIn(0.0, 100.0) else 0.0
        val taxAmount = if (taxPct > 0.0) {
            if (storeSettings.taxInclusive) {
                netBeforeTax - (netBeforeTax / (1.0 + taxPct / 100.0))
            } else {
                netBeforeTax * (taxPct / 100.0)
            }
        } else 0.0

        val grandTotal = if (storeSettings.taxInclusive) netBeforeTax else netBeforeTax + taxAmount
        val netRevenueExTax = if (storeSettings.taxInclusive) netBeforeTax - taxAmount else netBeforeTax
        val cogs = items.sumOf { it.costLine }
        val grossProfit = netRevenueExTax - cogs

        return CartTotals(
            subtotal = subtotal,
            productDiscount = productDiscount,
            memberDiscount = memberDiscount,
            manualDiscount = safeManual,
            taxPercent = taxPct,
            taxAmount = taxAmount,
            taxInclusive = storeSettings.taxInclusive,
            grandTotal = grandTotal,
            costOfGoodsTotal = cogs,
            grossProfit = grossProfit,
            itemCount = items.sumOf { it.quantity }
        )
    }

    fun checkout(
        paymentMethod: PaymentMethod,
        amountPaid: Double,
        notes: String,
        guestCustomerName: String = "",
        onCompleted: (TransactionEntity) -> Unit
    ) {
        val currentItems = _cart.value
        if (currentItems.isEmpty()) {
            showMessage("Keranjang masih kosong.")
            return
        }
        val totals = cartTotals.value
        val storeSettings = settings.value
        val customer = _selectedCustomer.value
        val paid = if (paymentMethod == PaymentMethod.TUNAI) amountPaid else totals.grandTotal
        if (paymentMethod == PaymentMethod.TUNAI && paid < totals.grandTotal) {
            showMessage("Nominal bayar kurang dari total belanja.")
            return
        }

        val lineItems = currentItems.map { ci ->
            val combinedRate = (ci.product.discountPercent + ci.extraDiscountPercent + storeSettings.globalDiscountPercent)
                .coerceIn(0.0, 100.0)
            val lineNet = ci.grossLine * (1.0 - combinedRate / 100.0)
            TransactionLineItem(
                productId = ci.product.id,
                productName = ci.product.name,
                quantity = ci.quantity,
                unitSellPrice = ci.product.sellPrice,
                unitCostPrice = ci.product.costPrice,
                discountPercent = combinedRate,
                lineTotal = lineNet
            )
        }

        val displayCustomer = customer?.name ?: guestCustomerName.trim().ifBlank { "Pelanggan Umum" }
        val txDraft = TransactionEntity(
            id = "",
            ownerUid = currentUserId,
            receiptNumber = "",
            customerId = customer?.id.orEmpty(),
            customerName = displayCustomer,
            customerPhone = customer?.phone.orEmpty(),
            itemsJson = Formatters.encodeLineItems(lineItems),
            itemCount = totals.itemCount,
            subtotal = totals.subtotal,
            productDiscount = totals.productDiscount,
            memberDiscount = totals.memberDiscount,
            manualDiscount = totals.manualDiscount,
            taxPercent = totals.taxPercent,
            taxAmount = totals.taxAmount,
            taxInclusive = totals.taxInclusive,
            totalAmount = totals.grandTotal,
            costOfGoodsTotal = totals.costOfGoodsTotal,
            grossProfit = totals.grossProfit,
            paymentMethod = paymentMethod.name,
            amountPaid = paid,
            changeAmount = (paid - totals.grandTotal).coerceAtLeast(0.0),
            notes = notes.trim(),
            dateYmd = Formatters.todayYmd(),
            monthYm = Formatters.currentMonthYm()
        )

        val closingBillId = _activeOpenBillId.value
        val closingBill = closingBillId?.let { id -> _openBills.value.firstOrNull { it.id == id } }
        viewModelScope.launch {
            val saved = repository.commitCheckout(txDraft, customer)
            if (closingBill != null) {
                // Send only items added after last kitchen send (if any)
                val deltaItems = computeKitchenDeltaItems(closingBill.sentQtyByProductId, currentItems)
                if (deltaItems.isNotEmpty()) {
                    emitKitchenTicket(
                        orderNumber = saved.receiptNumber,
                        tableOrGuest = closingBill.tableOrGuest,
                        orderType = "TAMBAHAN",
                        items = deltaItems,
                        note = notes.trim()
                    )
                }
                removeOpenBillSilently(closingBill.id)
            } else {
                // New direct checkout -> create separate Kitchen Ticket (KOT)
                val allKitchenItems = currentItems.map { ci ->
                    KitchenTicketItem(
                        productId = ci.product.id,
                        productName = ci.product.name,
                        quantity = ci.quantity,
                        category = ci.product.category
                    )
                }
                if (allKitchenItems.isNotEmpty()) {
                    emitKitchenTicket(
                        orderNumber = saved.receiptNumber,
                        tableOrGuest = displayCustomer,
                        orderType = "BAYAR LANGSUNG",
                        items = allKitchenItems,
                        note = notes.trim()
                    )
                }
            }
            _activeOpenBillId.value = null
            clearCart()
            _previewReceipt.value = saved
            showMessage("🎉 Transaksi ${saved.receiptNumber} berhasil!")
            autoSyncAfterWrite()
            onCompleted(saved)
        }
    }

    // --- Catalog & Stock ---
    fun saveProduct(
        existingId: String = "",
        sku: String,
        name: String,
        category: String,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        discountPercent: Double,
        stock: Int,
        minStock: Int
    ) {
        if (name.isBlank()) {
            showMessage("Nama produk wajib diisi.")
            return
        }
        viewModelScope.launch {
            val entity = ProductEntity(
                id = existingId,
                ownerUid = currentUserId,
                sku = sku.ifBlank { "PRD-${(100..999).random()}" },
                name = name.trim(),
                category = category.trim().ifBlank { "Umum" },
                unit = unit.trim().ifBlank { "pcs" },
                costPrice = costPrice.coerceAtLeast(0.0),
                sellPrice = sellPrice.coerceAtLeast(0.0),
                discountPercent = discountPercent.coerceIn(0.0, 100.0),
                stock = stock.coerceAtLeast(0),
                minStock = minStock.coerceAtLeast(0),
                active = true
            )
            repository.saveProduct(entity, initialMovement = existingId.isBlank())
            showMessage(if (existingId.isBlank()) "✅ Produk ditambahkan." else "✏️ Produk diperbarui.")
            autoSyncAfterWrite()
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            showMessage("🗑️ Produk dihapus.")
            autoSyncAfterWrite()
        }
    }

    fun adjustStock(
        product: ProductEntity,
        type: MovementType,
        quantity: Int,
        unitCost: Double,
        note: String,
        reference: String = ""
    ) {
        if (quantity <= 0) {
            showMessage("Jumlah stok harus lebih dari 0.")
            return
        }
        viewModelScope.launch {
            repository.adjustStock(product, type, quantity, unitCost, note, reference)
            showMessage("📦 ${type.label} untuk ${product.name} tercatat.")
            autoSyncAfterWrite()
        }
    }

    fun updateStockMovement(
        original: StockMovementEntity,
        newType: MovementType,
        newQuantity: Int,
        newUnitCost: Double,
        newNote: String,
        newReference: String
    ) {
        if (newQuantity <= 0) {
            showMessage("Jumlah harus lebih dari 0.")
            return
        }
        viewModelScope.launch {
            repository.updateStockMovement(original, newType, newQuantity, newUnitCost, newNote, newReference)
            showMessage("✏️ Riwayat mutasi stok diperbarui & stok disesuaikan.")
            autoSyncAfterWrite()
        }
    }

    fun deleteStockMovement(movement: StockMovementEntity, revertStock: Boolean = true) {
        viewModelScope.launch {
            repository.deleteStockMovement(movement, revertStock = revertStock)
            showMessage(
                if (revertStock) "🗑️ Mutasi dihapus & stok dikembalikan."
                else "🗑️ Riwayat mutasi dihapus."
            )
            autoSyncAfterWrite()
        }
    }

    // --- Shift Operations (Open Shift / Tutup Shift) ---
    fun openShift(cashierName: String, openingCash: Double, notes: String) {
        if (cashierName.isBlank()) {
            showMessage("Nama kasir wajib diisi.")
            return
        }
        viewModelScope.launch {
            repository.openShift(cashierName, openingCash, notes)
            showMessage("🟢 Shift dibuka oleh $cashierName! Modal awal ${Formatters.rupiah(openingCash)}.")
            autoSyncAfterWrite()
        }
    }

    fun closeShift(actualCash: Double, notes: String, onClosed: (ShiftEntity) -> Unit = {}) {
        val snap = liveShiftSnapshot.value ?: run {
            showMessage("Tidak ada shift yang sedang buka.")
            return
        }
        viewModelScope.launch {
            val closed = repository.closeShift(
                activeShift = snap.shift,
                cashSales = snap.cashSales,
                nonCashSales = snap.nonCashSales,
                drawerExpenses = snap.drawerExpenses,
                txCount = snap.txCount,
                actualCash = actualCash,
                notes = notes
            )
            val varianceText = when {
                closed.variance == 0.0 -> "Klop / Sesuai ✅"
                closed.variance > 0.0 -> "Lebih ${Formatters.rupiah(closed.variance)} 🟢"
                else -> "Kurang ${Formatters.rupiah(kotlin.math.abs(closed.variance))} 🔴"
            }
            showMessage("🔒 Shift ditutup! Selisih laci: $varianceText")
            autoSyncAfterWrite()
            onClosed(closed)
        }
    }

    // --- Customers ---
    fun saveCustomer(
        existingId: String = "",
        name: String,
        phone: String,
        tier: MemberTier,
        discountPercent: Double,
        notes: String,
        points: Int = 0,
        totalSpent: Double = 0.0
    ) {
        if (name.isBlank()) {
            showMessage("Nama pelanggan wajib diisi.")
            return
        }
        viewModelScope.launch {
            val entity = CustomerEntity(
                id = existingId,
                ownerUid = currentUserId,
                name = name.trim(),
                phone = phone.trim(),
                tier = tier.name,
                discountPercent = discountPercent.coerceIn(0.0, 100.0),
                points = points,
                totalSpent = totalSpent,
                notes = notes.trim()
            )
            repository.saveCustomer(entity)
            showMessage(if (existingId.isBlank()) "🌟 Member ditambahkan." else "✏️ Data member diperbarui.")
            autoSyncAfterWrite()
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            if (_selectedCustomer.value?.id == customerId) _selectedCustomer.value = null
            repository.deleteCustomer(customerId)
            showMessage("🗑️ Data pelanggan dihapus.")
            autoSyncAfterWrite()
        }
    }

    // --- Expenses (Pengeluaran Lengkap + Laci) ---
    fun saveExpense(
        existingId: String = "",
        title: String,
        category: String,
        amount: Double,
        note: String,
        paidFromDrawer: Boolean = true
    ) {
        if (title.isBlank() || amount <= 0.0) {
            showMessage("Judul dan nominal pengeluaran wajib diisi.")
            return
        }
        viewModelScope.launch {
            val exp = ExpenseEntity(
                id = existingId,
                ownerUid = currentUserId,
                title = title.trim(),
                category = category.trim().ifBlank { "Operasional Lain" },
                amount = amount,
                note = note.trim(),
                paidFromDrawer = paidFromDrawer,
                dateYmd = Formatters.todayYmd(),
                monthYm = Formatters.currentMonthYm()
            )
            repository.saveExpense(exp)
            val drawerNote = if (paidFromDrawer) " (dipotong dari laci)" else ""
            showMessage(
                if (existingId.isBlank()) "💸 Pengeluaran dicatat$drawerNote."
                else "✏️ Pengeluaran diperbarui."
            )
            autoSyncAfterWrite()
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            showMessage("🗑️ Pengeluaran dihapus.")
            autoSyncAfterWrite()
        }
    }

    // --- Settings, Theme & Font ---
    fun saveSettings(updated: StoreSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(updated)
            showMessage("✨ Pengaturan toko, tema & printer disimpan.")
            autoSyncAfterWrite()
        }
    }

    fun setThemeChoice(theme: AppTheme) {
        viewModelScope.launch {
            repository.saveSettings(settings.value.copy(themeKey = theme.key))
            showMessage("${theme.emoji} Tema diganti ke ${theme.label}!")
            autoSyncAfterWrite()
        }
    }

    fun setFontChoice(font: AppFont) {
        viewModelScope.launch {
            repository.saveSettings(settings.value.copy(fontKey = font.key))
            showMessage("${font.emoji} Font diganti ke ${font.label}!")
            autoSyncAfterWrite()
        }
    }

    fun saveStoreProfileExtras(extras: StoreProfileExtras) {
        _storeProfileExtras.value = extras
        Formatters.activeProfileExtras = extras
        categoryPrefs?.edit()?.apply {
            putString("profile_tagline", extras.tagline.trim())
            putString("profile_email", extras.email.trim())
            putString("profile_instagram", extras.instagram.trim())
            putString("profile_website", extras.website.trim())
            putString("profile_npwp", extras.npwp.trim())
            putString("profile_hours", extras.operatingHours.trim())
            putString("profile_header_note", extras.receiptHeaderNote.trim())
            apply()
        }
    }

    private fun loadProfileExtras(): StoreProfileExtras = StoreProfileExtras(
        tagline = categoryPrefs?.getString("profile_tagline", "").orEmpty(),
        email = categoryPrefs?.getString("profile_email", "").orEmpty(),
        instagram = categoryPrefs?.getString("profile_instagram", "").orEmpty(),
        website = categoryPrefs?.getString("profile_website", "").orEmpty(),
        npwp = categoryPrefs?.getString("profile_npwp", "").orEmpty(),
        operatingHours = categoryPrefs?.getString("profile_hours", "").orEmpty(),
        receiptHeaderNote = categoryPrefs?.getString("profile_header_note", "").orEmpty()
    )

    private fun persistParkedOrders(orders: List<ParkedOrder>) {
        val arr = JSONArray()
        orders.forEach { order ->
            val itemsArr = JSONArray()
            order.items.forEach { ci ->
                itemsArr.put(
                    JSONObject().apply {
                        put("id", ci.product.id)
                        put("sku", ci.product.sku)
                        put("name", ci.product.name)
                        put("category", ci.product.category)
                        put("unit", ci.product.unit)
                        put("costPrice", ci.product.costPrice)
                        put("sellPrice", ci.product.sellPrice)
                        put("discountPercent", ci.product.discountPercent)
                        put("stock", ci.product.stock)
                        put("qty", ci.quantity)
                        put("extraDisc", ci.extraDiscountPercent)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", order.id)
                    put("label", order.label)
                    put("createdAt", order.createdAtMillis)
                    put("customerId", order.customerId)
                    put("customerName", order.customerName)
                    put("guestName", order.guestName)
                    put("manualDiscount", order.manualDiscount)
                    put("items", itemsArr)
                }
            )
        }
        categoryPrefs?.edit()?.putString("parked_orders_json", arr.toString())?.apply()
    }

    private fun loadParkedOrders(): List<ParkedOrder> = try {
        val raw = categoryPrefs?.getString("parked_orders_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val itemsArr = obj.optJSONArray("items") ?: JSONArray()
            val items = List(itemsArr.length()) { j ->
                val itObj = itemsArr.getJSONObject(j)
                val prod = ProductEntity(
                    id = itObj.optString("id", "custom_$j"),
                    ownerUid = currentUserId,
                    sku = itObj.optString("sku", ""),
                    name = itObj.optString("name", "Item"),
                    category = itObj.optString("category", "Umum"),
                    unit = itObj.optString("unit", "pcs"),
                    costPrice = itObj.optDouble("costPrice", 0.0),
                    sellPrice = itObj.optDouble("sellPrice", 0.0),
                    discountPercent = itObj.optDouble("discountPercent", 0.0),
                    stock = itObj.optInt("stock", 99999),
                    minStock = 0,
                    active = true
                )
                CartItem(
                    product = prod,
                    quantity = itObj.optInt("qty", 1),
                    extraDiscountPercent = itObj.optDouble("extraDisc", 0.0)
                )
            }
            ParkedOrder(
                id = obj.optString("id", "hold_$i"),
                label = obj.optString("label", "Bill #${i + 1}"),
                createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis()),
                items = items,
                customerId = obj.optString("customerId", ""),
                customerName = obj.optString("customerName", ""),
                guestName = obj.optString("guestName", ""),
                manualDiscount = obj.optDouble("manualDiscount", 0.0)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    // --- Sub-Category Management (Add & Delete) ---
    private fun loadCategorySet(key: String): Set<String> =
        categoryPrefs?.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun persistCategorySet(key: String, values: Set<String>) {
        categoryPrefs?.edit()?.putStringSet(key, values.toSet())?.apply()
    }

    fun addCategory(rawName: String) {
        val clean = rawName.trim()
        if (clean.isEmpty()) {
            showMessage("Nama sub-kategori wajib diisi.")
            return
        }
        val nextCustom = _customCategories.value.filterNot { it.equals(clean, ignoreCase = true) }.toSet() + clean
        val nextHidden = _hiddenCategories.value.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        _customCategories.value = nextCustom
        _hiddenCategories.value = nextHidden
        persistCategorySet("custom_categories", nextCustom)
        persistCategorySet("hidden_categories", nextHidden)
        showMessage("🏷️ Sub-kategori \"$clean\" ditambahkan!")
    }

    fun deleteCategory(categoryName: String) {
        val clean = categoryName.trim()
        if (clean.equals("Umum", ignoreCase = true)) {
            showMessage("Sub-kategori \"Umum\" adalah kategori bawaan dan tidak dapat dihapus.")
            return
        }
        val nextCustom = _customCategories.value.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        val nextHidden = _hiddenCategories.value + clean
        _customCategories.value = nextCustom
        _hiddenCategories.value = nextHidden
        persistCategorySet("custom_categories", nextCustom)
        persistCategorySet("hidden_categories", nextHidden)

        // Move any products still assigned to the deleted sub-category into "Umum"
        viewModelScope.launch {
            val affected = products.value.filter { it.category.equals(clean, ignoreCase = true) }
            affected.forEach { prod ->
                repository.saveProduct(prod.copy(category = "Umum"), initialMovement = false)
            }
            if (affected.isNotEmpty()) autoSyncAfterWrite()
            showMessage("🗑️ Sub-kategori \"$clean\" dihapus" + if (affected.isNotEmpty()) " (${affected.size} produk dipindah ke Umum)." else ".")
        }
    }

    private fun computeBestSelling(
        txs: List<TransactionEntity>,
        prodList: List<ProductEntity>
    ): List<BestSellingProduct> {
        if (txs.isEmpty()) return emptyList()
        val categoryById = prodList.associate { it.id to it.category }
        val categoryByName = prodList.associate { it.name.lowercase() to it.category }

        data class Acc(
            val key: String,
            val name: String,
            val category: String,
            var qty: Int = 0,
            var revenue: Double = 0.0,
            var cost: Double = 0.0
        )

        val grouped = linkedMapOf<String, Acc>()
        txs.forEach { tx ->
            Formatters.decodeLineItems(tx.itemsJson).forEach { line ->
                val key = line.productId.ifBlank { line.productName.lowercase() }
                val cat = categoryById[line.productId]
                    ?: categoryByName[line.productName.lowercase()]
                    ?: "Umum"
                val acc = grouped.getOrPut(key) { Acc(key = key, name = line.productName, category = cat) }
                acc.qty += line.quantity
                acc.revenue += line.lineTotal
                acc.cost += line.unitCostPrice * line.quantity
            }
        }
        val totalQty = grouped.values.sumOf { it.qty }.coerceAtLeast(1)
        return grouped.values
            .map { acc ->
                BestSellingProduct(
                    productKey = acc.key,
                    productName = acc.name,
                    category = acc.category,
                    totalQtySold = acc.qty,
                    totalRevenue = acc.revenue,
                    totalProfit = acc.revenue - acc.cost,
                    sharePercent = (acc.qty.toDouble() / totalQty.toDouble()) * 100.0
                )
            }
            .sortedWith(compareByDescending<BestSellingProduct> { it.totalQtySold }.thenByDescending { it.totalRevenue })
    }

    private fun buildPnL(
        label: String,
        txs: List<TransactionEntity>,
        exps: List<ExpenseEntity>
    ): PnLSummary {
        val grossRevenue = txs.sumOf { it.subtotal }
        val totalDiscounts = txs.sumOf { it.productDiscount + it.memberDiscount + it.manualDiscount }
        val taxCollected = txs.sumOf { it.taxAmount }
        val netSales = (grossRevenue - totalDiscounts).coerceAtLeast(0.0)
        val cogs = txs.sumOf { it.costOfGoodsTotal }
        val grossProfit = txs.sumOf { it.grossProfit }
        val opEx = exps.sumOf { it.amount }
        val netProfit = grossProfit - opEx
        return PnLSummary(
            periodLabel = label,
            grossRevenue = grossRevenue,
            totalDiscounts = totalDiscounts,
            taxCollected = taxCollected,
            netSales = netSales,
            costOfGoodsSold = cogs,
            grossProfit = grossProfit,
            operatingExpenses = opEx,
            netProfit = netProfit
        )
    }

    // --- Display Mode ---
    fun setDisplayMode(mode: DisplayMode) {
        _displayMode.value = mode
        categoryPrefs?.edit()?.putString("display_mode", mode.name)?.apply()
        showMessage("${mode.emoji} Mode tampilan diubah ke ${mode.label}.")
    }

    // --- Multi-Printer Settings (Bluetooth / LAN / USB) ---
    fun updateMultiPrinterSettings(updated: MultiPrinterSettings) {
        _multiPrinterSettings.value = updated
        persistMultiPrinterSettings(updated)
        showMessage("🖨️ Pengaturan printer disimpan!")
    }

    private fun persistMultiPrinterSettings(mp: MultiPrinterSettings) {
        val obj = JSONObject().apply {
            put("autoPrintKitchenOnOrder", mp.autoPrintKitchenOnOrder)
            put("autoPrintKitchenOnCheckout", mp.autoPrintKitchenOnCheckout)
            put("separateKitchenFromCashier", mp.separateKitchenFromCashier)
            put("cashier", encodePrinterConfig(mp.cashierPrinter))
            put("kitchen", encodePrinterConfig(mp.kitchenPrinter))
        }
        categoryPrefs?.edit()?.putString("multi_printer_json", obj.toString())?.apply()
    }

    private fun encodePrinterConfig(cfg: PrinterConfig): JSONObject = JSONObject().apply {
        put("type", cfg.connectionType.name)
        put("name", cfg.name)
        put("btAddress", cfg.btAddress)
        put("lanHost", cfg.lanHost)
        put("lanPort", cfg.lanPort)
        put("usbDeviceName", cfg.usbDeviceName)
        put("paperWidthMm", cfg.paperWidthMm)
        put("enabled", cfg.enabled)
    }

    private fun decodePrinterConfig(obj: JSONObject?, defaultEnabled: Boolean): PrinterConfig {
        if (obj == null) return PrinterConfig(enabled = defaultEnabled)
        return PrinterConfig(
            connectionType = PrinterConnectionType.safeValueOf(obj.optString("type")),
            name = obj.optString("name", ""),
            btAddress = obj.optString("btAddress", ""),
            lanHost = obj.optString("lanHost", ""),
            lanPort = obj.optInt("lanPort", 9100).coerceIn(1, 65535),
            usbDeviceName = obj.optString("usbDeviceName", ""),
            paperWidthMm = obj.optInt("paperWidthMm", 58),
            enabled = obj.optBoolean("enabled", defaultEnabled)
        )
    }

    private fun loadMultiPrinterSettings(): MultiPrinterSettings = try {
        val raw = categoryPrefs?.getString("multi_printer_json", null)
        if (raw.isNullOrBlank()) {
            MultiPrinterSettings()
        } else {
            val obj = JSONObject(raw)
            MultiPrinterSettings(
                cashierPrinter = decodePrinterConfig(obj.optJSONObject("cashier"), defaultEnabled = true),
                kitchenPrinter = decodePrinterConfig(obj.optJSONObject("kitchen"), defaultEnabled = false),
                autoPrintKitchenOnOrder = obj.optBoolean("autoPrintKitchenOnOrder", false),
                autoPrintKitchenOnCheckout = obj.optBoolean("autoPrintKitchenOnCheckout", false),
                separateKitchenFromCashier = obj.optBoolean("separateKitchenFromCashier", true)
            )
        }
    } catch (_: Exception) {
        MultiPrinterSettings()
    }

    // --- Open Bill & Close Bill ---
    fun createOpenBill(tableOrGuest: String, note: String, sendToKitchen: Boolean) {
        val currentItems = _cart.value
        if (currentItems.isEmpty()) {
            showMessage("Keranjang kosong, tambahkan menu terlebih dahulu.")
            return
        }
        val cleanTable = tableOrGuest.trim().ifBlank { "Meja ${_openBills.value.size + 1}" }
        val customer = _selectedCustomer.value
        val billSeq = (_openBills.value.size + 1).toString().padStart(3, '0')
        val billNo = "OB-${Formatters.todayOrderPrefix().takeLast(4)}-$billSeq"
        val sentMap = if (sendToKitchen) {
            currentItems.groupBy { it.product.id }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        } else emptyMap()

        val bill = OpenBill(
            billNumber = billNo,
            tableOrGuest = cleanTable,
            items = currentItems,
            sentQtyByProductId = sentMap,
            customerId = customer?.id.orEmpty(),
            customerName = customer?.name.orEmpty(),
            note = note.trim(),
            manualDiscount = _manualDiscountAmount.value
        )
        val updated = listOf(bill) + _openBills.value
        _openBills.value = updated
        persistOpenBills(updated)

        if (sendToKitchen) {
            emitKitchenTicket(
                orderNumber = billNo,
                tableOrGuest = cleanTable,
                orderType = "OPEN BILL",
                items = currentItems.map { ci ->
                    KitchenTicketItem(
                        productId = ci.product.id,
                        productName = ci.product.name,
                        quantity = ci.quantity,
                        category = ci.product.category
                    )
                },
                note = note.trim()
            )
        }
        clearCart()
        showMessage("📋 Open Bill \"$cleanTable\" dibuat" + if (sendToKitchen) " & dikirim ke Dapur!" else "!")
    }

    fun startEditingOpenBill(bill: OpenBill) {
        _activeOpenBillId.value = bill.id
        _cart.value = bill.items
        _selectedCustomer.value = if (bill.customerId.isNotBlank()) {
            customers.value.firstOrNull { it.id == bill.customerId }
        } else null
        _manualDiscountAmount.value = bill.manualDiscount
        showMessage("➕ Tambah menu untuk \"${bill.tableOrGuest}\" lalu klik Update Bill.")
    }

    fun saveUpdatesToActiveOpenBill(sendAdditionsToKitchen: Boolean = true) {
        val billId = _activeOpenBillId.value ?: return
        val existing = _openBills.value.firstOrNull { it.id == billId } ?: run {
            _activeOpenBillId.value = null
            return
        }
        val currentItems = _cart.value
        if (currentItems.isEmpty()) {
            showMessage("Keranjang kosong.")
            return
        }
        val deltaItems = computeKitchenDeltaItems(existing.sentQtyByProductId, currentItems)
        val nextSentMap = if (sendAdditionsToKitchen) {
            currentItems.groupBy { it.product.id }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        } else existing.sentQtyByProductId

        val updatedBill = existing.copy(
            items = currentItems,
            sentQtyByProductId = nextSentMap,
            customerId = _selectedCustomer.value?.id.orEmpty(),
            customerName = _selectedCustomer.value?.name.orEmpty(),
            manualDiscount = _manualDiscountAmount.value,
            updatedAtMillis = System.currentTimeMillis()
        )
        val nextList = _openBills.value.map { if (it.id == billId) updatedBill else it }
        _openBills.value = nextList
        persistOpenBills(nextList)

        if (sendAdditionsToKitchen && deltaItems.isNotEmpty()) {
            emitKitchenTicket(
                orderNumber = existing.billNumber,
                tableOrGuest = existing.tableOrGuest,
                orderType = "TAMBAHAN",
                items = deltaItems,
                note = existing.note
            )
        }
        _activeOpenBillId.value = null
        clearCart()
        showMessage(
            if (deltaItems.isNotEmpty()) "🔥 Tambahan menu \"${existing.tableOrGuest}\" disimpan & dikirim ke Dapur!"
            else "✅ Open Bill \"${existing.tableOrGuest}\" diperbarui."
        )
    }

    fun cancelActiveOpenBillEdit() {
        _activeOpenBillId.value = null
        clearCart()
    }

    fun loadOpenBillForCloseCheckout(bill: OpenBill) {
        _activeOpenBillId.value = bill.id
        _cart.value = bill.items
        _selectedCustomer.value = if (bill.customerId.isNotBlank()) {
            customers.value.firstOrNull { it.id == bill.customerId }
        } else null
        _manualDiscountAmount.value = bill.manualDiscount
    }

    fun deleteOpenBill(billId: String) {
        if (_activeOpenBillId.value == billId) {
            _activeOpenBillId.value = null
            clearCart()
        }
        removeOpenBillSilently(billId)
        showMessage("🗑️ Open Bill dibatalkan.")
    }

    private fun removeOpenBillSilently(billId: String) {
        val remaining = _openBills.value.filterNot { it.id == billId }
        _openBills.value = remaining
        persistOpenBills(remaining)
    }

    private fun computeKitchenDeltaItems(
        alreadySent: Map<String, Int>,
        currentItems: List<CartItem>
    ): List<KitchenTicketItem> {
        val grouped = currentItems.groupBy { it.product.id }
        return grouped.mapNotNull { (prodId, list) ->
            val totalQty = list.sumOf { it.quantity }
            val prevQty = alreadySent[prodId] ?: 0
            val diff = totalQty - prevQty
            if (diff > 0) {
                val sample = list.first().product
                KitchenTicketItem(
                    productId = prodId,
                    productName = sample.name,
                    quantity = diff,
                    category = sample.category
                )
            } else null
        }
    }

    private fun persistOpenBills(bills: List<OpenBill>) {
        val arr = JSONArray()
        bills.forEach { bill ->
            val itemsArr = JSONArray()
            bill.items.forEach { ci ->
                itemsArr.put(
                    JSONObject().apply {
                        put("id", ci.product.id)
                        put("sku", ci.product.sku)
                        put("name", ci.product.name)
                        put("category", ci.product.category)
                        put("unit", ci.product.unit)
                        put("costPrice", ci.product.costPrice)
                        put("sellPrice", ci.product.sellPrice)
                        put("discountPercent", ci.product.discountPercent)
                        put("stock", ci.product.stock)
                        put("qty", ci.quantity)
                        put("extraDisc", ci.extraDiscountPercent)
                    }
                )
            }
            val sentObj = JSONObject()
            bill.sentQtyByProductId.forEach { (k, v) -> sentObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("id", bill.id)
                    put("billNumber", bill.billNumber)
                    put("tableOrGuest", bill.tableOrGuest)
                    put("customerId", bill.customerId)
                    put("customerName", bill.customerName)
                    put("note", bill.note)
                    put("manualDiscount", bill.manualDiscount)
                    put("createdAt", bill.createdAtMillis)
                    put("updatedAt", bill.updatedAtMillis)
                    put("items", itemsArr)
                    put("sentMap", sentObj)
                }
            )
        }
        categoryPrefs?.edit()?.putString("open_bills_json", arr.toString())?.apply()
    }

    private fun loadOpenBills(): List<OpenBill> = try {
        val raw = categoryPrefs?.getString("open_bills_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val itemsArr = obj.optJSONArray("items") ?: JSONArray()
            val items = List(itemsArr.length()) { j ->
                val itObj = itemsArr.getJSONObject(j)
                val prod = ProductEntity(
                    id = itObj.optString("id", "custom_$j"),
                    ownerUid = currentUserId,
                    sku = itObj.optString("sku", ""),
                    name = itObj.optString("name", "Item"),
                    category = itObj.optString("category", "Umum"),
                    unit = itObj.optString("unit", "pcs"),
                    costPrice = itObj.optDouble("costPrice", 0.0),
                    sellPrice = itObj.optDouble("sellPrice", 0.0),
                    discountPercent = itObj.optDouble("discountPercent", 0.0),
                    stock = itObj.optInt("stock", 99999),
                    minStock = 0,
                    active = true
                )
                CartItem(
                    product = prod,
                    quantity = itObj.optInt("qty", 1),
                    extraDiscountPercent = itObj.optDouble("extraDisc", 0.0)
                )
            }
            val sentObj = obj.optJSONObject("sentMap")
            val sentMap = mutableMapOf<String, Int>()
            if (sentObj != null) {
                val keys = sentObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    sentMap[k] = sentObj.optInt(k, 0)
                }
            }
            OpenBill(
                id = obj.optString("id", "bill_$i"),
                billNumber = obj.optString("billNumber", "OB-${i + 1}"),
                tableOrGuest = obj.optString("tableOrGuest", "Meja ${i + 1}"),
                items = items,
                sentQtyByProductId = sentMap,
                customerId = obj.optString("customerId", ""),
                customerName = obj.optString("customerName", ""),
                note = obj.optString("note", ""),
                manualDiscount = obj.optDouble("manualDiscount", 0.0),
                createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAtMillis = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    // --- Kitchen Display System (KDS) ---
    fun emitKitchenTicket(
        orderNumber: String,
        tableOrGuest: String,
        orderType: String,
        items: List<KitchenTicketItem>,
        note: String = ""
    ) {
        if (items.isEmpty()) return
        val seq = (_kitchenTickets.value.size + 1).toString().padStart(3, '0')
        val ticket = KitchenTicket(
            ticketNumber = "KOT-${Formatters.todayOrderPrefix().takeLast(4)}-$seq",
            orderNumber = orderNumber,
            tableOrGuest = tableOrGuest.ifBlank { "Umum" },
            orderType = orderType,
            items = items,
            note = note,
            status = KitchenTicketStatus.NEW,
            dateYmd = Formatters.todayYmd()
        )
        val updated = listOf(ticket) + _kitchenTickets.value
        _kitchenTickets.value = updated
        persistKitchenTickets(updated)
    }

    fun updateKitchenTicketStatus(ticketId: String, status: KitchenTicketStatus) {
        val updated = _kitchenTickets.value.map {
            if (it.id == ticketId) it.copy(status = status, updatedAtMillis = System.currentTimeMillis())
            else it
        }
        _kitchenTickets.value = updated
        persistKitchenTickets(updated)
        showMessage("${status.emoji} Status tiket diubah ke ${status.label}.")
    }

    fun deleteKitchenTicket(ticketId: String) {
        val updated = _kitchenTickets.value.filterNot { it.id == ticketId }
        _kitchenTickets.value = updated
        persistKitchenTickets(updated)
    }

    fun clearServedKitchenTickets() {
        val updated = _kitchenTickets.value.filterNot { it.status == KitchenTicketStatus.SERVED }
        _kitchenTickets.value = updated
        persistKitchenTickets(updated)
        showMessage("🧹 Tiket yang sudah selesai dibersihkan.")
    }

    private fun persistKitchenTickets(list: List<KitchenTicket>) {
        val arr = JSONArray()
        list.take(100).forEach { tk ->
            val itemsArr = JSONArray()
            tk.items.forEach { it ->
                itemsArr.put(
                    JSONObject().apply {
                        put("productId", it.productId)
                        put("productName", it.productName)
                        put("quantity", it.quantity)
                        put("note", it.note)
                        put("category", it.category)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", tk.id)
                    put("ticketNumber", tk.ticketNumber)
                    put("orderNumber", tk.orderNumber)
                    put("tableOrGuest", tk.tableOrGuest)
                    put("orderType", tk.orderType)
                    put("note", tk.note)
                    put("status", tk.status.name)
                    put("createdAt", tk.createdAtMillis)
                    put("updatedAt", tk.updatedAtMillis)
                    put("dateYmd", tk.dateYmd)
                    put("items", itemsArr)
                }
            )
        }
        categoryPrefs?.edit()?.putString("kds_tickets_json", arr.toString())?.apply()
    }

    private fun loadKitchenTickets(): List<KitchenTicket> = try {
        val raw = categoryPrefs?.getString("kds_tickets_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val itemsArr = obj.optJSONArray("items") ?: JSONArray()
            val items = List(itemsArr.length()) { j ->
                val itObj = itemsArr.getJSONObject(j)
                KitchenTicketItem(
                    productId = itObj.optString("productId", ""),
                    productName = itObj.optString("productName", "Menu"),
                    quantity = itObj.optInt("quantity", 1),
                    note = itObj.optString("note", ""),
                    category = itObj.optString("category", "Umum")
                )
            }
            KitchenTicket(
                id = obj.optString("id", "kds_$i"),
                ticketNumber = obj.optString("ticketNumber", "KOT-${i + 1}"),
                orderNumber = obj.optString("orderNumber", ""),
                tableOrGuest = obj.optString("tableOrGuest", "Umum"),
                orderType = obj.optString("orderType", "BAYAR LANGSUNG"),
                items = items,
                note = obj.optString("note", ""),
                status = KitchenTicketStatus.safeValueOf(obj.optString("status")),
                createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAtMillis = obj.optLong("updatedAt", System.currentTimeMillis()),
                dateYmd = obj.optString("dateYmd", Formatters.todayYmd())
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    // --- Paket Hemat (Value Combo Deals) ---
    fun setPackagesFeatureEnabled(enabled: Boolean) {
        _packagesFeatureEnabled.value = enabled
        categoryPrefs?.edit()?.putBoolean("paket_hemat_enabled", enabled)?.apply()
        showMessage(if (enabled) "🎁 Menu Paket Hemat DIAKTIFKAN!" else "🎁 Menu Paket Hemat DINONAKTIFKAN.")
    }

    fun saveValuePackage(pkg: ValuePackage) {
        val exists = _valuePackages.value.any { it.id == pkg.id }
        val updated = if (exists) {
            _valuePackages.value.map { if (it.id == pkg.id) pkg else it }
        } else {
            listOf(pkg) + _valuePackages.value
        }
        _valuePackages.value = updated
        persistValuePackages(updated)
        showMessage(if (exists) "✏️ Paket \"${pkg.name}\" diperbarui." else "🎁 Paket Hemat \"${pkg.name}\" ditambahkan!")
    }

    fun toggleValuePackageEnabled(packageId: String, enabled: Boolean) {
        val updated = _valuePackages.value.map { if (it.id == packageId) it.copy(enabled = enabled) else it }
        _valuePackages.value = updated
        persistValuePackages(updated)
    }

    fun deleteValuePackage(packageId: String) {
        val updated = _valuePackages.value.filterNot { it.id == packageId }
        _valuePackages.value = updated
        persistValuePackages(updated)
        showMessage("🗑️ Paket Hemat dihapus.")
    }

    fun addValuePackageToCart(pkg: ValuePackage) {
        if (!pkg.enabled) return
        val descSuffix = pkg.contentsSummary.ifBlank { pkg.description }
        val displayName = if (descSuffix.isNotBlank()) "${pkg.emoji} ${pkg.name} ($descSuffix)" else "${pkg.emoji} ${pkg.name}"
        val bundleProduct = ProductEntity(
            id = "custom_bundle_${pkg.id}",
            ownerUid = currentUserId,
            sku = "PAKET",
            name = displayName,
            category = "Paket Hemat",
            unit = "paket",
            costPrice = pkg.totalCostPrice,
            sellPrice = pkg.bundlePrice,
            discountPercent = 0.0,
            stock = 99999,
            minStock = 0,
            active = true
        )
        _cart.update { list ->
            val existing = list.firstOrNull { it.product.id == bundleProduct.id }
            if (existing != null) {
                list.map { if (it.product.id == bundleProduct.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                list + CartItem(product = bundleProduct, quantity = 1)
            }
        }
        showMessage("🎁 ${pkg.name} masuk keranjang!")
    }

    private fun persistValuePackages(list: List<ValuePackage>) {
        val arr = JSONArray()
        list.forEach { pkg ->
            val itemsArr = JSONArray()
            pkg.items.forEach { it ->
                itemsArr.put(
                    JSONObject().apply {
                        put("productId", it.productId)
                        put("productName", it.productName)
                        put("quantity", it.quantity)
                        put("normalUnitPrice", it.normalUnitPrice)
                        put("unitCostPrice", it.unitCostPrice)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", pkg.id)
                    put("name", pkg.name)
                    put("description", pkg.description)
                    put("emoji", pkg.emoji)
                    put("bundlePrice", pkg.bundlePrice)
                    put("enabled", pkg.enabled)
                    put("createdAt", pkg.createdAtMillis)
                    put("items", itemsArr)
                }
            )
        }
        categoryPrefs?.edit()?.putString("value_packages_json", arr.toString())?.apply()
    }

    private fun loadValuePackages(): List<ValuePackage> = try {
        val raw = categoryPrefs?.getString("value_packages_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val itemsArr = obj.optJSONArray("items") ?: JSONArray()
            val items = List(itemsArr.length()) { j ->
                val itObj = itemsArr.getJSONObject(j)
                ValuePackageItem(
                    productId = itObj.optString("productId", ""),
                    productName = itObj.optString("productName", "Menu"),
                    quantity = itObj.optInt("quantity", 1),
                    normalUnitPrice = itObj.optDouble("normalUnitPrice", 0.0),
                    unitCostPrice = itObj.optDouble("unitCostPrice", 0.0)
                )
            }
            ValuePackage(
                id = obj.optString("id", "pkg_$i"),
                name = obj.optString("name", "Paket Hemat"),
                description = obj.optString("description", ""),
                emoji = obj.optString("emoji", "🍱"),
                items = items,
                bundlePrice = obj.optDouble("bundlePrice", 0.0),
                enabled = obj.optBoolean("enabled", true),
                createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
