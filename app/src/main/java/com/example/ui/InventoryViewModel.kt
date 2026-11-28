package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLockScope
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AppUpdateRelease
import com.example.data.AppUpdateService
import com.example.data.AppUpdateUiState
import com.example.data.InventoryDataSource
import com.example.data.IraqiFxService
import com.example.data.SettingsRepository
import com.example.model.AuditLog
import com.example.model.DebtRecord
import com.example.model.DebtType
import com.example.model.ExpenseCategory
import com.example.model.ExpenseRecord
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val route: String) {
    DASHBOARD("dashboard"),
    INVENTORY("inventory"),
    STOCKTAKE("stocktake"),
    ALERTS("alerts"),
    DEBTS("debts")
}

enum class InventoryFilter(val arabicLabel: String) {
    ALL("الكل"),
    EXPIRED("منتهي"),
    FINAL_1_WEEK("تحذير أخير"),
    WARNING_2_WEEKS("تحذير مبكر"),
    LOW_STOCK("نقص مخزون")
}

enum class InventorySortOrder(val arabicLabel: String) {
    EXPIRY_ASC("الأقرب انتهاءً"),
    NAME_ASC("الاسم (أ-ي)"),
    QTY_ASC("الأقل كمية"),
    VALUE_DESC("الأعلى قيمة")
}

enum class DebtFilter(val arabicLabel: String) {
    ALL("الكل"),
    CUSTOMER_OWES_US("ديون الزبائن (لنا)"),
    WE_OWE_SUPPLIER("ديون الموردين (علينا)"),
    UNSETTLED("غير مسددة"),
    SETTLED("مسددة")
}

data class StoreSummary(
    val totalSkus: Int = 0,
    val totalUnits: Long = 0L,
    val totalCostValue: Double = 0.0,
    val totalSellingValue: Double = 0.0,
    val expiredItems: List<InventoryItem> = emptyList(),
    val finalWarning1WeekItems: List<InventoryItem> = emptyList(),
    val warning2WeeksItems: List<InventoryItem> = emptyList(),
    val safeItems: List<InventoryItem> = emptyList(),
    val lowStockItems: List<InventoryItem> = emptyList(),
    val categoryCounts: Map<ProductCategory, Int> = emptyMap()
) {
    val urgentAlertsCount: Int
        get() = expiredItems.size + finalWarning1WeekItems.size + warning2WeeksItems.size

    val estimatedGrossProfit: Double
        get() = (totalSellingValue - totalCostValue)

    val healthPercent: Int
        get() {
            val activeCount = expiredItems.size + finalWarning1WeekItems.size +
                warning2WeeksItems.size + safeItems.size
            if (activeCount == 0) return 100
            return ((safeItems.size * 100.0) / activeCount).toInt().coerceIn(0, 100)
        }
}

data class DebtSummary(
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val unsettledCount: Int = 0,
    val totalCount: Int = 0
) {
    val netBalance: Double
        get() = totalReceivable - totalPayable
}

data class ExpenseSummary(
    val totalExpenses: Double = 0.0,
    val totalCount: Int = 0,
    val categoryTotals: Map<ExpenseCategory, Double> = emptyMap()
)

data class BatchMetaInfo(
    val groupKey: String,
    val totalBatches: Int,
    val totalGroupQuantity: Long,
    val isEarliestFefoBatch: Boolean
)

data class ProductBatchGroup(
    val groupKey: String,
    val displayName: String,
    val barcode: String,
    val category: ProductCategory,
    val unit: String,
    val totalQuantity: Long,
    val batches: List<InventoryItem>
)

