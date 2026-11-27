package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AuditLog
import com.example.model.DebtRecord
import com.example.model.ExpenseRecord
import com.example.model.InventoryItem
import com.google.firebase.Timestamp
import java.util.Date

@Entity(tableName = "guest_inventory_items")
data class LocalInventoryItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val barcode: String,
    val category: String,
    val unit: String,
    val quantity: Long,
    val minStock: Long,
    val costPrice: Double,
    val sellingPrice: Double,
    val productionDateMillis: Long,
    val expirationDateMillis: Long,
    val batchNumber: String,
    val supplierName: String,
    val notes: String,
    val lastCountedAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): InventoryItem = InventoryItem(
        id = id,
        userId = GUEST_USER_ID,
        name = name,
        barcode = barcode,
        category = category,
        unit = unit,
        quantity = quantity,
        minStock = minStock,
        costPrice = costPrice,
        sellingPrice = sellingPrice,
        productionDateMillis = productionDateMillis,
        expirationDateMillis = expirationDateMillis,
        batchNumber = batchNumber,
        supplierName = supplierName,
        notes = notes,
        lastCountedAtMillis = lastCountedAtMillis,
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )
}

@Entity(tableName = "guest_audit_logs")
data class LocalAuditLogEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val itemName: String,
    val barcode: String,
    val actionType: String,
    val previousQty: Long,
    val newQty: Long,
    val difference: Long,
    val note: String,
    val createdAtMillis: Long
) {
    fun toDomain(): AuditLog = AuditLog(
        id = id,
        userId = GUEST_USER_ID,
        itemId = itemId,
        itemName = itemName,
        barcode = barcode,
        actionType = actionType,
        previousQty = previousQty,
        newQty = newQty,
        difference = difference,
        note = note,
        createdAt = Timestamp(Date(createdAtMillis))
    )
}

@Entity(tableName = "guest_debts")
data class LocalDebtEntity(
    @PrimaryKey val id: String,
    val personName: String,
    val phoneNumber: String,
    val debtType: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueDateMillis: Long,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): DebtRecord = DebtRecord(
        id = id,
        userId = GUEST_USER_ID,
        personName = personName,
        phoneNumber = phoneNumber,
        debtType = debtType,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        dueDateMillis = dueDateMillis,
        notes = notes,
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )
}

@Entity(tableName = "guest_expenses")
data class LocalExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val expenseDateMillis: Long,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): ExpenseRecord = ExpenseRecord(
        id = id,
        userId = GUEST_USER_ID,
        title = title,
        category = category,
        amount = amount,
        expenseDateMillis = expenseDateMillis,
        notes = notes,
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )
}

const val GUEST_USER_ID = "local_guest"
