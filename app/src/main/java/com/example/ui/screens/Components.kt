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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.OnlineBarcodeProduct
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.ExpiryStatus
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.ui.BatchMetaInfo
import com.example.ui.theme.LocalAlertColors
import com.example.utils.NumberInputUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
                    listOf(Color(0xFF050B16), Color(0xFF091B2C), Color(0xFF06111F))
                } else {
                    listOf(Color(0xFFDDF1EC), Color(0xFFEDF6FA), Color(0xFFE4F2EE))
                }
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFF38BDF8) else primaryGlow).copy(alpha = if (isDark) 0.18f else 0.22f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.14f, size.height * 0.10f),
                radius = size.width * 0.68f
            ),
            center = Offset(size.width * 0.14f, size.height * 0.10f),
            radius = size.width * 0.68f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFF2DD4BF) else Color(0xFF0EA5E9)).copy(alpha = if (isDark) 0.16f else 0.16f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.88f, size.height * 0.28f),
                radius = size.width * 0.58f
            ),
            center = Offset(size.width * 0.88f, size.height * 0.28f),
            radius = size.width * 0.58f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryGlow.copy(alpha = if (isDark) 0.14f else 0.12f), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.72f),
                radius = size.width * 0.56f
            ),
            center = Offset(size.width * 0.20f, size.height * 0.72f),
            radius = size.width * 0.56f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFF38BDF8) else secondaryGlow).copy(alpha = if (isDark) 0.14f else 0.12f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.82f, size.height * 0.88f),
                radius = size.width * 0.52f
            ),
            center = Offset(size.width * 0.82f, size.height * 0.88f),
            radius = size.width * 0.52f
        )
    }
}

