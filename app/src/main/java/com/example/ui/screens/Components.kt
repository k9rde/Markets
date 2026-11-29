package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.ExpiryStatus
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.ui.BatchMetaInfo
import com.example.ui.theme.LocalAlertColors
import com.example.utils.NumberInputUtils
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

fun formatNumber(value: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US)
    val formatter = DecimalFormat("#,##0.##", symbols)
    return formatter.format(value)
}

fun categoryIcon(category: ProductCategory): ImageVector = when (category) {
    ProductCategory.SWEETS -> Icons.Filled.Cake
    ProductCategory.DAIRY -> Icons.Filled.LocalDrink
    ProductCategory.CHEESE -> Icons.Filled.Kitchen
    ProductCategory.MEAT -> Icons.Filled.Restaurant
    ProductCategory.FROZEN -> Icons.Filled.Icecream
    ProductCategory.SOFT_DRINKS -> Icons.Filled.Fastfood
    ProductCategory.NATURAL_DRINKS -> Icons.Filled.LocalCafe
    ProductCategory.HOUSEHOLD_ITEMS -> Icons.Filled.Home
    ProductCategory.HOME_SUPPLIES -> Icons.Filled.Chair
    ProductCategory.CLEANING -> Icons.Filled.CleaningServices
    ProductCategory.CANNED -> Icons.Filled.Inventory
    ProductCategory.BAKERY -> Icons.Filled.BakeryDining
    ProductCategory.PRODUCE -> Icons.Filled.Eco
    ProductCategory.BEVERAGES -> Icons.Filled.LocalDrink
    ProductCategory.SNACKS -> Icons.Filled.Cookie
    ProductCategory.OTHER -> Icons.Filled.Category
}

@Composable
fun isAppInDarkSurface(): Boolean {
    return MaterialTheme.colorScheme.background.luminance() < 0.5f
}

