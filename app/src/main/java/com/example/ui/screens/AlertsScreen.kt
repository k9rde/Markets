package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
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
    onDeleteItem: (InventoryItem) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val alertColors = LocalAlertColors.current
    var hasNotifPermission by remember {
        mutableStateOf(ExpiryNotificationHelper.hasNotificationPermission(context))
    }
    var itemToDelete by remember { mutableStateOf<InventoryItem?>(null) }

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

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Notification Bar + Filter Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LiquidGlassPanel(
                cornerRadius = 14.dp,
                tintColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "رادار الصلاحية والنواقص",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "مبكر: $earlyWarningDays ي • أخير: $finalWarningDays ي",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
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
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("trigger_expiry_notifications_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = if (hasNotifPermission) "فحص الآن" else "تفعيل الإشعار",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (alertItems.isEmpty()) {
                item(key = "alerts_empty") {
                    LiquidGlassPanel(
                        cornerRadius = 18.dp,
                        tintColor = alertColors.safeContent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = alertColors.safeContent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = alertColors.safeContent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "لا توجد تنبيهات في هذا التصنيف",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "جميع الأصناف ضمن الصلاحية والرصيد الآمن.",
                                style = MaterialTheme.typography.bodySmall,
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
                        cornerRadius = 15.dp,
                        tintColor = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.categoryEnum().arabicLabel} • الكمية: ${item.quantity} ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ExpiryStatusBadge(status = status)
                            }

                            Surface(
                                color = containerColor.copy(alpha = 0.70f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = status.alertHeadline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "ينتهي: ${ExpiryEvaluator.formatDate(item.expirationDateMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (status.level == ExpiryAlertLevel.EXPIRED && item.quantity > 0L) {
                                    Surface(
                                        onClick = { onDisposeExpired(item) },
                                        color = Color(0xFFDC2626),
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(32.dp)
                                            .testTag("dispose_expired_${item.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteSweep,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "سحب وإتلاف",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else if (item.lowStock()) {
                                    Surface(
                                        onClick = { onQuickRestock(item, item.quantity + 10L) },
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(32.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddShoppingCart,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "توريد +١٠",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { onEditItem(item) },
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "تعديل",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { itemToDelete = item },
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("alerts_delete_item_${item.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "حذف الصنف نهائياً",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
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

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("حذف الصنف نهائياً") },
            text = { Text("هل تريد حذف صنف «${target.name}» من المخزون نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete = null
                        onDeleteItem(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
