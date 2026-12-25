package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveStoreSession
import com.example.data.AppLockScope
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AppUpdateController
import com.example.data.AppUpdateRelease
import com.example.data.AppUpdateUiState
import com.example.data.BarcodeProductLookupService
import com.example.data.InventoryDataSource
import com.example.data.IraqiFxService
import com.example.data.OnlineBarcodeProduct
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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
    private val barcodeLookupService: BarcodeProductLookupService = BarcodeProductLookupService()
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings()
        )

    val activeStoreSession: StateFlow<ActiveStoreSession> =
        repository.observeActiveStoreSession(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ActiveStoreSession(activeStoreId = currentUserId, role = "OWNER")
            )

    private val activeStoreIdFlow = activeStoreSession
        .map { it.activeStoreId.ifBlank { currentUserId } }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val itemsState: StateFlow<UiState<List<InventoryItem>>> =
        activeStoreIdFlow
            .flatMapLatest { storeId -> repository.observeInventoryItems(storeId) }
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        activeStoreIdFlow
            .flatMapLatest { storeId -> repository.observeAuditLogs(storeId) }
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val debtsState: StateFlow<UiState<List<DebtRecord>>> =
        activeStoreIdFlow
            .flatMapLatest { storeId -> repository.observeDebts(storeId) }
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> =
        activeStoreIdFlow
            .flatMapLatest { storeId -> repository.observeExpenses(storeId) }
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

    val appUpdateState: StateFlow<AppUpdateUiState> = AppUpdateController.appUpdateState

    val showUpdateDialog: StateFlow<Boolean> = AppUpdateController.showUpdateDialog

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var lastAutoSyncMillis: Long = 0L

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

    suspend fun lookupBarcodeOnline(barcode: String): Result<OnlineBarcodeProduct?> =
        barcodeLookupService.lookupBarcode(barcode)

    fun updateStocktakeDraft(itemId: String, actualQty: Long) {
        val clamped = actualQty.coerceIn(0L, 1_000_000L)
        _stocktakeDrafts.value = _stocktakeDrafts.value.toMutableMap().apply {
            put(itemId, clamped)
        }
    }

    fun clearStocktakeDraft(itemId: String) {
        if (_stocktakeDrafts.value.containsKey(itemId)) {
            _stocktakeDrafts.value = _stocktakeDrafts.value - itemId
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

    private suspend fun ensureCanEdit(): Boolean {
        if (activeStoreSession.value.canEdit) return true
        _messages.send("حسابك بصلاحية «شريك مشاهد» للقراءة فقط")
        return false
    }

    fun saveProduct(existing: InventoryItem?, draft: InventoryItem, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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

    fun moveProductsToCategory(
        items: List<InventoryItem>,
        targetCategory: ProductCategory,
        onSuccess: () -> Unit = {}
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            if (!ensureCanEdit()) return@launch
            _isMutating.value = true
            try {
                val result = repository.bulkMoveItemsToCategory(items, targetCategory)
                result.onSuccess { movedCount ->
                    if (movedCount == 0) {
                        _messages.send("الأصناف المحددة موجودة بالفعل في قسم ${targetCategory.arabicLabel}")
                    } else {
                        _messages.send("تم نقل $movedCount صنف/دفعة إلى قسم ${targetCategory.arabicLabel} بنجاح")
                    }
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر نقل الأصناف المحددة")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteProducts(
        items: List<InventoryItem>,
        onSuccess: () -> Unit = {}
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            if (!ensureCanEdit()) return@launch
            _isMutating.value = true
            try {
                val result = repository.bulkDeleteItems(items)
                result.onSuccess { deletedCount ->
                    val removedIds = items.mapTo(mutableSetOf()) { it.id }
                    _stocktakeDrafts.value = _stocktakeDrafts.value.filterKeys { it !in removedIds }
                    _messages.send("تم حذف $deletedCount صنف/دفعة من المخزون بنجاح")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر حذف الأصناف المحددة")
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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
            if (!ensureCanEdit()) return@launch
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

    fun createStoreInvite(
        role: String,
        pin: String,
        storeName: String,
        currencySymbol: String,
        onResult: (Pair<String, String>?) -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.createStoreInvite(role, pin, storeName, currencySymbol)
                result.onSuccess { pair ->
                    _messages.send("تم إنشاء كود دعوة الشريك بنجاح")
                    onResult(pair)
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر إنشاء دعوة الشريك")
                    onResult(null)
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun joinStoreWithInvite(code: String, pin: String, partnerName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.joinStoreWithInvite(code, pin, partnerName)
                result.onSuccess {
                    _stocktakeDrafts.value = emptyMap()
                    _messages.send("تم الانضمام للمتجر المشترك بنجاح ✓")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "كود الدعوة أو رمز الأمان غير صحيح")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun leaveSharedStore(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.leaveSharedStore()
                result.onSuccess {
                    _stocktakeDrafts.value = emptyMap()
                    _messages.send("تمت مغادرة المتجر المشترك والعودة لمتجرك")
                    onSuccess()
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر مغادرة المتجر المشترك")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun removeStorePartner(partnerUid: String) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = repository.removeStorePartner(partnerUid)
                result.onSuccess {
                    _messages.send("تمت إزالة الشريك من المتجر المشترك")
                }.onFailure { err ->
                    _messages.send(err.localizedMessage ?: "تعذر إزالة الشريك")
                }
            } finally {
                _isMutating.value = false
            }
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

    fun updateAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAutoCheckUpdates(enabled)
        }
    }

    fun updateGlassOpacity(opacity: Float) {
        viewModelScope.launch {
            settingsRepository.updateGlassOpacity(opacity)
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
            if (!ensureCanEdit()) return@launch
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
        AppUpdateController.checkForAppUpdate(silent = silent)
    }

    fun openWhatsNewDialog() {
        AppUpdateController.openUpdateOrWhatsNewDialog()
    }

    fun dismissUpdateDialog() {
        AppUpdateController.dismissUpdateDialog()
    }

    fun startDirectApkDownload(context: Context, release: AppUpdateRelease) {
        AppUpdateController.startDirectApkDownload(context, release)
    }

    fun cancelApkDownload() {
        AppUpdateController.cancelApkDownload()
    }

    fun markAutoInstallPromptConsumed() {
        AppUpdateController.markAutoInstallPromptConsumed()
    }

    private companion object {
        const val TAG = "InventoryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
