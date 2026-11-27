package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class ProductCategory(val arabicLabel: String) {
    SWEETS("قسم الحلويات"),
    DAIRY("قسم الألبان"),
    CHEESE("قسم الأجبان"),
    MEAT("قسم اللحوم"),
    FROZEN("قسم المثلجات"),
    SOFT_DRINKS("قسم المشروبات الغازية"),
    NATURAL_DRINKS("قسم المشروبات الطبيعية"),
    HOUSEHOLD_ITEMS("قسم الأغراض المنزلية"),
    HOME_SUPPLIES("قسم المواد المنزلية"),
    CLEANING("قسم مواد التنظيف"),
    CANNED("قسم المعلبات والغذائية"),
    BAKERY("قسم المخبوزات"),
    PRODUCE("قسم الخضار والفواكه"),
    BEVERAGES("قسم المشروبات"),
    SNACKS("قسم المقرمشات"),
    OTHER("أقسام أخرى");

    companion object {
        fun fromRaw(raw: String): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class StockActionType(val arabicLabel: String) {
    CREATE("إضافة صنف جديد"),
    UPDATE("تعديل بيانات الصنف"),
    COUNT("جرد فعلي"),
    STOCK_IN("توريد / زيادة مخزون"),
    STOCK_OUT("صرف / سحب مخزون"),
    DISPOSE_EXPIRED("إتلاف منتهي الصلاحية"),
    DELETE("حذف صنف");

    companion object {
        fun fromRaw(raw: String): StockActionType =
            entries.firstOrNull { it.name == raw } ?: UPDATE
    }
}

enum class ExpiryAlertLevel(val priority: Int, val arabicLabel: String) {
    EXPIRED(0, "منتهي الصلاحية"),
    FINAL_WARNING_1_WEEK(1, "تحذير أخير (أسبوع)"),
    WARNING_2_WEEKS(2, "تحذير مبكر (أسبوعان)"),
    SAFE(3, "صالح")
}

enum class DebtType(val arabicLabel: String) {
    CUSTOMER_OWES_US("دين زبون (لنا)"),
    WE_OWE_SUPPLIER("دين مورد (علينا)");

    companion object {
        fun fromRaw(raw: String): DebtType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER_OWES_US
    }
}

enum class ExpenseCategory(val arabicLabel: String) {
    RENT("إيجار المحل"),
    UTILITIES("كهرباء وماء وإنترنت"),
    SALARIES("رواتب العمال"),
    SUPPLIES("مستلزمات وتغليف"),
    TRANSPORT("نقل وتوصيل"),
    MAINTENANCE("صيانة وتبريد"),
    OTHER("مصروفات أخرى");

    companion object {
        fun fromRaw(raw: String): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val barcode: String = "",
    val category: String = ProductCategory.OTHER.name,
    val unit: String = "حبة",
    val quantity: Long = 0L,
    val minStock: Long = 5L,
    val costPrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val productionDateMillis: Long = 0L,
    val expirationDateMillis: Long = 0L,
    val batchNumber: String = "",
    val supplierName: String = "",
    val notes: String = "",
    val lastCountedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ProductCategory = ProductCategory.fromRaw(category)

    fun totalCostValue(): Double = quantity * costPrice

    fun totalSellingValue(): Double = quantity * sellingPrice

    fun profitPerUnit(): Double = (sellingPrice - costPrice)

    fun profitMarginPercent(): Double =
        if (costPrice > 0.0) ((sellingPrice - costPrice) / costPrice) * 100.0 else 0.0

    fun lowStock(): Boolean = quantity <= minStock

    fun productGroupKey(): String {
        val cleanBarcode = barcode.trim().lowercase()
        return if (cleanBarcode.isNotEmpty()) {
            "barcode:$cleanBarcode"
        } else {
            "name:${name.trim().lowercase()}|cat:${categoryEnum().name}"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val barcode: String = "",
    val actionType: String = StockActionType.UPDATE.name,
    val previousQty: Long = 0L,
    val newQty: Long = 0L,
    val difference: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun actionEnum(): StockActionType = StockActionType.fromRaw(actionType)
}

@Keep
@IgnoreExtraProperties
data class DebtRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val phoneNumber: String = "",
    val debtType: String = DebtType.CUSTOMER_OWES_US.name,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueDateMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun debtTypeEnum(): DebtType = DebtType.fromRaw(debtType)

    fun remainingAmount(): Double = (totalAmount - paidAmount).coerceAtLeast(0.0)

    fun settled(): Boolean = remainingAmount() <= 0.001
}

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Double = 0.0,
    val expenseDateMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

data class ExpiryStatus(
    val level: ExpiryAlertLevel,
    val daysRemaining: Long,
    val badgeText: String,
    val alertHeadline: String
)

object ExpiryEvaluator {
    private const val DEFAULT_ONE_WEEK_DAYS = 7L
    private const val DEFAULT_TWO_WEEKS_DAYS = 14L

    fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis
    }

    fun normalizeToUtcMidnight(millis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis
    }

    fun daysOffsetFromToday(daysOffset: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = todayUtcMidnightMillis()
            add(Calendar.DAY_OF_MONTH, daysOffset)
        }
        return utc.timeInMillis
    }

    fun evaluate(
        expirationDateMillis: Long,
        referenceTodayUtcMillis: Long = todayUtcMidnightMillis(),
        earlyWarningDays: Long = DEFAULT_TWO_WEEKS_DAYS,
        finalWarningDays: Long = DEFAULT_ONE_WEEK_DAYS
    ): ExpiryStatus {
        if (expirationDateMillis <= 0L) {
            return ExpiryStatus(
                level = ExpiryAlertLevel.SAFE,
                daysRemaining = 999L,
                badgeText = "غير محدد",
                alertHeadline = "تاريخ الانتهاء غير محدد"
            )
        }
        val expDay = TimeUnit.MILLISECONDS.toDays(normalizeToUtcMidnight(expirationDateMillis))
        val todayDay = TimeUnit.MILLISECONDS.toDays(normalizeToUtcMidnight(referenceTodayUtcMillis))
        val daysRemaining = expDay - todayDay

        val safeFinalDays = finalWarningDays.coerceIn(1L, 30L)
        val safeEarlyDays = earlyWarningDays.coerceAtLeast(safeFinalDays + 1L)

        return when {
            daysRemaining <= 0L -> {
                val overdueDays = -daysRemaining
                val badge = if (overdueDays == 0L) {
                    "ينتهي اليوم!"
                } else {
                    "منتهي منذ $overdueDays ${dayWord(overdueDays)}"
                }
                ExpiryStatus(
                    level = ExpiryAlertLevel.EXPIRED,
                    daysRemaining = daysRemaining,
                    badgeText = badge,
                    alertHeadline = "منتهي الصلاحية — يجب السحب فوراً"
                )
            }
            daysRemaining <= safeFinalDays -> {
                ExpiryStatus(
                    level = ExpiryAlertLevel.FINAL_WARNING_1_WEEK,
                    daysRemaining = daysRemaining,
                    badgeText = "تحذير أخير: متبقي $daysRemaining ${dayWord(daysRemaining)}",
                    alertHeadline = "تحذير أخير قبل الانتهاء ($safeFinalDays أيام أو أقل)"
                )
            }
            daysRemaining <= safeEarlyDays -> {
                ExpiryStatus(
                    level = ExpiryAlertLevel.WARNING_2_WEEKS,
                    daysRemaining = daysRemaining,
                    badgeText = "تحذير مبكر: متبقي $daysRemaining ${dayWord(daysRemaining)}",
                    alertHeadline = "إنذار مبكر: متبقي $safeEarlyDays يوماً أو أقل على الانتهاء"
                )
            }
            else -> {
                ExpiryStatus(
                    level = ExpiryAlertLevel.SAFE,
                    daysRemaining = daysRemaining,
                    badgeText = "صالح ($daysRemaining ${dayWord(daysRemaining)})",
                    alertHeadline = "الصلاحية آمنة"
                )
            }
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "—"
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    private fun dayWord(days: Long): String = when {
        days == 1L -> "يوم"
        days == 2L -> "يومان"
        days in 3L..10L -> "أيام"
        else -> "يوماً"
    }
}
