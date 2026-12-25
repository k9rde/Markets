package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.isFirebaseAvailable
import com.example.auth.onGoogleSignInClicked
import com.example.auth.safeFirebaseAuth
import com.example.auth.signOut
import com.example.data.AppLockScope
import com.example.data.AppUpdateUiState
import com.example.data.GuestCloudMigrationHelper
import com.example.data.InventoryRepository
import com.example.data.SettingsRepository
import com.example.data.local.GuestInventoryDatabase
import com.example.data.local.LocalInventoryRepository
import com.example.model.DebtRecord
import com.example.model.ExpenseRecord
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.example.notifications.ExpiryNotificationHelper
import com.example.ui.screens.AddEditDebtSheet
import com.example.ui.screens.AddEditExpenseSheet
import com.example.ui.screens.AddEditProductSheet
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.BarcodeScannerDialog
import com.example.ui.screens.CircularSearchButton
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LiquidGlassAmbientBackground
import com.example.ui.screens.LiquidGlassPanel
import com.example.ui.screens.PartnerManagementDialog
import com.example.ui.screens.QuickProductSearchSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StocktakeScreen
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    currentUserId: String,
    settingsRepository: SettingsRepository,
    isGuestMode: Boolean = false,
    onExitGuest: () -> Unit = {},
    onLockAppStartup: () -> Unit = {},
    onMarkStartupUnlocked: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val viewModel: InventoryViewModel = viewModel(
        key = "${currentUserId}_$isGuestMode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode || !isFirebaseAvailable(app)) {
                    LocalInventoryRepository(GuestInventoryDatabase.getInstance(app))
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    InventoryRepository(db)
                }
                InventoryViewModel(dataSource, settingsRepository, currentUserId)
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeStoreSession by viewModel.activeStoreSession.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val itemsState by viewModel.itemsState.collectAsStateWithLifecycle()
    val logsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val debtsState by viewModel.debtsState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val summary by viewModel.storeSummary.collectAsStateWithLifecycle()
    val debtSummary by viewModel.debtSummary.collectAsStateWithLifecycle()
    val expenseSummary by viewModel.expenseSummary.collectAsStateWithLifecycle()
    val netEstimatedProfit by viewModel.netEstimatedProfit.collectAsStateWithLifecycle()
    val filteredInventory by viewModel.filteredInventory.collectAsStateWithLifecycle()
    val groupedFilteredInventory by viewModel.groupedFilteredInventory.collectAsStateWithLifecycle()
    val batchMetaMap by viewModel.batchMetaMap.collectAsStateWithLifecycle()
    val groupedProductView by viewModel.groupedProductView.collectAsStateWithLifecycle()
    val filteredDebts by viewModel.filteredDebts.collectAsStateWithLifecycle()
    val filteredExpenses by viewModel.filteredExpenses.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val alertsFilter by viewModel.alertsFilter.collectAsStateWithLifecycle()
    val debtSearchQuery by viewModel.debtSearchQuery.collectAsStateWithLifecycle()
    val selectedDebtFilter by viewModel.selectedDebtFilter.collectAsStateWithLifecycle()
    val expenseSearchQuery by viewModel.expenseSearchQuery.collectAsStateWithLifecycle()
    val selectedExpenseCategory by viewModel.selectedExpenseCategory.collectAsStateWithLifecycle()
    val stocktakeDrafts by viewModel.stocktakeDrafts.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val isSyncingFx by viewModel.isSyncingFx.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddEditProductSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var templateBatchItem by remember { mutableStateOf<InventoryItem?>(null) }
    var initialScannedBarcode by remember { mutableStateOf("") }
    var initialProductName by remember { mutableStateOf("") }
    var initialProductCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var showQuickBarcodeScanner by remember { mutableStateOf(false) }
    var showQuickProductSearchSheet by remember { mutableStateOf(false) }
    var showPartnerManagementDialog by remember { mutableStateOf(false) }

    var showAddEditDebtSheet by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtRecord?>(null) }

    var showExpensesScreen by remember { mutableStateOf(false) }
    var showAddEditExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }

    var showSettingsScreen by remember { mutableStateOf(false) }
    var isLinkingGoogleAccount by remember { mutableStateOf(false) }
    var isSensitiveUnlocked by remember { mutableStateOf(false) }
    var hasNotifiedOnSession by remember(currentUserId) { mutableStateOf(false) }

    val notifyReadOnly: () -> Unit = {
        scope.launch {
            snackbarHostState.showSnackbar("حسابك بصلاحية «شريك مشاهد» للقراءة فقط")
        }
    }

    LaunchedEffect(settings.appLockEnabled) {
        if (!settings.appLockEnabled) {
            isSensitiveUnlocked = false
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncIraqiUsdRateFromSite(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(itemsState, settings) {
        val loaded = (itemsState as? UiState.Success)?.data
        if (loaded != null && !hasNotifiedOnSession && settings.autoNotifyOnStart) {
            val todayMillis = ExpiryEvaluator.todayUtcMidnightMillis()
            val earlyDays = settings.earlyWarningDays.toLong()
            val finalDays = settings.finalWarningDays.toLong()
            val hasUrgentAlerts = loaded.any { item ->
                if (item.quantity <= 0L) return@any false
                val level = ExpiryEvaluator.evaluate(
                    expirationDateMillis = item.expirationDateMillis,
                    referenceTodayUtcMillis = todayMillis,
                    earlyWarningDays = earlyDays,
                    finalWarningDays = finalDays
                ).level
                level == ExpiryAlertLevel.EXPIRED ||
                    level == ExpiryAlertLevel.FINAL_WARNING_1_WEEK ||
                    level == ExpiryAlertLevel.WARNING_2_WEEKS
            }
            hasNotifiedOnSession = true
            if (hasUrgentAlerts) {
                ExpiryNotificationHelper.dispatchExpiryAlerts(
                    context = context,
                    items = loaded,
                    earlyWarningDays = earlyDays,
                    finalWarningDays = finalDays
                )
            }
        }
    }

    BackHandler(
        enabled = !showSettingsScreen &&
            !showExpensesScreen &&
            selectedTab != MainTab.DASHBOARD &&
            !showAddEditProductSheet &&
            !showAddEditDebtSheet &&
            !showAddEditExpenseSheet &&
            !showQuickBarcodeScanner &&
            !showQuickProductSearchSheet &&
            !showPartnerManagementDialog
    ) {
        viewModel.selectTab(MainTab.DASHBOARD)
    }

    val currentUser = if (isGuestMode) null else safeFirebaseAuth(context)?.currentUser
    val userName = if (isGuestMode) "ضيف الأسواق" else (currentUser?.displayName ?: currentUser?.email ?: "مدير الأسواق")
    val userPhoto = if (isGuestMode) null else currentUser?.photoUrl?.toString()
    val effectiveStoreName = if (activeStoreSession.isSharedPartner && activeStoreSession.storeName.isNotBlank()) {
        activeStoreSession.storeName
    } else {
        settings.storeName
    }

    val navItems = listOf(
        Triple(MainTab.DASHBOARD, stringResource(R.string.nav_dashboard), Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
        Triple(MainTab.INVENTORY, stringResource(R.string.nav_inventory), Icons.Filled.Inventory2 to Icons.Outlined.Inventory2),
        Triple(MainTab.STOCKTAKE, stringResource(R.string.nav_stocktake), Icons.AutoMirrored.Filled.FactCheck to Icons.AutoMirrored.Outlined.FactCheck),
        Triple(MainTab.ALERTS, stringResource(R.string.nav_alerts), Icons.Filled.NotificationsActive to Icons.Outlined.Notifications),
        Triple(MainTab.DEBTS, stringResource(R.string.nav_debts), Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet)
    )

    val isFullSubScreen = showSettingsScreen || showExpensesScreen
    val isSensitiveTarget = showSettingsScreen || showExpensesScreen || selectedTab == MainTab.DEBTS
    val requiresSensitiveUnlock = settings.appLockEnabled &&
        settings.lockScope == AppLockScope.SENSITIVE_SECTIONS &&
        !isSensitiveUnlocked &&
        isSensitiveTarget

    val topTitle = when {
        showSettingsScreen -> "إعدادات التطبيق والأدوات"
        showExpensesScreen -> "المصروفات وصافي الربح"
        else -> when (selectedTab) {
            MainTab.DASHBOARD -> effectiveStoreName
            MainTab.INVENTORY -> "الأقسام والمخزون"
            MainTab.STOCKTAKE -> "الجرد الفعلي والسجل"
            MainTab.ALERTS -> "تنبيهات الصلاحية والنواقص"
            MainTab.DEBTS -> "دفتر الديون والآجل"
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        // Global Ambient Mesh Glow Background behind every screen!
        LiquidGlassAmbientBackground()

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButtonPosition = FabPosition.End,
            topBar = {
                if ((isFullSubScreen || selectedTab != MainTab.DASHBOARD) && !requiresSensitiveUnlock) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        LiquidGlassPanel(
                            cornerRadius = 16.dp,
                            tintColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isFullSubScreen) {
                                    Surface(
                                        onClick = {
                                            if (showSettingsScreen) showSettingsScreen = false
                                            else showExpensesScreen = false
                                        },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("subscreen_back_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "رجوع",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.size(34.dp))
                                }

                                Text(
                                    text = topTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (!showSettingsScreen) {
                                    val hasAppUpdate = appUpdateState is AppUpdateUiState.UpdateAvailable ||
                                        appUpdateState is AppUpdateUiState.ReadyToInstall
                                    Surface(
                                        onClick = { showSettingsScreen = true },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("open_settings_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (hasAppUpdate) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = MaterialTheme.colorScheme.error)
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Settings,
                                                        contentDescription = "الإعدادات — يتوفر تحديث",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.Settings,
                                                    contentDescription = "الإعدادات",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.size(34.dp))
                                }
                            }
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (!requiresSensitiveUnlock && !showSettingsScreen) {
                    when {
                        showExpensesScreen && activeStoreSession.canEdit -> {
                            FloatingActionButton(
                                onClick = {
                                    editingExpense = null
                                    showAddEditExpenseSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("fab_add_expense")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "تسجيل مصروف جديد", modifier = Modifier.size(19.dp))
                            }
                        }
                        selectedTab == MainTab.INVENTORY && activeStoreSession.canEdit -> {
                            FloatingActionButton(
                                onClick = {
                                    editingItem = null
                                    templateBatchItem = null
                                    initialScannedBarcode = ""
                                    initialProductName = ""
                                    initialProductCategory = selectedCategory
                                    showAddEditProductSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("fab_add_product")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "إضافة منتج جديد", modifier = Modifier.size(19.dp))
                            }
                        }
                        selectedTab == MainTab.DEBTS && activeStoreSession.canEdit -> {
                            FloatingActionButton(
                                onClick = {
                                    editingDebt = null
                                    showAddEditDebtSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("fab_add_debt")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "تسجيل دين جديد", modifier = Modifier.size(19.dp))
                            }
                        }
                        else -> Unit
                    }
                }
            },
            bottomBar = {
                if (!useRail && !isFullSubScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularSearchButton(
                            onClick = { showQuickProductSearchSheet = true }
                        )

                        LiquidGlassPanel(
                            cornerRadius = 30.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = selectedTab == tab
                                    FloatingGlassNavItem(
                                        tab = tab,
                                        label = label,
                                        selected = selected,
                                        icons = icons,
                                        urgentAlertsCount = summary.urgentAlertsCount,
                                        unsettledDebtsCount = debtSummary.unsettledCount,
                                        onClick = { viewModel.selectTab(tab) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("nav_${tab.route}")
                                    )
                                }
                            }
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
                if (useRail && !isFullSubScreen) {
                    NavigationRail(containerColor = Color.Transparent) {
                        Spacer(modifier = Modifier.height(8.dp))
                        navItems.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    NavTabIconWithBadge(
                                        tab = tab,
                                        label = label,
                                        selected = selected,
                                        icons = icons,
                                        urgentAlertsCount = summary.urgentAlertsCount,
                                        unsettledDebtsCount = debtSummary.unsettledCount
                                    )
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val bannerUpdateRelease = when (val st = appUpdateState) {
                        is AppUpdateUiState.UpdateAvailable -> st.release to false
                        is AppUpdateUiState.ReadyToInstall -> st.release to true
                        else -> null
                    }
                    AnimatedVisibility(
                        visible = bannerUpdateRelease != null && !showSettingsScreen && !requiresSensitiveUnlock
                    ) {
                        bannerUpdateRelease?.let { (release, readyToInstall) ->
                            Surface(
                                onClick = viewModel::openWhatsNewDialog,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("in_app_update_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (readyToInstall) {
                                            "تحديث ${release.tagName} جاهز للتثبيت الآن"
                                        } else {
                                            "تحديث جديد متوفر (${release.tagName}) — اضغط للتحديث"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val activeScreenKey: Any = when {
                        requiresSensitiveUnlock -> "LOCK_${if (showSettingsScreen) "SETTINGS" else if (showExpensesScreen) "EXPENSES" else selectedTab.name}"
                        showSettingsScreen -> "SETTINGS"
                        showExpensesScreen -> "EXPENSES"
                        else -> selectedTab
                    }
                    AnimatedContent(
                        targetState = activeScreenKey,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(180)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(180)))
                                .togetherWith(fadeOut(animationSpec = tween(120)))
                        },
                        label = "main_tab_transition"
                    ) { screenKey ->
                        if (screenKey is String && screenKey.startsWith("LOCK_")) {
                            val sectionName = when {
                                showSettingsScreen -> "قسم الإعدادات والأمان"
                                showExpensesScreen -> "سجل المصروفات وصافي الربح"
                                else -> "دفتر الديون والآجل"
                            }
                            AppLockScreen(
                                storeName = settings.storeName,
                                pinHash = settings.appLockPinHash,
                                biometricEnabled = settings.biometricEnabled,
                                sectionTitle = sectionName,
                                onUnlocked = { isSensitiveUnlocked = true },
                                onBack = {
                                    showSettingsScreen = false
                                    showExpensesScreen = false
                                    viewModel.selectTab(MainTab.DASHBOARD)
                                }
                            )
                        } else if (screenKey == "SETTINGS") {
                            SettingsScreen(
                                settings = settings,
                                isGuestMode = isGuestMode,
                                userName = userName,
                                currentUserId = currentUserId,
                                activeStoreSession = activeStoreSession,
                                items = (itemsState as? UiState.Success)?.data.orEmpty(),
                                debts = (debtsState as? UiState.Success)?.data.orEmpty(),
                                expenses = (expensesState as? UiState.Success)?.data.orEmpty(),
                                grossProfit = summary.estimatedGrossProfit,
                                netProfit = netEstimatedProfit,
                                isMutating = isMutating,
                                isSyncingFx = isSyncingFx,
                                onBack = { showSettingsScreen = false },
                                onSaveStoreName = viewModel::updateStoreName,
                                onSelectCurrency = viewModel::updateCurrency,
                                onUpdateIraqiUsdRate = viewModel::updateIraqiUsdRate,
                                onSyncIraqiUsdFromSite = { viewModel.syncIraqiUsdRateFromSite(silent = false) },
                                onUpdateThresholds = viewModel::updateAlertThresholds,
                                onResetDefaultThresholds = viewModel::resetDefaultThresholds,
                                onToggleAutoNotify = viewModel::updateAutoNotify,
                                onToggleAutoCheckUpdates = viewModel::updateAutoCheckUpdates,
                                onUpdateGlassOpacity = viewModel::updateGlassOpacity,
                                onSelectThemeMode = viewModel::updateThemeMode,
                                onEnableAppLock = { pin, scopeMode ->
                                    isSensitiveUnlocked = true
                                    onMarkStartupUnlocked()
                                    viewModel.enableAppLock(pin, scopeMode)
                                },
                                onChangeAppLockPin = viewModel::changeAppLockPin,
                                onDisableAppLock = {
                                    isSensitiveUnlocked = false
                                    viewModel.disableAppLock()
                                },
                                onToggleBiometric = viewModel::updateBiometricEnabled,
                                onSelectLockScope = { scopeMode ->
                                    if (scopeMode == AppLockScope.APP_STARTUP) {
                                        onMarkStartupUnlocked()
                                    }
                                    viewModel.updateLockScope(scopeMode)
                                },
                                onLoadStarterPack = viewModel::loadStarterSamplePack,
                                onCreateStoreInvite = viewModel::createStoreInvite,
                                onJoinStoreWithInvite = viewModel::joinStoreWithInvite,
                                onLeaveSharedStore = { viewModel.leaveSharedStore() },
                                onRemoveStorePartner = viewModel::removeStorePartner,
                                onOpenPartnerManagement = { showPartnerManagementDialog = true },
                                appUpdateState = appUpdateState,
                                onCheckForAppUpdate = { viewModel.checkForAppUpdate(silent = false) },
                                onOpenWhatsNewDialog = viewModel::openWhatsNewDialog,
                                isLinkingGoogleAccount = isLinkingGoogleAccount,
                                onLinkGoogleAccount = {
                                    if (isLinkingGoogleAccount) return@SettingsScreen
                                    isLinkingGoogleAccount = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            scope.launch {
                                                val migrated = GuestCloudMigrationHelper.migrateLocalDataToCloud(context)
                                                isLinkingGoogleAccount = false
                                                val msg = migrated.getOrNull()?.let { res ->
                                                    if (res.totalMigrated > 0) {
                                                        "تم ربط حساب Google ونقل ${res.totalMigrated} سجل محلي إلى السحابة بنجاح"
                                                    } else {
                                                        "تم ربط حساب Google بنجاح"
                                                    }
                                                } ?: "تم ربط حساب Google بنجاح"
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        },
                                        onAuthCancelled = {
                                            isLinkingGoogleAccount = false
                                        },
                                        onAuthError = { errMsg ->
                                            isLinkingGoogleAccount = false
                                            scope.launch { snackbarHostState.showSnackbar(errMsg) }
                                        }
                                    )
                                },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onSignOut = {
                                    showSettingsScreen = false
                                    if (isGuestMode) {
                                        onExitGuest()
                                    } else {
                                        signOut(credentialManager = credentialManager, scope = scope, context = context)
                                    }
                                }
                            )
                        } else if (screenKey == "EXPENSES") {
                            ExpensesScreen(
                                storeName = effectiveStoreName,
                                currencySymbol = settings.currencySymbol,
                                grossProfit = summary.estimatedGrossProfit,
                                netProfit = netEstimatedProfit,
                                expensesState = expensesState,
                                filteredExpenses = filteredExpenses,
                                expenseSummary = expenseSummary,
                                searchQuery = expenseSearchQuery,
                                selectedCategory = selectedExpenseCategory,
                                onSearchChange = viewModel::setExpenseSearchQuery,
                                onCategoryChange = viewModel::setExpenseCategoryFilter,
                                onAddExpense = {
                                    if (!activeStoreSession.canEdit) notifyReadOnly()
                                    else {
                                        editingExpense = null
                                        showAddEditExpenseSheet = true
                                    }
                                },
                                onEditExpense = { exp ->
                                    if (!activeStoreSession.canEdit) notifyReadOnly()
                                    else {
                                        editingExpense = exp
                                        showAddEditExpenseSheet = true
                                    }
                                },
                                onDeleteExpense = viewModel::deleteExpense,
                                onBack = { showExpensesScreen = false }
                            )
                        } else {
                            when (screenKey as MainTab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    userName = userName,
                                    userPhotoUrl = userPhoto,
                                    isGuestMode = isGuestMode,
                                    settings = settings,
                                    activeStoreSession = activeStoreSession,
                                    summary = summary,
                                    debtSummary = debtSummary,
                                    itemsState = itemsState,
                                    isSyncingFx = isSyncingFx,
                                    onSignOut = {
                                        if (isGuestMode) {
                                            onExitGuest()
                                        } else {
                                            signOut(credentialManager = credentialManager, scope = scope, context = context)
                                        }
                                    },
                                    onOpenSettings = { showSettingsScreen = true },
                                    onOpenPartnerManagement = { showPartnerManagementDialog = true },
                                    onOpenExpenses = { showExpensesScreen = true },
                                    onScanBarcode = {
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else showQuickBarcodeScanner = true
                                    },
                                    onOpenSearch = { showQuickProductSearchSheet = true },
                                    onLockNow = {
                                        isSensitiveUnlocked = false
                                        if (settings.lockScope == AppLockScope.APP_STARTUP) {
                                            onLockAppStartup()
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تم قفل الأقسام الحساسة بنجاح")
                                            }
                                        }
                                    },
                                    onSyncIraqiUsdFromSite = { viewModel.syncIraqiUsdRateFromSite(silent = false) },
                                    onAddProduct = { preselectedCategory ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = null
                                            templateBatchItem = null
                                            initialScannedBarcode = ""
                                            initialProductCategory = preselectedCategory
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onNavigateTab = { viewModel.selectTab(it) },
                                    onJumpToAlerts = { viewModel.jumpToAlerts(it) },
                                    onJumpToInventory = { filter, cat -> viewModel.jumpToInventory(filter, cat) },
                                    onEditItem = { item ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = item
                                            templateBatchItem = null
                                            initialScannedBarcode = ""
                                            initialProductCategory = null
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onDisposeExpired = { item ->
                                        viewModel.adjustStockQuantity(
                                            item = item,
                                            newQty = 0L,
                                            actionType = StockActionType.DISPOSE_EXPIRED,
                                            note = "سحب وإتلاف سريع من الرئيسية"
                                        )
                                    },
                                    onQuickRestock = { item, newQty ->
                                        viewModel.adjustStockQuantity(
                                            item = item,
                                            newQty = newQty,
                                            actionType = StockActionType.STOCK_IN,
                                            note = "توريد سريع من الرئيسية"
                                        )
                                    },
                                    onQuickAdjust = { item, newQty, action ->
                                        viewModel.adjustStockQuantity(item, newQty, action)
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )

                                MainTab.INVENTORY -> InventoryScreen(
                                    itemsState = itemsState,
                                    filteredItems = filteredInventory,
                                    groupedItems = groupedFilteredInventory,
                                    batchMetaMap = batchMetaMap,
                                    groupedView = groupedProductView,
                                    currencySymbol = settings.currencySymbol,
                                    earlyWarningDays = settings.earlyWarningDays.toLong(),
                                    finalWarningDays = settings.finalWarningDays.toLong(),
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    selectedFilter = selectedFilter,
                                    sortOrder = sortOrder,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onCategoryChange = viewModel::setSelectedCategory,
                                    onFilterChange = viewModel::setInventoryFilter,
                                    onSortOrderChange = viewModel::setSortOrder,
                                    onToggleGroupedView = viewModel::setGroupedProductView,
                                    onAddProduct = {
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = null
                                            templateBatchItem = null
                                            initialScannedBarcode = ""
                                            initialProductCategory = selectedCategory
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onAddBatch = { template ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = null
                                            templateBatchItem = template
                                            initialScannedBarcode = ""
                                            initialProductCategory = null
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onEditProduct = { item ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = item
                                            templateBatchItem = null
                                            initialScannedBarcode = ""
                                            initialProductCategory = null
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onQuickAdjust = { item, newQty, action ->
                                        viewModel.adjustStockQuantity(item, newQty, action)
                                    },
                                    canEdit = activeStoreSession.canEdit,
                                    onBulkMoveProducts = viewModel::moveProductsToCategory,
                                    onBulkDeleteProducts = viewModel::deleteProducts
                                )

                                MainTab.STOCKTAKE -> StocktakeScreen(
                                    itemsState = itemsState,
                                    logsState = logsState,
                                    drafts = stocktakeDrafts,
                                    isSaving = isMutating,
                                    currencySymbol = settings.currencySymbol,
                                    onUpdateDraft = viewModel::updateStocktakeDraft,
                                    onClearDraft = viewModel::clearStocktakeDraft,
                                    onMarkAllVisibleMatched = viewModel::markAllVisibleMatched,
                                    onClearDrafts = viewModel::clearStocktakeDrafts,
                                    onCommitSession = viewModel::commitStocktakeSession,
                                    onDeleteItem = viewModel::deleteProduct
                                )

                                MainTab.ALERTS -> AlertsScreen(
                                    summary = summary,
                                    allItems = (itemsState as? UiState.Success)?.data.orEmpty(),
                                    earlyWarningDays = settings.earlyWarningDays.toLong(),
                                    finalWarningDays = settings.finalWarningDays.toLong(),
                                    selectedFilter = alertsFilter,
                                    onFilterChange = viewModel::setAlertsFilter,
                                    onEditItem = { item ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingItem = item
                                            templateBatchItem = null
                                            initialScannedBarcode = ""
                                            showAddEditProductSheet = true
                                        }
                                    },
                                    onDisposeExpired = { item ->
                                        viewModel.adjustStockQuantity(
                                            item = item,
                                            newQty = 0L,
                                            actionType = StockActionType.DISPOSE_EXPIRED,
                                            note = "سحب وإتلاف لانتهاء الصلاحية"
                                        )
                                    },
                                    onQuickRestock = { item, newQty ->
                                        viewModel.adjustStockQuantity(
                                            item = item,
                                            newQty = newQty,
                                            actionType = StockActionType.STOCK_IN,
                                            note = "توريد سريع لتعويض نقص المخزون"
                                        )
                                    },
                                    onDeleteItem = viewModel::deleteProduct,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )

                                MainTab.DEBTS -> DebtsScreen(
                                    storeName = effectiveStoreName,
                                    currencySymbol = settings.currencySymbol,
                                    debtsState = debtsState,
                                    filteredDebts = filteredDebts,
                                    debtSummary = debtSummary,
                                    searchQuery = debtSearchQuery,
                                    selectedFilter = selectedDebtFilter,
                                    isMutating = isMutating,
                                    onSearchChange = viewModel::setDebtSearchQuery,
                                    onFilterChange = viewModel::setDebtFilter,
                                    onAddDebt = {
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingDebt = null
                                            showAddEditDebtSheet = true
                                        }
                                    },
                                    onEditDebt = { debt ->
                                        if (!activeStoreSession.canEdit) notifyReadOnly()
                                        else {
                                            editingDebt = debt
                                            showAddEditDebtSheet = true
                                        }
                                    },
                                    onRecordPayment = { debt, newPaid ->
                                        viewModel.recordDebtPayment(debt, newPaid)
                                    },
                                    onDeleteDebt = viewModel::deleteDebt,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                        if (useRail && !isFullSubScreen && !requiresSensitiveUnlock) {
                            CircularSearchButton(
                                onClick = { showQuickProductSearchSheet = true },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPartnerManagementDialog) {
        PartnerManagementDialog(
            storeName = effectiveStoreName,
            currencySymbol = settings.currencySymbol,
            userName = userName,
            currentUserId = currentUserId,
            isGuestMode = isGuestMode,
            isMutating = isMutating,
            activeStoreSession = activeStoreSession,
            onCreateStoreInvite = viewModel::createStoreInvite,
            onJoinStoreWithInvite = viewModel::joinStoreWithInvite,
            onLeaveSharedStore = { viewModel.leaveSharedStore() },
            onRemoveStorePartner = viewModel::removeStorePartner,
            onShowMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onDismiss = { showPartnerManagementDialog = false }
        )
    }

    if (showQuickBarcodeScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود سريع",
            subtitle = "سيتم فتح المنتج المطابق أو إضافة دفعة جديدة به",
            onBarcodeDetected = { code ->
                showQuickBarcodeScanner = false
                val matched = viewModel.findTemplateByBarcode(code)
                editingItem = null
                templateBatchItem = matched
                initialScannedBarcode = code
                showAddEditProductSheet = true
            },
            onDismiss = { showQuickBarcodeScanner = false }
        )
    }

    if (showQuickProductSearchSheet) {
        QuickProductSearchSheet(
            items = (itemsState as? UiState.Success)?.data.orEmpty(),
            currencySymbol = settings.currencySymbol,
            earlyWarningDays = settings.earlyWarningDays.toLong(),
            finalWarningDays = settings.finalWarningDays.toLong(),
            onDismiss = { showQuickProductSearchSheet = false },
            onEditItem = { item ->
                if (!activeStoreSession.canEdit) {
                    notifyReadOnly()
                } else {
                    editingItem = item
                    templateBatchItem = null
                    initialScannedBarcode = ""
                    initialProductName = ""
                    initialProductCategory = null
                    showAddEditProductSheet = true
                }
            },
            onAddNewProductWithName = { newName ->
                if (!activeStoreSession.canEdit) {
                    notifyReadOnly()
                } else {
                    editingItem = null
                    templateBatchItem = null
                    initialScannedBarcode = ""
                    initialProductName = newName
                    initialProductCategory = null
                    showAddEditProductSheet = true
                }
            },
            onNavigateToInventoryWithSearch = { query ->
                viewModel.setSearchQuery(query)
                viewModel.selectTab(MainTab.INVENTORY)
            }
        )
    }

    if (showAddEditProductSheet) {
        AddEditProductSheet(
            existingItem = editingItem,
            templateItemForNewBatch = templateBatchItem,
            initialScannedBarcode = initialScannedBarcode,
            initialName = initialProductName,
            defaultCategory = initialProductCategory,
            onLookupBarcodeTemplate = viewModel::findTemplateByBarcode,
            onLookupBarcodeOnline = viewModel::lookupBarcodeOnline,
            currencySymbol = settings.currencySymbol,
            earlyWarningDays = settings.earlyWarningDays.toLong(),
            finalWarningDays = settings.finalWarningDays.toLong(),
            isSaving = isMutating,
            onDismiss = {
                showAddEditProductSheet = false
                editingItem = null
                templateBatchItem = null
                initialScannedBarcode = ""
                initialProductName = ""
                initialProductCategory = null
            },
            onSave = { draft ->
                viewModel.saveProduct(editingItem, draft) {
                    showAddEditProductSheet = false
                    editingItem = null
                    templateBatchItem = null
                    initialScannedBarcode = ""
                    initialProductName = ""
                    initialProductCategory = null
                }
            }
        )
    }

    if (showAddEditDebtSheet) {
        AddEditDebtSheet(
            existingDebt = editingDebt,
            currencySymbol = settings.currencySymbol,
            isSaving = isMutating,
            onDismiss = {
                showAddEditDebtSheet = false
                editingDebt = null
            },
            onSave = { draft ->
                viewModel.saveDebt(editingDebt, draft) {
                    showAddEditDebtSheet = false
                    editingDebt = null
                }
            }
        )
    }

    if (showAddEditExpenseSheet) {
        AddEditExpenseSheet(
            existingExpense = editingExpense,
            currencySymbol = settings.currencySymbol,
            isSaving = isMutating,
            onDismiss = {
                showAddEditExpenseSheet = false
                editingExpense = null
            },
            onSave = { draft ->
                viewModel.saveExpense(editingExpense, draft) {
                    showAddEditExpenseSheet = false
                    editingExpense = null
                }
            }
        )
    }
}

@Composable
private fun FloatingGlassNavItem(
    tab: MainTab,
    label: String,
    selected: Boolean,
    icons: Pair<ImageVector, ImageVector>,
    urgentAlertsCount: Int,
    unsettledDebtsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(pillColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 5.dp, horizontal = 2.dp)
    ) {
        NavTabIconWithBadge(
            tab = tab,
            label = label,
            selected = selected,
            icons = icons,
            urgentAlertsCount = urgentAlertsCount,
            unsettledDebtsCount = unsettledDebtsCount,
            tint = contentTint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NavTabIconWithBadge(
    tab: MainTab,
    label: String,
    selected: Boolean,
    icons: Pair<ImageVector, ImageVector>,
    urgentAlertsCount: Int,
    unsettledDebtsCount: Int,
    tint: Color = Color.Unspecified
) {
    val badgeCount = when (tab) {
        MainTab.ALERTS -> urgentAlertsCount
        MainTab.DEBTS -> unsettledDebtsCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (tab == MainTab.ALERTS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (tab == MainTab.ALERTS) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                ) {
                    Text("$badgeCount")
                }
            }
        ) {
            Icon(
                imageVector = if (selected) icons.first else icons.second,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .padding(top = 3.dp, end = 6.dp)
                    .size(18.dp)
            )
        }
    } else {
        Icon(
            imageVector = if (selected) icons.first else icons.second,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}
