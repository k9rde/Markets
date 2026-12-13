package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.marketSettingsDataStore by preferencesDataStore(name = "market_settings")

enum class AppThemeMode(val arabicLabel: String) {
    SYSTEM("تلقائي (حسب الجهاز)"),
    LIGHT("الوضع النهاري الفاتح"),
    DARK("الوضع الليلي الداكن");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppLockScope(val arabicLabel: String) {
    SENSITIVE_SECTIONS("حماية الديون والمصروفات والإعدادات"),
    APP_STARTUP("قفل التطبيق بالكامل عند الفتح");

    companion object {
        fun fromRaw(raw: String?): AppLockScope =
            entries.firstOrNull { it.name == raw } ?: SENSITIVE_SECTIONS
    }
}

data class DailyUsdRateEntry(
    val dateKey: String,
    val ratePer100: Double,
    val updatedAtMillis: Long
)

data class AppSettings(
    val storeName: String = "أسواقي",
    val currencySymbol: String = "د.ع",
    val earlyWarningDays: Int = 14,
    val finalWarningDays: Int = 7,
    val autoNotifyOnStart: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val glassOpacity: Float = SettingsRepository.DEFAULT_GLASS_OPACITY,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val biometricEnabled: Boolean = true,
    val lockScope: AppLockScope = AppLockScope.SENSITIVE_SECTIONS,
    val iraqiUsdRatePer100: Double = SettingsRepository.DEFAULT_IRAQI_USD_RATE_PER_100,
    val iraqiUsdRateUpdatedAtMillis: Long = 0L,
    val iraqiUsdRateSource: String = "تعديل يدوي",
    val iraqiUsdRateAsOf: String = "",
    val iraqiUsdRateHistory: List<DailyUsdRateEntry> = emptyList()
) {
    val iraqiRatePerOneUsd: Double
        get() = iraqiUsdRatePer100 / 100.0

    fun isUsdRateUpdatedToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (iraqiUsdRateUpdatedAtMillis <= 0L) return false
        return SettingsRepository.formatLocalDateKey(iraqiUsdRateUpdatedAtMillis) ==
            SettingsRepository.formatLocalDateKey(nowMillis)
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val STORE_NAME = stringPreferencesKey("store_name")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val EARLY_WARNING_DAYS = intPreferencesKey("early_warning_days")
        val FINAL_WARNING_DAYS = intPreferencesKey("final_warning_days")
        val AUTO_NOTIFY_ON_START = booleanPreferencesKey("auto_notify_on_start")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_SCOPE = stringPreferencesKey("lock_scope")
        val IRAQI_USD_RATE_PER_100 = doublePreferencesKey("iraqi_usd_rate_per_100")
        val IRAQI_USD_RATE_UPDATED_AT = longPreferencesKey("iraqi_usd_rate_updated_at")
        val IRAQI_USD_RATE_SOURCE = stringPreferencesKey("iraqi_usd_rate_source")
        val IRAQI_USD_RATE_AS_OF = stringPreferencesKey("iraqi_usd_rate_as_of")
        val IRAQI_USD_RATE_HISTORY = stringPreferencesKey("iraqi_usd_rate_history")
    }

