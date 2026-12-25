package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    onQuickAdjust: (InventoryItem, Long, StockActionType) -> Unit,
    canEdit: Boolean = true,
    onBulkMoveProducts: (List<InventoryItem>, ProductCategory, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkDeleteProducts: (List<InventoryItem>, () -> Unit) -> Unit = { _, _ -> }
) {
    val filteredValue = remember(filteredItems) {
        filteredItems.sumOf { it.totalSellingValue() }
    }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showFiltersPanel by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showMoveCategoryDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    val selectedItems = remember(filteredItems, selectedIds) {
        filteredItems.filter { it.id in selectedIds }
    }
    val allVisibleSelected = remember(filteredItems, selectedItems) {
        filteredItems.isNotEmpty() && selectedItems.size == filteredItems.size
    }

    val exitSelectionMode = {
        selectionMode = false
        selectedIds = emptySet()
    }

    BackHandler(enabled = selectionMode) {
        exitSelectionMode()
    }

    val activeFilterCount = remember(selectedFilter, selectedCategory, sortOrder) {
        var count = 0
        if (selectedFilter != InventoryFilter.ALL) count++
        if (selectedCategory != null) count++
        if (sortOrder != InventorySortOrder.EXPIRY_ASC) count++
        count
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Phone-Friendly Control Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LiquidGlassPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "ابحث بالاسم، الباركود، أو المورد...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inventory_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Surface(
                            onClick = { onSearchChange("") },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { showBarcodeScanner = true },
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("inventory_scan_barcode_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "بحث بالباركود بالكاميرا",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Compact quick actions row (Filters toggle + Grouped toggle + Clear active filters)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassChip(
                    selected = showFiltersPanel || activeFilterCount > 0,
                    onClick = { showFiltersPanel = !showFiltersPanel },
                    label = if (activeFilterCount > 0) "تصفية وترتيب ($activeFilterCount)" else "تصفية وترتيب",
                    leadingIcon = Icons.Filled.FilterList,
                    modifier = Modifier.testTag("toggle_inventory_filters")
                )
                LiquidGlassChip(
                    selected = groupedView,
                    onClick = { onToggleGroupedView(!groupedView) },
                    label = if (groupedView) "عرض مجمّع ✓" else "تجميع الدفعات",
                    leadingIcon = Icons.Filled.Layers,
                    modifier = Modifier.testTag("toggle_grouped_view")
                )
                if (canEdit && filteredItems.isNotEmpty()) {
                    LiquidGlassChip(
                        selected = selectionMode,
                        onClick = {
                            if (selectionMode) {
                                exitSelectionMode()
                            } else {
                                selectionMode = true
                            }
                        },
                        label = if (selectionMode) "إنهاء التحديد" else "تحديد",
                        leadingIcon = Icons.Filled.Checklist,
                        modifier = Modifier.testTag("toggle_inventory_selection_mode")
                    )
                }
                if (selectedCategory != null) {
                    LiquidGlassChip(
                        selected = true,
                        onClick = { onCategoryChange(null) },
                        label = "${selectedCategory.arabicLabel} ✕"
                    )
                }
                if (selectedFilter != InventoryFilter.ALL) {
                    LiquidGlassChip(
                        selected = true,
                        onClick = { onFilterChange(InventoryFilter.ALL) },
                        label = "${selectedFilter.arabicLabel} ✕"
                    )
                }
            }

            // Bulk Selection Action Bar (Select All / Move Category / Delete)
            AnimatedVisibility(visible = selectionMode && canEdit && filteredItems.isNotEmpty()) {
                LiquidGlassPanel(
                    cornerRadius = 16.dp,
                    tintColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_selection_action_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "المحدد: ${selectedItems.size} من ${filteredItems.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        selectedIds = if (allVisibleSelected) {
                                            emptySet()
                                        } else {
                                            filteredItems.mapTo(mutableSetOf()) { it.id }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("inventory_select_all_button")
                                ) {
                                    Icon(
                                        imageVector = if (allVisibleSelected) Icons.Filled.Clear else Icons.Filled.DoneAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (allVisibleSelected) "إلغاء الكل" else "تحديد الكل",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = exitSelectionMode,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("inventory_exit_selection_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "إغلاق وضع التحديد",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showMoveCategoryDialog = true },
                                enabled = selectedItems.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("inventory_bulk_move_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "نقل لقسم (${selectedItems.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { showBulkDeleteDialog = true },
                                enabled = selectedItems.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("inventory_bulk_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "حذف (${selectedItems.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Expandable filter, category & sort panel
            AnimatedVisibility(visible = showFiltersPanel) {
                LiquidGlassPanel(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InventoryFilter.entries.forEach { filter ->
                                LiquidGlassChip(
                                    selected = selectedFilter == filter,
                                    onClick = { onFilterChange(filter) },
                                    label = filter.arabicLabel
                                )
                            }
                        }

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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassPanel(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_inventory),
                                    contentDescription = "لا توجد أصناف مطابقة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (itemsState.data.isEmpty()) {
                                        "المخزون فارغ حالياً"
                                    } else {
                                        "لا توجد منتجات تطابق التصفية"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (itemsState.data.isEmpty()) {
                                        "ابدأ بإضافة منتجات الأسواق مع تواريخ الإنتاج والانتهاء لتفعيل رادار الصلاحية."
                                    } else {
                                        "جرب تغيير كلمة البحث أو إزالة الفلاتر لعرض جميع الأصناف."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(12.dp))
                                if (itemsState.data.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            onSearchChange("")
                                            onCategoryChange(null)
                                            onFilterChange(InventoryFilter.ALL)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text("عرض كل الأصناف")
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Button(
                                    onClick = onAddProduct,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_add_product_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            start = 14.dp,
                            end = 14.dp,
                            top = 2.dp,
                            bottom = 82.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        item(key = "inv_summary_bar") {
                            LiquidGlassPanel(
                                cornerRadius = 11.dp,
                                tintColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (groupedView) {
                                            "المنتجات: ${groupedItems.size} (${filteredItems.size} دفعة)"
                                        } else {
                                            "النتائج: ${filteredItems.size} دفعة"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${formatNumber(filteredValue)} $currencySymbol",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (groupedView) {
                            items(groupedItems, key = { "group_${it.groupKey}" }) { group ->
                                val groupBatchIds = remember(group.batches) {
                                    group.batches.mapTo(mutableSetOf()) { it.id }
                                }
                                val isGroupSelected = groupBatchIds.isNotEmpty() && groupBatchIds.all { it in selectedIds }
                                GroupedProductBatchCard(
                                    group = group,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays,
                                    selectionMode = selectionMode && canEdit,
                                    selected = isGroupSelected,
                                    selectedIds = selectedIds,
                                    onToggleGroupSelect = {
                                        selectedIds = if (isGroupSelected) {
                                            selectedIds - groupBatchIds
                                        } else {
                                            selectedIds + groupBatchIds
                                        }
                                    },
                                    onToggleBatchSelect = { batchId ->
                                        selectedIds = if (batchId in selectedIds) {
                                            selectedIds - batchId
                                        } else {
                                            selectedIds + batchId
                                        }
                                    },
                                    onAddBatch = { onAddBatch(group.batches.first()) },
                                    onEditBatch = onEditProduct,
                                    onDeleteBatch = onDeleteProduct,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        } else {
                            items(filteredItems, key = { it.id }) { item ->
                                val isSelected = item.id in selectedIds
                                ProductItemCard(
                                    item = item,
                                    currencySymbol = currencySymbol,
                                    earlyWarningDays = earlyWarningDays,
                                    finalWarningDays = finalWarningDays,
                                    batchMeta = batchMetaMap[item.id],
                                    selectionMode = selectionMode && canEdit,
                                    selected = isSelected,
                                    onToggleSelect = {
                                        selectedIds = if (isSelected) {
                                            selectedIds - item.id
                                        } else {
                                            selectedIds + item.id
                                        }
                                    },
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

    if (showMoveCategoryDialog && selectedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showMoveCategoryDialog = false },
            title = {
                Text(
                    text = "نقل ${selectedItems.size} صنف/دفعة إلى قسم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "اختر القسم الجديد لنقل العناصر المحددة إليه فوراً:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    ProductCategory.entries.forEach { category ->
                        Surface(
                            onClick = {
                                showMoveCategoryDialog = false
                                onBulkMoveProducts(selectedItems, category) {
                                    exitSelectionMode()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_move_category_${category.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = category.arabicLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveCategoryDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showBulkDeleteDialog && selectedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { Text("تأكيد الحذف الجماعي") },
            text = {
                Text("هل أنت متأكد من حذف ${selectedItems.size} صنف/دفعة محددة نهائياً من المخزون؟ لا يمكن التراجع عن هذا الإجراء.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBulkDeleteDialog = false
                        onBulkDeleteProducts(selectedItems) {
                            exitSelectionMode()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_bulk_delete_button")
                ) {
                    Text("حذف النهائي (${selectedItems.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun GroupedProductBatchCard(
    group: ProductBatchGroup,
    earlyWarningDays: Long,
    finalWarningDays: Long,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onToggleGroupSelect: () -> Unit = {},
    onToggleBatchSelect: (String) -> Unit = {},
    onAddBatch: () -> Unit,
    onEditBatch: (InventoryItem) -> Unit,
    onDeleteBatch: (InventoryItem) -> Unit,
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
    var batchToDelete by remember { mutableStateOf<InventoryItem?>(null) }

    LiquidGlassPanel(
        cornerRadius = 15.dp,
        tintColor = if (selected) MaterialTheme.colorScheme.primary else accentColor,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selectionMode) Modifier.clickable(onClick = onToggleGroupSelect)
                else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectionMode) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { onToggleGroupSelect() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("select_group_checkbox_${group.groupKey}")
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                RoundedCornerShape(8.dp)
                            )
                    ) {
                        Icon(
                            imageVector = categoryIcon(group.category),
                            contentDescription = group.category.arabicLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(group.category.arabicLabel)
                                if (group.barcode.isNotBlank()) append(" • ${group.barcode}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        text = "${group.totalQuantity} ${group.unit} (${group.batches.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الدفعات (أولوية FEFO):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = onAddBatch,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "إضافة دفعة جديدة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "دفعة جديدة",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            group.batches.forEachIndexed { idx, batch ->
                val status = ExpiryEvaluator.evaluate(
                    expirationDateMillis = batch.expirationDateMillis,
                    earlyWarningDays = earlyWarningDays,
                    finalWarningDays = finalWarningDays
                )
                val (batchAccent, _) = alertPaletteFor(status.level)
                val isFirstActive = idx == 0 && batch.quantity > 0L
                val isBatchSelected = batch.id in selectedIds
                Surface(
                    color = if (isBatchSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isBatchSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            isFirstActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (selectionMode) Modifier.clickable { onToggleBatchSelect(batch.id) }
                            else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Checkbox(
                                checked = isBatchSelected,
                                onCheckedChange = { onToggleBatchSelect(batch.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("select_batch_checkbox_${batch.id}")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = batch.batchNumber.ifBlank { "دفعة #${idx + 1}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isFirstActive && group.batches.size > 1) {
                                    Text(
                                        text = "• أولوية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = "${ExpiryEvaluator.formatDate(batch.expirationDateMillis)} • ${status.badgeText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = batchAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${batch.quantity} ${batch.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Surface(
                                onClick = { onEditBatch(batch) },
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "تعديل الدفعة",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { batchToDelete = batch },
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("delete_batch_${batch.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "حذف الدفعة",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    batchToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { batchToDelete = null },
            title = { Text("حذف الدفعة نهائياً") },
            text = {
                val label = target.batchNumber.ifBlank { "دفعة ${ExpiryEvaluator.formatDate(target.expirationDateMillis)}" }
                Text("هل تريد حذف ($label) من «${target.name}» نهائياً؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        batchToDelete = null
                        onDeleteBatch(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { batchToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
