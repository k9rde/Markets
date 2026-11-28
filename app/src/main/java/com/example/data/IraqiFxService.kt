package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class IraqiFxQuote(
    val sellRatePer100: Double,
    val buyRatePer100: Double,
    val asOfDate: String,
    val sourceLabel: String = "iraqsm.com/fx"
)

class IraqiFxService(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchLatestIraqiMarketRate(): Result<IraqiFxQuote> = withContext(Dispatchers.IO) {
        val jsonAttempt = try {
            Result.success(fetchFromFxJson())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (jsonAttempt.isSuccess) {
            return@withContext jsonAttempt
        }
        val htmlAttempt = try {
            Result.success(fetchFromFxHtml())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (htmlAttempt.isSuccess) {
            return@withContext htmlAttempt
        }
        Result.failure(
            jsonAttempt.exceptionOrNull()
                ?: htmlAttempt.exceptionOrNull()
                ?: IllegalStateException("تعذر جلب سعر الصرف من iraqsm.com/fx")
        )
    }

    private fun fetchFromFxJson(): IraqiFxQuote {
        val request = Request.Builder()
            .url(FX_JSON_URL)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} from fx.json")
            }
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("{")) {
                error("استجابة غير صالحة من fx.json")
            }
            return parseFxJsonPayload(body)
        }
    }

    private fun fetchFromFxHtml(): IraqiFxQuote {
        val request = Request.Builder()
            .url(FX_HTML_URL)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} from /fx")
            }
            val html = response.body?.string().orEmpty()
            if (html.isBlank()) {
                error("صفحة فارغة من iraqsm.com/fx")
            }
            return parseFxHtmlFallback(html)
        }
    }

    internal fun parseFxJsonPayload(jsonText: String): IraqiFxQuote {
        val root = JSONObject(jsonText)
        val dataObj = root.optJSONObject("data") ?: root
        val parallelObj = dataObj.optJSONObject("parallel")
            ?: dataObj.optJSONObject("market")
            ?: dataObj.optJSONObject("baghdad")

        val rawSell = parallelObj?.optDoubleOrNull("sell")
            ?: parallelObj?.optDoubleOrNull("sellRate")
            ?: parallelObj?.optDoubleOrNull("rate")
            ?: dataObj.optDoubleOrNull("parallel_sell")
            ?: dataObj.optDoubleOrNull("sell")

        val rawBuy = parallelObj?.optDoubleOrNull("buy")
            ?: parallelObj?.optDoubleOrNull("buyRate")
            ?: rawSell

        val sellPer100 = normalizeToPer100(rawSell)
            ?: error("لم يتم العثور على سعر السوق الموازي في البيانات")
        val buyPer100 = normalizeToPer100(rawBuy) ?: sellPer100

        val asOf = root.optString("asOf").takeIf { it.isNotBlank() }
            ?: parallelObj?.optString("publishedAt")?.take(10)?.takeIf { it.isNotBlank() }
            ?: dataObj.optString("asOf").takeIf { it.isNotBlank() }
            ?: ""

        return IraqiFxQuote(
            sellRatePer100 = sellPer100,
            buyRatePer100 = buyPer100,
            asOfDate = asOf,
            sourceLabel = "iraqsm.com/fx"
        )
    }

    internal fun parseFxHtmlFallback(html: String): IraqiFxQuote {
        // 1. Check embedded JSON inside SSR script/payload
        val embeddedParallelMatch = Regex(
            pattern = """"parallel"\s*:\s*\{[^}]*?"sell"\s*:\s*([0-9]+(?:\.[0-9]+)?)""",
            options = setOf(RegexOption.DOT_MATCHES_ALL)
        ).find(html)
        if (embeddedParallelMatch != null) {
            val sellVal = embeddedParallelMatch.groupValues[1].toDoubleOrNull()
            val buyMatch = Regex(
                pattern = """"parallel"\s*:\s*\{[^}]*?"buy"\s*:\s*([0-9]+(?:\.[0-9]+)?)""",
                options = setOf(RegexOption.DOT_MATCHES_ALL)
            ).find(html)
            val buyVal = buyMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: sellVal
            val sellPer100 = normalizeToPer100(sellVal)
            if (sellPer100 != null) {
                val buyPer100 = normalizeToPer100(buyVal) ?: sellPer100
                val asOfMatch = Regex(""""asOf"\s*:\s*"([0-9]{4}-[0-9]{2}-[0-9]{2})"""").find(html)
                return IraqiFxQuote(
                    sellRatePer100 = sellPer100,
                    buyRatePer100 = buyPer100,
                    asOfDate = asOfMatch?.groupValues?.getOrNull(1).orEmpty(),
                    sourceLabel = "iraqsm.com/fx"
                )
            }
        }

        // 2. Fallback: look for Iraqi market 6-digit or 4-digit rate near parallel/Kifah/USD labels
        val contextMatch = Regex(
            pattern = """(?:الكفاح|السوق الموازي|parallel|الموازي|سعر السوق)[^0-9]{0,120}([1-4][0-9]{2}[,.]?[0-9]{3}|[1-4][0-9]{3}(?:\.[0-9]+)?)""",
            options = setOf(RegexOption.IGNORE_CASE)
        ).find(html)
        val parsed = contextMatch?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()
        val per100 = normalizeToPer100(parsed)
            ?: error("تعذر قراءة سعر الدولار من صفحة iraqsm.com/fx")

        return IraqiFxQuote(
            sellRatePer100 = per100,
            buyRatePer100 = per100,
            asOfDate = "",
            sourceLabel = "iraqsm.com/fx"
        )
    }

    private fun normalizeToPer100(raw: Double?): Double? {
        if (raw == null || raw.isNaN() || raw.isInfinite()) return null
        val converted = when {
            raw in 500.0..5_000.0 -> raw * 100.0
            raw in SettingsRepository.MIN_IRAQI_USD_RATE_PER_100..SettingsRepository.MAX_IRAQI_USD_RATE_PER_100 -> raw
            else -> return null
        }
        return converted.coerceIn(
            SettingsRepository.MIN_IRAQI_USD_RATE_PER_100,
            SettingsRepository.MAX_IRAQI_USD_RATE_PER_100
        )
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN()) optString(key).replace(",", "").toDoubleOrNull() else v
    }

    companion object {
        private const val FX_JSON_URL = "https://iraqsm.com/data/fx.json"
        private const val FX_HTML_URL = "https://iraqsm.com/fx"
        private const val USER_AGENT = "AswaqiInventoryApp/1.0 (Android)"

        private fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .callTimeout(12, TimeUnit.SECONDS)
                .build()
        }
    }
}