class InventoryViewModel(
    private val repository: InventoryDataSource,
    private val settingsRepository: SettingsRepository,
    private val currentUserId: String,
    private val fxService: IraqiFxService = IraqiFxService(),
    private val appUpdateService: AppUpdateService = AppUpdateService()
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings()
        )

    val itemsState: StateFlow<UiState<List<InventoryItem>>> =
        repository.observeInventoryItems(currentUserId)
            .map<List<InventoryItem>, UiState<List<InventoryItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing inventory items", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل بيانات المخزون"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId)
            .map<List<AuditLog>, UiState<List<AuditLog>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing audit logs", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل سجل الجرد"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val debtsState: StateFlow<UiState<List<DebtRecord>>> =
        repository.observeDebts(currentUserId)
            .map<List<DebtRecord>, UiState<List<DebtRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing debts", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل سجل الديون"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> =
        repository.observeExpenses(currentUserId)
            .map<List<ExpenseRecord>, UiState<List<ExpenseRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing expenses", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل سجل المصروفات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val storeSummary: StateFlow<StoreSummary> = combine(itemsState, settings) { state, appSettings ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        computeSummary(items, appSettings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StoreSummary()
    )

    val debtSummary: StateFlow<DebtSummary> = debtsState
        .map { state ->
            val debts = (state as? UiState.Success)?.data ?: emptyList()
            computeDebtSummary(debts)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DebtSummary()
        )

    val expenseSummary: StateFlow<ExpenseSummary> = expensesState
        .map { state ->
            val expenses = (state as? UiState.Success)?.data ?: emptyList()
            computeExpenseSummary(expenses)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExpenseSummary()
        )

    val netEstimatedProfit: StateFlow<Double> = combine(storeSummary, expenseSummary) { store, exp ->
        store.estimatedGrossProfit - exp.totalExpenses
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0.0
    )

    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ProductCategory?>(null)
    val selectedCategory: StateFlow<ProductCategory?> = _selectedCategory.asStateFlow()

    private val _selectedFilter = MutableStateFlow(InventoryFilter.ALL)
    val selectedFilter: StateFlow<InventoryFilter> = _selectedFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(InventorySortOrder.EXPIRY_ASC)
    val sortOrder: StateFlow<InventorySortOrder> = _sortOrder.asStateFlow()

    private val _groupedProductView = MutableStateFlow(false)
    val groupedProductView: StateFlow<Boolean> = _groupedProductView.asStateFlow()

    private val _alertsFilter = MutableStateFlow(InventoryFilter.ALL)
    val alertsFilter: StateFlow<InventoryFilter> = _alertsFilter.asStateFlow()

    private val _debtSearchQuery = MutableStateFlow("")
    val debtSearchQuery: StateFlow<String> = _debtSearchQuery.asStateFlow()

    private val _selectedDebtFilter = MutableStateFlow(DebtFilter.ALL)
    val selectedDebtFilter: StateFlow<DebtFilter> = _selectedDebtFilter.asStateFlow()

    private val _expenseSearchQuery = MutableStateFlow("")
    val expenseSearchQuery: StateFlow<String> = _expenseSearchQuery.asStateFlow()

    private val _selectedExpenseCategory = MutableStateFlow<ExpenseCategory?>(null)
    val selectedExpenseCategory: StateFlow<ExpenseCategory?> = _selectedExpenseCategory.asStateFlow()

    private val _stocktakeDrafts = MutableStateFlow<Map<String, Long>>(emptyMap())
    val stocktakeDrafts: StateFlow<Map<String, Long>> = _stocktakeDrafts.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _isSyncingFx = MutableStateFlow(false)
    val isSyncingFx: StateFlow<Boolean> = _isSyncingFx.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var lastAutoSyncMillis: Long = 0L
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var lastFetchedRelease: AppUpdateRelease? = null
    private var hasAutoCheckedUpdates: Boolean = false

    init {
        syncIraqiUsdRateFromSite(silent = true)
    }

    private data class FilterCriteria(
        val query: String,
        val category: ProductCategory?,
        val filter: InventoryFilter,
        val sort: InventorySortOrder,
        val settings: AppSettings
    )

    val filteredInventory: StateFlow<List<InventoryItem>> = combine(
        itemsState,
        combine(_searchQuery, _selectedCategory, _selectedFilter, _sortOrder, settings) { q, c, f, s, st ->
            FilterCriteria(q, c, f, s, st)
        }
    ) { state, criteria ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        val trimmed = criteria.query.trim().lowercase()
        val filtered = items.filter { item ->
            val matchesQuery = trimmed.isEmpty() ||
                item.name.lowercase().contains(trimmed) ||
                item.barcode.lowercase().contains(trimmed) ||
                item.batchNumber.lowercase().contains(trimmed) ||
                item.supplierName.lowercase().contains(trimmed)

            val matchesCategory = criteria.category == null || item.categoryEnum() == criteria.category

            val level = ExpiryEvaluator.evaluate(
                expirationDateMillis = item.expirationDateMillis,
                earlyWarningDays = criteria.settings.earlyWarningDays.toLong(),
                finalWarningDays = criteria.settings.finalWarningDays.toLong()
            ).level
            val matchesFilter = when (criteria.filter) {
                InventoryFilter.ALL -> true
                InventoryFilter.EXPIRED -> level == ExpiryAlertLevel.EXPIRED
                InventoryFilter.FINAL_1_WEEK -> level == ExpiryAlertLevel.FINAL_WARNING_1_WEEK
                InventoryFilter.WARNING_2_WEEKS -> level == ExpiryAlertLevel.WARNING_2_WEEKS
                InventoryFilter.LOW_STOCK -> item.lowStock()
            }

            matchesQuery && matchesCategory && matchesFilter
        }
        when (criteria.sort) {
            InventorySortOrder.EXPIRY_ASC -> filtered.sortedBy {
                if (it.expirationDateMillis > 0L) it.expirationDateMillis else Long.MAX_VALUE
            }
            InventorySortOrder.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            InventorySortOrder.QTY_ASC -> filtered.sortedBy { it.quantity }
            InventorySortOrder.VALUE_DESC -> filtered.sortedByDescending { it.totalSellingValue() }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val filteredDebts: StateFlow<List<DebtRecord>> = combine(
        debtsState,
        _debtSearchQuery,
        _selectedDebtFilter
    ) { state, query, filter ->
        val debts = (state as? UiState.Success)?.data ?: emptyList()
        val trimmed = query.trim().lowercase()
        debts.filter { debt ->
            val matchesQuery = trimmed.isEmpty() ||
                debt.personName.lowercase().contains(trimmed) ||
                debt.phoneNumber.lowercase().contains(trimmed) ||
                debt.notes.lowercase().contains(trimmed)

            val matchesFilter = when (filter) {
                DebtFilter.ALL -> true
                DebtFilter.CUSTOMER_OWES_US -> debt.debtTypeEnum() == DebtType.CUSTOMER_OWES_US
                DebtFilter.WE_OWE_SUPPLIER -> debt.debtTypeEnum() == DebtType.WE_OWE_SUPPLIER
                DebtFilter.UNSETTLED -> !debt.settled()
                DebtFilter.SETTLED -> debt.settled()
            }

            matchesQuery && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val filteredExpenses: StateFlow<List<ExpenseRecord>> = combine(
        expensesState,
        _expenseSearchQuery,
        _selectedExpenseCategory
    ) { state, query, category ->
        val expenses = (state as? UiState.Success)?.data ?: emptyList()
        val trimmed = query.trim().lowercase()
        expenses.filter { exp ->
            val matchesQuery = trimmed.isEmpty() ||
                exp.title.lowercase().contains(trimmed) ||
                exp.notes.lowercase().contains(trimmed)
            val matchesCat = category == null || exp.categoryEnum() == category
            matchesQuery && matchesCat
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val batchMetaMap: StateFlow<Map<String, BatchMetaInfo>> = itemsState
        .map { state ->
            val items = (state as? UiState.Success)?.data ?: emptyList()
            computeBatchMeta(items)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    val groupedFilteredInventory: StateFlow<List<ProductBatchGroup>> = filteredInventory
        .map { items ->
            items.groupBy { it.productGroupKey() }.map { (groupKey, batches) ->
                val ordered = batches.sortedBy {
                    if (it.expirationDateMillis > 0L) it.expirationDateMillis else Long.MAX_VALUE
                }
                val primary = ordered.first()
                ProductBatchGroup(
                    groupKey = groupKey,
                    displayName = primary.name,
                    barcode = primary.barcode,
                    category = primary.categoryEnum(),
                    unit = primary.unit,
                    totalQuantity = ordered.sumOf { it.quantity },
                    batches = ordered
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun jumpToAlerts(filter: InventoryFilter = InventoryFilter.ALL) {
        _alertsFilter.value = filter
        _selectedTab.value = MainTab.ALERTS
    }

    fun jumpToInventory(
        filter: InventoryFilter = InventoryFilter.ALL,
        category: ProductCategory? = null
    ) {
        _selectedFilter.value = filter
        _selectedCategory.value = category
        _selectedTab.value = MainTab.INVENTORY
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: ProductCategory?) {
        _selectedCategory.value = category
    }

    fun setInventoryFilter(filter: InventoryFilter) {
        _selectedFilter.value = filter
    }

    fun setSortOrder(order: InventorySortOrder) {
        _sortOrder.value = order
    }

    fun setGroupedProductView(enabled: Boolean) {
        _groupedProductView.value = enabled
    }

    fun setAlertsFilter(filter: InventoryFilter) {
        _alertsFilter.value = filter
    }

    fun setDebtSearchQuery(query: String) {
        _debtSearchQuery.value = query
    }

    fun setDebtFilter(filter: DebtFilter) {
        _selectedDebtFilter.value = filter
    }

    fun setExpenseSearchQuery(query: String) {
        _expenseSearchQuery.value = query
    }

    fun setExpenseCategoryFilter(category: ExpenseCategory?) {
        _selectedExpenseCategory.value = category
    }

    fun findTemplateByBarcode(barcode: String): InventoryItem? {
        val clean = barcode.trim().lowercase()
        if (clean.isEmpty()) return null
        val items = (itemsState.value as? UiState.Success)?.data ?: return null
        return items.firstOrNull { it.barcode.trim().lowercase() == clean }
    }

    fun updateStocktakeDraft(itemId: String, actualQty: Long) {
        val clamped = actualQty.coerceIn(0L, 1_000_000L)
        _stocktakeDrafts.value = _stocktakeDrafts.value.toMutableMap().apply {
            put(itemId, clamped)
        }
    }

    fun markAllVisibleMatched(items: List<InventoryItem>) {
        if (items.isEmpty()) return
        val updated = _stocktakeDrafts.value.toMutableMap()
        items.forEach { item ->
            if (!updated.containsKey(item.id)) {
                updated[item.id] = item.quantity
            }
        }
        _stocktakeDrafts.value = updated
    }

    fun clearStocktakeDrafts() {
        _stocktakeDrafts.value = emptyMap()
    }

    fun saveProduct(existing: InventoryItem?, draft: InventoryItem, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = if (existing == null) {
                    repository.addItem(draft)
                } else {
                    repository.updateItemDetails(existing, draft)
                }
                result.onSuccess {
                    _messages.send(if (existing == null) "تمت إضافة الصنف للمخزون" else "تم تحديث بيانات الصنف")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حفظ الصنف")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun adjustStockQuantity(
        item: InventoryItem,
        newQty: Long,
        actionType: StockActionType,
        note: String = ""
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.adjustStockQuantity(item, newQty.coerceIn(0L, 1_000_000L), actionType, note)
                result.onSuccess {
                    val msg = when (actionType) {
                        StockActionType.DISPOSE_EXPIRED -> "تم سحب وإتلاف كمية «${item.name}» وتسجيل الحركة"
                        StockActionType.STOCK_IN -> "تم توريد كمية جديدة لـ «${item.name}»"
                        StockActionType.STOCK_OUT -> "تم صرف كمية من «${item.name}»"
                        else -> "تم تحديث كمية «${item.name}»"
                    }
                    _messages.send(msg)
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر تحديث المخزون")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteProduct(item: InventoryItem) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.deleteItem(item)
                result.onSuccess {
                    _stocktakeDrafts.value = _stocktakeDrafts.value - item.id
                    _messages.send("تم حذف «${item.name}» من المخزون")
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حذف الصنف")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun commitStocktakeSession(items: List<InventoryItem>, sessionNote: String) {
        val drafts = _stocktakeDrafts.value
        val toCommit = items.mapNotNull { item ->
            drafts[item.id]?.let { counted -> item to counted }
        }
        if (toCommit.isEmpty()) {
            viewModelScope.launch {
                _messages.send("أدخل الكمية الفعلية لصنف واحد على الأقل قبل الاعتماد")
            }
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.commitBatchStockCount(toCommit, sessionNote)
                result.onSuccess { count ->
                    _stocktakeDrafts.value = emptyMap()
                    _messages.send("تم اعتماد جرد $count صنف وتسجيل الفروقات بنجاح")
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حفظ جلسة الجرد")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun saveDebt(existing: DebtRecord?, draft: DebtRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = if (existing == null) {
                    repository.addDebt(draft)
                } else {
                    repository.updateDebt(existing, draft)
                }
                result.onSuccess {
                    _messages.send(if (existing == null) "تم تسجيل الدين بنجاح" else "تم تحديث بيانات الدين")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حفظ سجل الدين")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun recordDebtPayment(debt: DebtRecord, newPaidAmount: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.recordDebtPayment(debt, newPaidAmount.coerceIn(0.0, debt.totalAmount))
                result.onSuccess {
                    val msg = if (newPaidAmount >= debt.totalAmount - 0.001) {
                        "تم تسديد دين «${debt.personName}» بالكامل ✓"
                    } else {
                        "تم تسجيل دفعة جديدة لـ «${debt.personName}»"
                    }
                    _messages.send(msg)
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر تسجيل الدفعة")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteDebt(debt: DebtRecord) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.deleteDebt(debt)
                result.onSuccess {
                    _messages.send("تم حذف سجل الدين لـ «${debt.personName}»")
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حذف سجل الدين")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun saveExpense(existing: ExpenseRecord?, draft: ExpenseRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = if (existing == null) {
                    repository.addExpense(draft)
                } else {
                    repository.updateExpense(existing, draft)
                }
                result.onSuccess {
                    _messages.send(if (existing == null) "تم تسجيل المصروف بنجاح" else "تم تحديث بيانات المصروف")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حفظ المصروف")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.deleteExpense(expense)
                result.onSuccess {
                    _messages.send("تم حذف مصروف «${expense.title}»")
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حذف المصروف")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun updateStoreName(name: String) {
        viewModelScope.launch {
            settingsRepository.updateStoreName(name)
            _messages.send("تم تحديث اسم المتجر")
        }
    }

    fun updateCurrency(symbol: String) {
        viewModelScope.launch {
            settingsRepository.updateCurrency(symbol)
            _messages.send("تم تحديث العملة الافتراضية")
        }
    }

    fun updateAlertThresholds(earlyDays: Int, finalDays: Int) {
        viewModelScope.launch {
            settingsRepository.updateAlertThresholds(earlyDays, finalDays)
        }
    }

    fun resetDefaultThresholds() {
        viewModelScope.launch {
            settingsRepository.updateAlertThresholds(14, 7)
            _messages.send("تمت استعادة حدود التنبيه الافتراضية (١٤ و ٧ أيام)")
        }
    }

    fun updateAutoNotify(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAutoNotify(enabled)
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(mode)
        }
    }

    fun enableAppLock(pin: String, scope: AppLockScope) {
        viewModelScope.launch {
            settingsRepository.enableAppLock(pin, scope)
            _messages.send("تم تفعيل قفل الأمان بنجاح")
        }
    }

    fun changeAppLockPin(newPin: String) {
        viewModelScope.launch {
            settingsRepository.changeAppLockPin(newPin)
            _messages.send("تم تغيير الرمز السري بنجاح")
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            settingsRepository.disableAppLock()
            _messages.send("تم إيقاف قفل الأمان")
        }
    }

    fun updateBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateBiometricEnabled(enabled)
        }
    }

    fun updateLockScope(scope: AppLockScope) {
        viewModelScope.launch {
            settingsRepository.updateLockScope(scope)
        }
    }

    fun updateIraqiUsdRate(ratePer100: Double) {
        viewModelScope.launch {
            settingsRepository.updateIraqiUsdRate(
                ratePer100 = ratePer100,
                source = "تعديل يدوي",
                asOf = SettingsRepository.formatLocalDateKey(System.currentTimeMillis())
            )
            val safe = ratePer100.coerceIn(
                SettingsRepository.MIN_IRAQI_USD_RATE_PER_100,
                SettingsRepository.MAX_IRAQI_USD_RATE_PER_100
            )
            val formatted = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(safe.toLong())
            _messages.send("تم تحديث سعر صرف السوق العراقي لليوم: 100$ = $formatted د.ع")
        }
    }

    fun syncIraqiUsdRateFromSite(silent: Boolean = false) {
        if (_isSyncingFx.value) return
        val now = System.currentTimeMillis()
        if (silent && (now - lastAutoSyncMillis) < 15_000L) return
        _isSyncingFx.value = true
        viewModelScope.launch {
            try {
                val result = fxService.fetchLatestIraqiMarketRate()
                result.onSuccess { quote ->
                    lastAutoSyncMillis = System.currentTimeMillis()
                    settingsRepository.updateIraqiUsdRate(
                        ratePer100 = quote.sellRatePer100,
                        source = quote.sourceLabel,
                        asOf = quote.asOfDate.ifBlank {
                            SettingsRepository.formatLocalDateKey(System.currentTimeMillis())
                        }
                    )
                    if (!silent) {
                        val perOneFormatted = java.text.NumberFormat
                            .getIntegerInstance(java.util.Locale.US)
                            .format((quote.sellRatePer100 / 100.0).toLong())
                        val per100Formatted = java.text.NumberFormat
                            .getIntegerInstance(java.util.Locale.US)
                            .format(quote.sellRatePer100.toLong())
                        _messages.send("تم تحديث سعر الصرف اليومي • 1$ = $perOneFormatted د.ع (100$ = $per100Formatted د.ع)")
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed to sync FX rate", err)
                    if (!silent) {
                        _messages.send("تعذر جلب سعر الصرف تلقائياً، تأكد من الاتصال أو حدّثه يدوياً")
                    }
                }
            } finally {
                _isSyncingFx.value = false
            }
        }
    }

    fun loadStarterSamplePack() {
        viewModelScope.launch {
            _isMutating.value = true
            val starterItems = listOf(
                InventoryItem(
                    name = "حليب طازج كامل الدسم ١ لتر",
                    barcode = "628100110001",
                    category = ProductCategory.DAIRY.name,
                    unit = "عبوة",
                    quantity = 18L,
                    minStock = 6L,
                    costPrice = 1500.0,
                    sellingPrice = 2000.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-10),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(4),
                    batchNumber = "D-402",
                    supplierName = "ألبان المراعي"
                ),
                InventoryItem(
                    name = "جبن موزاريلا مبشور ٤٠٠ غ",
                    barcode = "628100110002",
                    category = ProductCategory.CHEESE.name,
                    unit = "كيس",
                    quantity = 12L,
                    minStock = 5L,
                    costPrice = 3200.0,
                    sellingPrice = 4250.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-45),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(11),
                    batchNumber = "CH-18",
                    supplierName = "شركة الأجبان الذهبية"
                ),
                InventoryItem(
                    name = "شوكولاتة بالحليب وبندق ١٠٠ غ",
                    barcode = "628100110003",
                    category = ProductCategory.SWEETS.name,
                    unit = "حبة",
                    quantity = 35L,
                    minStock = 10L,
                    costPrice = 1250.0,
                    sellingPrice = 1750.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-30),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(150),
                    batchNumber = "SW-90",
                    supplierName = "حلويات الشام"
                ),
                InventoryItem(
                    name = "صدور دجاج مجمدة ١ كغم",
                    barcode = "628100110004",
                    category = ProductCategory.MEAT.name,
                    unit = "عبوة",
                    quantity = 9L,
                    minStock = 8L,
                    costPrice = 4500.0,
                    sellingPrice = 5750.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-20),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(60),
                    batchNumber = "MT-12",
                    supplierName = "مزارع النخبة"
                ),
                InventoryItem(
                    name = "آيس كريم فانيليا عائلي ١ لتر",
                    barcode = "628100110005",
                    category = ProductCategory.FROZEN.name,
                    unit = "علبة",
                    quantity = 6L,
                    minStock = 5L,
                    costPrice = 3800.0,
                    sellingPrice = 5000.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-60),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(-1),
                    batchNumber = "FZ-07",
                    supplierName = "المثلجات السعيدة"
                ),
                InventoryItem(
                    name = "مشروب غازي كولا ٣٣٠ مل",
                    barcode = "628100110006",
                    category = ProductCategory.SOFT_DRINKS.name,
                    unit = "عبوة",
                    quantity = 48L,
                    minStock = 12L,
                    costPrice = 400.0,
                    sellingPrice = 600.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-25),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(210),
                    batchNumber = "SD-31",
                    supplierName = "تعبئة المشروبات"
                ),
                InventoryItem(
                    name = "عصير برتقال طبيعي ١٠٠٪",
                    barcode = "628100110007",
                    category = ProductCategory.NATURAL_DRINKS.name,
                    unit = "زجاجة",
                    quantity = 4L,
                    minStock = 6L,
                    costPrice = 1800.0,
                    sellingPrice = 2500.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-12),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(6),
                    batchNumber = "ND-55",
                    supplierName = "عصائر البستان"
                ),
                InventoryItem(
                    name = "سائل غسيل الصحون بالليمون ٧٥٠ مل",
                    barcode = "628100110008",
                    category = ProductCategory.CLEANING.name,
                    unit = "عبوة",
                    quantity = 20L,
                    minStock = 5L,
                    costPrice = 1600.0,
                    sellingPrice = 2250.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-40),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(365),
                    batchNumber = "CL-88",
                    supplierName = "منظفات الصفاء"
                ),
                InventoryItem(
                    name = "أكياس حفظ الطعام ٤٠ كيس",
                    barcode = "628100110009",
                    category = ProductCategory.HOUSEHOLD_ITEMS.name,
                    unit = "علبة",
                    quantity = 15L,
                    minStock = 4L,
                    costPrice = 900.0,
                    sellingPrice = 1500.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-15),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(540),
                    batchNumber = "HH-04",
                    supplierName = "تجهيزات البيت"
                ),
                InventoryItem(
                    name = "ورق مطبخ عالي الامتصاص ٣ رولات",
                    barcode = "628100110010",
                    category = ProductCategory.HOME_SUPPLIES.name,
                    unit = "ربطة",
                    quantity = 14L,
                    minStock = 5L,
                    costPrice = 2000.0,
                    sellingPrice = 2750.0,
                    productionDateMillis = ExpiryEvaluator.daysOffsetFromToday(-20),
                    expirationDateMillis = ExpiryEvaluator.daysOffsetFromToday(400),
                    batchNumber = "HS-19",
                    supplierName = "تجهيزات البيت"
                )
            )
            var added = 0
            try {
                starterItems.forEach { item ->
                    if (repository.addItem(item).isSuccess) {
                        added++
                    }
                }
            } finally {
                _isMutating.value = false
            }
            _messages.send(
                if (added > 0) "تمت إضافة $added أصناف نموذجية عبر الأقسام بنجاح"
                else "تعذر إضافة الأصناف النموذجية"
            )
        }
    }

    private fun computeSummary(items: List<InventoryItem>, appSettings: AppSettings): StoreSummary {
        val today = ExpiryEvaluator.todayUtcMidnightMillis()
        val earlyDays = appSettings.earlyWarningDays.toLong()
        val finalDays = appSettings.finalWarningDays.toLong()

        val expired = mutableListOf<InventoryItem>()
        val final1Week = mutableListOf<InventoryItem>()
        val warning2Weeks = mutableListOf<InventoryItem>()
        val safe = mutableListOf<InventoryItem>()
        val lowStock = mutableListOf<InventoryItem>()
        val catCounts = mutableMapOf<ProductCategory, Int>()

        var totalUnits = 0L
        var totalCost = 0.0
        var totalSelling = 0.0

        items.forEach { item ->
            totalUnits += item.quantity
            totalCost += item.totalCostValue()
            totalSelling += item.totalSellingValue()
            val cat = item.categoryEnum()
            catCounts[cat] = (catCounts[cat] ?: 0) + 1
            if (item.lowStock()) lowStock.add(item)

            if (item.quantity > 0L) {
                when (
                    ExpiryEvaluator.evaluate(
                        expirationDateMillis = item.expirationDateMillis,
                        referenceTodayUtcMillis = today,
                        earlyWarningDays = earlyDays,
                        finalWarningDays = finalDays
                    ).level
                ) {
                    ExpiryAlertLevel.EXPIRED -> expired.add(item)
                    ExpiryAlertLevel.FINAL_WARNING_1_WEEK -> final1Week.add(item)
                    ExpiryAlertLevel.WARNING_2_WEEKS -> warning2Weeks.add(item)
                    ExpiryAlertLevel.SAFE -> safe.add(item)
                }
            } else {
                safe.add(item)
            }
        }

        return StoreSummary(
            totalSkus = items.size,
            totalUnits = totalUnits,
            totalCostValue = totalCost,
            totalSellingValue = totalSelling,
            expiredItems = expired,
            finalWarning1WeekItems = final1Week,
            warning2WeeksItems = warning2Weeks,
            safeItems = safe,
            lowStockItems = lowStock,
            categoryCounts = catCounts
        )
    }

    private fun computeDebtSummary(debts: List<DebtRecord>): DebtSummary {
        var receivable = 0.0
        var payable = 0.0
        var unsettled = 0
        debts.forEach { debt ->
            val remaining = debt.remainingAmount()
            if (!debt.settled()) {
                unsettled++
                if (debt.debtTypeEnum() == DebtType.CUSTOMER_OWES_US) {
                    receivable += remaining
                } else {
                    payable += remaining
                }
            }
        }
        return DebtSummary(
            totalReceivable = receivable,
            totalPayable = payable,
            unsettledCount = unsettled,
            totalCount = debts.size
        )
    }

    private fun computeExpenseSummary(expenses: List<ExpenseRecord>): ExpenseSummary {
        var total = 0.0
        val catTotals = mutableMapOf<ExpenseCategory, Double>()
        expenses.forEach { exp ->
            total += exp.amount
            val cat = exp.categoryEnum()
            catTotals[cat] = (catTotals[cat] ?: 0.0) + exp.amount
        }
        return ExpenseSummary(
            totalExpenses = total,
            totalCount = expenses.size,
            categoryTotals = catTotals
        )
    }

    private fun computeBatchMeta(items: List<InventoryItem>): Map<String, BatchMetaInfo> {
        val result = mutableMapOf<String, BatchMetaInfo>()
        val grouped = items.groupBy { it.productGroupKey() }
        grouped.forEach { (key, batches) ->
            val totalQty = batches.sumOf { it.quantity }
            val earliestActiveId = batches
                .filter { it.quantity > 0L }
                .minByOrNull { if (it.expirationDateMillis > 0L) it.expirationDateMillis else Long.MAX_VALUE }
                ?.id
            batches.forEach { batch ->
                result[batch.id] = BatchMetaInfo(
                    groupKey = key,
                    totalBatches = batches.size,
                    totalGroupQuantity = totalQty,
                    isEarliestFefoBatch = batches.size > 1 && batch.id == earliestActiveId
                )
            }
        }
        return result
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (silent && hasAutoCheckedUpdates) return
        if (silent) hasAutoCheckedUpdates = true
        val currentState = _appUpdateState.value
        if (currentState is AppUpdateUiState.Downloading || currentState is AppUpdateUiState.ReadyToInstall) {
            if (!silent) _showUpdateDialog.value = true
            return
        }
        updateCheckJob?.cancel()
        if (!silent) {
            _appUpdateState.value = AppUpdateUiState.Checking
            _showUpdateDialog.value = true
        }
        updateCheckJob = viewModelScope.launch {
            val result = appUpdateService.fetchLatestRelease()
            result.onSuccess { release ->
                lastFetchedRelease = release
                val currentVersion = AppUpdateService.currentAppVersionName
                if (release != null && AppUpdateService.isNewerVersion(release.versionName, currentVersion)) {
                    _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                        release = release,
                        currentVersion = currentVersion
                    )
                    _showUpdateDialog.value = true
                } else {
                    _appUpdateState.value = AppUpdateUiState.UpToDate(
                        currentVersion = currentVersion,
                        latestRelease = release
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "App update check failed", err)
                if (!silent) {
                    _appUpdateState.value = AppUpdateUiState.Error(
                        message = "تعذر الاتصال للتحقق من التحديثات، تأكد من اتصال الإنترنت وحاول مجدداً."
                    )
                }
            }
        }
    }

    fun openWhatsNewDialog() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.Idle) {
            _appUpdateState.value = AppUpdateUiState.UpToDate(
                currentVersion = AppUpdateService.currentAppVersionName,
                latestRelease = lastFetchedRelease
            )
        }
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        if (_appUpdateState.value !is AppUpdateUiState.Downloading) {
            _showUpdateDialog.value = false
        }
    }

    fun startDirectApkDownload(context: Context, release: AppUpdateRelease) {
        if (_appUpdateState.value is AppUpdateUiState.Downloading) return
        val appContext = context.applicationContext
        updateDownloadJob?.cancel()
        _showUpdateDialog.value = true
        _appUpdateState.value = AppUpdateUiState.Downloading(
            release = release,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        updateDownloadJob = viewModelScope.launch {
            try {
                appUpdateService.downloadApk(appContext, release).collect { progress ->
                    val completedPath = progress.completedFilePath
                    if (progress.progressPercent >= 100 && completedPath != null) {
                        _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                            release = release,
                            apkFilePath = completedPath,
                            autoPromptPending = true
                        )
                    } else {
                        _appUpdateState.value = AppUpdateUiState.Downloading(
                            release = release,
                            progressPercent = progress.progressPercent,
                            downloadedBytes = progress.downloadedBytes,
                            totalBytes = progress.totalBytes
                        )
                    }
                }
            } catch (e: CancellationException) {
                _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                    release = release,
                    currentVersion = AppUpdateService.currentAppVersionName
                )
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct APK download failed", e)
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = e.localizedMessage ?: "تعذر تنزيل ملف التحديث، حاول مرة أخرى.",
                    release = release
                )
            }
        }
    }

    fun cancelApkDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
    }

    fun markAutoInstallPromptConsumed() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.ReadyToInstall && current.autoPromptPending) {
            _appUpdateState.value = current.copy(autoPromptPending = false)
        }
    }

    private companion object {
        const val TAG = "InventoryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
