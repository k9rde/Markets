package com.example.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.DebtRecord
import com.example.model.DebtType
import com.example.model.ExpenseRecord
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem
import com.example.ui.screens.formatNumber

object ReportExporter {

    fun shareTextReport(context: Context, title: String, content: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(intent, "مشاركة التقرير عبر")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun buildInventoryReport(
        storeName: String,
        currency: String,
        items: List<InventoryItem>,
        earlyDays: Int,
        finalDays: Int
    ): String {
        val sb = StringBuilder()
        sb.appendLine("📊 تقرير الجرد الكامل — $storeName")
        sb.appendLine("إجمالي الأصناف: ${items.size} | إجمالي الوحدات: ${items.sumOf { it.quantity }}")
        val totalCost = items.sumOf { it.totalCostValue() }
        val totalSell = items.sumOf { it.totalSellingValue() }
        sb.appendLine("قيمة التكلفة: ${formatNumber(totalCost)} $currency")
        sb.appendLine("القيمة البيعية: ${formatNumber(totalSell)} $currency")
        sb.appendLine("────────────────────────")
        items.forEachIndexed { idx, item ->
            val status = ExpiryEvaluator.evaluate(
                expirationDateMillis = item.expirationDateMillis,
                earlyWarningDays = earlyDays.toLong(),
                finalWarningDays = finalDays.toLong()
            )
            sb.appendLine(
                "${idx + 1}. ${item.name} (${item.categoryEnum().arabicLabel}) — " +
                    "الكمية: ${item.quantity} ${item.unit} | " +
                    "إنتاج: ${ExpiryEvaluator.formatDate(item.productionDateMillis)} | " +
                    "انتهاء: ${ExpiryEvaluator.formatDate(item.expirationDateMillis)} | " +
                    status.badgeText
            )
        }
        return sb.toString()
    }

    fun buildExpiryAlertReport(
        storeName: String,
        items: List<InventoryItem>,
        earlyDays: Int,
        finalDays: Int
    ): String {
        val active = items.filter { it.quantity > 0L }
        val grouped = active.map {
            it to ExpiryEvaluator.evaluate(
                expirationDateMillis = it.expirationDateMillis,
                earlyWarningDays = earlyDays.toLong(),
                finalWarningDays = finalDays.toLong()
            )
        }
        val expired = grouped.filter { it.second.level == ExpiryAlertLevel.EXPIRED }
        val finalWarn = grouped.filter { it.second.level == ExpiryAlertLevel.FINAL_WARNING_1_WEEK }
        val twoWeeks = grouped.filter { it.second.level == ExpiryAlertLevel.WARNING_2_WEEKS }

        val sb = StringBuilder()
        sb.appendLine("⚠️ تقرير تنبيهات الصلاحية — $storeName")
        sb.appendLine("────────────────────────")
        sb.appendLine("🔴 منتهي الصلاحية (${expired.size}):")
        if (expired.isEmpty()) sb.appendLine("• لا يوجد")
        expired.forEach { (item, st) ->
            sb.appendLine("• ${item.name} (${item.quantity} ${item.unit}) — ${st.badgeText}")
        }
        sb.appendLine()
        sb.appendLine("🟠 تحذير أخير — $finalDays أيام فأقل (${finalWarn.size}):")
        if (finalWarn.isEmpty()) sb.appendLine("• لا يوجد")
        finalWarn.forEach { (item, st) ->
            sb.appendLine("• ${item.name} (${item.quantity} ${item.unit}) — ${st.badgeText}")
        }
        sb.appendLine()
        sb.appendLine("🟡 تحذير مبكر — $earlyDays يوماً فأقل (${twoWeeks.size}):")
        if (twoWeeks.isEmpty()) sb.appendLine("• لا يوجد")
        twoWeeks.forEach { (item, st) ->
            sb.appendLine("• ${item.name} (${item.quantity} ${item.unit}) — ${st.badgeText}")
        }
        return sb.toString()
    }

    fun buildDebtsReport(
        storeName: String,
        currency: String,
        debts: List<DebtRecord>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("📒 كشف الديون والآجل — $storeName")
        sb.appendLine("────────────────────────")
        debts.forEachIndexed { idx, d ->
            val status = if (d.settled()) "مسدد بالكامل ✓" else "متبقي ${formatNumber(d.remainingAmount())} $currency"
            sb.appendLine(
                "${idx + 1}. ${d.personName} (${d.debtTypeEnum().arabicLabel}) — " +
                    "الإجمالي: ${formatNumber(d.totalAmount)} $currency | " +
                    "المدفوع: ${formatNumber(d.paidAmount)} $currency | $status"
            )
        }
        return sb.toString()
    }

    fun buildWhatsAppDebtReminder(
        storeName: String,
        currency: String,
        debt: DebtRecord
    ): String {
        val remaining = formatNumber(debt.remainingAmount())
        val paid = formatNumber(debt.paidAmount)
        val total = formatNumber(debt.totalAmount)
        val sb = StringBuilder()
        if (debt.debtTypeEnum() == DebtType.CUSTOMER_OWES_US) {
            sb.appendLine("السلام عليكم ${debt.personName}،")
            sb.appendLine("تذكير لطيف من *$storeName* بخصوص الحساب الآجل:")
            sb.appendLine("• المبلغ الإجمالي: $total $currency")
            if (debt.paidAmount > 0.0) {
                sb.appendLine("• المدفوع سابقاً: $paid $currency")
            }
            sb.appendLine("• *المبلغ المتبقي: $remaining $currency*")
            if (debt.dueDateMillis > 0L) {
                sb.appendLine("• موعد الاستحقاق: ${ExpiryEvaluator.formatDate(debt.dueDateMillis)}")
            }
            if (debt.notes.isNotBlank()) {
                sb.appendLine("• التفاصيل: ${debt.notes}")
            }
            sb.append("شاكرين تعاونكم الكريم.")
        } else {
            sb.appendLine("مرحباً ${debt.personName}،")
            sb.appendLine("مراسلة من *$storeName* بخصوص مستحقات الفاتورة:")
            sb.appendLine("• المبلغ المتبقي: $remaining $currency من أصل $total $currency")
            if (debt.dueDateMillis > 0L) {
                sb.appendLine("• موعد الاستحقاق: ${ExpiryEvaluator.formatDate(debt.dueDateMillis)}")
            }
        }
        return sb.toString()
    }

    fun openWhatsAppDebtReminder(
        context: Context,
        storeName: String,
        currency: String,
        debt: DebtRecord
    ) {
        val message = buildWhatsAppDebtReminder(storeName, currency, debt)
        val digits = NumberInputUtils.normalizeDigits(debt.phoneNumber).filter { it in '0'..'9' }
        val waUri = if (digits.isNotBlank()) {
            Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
        } else {
            Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            shareTextReport(context, "تذكير دين — ${debt.personName}", message)
        }
    }

    fun buildExpensesProfitReport(
        storeName: String,
        currency: String,
        grossProfit: Double,
        totalExpenses: Double,
        netProfit: Double,
        expenses: List<ExpenseRecord>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("💰 تقرير المصروفات وصافي الربح — $storeName")
        sb.appendLine("────────────────────────")
        sb.appendLine("• الربح التقديري للمخزون: ${formatNumber(grossProfit)} $currency")
        sb.appendLine("• إجمالي المصروفات (${expenses.size}): ${formatNumber(totalExpenses)} $currency")
        sb.appendLine("• صافي الربح التقديري: ${formatNumber(netProfit)} $currency")
        sb.appendLine("────────────────────────")
        expenses.forEachIndexed { idx, exp ->
            sb.appendLine(
                "${idx + 1}. ${exp.title} (${exp.categoryEnum().arabicLabel}) — " +
                    "${formatNumber(exp.amount)} $currency • ${ExpiryEvaluator.formatDate(exp.expenseDateMillis)}"
            )
        }
        return sb.toString()
    }
}
