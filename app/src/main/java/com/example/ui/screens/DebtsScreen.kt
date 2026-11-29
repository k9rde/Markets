package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.example.utils.NumberInputUtils
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DebtRecord
import com.example.model.DebtType
import com.example.model.ExpiryEvaluator
import com.example.ui.DebtFilter
import com.example.ui.DebtSummary
import com.example.ui.UiState
import com.example.ui.theme.LocalAlertColors
import com.example.utils.ReportExporter

@Composable
fun DebtsScreen(
    storeName: String,
    currencySymbol: String,
    debtsState: UiState<List<DebtRecord>>,
    filteredDebts: List<DebtRecord>,
    debtSummary: DebtSummary,
    searchQuery: String,
    selectedFilter: DebtFilter,
    isMutating: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (DebtFilter) -> Unit,
    onAddDebt: () -> Unit,
    onEditDebt: (DebtRecord) -> Unit,
    onRecordPayment: (DebtRecord, Double) -> Unit,
    onDeleteDebt: (DebtRecord) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val alertColors = LocalAlertColors.current
    var paymentTarget by remember { mutableStateOf<DebtRecord?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DebtMetricTile(
                    title = "لنا (على الزبائن)",
                    amountText = "${formatNumber(debtSummary.totalReceivable)} $currencySymbol",
                    accentColor = alertColors.safeContent,
                    modifier = Modifier.weight(1f)
                )
                DebtMetricTile(
                    title = "علينا (للموردين)",
                    amountText = "${formatNumber(debtSummary.totalPayable)} $currencySymbol",
                    accentColor = alertColors.finalWarning1WeekContent,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPanel(
                    cornerRadius = 14.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                    text = "ابحث بالاسم أو الهاتف أو الملاحظة...",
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
                                    .testTag("debt_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Surface(
                                onClick = { onSearchChange("") },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.size(24.dp)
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
                    }
                }

                val allDebts = (debtsState as? UiState.Success)?.data.orEmpty()
                if (allDebts.isNotEmpty()) {
                    LiquidGlassPanel(
                        cornerRadius = 12.dp,
                        tintColor = MaterialTheme.colorScheme.primary
                    ) {
                        Surface(
                            onClick = {
                                val report = ReportExporter.buildDebtsReport(storeName, currencySymbol, allDebts)
                                ReportExporter.shareTextReport(context, "كشف الديون — $storeName", report)
                            },
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("share_debts_report")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "مشاركة كشف الديون",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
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
                DebtFilter.entries.forEach { filter ->
                    LiquidGlassChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = filter.arabicLabel
                    )
                }
            }
        }

        when (debtsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    LiquidGlassPanel(tintColor = MaterialTheme.colorScheme.error) {
                        Text(
                            text = debtsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredDebts.isEmpty()) {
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
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (debtsState.data.isEmpty()) "دفتر الديون فارغ" else "لا توجد سجلات تطابق البحث",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "سجل ديون الزبائن (الآجل) ومستحقات الموردين وتابع الدفعات الجزئية بسهولة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onAddDebt,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("empty_add_debt_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تسجيل دين جديد")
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
                            bottom = 86.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(filteredDebts, key = { it.id }) { debt ->
                            DebtItemCard(
                                debt = debt,
                                storeName = storeName,
                                currencySymbol = currencySymbol,
                                isMutating = isMutating,
                                onPayClick = { paymentTarget = debt },
                                onEdit = { onEditDebt(debt) },
                                onDelete = { onDeleteDebt(debt) },
                                onCall = { phone ->
                                    val cleanPhone = phone.filter { it.isDigit() || it == '+' }
                                    if (cleanPhone.isEmpty()) {
                                        onShowMessage("رقم الهاتف غير صالح")
                                    } else {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        try {
                                            context.startActivity(dialIntent)
                                        } catch (_: ActivityNotFoundException) {
                                            onShowMessage("لا يوجد تطبيق اتصال متاح على هذا الجهاز")
                                        }
                                    }
                                },
                                onWhatsAppRemind = {
                                    ReportExporter.openWhatsAppDebtReminder(
                                        context = context,
                                        storeName = storeName,
                                        currency = currencySymbol,
                                        debt = debt
                                    )
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    paymentTarget?.let { target ->
        DebtPaymentDialog(
            debt = target,
            currencySymbol = currencySymbol,
            onDismiss = { paymentTarget = null },
            onConfirmNewPaidTotal = { newPaidTotal ->
                onRecordPayment(target, newPaidTotal)
                paymentTarget = null
            }
        )
    }
}

@Composable
private fun DebtMetricTile(
    title: String,
    amountText: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassPanel(
        cornerRadius = 12.dp,
        tintColor = accentColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DebtItemCard(
    debt: DebtRecord,
    storeName: String,
    currencySymbol: String,
    isMutating: Boolean,
    onPayClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: (String) -> Unit,
    onWhatsAppRemind: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alertColors = LocalAlertColors.current
    val isReceivable = debt.debtTypeEnum() == DebtType.CUSTOMER_OWES_US
    val isSettled = debt.settled()
    val accentColor = when {
        isSettled -> alertColors.safeContent
        isReceivable -> MaterialTheme.colorScheme.primary
        else -> alertColors.finalWarning1WeekContent
    }
    val rawProgress = if (debt.totalAmount > 0.0) {
        (debt.paidAmount / debt.totalAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "debt_progress"
    )

    var showDeleteConfirm by remember { mutableStateOf(false) }

    LiquidGlassPanel(
        cornerRadius = 15.dp,
        tintColor = accentColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_card_${debt.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = debt.personName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = if (isSettled) "مسدد ✓" else debt.debtTypeEnum().arabicLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val details = buildList {
                        if (debt.phoneNumber.isNotBlank()) add(debt.phoneNumber)
                        if (debt.dueDateMillis > 0L) add("الاستحقاق: ${ExpiryEvaluator.formatDate(debt.dueDateMillis)}")
                    }
                    if (details.isNotEmpty()) {
                        Text(
                            text = details.joinToString(" • "),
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
                    if (debt.phoneNumber.isNotBlank()) {
                        Surface(
                            onClick = { onCall(debt.phoneNumber) },
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "اتصال",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onEdit,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("edit_debt_${debt.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "تعديل الدين",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { showDeleteConfirm = true },
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("delete_debt_${debt.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف الدين",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المتبقي: ${formatNumber(debt.remainingAmount())} $currencySymbol",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1
                    )
                    Text(
                        text = "المدفوع ${formatNumber(debt.paidAmount)} / ${formatNumber(debt.totalAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            if (debt.notes.isNotBlank()) {
                Text(
                    text = debt.notes,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { if (!isMutating) onPayClick() },
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("pay_debt_${debt.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "تسديد دفعة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onWhatsAppRemind,
                        color = alertColors.safeContent.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, alertColors.safeContent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("whatsapp_debt_${debt.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "تذكير واتساب",
                                tint = alertColors.safeContent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "واتساب",
                                style = MaterialTheme.typography.labelMedium,
                                color = alertColors.safeContent,
                                fontWeight = FontWeight.Bold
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
            title = { Text("حذف سجل الدين") },
            text = { Text("هل تريد حذف سجل دين «${debt.personName}» نهائياً؟") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DebtPaymentDialog(
    debt: DebtRecord,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmNewPaidTotal: (Double) -> Unit
) {
    val remaining = debt.remainingAmount()
    var payText by remember { mutableStateOf(formatNumber(remaining).replace(",", "")) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة — ${debt.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "المبلغ المتبقي حالياً: ${formatNumber(remaining)} $currencySymbol",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = payText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 12)?.let { clean ->
                            payText = clean
                            errorText = null
                        }
                    },
                    label = { Text("قيمة الدفعة ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onConfirmNewPaidTotal(debt.totalAmount) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("سداد كامل المبلغ (${formatNumber(remaining)})")
                }
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val payment = NumberInputUtils.parseDoubleOrNull(payText)
                if (payment == null || payment <= 0.0 || payment > remaining + 0.01) {
                    errorText = "أدخل مبلغاً صحيحاً لا يتجاوز ${formatNumber(remaining)}"
                } else {
                    val newPaid = (debt.paidAmount + payment).coerceAtMost(debt.totalAmount)
                    onConfirmNewPaidTotal(newPaid)
                }
            }) { Text("تأكيد الدفعة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDebtSheet(
    existingDebt: DebtRecord?,
    currencySymbol: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DebtRecord) -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var personName by remember { mutableStateOf(existingDebt?.personName ?: "") }
    var phoneNumber by remember { mutableStateOf(existingDebt?.phoneNumber ?: "") }
    var debtType by remember { mutableStateOf(existingDebt?.debtTypeEnum() ?: DebtType.CUSTOMER_OWES_US) }
    var totalAmountText by remember {
        mutableStateOf(
            existingDebt?.totalAmount?.takeIf { it > 0.0 }?.let { formatNumber(it).replace(",", "") } ?: ""
        )
    }
    var paidAmountText by remember {
        mutableStateOf(
            existingDebt?.paidAmount?.takeIf { it > 0.0 }?.let { formatNumber(it).replace(",", "") } ?: "0"
        )
    }
    var dueDateMillis by remember { mutableLongStateOf(existingDebt?.dueDateMillis ?: 0L) }
    var notes by remember { mutableStateOf(existingDebt?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (existingDebt == null) "تسجيل دين / معاملة آجلة" else "تعديل بيانات الدين",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DebtType.entries.forEach { type ->
                    LiquidGlassChip(
                        selected = debtType == type,
                        onClick = { debtType = type },
                        label = type.arabicLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            CompactFormField(
                value = personName,
                onValueChange = { if (it.length <= 100) personName = it; validationError = null },
                label = "اسم الزبون أو المورد *",
                placeholder = "أدخل الاسم",
                leadingIcon = {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                inputModifier = Modifier.testTag("debt_person_input")
            )

            CompactFormField(
                value = phoneNumber,
                onValueChange = { if (it.length <= 30) phoneNumber = it },
                label = "رقم الهاتف",
                placeholder = "اختياري",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                leadingIcon = {
                    Icon(
                        Icons.Filled.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactFormField(
                    value = totalAmountText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 12)?.let { clean ->
                            totalAmountText = clean
                            validationError = null
                        }
                    },
                    label = "المبلغ الكلي ($currencySymbol) *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    inputModifier = Modifier.testTag("debt_total_input")
                )

                CompactFormField(
                    value = paidAmountText,
                    onValueChange = { input ->
                        NumberInputUtils.filterDecimalInput(input, maxLength = 12)?.let { clean ->
                            paidAmountText = clean
                            validationError = null
                        }
                    },
                    label = "المدفوع مقدماً",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                onClick = { showDatePicker = true },
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (dueDateMillis > 0L) "الاستحقاق: ${ExpiryEvaluator.formatDate(dueDateMillis)}"
                        else "تحديد تاريخ الاستحقاق (اختياري)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            CompactFormField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = "ملاحظات أو تفاصيل الفاتورة",
                singleLine = false,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedName = personName.trim()
                    val total = NumberInputUtils.parseDoubleOrNull(totalAmountText)
                    val paid = NumberInputUtils.parseDoubleOrNull(paidAmountText.ifBlank { "0" })
                    when {
                        trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم الزبون أو المورد"
                        total == null || total <= 0.0 -> validationError = "يرجى إدخال مبلغ صحيح أكبر من صفر"
                        paid == null || paid < 0.0 -> validationError = "قيمة المدفوع غير صحيحة"
                        paid > total -> validationError = "المبلغ المدفوع لا يمكن أن يتجاوز المبلغ الكلي"
                        else -> {
                            onSave(
                                DebtRecord(
                                    id = existingDebt?.id ?: "",
                                    personName = trimmedName,
                                    phoneNumber = phoneNumber.trim(),
                                    debtType = debtType.name,
                                    totalAmount = total,
                                    paidAmount = paid,
                                    dueDateMillis = dueDateMillis,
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
                    .height(44.dp)
                    .testTag("save_debt_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (existingDebt == null) "حفظ الدين في السجل" else "حفظ التعديلات")
                }
            }
        }
    }

    if (showDatePicker) {
        val initial = dueDateMillis.takeIf { it > 0L } ?: ExpiryEvaluator.daysOffsetFromToday(14)
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        dueDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(it)
                    }
                    showDatePicker = false
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = {
                    dueDateMillis = 0L
                    showDatePicker = false
                }) { Text("بدون تاريخ") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
