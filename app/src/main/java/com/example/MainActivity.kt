package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.PosDatabase
import com.example.data.remote.FirestoreSyncService
import com.example.data.repository.PosRepository
import com.example.ui.components.AuthScreen
import com.example.ui.components.ReceiptPreviewSheet
import com.example.ui.components.performSignOut
import com.example.data.model.DisplayMode
import com.example.data.model.KitchenTicketStatus
import com.example.ui.components.DisplayModeSwitchButton
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KitchenDisplayScreen
import com.example.ui.screens.PosCashierScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.KasirKitaTheme
import com.example.util.ConnectivityObserver
import com.example.viewmodel.PosViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
    val primaryBar: Boolean
)

private val appDestinations = listOf(
    NavDestination("dashboard", "Beranda", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, true),
    NavDestination("pos", "Kasir", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, true),
    NavDestination("kds", "Dapur", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, true),
    NavDestination("inventory", "Stok", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, true),
    NavDestination("reports", "Laporan", Icons.Rounded.Assessment, Icons.Outlined.Assessment, true),
    NavDestination("customers", "Member", Icons.Rounded.Groups, Icons.Outlined.Groups, false),
    NavDestination("settings", "Setelan", Icons.Rounded.Settings, Icons.Outlined.Settings, false),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KasirKitaTheme {
                KasirKitaRoot()
            }
        }
    }
}

