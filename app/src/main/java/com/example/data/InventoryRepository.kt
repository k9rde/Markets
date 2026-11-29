package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AuditLog
import com.example.model.DebtRecord
import com.example.model.DebtType
import com.example.model.ExpenseCategory
import com.example.model.ExpenseRecord
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class InventoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : InventoryDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun itemsCollection(uid: String) =
        db.collection("users").document(uid).collection("inventory_items")

    private fun logsCollection(uid: String) =
        db.collection("users").document(uid).collection("audit_logs")

    private fun debtsCollection(uid: String) =
        db.collection("users").document(uid).collection("debts")

    private fun expensesCollection(uid: String) =
        db.collection("users").document(uid).collection("expenses")

    override fun observeInventoryItems(userId: String): Flow<List<InventoryItem>> = flow {
        val path = "users/$userId/inventory_items"
        emitAll(
            itemsCollection(userId)
                .orderBy("expirationDateMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val path = "users/$userId/audit_logs"
        emitAll(
            logsCollection(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addItem(item: InventoryItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items"
        return try {
            val uid = requireUserId()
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

            val itemRef = itemsCollection(uid).document()
            val logRef = logsCollection(uid).document()
            docPath = itemRef.path

            val itemPayload = buildMap<String, Any> {
                put("userId", uid)
                put("name", trimmedName)
                put("barcode", item.barcode.trim().take(64))
                put("category", ProductCategory.fromRaw(item.category).name)
                put("unit", trimmedUnit)
                put("quantity", item.quantity)
                put("minStock", item.minStock)
                put("costPrice", item.costPrice)
                put("sellingPrice", item.sellingPrice)
                put("productionDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(item.productionDateMillis))
                put("expirationDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(item.expirationDateMillis))
                put("batchNumber", item.batchNumber.trim().take(64))
                put("supplierName", item.supplierName.trim().take(100))
                put("notes", item.notes.trim().take(300))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val logPayload = mapOf(
                "userId" to uid,
                "itemId" to itemRef.id,
                "itemName" to trimmedName,
                "barcode" to item.barcode.trim().take(64),
                "actionType" to StockActionType.CREATE.name,
                "previousQty" to 0L,
                "newQty" to item.quantity,
                "difference" to item.quantity,
                "note" to "إضافة صنف جديد للمخزون",
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(itemRef, itemPayload)
                batch.set(logRef, logPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateItemDetails(
        existing: InventoryItem,
        updated: InventoryItem
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items/${existing.id}"
        return try {
            val uid = requireUserId()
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

            val itemRef = itemsCollection(uid).document(existing.id)
            docPath = itemRef.path

            val updatePayload = mapOf<String, Any>(
                "name" to trimmedName,
                "barcode" to updated.barcode.trim().take(64),
                "category" to ProductCategory.fromRaw(updated.category).name,
                "unit" to trimmedUnit,
                "quantity" to updated.quantity,
                "minStock" to updated.minStock,
                "costPrice" to updated.costPrice,
                "sellingPrice" to updated.sellingPrice,
                "productionDateMillis" to ExpiryEvaluator.normalizeToUtcMidnight(updated.productionDateMillis),
                "expirationDateMillis" to ExpiryEvaluator.normalizeToUtcMidnight(updated.expirationDateMillis),
                "batchNumber" to updated.batchNumber.trim().take(64),
                "supplierName" to updated.supplierName.trim().take(100),
                "notes" to updated.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val logRef = logsCollection(uid).document()
            val diff = updated.quantity - existing.quantity
            val logPayload = mapOf(
                "userId" to uid,
                "itemId" to existing.id,
                "itemName" to trimmedName,
                "barcode" to updated.barcode.trim().take(64),
                "actionType" to StockActionType.UPDATE.name,
                "previousQty" to existing.quantity,
                "newQty" to updated.quantity,
                "difference" to diff,
                "note" to "تحديث بيانات الصنف",
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(itemRef, updatePayload)
                batch.set(logRef, logPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adjustStockQuantity(
        item: InventoryItem,
        newQuantity: Long,
        actionType: StockActionType,
        note: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            require(newQuantity in 0L..1_000_000L) { "الكمية غير صالحة" }

            val itemRef = itemsCollection(uid).document(item.id)
            docPath = itemRef.path

            val updatePayload = buildMap<String, Any> {
                put("quantity", newQuantity)
                if (actionType == StockActionType.COUNT) {
                    put("lastCountedAtMillis", System.currentTimeMillis())
                }
                if (actionType == StockActionType.DISPOSE_EXPIRED) {
                    put("notes", note.ifBlank { "تم السحب والإتلاف لانتهاء الصلاحية" }.take(300))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val logRef = logsCollection(uid).document()
            val diff = newQuantity - item.quantity
            val logPayload = mapOf(
                "userId" to uid,
                "itemId" to item.id,
                "itemName" to item.name,
                "barcode" to item.barcode.take(64),
                "actionType" to actionType.name,
                "previousQty" to item.quantity,
                "newQty" to newQuantity,
                "difference" to diff,
                "note" to note.ifBlank { actionType.arabicLabel }.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(itemRef, updatePayload)
                batch.set(logRef, logPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun commitBatchStockCount(
        counts: List<Pair<InventoryItem, Long>>,
        sessionNote: String
    ): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items"
        return try {
            val uid = requireUserId()
            require(counts.isNotEmpty()) { "لا توجد أصناف مجرودة للحفظ" }
            val nowMillis = System.currentTimeMillis()
            val cleanNote = sessionNote.trim().ifBlank { "جلسة جرد فعلي" }.take(300)

            // Firestore batch supports up to 500 writes (2 writes per item => chunk by 200)
            counts.chunked(200).forEach { chunk ->
                db.runBatch { batch ->
                    chunk.forEach { (item, actualQty) ->
                        require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
                        require(actualQty in 0L..1_000_000L) { "الكمية غير صالحة" }
                        val itemRef = itemsCollection(uid).document(item.id)
                        docPath = itemRef.path
                        batch.update(
                            itemRef,
                            mapOf(
                                "quantity" to actualQty,
                                "lastCountedAtMillis" to nowMillis,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        val logRef = logsCollection(uid).document()
                        batch.set(
                            logRef,
                            mapOf(
                                "userId" to uid,
                                "itemId" to item.id,
                                "itemName" to item.name,
                                "barcode" to item.barcode.take(64),
                                "actionType" to StockActionType.COUNT.name,
                                "previousQty" to item.quantity,
                                "newQty" to actualQty,
                                "difference" to (actualQty - item.quantity),
                                "note" to cleanNote,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            }

            Result.success(counts.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteItem(item: InventoryItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            val itemRef = itemsCollection(uid).document(item.id)
            docPath = itemRef.path
            val logRef = logsCollection(uid).document()

            val logPayload = mapOf(
                "userId" to uid,
                "itemId" to item.id,
                "itemName" to item.name,
                "barcode" to item.barcode.take(64),
                "actionType" to StockActionType.DELETE.name,
                "previousQty" to item.quantity,
                "newQty" to 0L,
                "difference" to (-item.quantity),
                "note" to "حذف الصنف من المخزون",
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.delete(itemRef)
                batch.set(logRef, logPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override fun observeDebts(userId: String): Flow<List<DebtRecord>> = flow {
        val path = "users/$userId/debts"
        emitAll(
            debtsCollection(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DebtRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addDebt(debt: DebtRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts"
        return try {
            val uid = requireUserId()
            val trimmedName = debt.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(debt.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(debt.paidAmount >= 0.0 && debt.paidAmount <= debt.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }
            require(debt.dueDateMillis >= 0L) { "تاريخ الاستحقاق غير صالح" }

            val debtRef = debtsCollection(uid).document()
            docPath = debtRef.path

            val payload = mapOf(
                "userId" to uid,
                "personName" to trimmedName,
                "phoneNumber" to debt.phoneNumber.trim().take(30),
                "debtType" to DebtType.fromRaw(debt.debtType).name,
                "totalAmount" to debt.totalAmount,
                "paidAmount" to debt.paidAmount,
                "dueDateMillis" to if (debt.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(debt.dueDateMillis) else 0L,
                "notes" to debt.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            debtRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateDebt(existing: DebtRecord, updated: DebtRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts/${existing.id}"
        return try {
            val uid = requireUserId()
            require(existing.id.isNotBlank()) { "معرف الدين غير صالح" }
            val trimmedName = updated.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(updated.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(updated.paidAmount >= 0.0 && updated.paidAmount <= updated.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }
            require(updated.dueDateMillis >= 0L) { "تاريخ الاستحقاق غير صالح" }

            val debtRef = debtsCollection(uid).document(existing.id)
            docPath = debtRef.path

            val payload = mapOf<String, Any>(
                "personName" to trimmedName,
                "phoneNumber" to updated.phoneNumber.trim().take(30),
                "debtType" to DebtType.fromRaw(updated.debtType).name,
                "totalAmount" to updated.totalAmount,
                "paidAmount" to updated.paidAmount,
                "dueDateMillis" to if (updated.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(updated.dueDateMillis) else 0L,
                "notes" to updated.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            debtRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordDebtPayment(debt: DebtRecord, newPaidAmount: Double): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts/${debt.id}"
        return try {
            val uid = requireUserId()
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            val clampedPaid = newPaidAmount.coerceIn(0.0, debt.totalAmount)

            val debtRef = debtsCollection(uid).document(debt.id)
            docPath = debtRef.path

            debtRef.update(
                mapOf(
                    "paidAmount" to clampedPaid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDebt(debt: DebtRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts/${debt.id}"
        return try {
            val uid = requireUserId()
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            val debtRef = debtsCollection(uid).document(debt.id)
            docPath = debtRef.path
            debtRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override fun observeExpenses(userId: String): Flow<List<ExpenseRecord>> = flow {
        val path = "users/$userId/expenses"
        emitAll(
            expensesCollection(userId)
                .orderBy("expenseDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExpenseRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addExpense(expense: ExpenseRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val trimmedTitle = expense.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(expense.amount > 0.0 && expense.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(expense.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val expRef = expensesCollection(uid).document()
            docPath = expRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "category" to ExpenseCategory.fromRaw(expense.category).name,
                "amount" to expense.amount,
                "expenseDateMillis" to ExpiryEvaluator.normalizeToUtcMidnight(expense.expenseDateMillis),
                "notes" to expense.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            expRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateExpense(existing: ExpenseRecord, updated: ExpenseRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/${existing.id}"
        return try {
            val uid = requireUserId()
            require(existing.id.isNotBlank()) { "معرف المصروف غير صالح" }
            val trimmedTitle = updated.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(updated.amount > 0.0 && updated.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(updated.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val expRef = expensesCollection(uid).document(existing.id)
            docPath = expRef.path

            val payload = mapOf<String, Any>(
                "title" to trimmedTitle,
                "category" to ExpenseCategory.fromRaw(updated.category).name,
                "amount" to updated.amount,
                "expenseDateMillis" to ExpiryEvaluator.normalizeToUtcMidnight(updated.expenseDateMillis),
                "notes" to updated.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            expRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(expense: ExpenseRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/${expense.id}"
        return try {
            val uid = requireUserId()
            require(expense.id.isNotBlank()) { "معرف المصروف غير صالح" }
            val expRef = expensesCollection(uid).document(expense.id)
            docPath = expRef.path
            expRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun hashInvite(code: String, pin: String): String {
        val input = "${code.trim().uppercase()}::${pin.trim()}"
        val bytes = java.security.MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override suspend fun createStoreInvite(
        role: String,
        pin: String,
        storeName: String,
        currencySymbol: String
    ): Result<Pair<String, String>> {
        var docPath = "stores"
        return try {
            val uid = requireUserId()
            require(pin.length == 4 && pin.all { it.isDigit() }) { "رمز الأمان PIN يجب أن يكون 4 أرقام" }
            val code = buildString {
                append("ASW-")
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                repeat(8) { append(chars.random()) }
            }
            val inviteKey = hashInvite(code, pin)
            val codeHint = "ASW-••••-••••-${code.takeLast(4)}"

            val storeRef = db.collection("stores").document(uid)
            val inviteRef = db.collection("store_invites").document(inviteKey)
            docPath = inviteRef.path

            val storeSnap = storeRef.get().await()
            val storePayload = if (!storeSnap.exists()) {
                mapOf(
                    "ownerUid" to uid,
                    "storeName" to storeName,
                    "currencySymbol" to currencySymbol,
                    "memberUids" to listOf(uid),
                    "editorUids" to listOf(uid),
                    "memberRoles" to mapOf(uid to "OWNER"),
                    "memberNames" to mapOf(uid to "المالك"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            val invitePayload = mapOf(
                "storeId" to uid,
                "ownerUid" to uid,
                "storeName" to storeName,
                "role" to role,
                "codeHint" to codeHint,
                "active" to true,
                "singleUse" to true,
                "usedByUid" to "",
                "expiresAtMillis" to (System.currentTimeMillis() + 24 * 60 * 60 * 1000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                if (!storeSnap.exists()) {
                    batch.set(storeRef, storePayload)
                }
                batch.set(inviteRef, invitePayload)
                batch.update(storeRef, "lastInviteKey", inviteKey, "updatedAt", FieldValue.serverTimestamp())
            }.await()

            Result.success(code to pin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun joinStoreWithInvite(
        code: String,
        pin: String,
        partnerDisplayName: String
    ): Result<Unit> {
        var docPath = "stores"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase()
            val cleanPin = pin.trim()
            require(cleanCode.length >= 6) { "كود الدعوة غير صالح" }
            require(cleanPin.length == 4) { "رمز الأمان PIN مكون من 4 أرقام" }

            val inviteKey = hashInvite(cleanCode, cleanPin)
            val inviteRef = db.collection("store_invites").document(inviteKey)
            docPath = inviteRef.path
            val inviteSnap = inviteRef.get().await()
            require(inviteSnap.exists()) { "كود الدعوة أو رمز الأمان غير صحيح، أو انتهت صلاحيته" }

            val storeId = inviteSnap.getString("storeId") ?: throw IllegalStateException("معرف المتجر غير صالح")
            val role = inviteSnap.getString("role") ?: "EDITOR"
            val active = inviteSnap.getBoolean("active") ?: false
            require(active) { "هذه الدعوة مستخدمة مسبقاً أو غير صالحة" }

            val storeRef = db.collection("stores").document(storeId)
            val storeSnap = storeRef.get().await()
            require(storeSnap.exists()) { "بيانات المتجر المطلوبة غير موجودة" }

            val memberUids = (storeSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            val editorUids = (storeSnap.get("editorUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            val memberRoles = (storeSnap.get("memberRoles") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()
            val memberNames = (storeSnap.get("memberNames") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()

            if (!memberUids.contains(uid)) memberUids.add(uid)
            if (role == "EDITOR" && !editorUids.contains(uid)) editorUids.add(uid)
            memberRoles[uid] = role
            memberNames[uid] = partnerDisplayName.ifBlank { "شريك" }

            val userMembershipRef = db.collection("users").document(uid)

            db.runBatch { batch ->
                batch.update(
                    storeRef,
                    mapOf(
                        "memberUids" to memberUids,
                        "editorUids" to editorUids,
                        "memberRoles" to memberRoles,
                        "memberNames" to memberNames,
                        "lastInviteKey" to inviteKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    inviteRef,
                    mapOf(
                        "active" to false,
                        "usedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userMembershipRef,
                    mapOf(
                        "userId" to uid,
                        "activeStoreId" to storeId,
                        "role" to role,
                        "displayName" to partnerDisplayName.ifBlank { "شريك" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
