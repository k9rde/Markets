package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AuditLog
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.ui.UiState
import com.example.ui.theme.LocalAlertColors

@Composable
fun StocktakeScreen(
    itemsState: UiState<List<InventoryItem>>,
    logsState: UiState<List<AuditLog>>,
    drafts: Map<String, Long>,
    isSaving: Boolean,
    currencySymbol: String = "د.ع",
    onUpdateDraft: (String, Long) -> Unit,
    onMarkAllVisibleMatched: (List<InventoryItem>) -> Unit,
    onClearDrafts: () -> Unit,
    onCommitSession: (List<InventoryItem>, String) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit
) {
    var subMode by remember { mutableIntStateOf(0) } // 0 = Stocktaking, 1 = Audit History
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var sessionNote by remember { mutableStateOf("") }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Segmented Toggle
        LiquidGlassPanel(
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassChip(
                    label = "الجرد الفعلي",
                    selected = subMode == 0,
                    onClick = { subMode = 0 },
                    leadingIcon = Icons.Filled.DoneAll,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassChip(
                    label = "سجل الحركات",
                    selected = subMode == 1,
                    onClick = { subMode = 1 },
                    leadingIcon = Icons.Filled.History,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (subMode == 0) {
            when (itemsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        LiquidGlassPanel(tintColor = MaterialTheme.colorScheme.error) {
                            Text(itemsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
                is UiState.Success -> {
                    val allItems = itemsState.data
                    val visibleItems = remember(allItems, query, selectedCategory) {
                        val trimmed = query.trim().lowercase()
                        allItems.filter { item ->
                            val matchesQ = trimmed.isEmpty() ||
                                item.name.lowercase().contains(trimmed) ||
                                item.barcode.lowercase().contains(trimmed)
                            val matchesCat = selectedCategory == null || item.categoryEnum() == selectedCategory
                            matchesQ && matchesCat
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassPanel(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Box(modifier = Modifier.weight(1f)) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "ابحث عن صنف أو باركود للجرد...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(
                                    onClick = { showBarcodeScanner = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("stocktake_scan_barcode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCodeScanner,
                                        contentDescription = "مسح باركود للجرد",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (visibleItems.isNotEmpty()) {
                                    Surface(
                                        onClick = { onMarkAllVisibleMatched(visibleItems) },
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "مطابقة الكل",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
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
                                onClick = { selectedCategory = null },
                                label = "كل الأقسام"
                            )
                            ProductCategory.entries.forEach { cat ->
                                LiquidGlassChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    label = cat.arabicLabel,
                                    leadingIcon = categoryIcon(cat)
                                )
                            }
                        }
                    }

                    if (visibleItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "لا توجد أصناف متاحة للجرد حالياً. أضف أصنافاً من تبويب المخزون.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleItems, key = { "count_${it.id}" }) { item ->
                                StocktakeItemRow(
                                    item = item,
                                    countedQty = drafts[item.id],
                                    onCountChange = { qty -> onUpdateDraft(item.id, qty) },
                                    onDeleteItem = onDeleteItem,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }

                    val countedItems = allItems.mapNotNull { item ->
                        drafts[item.id]?.let { qty -> item to qty }
                    }
                    val totalVarianceUnits = countedItems.sumOf { (item, actual) -> actual - item.quantity }
                    val totalVarianceValue = countedItems.sumOf { (item, actual) ->
                        (actual - item.quantity) * item.costPrice
                    }

                    LiquidGlassPanel(
                        cornerRadius = 24.dp,
                        tintColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 84.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تم جرد ${countedItems.size} من ${allItems.size} صنف",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val varianceSign = if (totalVarianceUnits > 0) "+" else ""
                                Text(
                                    text = "صافي الفرق: $varianceSign$totalVarianceUnits (${formatNumber(totalVarianceValue)} $currencySymbol)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        totalVarianceUnits < 0 -> LocalAlertColors.current.finalWarning1WeekContent
                                        totalVarianceUnits > 0 -> LocalAlertColors.current.safeContent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = sessionNote,
                                onValueChange = { if (it.length <= 200) sessionNote = it },
                                placeholder = { Text("ملاحظة الجرد (مثال: جرد نهاية اليوم)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (countedItems.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onClearDrafts,
                                        enabled = !isSaving,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("مسح")
                                    }
                                }
                                Button(
                                    onClick = { onCommitSession(allItems, sessionNote) },
                                    enabled = countedItems.isNotEmpty() && !isSaving,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("commit_stocktake_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("اعتماد وحفظ الجرد")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (logsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(logsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    if (logsState.data.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "لا توجد حركات جرد أو تعديلات مسجلة بعد.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(logsState.data, key = { it.id }) { log ->
                                AuditLogRowCard(log = log, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "جرد سريع بالباركود",
            subtitle = "امسح باركود الصنف لتحديده وإدخال الكمية الفعلية فوراً",
            onBarcodeDetected = { code ->
                query = code
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
private fun StocktakeItemRow(
    item: InventoryItem,
    countedQty: Long?,
    onCountChange: (Long) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val alertColors = LocalAlertColors.current
    val effectiveQty = countedQty ?: item.quantity
    val hasEntered = countedQty != null
    val variance = if (hasEntered) effectiveQty - item.quantity else 0L
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LiquidGlassPanel(
        cornerRadius = 20.dp,
        tintColor = if (hasEntered) MaterialTheme.colorScheme.primary else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "المسجل: ${item.quantity} ${item.unit} • الانتهاء: ${ExpiryEvaluator.formatDate(item.expirationDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasEntered) {
                        val (label, color) = when {
                            variance == 0L -> "مطابق ✓" to alertColors.safeContent
                            variance > 0L -> "زيادة +$variance" to alertColors.safeContent
                            else -> "عجز $variance" to alertColors.finalWarning1WeekContent
                        }
                        Surface(
                            color = color.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        TextButton(onClick = { onCountChange(item.quantity) }) {
                            Text("مطابق")
                        }
                    }

                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stocktake_delete_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف الصنف نهائياً",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    IconButton(
                        onClick = { onCountChange((effectiveQty - 1L).coerceAtLeast(0L)) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص الفعلي",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = if (hasEntered) countedQty.toString() else "",
                    onValueChange = { raw ->
                        if (raw.isEmpty()) {
                            onCountChange(0L)
                        } else if (raw.all { it.isDigit() } && raw.length <= 7) {
                            raw.toLongOrNull()?.let(onCountChange)
                        }
                    },
                    placeholder = { Text("${item.quantity}") },
                    label = { Text("الكمية الفعلية") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    IconButton(
                        onClick = { onCountChange(effectiveQty + 1L) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "زيادة الفعلي",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف الصنف من الجرد والمخزون") },
            text = { Text("هل تريد حذف صنف «${item.name}» نهائياً لعدم توفره أو انتهائه تماماً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteItem(item)
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("حذف نهائي")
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
