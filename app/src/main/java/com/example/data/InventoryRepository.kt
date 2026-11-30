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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : InventoryDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    @Volatile
    private var cachedActiveStore: Pair<String, String>? = null

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun actorDisplayName(): String {
        return (auth.currentUser?.displayName ?: auth.currentUser?.email ?: "")
            .trim()
            .take(100)
    }

    private suspend fun resolveActiveStoreId(uid: String): String {
        val cached = cachedActiveStore
        if (cached != null && cached.first == uid && cached.second.isNotBlank()) {
            return cached.second
        }
        val resolved = runCatching {
            val snap = db.collection("users").document(uid).get().await()
            snap.getString("activeStoreId")?.takeIf { it.isNotBlank() } ?: uid
        }.getOrDefault(uid)
        cachedActiveStore = uid to resolved
        return resolved
    }

    override fun observeActiveStoreSession(userId: String): Flow<ActiveStoreSession> {
        if (userId.isBlank()) {
            return flowOf(ActiveStoreSession(activeStoreId = userId, role = "OWNER"))
        }
        return db.collection("users").document(userId)
            .snapshots()
            .flatMapLatest { userSnap ->
                val activeStoreId = userSnap.getString("activeStoreId")
                    ?.takeIf { it.isNotBlank() } ?: userId
                val userRole = userSnap.getString("role")
                    ?.takeIf { it.isNotBlank() } ?: "OWNER"
                cachedActiveStore = userId to activeStoreId

                db.collection("stores").document(activeStoreId)
                    .snapshots()
                    .map { storeSnap ->
                        if (!storeSnap.exists()) {
                            ActiveStoreSession(
                                activeStoreId = userId,
                                role = "OWNER"
                            )
                        } else {
                            val memberNames = (storeSnap.get("memberNames") as? Map<*, *>)
                                ?.entries
                                ?.associate { it.key.toString() to it.value.toString() }
                                ?: emptyMap()
                            val memberRoles = (storeSnap.get("memberRoles") as? Map<*, *>)
                                ?.entries
                                ?.associate { it.key.toString() to it.value.toString() }
                                ?: emptyMap()
                            val storeName = storeSnap.getString("storeName").orEmpty()
                            val resolvedRole = memberRoles[userId] ?: userRole
                            val isMember = activeStoreId == userId || memberRoles.containsKey(userId)
                            if (isMember) {
                                ActiveStoreSession(
                                    activeStoreId = activeStoreId,
                                    role = resolvedRole,
                                    storeName = storeName,
                                    memberNames = memberNames,
                                    memberRoles = memberRoles
                                )
                            } else {
                                cachedActiveStore = userId to userId
                                ActiveStoreSession(activeStoreId = userId, role = "OWNER")
                            }
                        }
                    }
                    .catch {
                        cachedActiveStore = userId to userId
                        emit(ActiveStoreSession(activeStoreId = userId, role = "OWNER"))
                    }
            }
            .catch {
                cachedActiveStore = userId to userId
                emit(ActiveStoreSession(activeStoreId = userId, role = "OWNER"))
            }
    }

    private fun itemsCollection(storeId: String) =
        db.collection("users").document(storeId).collection("inventory_items")

    private fun logsCollection(storeId: String) =
        db.collection("users").document(storeId).collection("audit_logs")

    private fun debtsCollection(storeId: String) =
        db.collection("users").document(storeId).collection("debts")

    private fun expensesCollection(storeId: String) =
        db.collection("users").document(storeId).collection("expenses")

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
                    if (exceptionToLog != null && auth.currentUser != null) {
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
                    if (exceptionToLog != null && auth.currentUser != null) {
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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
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

            val itemRef = itemsCollection(storeId).document()
            val logRef = logsCollection(storeId).document()
            docPath = itemRef.path

            val itemPayload = buildMap<String, Any> {
                put("userId", storeId)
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
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val logPayload = buildMap<String, Any> {
                put("userId", storeId)
                put("itemId", itemRef.id)
                put("itemName", trimmedName)
                put("barcode", item.barcode.trim().take(64))
                put("actionType", StockActionType.CREATE.name)
                put("previousQty", 0L)
                put("newQty", item.quantity)
                put("difference", item.quantity)
                put("note", "إضافة صنف جديد للمخزون")
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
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

            val itemRef = itemsCollection(storeId).document(existing.id)
            docPath = itemRef.path

            val updatePayload = buildMap<String, Any> {
                put("name", trimmedName)
                put("barcode", updated.barcode.trim().take(64))
                put("category", ProductCategory.fromRaw(updated.category).name)
                put("unit", trimmedUnit)
                put("quantity", updated.quantity)
                put("minStock", updated.minStock)
                put("costPrice", updated.costPrice)
                put("sellingPrice", updated.sellingPrice)
                put("productionDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(updated.productionDateMillis))
                put("expirationDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(updated.expirationDateMillis))
                put("batchNumber", updated.batchNumber.trim().take(64))
                put("supplierName", updated.supplierName.trim().take(100))
                put("notes", updated.notes.trim().take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val logRef = logsCollection(storeId).document()
            val diff = updated.quantity - existing.quantity
            val logPayload = buildMap<String, Any> {
                put("userId", storeId)
                put("itemId", existing.id)
                put("itemName", trimmedName)
                put("barcode", updated.barcode.trim().take(64))
                put("actionType", StockActionType.UPDATE.name)
                put("previousQty", existing.quantity)
                put("newQty", updated.quantity)
                put("difference", diff)
                put("note", "تحديث بيانات الصنف")
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            require(newQuantity in 0L..1_000_000L) { "الكمية غير صالحة" }

            val itemRef = itemsCollection(storeId).document(item.id)
            docPath = itemRef.path

            val updatePayload = buildMap<String, Any> {
                put("quantity", newQuantity)
                if (actionType == StockActionType.COUNT) {
                    put("lastCountedAtMillis", System.currentTimeMillis())
                }
                if (actionType == StockActionType.DISPOSE_EXPIRED) {
                    put("notes", note.ifBlank { "تم السحب والإتلاف لانتهاء الصلاحية" }.take(300))
                }
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val logRef = logsCollection(storeId).document()
            val diff = newQuantity - item.quantity
            val logPayload = buildMap<String, Any> {
                put("userId", storeId)
                put("itemId", item.id)
                put("itemName", item.name)
                put("barcode", item.barcode.take(64))
                put("actionType", actionType.name)
                put("previousQty", item.quantity)
                put("newQty", newQuantity)
                put("difference", diff)
                put("note", note.ifBlank { actionType.arabicLabel }.take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(counts.isNotEmpty()) { "لا توجد أصناف مجرودة للحفظ" }
            val nowMillis = System.currentTimeMillis()
            val cleanNote = sessionNote.trim().ifBlank { "جلسة جرد فعلي" }.take(300)

            // Firestore batch supports up to 500 writes (2 writes per item => chunk by 200)
            counts.chunked(200).forEach { chunk ->
                db.runBatch { batch ->
                    chunk.forEach { (item, actualQty) ->
                        require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
                        require(actualQty in 0L..1_000_000L) { "الكمية غير صالحة" }
                        val itemRef = itemsCollection(storeId).document(item.id)
                        docPath = itemRef.path
                        batch.update(
                            itemRef,
                            buildMap<String, Any> {
                                put("quantity", actualQty)
                                put("lastCountedAtMillis", nowMillis)
                                put("updatedByUid", uid)
                                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                        )
                        val logRef = logsCollection(storeId).document()
                        batch.set(
                            logRef,
                            buildMap<String, Any> {
                                put("userId", storeId)
                                put("itemId", item.id)
                                put("itemName", item.name)
                                put("barcode", item.barcode.take(64))
                                put("actionType", StockActionType.COUNT.name)
                                put("previousQty", item.quantity)
                                put("newQty", actualQty)
                                put("difference", actualQty - item.quantity)
                                put("note", cleanNote)
                                put("updatedByUid", uid)
                                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                                put("createdAt", FieldValue.serverTimestamp())
                            }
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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(item.id.isNotBlank()) { "معرف الصنف غير صالح" }
            val itemRef = itemsCollection(storeId).document(item.id)
            docPath = itemRef.path
            val logRef = logsCollection(storeId).document()

            val logPayload = buildMap<String, Any> {
                put("userId", storeId)
                put("itemId", item.id)
                put("itemName", item.name)
                put("barcode", item.barcode.take(64))
                put("actionType", StockActionType.DELETE.name)
                put("previousQty", item.quantity)
                put("newQty", 0L)
                put("difference", -item.quantity)
                put("note", "حذف الصنف من المخزون")
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
            }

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
                    if (exceptionToLog != null && auth.currentUser != null) {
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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            val trimmedName = debt.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(debt.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(debt.paidAmount >= 0.0 && debt.paidAmount <= debt.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }
            require(debt.dueDateMillis >= 0L) { "تاريخ الاستحقاق غير صالح" }

            val debtRef = debtsCollection(storeId).document()
            docPath = debtRef.path

            val payload = buildMap<String, Any> {
                put("userId", storeId)
                put("personName", trimmedName)
                put("phoneNumber", debt.phoneNumber.trim().take(30))
                put("debtType", DebtType.fromRaw(debt.debtType).name)
                put("totalAmount", debt.totalAmount)
                put("paidAmount", debt.paidAmount)
                put("dueDateMillis", if (debt.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(debt.dueDateMillis) else 0L)
                put("notes", debt.notes.trim().take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(existing.id.isNotBlank()) { "معرف الدين غير صالح" }
            val trimmedName = updated.personName.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 120) { "اسم الشخص أو المورد مطلوب" }
            require(updated.totalAmount in 0.0..10_000_000.0) { "المبلغ الإجمالي غير صالح" }
            require(updated.paidAmount >= 0.0 && updated.paidAmount <= updated.totalAmount) {
                "المبلغ المدفوع لا يمكن أن يتجاوز الإجمالي"
            }
            require(updated.dueDateMillis >= 0L) { "تاريخ الاستحقاق غير صالح" }

            val debtRef = debtsCollection(storeId).document(existing.id)
            docPath = debtRef.path

            val payload = buildMap<String, Any> {
                put("personName", trimmedName)
                put("phoneNumber", updated.phoneNumber.trim().take(30))
                put("debtType", DebtType.fromRaw(updated.debtType).name)
                put("totalAmount", updated.totalAmount)
                put("paidAmount", updated.paidAmount)
                put("dueDateMillis", if (updated.dueDateMillis > 0L) ExpiryEvaluator.normalizeToUtcMidnight(updated.dueDateMillis) else 0L)
                put("notes", updated.notes.trim().take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("updatedAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            val clampedPaid = newPaidAmount.coerceIn(0.0, debt.totalAmount)

            val debtRef = debtsCollection(storeId).document(debt.id)
            docPath = debtRef.path

            val payload = buildMap<String, Any> {
                put("paidAmount", clampedPaid)
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            debtRef.update(payload).await()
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
            val storeId = resolveActiveStoreId(uid)
            require(debt.id.isNotBlank()) { "معرف الدين غير صالح" }
            val debtRef = debtsCollection(storeId).document(debt.id)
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
                    if (exceptionToLog != null && auth.currentUser != null) {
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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            val trimmedTitle = expense.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(expense.amount > 0.0 && expense.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(expense.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val expRef = expensesCollection(storeId).document()
            docPath = expRef.path

            val payload = buildMap<String, Any> {
                put("userId", storeId)
                put("title", trimmedTitle)
                put("category", ExpenseCategory.fromRaw(expense.category).name)
                put("amount", expense.amount)
                put("expenseDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(expense.expenseDateMillis))
                put("notes", expense.notes.trim().take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            val actorName = actorDisplayName()
            require(existing.id.isNotBlank()) { "معرف المصروف غير صالح" }
            val trimmedTitle = updated.title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) { "عنوان المصروف مطلوب (حتى ١٢٠ حرفاً)" }
            require(updated.amount > 0.0 && updated.amount <= 10_000_000.0) { "مبلغ المصروف غير صالح" }
            require(updated.expenseDateMillis > 0L) { "تاريخ المصروف مطلوب" }

            val expRef = expensesCollection(storeId).document(existing.id)
            docPath = expRef.path

            val payload = buildMap<String, Any> {
                put("title", trimmedTitle)
                put("category", ExpenseCategory.fromRaw(updated.category).name)
                put("amount", updated.amount)
                put("expenseDateMillis", ExpiryEvaluator.normalizeToUtcMidnight(updated.expenseDateMillis))
                put("notes", updated.notes.trim().take(300))
                put("updatedByUid", uid)
                if (actorName.isNotEmpty()) put("updatedByName", actorName)
                put("updatedAt", FieldValue.serverTimestamp())
            }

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
            val storeId = resolveActiveStoreId(uid)
            require(expense.id.isNotBlank()) { "معرف المصروف غير صالح" }
            val expRef = expensesCollection(storeId).document(expense.id)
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
            val cleanPin = pin.trim()
            require(cleanPin.length == 4 && cleanPin.all { it.isDigit() }) { "رمز الأمان PIN يجب أن يكون 4 أرقام" }
            val cleanRole = if (role == "VIEWER") "VIEWER" else "EDITOR"
            val safeStoreName = storeName.trim().take(60).ifEmpty { "أسواقي" }
            val safeCurrency = currencySymbol.trim().take(10).ifEmpty { "د.ع" }
            val ownerDisplayName = actorDisplayName().ifEmpty { "المالك" }

            val code = buildString {
                append("ASW-")
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                repeat(8) { append(chars.random()) }
            }
            val inviteKey = hashInvite(code, cleanPin)
            val codeHint = "ASW-••••-${code.takeLast(4)}"

            val storeRef = db.collection("stores").document(uid)
            val inviteRef = db.collection("store_invites").document(inviteKey)
            docPath = inviteRef.path

            val storeSnap = storeRef.get().await()
            val storePayload = if (!storeSnap.exists()) {
                mapOf(
                    "ownerUid" to uid,
                    "storeName" to safeStoreName,
                    "currencySymbol" to safeCurrency,
                    "memberUids" to listOf(uid),
                    "editorUids" to listOf(uid),
                    "memberRoles" to mapOf(uid to "OWNER"),
                    "memberNames" to mapOf(uid to ownerDisplayName),
                    "lastInviteKey" to inviteKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "storeName" to safeStoreName,
                    "currencySymbol" to safeCurrency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            val invitePayload = mapOf(
                "storeId" to uid,
                "ownerUid" to uid,
                "storeName" to safeStoreName,
                "role" to cleanRole,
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
                } else {
                    batch.update(storeRef, storePayload)
                }
                batch.set(inviteRef, invitePayload)
            }.await()

            Result.success(code to cleanPin)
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
            val cleanName = partnerDisplayName.trim().take(100).ifEmpty { "شريك" }
            require(cleanCode.length >= 6) { "كود الدعوة غير صالح" }
            require(cleanPin.length == 4 && cleanPin.all { it.isDigit() }) { "رمز الأمان PIN مكون من 4 أرقام" }

            val inviteKey = hashInvite(cleanCode, cleanPin)
            val inviteRef = db.collection("store_invites").document(inviteKey)
            docPath = inviteRef.path
            val inviteSnap = inviteRef.get().await()
            require(inviteSnap.exists()) { "كود الدعوة أو رمز الأمان غير صحيح، أو انتهت صلاحيته" }

            val storeId = inviteSnap.getString("storeId") ?: throw IllegalStateException("معرف المتجر غير صالح")
            require(storeId != uid) { "لا يمكنك الانضمام لدعوة متجرك الخاص" }
            val role = inviteSnap.getString("role") ?: "EDITOR"
            val active = inviteSnap.getBoolean("active") ?: false
            val expiresAtMillis = inviteSnap.getLong("expiresAtMillis") ?: 0L
            require(active) { "هذه الدعوة مستخدمة مسبقاً أو غير صالحة" }
            require(expiresAtMillis == 0L || System.currentTimeMillis() < expiresAtMillis) {
                "انتهت صلاحية كود الدعوة، اطلب كوداً جديداً من المالك"
            }

            val storeRef = db.collection("stores").document(storeId)
            val storeSnap = storeRef.get().await()
            require(storeSnap.exists()) { "بيانات المتجر المطلوبة غير موجودة" }

            val memberUids = (storeSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            require(!memberUids.contains(uid)) { "أنت شريك في هذا المتجر بالفعل" }
            val editorUids = (storeSnap.get("editorUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            val memberRoles = (storeSnap.get("memberRoles") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()
            val memberNames = (storeSnap.get("memberNames") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()

            memberUids.add(uid)
            if (role == "EDITOR" && !editorUids.contains(uid)) editorUids.add(uid)
            memberRoles[uid] = role
            memberNames[uid] = cleanName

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
                        "displayName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            cachedActiveStore = uid to storeId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun leaveSharedStore(): Result<Unit> {
        var docPath = "stores"
        return try {
            val uid = requireUserId()
            val storeId = resolveActiveStoreId(uid)
            require(storeId != uid) { "أنت مالك هذا المتجر" }

            val storeRef = db.collection("stores").document(storeId)
            val userRef = db.collection("users").document(uid)
            docPath = storeRef.path
            val storeSnap = storeRef.get().await()
            val ownerName = actorDisplayName().ifEmpty { "المالك" }

            db.runBatch { batch ->
                if (storeSnap.exists()) {
                    val memberUids = (storeSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
                    val editorUids = (storeSnap.get("editorUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
                    val memberRoles = (storeSnap.get("memberRoles") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()
                    val memberNames = (storeSnap.get("memberNames") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()

                    if (memberUids.contains(uid)) {
                        memberUids.remove(uid)
                        editorUids.remove(uid)
                        memberRoles.remove(uid)
                        memberNames.remove(uid)
                        batch.update(
                            storeRef,
                            mapOf(
                                "memberUids" to memberUids,
                                "editorUids" to editorUids,
                                "memberRoles" to memberRoles,
                                "memberNames" to memberNames,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "activeStoreId" to uid,
                        "role" to "OWNER",
                        "displayName" to ownerName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            cachedActiveStore = uid to uid
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun removeStorePartner(partnerUid: String): Result<Unit> {
        var docPath = "stores"
        return try {
            val uid = requireUserId()
            require(partnerUid.isNotBlank() && partnerUid != uid) { "معرف الشريك غير صالح" }
            val storeRef = db.collection("stores").document(uid)
            docPath = storeRef.path
            val storeSnap = storeRef.get().await()
            require(storeSnap.exists()) { "بيانات المتجر المشترك غير موجودة" }

            val memberUids = (storeSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            val editorUids = (storeSnap.get("editorUids") as? List<*>)?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
            val memberRoles = (storeSnap.get("memberRoles") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()
            val memberNames = (storeSnap.get("memberNames") as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value.toString() }?.toMutableMap() ?: mutableMapOf()

            memberUids.remove(partnerUid)
            editorUids.remove(partnerUid)
            memberRoles.remove(partnerUid)
            memberNames.remove(partnerUid)

            storeRef.update(
                mapOf(
                    "memberUids" to memberUids,
                    "editorUids" to editorUids,
                    "memberRoles" to memberRoles,
                    "memberNames" to memberNames,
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
}
