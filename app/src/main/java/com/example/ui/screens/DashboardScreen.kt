package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.model.AuditLog
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.example.notifications.ExpiryNotificationHelper
import com.example.ui.DebtSummary
import com.example.ui.ExpenseSummary
import com.example.ui.InventoryFilter
import com.example.ui.MainTab
import com.example.ui.StoreSummary
import com.example.ui.UiState
import com.example.ui.theme.LocalAlertColors
import com.example.utils.ReportExporter

@Composable
fun DashboardScreen(
    userName: String,
    userPhotoUrl: String?,
    isGuestMode: Boolean,
    settings: AppSettings,
    summary: StoreSummary,
    debtSummary: DebtSummary,
    expenseSummary: ExpenseSummary,
    netEstimatedProfit: Double,
    itemsState: UiState<List<InventoryItem>>,
    isSyncingFx: Boolean,
    onSignOut: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExpenses: () -> Unit,
    onScanBarcode: () -> Unit,
    onLockNow: () -> Unit,
    onSyncIraqiUsdFromSite: () -> Unit,
    onAddProduct: (ProductCategory?) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onJumpToAlerts: (InventoryFilter) -> Unit,
    onJumpToInventory: (InventoryFilter, ProductCategory?) -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onDisposeExpired: (InventoryItem) -> Unit,
    onQuickRestock: (InventoryItem, Long) -> Unit,
    onQuickAdjust: (InventoryItem, Long, StockActionType) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val alertColors = LocalAlertColors.current
    val isDark = isAppInDarkSurface()
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    var selectedDepartment by remember { mutableStateOf<ProductCategory?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(ExpiryNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            val posted = ExpiryNotificationHelper.dispatchExpiryAlerts(
                context = context,
                items = allItems,
                earlyWarningDays = settings.earlyWarningDays.toLong(),
                finalWarningDays = settings.finalWarningDays.toLong()
            )
            onShowMessage(
                if (posted) "تم إرسال تنبيهات الصلاحية إلى إشعارات الجهاز"
                else "الإشعارات مفعلة — المخزون آمن حالياً"
            )
        } else {
            onShowMessage("تم رفض إذن الإشعارات، ستبقى التحذيرات نشطة داخل التطبيق")
        }
    }

    val animatedHealth by animateFloatAsState(
        targetValue = summary.healthPercent / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "health_progress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Floating iOS Liquid-Glass Store Identity Pill
        item(key = "dash_header") {
            LiquidGlassPanel(
                cornerRadius = 22.dp,
                tintColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userPhotoUrl,
                                contentDescription = "صورة مدير المتجر",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_aswaqi_launcher_1795813580910),
                                contentDescription = settings.storeName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            )
                        }
                        Column {
                            Text(
                                text = settings.storeName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGuestMode) "ضيف • حفظ محلي" else "${userName.ifBlank { "المدير" }} • سحابي",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (settings.appLockEnabled) {
                            GlassIconCircleButton(
                                icon = Icons.Filled.Lock,
                                contentDescription = "قفل التطبيق الآن",
                                onClick = onLockNow,
                                modifier = Modifier.testTag("dashboard_lock_now")
                            )
                        }
                        GlassIconCircleButton(
                            icon = Icons.Filled.Settings,
                            contentDescription = "إعدادات التطبيق",
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        )
                        GlassIconCircleButton(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = if (isGuestMode) "العودة لتسجيل الدخول" else "تسجيل الخروج",
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        )
                    }
                }
            }
        }

        when (itemsState) {
            is UiState.Loading -> {
                item(key = "dash_loading") {
                    LiquidGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
            is UiState.Error -> {
                item(key = "dash_error") {
                    LiquidGlassPanel(
                        tintColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = itemsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                // 2. Compact, High-Effectiveness Liquid Glass Alert Center
                item(key = "dash_alert_radar") {
                    LiquidGlassPanel(
                        cornerRadius = 20.dp,
                        tintColor = if (summary.urgentAlertsCount > 0) alertColors.finalWarning1WeekContent else alertColors.safeContent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "رادار الصلاحية والمخزون",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "سلامة المخزون ${summary.healthPercent}% • ${summary.safeItems.size} صنف آمن",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (allItems.isNotEmpty()) {
                                        Surface(
                                            onClick = {
                                                val report = ReportExporter.buildExpiryAlertReport(
                                                    storeName = settings.storeName,
                                                    items = allItems,
                                                    earlyDays = settings.earlyWarningDays,
                                                    finalDays = settings.finalWarningDays
                                                )
                                                ReportExporter.shareTextReport(
                                                    context,
                                                    "تنبيهات الصلاحية — ${settings.storeName}",
                                                    report
                                                )
                                            },
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .testTag("dashboard_share_alerts")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Share,
                                                    contentDescription = "مشاركة تقرير التنبيهات",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                val posted = ExpiryNotificationHelper.dispatchExpiryAlerts(
                                                    context = context,
                                                    items = allItems,
                                                    earlyWarningDays = settings.earlyWarningDays.toLong(),
                                                    finalWarningDays = settings.finalWarningDays.toLong()
                                                )
                                                onShowMessage(
                                                    if (posted) "تم فحص المخزون وإرسال تنبيهات الصلاحية"
                                                    else "لا توجد مواد قريبة الانتهاء حالياً"
                                                )
                                            }
                                        },
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.testTag("dashboard_scan_alerts_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "فحص الآن",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { animatedHealth },
                                color = if (summary.urgentAlertsCount > 0) alertColors.warning2WeeksContent else alertColors.safeContent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactGlassAlertPill(
                                    label = "منتهي",
                                    count = summary.expiredItems.size,
                                    icon = Icons.Filled.Error,
                                    accentColor = alertColors.expiredContent,
                                    onClick = { onJumpToAlerts(InventoryFilter.EXPIRED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tile_expired")
                                )
                                CompactGlassAlertPill(
                                    label = "أخير ≤${settings.finalWarningDays}ي",
                                    count = summary.finalWarning1WeekItems.size,
                                    icon = Icons.Filled.WarningAmber,
                                    accentColor = alertColors.finalWarning1WeekContent,
                                    onClick = { onJumpToAlerts(InventoryFilter.FINAL_1_WEEK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tile_final_1_week")
                                )
                                CompactGlassAlertPill(
                                    label = "مبكر ≤${settings.earlyWarningDays}ي",
                                    count = summary.warning2WeeksItems.size,
                                    icon = Icons.Filled.Schedule,
                                    accentColor = alertColors.warning2WeeksContent,
                                    onClick = { onJumpToAlerts(InventoryFilter.WARNING_2_WEEKS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tile_warning_2_weeks")
                                )
                                CompactGlassAlertPill(
                                    label = "نواقص",
                                    count = summary.lowStockItems.size,
                                    icon = Icons.Filled.Inventory2,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = { onJumpToInventory(InventoryFilter.LOW_STOCK, null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tile_low_stock")
                                )
                            }
                        }
                    }
                }

                // 3. iPhone Control-Center Style Quick Actions Glass Dock
                item(key = "dash_quick_dock") {
                    LiquidGlassPanel(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ControlCenterActionTile(
                                label = "إضافة صنف",
                                icon = Icons.Filled.Add,
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = { onAddProduct(null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_add_product")
                            )
                            ControlCenterActionTile(
                                label = "باركود",
                                icon = Icons.Filled.QrCodeScanner,
                                tint = MaterialTheme.colorScheme.secondary,
                                onClick = onScanBarcode,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_scan_barcode")
                            )
                            ControlCenterActionTile(
                                label = "المصروفات",
                                icon = Icons.Filled.ReceiptLong,
                                tint = alertColors.finalWarning1WeekContent,
                                onClick = onOpenExpenses,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_open_expenses")
                            )
                            ControlCenterActionTile(
                                label = "جرد فعلي",
                                icon = Icons.AutoMirrored.Filled.FactCheck,
                                tint = MaterialTheme.colorScheme.tertiary,
                                onClick = { onNavigateTab(MainTab.STOCKTAKE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_start_stocktake")
                            )
                            val debtTileTint = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                            ControlCenterActionTile(
                                label = "الديون",
                                icon = Icons.Filled.AccountBalanceWallet,
                                tint = debtTileTint,
                                onClick = { onNavigateTab(MainTab.DEBTS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_open_debts")
                            )
                        }
                    }
                }

                // 4. Bento Glass Metrics: Inventory + Net Profit + Debts Snapshot
                item(key = "dash_bento_metrics") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassPanel(
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onJumpToInventory(InventoryFilter.ALL, null) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AttachMoney,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "قيمة المخزون",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${formatNumber(summary.totalSellingValue)} ${settings.currencySymbol}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${summary.totalSkus} دفعة • ${summary.totalUnits} وحدة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            LiquidGlassPanel(
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigateTab(MainTab.DEBTS) }
                                    .testTag("dashboard_debts_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "ملخص الديون",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "لنا: ${formatNumber(debtSummary.totalReceivable)} ${settings.currencySymbol}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = alertColors.safeContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "علينا: ${formatNumber(debtSummary.totalPayable)} • (${debtSummary.unsettledCount} نشط)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (debtSummary.totalPayable > 0) alertColors.finalWarning1WeekContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Net Profit & Operating Expenses Bento Bar
                        val netPositive = netEstimatedProfit >= 0.0
                        val netColor = if (netPositive) alertColors.safeContent else alertColors.expiredContent
                        LiquidGlassPanel(
                            cornerRadius = 18.dp,
                            tintColor = netColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenExpenses)
                                .testTag("dashboard_profit_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(netColor.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ReceiptLong,
                                            contentDescription = null,
                                            tint = netColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "صافي الربح بعد المصروفات",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${formatNumber(netEstimatedProfit)} ${settings.currencySymbol}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = netColor
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "المصروفات (${expenseSummary.totalCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${formatNumber(expenseSummary.totalExpenses)} ${settings.currencySymbol}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = alertColors.finalWarning1WeekContent
                                    )
                                }
                            }
                        }

                        // Iraqi Market Daily USD Rate Quick Pill
                        val usdUpdatedToday = settings.isUsdRateUpdatedToday()
                        val usdTint = if (usdUpdatedToday) alertColors.safeContent else alertColors.warning2WeeksContent
                        LiquidGlassPanel(
                            cornerRadius = 18.dp,
                            tintColor = usdTint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenSettings)
                                .testTag("dashboard_iraqi_usd_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(usdTint.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CurrencyExchange,
                                            contentDescription = null,
                                            tint = usdTint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "سعر صرف الدولار اليوم: ${formatNumber(settings.iraqiRatePerOneUsd)} د.ع",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "سعر صرف الـ 100 دولار: ${formatNumber(settings.iraqiUsdRatePer100)} د.ع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onSyncIraqiUsdFromSite,
                                    enabled = !isSyncingFx,
                                    color = usdTint.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("dashboard_sync_iraqi_usd")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isSyncingFx) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = usdTint,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = "تحديث سعر الصرف",
                                                tint = usdTint,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = if (usdUpdatedToday) "محدّث" else "تحديث",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = usdTint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Supermarket Departments Quick Access Strip + Inline Selected Department Products
                item(key = "dash_departments") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "أقسام الأسواق",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (selectedDepartment != null) {
                                Surface(
                                    onClick = { selectedDepartment = null },
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.86f),
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("dash_dept_close")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "إخفاء منتجات القسم",
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "إغلاق",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        val prioritizedCategories = remember(summary.categoryCounts) {
                            ProductCategory.entries.sortedByDescending { summary.categoryCounts[it] ?: 0 }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            prioritizedCategories.forEach { category ->
                                val count = summary.categoryCounts[category] ?: 0
                                val isSelected = selectedDepartment == category
                                Surface(
                                    onClick = {
                                        selectedDepartment = if (isSelected) null else category
                                    },
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.84f)
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else if (isDark) {
                                            Color.White.copy(alpha = 0.20f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)
                                        }
                                    ),
                                    modifier = Modifier.testTag("dash_dept_chip_${category.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(category),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (count > 0) "${category.arabicLabel} ($count)" else category.arabicLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val activeDept = selectedDepartment
                if (activeDept != null) {
                    val deptItems = allItems
                        .filter { it.categoryEnum() == activeDept }
                        .sortedBy { if (it.expirationDateMillis > 0L) it.expirationDateMillis else Long.MAX_VALUE }

                    item(key = "dash_dept_items_header_${activeDept.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "محتويات قسم ${activeDept.arabicLabel} (${deptItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                onClick = { onJumpToInventory(InventoryFilter.ALL, activeDept) },
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "فتح بالمخزون",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (deptItems.isEmpty()) {
                        item(key = "dash_dept_items_empty_${activeDept.name}") {
                            LiquidGlassPanel(
                                cornerRadius = 18.dp,
                                tintColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "لا توجد أصناف مضافة في قسم ${activeDept.arabicLabel} بعد",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        onClick = { onAddProduct(activeDept) },
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "إضافة صنف",
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "إضافة صنف",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(deptItems, key = { "dash_dept_item_${it.id}" }) { item ->
                            val status = ExpiryEvaluator.evaluate(
                                expirationDateMillis = item.expirationDateMillis,
                                earlyWarningDays = settings.earlyWarningDays.toLong(),
                                finalWarningDays = settings.finalWarningDays.toLong()
                            )
                            val (statusColor, _) = alertPaletteFor(status.level)
                            LiquidGlassPanel(
                                cornerRadius = 18.dp,
                                tintColor = statusColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .clickable { onEditItem(item) }
                                    .testTag("dash_dept_item_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "الكمية: ${item.quantity} ${item.unit} • البيع: ${formatNumber(item.sellingPrice)} ${settings.currencySymbol}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = statusColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = status.badgeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (item.batchNumber.isNotBlank()) {
                                                Text(
                                                    text = "دفعة ${item.batchNumber}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(6.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (item.quantity > 0L) {
                                            Surface(
                                                onClick = {
                                                    onQuickAdjust(
                                                        item,
                                                        (item.quantity - 1L).coerceAtLeast(0L),
                                                        StockActionType.STOCK_OUT
                                                    )
                                                },
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Remove,
                                                        contentDescription = "إنقاص ١",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                onQuickAdjust(
                                                    item,
                                                    item.quantity + 1L,
                                                    StockActionType.STOCK_IN
                                                )
                                            },
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                            contentColor = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "زيادة ١",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEditItem(item) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "تعديل الصنف",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick onboarding strip when store inventory is still empty
                if (allItems.isEmpty() && activeDept == null) {
                    item(key = "dash_empty_quickstart") {
                        LiquidGlassPanel(
                            cornerRadius = 18.dp,
                            tintColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ابدأ بتجهيز مخزونك",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "أضف أول منتج أو امسح الباركود للتشغيل الفوري",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = { onAddProduct(null) },
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("dash_empty_add_first")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "إضافة أول منتج",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "أضف منتجاً",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Actionable Urgent Items Feed
                val urgentPreview = (
                    summary.expiredItems +
                        summary.finalWarning1WeekItems +
                        summary.warning2WeeksItems +
                        summary.lowStockItems
                    ).distinctBy { it.id }.take(5)

                if (urgentPreview.isNotEmpty()) {
                    item(key = "dash_urgent_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تدخل فوري على الأصناف الحرجة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                onClick = { onJumpToAlerts(InventoryFilter.ALL) },
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.90f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "كل التنبيهات (${summary.urgentAlertsCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    items(urgentPreview, key = { "urgent_${it.id}" }) { item ->
                        val status = ExpiryEvaluator.evaluate(
                            expirationDateMillis = item.expirationDateMillis,
                            earlyWarningDays = settings.earlyWarningDays.toLong(),
                            finalWarningDays = settings.finalWarningDays.toLong()
                        )
                        val (accentColor, _) = alertPaletteFor(status.level)
                        LiquidGlassPanel(
                            cornerRadius = 18.dp,
                            tintColor = accentColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${status.badgeText} • الكمية: ${item.quantity} ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (status.level == ExpiryAlertLevel.EXPIRED && item.quantity > 0L) {
                                        Surface(
                                            onClick = { onDisposeExpired(item) },
                                            color = Color(0xFFDC2626),
                                            contentColor = Color.White,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("dash_dispose_${item.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteSweep, contentDescription = "إتلاف", modifier = Modifier.size(14.dp))
                                                Text("إتلاف", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    } else if (item.lowStock()) {
                                        Surface(
                                            onClick = { onQuickRestock(item, item.quantity + 10L) },
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Filled.AddShoppingCart, contentDescription = "توريد", modifier = Modifier.size(14.dp))
                                                Text("+١٠", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    } else if (item.quantity > 0L) {
                                        Surface(
                                            onClick = {
                                                onQuickAdjust(
                                                    item,
                                                    (item.quantity - 1L).coerceAtLeast(0L),
                                                    StockActionType.STOCK_OUT
                                                )
                                            },
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.Remove, contentDescription = "صرف قطعة", modifier = Modifier.size(14.dp))
                                                Text("١", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onEditItem(item) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "تعديل الصنف",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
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

@Composable
private fun GlassIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        shape = CircleShape,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CompactGlassAlertPill(
    label: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = count > 0
    val isDark = isAppInDarkSurface()
    Surface(
        onClick = onClick,
        color = if (active) accentColor.copy(alpha = if (isDark) 0.18f else 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accentColor.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.40f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (active) 0.24f else 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ControlCenterActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.18f))
                .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AuditLogRowCard(log: AuditLog, modifier: Modifier = Modifier) {
    val diffText = when {
        log.difference > 0 -> "+${log.difference}"
        else -> "${log.difference}"
    }
    val diffColor = when {
        log.difference > 0 -> LocalAlertColors.current.safeContent
        log.difference < 0 -> LocalAlertColors.current.finalWarning1WeekContent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    LiquidGlassPanel(
        cornerRadius = 18.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${log.actionEnum().arabicLabel} • من ${log.previousQty} إلى ${log.newQty}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = diffColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = diffText,
                    style = MaterialTheme.typography.labelLarge,
                    color = diffColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
