package com.example.data.local

import androidx.room.withTransaction
import com.example.data.ActiveStoreSession
import com.example.data.InventoryDataSource
import com.example.model.AuditLog
import com.example.model.DebtRecord
import com.example.model.DebtType
import com.example.model.ExpenseCategory
import com.example.model.ExpenseRecord
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalInventoryRepository(
    private val database: GuestInventoryDatabase
) : InventoryDataSource {

    private val dao = database.localInventoryDao()

    override fun observeActiveStoreSession(userId: String): Flow<ActiveStoreSession> =
        flowOf(ActiveStoreSession(activeStoreId = userId, role = "OWNER"))

    override fun observeInventoryItems(userId: String): Flow<List<InventoryItem>> =
        dao.observeItems().map { list -> list.map { it.toDomain() } }

    override fun observeAuditLogs(userId: String): Flow<List<AuditLog>> =
        dao.observeLogs().map { list -> list.map { it.toDomain() } }

    override suspend fun addItem(item: InventoryItem): Result<Unit> {
        return try {
            val trimmedName = item.name.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم المنتج مطلوب (حتى ١٢٠ حرفاً)" }
            val trimmedUnit = item.unit.trim()
            require(trimmedUnit.isNotEmpty() && trimmedUnit.length <= 30) { "الوحدة مطلوبة" }
            require(item.quantity in 0L..1_000_000L) { "الكمية غير صالحة" }
            require(item.minStock in 0L..1_000_000L) { "الحد الأدنى غير صالح" }
            require(item.costPrice in 0.0..10_000_000.0) { "سعر التكلفة غير صالح" }
            require(item.sellingPrice in 0.0..10_000_000.0) { "سعر البيع غير صالح" }
            require(item.productionDateMillis > 0L) { "تاريخ الإنتاج مطلوب" }
            require(item.expirationDateMillis >= item.productionDateMillis) {
                "تاريخ الانتهاء يجب أن يكون بعد أو يساوي تاريخ الإنتاج"
            }

            val now = System.currentTimeMillis()
            val itemId = UUID.randomUUID().toString()
            val entity = LocalInventoryItemEntity(
                id = itemId,
                name = trimmedName,
                barcode = item.barcode.trim().take(64),
                category = ProductCategory.fromRaw(item.category).name,
                unit = trimmedUnit,
                quantity = item.quantity,
                minStock = item.minStock,
                costPrice = item.costPrice,
                sellingPrice = item.sellingPrice,
                productionDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(item.productionDateMillis),
                expirationDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(item.expirationDateMillis),
                batchNumber = item.batchNumber.trim().take(64),
                supplierName = item.supplierName.trim().take(100),
                notes = item.notes.trim().take(300),
                lastCountedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now
            )

            val log = LocalAuditLogEntity(
                id = UUID.randomUUID().toString(),
                itemId = itemId,
                itemName = trimmedName,
                barcode = entity.barcode,
                actionType = StockActionType.CREATE.name,
                previousQty = 0L,
                newQty = item.quantity,
                difference = item.quantity,
                note = "إضافة صنف جديد للمخزون (محلي)",
                createdAtMillis = now
            )

            database.withTransaction {
                dao.insertItem(entity)
                dao.insertLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateItemDetails(
        existing: InventoryItem,
        updated: InventoryItem
    ): Result<Unit> {
        return try {
            require(existing.id.isNotBlank()) { "معرف الصنف غير صالح" }
            val trimmedName = updated.name.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم المنتج مطلوب (حتى ١٢٠ حرفاً)" }
            val trimmedUnit = updated.unit.trim()
            require(trimmedUnit.isNotEmpty() && trimmedUnit.length <= 30) { "الوحدة مطلوبة" }
            require(updated.quantity in 0L..1_000_000L) { "الكمية غير صالحة" }
            require(updated.minStock in 0L..1_000_000L) { "الحد الأدنى غير صالح" }
            require(updated.costPrice in 0.0..10_000_000.0) { "سعر التكلفة غير صالح" }
            require(updated.sellingPrice in 0.0..10_000_000.0) { "سعر البيع غير صالح" }
            require(updated.productionDateMillis > 0L) { "تاريخ الإنتاج مطلوب" }
            require(updated.expirationDateMillis >= updated.productionDateMillis) {
                "تاريخ الانتهاء يجب أن يكون بعد أو يساوي تاريخ الإنتاج"
            }

            val now = System.currentTimeMillis()
            val stored = dao.getItemById(existing.id)
            val createdAtMillis = stored?.createdAtMillis ?: existing.createdAt?.toDate()?.time ?: now

            val entity = LocalInventoryItemEntity(
                id = existing.id,
                name = trimmedName,
                barcode = updated.barcode.trim().take(64),
                category = ProductCategory.fromRaw(updated.category).name,
                unit = trimmedUnit,
                quantity = updated.quantity,
                minStock = updated.minStock,
                costPrice = updated.costPrice,
                sellingPrice = updated.sellingPrice,
                productionDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(updated.productionDateMillis),
                expirationDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(updated.expirationDateMillis),
                batchNumber = updated.batchNumber.trim().take(64),
                supplierName = updated.supplierName.trim().take(100),
                notes = updated.notes.trim().take(300),
                lastCountedAtMillis = stored?.lastCountedAtMillis ?: existing.lastCountedAtMillis,
                createdAtMillis = createdAtMillis,
                updatedAtMillis = now
            )

            val log = LocalAuditLogEntity(
                id = UUID.randomUUID().toString(),
                itemId = existing.id,
                itemName = trimmedName,
                barcode = entity.barcode,
                actionType = StockActionType.UPDATE.name,
                previousQty = existing.quantity,
                newQty = updated.quantity,
                difference = updated.quantity - existing.quantity,
                note = "تحديث بيانات الصنف",
                createdAtMillis = now
            )

            database.withTransaction {
                dao.updateItem(entity)
                dao.insertLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun adjustStockQuantity(
        item: InventoryItem,
        newQuantity: Long,
        actionType: StockActionType,
        note: String
    ): Result<Unit> {
        return try {
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            require(newQuantity in 0L..1_000_000L) { "الكمية غير صالحة" }

            val now = System.currentTimeMillis()
            val stored = dao.getItemById(item.id)
                ?: throw IllegalStateException("الصنف غير موجود")

            val updatedEntity = stored.copy(
                quantity = newQuantity,
                lastCountedAtMillis = if (actionType == StockActionType.COUNT) now else stored.lastCountedAtMillis,
                notes = if (actionType == StockActionType.DISPOSE_EXPIRED) {
                    note.ifBlank { "تم السحب والإتلاف لانتهاء الصلاحية" }.take(300)
                } else {
                    stored.notes
                },
                updatedAtMillis = now
            )

            val log = LocalAuditLogEntity(
                id = UUID.randomUUID().toString(),
                itemId = item.id,
                itemName = stored.name,
                barcode = stored.barcode.take(64),
                actionType = actionType.name,
                previousQty = stored.quantity,
                newQty = newQuantity,
                difference = newQuantity - stored.quantity,
                note = note.ifBlank { actionType.arabicLabel }.take(300),
                createdAtMillis = now
            )

            database.withTransaction {
                dao.updateItem(updatedEntity)
                dao.insertLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun commitBatchStockCount(
        counts: List<Pair<InventoryItem, Long>>,
        sessionNote: String
    ): Result<Int> {
        return try {
            require(counts.isNotEmpty()) { "لا توجد أصناف مجرودة للحفظ" }
            val now = System.currentTimeMillis()
            val cleanNote = sessionNote.trim().ifBlank { "جلسة جرد فعلي" }.take(300)

            database.withTransaction {
                counts.forEach { (item, actualQty) ->
                    require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
                    require(actualQty in 0L..1_000_000L) { "الكمية غير صالحة" }
                    val stored = dao.getItemById(item.id) ?: return@forEach
                    dao.updateItem(
                        stored.copy(
                            quantity = actualQty,
                            lastCountedAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    dao.insertLog(
                        LocalAuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            itemId = item.id,
                            itemName = stored.name,
                            barcode = stored.barcode.take(64),
                            actionType = StockActionType.COUNT.name,
                            previousQty = stored.quantity,
                            newQty = actualQty,
                            difference = actualQty - stored.quantity,
                            note = cleanNote,
                            createdAtMillis = now
                        )
                    )
                }
            }
            Result.success(counts.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteItem(item: InventoryItem): Result<Unit> {
        return try {
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            val now = System.currentTimeMillis()
            val log = LocalAuditLogEntity(
                id = UUID.randomUUID().toString(),
                itemId = item.id,
                itemName = item.name,
                barcode = item.barcode.take(64),
                actionType = StockActionType.DELETE.name,
                previousQty = item.quantity,
                newQty = 0L,
                difference = -item.quantity,
                note = "حذف الصنف من المخزون",
                createdAtMillis = now
            )
            database.withTransaction {
                dao.deleteItemById(item.id)
                dao.insertLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun bulkMoveItemsToCategory(
        items: List<InventoryItem>,
        targetCategory: ProductCategory
    ): Result<Int> {
        return try {
            val candidates = items
                .filter { it.id.isNotBlank() && it.categoryEnum() != targetCategory }
                .distinctBy { it.id }
            if (candidates.isEmpty()) return Result.success(0)

            val now = System.currentTimeMillis()
            var movedCount = 0
            database.withTransaction {
                candidates.forEach { item ->
                    val stored = dao.getItemById(item.id) ?: return@forEach
                    if (stored.category == targetCategory.name) return@forEach
                    dao.updateItem(
                        stored.copy(
                            category = targetCategory.name,
                            updatedAtMillis = now
                        )
                    )
                    dao.insertLog(
                        LocalAuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            itemId = stored.id,
                            itemName = stored.name,
                            barcode = stored.barcode.take(64),
                            actionType = StockActionType.UPDATE.name,
                            previousQty = stored.quantity,
                            newQty = stored.quantity,
                            difference = 0L,
                            note = "نقل جماعي إلى قسم ${targetCategory.arabicLabel}",
                            createdAtMillis = now
                        )
                    )
                    movedCount++
                }
            }
            Result.success(movedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun bulkDeleteItems(items: List<InventoryItem>): Result<Int> {
        return try {
            val candidates = items
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
            if (candidates.isEmpty()) return Result.success(0)

            val now = System.currentTimeMillis()
            var deletedCount = 0
            database.withTransaction {
                candidates.forEach { item ->
                    val stored = dao.getItemById(item.id) ?: return@forEach
                    dao.deleteItemById(stored.id)
                    dao.insertLog(
                        LocalAuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            itemId = stored.id,
                            itemName = stored.name,
                            barcode = stored.barcode.take(64),
                            actionType = StockActionType.DELETE.name,
                            previousQty = stored.quantity,
                            newQty = 0L,
                            difference = -stored.quantity,
                            note = "حذف جماعي من المخزون",
                            createdAtMillis = now
                        )
                    )
                    deletedCount++
                }
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeDebts(userId: String): Flow<List<DebtRecord>> =
        dao.observeDebts().map { list -> list.map { it.toDomain() } }

    override suspend fun addDebt(debt: DebtRecord): Result<Unit> {
        return try {
            val trimmedName = debt.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(debt.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(debt.paidAmount >= 0.0 && debt.paidAmount <= debt.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }
            require(debt.dueDateMillis >= 0L) { "تاريخ الاستحقاق غير صالح" }

            val now = System.currentTimeMillis()
            val entity = LocalDebtEntity(
                id = UUID.randomUUID().toString(),
                personName = trimmedName,
                phoneNumber = debt.phoneNumber.trim().take(30),
                debtType = DebtType.fromRaw(debt.debtType).name,
                totalAmount = debt.totalAmount,
                paidAmount = debt.paidAmount,
                dueDateMillis = if (debt.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(debt.dueDateMillis) else 0L,
                notes = debt.notes.trim().take(300),
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.insertDebt(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateDebt(existing: DebtRecord, updated: DebtRecord): Result<Unit> {
        return try {
            require(existing.id.isNotBlank()) { "معرف الدين غير صالح" }
            val trimmedName = updated.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(updated.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(updated.paidAmount >= 0.0 && updated.paidAmount <= updated.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }

            val now = System.currentTimeMillis()
            val stored = dao.getDebtById(existing.id)
            val createdAtMillis = stored?.createdAtMillis ?: existing.createdAt?.toDate()?.time ?: now

            val entity = LocalDebtEntity(
                id = existing.id,
                personName = trimmedName,
                phoneNumber = updated.phoneNumber.trim().take(30),
                debtType = DebtType.fromRaw(updated.debtType).name,
                totalAmount = updated.totalAmount,
                paidAmount = updated.paidAmount,
                dueDateMillis = if (updated.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(updated.dueDateMillis) else 0L,
                notes = updated.notes.trim().take(300),
                createdAtMillis = createdAtMillis,
                updatedAtMillis = now
            )
            dao.updateDebt(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordDebtPayment(debt: DebtRecord, newPaidAmount: Double): Result<Unit> {
        return try {
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            val stored = dao.getDebtById(debt.id) ?: throw IllegalStateException("السجل غير موجود")
            val clampedPaid = newPaidAmount.coerceIn(0.0, stored.totalAmount)
            dao.updateDebt(
                stored.copy(
                    paidAmount = clampedPaid,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDebt(debt: DebtRecord): Result<Unit> {
        return try {
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            dao.deleteDebtById(debt.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeExpenses(userId: String): Flow<List<ExpenseRecord>> =
        dao.observeExpenses().map { list -> list.map { it.toDomain() } }

    override suspend fun addExpense(expense: ExpenseRecord): Result<Unit> {
        return try {
            val trimmedTitle = expense.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(expense.amount > 0.0 && expense.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(expense.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val now = System.currentTimeMillis()
            val entity = LocalExpenseEntity(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                category = ExpenseCategory.fromRaw(expense.category).name,
                amount = expense.amount,
                expenseDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(expense.expenseDateMillis),
                notes = expense.notes.trim().take(300),
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.insertExpense(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateExpense(existing: ExpenseRecord, updated: ExpenseRecord): Result<Unit> {
        return try {
            require(existing.id.isNotBlank()) { "معرف المصروف غير صالح" }
            val trimmedTitle = updated.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(updated.amount > 0.0 && updated.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(updated.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val now = System.currentTimeMillis()
            val stored = dao.getExpenseById(existing.id)
            val createdAtMillis = stored?.createdAtMillis ?: existing.createdAt?.toDate()?.time ?: now

            val entity = LocalExpenseEntity(
                id = existing.id,
                title = trimmedTitle,
                category = ExpenseCategory.fromRaw(updated.category).name,
                amount = updated.amount,
                expenseDateMillis = ExpiryEvaluator.normalizeToUtcMidnight(updated.expenseDateMillis),
                notes = updated.notes.trim().take(300),
                createdAtMillis = createdAtMillis,
                updatedAtMillis = now
            )
            dao.updateExpense(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(expense: ExpenseRecord): Result<Unit> {
        return try {
            require(expense.id.isNotBlank()) { "معرف المصروف غير صالح" }
            dao.deleteExpenseById(expense.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createStoreInvite(
        role: String,
        pin: String,
        storeName: String,
        currencySymbol: String
    ): Result<Pair<String, String>> {
        return Result.failure(IllegalStateException("ميزة مزامنة الشركاء تتطلب تسجيل الدخول بحساب Google"))
    }

    override suspend fun joinStoreWithInvite(
        code: String,
        pin: String,
        partnerDisplayName: String
    ): Result<Unit> {
        return Result.failure(IllegalStateException("ميزة مزامنة الشركاء تتطلب تسجيل الدخول بحساب Google"))
    }

    override suspend fun leaveSharedStore(): Result<Unit> {
        return Result.failure(IllegalStateException("ميزة مزامنة الشركاء تتطلب تسجيل الدخول بحساب Google"))
    }

    override suspend fun removeStorePartner(partnerUid: String): Result<Unit> {
        return Result.failure(IllegalStateException("ميزة مزامنة الشركاء تتطلب تسجيل الدخول بحساب Google"))
    }
}
