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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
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
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 2,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val isDark = isAppInDarkSurface()
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.52f else 0.78f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        keyboardOptions = keyboardOptions,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = inputModifier.fillMaxWidth()
                    )
                }
            }
            if (trailingIcon != null) {
                trailingIcon()
            }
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
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.alertHeadline,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = status.badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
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
        cornerRadius = 16.dp,
        tintColor = tint,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Row 1: Category Icon + Title + Subtitle + Edit / Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = categoryIcon(item.categoryEnum()),
                            contentDescription = item.categoryEnum().arabicLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(item.categoryEnum().arabicLabel)
                                if (item.barcode.isNotBlank()) append(" • ${item.barcode}")
                                if (item.batchNumber.isNotBlank()) append(" • دفعة ${item.batchNumber}")
                            },
                            style = MaterialTheme.typography.labelSmall,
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
                    Surface(
                        onClick = onEdit,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("edit_item_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "تعديل الصنف",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { showDeleteConfirm = true },
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("delete_item_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف الصنف",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Compact Expiry + Dates + Selling/Cost Price Strip
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpiryStatusBadge(status = expiryStatus)
                    Text(
                        text = "${ExpiryEvaluator.formatDate(item.productionDateMillis)} ← ${ExpiryEvaluator.formatDate(item.expirationDateMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Text(
                        text = "${formatNumber(item.sellingPrice)} / ${formatNumber(item.costPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }

            // Extra status micro-pills only when active
            if (item.lowStock() || (batchMeta != null && batchMeta.totalBatches > 1) || batchMeta?.isEarliestFefoBatch == true) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.lowStock()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = "نقص (≤ ${item.minStock})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (batchMeta != null && batchMeta.totalBatches > 1) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = "${batchMeta.totalBatches} دفعات • إجمالي ${batchMeta.totalGroupQuantity}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (batchMeta?.isEarliestFefoBatch == true) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = "أولوية FEFO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Row 3: Quantity + Quick +/- Controls + Compact Add Batch Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الرصيد: ${item.quantity} ${item.unit}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    val profit = item.profitPerUnit()
                    val subtitleParts = buildList {
                        if (item.supplierName.isNotBlank()) add(item.supplierName)
                        if (item.sellingPrice > 0 && item.costPrice > 0) {
                            add("ربح: ${formatNumber(profit)} $currencySymbol")
                        }
                    }
                    if (subtitleParts.isNotEmpty()) {
                        Text(
                            text = subtitleParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (onAddBatch != null) {
                        Surface(
                            onClick = onAddBatch,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("add_batch_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "دفعة",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { if (item.quantity > 0L) onQuickDelta(-1L) },
                        enabled = item.quantity > 0L,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("dec_qty_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "سحب وحدة واحدة",
                                tint = if (item.quantity > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { onQuickDelta(1L) },
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("inc_qty_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "توريد وحدة واحدة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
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
                .padding(horizontal = 14.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalGroceryStore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (existingItem == null) "إضافة منتج / دفعة جديدة" else "تعديل بيانات المنتج",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (templateBannerText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = templateBannerText ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            CompactFormField(
                value = name,
                onValueChange = { if (it.length <= 120) name = it; validationError = null },
                label = "اسم المنتج *",
                placeholder = "مثال: حليب طازج كامل الدسم ١ لتر",
                modifier = Modifier.fillMaxWidth(),
                inputModifier = Modifier.testTag("product_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactFormField(
                    value = barcode,
                    onValueChange = { if (it.length <= 64) barcode = it },
                    label = "الباركود / SKU",
                    placeholder = "اختياري",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Surface(
                            onClick = { showBarcodeScanner = true },
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("product_scan_barcode_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "مسح الباركود بالكاميرا",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1.25f)
                )
                CompactFormField(
                    value = batchNumber,
                    onValueChange = { if (it.length <= 64) batchNumber = it },
                    label = "رقم الدفعة",
                    placeholder = "اختياري",
                    modifier = Modifier.weight(0.75f)
                )
            }

            Text(
                text = "القسم والوحدة",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactFormField(
                    value = quantityText,
                    onValueChange = { input ->
                        NumberInputUtils.filterIntegerInput(input, maxLength = 7)?.let { clean ->
                            quantityText = clean
                            validationError = null
                        }
                    },
                    label = "الكمية الحالية *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    inputModifier = Modifier.testTag("product_qty_input")
                )
                CompactFormField(
                    value = minStockText,
                    onValueChange = { input ->
                        NumberInputUtils.filterIntegerInput(input, maxLength = 7)?.let { clean ->
                            minStockText = clean
                            validationError = null
                        }
                    },
                    label = "حد التنبيه للنقص *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactFormField(
                    value = costPriceText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 10)?.let { clean ->
                            costPriceText = clean
                        }
                    },
                    label = "التكلفة ($currencySymbol)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                CompactFormField(
                    value = sellingPriceText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 10)?.let { clean ->
                            sellingPriceText = clean
                        }
                    },
                    label = "سعر البيع ($currencySymbol)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "ربح الوحدة: ${formatNumber(unitProfit)} $currencySymbol",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = "${formatNumber(marginPct)}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isProfit) LocalAlertColors.current.safeContent else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تواريخ الإنتاج والصلاحية *",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                val previewStatus = remember(expirationDateMillis, earlyWarningDays, finalWarningDays) {
                    ExpiryEvaluator.evaluate(
                        expirationDateMillis = expirationDateMillis,
                        earlyWarningDays = earlyWarningDays,
                        finalWarningDays = finalWarningDays
                    )
                }
                ExpiryStatusBadge(status = previewStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showProdDatePicker = true },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("pick_production_date_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "تاريخ الإنتاج",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ExpiryEvaluator.formatDate(productionDateMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Surface(
                    onClick = { showExpDatePicker = true },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("pick_expiration_date_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "تاريخ الانتهاء",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ExpiryEvaluator.formatDate(expirationDateMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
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
                val presets = listOf(
                    "$finalWarningDays أيام" to finalWarningDays.toInt(),
                    "$earlyWarningDays يوماً" to earlyWarningDays.toInt(),
                    "شهر" to 30,
                    "٣ أشهر" to 90,
                    "٦ أشهر" to 180,
                    "سنة" to 365
                )
                presets.forEach { (label, days) ->
                    LiquidGlassChip(
                        selected = false,
                        onClick = {
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = productionDateMillis
                                add(Calendar.DAY_OF_MONTH, days)
                            }
                            expirationDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(cal.timeInMillis)
                            validationError = null
                        },
                        label = "+ $label"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactFormField(
                    value = supplierName,
                    onValueChange = { if (it.length <= 100) supplierName = it },
                    label = "المورد / الشركة",
                    placeholder = "اختياري",
                    modifier = Modifier.weight(1f)
                )
                CompactFormField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = "ملاحظات",
                    placeholder = "اختياري",
                    modifier = Modifier.weight(1f)
                )
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(8.dp)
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("save_product_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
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
