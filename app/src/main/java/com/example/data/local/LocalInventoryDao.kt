package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalInventoryDao {
    @Query("SELECT * FROM guest_inventory_items ORDER BY expirationDateMillis ASC")
    fun observeItems(): Flow<List<LocalInventoryItemEntity>>

    @Query("SELECT * FROM guest_audit_logs ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeLogs(): Flow<List<LocalAuditLogEntity>>

    @Query("SELECT * FROM guest_inventory_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): LocalInventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: LocalInventoryItemEntity)

    @Update
    suspend fun updateItem(item: LocalInventoryItemEntity)

    @Query("DELETE FROM guest_inventory_items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: LocalAuditLogEntity)

    @Query("SELECT * FROM guest_debts ORDER BY updatedAtMillis DESC")
    fun observeDebts(): Flow<List<LocalDebtEntity>>

    @Query("SELECT * FROM guest_debts WHERE id = :id LIMIT 1")
    suspend fun getDebtById(id: String): LocalDebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: LocalDebtEntity)

    @Update
    suspend fun updateDebt(debt: LocalDebtEntity)

    @Query("DELETE FROM guest_debts WHERE id = :id")
    suspend fun deleteDebtById(id: String)

    @Query("SELECT * FROM guest_expenses ORDER BY expenseDateMillis DESC, updatedAtMillis DESC")
    fun observeExpenses(): Flow<List<LocalExpenseEntity>>

    @Query("SELECT * FROM guest_expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): LocalExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: LocalExpenseEntity)

    @Update
    suspend fun updateExpense(expense: LocalExpenseEntity)

    @Query("DELETE FROM guest_expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)
}