val LocalGlassOpacity = compositionLocalOf { 0.86f }

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isAppInDarkSurface()
    val glassOpacity = LocalGlassOpacity.current.coerceIn(0.35f, 1.0f)
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (tintColor != null) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    tintColor.copy(alpha = (0.22f * glassOpacity).coerceIn(0.08f, 0.30f)),
                    Color(0xFF0A192A).copy(alpha = (0.94f * glassOpacity).coerceIn(0.28f, 0.96f))
                )
            } else {
                listOf(
                    tintColor.copy(alpha = (0.14f * glassOpacity).coerceIn(0.05f, 0.20f)),
                    Color.White.copy(alpha = (0.92f * glassOpacity).coerceIn(0.28f, 0.94f))
                )
            }
        )
    } else {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF142738).copy(alpha = (0.88f * glassOpacity).coerceIn(0.25f, 0.92f)),
                    Color(0xFF091624).copy(alpha = (0.94f * glassOpacity).coerceIn(0.30f, 0.96f))
                )
            } else {
                listOf(
                    Color.White.copy(alpha = (0.94f * glassOpacity).coerceIn(0.32f, 0.96f)),
                    Color(0xFFF1F8F6).copy(alpha = (0.84f * glassOpacity).coerceIn(0.25f, 0.88f))
                )
            }
        )
    }
    val borderBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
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
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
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

    val tint = when {
        selected -> MaterialTheme.colorScheme.primary
        expiryStatus.level == ExpiryAlertLevel.SAFE -> null
        else -> accentColor
    }

    LiquidGlassPanel(
        cornerRadius = 16.dp,
        tintColor = tint,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selectionMode && onToggleSelect != null) {
                    Modifier.clickable(onClick = onToggleSelect)
                } else {
                    Modifier
                }
            )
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
                    if (selectionMode) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { onToggleSelect?.invoke() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("select_item_checkbox_${item.id}")
                        )
                    }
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
    initialName: String = "",
    defaultCategory: ProductCategory? = null,
    onLookupBarcodeTemplate: (String) -> InventoryItem? = { null },
    onLookupBarcodeOnline: (suspend (String) -> Result<OnlineBarcodeProduct?>)? = null,
    currencySymbol: String = "د.ع",
    earlyWarningDays: Long = 14L,
    finalWarningDays: Long = 7L,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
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

    var name by remember { mutableStateOf(seed?.name ?: initialName) }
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
    var isLookingUpBarcode by remember { mutableStateOf(false) }
    var lookupBannerKind by remember { mutableStateOf(0) } // 0 = info/local, 1 = online success, 2 = error
    var lookupJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { lookupJob?.cancel() }
    }

    fun applyLocalTemplate(matched: InventoryItem, scannedBanner: String) {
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
        lookupBannerKind = 0
        templateBannerText = scannedBanner
    }

    fun triggerOnlineLookup(rawCode: String, forceOverwriteBasics: Boolean = false) {
        val clean = rawCode.trim()
        if (clean.length < 4 || existingItem != null || onLookupBarcodeOnline == null) return
        lookupJob?.cancel()
        lookupJob = coroutineScope.launch {
            isLookingUpBarcode = true
            lookupBannerKind = 0
            templateBannerText = "جاري البحث عن معلومات الباركود ($clean) تلقائياً..."
            try {
                val res = onLookupBarcodeOnline(clean)
                res.onSuccess { found ->
                    if (found != null) {
                        if (forceOverwriteBasics || name.isBlank()) {
                            name = found.name
                        }
                        if (forceOverwriteBasics || seed == null) {
                            selectedCategory = found.category
                            unit = found.unit
                        }
                        if (found.brandOrSupplier.isNotBlank() && (forceOverwriteBasics || supplierName.isBlank())) {
                            supplierName = found.brandOrSupplier
                        }
                        if (found.notes.isNotBlank() && (forceOverwriteBasics || notes.isBlank())) {
                            notes = found.notes
                        }
                        validationError = null
                        lookupBannerKind = 1
                        templateBannerText = "تم جلب بيانات «${found.name}» من ${found.sourceLabel} — راجع الكمية والسعر وتاريخ الصلاحية ثم اضغط حفظ."
                    } else {
                        lookupBannerKind = 0
                        templateBannerText = "لم يُعثر على هذا الباركود في القواعد العالمية — أدخل معلومات المنتج يدوياً وسيحفظها التطبيق تلقائياً للمرات القادمة."
                    }
                }.onFailure {
                    lookupBannerKind = 2
                    templateBannerText = "تعذر جلب البيانات عبر الإنترنت حالياً — تحقق من الاتصال أو أدخل البيانات يدوياً."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                isLookingUpBarcode = false
            }
        }
    }

    LaunchedEffect(initialScannedBarcode, existingItem, templateItemForNewBatch, autoMatchedTemplate) {
        if (existingItem == null &&
            templateItemForNewBatch == null &&
            autoMatchedTemplate == null &&
            initialScannedBarcode.trim().length >= 4 &&
            onLookupBarcodeOnline != null
        ) {
            triggerOnlineLookup(initialScannedBarcode, forceOverwriteBasics = false)
        }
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

            if (templateBannerText != null || isLookingUpBarcode) {
                val bannerBg = when {
                    lookupBannerKind == 1 -> LocalAlertColors.current.safeContainer
                    lookupBannerKind == 2 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                }
                val bannerFg = when {
                    lookupBannerKind == 1 -> LocalAlertColors.current.safeContent
                    lookupBannerKind == 2 -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                Surface(
                    color = bannerBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barcode_lookup_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLookingUpBarcode) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = bannerFg
                            )
                        }
                        Text(
                            text = templateBannerText ?: "جاري البحث عن بيانات المنتج...",
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerFg,
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                                .minimumInteractiveComponentSize()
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

            if (existingItem == null && onLookupBarcodeOnline != null && barcode.trim().length >= 4) {
                Surface(
                    onClick = {
                        val localMatch = onLookupBarcodeTemplate(barcode.trim())
                        if (localMatch != null) {
                            applyLocalTemplate(
                                localMatch,
                                "تم إيجاد «${localMatch.name}» مسبقاً في مخزونك — تم تعبئة كافة بياناته."
                            )
                        } else {
                            triggerOnlineLookup(barcode, forceOverwriteBasics = true)
                        }
                    },
                    enabled = !isLookingUpBarcode,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lookup_barcode_online_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        if (isLookingUpBarcode) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = "جلب معلومات المنتج من الإنترنت",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isLookingUpBarcode) {
                                "جاري جلب معلومات المنتج..."
                            } else {
                                "جلب معلومات المنتج تلقائياً بالباركود"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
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
            subtitle = "سيتم جلب اسم المنتج والقسم والمعلومات تلقائياً من مخزونك أو الإنترنت",
            onBarcodeDetected = { scannedCode ->
                barcode = scannedCode
                showBarcodeScanner = false
                if (existingItem == null) {
                    val matched = onLookupBarcodeTemplate(scannedCode)
                    if (matched != null) {
                        applyLocalTemplate(
                            matched,
                            "تم إيجاد «${matched.name}» مسبقاً — ستتم إضافة دفعة جديدة بنفس الباركود."
                        )
                    } else {
                        triggerOnlineLookup(scannedCode, forceOverwriteBasics = false)
                    }
                }
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
fun CircularSearchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkSurface()
    val shape = CircleShape
    val fillBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF3E6B66).copy(alpha = 0.88f),
                Color(0xFF1F3D39).copy(alpha = 0.94f)
            )
        } else {
            listOf(
                Color(0xFFF6FBFE).copy(alpha = 0.94f),
                Color(0xFFD5EFFA).copy(alpha = 0.86f)
            )
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.68f), Color(0xFF5EEAD4).copy(alpha = 0.34f))
        } else {
            listOf(Color.White.copy(alpha = 0.98f), Color(0xFF7DD3FC).copy(alpha = 0.55f))
        }
    )

    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, borderBrush),
        modifier = modifier
            .size(58.dp)
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = if (isDark) 10.dp else 12.dp,
                shape = shape,
                ambientColor = if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF0284C7).copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.48f else 0.16f)
            )
            .semantics { semanticsContentDescription = "بحث فوري في المخزون" }
            .testTag("floating_circular_search_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(fillBrush, shape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "البحث في المخزون",
                tint = if (isDark) Color.White else Color(0xFF0F172A),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private fun normalizeArabicText(text: String): String {
    return text.trim().lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ء', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace('ئ', 'ي')
        .replace('ؤ', 'و')
        .replace(Regex("[\\u064B-\\u065F]"), "")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickProductSearchSheet(
    items: List<InventoryItem>,
    currencySymbol: String = "د.ع",
    earlyWarningDays: Long = 14L,
    finalWarningDays: Long = 7L,
    onDismiss: () -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onAddNewProductWithName: (String) -> Unit,
    onNavigateToInventoryWithSearch: (String) -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200)
        focusRequester.requestFocus()
    }

    val filteredItems = remember(searchQuery, items) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val queryRaw = searchQuery.trim().lowercase()
            val queryNorm = normalizeArabicText(searchQuery)
            val tokens = queryNorm.split(Regex("\\s+")).filter { it.isNotBlank() }

            items.filter { item ->
                val nameRaw = item.name.lowercase()
                val nameNorm = normalizeArabicText(item.name)
                val barcodeRaw = item.barcode.trim().lowercase()
                val categoryNorm = normalizeArabicText(item.categoryEnum().arabicLabel)
                val supplierNorm = normalizeArabicText(item.supplierName)
                val notesNorm = normalizeArabicText(item.notes)

                val directMatch = nameRaw.contains(queryRaw) ||
                    nameNorm.contains(queryNorm) ||
                    barcodeRaw.contains(queryRaw) ||
                    categoryNorm.contains(queryNorm) ||
                    supplierNorm.contains(queryNorm) ||
                    notesNorm.contains(queryNorm)

                val tokenMatch = tokens.isNotEmpty() && tokens.all { token ->
                    nameNorm.contains(token) || barcodeRaw.contains(token) || categoryNorm.contains(token)
                }

                directMatch || tokenMatch
            }
        }
    }

    val quickSuggestedCategories = listOf(
        "حلويات", "ألبان", "أجبان", "مشروبات", "لحوم", "منظفات", "معلبات", "مثلجات", "سناكات"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "البحث الفوري في المخزون",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ابحث بالاسم (مثال: كيندر، بيبسي...) أو الباركود",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search Bar Input Field
            LiquidGlassPanel(
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("quick_search_input_field"),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "اكتب اسم المنتج (مثل: كيندر) أو امسح الباركود...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "مسح البحث",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showBarcodeScanner = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "مسح الباركود بالكاميرا",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Body: Results OR Empty State OR Suggestions
            if (searchQuery.isNotBlank()) {
                if (filteredItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نتائج البحث (${filteredItems.size} منتج)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        TextButton(
                            onClick = {
                                onNavigateToInventoryWithSearch(searchQuery)
                                onDismiss()
                            }
                        ) {
                            Text("فتح في المخزون")
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            QuickSearchResultCard(
                                item = item,
                                currencySymbol = currencySymbol,
                                earlyWarningDays = earlyWarningDays,
                                finalWarningDays = finalWarningDays,
                                onEdit = {
                                    onEditItem(item)
                                    onDismiss()
                                },
                                onJumpToInventory = {
                                    onNavigateToInventoryWithSearch(item.name)
                                    onDismiss()
                                }
                            )
                        }
                    }
                } else {
                    // Not found state: Offer 1-click addition of product with that name!
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )

                            Text(
                                text = "لم يتم العثور على «$searchQuery» في المخزون",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "هل هذا منتج جديد ترغب في إضافته للمحل؟",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    onAddNewProductWithName(searchQuery)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_search_add_new_product_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة «$searchQuery» كمنتج جديد الآن")
                            }
                        }
                    }
                }
            } else {
                // Zero-state suggestions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "أقسام مقترحة للبحث السريع:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSuggestedCategories.forEach { categoryLabel ->
                            Surface(
                                onClick = { searchQuery = categoryLabel },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = categoryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (items.isNotEmpty()) {
                        Text(
                            text = "أحدث المنتجات في المتجر (${items.size.coerceAtMost(5)}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(items.take(5), key = { it.id }) { item ->
                                QuickSearchResultCard(
                                    item = item,
                                    currencySymbol = currencySymbol,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays,
                                    onEdit = {
                                        onEditItem(item)
                                        onDismiss()
                                    },
                                    onJumpToInventory = {
                                        onNavigateToInventoryWithSearch(item.name)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود المنتج",
            subtitle = "وجّه الكاميرا نحو باركود الصنف للبحث عنه فوراً",
            onBarcodeDetected = { scannedCode: String ->
                searchQuery = scannedCode
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
private fun QuickSearchResultCard(
    item: InventoryItem,
    currencySymbol: String,
    earlyWarningDays: Long,
    finalWarningDays: Long,
    onEdit: () -> Unit,
    onJumpToInventory: () -> Unit
) {
    val expiryStatus = ExpiryEvaluator.evaluate(
        expirationDateMillis = item.expirationDateMillis,
        earlyWarningDays = earlyWarningDays,
        finalWarningDays = finalWarningDays
    )
    val alertColors = LocalAlertColors.current

    val expiryBadgeColor: Color = when (expiryStatus.level) {
        ExpiryAlertLevel.EXPIRED -> alertColors.expiredContainer
        ExpiryAlertLevel.FINAL_WARNING_1_WEEK -> alertColors.finalWarning1WeekContainer
        ExpiryAlertLevel.WARNING_2_WEEKS -> alertColors.warning2WeeksContainer
        ExpiryAlertLevel.SAFE -> alertColors.safeContainer
    }
    val expiryTextColor: Color = when (expiryStatus.level) {
        ExpiryAlertLevel.EXPIRED -> alertColors.expiredContent
        ExpiryAlertLevel.FINAL_WARNING_1_WEEK -> alertColors.finalWarning1WeekContent
        ExpiryAlertLevel.WARNING_2_WEEKS -> alertColors.warning2WeeksContent
        ExpiryAlertLevel.SAFE -> alertColors.safeContent
    }

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.categoryEnum().arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (item.barcode.isNotBlank()) {
                            Text(
                                text = "• باركود: ${item.barcode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (item.quantity <= 0L) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    } else if (item.quantity <= item.minStock) {
                        Color(0xFFF59E0B).copy(alpha = 0.18f)
                    } else {
                        Color(0xFF10B981).copy(alpha = 0.16f)
                    }
                ) {
                    Text(
                        text = if (item.quantity <= 0L) "نفذ" else "${item.quantity} ${item.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (item.quantity <= 0L) {
                            MaterialTheme.colorScheme.error
                        } else if (item.quantity <= item.minStock) {
                            Color(0xFFD97706)
                        } else {
                            Color(0xFF059669)
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Financial & Expiry info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "البيع: ${formatNumber(item.sellingPrice)} $currencySymbol",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.costPrice > 0.0) {
                        Text(
                            text = "التكلفة: ${formatNumber(item.costPrice)} $currencySymbol",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = expiryBadgeColor
                ) {
                    Text(
                        text = ExpiryEvaluator.formatDate(item.expirationDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = expiryTextColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onJumpToInventory,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("عرض بالمخزون", style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
