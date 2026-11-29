package com.example.data

import com.example.model.AuditLog
import com.example.model.DebtRecord
import com.example.model.ExpenseRecord
import com.example.model.InventoryItem
import com.example.model.StockActionType
import kotlinx.coroutines.flow.Flow

interface InventoryDataSource {
    fun observeInventoryItems(userId: String): Flow<List<InventoryItem>>
    fun observeAuditLogs(userId: String): Flow<List<AuditLog>>
    fun observeDebts(userId: String): Flow<List<DebtRecord>>
    fun observeExpenses(userId: String): Flow<List<ExpenseRecord>>

    suspend fun addItem(item: InventoryItem): Result<Unit>
    suspend fun updateItemDetails(existing: InventoryItem, updated: InventoryItem): Result<Unit>
    suspend fun adjustStockQuantity(
        item: InventoryItem,
        newQuantity: Long,
        actionType: StockActionType,
        note: String = ""
    ): Result<Unit>
    suspend fun commitBatchStockCount(
        counts: List<Pair<InventoryItem, Long>>,
        sessionNote: String
    ): Result<Int>
    suspend fun deleteItem(item: InventoryItem): Result<Unit>

    suspend fun addDebt(debt: DebtRecord): Result<Unit>
    suspend fun updateDebt(existing: DebtRecord, updated: DebtRecord): Result<Unit>
    suspend fun recordDebtPayment(debt: DebtRecord, newPaidAmount: Double): Result<Unit>
    suspend fun deleteDebt(debt: DebtRecord): Result<Unit>

    suspend fun addExpense(expense: ExpenseRecord): Result<Unit>
    suspend fun updateExpense(existing: ExpenseRecord, updated: ExpenseRecord): Result<Unit>
    suspend fun deleteExpense(expense: ExpenseRecord): Result<Unit>

    suspend fun createStoreInvite(role: String, pin: String, storeName: String, currencySymbol: String): Result<Pair<String, String>>
    suspend fun joinStoreWithInvite(code: String, pin: String, partnerDisplayName: String): Result<Unit>
}
