package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.R
import com.example.auth.isCloudSignInConfigured
import com.example.data.ActiveStoreSession
import com.example.data.AppLockScope
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AppUpdateService
import com.example.data.AppUpdateUiState
import com.example.data.SettingsRepository
import com.example.model.DebtRecord
import com.example.model.ExpenseRecord
import com.example.model.InventoryItem
import com.example.utils.NumberInputUtils
import com.example.utils.PartnerInviteQrUtils
import com.example.utils.ReportExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isGuestMode: Boolean,
    userName: String,
    currentUserId: String = "",
    activeStoreSession: ActiveStoreSession = ActiveStoreSession(),
    items: List<InventoryItem>,
    debts: List<DebtRecord>,
    expenses: List<ExpenseRecord>,
    grossProfit: Double,
    netProfit: Double,
    isMutating: Boolean,
    isSyncingFx: Boolean,
    onBack: () -> Unit,
    onSaveStoreName: (String) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onUpdateIraqiUsdRate: (Double) -> Unit,
    onSyncIraqiUsdFromSite: () -> Unit,
    onUpdateThresholds: (Int, Int) -> Unit,
    onResetDefaultThresholds: () -> Unit,
    onToggleAutoNotify: (Boolean) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onUpdateGlassOpacity: (Float) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onEnableAppLock: (String, AppLockScope) -> Unit,
    onChangeAppLockPin: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectLockScope: (AppLockScope) -> Unit,
    onLoadStarterPack: () -> Unit,
    onCreateStoreInvite: (String, String, String, String, (Pair<String, String>?) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onJoinStoreWithInvite: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onLeaveSharedStore: () -> Unit = {},
    onRemoveStorePartner: (String) -> Unit = {},
    onOpenPartnerManagement: (() -> Unit)? = null,
    appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    onCheckForAppUpdate: () -> Unit = {},
    onOpenWhatsNewDialog: () -> Unit = {},
    isLinkingGoogleAccount: Boolean = false,
    onLinkGoogleAccount: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    BackHandler(enabled = true) { onBack() }

    val context = LocalContext.current
    val cloudConfigured = remember(context) { isCloudSignInConfigured(context) }
    val isDark = isAppInDarkSurface()
    val biometricSupported = remember(context) { isBiometricHardwareReady(context) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showEditUsdRateDialog by remember { mutableStateOf(false) }
    var showStarterPackDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isChangingPin by remember { mutableStateOf(false) }
    var showPartnerManagementDialog by remember { mutableStateOf(false) }

    val currencies = listOf("د.ع", "ر.س", "ج.م", "د.أ", "د.إ", "$")

    val accentEmerald = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val accentIndigo = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
    val accentAmber = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
    val accentRed = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
    val accentTeal = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0B6E65)
    val accentSlate = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val accentOrange = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
    val accentBlue = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
    val accentPurple = if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. iOS-Style Store Profile Header Card
        item(key = "settings_profile_header") {
            LiquidGlassPanel(
                cornerRadius = 20.dp,
                tintColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_aswaqi_launcher_1795813580910),
                        contentDescription = settings.storeName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.2.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGuestMode) "وضع الضيف • حفظ محلي على الجهاز"
                            else "حساب Google • $userName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { showEditNameDialog = true },
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_edit_store_name_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "تعديل اسم المتجر",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "تعديل",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 2. General Settings Group (Currency + Theme)
        item(key = "settings_group_general") {
            SettingsGroupHeader("عام والمظهر")
            LiquidGlassPanel(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Currency Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.CurrencyExchange,
                                    color = accentEmerald
                                )
                                Column {
                                    Text("العملة الافتراضية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("تظهر في الأسعار والأرباح والديون", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = settings.currencySymbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currencies.forEach { symbol ->
                                LiquidGlassChip(
                                    selected = settings.currencySymbol == symbol,
                                    onClick = { onSelectCurrency(symbol) },
                                    label = symbol
                                )
                            }
                        }
                    }

                    SettingsDivider()

                    // Theme Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Palette,
                                color = accentIndigo
                            )
                            Column {
                                Text("مظهر التطبيق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("اختر الوضع النهاري أو الليلي أو التلقائي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val themeMeta = listOf(
                                Triple(AppThemeMode.SYSTEM, "تلقائي", Icons.Filled.Smartphone),
                                Triple(AppThemeMode.LIGHT, "نهاري", Icons.Filled.LightMode),
                                Triple(AppThemeMode.DARK, "ليلي", Icons.Filled.DarkMode)
                            )
                            themeMeta.forEach { (mode, shortLabel, icon) ->
                                LiquidGlassChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    label = shortLabel,
                                    leadingIcon = icon,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SettingsDivider()

                    // Live Glass Opacity Slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Opacity,
                                    color = if (isDark) Color(0xFF38BDF8) else accentTeal
                                )
                                Column {
                                    Text(
                                        text = "شفافية الزجاج السائل",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "تعديل شفافية الألواح والبطاقات مباشرة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = accentBlue.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${(settings.glassOpacity * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF38BDF8) else accentBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Slider(
                            value = settings.glassOpacity,
                            onValueChange = onUpdateGlassOpacity,
                            valueRange = SettingsRepository.MIN_GLASS_OPACITY..SettingsRepository.MAX_GLASS_OPACITY,
                            colors = SliderDefaults.colors(
                                thumbColor = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                                activeTrackColor = if (isDark) Color(0xFF2DD4BF) else MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_glass_opacity_slider")
                        )
                    }
                }
            }
        }

        // 2B. Iraqi Market Daily USD Exchange Rate Group
        item(key = "settings_group_iraqi_usd") {
            val updatedToday = settings.isUsdRateUpdatedToday()
            val todayLabel = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()) }
            var converterAmountText by remember { mutableStateOf("100") }
            var convertUsdToIqd by remember { mutableStateOf(true) }

            SettingsGroupHeader("سعر صرف الدولار في السوق العراقي")
            LiquidGlassPanel(
                cornerRadius = 22.dp,
                tintColor = accentEmerald,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header + Today's Daily Status Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.AttachMoney,
                                color = accentEmerald
                            )
                            Column {
                                Text(
                                    text = "سعر السوق العراقي",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "التسعير اليومي • $todayLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val statusColor = if (updatedToday) accentEmerald else accentAmber
                        val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }
                        val dateFormatter = remember { SimpleDateFormat("MM/dd", Locale.US) }
                        val statusText = when {
                            updatedToday -> {
                                val timeStr = timeFormatter.format(Date(settings.iraqiUsdRateUpdatedAtMillis))
                                "محدّث اليوم $timeStr"
                            }
                            settings.iraqiUsdRateUpdatedAtMillis > 0L -> {
                                val lastDateStr = dateFormatter.format(Date(settings.iraqiUsdRateUpdatedAtMillis))
                                "آخر تحديث $lastDateStr"
                            }
                            else -> "اضبط سعر اليوم"
                        }
                        Surface(
                            color = statusColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Stacked Rate Display: 1 USD on top, 100 USD directly underneath
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.56f else 0.78f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accentEmerald.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سعر صرف الدولار اليوم",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatNumber(settings.iraqiRatePerOneUsd)} د.ع",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentEmerald
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سعر صرف الـ 100 دولار",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatNumber(settings.iraqiUsdRatePer100)} د.ع",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Daily Quick Controls (-500 / Edit / +500 / Confirm Today)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                onUpdateIraqiUsdRate(settings.iraqiUsdRatePer100 - 500.0)
                            },
                            enabled = settings.iraqiUsdRatePer100 > SettingsRepository.MIN_IRAQI_USD_RATE_PER_100,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_usd_decrement_500")
                        ) {
                            Text(
                                text = "-500",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        Surface(
                            onClick = { showEditUsdRateDialog = true },
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_usd_edit_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "تعديل سعر الصرف",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تحديد سعر اليوم",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                onUpdateIraqiUsdRate(settings.iraqiUsdRatePer100 + 500.0)
                            },
                            enabled = settings.iraqiUsdRatePer100 < SettingsRepository.MAX_IRAQI_USD_RATE_PER_100,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_usd_increment_500")
                        ) {
                            Text(
                                text = "+500",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Live Sync from iraqsm.com/fx button
                    Surface(
                        onClick = onSyncIraqiUsdFromSite,
                        enabled = !isSyncingFx,
                        color = accentEmerald.copy(alpha = 0.16f),
                        contentColor = accentEmerald,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentEmerald.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_usd_sync_from_site")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSyncingFx) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = accentEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "جاري تحديث السعر اليومي...",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "تحديث السعر تلقائياً",
                                    tint = accentEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تحديث السعر تلقائياً",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!updatedToday) {
                        Surface(
                            onClick = { onUpdateIraqiUsdRate(settings.iraqiUsdRatePer100) },
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_usd_confirm_today")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = accentEmerald,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تثبيت السعر الحالي لليوم (${formatNumber(settings.iraqiUsdRatePer100)} د.ع)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Instant Quick Converter
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حاسبة سريعة بسعر اليوم",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                onClick = {
                                    convertUsdToIqd = !convertUsdToIqd
                                    converterAmountText = if (convertUsdToIqd) "100" else settings.iraqiUsdRatePer100.toLong().toString()
                                },
                                color = accentIndigo.copy(alpha = 0.14f),
                                contentColor = accentIndigo,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = "تبديل اتجاه التحويل",
                                        tint = accentIndigo,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (convertUsdToIqd) "دولار ← دينار" else "دينار ← دولار",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        val inputAmount = NumberInputUtils.parseDoubleOrNull(converterAmountText) ?: 0.0
                        val convertedResult = if (convertUsdToIqd) {
                            inputAmount * settings.iraqiRatePerOneUsd
                        } else {
                            if (settings.iraqiRatePerOneUsd > 0.0) inputAmount / settings.iraqiRatePerOneUsd else 0.0
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = converterAmountText,
                                onValueChange = { raw ->
                                    NumberInputUtils.filterDecimalInput(raw, maxLength = 12)?.let {
                                        converterAmountText = it
                                    }
                                },
                                label = { Text(if (convertUsdToIqd) "المبلغ ($)" else "المبلغ (د.ع)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_usd_converter_input")
                            )
                            Surface(
                                color = accentEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accentEmerald.copy(alpha = 0.30f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "المقابل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (convertUsdToIqd) {
                                            "${formatNumber(convertedResult)} د.ع"
                                        } else {
                                            "$${formatNumber(convertedResult)}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Expiry Alerts Configuration Group (Clean Steppers instead of cluttered sliders)
        item(key = "settings_group_alerts") {
            SettingsGroupHeader("تنبيهات انتهاء الصلاحية")
            LiquidGlassPanel(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Early Warning Stepper Row
                    SettingsStepperRow(
                        icon = Icons.Filled.Schedule,
                        iconColor = accentAmber,
                        title = "التحذير المبكر",
                        subtitle = "ينبهك قبل انتهاء الصلاحية بـ",
                        valueLabel = "${settings.earlyWarningDays} يوم",
                        canDecrement = settings.earlyWarningDays > settings.finalWarningDays + 1,
                        canIncrement = settings.earlyWarningDays < 30,
                        onDecrement = {
                            onUpdateThresholds(settings.earlyWarningDays - 1, settings.finalWarningDays)
                        },
                        onIncrement = {
                            onUpdateThresholds(settings.earlyWarningDays + 1, settings.finalWarningDays)
                        }
                    )

                    SettingsDivider()

                    // Final Warning Stepper Row
                    SettingsStepperRow(
                        icon = Icons.Filled.WarningAmber,
                        iconColor = accentRed,
                        title = "التحذير الأخير العاجل",
                        subtitle = "إنذار نهائي قبل الانتهاء بـ",
                        valueLabel = "${settings.finalWarningDays} أيام",
                        canDecrement = settings.finalWarningDays > 1,
                        canIncrement = settings.finalWarningDays < settings.earlyWarningDays - 1 && settings.finalWarningDays < 14,
                        onDecrement = {
                            onUpdateThresholds(settings.earlyWarningDays, settings.finalWarningDays - 1)
                        },
                        onIncrement = {
                            onUpdateThresholds(settings.earlyWarningDays, settings.finalWarningDays + 1)
                        }
                    )

                    SettingsDivider()

                    // Auto Notify Switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.NotificationsActive,
                                color = accentTeal
                            )
                            Column {
                                Text("إشعار تلقائي عند الفتح", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("إرسال تنبيه فوري عند وجود مواد قريبة الانتهاء", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = settings.autoNotifyOnStart,
                            onCheckedChange = onToggleAutoNotify,
                            modifier = Modifier.testTag("settings_auto_notify_switch")
                        )
                    }

                    if (settings.earlyWarningDays != 14 || settings.finalWarningDays != 7) {
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.RestartAlt,
                            iconColor = accentSlate,
                            title = "استعادة المدة الافتراضية",
                            subtitle = "إعادة ضبط التحذير إلى ١٤ يوم و ٧ أيام",
                            trailingText = "إعادة ضبط",
                            onClick = onResetDefaultThresholds
                        )
                    }
                }
            }
        }

        // 4. Reports & Quick Tools Group
        item(key = "settings_group_reports") {
            SettingsGroupHeader("التقارير والبيانات")
            LiquidGlassPanel(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        icon = Icons.Filled.Description,
                        iconColor = accentEmerald,
                        title = "تصدير الجرد الكامل",
                        subtitle = if (items.isEmpty()) "لا توجد أصناف بعد" else "مشاركة قائمة المنتجات والقيمة المالية",
                        trailingText = "${items.size} صنف",
                        enabled = items.isNotEmpty(),
                        onClick = {
                            val text = ReportExporter.buildInventoryReport(
                                storeName = settings.storeName,
                                currency = settings.currencySymbol,
                                items = items,
                                earlyDays = settings.earlyWarningDays,
                                finalDays = settings.finalWarningDays
                            )
                            if (!ReportExporter.shareTextReport(context, "تقرير الجرد الكامل", text)) {
                                onShowMessage("لا يوجد تطبيق متاح لمشاركة التقرير")
                            }
                        },
                        modifier = Modifier.testTag("export_inventory_report")
                    )

                    SettingsDivider()

                    SettingsActionRow(
                        icon = Icons.Filled.WarningAmber,
                        iconColor = accentOrange,
                        title = "تصدير تنبيهات الصلاحية",
                        subtitle = if (items.isEmpty()) "لا توجد أصناف بعد" else "مشاركة المواد المنتهية والقريبة من الانتهاء",
                        trailingText = "مشاركة",
                        enabled = items.isNotEmpty(),
                        onClick = {
                            val text = ReportExporter.buildExpiryAlertReport(
                                storeName = settings.storeName,
                                items = items,
                                earlyDays = settings.earlyWarningDays,
                                finalDays = settings.finalWarningDays
                            )
                            if (!ReportExporter.shareTextReport(context, "تقرير تنبيهات الصلاحية", text)) {
                                onShowMessage("لا يوجد تطبيق متاح لمشاركة التقرير")
                            }
                        },
                        modifier = Modifier.testTag("export_expiry_report")
                    )

                    SettingsDivider()

                    SettingsActionRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconColor = accentBlue,
                        title = "تصدير كشف الديون",
                        subtitle = if (debts.isEmpty()) "دفتر الديون فارغ" else "مشاركة ديون الزبائن ومستحقات الموردين",
                        trailingText = "${debts.size} سجل",
                        enabled = debts.isNotEmpty(),
                        onClick = {
                            val text = ReportExporter.buildDebtsReport(
                                storeName = settings.storeName,
                                currency = settings.currencySymbol,
                                debts = debts
                            )
                            if (!ReportExporter.shareTextReport(context, "كشف الديون", text)) {
                                onShowMessage("لا يوجد تطبيق متاح لمشاركة التقرير")
                            }
                        },
                        modifier = Modifier.testTag("export_debts_report")
                    )

                    SettingsDivider()

                    SettingsActionRow(
                        icon = Icons.Filled.ReceiptLong,
                        iconColor = accentEmerald,
                        title = "تصدير تقرير المصروفات والأرباح",
                        subtitle = if (expenses.isEmpty()) "لا توجد مصروفات مسجلة" else "مشاركة المصروفات وصافي الربح التقديري",
                        trailingText = "${expenses.size} مصروف",
                        enabled = expenses.isNotEmpty() || items.isNotEmpty(),
                        onClick = {
                            val totalExp = expenses.sumOf { it.amount }
                            val text = ReportExporter.buildExpensesProfitReport(
                                storeName = settings.storeName,
                                currency = settings.currencySymbol,
                                grossProfit = grossProfit,
                                totalExpenses = totalExp,
                                netProfit = netProfit,
                                expenses = expenses
                            )
                            if (!ReportExporter.shareTextReport(context, "تقرير المصروفات والأرباح", text)) {
                                onShowMessage("لا يوجد تطبيق متاح لمشاركة التقرير")
                            }
                        },
                        modifier = Modifier.testTag("export_expenses_report")
                    )

                    SettingsDivider()

                    SettingsActionRow(
                        icon = Icons.Filled.AutoAwesome,
                        iconColor = accentPurple,
                        title = "إضافة أصناف نموذجية جاهزة",
                        subtitle = if (activeStoreSession.canEdit) {
                            "ملء سريع بـ ١٠ منتجات عبر أقسام الأسواق"
                        } else {
                            "غير متاح في وضع الشريك المشاهد (قراءة فقط)"
                        },
                        trailingText = "إضافة",
                        enabled = !isMutating && activeStoreSession.canEdit,
                        onClick = { showStarterPackDialog = true },
                        modifier = Modifier.testTag("load_starter_pack_button")
                    )
                }
            }
        }

        // 5. Security & App Lock Group
        item(key = "settings_group_security") {
            SettingsGroupHeader("الأمان والخصوصية")
            LiquidGlassPanel(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Lock,
                                color = accentIndigo
                            )
                            Column {
                                Text("قفل الأمان برمز سري", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (settings.appLockEnabled) "مفعل • يحمي بياناتك الحساسة" else "حماية التطبيق أو الديون والمصروفات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    isChangingPin = false
                                    showPinSetupDialog = true
                                } else {
                                    onDisableAppLock()
                                }
                            },
                            modifier = Modifier.testTag("settings_app_lock_switch")
                        )
                    }

                    if (settings.appLockEnabled) {
                        SettingsDivider()

                        SettingsActionRow(
                            icon = Icons.Filled.Key,
                            iconColor = accentAmber,
                            title = "تغيير الرمز السري",
                            subtitle = "تحديث رمز الحماية المكون من ٤ أرقام",
                            trailingText = "تعديل",
                            onClick = {
                                isChangingPin = true
                                showPinSetupDialog = true
                            },
                            modifier = Modifier.testTag("settings_change_pin")
                        )

                        SettingsDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Fingerprint,
                                    color = accentTeal
                                )
                                Column {
                                    Text("الفتح بالبصمة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (biometricSupported) "استخدام مستشعر البصمة أو الوجه" else "البصمة غير متوفرة على هذا الجهاز",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.biometricEnabled && biometricSupported,
                                enabled = biometricSupported,
                                onCheckedChange = onToggleBiometric,
                                modifier = Modifier.testTag("settings_biometric_switch")
                            )
                        }

                        SettingsDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Security,
                                    color = accentPurple
                                )
                                Column {
                                    Text("نطاق القفل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("اختر ما يتم قفله بالرمز السري", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassChip(
                                    selected = settings.lockScope == AppLockScope.SENSITIVE_SECTIONS,
                                    onClick = { onSelectLockScope(AppLockScope.SENSITIVE_SECTIONS) },
                                    label = "الديون والأرباح فقط",
                                    modifier = Modifier.weight(1f)
                                )
                                LiquidGlassChip(
                                    selected = settings.lockScope == AppLockScope.APP_STARTUP,
                                    onClick = { onSelectLockScope(AppLockScope.APP_STARTUP) },
                                    label = "التطبيق بالكامل",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. App Updates & What's New Group
        item(key = "settings_group_updates") {
            val hasNewUpdate = appUpdateState is AppUpdateUiState.UpdateAvailable ||
                appUpdateState is AppUpdateUiState.ReadyToInstall
            val updateSubtitle = when (appUpdateState) {
                is AppUpdateUiState.Checking -> "جاري التحقق من وجود تحديثات..."
                is AppUpdateUiState.UpdateAvailable -> "يتوفر الإصدار الجديد v${appUpdateState.release.versionName} للتنزيل المباشر"
                is AppUpdateUiState.Downloading -> "جاري التنزيل ${appUpdateState.progressPercent}%..."
                is AppUpdateUiState.ReadyToInstall -> "تم التنزيل وجاهز للتثبيت الآن"
                is AppUpdateUiState.UpToDate -> "الإصدار الحالي v${appUpdateState.currentVersion} محدّث"
                else -> "الإصدار v${AppUpdateService.currentAppVersionName} • التحديث يحفظ جميع بياناتك"
            }
            val updateTrailing = when (appUpdateState) {
                is AppUpdateUiState.UpdateAvailable -> "تحديث v${appUpdateState.release.versionName}"
                is AppUpdateUiState.ReadyToInstall -> "تثبيت"
                is AppUpdateUiState.Downloading -> "${appUpdateState.progressPercent}%"
                else -> "فحص الآن"
            }
            SettingsGroupHeader("التحديثات وما الجديد")
            LiquidGlassPanel(
                cornerRadius = 22.dp,
                tintColor = if (hasNewUpdate) accentBlue else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        icon = Icons.Filled.SystemUpdate,
                        iconColor = if (hasNewUpdate) accentEmerald else accentBlue,
                        title = if (hasNewUpdate) "تحديث التطبيق متوفر الآن" else "التحديث المباشر من داخل التطبيق",
                        subtitle = updateSubtitle,
                        trailingText = updateTrailing,
                        onClick = {
                            if (hasNewUpdate) onOpenWhatsNewDialog() else onCheckForAppUpdate()
                        },
                        modifier = Modifier.testTag("settings_check_update_button")
                    )

                    SettingsDivider()

                    SettingsActionRow(
                        icon = Icons.Filled.AutoAwesome,
                        iconColor = accentPurple,
                        title = "ما تم إضافته أو تحديثه",
                        subtitle = "عرض سجل التحسينات والمميزات الجديدة",
                        trailingText = "v${AppUpdateService.currentAppVersionName}",
                        onClick = onOpenWhatsNewDialog,
                        modifier = Modifier.testTag("settings_whats_new_button")
                    )

                    SettingsDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Refresh,
                                color = accentBlue
                            )
                            Column {
                                Text(
                                    text = "التحقق التلقائي من التحديثات",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "فحص وجود إصدارات جديدة عند فتح التطبيق",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = onToggleAutoCheckUpdates,
                            modifier = Modifier.testTag("settings_auto_update_switch")
                        )
                    }
                }
            }
        }

        // 5.5. Partner & Cloud Sync Group
        item(key = "settings_group_partner_sync") {
            val partnerCount = (activeStoreSession.memberRoles.size - 1).coerceAtLeast(0)
            val partnerSubtitle = when {
                isGuestMode -> "يتطلب تسجيل الدخول بحساب Google لمزامنة الشركاء"
                activeStoreSession.isSharedPartner ->
                    "متصل بمتجر: ${activeStoreSession.storeName.ifBlank { "المتجر المشترك" }} • ${activeStoreSession.roleArabicLabel}"
                partnerCount > 0 ->
                    "متصل الآن بـ $partnerCount شريك — مزامنة سحابية فورية"
                else ->
                    "إنشاء كود دعوة + PIN أو الانضمام لمتجر"
            }
            val partnerTrailing = when {
                activeStoreSession.isSharedPartner -> if (activeStoreSession.canEdit) "محرر" else "مشاهد"
                partnerCount > 0 -> "$partnerCount شريك"
                else -> ""
            }
            SettingsGroupHeader("مزامنة السحابة والشركاء")
            LiquidGlassPanel(
                cornerRadius = 22.dp,
                tintColor = accentEmerald,
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsActionRow(
                    icon = Icons.Filled.Group,
                    iconColor = accentEmerald,
                    title = "إدارة الشركاء وكود الدعوة",
                    subtitle = partnerSubtitle,
                    trailingText = partnerTrailing,
                    onClick = {
                        if (onOpenPartnerManagement != null) {
                            onOpenPartnerManagement()
                        } else {
                            showPartnerManagementDialog = true
                        }
                    },
                    modifier = Modifier.testTag("settings_partner_management_button")
                )
            }
        }

        // 6. Account Action & Guest Linking Group
        if (!isGuestMode || cloudConfigured) {
            item(key = "settings_group_account") {
                SettingsGroupHeader("الحساب والمزامنة")
                LiquidGlassPanel(
                    cornerRadius = 22.dp,
                    tintColor = if (isGuestMode) accentBlue else MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGuestMode) {
                        SettingsActionRow(
                            icon = Icons.Filled.CloudUpload,
                            iconColor = accentBlue,
                            title = "ربط حساب Google ونقل البيانات",
                            subtitle = "تفعيل النسخ الاحتياطي السحابي ونقل بياناتك المحلية إلى حسابك",
                            trailingText = if (isLinkingGoogleAccount) "جاري الربط..." else "ربط الآن",
                            enabled = !isLinkingGoogleAccount && !isMutating,
                            onClick = {
                                if (onLinkGoogleAccount != null) {
                                    onLinkGoogleAccount()
                                } else {
                                    showSignOutDialog = true
                                }
                            },
                            modifier = Modifier.testTag("settings_link_google_button")
                        )
                    } else {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            iconColor = MaterialTheme.colorScheme.error,
                            title = "تسجيل الخروج",
                            subtitle = "الخروج من الحساب الحالي ($userName)",
                            trailingText = "",
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier.testTag("settings_sign_out_button")
                        )
                    }
                }
            }
        }

        // 7. Developer Contact Card at Very Bottom (Left WhatsApp + Right Instagram 0nusn)
        item(key = "settings_group_developer_contact") {
            val contactTitleColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
            LiquidGlassPanel(
                cornerRadius = 24.dp,
                tintColor = contactTitleColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "للتواصل مع المطور",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contactTitleColor,
                        modifier = Modifier.fillMaxWidth()
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DeveloperContactGlassTile(
                                contentDescription = "تواصل عبر واتساب +9647746088000",
                                glowColors = listOf(
                                    Color(0xFF22C55E),
                                    Color(0xFF10B981)
                                ),
                                isDark = isDark,
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://wa.me/9647746088000")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.testTag("developer_whatsapp_button")
                            ) {
                                WhatsAppGlyph(modifier = Modifier.size(30.dp))
                            }

                            DeveloperContactGlassTile(
                                contentDescription = "تواصل عبر إنستغرام 0nusn",
                                glowColors = listOf(
                                    Color(0xFFF59E0B),
                                    Color(0xFFEC4899),
                                    Color(0xFF8B5CF6)
                                ),
                                isDark = isDark,
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://instagram.com/0nusn")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.testTag("developer_instagram_button")
                            ) {
                                InstagramGlyph(modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        var draftName by remember(settings.storeName) { mutableStateOf(settings.storeName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("تعديل اسم المتجر") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 60) draftName = it },
                    label = { Text("اسم السوبرماركت / المحل") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_store_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveStoreName(draftName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("settings_save_store_name")
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showEditUsdRateDialog) {
        var draftRateText by remember(settings.iraqiUsdRatePer100) {
            mutableStateOf(settings.iraqiUsdRatePer100.toLong().toString())
        }
        val parsedRate = NumberInputUtils.parseDoubleOrNull(draftRateText)
        val isRateValid = parsedRate != null &&
            parsedRate in SettingsRepository.MIN_IRAQI_USD_RATE_PER_100..SettingsRepository.MAX_IRAQI_USD_RATE_PER_100
        AlertDialog(
            onDismissRequest = { showEditUsdRateDialog = false },
            title = { Text("تحديث سعر الدولار في السوق العراقي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل سعر الـ 100 دولار (الورقة) بالدينار العراقي لليوم:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftRateText,
                        onValueChange = { raw ->
                            NumberInputUtils.filterIntegerInput(raw, maxLength = 7)?.let {
                                draftRateText = it
                            }
                        },
                        label = { Text("سعر 100$ (د.ع)") },
                        placeholder = { Text("مثال: 150000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = draftRateText.isNotEmpty() && !isRateValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_usd_rate_input")
                    )
                    if (isRateValid && parsedRate != null) {
                        Text(
                            text = "يعادل: 1 دولار = ${formatNumber(parsedRate / 100.0)} د.ع",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentEmerald
                        )
                    } else if (draftRateText.isNotEmpty()) {
                        Text(
                            text = "أدخل قيمة صحيحة بين 50,000 و 500,000 د.ع",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = isRateValid,
                    onClick = {
                        parsedRate?.let {
                            onUpdateIraqiUsdRate(it)
                            showEditUsdRateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("settings_save_usd_rate")
                ) { Text("حفظ سعر اليوم") }
            },
            dismissButton = {
                TextButton(onClick = { showEditUsdRateDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showStarterPackDialog) {
        AlertDialog(
            onDismissRequest = { showStarterPackDialog = false },
            title = { Text("إضافة أصناف نموذجية") },
            text = { Text("سيتم إضافة ١٠ منتجات نموذجية تشمل الألبان والأجبان والحلويات واللحوم والمثلجات والمنظفات لتجربة التنبيهات فوراً.") },
            confirmButton = {
                Button(onClick = {
                    showStarterPackDialog = false
                    onLoadStarterPack()
                }) { Text("إضافة الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showStarterPackDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(if (isGuestMode) "الانتقال لتسجيل الدخول" else "تأكيد تسجيل الخروج") },
            text = {
                Text(
                    if (isGuestMode) "سيتم فتح شاشة تسجيل الدخول لاختيار حساب Google مع بقاء بياناتك المحلية محفوظة على الجهاز."
                    else "هل تريد تسجيل الخروج من الحساب الحالي؟"
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSignOutDialog = false
                    onSignOut()
                }) { Text("متابعة") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showPartnerManagementDialog) {
        PartnerManagementDialog(
            storeName = settings.storeName,
            currencySymbol = settings.currencySymbol,
            userName = userName,
            currentUserId = currentUserId,
            isGuestMode = isGuestMode,
            isMutating = isMutating,
            activeStoreSession = activeStoreSession,
            onCreateStoreInvite = onCreateStoreInvite,
            onJoinStoreWithInvite = onJoinStoreWithInvite,
            onLeaveSharedStore = onLeaveSharedStore,
            onRemoveStorePartner = onRemoveStorePartner,
            onShowMessage = onShowMessage,
            onDismiss = { showPartnerManagementDialog = false }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isChangingPin = isChangingPin,
            onDismiss = { showPinSetupDialog = false },
            onPinConfirmed = { newPin ->
                showPinSetupDialog = false
                if (isChangingPin) {
                    onChangeAppLockPin(newPin)
                } else {
                    onEnableAppLock(newPin, settings.lockScope)
                }
            }
        )
    }
}

@Composable
fun PartnerManagementDialog(
    storeName: String,
    currencySymbol: String,
    userName: String,
    currentUserId: String,
    isGuestMode: Boolean,
    isMutating: Boolean,
    activeStoreSession: ActiveStoreSession,
    onCreateStoreInvite: (String, String, String, String, (Pair<String, String>?) -> Unit) -> Unit,
    onJoinStoreWithInvite: (String, String, String, () -> Unit) -> Unit,
    onLeaveSharedStore: () -> Unit,
    onRemoveStorePartner: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var partnerTab by remember { mutableStateOf(0) } // 0: Create Invite, 1: Join Store
    var inviteRole by remember { mutableStateOf("EDITOR") } // EDITOR or VIEWER
    var invitePin by remember { mutableStateOf("") }
    var generatedInviteResult by remember { mutableStateOf<Pair<String, String>?>(null) } // code, pin

    var joinCode by remember { mutableStateOf("") }
    var joinPin by remember { mutableStateOf("") }
    var joinPartnerName by remember { mutableStateOf(if (userName == "ضيف الأسواق") "" else userName) }
    var showInviteQrScanner by remember { mutableStateOf(false) }
    var scannedFromQr by remember { mutableStateOf(false) }
    var joinMethod by remember { mutableStateOf(0) } // 0: Scan QR, 1: Manual code

    val clipboardManager = LocalClipboardManager.current
    val otherPartners = remember(activeStoreSession.memberRoles, activeStoreSession.memberNames, currentUserId) {
        activeStoreSession.memberRoles
            .filterKeys { it != currentUserId && activeStoreSession.memberRoles[it] != "OWNER" }
            .entries
            .map { (uid, role) ->
                Triple(uid, activeStoreSession.memberNames[uid] ?: "شريك", role)
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "إدارة الشركاء والمزامنة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isGuestMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "أنت في وضع الضيف المحلي. سجّل الدخول بحساب Google من الإعدادات لتفعيل المزامنة السحابية ومشاركة الشركاء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Active membership & connected partners status card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "الحالة الحالية: ${activeStoreSession.roleArabicLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (activeStoreSession.isSharedPartner) {
                            Text(
                                text = "متصل بمتجر «${activeStoreSession.storeName.ifBlank { "المتجر المشترك" }}» عبر المزامنة الفورية.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onLeaveSharedStore() },
                                enabled = !isMutating && !isGuestMode,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("leave_shared_store_button")
                            ) {
                                Text("مغادرة المتجر المشترك والعودة لمتجري", color = MaterialTheme.colorScheme.error)
                            }
                        } else if (otherPartners.isNotEmpty()) {
                            Text(
                                text = "الشركاء المتصلون بمتجرك (${otherPartners.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            otherPartners.forEach { (partnerUid, partnerName, partnerRole) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$partnerName • ${if (partnerRole == "VIEWER") "مشاهد" else "محرر"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { onRemoveStorePartner(partnerUid) },
                                        enabled = !isMutating
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "إزالة $partnerName",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "أنشئ دعوة بخطوتي أمان (كود عشوائي + رمز PIN من 4 أرقام) أو انضم لمتجر شريك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { partnerTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("partner_tab_create"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (partnerTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (partnerTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("إنشاء دعوة شريك", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { partnerTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("partner_tab_join"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (partnerTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (partnerTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("الانضمام لمتجر", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (partnerTab == 0) {
                    Text(
                        text = "اختر صلاحية الشريك وأدخل رمز أمان PIN (4 أرقام) من اختيارك. لن يقبل انضمام أي شريك إلا بإدخال كود الدعوة ورمز الأمان معاً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("صلاحية الشريك:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = inviteRole == "EDITOR",
                            onClick = { inviteRole = "EDITOR" },
                            label = { Text("شريك محرر") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("partner_role_editor")
                        )
                        FilterChip(
                            selected = inviteRole == "VIEWER",
                            onClick = { inviteRole = "VIEWER" },
                            label = { Text("شريك مشاهد") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("partner_role_viewer")
                        )
                    }
                    Text(
                        text = if (inviteRole == "EDITOR") {
                            "الشريك المحرر: يمكنه إضافة الأصناف وتعديلها وإجراء الجرد وتحديث الديون والمصروفات."
                        } else {
                            "الشريك المشاهد: يراقب المخزون والتنبيهات والديون فقط دون القدرة على التعديل أو التخريب."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = invitePin,
                        onValueChange = { raw ->
                            NumberInputUtils.filterIntegerInput(raw, maxLength = 4)?.let {
                                invitePin = it
                            }
                        },
                        label = { Text("رمز أمان المالك PIN (4 أرقام) *") },
                        placeholder = { Text("مثال: 4829") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_create_pin_input")
                    )

                    Button(
                        onClick = {
                            if (invitePin.length != 4) {
                                onShowMessage("الرجاء إدخال رمز أمان مكون من 4 أرقام بالضبط")
                                return@Button
                            }
                            onCreateStoreInvite(inviteRole, invitePin, storeName, currencySymbol) { pair ->
                                generatedInviteResult = pair
                            }
                        },
                        enabled = !isGuestMode && !isMutating && invitePin.length == 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_create_submit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isMutating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("توليد كود الدعوة الآمن")
                        }
                    }

                    generatedInviteResult?.let { (code, pin) ->
                        val qrPayload = remember(code, pin) {
                            PartnerInviteQrUtils.encodeInvitePayload(code, pin)
                        }
                        val qrBitmap = remember(qrPayload) {
                            PartnerInviteQrUtils.generateQrBitmap(qrPayload, sizePx = 560)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "تم توليد الدعوة بنجاح!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (qrBitmap != null) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                        modifier = Modifier.testTag("partner_invite_qr_image")
                                    ) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "باركود دعوة الشريك $code",
                                            filterQuality = FilterQuality.None,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(192.dp)
                                                .padding(10.dp)
                                        )
                                    }
                                    Text(
                                        text = "امسح هذا الباركود من جهاز الشريك للانضمام فوراً أو أرسل له الكود يدوياً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("كود الدعوة: $code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text("رمز الأمان PIN: $pin", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString("كود دعوة متجر $storeName\nالكود: $code\nرمز الأمان PIN: $pin"))
                                        onShowMessage("تم نسخ تفاصيل الدعوة إلى الحافظة")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("نسخ تفاصيل الدعوة ومشاركتها")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "اختر طريقة الانضمام للمتجر: امسح باركود الدعوة من جهاز المالك أو اكتب الكود ورمز الأمان يدوياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = joinMethod == 0,
                            onClick = { joinMethod = 0 },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text("مسح باركود", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("partner_join_mode_qr")
                        )
                        FilterChip(
                            selected = joinMethod == 1,
                            onClick = { joinMethod = 1 },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text("كتابة يدوياً", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("partner_join_mode_manual")
                        )
                    }

                    if (joinMethod == 0) {
                        OutlinedButton(
                            onClick = { showInviteQrScanner = true },
                            enabled = !isGuestMode && !isMutating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("partner_scan_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (scannedFromQr && joinCode.isNotBlank()) {
                                    "إعادة مسح باركود الدعوة"
                                } else {
                                    "فتح الكاميرا لمسح باركود الدعوة"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (scannedFromQr && joinCode.isNotBlank() && joinPin.length == 4) {
                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partner_qr_scanned_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "تمت قراءة الباركود بنجاح",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981)
                                        )
                                        Text(
                                            text = "الكود: $joinCode • رمز PIN: $joinPin",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "اطلب من المالك فتح قسم الشركاء وإظهار الباركود ثم امسحه بالكاميرا.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { raw ->
                                scannedFromQr = false
                                joinCode = PartnerInviteQrUtils.normalizeCode(raw)
                            },
                            label = { Text("كود الدعوة *") },
                            placeholder = { Text("مثال: ASW-A7K2M9XP") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_join_code_input")
                        )

                        OutlinedTextField(
                            value = joinPin,
                            onValueChange = { raw ->
                                NumberInputUtils.filterIntegerInput(raw, maxLength = 4)?.let {
                                    scannedFromQr = false
                                    joinPin = it
                                }
                            },
                            label = { Text("رمز أمان المالك PIN (4 أرقام) *") },
                            placeholder = { Text("مثال: 4829") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_join_pin_input")
                        )
                    }

                    OutlinedTextField(
                        value = joinPartnerName,
                        onValueChange = { if (it.length <= 80) joinPartnerName = it },
                        label = { Text("اسمك / اسم الفرع *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_join_name_input")
                    )

                    Button(
                        onClick = {
                            if (joinCode.isBlank() || joinPin.length != 4 || joinPartnerName.isBlank()) {
                                onShowMessage(
                                    if (joinMethod == 0 && joinCode.isBlank()) {
                                        "الرجاء مسح باركود الدعوة أولاً أو التبديل لخيار كتابة الكود يدوياً"
                                    } else {
                                        "الرجاء إدخال كود الدعوة، رمز الأمان المكون من 4 أرقام، واسمك بشكل صحيح"
                                    }
                                )
                                return@Button
                            }
                            onJoinStoreWithInvite(joinCode, joinPin, joinPartnerName) {
                                onDismiss()
                            }
                        },
                        enabled = !isGuestMode && !isMutating && joinCode.isNotBlank() && joinPin.length == 4 && joinPartnerName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_join_submit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isMutating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("تحقق وانضمام فوري")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )

    if (showInviteQrScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود دعوة الشريك",
            subtitle = "وجّه الكاميرا نحو باركود الدعوة الظاهر في جهاز المالك",
            onBarcodeDetected = { raw ->
                showInviteQrScanner = false
                val parsed = PartnerInviteQrUtils.parseInvitePayload(raw)
                if (parsed != null) {
                    joinCode = parsed.first
                    joinPin = parsed.second
                    scannedFromQr = true
                    joinMethod = 0
                    onShowMessage("تمت قراءة باركود الدعوة بنجاح ✓")
                } else {
                    onShowMessage("الباركود الممسوح ليس كود دعوة متجر صالح")
                }
            },
            onDismiss = { showInviteQrScanner = false }
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
        modifier = Modifier.padding(start = 52.dp, end = 14.dp)
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    color: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun SettingsStepperRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    valueLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            SettingsIconBadge(icon = icon, color = iconColor)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص",
                            tint = if (canDecrement) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Surface(
                color = iconColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(9.dp)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = iconColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }

            IconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة",
                            tint = if (canIncrement) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    trailingText: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            SettingsIconBadge(icon = icon, color = if (enabled) iconColor else Color.Gray)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (trailingText.isNotEmpty()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DeveloperContactGlassTile(
    contentDescription: String,
    glowColors: List<Color>,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val tileShape = RoundedCornerShape(16.dp)
    val bgBrush = Brush.linearGradient(
        colors = glowColors.map { it.copy(alpha = if (isDark) 0.24f else 0.16f) }
    )
    val borderBrush = Brush.linearGradient(
        colors = glowColors.map { it.copy(alpha = if (isDark) 0.55f else 0.45f) }
    )
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = tileShape,
        modifier = modifier
            .size(58.dp)
            .minimumInteractiveComponentSize()
            .semantics { semanticsContentDescription = contentDescription }
            .clip(tileShape)
            .background(bgBrush, tileShape)
            .border(1.2.dp, borderBrush, tileShape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            iconContent()
        }
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = w * 0.28f

        // Classic Instagram vibrant rounded square
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFCAF45),
                    Color(0xFFF77737),
                    Color(0xFFE1306C),
                    Color(0xFFC13584),
                    Color(0xFF833AB4)
                ),
                start = Offset(0f, h),
                end = Offset(w, 0f)
            ),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(corner, corner)
        )

        val strokeWidth = w * 0.085f
        val innerPadding = w * 0.19f
        val innerSize = w - (innerPadding * 2f)
        val innerCorner = innerSize * 0.28f

        // White rounded camera frame
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(innerPadding, innerPadding),
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(innerCorner, innerCorner),
            style = Stroke(width = strokeWidth)
        )

        // White center lens circle
        drawCircle(
            color = Color.White,
            radius = w * 0.165f,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = strokeWidth)
        )

        // White flash dot
        drawCircle(
            color = Color.White,
            radius = w * 0.048f,
            center = Offset(w * 0.685f, h * 0.315f)
        )
    }
}

@Composable
private fun WhatsAppGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // WhatsApp green circle badge
        drawCircle(
            color = Color(0xFF25D366),
            radius = w * 0.50f,
            center = Offset(cx, cy)
        )

        val strokeW = w * 0.072f
        // White speech bubble outline + bottom-left tail
        val bubbleR = w * 0.27f
        drawArc(
            color = Color.White,
            startAngle = 148f,
            sweepAngle = 315f,
            useCenter = false,
            topLeft = Offset(cx - bubbleR, cy - bubbleR),
            size = Size(bubbleR * 2f, bubbleR * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        val tailPath = Path().apply {
            moveTo(cx - bubbleR * 0.85f, cy + bubbleR * 0.52f)
            lineTo(cx - bubbleR * 1.05f, cy + bubbleR * 1.02f)
            lineTo(cx - bubbleR * 0.45f, cy + bubbleR * 0.85f)
        }
        drawPath(
            path = tailPath,
            color = Color.White,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Crisp white phone receiver arc inside bubble
        val phonePath = Path().apply {
            moveTo(w * 0.38f, h * 0.37f)
            cubicTo(
                w * 0.35f, h * 0.45f,
                w * 0.44f, h * 0.58f,
                w * 0.56f, h * 0.63f
            )
            lineTo(w * 0.62f, h * 0.57f)
            lineTo(w * 0.65f, h * 0.61f)
            cubicTo(
                w * 0.61f, h * 0.68f,
                w * 0.48f, h * 0.67f,
                w * 0.39f, h * 0.57f
            )
            cubicTo(
                w * 0.31f, h * 0.48f,
                w * 0.32f, h * 0.39f,
                w * 0.38f, h * 0.37f
            )
            close()
        }
        drawPath(
            path = phonePath,
            color = Color.White
        )
    }
}