@Composable
fun LiquidGlassAmbientBackground(modifier: Modifier = Modifier) {
    val isDark = isAppInDarkSurface()
    val primaryGlow = MaterialTheme.colorScheme.primary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary
    val secondaryGlow = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF050F0E), Color(0xFF091715), Color(0xFF06100F))
                } else {
                    listOf(Color(0xFFDDF1EC), Color(0xFFEDF6FA), Color(0xFFE4F2EE))
                }
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow.copy(alpha = if (isDark) 0.26f else 0.22f), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.10f),
                radius = size.width * 0.68f
            ),
            center = Offset(size.width * 0.14f, size.height * 0.10f),
            radius = size.width * 0.68f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.20f else 0.16f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.28f),
                radius = size.width * 0.58f
            ),
            center = Offset(size.width * 0.88f, size.height * 0.28f),
            radius = size.width * 0.58f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryGlow.copy(alpha = if (isDark) 0.16f else 0.12f), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.72f),
                radius = size.width * 0.56f
            ),
            center = Offset(size.width * 0.20f, size.height * 0.72f),
            radius = size.width * 0.56f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryGlow.copy(alpha = if (isDark) 0.18f else 0.12f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.88f),
                radius = size.width * 0.52f
            ),
            center = Offset(size.width * 0.82f, size.height * 0.88f),
            radius = size.width * 0.52f
        )
    }
}

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isAppInDarkSurface()
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (tintColor != null) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(tintColor.copy(alpha = 0.20f), Color(0xFF12211E).copy(alpha = 0.86f))
            } else {
                listOf(tintColor.copy(alpha = 0.13f), Color.White.copy(alpha = 0.84f))
            }
        )
    } else {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(Color(0xFF1A2C28).copy(alpha = 0.84f), Color(0xFF101D1A).copy(alpha = 0.88f))
            } else {
                listOf(Color.White.copy(alpha = 0.90f), Color(0xFFF1F8F6).copy(alpha = 0.78f))
            }
        )
    }
    val borderBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.08f))
        } else {
            listOf(Color.White.copy(alpha = 0.98f), MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        }
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 6.dp else 8.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.10f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(content = content)
        }
    }
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val isDark = isAppInDarkSurface()
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.90f else 0.95f)
        } else {
            if (isDark) Color(0xFF192925).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.82f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chip_fg"
    )
    val borderColor = if (selected) {
        Color.White.copy(alpha = if (isDark) 0.35f else 0.55f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    Surface(
        onClick = onClick,
        color = bgColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun alertPaletteFor(level: ExpiryAlertLevel): Pair<Color, Color> {
    val alerts = LocalAlertColors.current
    return when (level) {
        ExpiryAlertLevel.EXPIRED -> alerts.expiredContent to alerts.expiredContainer
        ExpiryAlertLevel.FINAL_WARNING_1_WEEK -> alerts.finalWarning1WeekContent to alerts.finalWarning1WeekContainer
        ExpiryAlertLevel.WARNING_2_WEEKS -> alerts.warning2WeeksContent to alerts.warning2WeeksContainer
        ExpiryAlertLevel.SAFE -> alerts.safeContent to alerts.safeContainer
    }
}

@Composable
fun ExpiryStatusBadge(status: ExpiryStatus, modifier: Modifier = Modifier) {
    val (contentColor, containerColor) = alertPaletteFor(status.level)
    val icon = when (status.level) {
        ExpiryAlertLevel.EXPIRED -> Icons.Filled.Error
        ExpiryAlertLevel.FINAL_WARNING_1_WEEK -> Icons.Filled.WarningAmber
        ExpiryAlertLevel.WARNING_2_WEEKS -> Icons.Filled.Schedule
        ExpiryAlertLevel.SAFE -> Icons.Filled.Verified
    }
    Surface(
        color = containerColor.copy(alpha = 0.86f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.alertHeadline,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductItemCard(
    item: InventoryItem,
    currencySymbol: String = "د.ع",
    earlyWarningDays: Long = 14L,
    finalWarningDays: Long = 7L,
    batchMeta: BatchMetaInfo? = null,
    onAddBatch: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickDelta: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val expiryStatus = remember(item.expirationDateMillis, earlyWarningDays, finalWarningDays) {
        ExpiryEvaluator.evaluate(
            expirationDateMillis = item.expirationDateMillis,
            earlyWarningDays = earlyWarningDays,
            finalWarningDays = finalWarningDays
        )
    }
    val (accentColor, _) = alertPaletteFor(expiryStatus.level)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tint = if (expiryStatus.level == ExpiryAlertLevel.SAFE) null else accentColor

    LiquidGlassPanel(
        cornerRadius = 22.dp,
        tintColor = tint,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = categoryIcon(item.categoryEnum()),
                            contentDescription = item.categoryEnum().arabicLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(item.categoryEnum().arabicLabel)
                                if (item.barcode.isNotBlank()) append(" • ${item.barcode}")
                                if (item.batchNumber.isNotBlank()) append(" • دفعة ${item.batchNumber}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "تعديل الصنف",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف الصنف",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpiryStatusBadge(status = expiryStatus)
                if (item.lowStock()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "نقص مخزون (≤ ${item.minStock})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                if (batchMeta != null && batchMeta.totalBatches > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "دفعات: ${batchMeta.totalBatches} • إجمالي: ${batchMeta.totalGroupQuantity}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                if (batchMeta?.isEarliestFefoBatch == true) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "أولوية البيع FEFO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تاريخ الإنتاج",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ExpiryEvaluator.formatDate(item.productionDateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "تاريخ الانتهاء",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ExpiryEvaluator.formatDate(item.expirationDateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1.1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "البيع / التكلفة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatNumber(item.sellingPrice)} / ${formatNumber(item.costPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الرصيد: ${item.quantity} ${item.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val profit = item.profitPerUnit()
                    val subtitleParts = buildList {
                        if (item.supplierName.isNotBlank()) add("المورد: ${item.supplierName}")
                        if (item.sellingPrice > 0 && item.costPrice > 0) {
                            add("ربح الوحدة: ${formatNumber(profit)} $currencySymbol")
                        }
                    }
                    if (subtitleParts.isNotEmpty()) {
                        Text(
                            text = subtitleParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        IconButton(
                            onClick = { if (item.quantity > 0L) onQuickDelta(-1L) },
                            enabled = item.quantity > 0L,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dec_qty_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "سحب وحدة واحدة",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        IconButton(
                            onClick = { onQuickDelta(1L) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("inc_qty_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "توريد وحدة واحدة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (onAddBatch != null) {
                OutlinedButton(
                    onClick = onAddBatch,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_batch_${item.id}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة دفعة جديدة بنفس الصنف")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف الصنف") },
            text = { Text("هل تريد حذف «${item.name}» من سجل المخزون؟ سيتم تسجيل عملية الحذف في السجل.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditProductSheet(
    existingItem: InventoryItem?,
    templateItemForNewBatch: InventoryItem? = null,
    initialScannedBarcode: String = "",
    defaultCategory: ProductCategory? = null,
    onLookupBarcodeTemplate: (String) -> InventoryItem? = { null },
    currencySymbol: String = "د.ع",
    earlyWarningDays: Long = 14L,
    finalWarningDays: Long = 7L,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val autoMatchedTemplate = remember(initialScannedBarcode, existingItem, templateItemForNewBatch) {
        if (existingItem == null && templateItemForNewBatch == null && initialScannedBarcode.isNotBlank()) {
            onLookupBarcodeTemplate(initialScannedBarcode)
        } else null
    }
    val seed = existingItem ?: templateItemForNewBatch ?: autoMatchedTemplate
    val defaultProd = existingItem?.productionDateMillis?.takeIf { it > 0L }
        ?: ExpiryEvaluator.todayUtcMidnightMillis()
    val defaultExp = existingItem?.expirationDateMillis?.takeIf { it > 0L }
        ?: ExpiryEvaluator.daysOffsetFromToday(30)

    var name by remember { mutableStateOf(seed?.name ?: "") }
    var barcode by remember {
        mutableStateOf(seed?.barcode?.takeIf { it.isNotBlank() } ?: initialScannedBarcode)
    }
    var selectedCategory by remember {
        mutableStateOf(seed?.categoryEnum() ?: defaultCategory ?: ProductCategory.SWEETS)
    }
    var unit by remember { mutableStateOf(seed?.unit ?: "حبة") }
    var quantityText by remember { mutableStateOf((existingItem?.quantity ?: 10L).toString()) }
    var minStockText by remember { mutableStateOf((seed?.minStock ?: 5L).toString()) }
    var costPriceText by remember { mutableStateOf((seed?.costPrice ?: 0.0).let { if (it == 0.0) "" else formatNumber(it).replace(",", "") }) }
    var sellingPriceText by remember { mutableStateOf((seed?.sellingPrice ?: 0.0).let { if (it == 0.0) "" else formatNumber(it).replace(",", "") }) }
    var productionDateMillis by remember { mutableLongStateOf(defaultProd) }
    var expirationDateMillis by remember { mutableLongStateOf(defaultExp) }
    var batchNumber by remember { mutableStateOf(existingItem?.batchNumber ?: "") }
    var supplierName by remember { mutableStateOf(seed?.supplierName ?: "") }
    var notes by remember { mutableStateOf(existingItem?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var templateBannerText by remember {
        mutableStateOf(
            when {
                templateItemForNewBatch != null -> "إضافة دفعة جديدة لـ «${templateItemForNewBatch.name}» — اختر تاريخ الإنتاج والانتهاء الجديد."
                autoMatchedTemplate != null -> "تم التعرف على الباركود تلقائياً من صنف «${autoMatchedTemplate.name}»."
                else -> null
            }
        )
    }

    var showProdDatePicker by remember { mutableStateOf(false) }
    var showExpDatePicker by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val unitPresets = listOf("حبة", "عبوة", "علبة", "كيس", "زجاجة", "كرتون", "كيلو", "لتر", "ربطة")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalGroceryStore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (existingItem == null) "إضافة منتج / دفعة جديدة" else "تعديل بيانات المنتج",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (templateBannerText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = templateBannerText ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 120) name = it; validationError = null },
                label = { Text("اسم المنتج *") },
                placeholder = { Text("مثال: حليب طازج كامل الدسم ١ لتر") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { if (it.length <= 64) barcode = it },
                    label = { Text("الباركود / SKU") },
                    leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showBarcodeScanner = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("product_scan_barcode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "مسح الباركود بالكاميرا",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1.1f)
                )
                OutlinedTextField(
                    value = batchNumber,
                    onValueChange = { if (it.length <= 64) batchNumber = it },
                    label = { Text("رقم الدفعة") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Text(
                text = "القسم والتصنيف",
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductCategory.entries.forEach { cat ->
                    LiquidGlassChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = cat.arabicLabel,
                        leadingIcon = categoryIcon(cat)
                    )
                }
            }

            Text(
                text = "الوحدة",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                unitPresets.forEach { preset ->
                    LiquidGlassChip(
                        selected = unit == preset,
                        onClick = { unit = preset },
                        label = preset
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { input ->
                        NumberInputUtils.filterIntegerInput(input, maxLength = 7)?.let { clean ->
                            quantityText = clean
                            validationError = null
                        }
                    },
                    label = { Text("الكمية الحالية *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_qty_input")
                )
                OutlinedTextField(
                    value = minStockText,
                    onValueChange = { input ->
                        NumberInputUtils.filterIntegerInput(input, maxLength = 7)?.let { clean ->
                            minStockText = clean
                            validationError = null
                        }
                    },
                    label = { Text("حد التنبيه للنقص *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 10)?.let { clean ->
                            costPriceText = clean
                        }
                    },
                    label = { Text("سعر التكلفة ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sellingPriceText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 10)?.let { clean ->
                            sellingPriceText = clean
                        }
                    },
                    label = { Text("سعر البيع ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            val parsedCost = NumberInputUtils.parseDoubleOrNull(costPriceText) ?: 0.0
            val parsedSell = NumberInputUtils.parseDoubleOrNull(sellingPriceText) ?: 0.0
            if (parsedCost > 0.0 && parsedSell > 0.0) {
                val unitProfit = parsedSell - parsedCost
                val marginPct = (unitProfit / parsedCost) * 100.0
                val isProfit = unitProfit >= 0.0
                Surface(
                    color = if (isProfit) {
                        LocalAlertColors.current.safeContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "الربح المتوقع للوحدة: ${formatNumber(unitProfit)} $currencySymbol",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = "${formatNumber(marginPct)}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "تواريخ الإنتاج والصلاحية *",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showProdDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("pick_production_date_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("الإنتاج", style = MaterialTheme.typography.labelSmall)
                        Text(
                            ExpiryEvaluator.formatDate(productionDateMillis),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showExpDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("pick_expiration_date_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("الانتهاء", style = MaterialTheme.typography.labelSmall)
                        Text(
                            ExpiryEvaluator.formatDate(expirationDateMillis),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    "$finalWarningDays أيام" to finalWarningDays.toInt(),
                    "$earlyWarningDays يوماً" to earlyWarningDays.toInt(),
                    "شهر" to 30,
                    "٣ أشهر" to 90,
                    "٦ أشهر" to 180,
                    "سنة" to 365
                )
                presets.forEach { (label, days) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = productionDateMillis
                                add(Calendar.DAY_OF_MONTH, days)
                            }
                            expirationDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(cal.timeInMillis)
                            validationError = null
                        },
                        label = { Text("+ $label") }
                    )
                }
            }

            val previewStatus = remember(expirationDateMillis, earlyWarningDays, finalWarningDays) {
                ExpiryEvaluator.evaluate(
                    expirationDateMillis = expirationDateMillis,
                    earlyWarningDays = earlyWarningDays,
                    finalWarningDays = finalWarningDays
                )
            }
            ExpiryStatusBadge(status = previewStatus)

            OutlinedTextField(
                value = supplierName,
                onValueChange = { if (it.length <= 100) supplierName = it },
                label = { Text("اسم المورد / الشركة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("ملاحظات التخزين أو الرف") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val qty = NumberInputUtils.parseLongOrNull(quantityText)
                    val minStk = NumberInputUtils.parseLongOrNull(minStockText)
                    val cost = NumberInputUtils.parseDoubleOrNull(costPriceText.ifBlank { "0" })
                    val sell = NumberInputUtils.parseDoubleOrNull(sellingPriceText.ifBlank { "0" })

                    when {
                        trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم المنتج"
                        qty == null || qty < 0L || qty > 1_000_000L -> validationError = "يرجى إدخال كمية صحيحة"
                        minStk == null || minStk < 0L || minStk > 1_000_000L -> validationError = "يرجى إدخال حد أدنى صحيح"
                        cost == null || cost < 0.0 -> validationError = "سعر التكلفة غير صحيح"
                        sell == null || sell < 0.0 -> validationError = "سعر البيع غير صحيح"
                        expirationDateMillis < productionDateMillis ->
                            validationError = "تاريخ الانتهاء لا يمكن أن يكون قبل تاريخ الإنتاج"
                        else -> {
                            onSave(
                                InventoryItem(
                                    id = existingItem?.id ?: "",
                                    name = trimmedName,
                                    barcode = barcode.trim(),
                                    category = selectedCategory.name,
                                    unit = unit.trim().ifBlank { "حبة" },
                                    quantity = qty,
                                    minStock = minStk,
                                    costPrice = cost,
                                    sellingPrice = sell,
                                    productionDateMillis = productionDateMillis,
                                    expirationDateMillis = expirationDateMillis,
                                    batchNumber = batchNumber.trim(),
                                    supplierName = supplierName.trim(),
                                    notes = notes.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_product_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (existingItem == null) "حفظ الصنف في المخزون" else "حفظ التعديلات",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showProdDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = productionDateMillis)
        DatePickerDialog(
            onDismissRequest = { showProdDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            productionDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(it)
                            if (expirationDateMillis < productionDateMillis) {
                                expirationDateMillis = productionDateMillis
                            }
                        }
                        showProdDatePicker = false
                    }
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showProdDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showExpDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = expirationDateMillis)
        DatePickerDialog(
            onDismissRequest = { showExpDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            expirationDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(it)
                            validationError = null
                        }
                        showExpDatePicker = false
                    }
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showExpDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود المنتج",
            subtitle = "سيتم تعبئة حقل الباركود والبحث عن بيانات المنتج تلقائياً",
            onBarcodeDetected = { scannedCode ->
                barcode = scannedCode
                showBarcodeScanner = false
                if (existingItem == null) {
                    val matched = onLookupBarcodeTemplate(scannedCode)
                    if (matched != null) {
                        if (name.isBlank()) name = matched.name
                        selectedCategory = matched.categoryEnum()
                        unit = matched.unit
                        minStockText = matched.minStock.toString()
                        if (costPriceText.isBlank() && matched.costPrice > 0.0) {
                            costPriceText = formatNumber(matched.costPrice).replace(",", "")
                        }
                        if (sellingPriceText.isBlank() && matched.sellingPrice > 0.0) {
                            sellingPriceText = formatNumber(matched.sellingPrice).replace(",", "")
                        }
                        if (supplierName.isBlank()) supplierName = matched.supplierName
                        templateBannerText = "تم إيجاد «${matched.name}» مسبقاً — ستتم إضافة دفعة جديدة بنفس الباركود."
                    }
                }
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}
