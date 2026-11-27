package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.notifications.ExpiryNotificationHelper
import com.example.ui.InventoryFilter
import com.example.ui.StoreSummary
import com.example.ui.theme.LocalAlertColors

@Composable
fun AlertsScreen(
    summary: StoreSummary,
    allItems: List<InventoryItem>,
    earlyWarningDays: Long,
    finalWarningDays: Long,
    selectedFilter: InventoryFilter,
    onFilterChange: (InventoryFilter) -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onDisposeExpired: (InventoryItem) -> Unit,
    onQuickRestock: (InventoryItem, Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val alertColors = LocalAlertColors.current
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
                earlyWarningDays = earlyWarningDays,
                finalWarningDays = finalWarningDays
            )
            onShowMessage(
                if (posted) "تم إرسال تنبيهات الصلاحية إلى إشعارات الجهاز"
                else "الإشعارات مفعلة — لا توجد أصناف قريبة الانتهاء حالياً"
            )
        } else {
            onShowMessage("تم رفض إذن الإشعارات، ستبقى التحذيرات ظاهرة داخل التطبيق")
        }
    }

    val alertItems = remember(summary, selectedFilter, earlyWarningDays, finalWarningDays) {
        when (selectedFilter) {
            InventoryFilter.EXPIRED -> summary.expiredItems
            InventoryFilter.FINAL_1_WEEK -> summary.finalWarning1WeekItems
            InventoryFilter.WARNING_2_WEEKS -> summary.warning2WeeksItems
            InventoryFilter.LOW_STOCK -> summary.lowStockItems
            InventoryFilter.ALL -> {
                (summary.expiredItems + summary.finalWarning1WeekItems + summary.warning2WeeksItems + summary.lowStockItems)
                    .distinctBy { it.id }
                    .sortedBy {
                        ExpiryEvaluator.evaluate(
                            expirationDateMillis = it.expirationDateMillis,
                            earlyWarningDays = earlyWarningDays,
                            finalWarningDays = finalWarningDays
                        ).daysRemaining
                    }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "alerts_banner") {
            LiquidGlassPanel(
                cornerRadius = 24.dp,
                tintColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نظام التنبيه المزدوج للصلاحية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• تحذير مبكر: قبل الانتهاء بـ $earlyWarningDays يوماً\n• تحذير أخير: قبل الانتهاء بـ $finalWarningDays أيام أو أقل",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val posted = ExpiryNotificationHelper.dispatchExpiryAlerts(
                                    context = context,
                                    items = allItems,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays
                                )
                                onShowMessage(
                                    if (posted) "تم إرسال إشعارات التحذير للصلاحية الآن"
                                    else "لا توجد أصناف ضمن نطاق التحذير حالياً"
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("trigger_expiry_notifications_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hasNotifPermission) "فحص وإرسال إشعارات الصلاحية الآن"
                            else "تفعيل إشعارات الصلاحية على الجهاز"
                        )
                    }
                }
            }
        }

        item(key = "alerts_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        InventoryFilter.ALL -> (summary.expiredItems + summary.finalWarning1WeekItems + summary.warning2WeeksItems + summary.lowStockItems).distinctBy { it.id }.size
                        InventoryFilter.EXPIRED -> summary.expiredItems.size
                        InventoryFilter.FINAL_1_WEEK -> summary.finalWarning1WeekItems.size
                        InventoryFilter.WARNING_2_WEEKS -> summary.warning2WeeksItems.size
                        InventoryFilter.LOW_STOCK -> summary.lowStockItems.size
                    }
                    LiquidGlassChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = "${filter.arabicLabel} ($count)"
                    )
                }
            }
        }

        if (alertItems.isEmpty()) {
            item(key = "alerts_empty") {
                LiquidGlassPanel(
                    cornerRadius = 26.dp,
                    tintColor = alertColors.safeContent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = alertColors.safeContent,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "لا توجد تنبيهات في هذا التصنيف",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "جميع الأصناف ضمن الصلاحية والرصيد الآمن.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(alertItems, key = { "alert_${it.id}" }) { item ->
                val status = ExpiryEvaluator.evaluate(
                    expirationDateMillis = item.expirationDateMillis,
                    earlyWarningDays = earlyWarningDays,
                    finalWarningDays = finalWarningDays
                )
                val (accentColor, containerColor) = alertPaletteFor(status.level)

                LiquidGlassPanel(
                    cornerRadius = 22.dp,
                    tintColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${item.categoryEnum().arabicLabel} • الكمية: ${item.quantity} ${item.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ExpiryStatusBadge(status = status)
                        }

                        Surface(
                            color = containerColor.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = status.alertHeadline,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الإنتاج: ${ExpiryEvaluator.formatDate(item.productionDateMillis)}  |  الانتهاء: ${ExpiryEvaluator.formatDate(item.expirationDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (status.level == ExpiryAlertLevel.EXPIRED && item.quantity > 0L) {
                                Button(
                                    onClick = { onDisposeExpired(item) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dispose_expired_${item.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("سحب وإتلاف")
                                }
                            } else if (item.lowStock()) {
                                Button(
                                    onClick = { onQuickRestock(item, item.quantity + 10L) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("توريد +١٠")
                                }
                            }
                            OutlinedButton(
                                onClick = { onEditItem(item) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تعديل الصنف")
                            }
                        }
                    }
                }
            }
        }
    }
}