@Composable
private fun KasirKitaRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            KasirKitaAppShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun KasirKitaAppShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PosViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = PosDatabase.getInstance(app)
                val syncService = FirestoreSyncService(firestore)
                val repo = PosRepository(localDb, syncService, currentUserId)
                val connectivity = ConnectivityObserver(app)
                val categoryPrefs = app.getSharedPreferences(
                    "kasirkita_categories_$currentUserId",
                    Context.MODE_PRIVATE
                )
                PosViewModel(repo, connectivity, currentUserId, categoryPrefs)
            }
        }
    )

    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val todayTransactions by viewModel.todayTransactions.collectAsStateWithLifecycle()
    val nextOrderNumber by viewModel.nextOrderNumber.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val topProductsToday by viewModel.topProductsToday.collectAsStateWithLifecycle()
    val topProductsMonth by viewModel.topProductsMonth.collectAsStateWithLifecycle()
    val topProductsAll by viewModel.topProductsAll.collectAsStateWithLifecycle()
    val movements by viewModel.movements.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val shifts by viewModel.shifts.collectAsStateWithLifecycle()
    val liveShiftSnapshot by viewModel.liveShiftSnapshot.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storeProfileExtras by viewModel.storeProfileExtras.collectAsStateWithLifecycle()
    val parkedOrders by viewModel.parkedOrders.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val cartTotals by viewModel.cartTotals.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val manualDiscount by viewModel.manualDiscountAmount.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val dailySales by viewModel.dailySales7Days.collectAsStateWithLifecycle()
    val monthlyMovements by viewModel.monthlyMovements6Months.collectAsStateWithLifecycle()
    val paymentBreakdown by viewModel.paymentBreakdownToday.collectAsStateWithLifecycle()
    val pnlToday by viewModel.pnlToday.collectAsStateWithLifecycle()
    val pnlMonth by viewModel.pnlCurrentMonth.collectAsStateWithLifecycle()
    val previewReceipt by viewModel.previewReceipt.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    val multiPrinterSettings by viewModel.multiPrinterSettings.collectAsStateWithLifecycle()
    val kitchenTickets by viewModel.kitchenTickets.collectAsStateWithLifecycle()
    val openBills by viewModel.openBills.collectAsStateWithLifecycle()
    val activeOpenBillId by viewModel.activeOpenBillId.collectAsStateWithLifecycle()
    val valuePackages by viewModel.valuePackages.collectAsStateWithLifecycle()
    val packagesFeatureEnabled by viewModel.packagesFeatureEnabled.collectAsStateWithLifecycle()
    val activeKdsCount = remember(kitchenTickets) {
        kitchenTickets.count { it.status != KitchenTicketStatus.SERVED }
    }

    val currentTheme = remember(settings.themeKey) { AppTheme.fromKey(settings.themeKey) }
    val currentFont = remember(settings.fontKey) { AppFont.fromKey(settings.fontKey) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg != null) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearMessage()
        }
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "dashboard"

    fun navigateTo(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo("dashboard") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    KasirKitaTheme(
        themeChoice = currentTheme,
        fontChoice = currentFont
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val effectiveMode = when (displayMode) {
                DisplayMode.AUTO -> when {
                    maxWidth >= 960.dp -> DisplayMode.PC
                    maxWidth >= 600.dp -> DisplayMode.TABLET
                    else -> DisplayMode.ANDROID
                }
                else -> displayMode
            }
            val useBottomBar = effectiveMode == DisplayMode.ANDROID
            val useRail = effectiveMode == DisplayMode.TABLET
            val usePcSidebar = effectiveMode == DisplayMode.PC

            Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (useBottomBar) {
                    NavigationBar {
                        appDestinations.filter { it.primaryBar }.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    if (dest.route == "kds" && activeKdsCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeKdsCount") } }) {
                                            Icon(
                                                imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        header = {
                            DisplayModeSwitchButton(
                                currentMode = displayMode,
                                onSelectMode = viewModel::setDisplayMode
                            )
                        }
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    if (dest.route == "kds" && activeKdsCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeKdsCount") } }) {
                                            Icon(
                                                imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                } else if (usePcSidebar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .width(196.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "🛒 KasirKita PC",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FreshBlue
                            )
                            Text(
                                text = settings.storeName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(6.dp))
                            DisplayModeSwitchButton(
                                currentMode = displayMode,
                                onSelectMode = viewModel::setDisplayMode
                            )
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(6.dp))
                            appDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                Surface(
                                    onClick = { navigateTo(dest.route) },
                                    color = if (selected) FreshBlueSoft else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("pc_nav_${dest.route}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                                contentDescription = dest.label,
                                                tint = if (selected) FreshBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) FreshBlue else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (dest.route == "kds" && activeKdsCount > 0) {
                                            Badge { Text("$activeKdsCount") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "dashboard",
                    modifier = Modifier.weight(1f)
                ) {
                    composable("dashboard") {
                        DashboardScreen(
                            settings = settings,
                            syncState = syncState,
                            pnlToday = pnlToday,
                            pnlMonth = pnlMonth,
                            dailySales = dailySales,
                            paymentBreakdown = paymentBreakdown,
                            topProductsToday = topProductsToday,
                            products = products,
                            recentTransactions = transactions,
                            customerCount = customers.size,
                            liveShiftSnapshot = liveShiftSnapshot,
                            currentTheme = currentTheme,
                            currentFont = currentFont,
                            onThemeChange = viewModel::setThemeChoice,
                            onFontChange = viewModel::setFontChoice,
                            onOpenShift = viewModel::openShift,
                            onCloseShift = { actual, note -> viewModel.closeShift(actual, note) },
                            onSyncClick = { viewModel.triggerSync(silent = false) },
                            onNavigatePos = { navigateTo("pos") },
                            onNavigateInventory = { navigateTo("inventory") },
                            onNavigateReports = { navigateTo("reports") },
                            onNavigateCustomers = { navigateTo("customers") },
                            onNavigateSettings = { navigateTo("settings") },
                            onOpenReceipt = viewModel::openReceiptPreview
                        )
                    }
                    composable("pos") {
                        PosCashierScreen(
                            products = products,
                            customers = customers,
                            cart = cart,
                            cartTotals = cartTotals,
                            selectedCustomer = selectedCustomer,
                            manualDiscount = manualDiscount,
                            settings = settings,
                            syncState = syncState,
                            nextOrderNumber = nextOrderNumber,
                            todayTransactions = todayTransactions,
                            parkedOrders = parkedOrders,
                            liveShiftSnapshot = liveShiftSnapshot,
                            categories = categories,
                            displayMode = displayMode,
                            effectiveMode = effectiveMode,
                            multiPrinterSettings = multiPrinterSettings,
                            openBills = openBills,
                            activeOpenBillId = activeOpenBillId,
                            activeKdsCount = activeKdsCount,
                            valuePackages = valuePackages,
                            packagesFeatureEnabled = packagesFeatureEnabled,
                            onDisplayModeChange = viewModel::setDisplayMode,
                            onCreateOpenBill = viewModel::createOpenBill,
                            onEditOpenBill = viewModel::startEditingOpenBill,
                            onSaveOpenBillUpdates = { viewModel.saveUpdatesToActiveOpenBill(true) },
                            onCancelOpenBillEdit = viewModel::cancelActiveOpenBillEdit,
                            onLoadOpenBillForClose = viewModel::loadOpenBillForCloseCheckout,
                            onDeleteOpenBill = viewModel::deleteOpenBill,
                            onTogglePackagesFeature = viewModel::setPackagesFeatureEnabled,
                            onTogglePackageEnabled = viewModel::toggleValuePackageEnabled,
                            onSavePackage = viewModel::saveValuePackage,
                            onDeletePackage = viewModel::deleteValuePackage,
                            onAddPackageToCart = viewModel::addValuePackageToCart,
                            onNavigateKds = { navigateTo("kds") },
                            onAddCategory = viewModel::addCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onParkCart = { label -> viewModel.parkCurrentCart(label) },
                            onResumeParkedOrder = viewModel::resumeParkedOrder,
                            onDeleteParkedOrder = viewModel::deleteParkedOrder,
                            onAddCustomItem = viewModel::addCustomCartItem,
                            onUpdateItemDiscount = viewModel::updateCartItemDiscount,
                            onQuickExpense = { title, cat, amt, note, fromDrawer ->
                                viewModel.saveExpense("", title, cat, amt, note, fromDrawer)
                            },
                            onOpenShift = viewModel::openShift,
                            onCloseShift = { actual, note -> viewModel.closeShift(actual, note) },
                            onOpenReceipt = viewModel::openReceiptPreview,
                            onNotify = viewModel::showMessage,
                            onSyncClick = { viewModel.triggerSync(silent = false) },
                            onAddToCart = viewModel::addToCart,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onSelectCustomer = viewModel::selectCustomer,
                            onSetManualDiscount = viewModel::setManualDiscount,
                            onClearCart = viewModel::clearCart,
                            onCheckout = { method, paid, note, guestName ->
                                viewModel.checkout(method, paid, note, guestName) {}
                            },
                            onNavigateInventory = { navigateTo("inventory") },
                            onNavigateSettings = { navigateTo("settings") }
                        )
                    }
                    composable("kds") {
                        KitchenDisplayScreen(
                            tickets = kitchenTickets,
                            settings = settings,
                            printerSettings = multiPrinterSettings,
                            displayMode = effectiveMode,
                            onUpdateStatus = viewModel::updateKitchenTicketStatus,
                            onDeleteTicket = viewModel::deleteKitchenTicket,
                            onClearServed = viewModel::clearServedKitchenTickets,
                            onNotify = viewModel::showMessage
                        )
                    }
                    composable("inventory") {
                        InventoryScreen(
                            products = products,
                            movements = movements,
                            monthlyPoints = monthlyMovements,
                            categories = categories,
                            onAddCategory = viewModel::addCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onSaveProduct = viewModel::saveProduct,
                            onDeleteProduct = viewModel::deleteProduct,
                            onAdjustStock = { prod, type, qty, cost, note ->
                                viewModel.adjustStock(prod, type, qty, cost, note)
                            },
                            onUpdateMovement = viewModel::updateStockMovement,
                            onDeleteMovement = viewModel::deleteStockMovement
                        )
                    }
                    composable("reports") {
                        ReportsScreen(
                            settings = settings,
                            pnlToday = pnlToday,
                            pnlMonth = pnlMonth,
                            dailySales = dailySales,
                            transactions = transactions,
                            expenses = expenses,
                            shifts = shifts,
                            liveShiftSnapshot = liveShiftSnapshot,
                            topProductsToday = topProductsToday,
                            topProductsMonth = topProductsMonth,
                            topProductsAll = topProductsAll,
                            onSaveExpense = viewModel::saveExpense,
                            onDeleteExpense = viewModel::deleteExpense,
                            onOpenShift = viewModel::openShift,
                            onCloseShift = { actual, note -> viewModel.closeShift(actual, note) },
                            onOpenReceipt = viewModel::openReceiptPreview,
                            onNotify = viewModel::showMessage
                        )
                    }
                    composable("customers") {
                        CustomersScreen(
                            customers = customers,
                            onSaveCustomer = viewModel::saveCustomer,
                            onDeleteCustomer = viewModel::deleteCustomer,
                            onNotify = viewModel::showMessage
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            settings = settings,
                            profileExtras = storeProfileExtras,
                            syncState = syncState,
                            userEmail = userEmail,
                            currentTheme = currentTheme,
                            currentFont = currentFont,
                            displayMode = displayMode,
                            multiPrinterSettings = multiPrinterSettings,
                            packagesFeatureEnabled = packagesFeatureEnabled,
                            onDisplayModeChange = viewModel::setDisplayMode,
                            onUpdateMultiPrinter = viewModel::updateMultiPrinterSettings,
                            onTogglePackagesFeature = viewModel::setPackagesFeatureEnabled,
                            onThemeChange = viewModel::setThemeChoice,
                            onFontChange = viewModel::setFontChoice,
                            onSaveSettings = viewModel::saveSettings,
                            onSaveProfileExtras = viewModel::saveStoreProfileExtras,
                            onSyncNow = { viewModel.triggerSync(silent = false) },
                            onSignOut = {
                                performSignOut(credentialManager, scope)
                            },
                            onNotify = viewModel::showMessage
                        )
                    }
                }
            }
        }

        if (previewReceipt != null) {
            ReceiptPreviewSheet(
                transaction = previewReceipt!!,
                settings = settings,
                multiPrinterSettings = multiPrinterSettings,
                onDismiss = viewModel::closeReceiptPreview,
                onNotify = viewModel::showMessage
            )
        }
    }
    }
}
