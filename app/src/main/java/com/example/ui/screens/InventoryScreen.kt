package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.example.ui.BatchMetaInfo
import com.example.ui.InventoryFilter
import com.example.ui.InventorySortOrder
import com.example.ui.ProductBatchGroup
import com.example.ui.UiState

@Composable
fun InventoryScreen(
    itemsState: UiState<List<InventoryItem>>,
    filteredItems: List<InventoryItem>,
    groupedItems: List<ProductBatchGroup>,
    batchMetaMap: Map<String, BatchMetaInfo>,
    groupedView: Boolean,
    currencySymbol: String,
    earlyWarningDays: Long,
    finalWarningDays: Long,
    searchQuery: String,
    selectedCategory: ProductCategory?,
    selectedFilter: InventoryFilter,
    sortOrder: InventorySortOrder,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (ProductCategory?) -> Unit,
    onFilterChange: (InventoryFilter) -> Unit,
    onSortOrderChange: (InventorySortOrder) -> Unit,
    onToggleGroupedView: (Boolean) -> Unit,
    onAddProduct: () -> Unit,
    onAddBatch: (InventoryItem) -> Unit,
    onEditProduct: (InventoryItem) -> Unit,
    onDeleteProduct: (InventoryItem) -> Unit,
    onQuickAdjust: (InventoryItem, Long, StockActionType) -> Unit
) {
    val filteredValue = remember(filteredItems) {
        filteredItems.sumOf { it.totalSellingValue() }
    }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Control Header: Search + Filters + Departments + Sort + Multi-Batch toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPanel(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "ابحث بالاسم، الباركود، الدفعة، أو المورد...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inventory_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "مسح البحث",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showBarcodeScanner = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("inventory_scan_barcode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "بحث بالباركود بالكاميرا",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Expiry / Stock status glass chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassChip(
                    selected = groupedView,
                    onClick = { onToggleGroupedView(!groupedView) },
                    label = if (groupedView) "عرض مجمّع ✓" else "تجميع الدفعات",
                    leadingIcon = Icons.Filled.Layers,
                    modifier = Modifier.testTag("toggle_grouped_view")
                )
                InventoryFilter.entries.forEach { filter ->
                    LiquidGlassChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = filter.arabicLabel
                    )
                }
            }

            // Category glass chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassChip(
                    selected = selectedCategory == null,
                    onClick = { onCategoryChange(null) },
                    label = "كل الأقسام"
                )
                ProductCategory.entries.forEach { category ->
                    LiquidGlassChip(
                        selected = selectedCategory == category,
                        onClick = {
                            onCategoryChange(if (selectedCategory == category) null else category)
                        },
                        label = category.arabicLabel,
                        leadingIcon = categoryIcon(category)
                    )
                }
            }

            // Sort order & live summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "ترتيب",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                InventorySortOrder.entries.forEach { order ->
                    LiquidGlassChip(
                        selected = sortOrder == order,
                        onClick = { onSortOrderChange(order) },
                        label = order.arabicLabel
                    )
                }
            }
        }

        when (itemsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    LiquidGlassPanel(tintColor = MaterialTheme.colorScheme.error) {
                        Text(
                            text = itemsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassPanel(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_inventory),
                                    contentDescription = "لا توجد أصناف مطابقة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(170.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = if (itemsState.data.isEmpty()) {
                                        "المخزون فارغ حالياً"
                                    } else {
                                        "لا توجد منتجات تطابق التصفية"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (itemsState.data.isEmpty()) {
                                        "ابدأ بإضافة منتجات الأسواق مع تواريخ الإنتاج والانتهاء لتفعيل رادار الصلاحية."
                                    } else {
                                        "جرب تغيير كلمة البحث أو إزالة الفلاتر لعرض جميع الأصناف."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = onAddProduct,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("empty_add_product_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("إضافة منتج جديد")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 112.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "inv_summary_bar") {
                            LiquidGlassPanel(
                                cornerRadius = 16.dp,
                                tintColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (groupedView) {
                                            "المنتجات: ${groupedItems.size} (${filteredItems.size} دفعة)"
                                        } else {
                                            "النتائج: ${filteredItems.size} دفعة"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "القيمة: ${formatNumber(filteredValue)} $currencySymbol",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (groupedView) {
                            items(groupedItems, key = { "group_${it.groupKey}" }) { group ->
                                GroupedProductBatchCard(
                                    group = group,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays,
                                    onAddBatch = { onAddBatch(group.batches.first()) },
                                    onEditBatch = onEditProduct,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        } else {
                            items(filteredItems, key = { it.id }) { item ->
                                ProductItemCard(
                                    item = item,
                                    currencySymbol = currencySymbol,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays,
                                    batchMeta = batchMetaMap[item.id],
                                    onAddBatch = { onAddBatch(item) },
                                    onEdit = { onEditProduct(item) },
                                    onDelete = { onDeleteProduct(item) },
                                    onQuickDelta = { delta ->
                                        val newQty = (item.quantity + delta).coerceAtLeast(0L)
                                        val action = if (delta >= 0) StockActionType.STOCK_IN else StockActionType.STOCK_OUT
                                        onQuickAdjust(item, newQty, action)
                                    },
                                    modifier = Modifier.animateItem()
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
            title = "بحث بالباركود",
            subtitle = "امسح باركود المنتج للبحث الفوري في المخزون",
            onBarcodeDetected = { code ->
                onSearchChange(code)
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
private fun GroupedProductBatchCard(
    group: ProductBatchGroup,
    earlyWarningDays: Long,
    finalWarningDays: Long,
    onAddBatch: () -> Unit,
    onEditBatch: (InventoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val earliest = group.batches.first()
    val earliestStatus = remember(earliest.expirationDateMillis, earlyWarningDays, finalWarningDays) {
        ExpiryEvaluator.evaluate(
            expirationDateMillis = earliest.expirationDateMillis,
            earlyWarningDays = earlyWarningDays,
            finalWarningDays = finalWarningDays
        )
    }
    val (accentColor, _) = alertPaletteFor(earliestStatus.level)

    LiquidGlassPanel(
        cornerRadius = 22.dp,
        tintColor = accentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Icon(
                            imageVector = categoryIcon(group.category),
                            contentDescription = group.category.arabicLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(group.category.arabicLabel)
                                if (group.barcode.isNotBlank()) append(" • ${group.barcode}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${group.totalQuantity} ${group.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${group.batches.size} دفعة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Text(
                text = "الدفعات مرتبة حسب أولوية البيع (FEFO — الأقرب انتهاءً أولاً):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            group.batches.forEachIndexed { idx, batch ->
                val status = ExpiryEvaluator.evaluate(
                    expirationDateMillis = batch.expirationDateMillis,
                    earlyWarningDays = earlyWarningDays,
                    finalWarningDays = finalWarningDays
                )
                val (batchAccent, _) = alertPaletteFor(status.level)
                val isFirstActive = idx == 0 && batch.quantity > 0L
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isFirstActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = batch.batchNumber.ifBlank { "دفعة #${idx + 1}" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isFirstActive && group.batches.size > 1) {
                                    Text(
                                        text = "• أولوية البيع",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "الانتهاء: ${ExpiryEvaluator.formatDate(batch.expirationDateMillis)} • ${status.badgeText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = batchAccent
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${batch.quantity} ${batch.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { onEditBatch(batch) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "تعديل الدفعة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAddBatch,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة دفعة جديدة لهذا المنتج")
            }
        }
    }
}

