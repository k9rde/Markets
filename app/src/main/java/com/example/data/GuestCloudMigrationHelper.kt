package com.example.data

import android.content.Context
import com.example.R
import com.example.data.local.GuestInventoryDatabase
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first

data class GuestMigrationResult(
    val migratedItems: Int,
    val migratedDebts: Int,
    val migratedExpenses: Int
) {
    val totalMigrated: Int
        get() = migratedItems + migratedDebts + migratedExpenses
}

object GuestCloudMigrationHelper {
    suspend fun migrateLocalDataToCloud(context: Context): Result<GuestMigrationResult> {
        return runCatching {
            val appContext = context.applicationContext
            val dao = GuestInventoryDatabase.getInstance(appContext).localInventoryDao()
            val localItems = dao.observeItems().first().map { it.toDomain() }
            val localDebts = dao.observeDebts().first().map { it.toDomain() }
            val localExpenses = dao.observeExpenses().first().map { it.toDomain() }

            if (localItems.isEmpty() && localDebts.isEmpty() && localExpenses.isEmpty()) {
                return@runCatching GuestMigrationResult(0, 0, 0)
            }

            val databaseId = appContext.getString(R.string.firestore_database_id)
            val cloudRepo = InventoryRepository(FirebaseFirestore.getInstance(databaseId))

            var itemsCount = 0
            localItems.forEach { item ->
                if (cloudRepo.addItem(item).isSuccess) {
                    itemsCount++
                    dao.deleteItemById(item.id)
                }
            }

            var debtsCount = 0
            localDebts.forEach { debt ->
                if (cloudRepo.addDebt(debt).isSuccess) {
                    debtsCount++
                    dao.deleteDebtById(debt.id)
                }
            }

            var expensesCount = 0
            localExpenses.forEach { expense ->
                if (cloudRepo.addExpense(expense).isSuccess) {
                    expensesCount++
                    dao.deleteExpenseById(expense.id)
                }
            }

            GuestMigrationResult(
                migratedItems = itemsCount,
                migratedDebts = debtsCount,
                migratedExpenses = expensesCount
            )
        }
    }
}