    val settingsFlow: Flow<AppSettings> = context.marketSettingsDataStore.data.map { prefs ->
        val finalDays = (prefs[Keys.FINAL_WARNING_DAYS] ?: 7).coerceIn(1, 14)
        val earlyDays = (prefs[Keys.EARLY_WARNING_DAYS] ?: 14).coerceIn(finalDays + 1, 60)
        val pinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: ""
        val lockEnabled = (prefs[Keys.APP_LOCK_ENABLED] ?: false) && pinHash.isNotEmpty()
        val rawRate = prefs[Keys.IRAQI_USD_RATE_PER_100] ?: DEFAULT_IRAQI_USD_RATE_PER_100
        val safeRate = rawRate.coerceIn(MIN_IRAQI_USD_RATE_PER_100, MAX_IRAQI_USD_RATE_PER_100)
        val safeGlassOpacity = (prefs[Keys.GLASS_OPACITY] ?: DEFAULT_GLASS_OPACITY)
            .coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY)
        AppSettings(
            storeName = prefs[Keys.STORE_NAME]?.takeIf { it.isNotBlank() } ?: "أسواقي",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL]?.takeIf { it.isNotBlank() } ?: "د.ع",
            earlyWarningDays = earlyDays,
            finalWarningDays = finalDays,
            autoNotifyOnStart = prefs[Keys.AUTO_NOTIFY_ON_START] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            glassOpacity = safeGlassOpacity,
            themeMode = AppThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            appLockEnabled = lockEnabled,
            appLockPinHash = pinHash,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            lockScope = AppLockScope.fromRaw(prefs[Keys.LOCK_SCOPE]),
            iraqiUsdRatePer100 = safeRate,
            iraqiUsdRateUpdatedAtMillis = prefs[Keys.IRAQI_USD_RATE_UPDATED_AT] ?: 0L,
            iraqiUsdRateSource = prefs[Keys.IRAQI_USD_RATE_SOURCE]?.takeIf { it.isNotBlank() } ?: "تعديل يدوي",
            iraqiUsdRateAsOf = prefs[Keys.IRAQI_USD_RATE_AS_OF] ?: "",
            iraqiUsdRateHistory = parseHistory(prefs[Keys.IRAQI_USD_RATE_HISTORY])
        )
    }

    suspend fun updateStoreName(name: String) {
        val clean = name.trim().take(60).ifBlank { "أسواقي" }
        context.marketSettingsDataStore.edit { it[Keys.STORE_NAME] = clean }
    }

    suspend fun updateCurrency(symbol: String) {
        val clean = symbol.trim().take(10).ifBlank { "د.ع" }
        context.marketSettingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = clean }
    }

    suspend fun updateAlertThresholds(earlyDays: Int, finalDays: Int) {
        val safeFinal = finalDays.coerceIn(1, 14)
        val safeEarly = earlyDays.coerceIn(safeFinal + 1, 60)
        context.marketSettingsDataStore.edit {
            it[Keys.FINAL_WARNING_DAYS] = safeFinal
            it[Keys.EARLY_WARNING_DAYS] = safeEarly
        }
    }

    suspend fun updateAutoNotify(enabled: Boolean) {
        context.marketSettingsDataStore.edit { it[Keys.AUTO_NOTIFY_ON_START] = enabled }
    }

    suspend fun updateAutoCheckUpdates(enabled: Boolean) {
        context.marketSettingsDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun updateGlassOpacity(opacity: Float) {
        val safe = opacity.coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY)
        context.marketSettingsDataStore.edit { it[Keys.GLASS_OPACITY] = safe }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.marketSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateIraqiUsdRate(
        ratePer100: Double,
        source: String = "تعديل يدوي",
        asOf: String = ""
    ) {
        val safeRate = ratePer100.coerceIn(MIN_IRAQI_USD_RATE_PER_100, MAX_IRAQI_USD_RATE_PER_100)
        val nowMillis = System.currentTimeMillis()
        val todayKey = formatLocalDateKey(nowMillis)
        context.marketSettingsDataStore.edit { prefs ->
            val currentHistory = parseHistory(prefs[Keys.IRAQI_USD_RATE_HISTORY])
                .filterNot { it.dateKey == todayKey }
            val updatedHistory = (listOf(
                DailyUsdRateEntry(
                    dateKey = todayKey,
                    ratePer100 = safeRate,
                    updatedAtMillis = nowMillis
                )
            ) + currentHistory)
                .sortedByDescending { it.dateKey }
                .take(MAX_HISTORY_DAYS)

            prefs[Keys.IRAQI_USD_RATE_PER_100] = safeRate
            prefs[Keys.IRAQI_USD_RATE_UPDATED_AT] = nowMillis
            prefs[Keys.IRAQI_USD_RATE_SOURCE] = source
            prefs[Keys.IRAQI_USD_RATE_AS_OF] = asOf
            prefs[Keys.IRAQI_USD_RATE_HISTORY] = serializeHistory(updatedHistory)
        }
    }

    suspend fun enableAppLock(pin: String, scope: AppLockScope) {
        val hash = hashPin(pin)
        context.marketSettingsDataStore.edit {
            it[Keys.APP_LOCK_PIN_HASH] = hash
            it[Keys.APP_LOCK_ENABLED] = true
            it[Keys.LOCK_SCOPE] = scope.name
        }
    }

    suspend fun changeAppLockPin(newPin: String) {
        val hash = hashPin(newPin)
        context.marketSettingsDataStore.edit {
            it[Keys.APP_LOCK_PIN_HASH] = hash
            it[Keys.APP_LOCK_ENABLED] = true
        }
    }

    suspend fun disableAppLock() {
        context.marketSettingsDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it.remove(Keys.APP_LOCK_PIN_HASH)
        }
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        context.marketSettingsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun updateLockScope(scope: AppLockScope) {
        context.marketSettingsDataStore.edit { it[Keys.LOCK_SCOPE] = scope.name }
    }

    companion object {
        const val DEFAULT_GLASS_OPACITY = 0.86f
        const val MIN_GLASS_OPACITY = 0.35f
        const val MAX_GLASS_OPACITY = 1.0f
        const val DEFAULT_IRAQI_USD_RATE_PER_100 = 150_000.0
        const val MIN_IRAQI_USD_RATE_PER_100 = 50_000.0
        const val MAX_IRAQI_USD_RATE_PER_100 = 500_000.0
        private const val MAX_HISTORY_DAYS = 14

        fun formatLocalDateKey(millis: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
        }

        private fun parseHistory(raw: String?): List<DailyUsdRateEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(";")
                .mapNotNull { token ->
                    val parts = token.split("|")
                    if (parts.size < 3) return@mapNotNull null
                    val dateKey = parts[0].trim()
                    val rate = parts[1].toDoubleOrNull() ?: return@mapNotNull null
                    val updatedAt = parts[2].toLongOrNull() ?: 0L
                    if (dateKey.isBlank()) null
                    else DailyUsdRateEntry(
                        dateKey = dateKey,
                        ratePer100 = rate.coerceIn(MIN_IRAQI_USD_RATE_PER_100, MAX_IRAQI_USD_RATE_PER_100),
                        updatedAtMillis = updatedAt
                    )
                }
                .sortedByDescending { it.dateKey }
                .take(MAX_HISTORY_DAYS)
        }

        private fun serializeHistory(entries: List<DailyUsdRateEntry>): String {
            return entries.joinToString(";") { entry ->
                "${entry.dateKey}|${entry.ratePer100}|${entry.updatedAtMillis}"
            }
        }

        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest("aswaqi_pin_v1:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(pin: String, storedHash: String): Boolean {
            if (storedHash.isBlank() || pin.length != 4) return false
            return hashPin(pin) == storedHash
        }
    }
}
