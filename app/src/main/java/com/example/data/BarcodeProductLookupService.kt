package com.example.data

import com.example.model.ProductCategory
import com.example.utils.NumberInputUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class OnlineBarcodeProduct(
    val barcode: String,
    val name: String,
    val category: ProductCategory,
    val unit: String,
    val brandOrSupplier: String,
    val quantityText: String,
    val notes: String,
    val sourceLabel: String
)

class BarcodeProductLookupService(
    private val client: OkHttpClient = defaultClient()
) {
    /**
     * Looks up a barcode across Open Food Facts, Open Products Facts, and Open Beauty Facts.
     * - Returns Result.success(product) when found.
     * - Returns Result.success(null) when reached online successfully but barcode is not registered.
     * - Returns Result.failure(error) only if all network calls failed due to connectivity/HTTP errors.
     */
    suspend fun lookupBarcode(rawBarcode: String): Result<OnlineBarcodeProduct?> =
        withContext(Dispatchers.IO) {
            val cleanBarcode = normalizeBarcode(rawBarcode)
            if (cleanBarcode.length < 4) {
                return@withContext Result.success(null)
            }

            var anySuccessfulHttpResponse = false
            var lastNetworkError: Exception? = null

            for (source in LOOKUP_SOURCES) {
                try {
                    val encoded = URLEncoder.encode(cleanBarcode, "UTF-8")
                    val url = "${source.baseUrl}/api/v2/product/$encoded.json?fields=$REQUESTED_FIELDS"
                    val request = Request.Builder()
                        .url(url)
                        .header("Accept", "application/json")
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build()

                    client.newCall(request).execute().use { response ->
                        when {
                            response.code == 404 -> {
                                anySuccessfulHttpResponse = true
                            }
                            !response.isSuccessful -> {
                                lastNetworkError = IllegalStateException("HTTP ${response.code} من ${source.label}")
                            }
                            else -> {
                                anySuccessfulHttpResponse = true
                                val body = response.body?.string()?.trim().orEmpty()
                                val parsed = parseOpenFactsProductJson(
                                    jsonText = body,
                                    fallbackBarcode = cleanBarcode,
                                    sourceLabel = source.label
                                )
                                if (parsed != null) {
                                    return@withContext Result.success(parsed)
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastNetworkError = e
                }
            }

            if (anySuccessfulHttpResponse) {
                Result.success(null)
            } else {
                Result.failure(
                    lastNetworkError ?: IllegalStateException("تعذر الاتصال بقاعدة بيانات الباركود")
                )
            }
        }

    internal fun parseOpenFactsProductJson(
        jsonText: String,
        fallbackBarcode: String,
        sourceLabel: String
    ): OnlineBarcodeProduct? {
        if (jsonText.isBlank() || !jsonText.startsWith("{")) return null
        val root = JSONObject(jsonText)
        if (root.optInt("status", 0) != 1) return null
        val product = root.optJSONObject("product") ?: return null

        val rawName = firstNonBlank(
            product.optString("product_name_ar"),
            product.optString("generic_name_ar"),
            product.optString("product_name"),
            product.optString("product_name_en"),
            product.optString("generic_name")
        )
        if (rawName.isBlank()) return null

        val brand = product.optString("brands")
            .split(',', '،')
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .take(100)

        val quantityText = product.optString("quantity").trim().take(40)
        val fullName = buildDisplayName(rawName, quantityText).take(120)

        val tagsBuilder = StringBuilder()
        val categoriesTags = product.optJSONArray("categories_tags")
        if (categoriesTags != null) {
            for (i in 0 until categoriesTags.length()) {
                tagsBuilder.append(' ').append(categoriesTags.optString(i))
            }
        }
        val categoriesRaw = product.optString("categories")
        val packagingRaw = product.optString("packaging")
        val combinedHints = "$tagsBuilder $categoriesRaw $rawName $packagingRaw"
            .lowercase(Locale.ROOT)

        val category = inferCategory(combinedHints, sourceLabel)
        val unit = inferUnit(quantityText, packagingRaw, combinedHints)

        val noteParts = mutableListOf<String>()
        if (quantityText.isNotBlank()) noteParts += "الحجم: $quantityText"
        val cleanPackaging = packagingRaw.trim().take(60)
        if (cleanPackaging.isNotBlank()) noteParts += "التغليف: $cleanPackaging"
        val rawCategorySnippet = categoriesRaw.split(',', '،')
            .map { it.trim().removePrefix("en:").removePrefix("ar:") }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" / ")
        if (rawCategorySnippet.isNotBlank()) noteParts += "التصنيف: $rawCategorySnippet"
        noteParts += "المصدر: $sourceLabel"
        val notes = noteParts.joinToString(" • ").take(300)

        val resolvedCode = root.optString("code").trim().ifBlank { fallbackBarcode }

        return OnlineBarcodeProduct(
            barcode = resolvedCode,
            name = fullName,
            category = category,
            unit = unit,
            brandOrSupplier = brand,
            quantityText = quantityText,
            notes = notes,
            sourceLabel = sourceLabel
        )
    }

    internal fun inferCategory(hintsLower: String, sourceLabel: String): ProductCategory {
        fun hasAny(vararg keywords: String): Boolean = keywords.any { hintsLower.contains(it) }

        return when {
            // Check specific subcategories first
            hasAny("cheese", "cheeses", "cheddar", "mozzarella", "feta", "جبن", "أجبان", "قشقوان", "موزاريلا") ->
                ProductCategory.CHEESE
            hasAny("ice-cream", "ice cream", "gelato", "frozen", "مثلج", "آيس كريم", "بوظة", "مفرز") ->
                ProductCategory.FROZEN
            hasAny("carbonated", "soda", "cola", "soft-drink", "soft drink", "energy-drink", "sparkling", "غازي", "كولا", "بيبسي", "طاقة") ->
                ProductCategory.SOFT_DRINKS
            hasAny("fruit-juice", "nectar", "smoothie", "juice", "عصير", "نكتار") ->
                ProductCategory.NATURAL_DRINKS
            hasAny("milk", "dairy", "yogurt", "yoghurt", "butter", "cream", "labneh", "kefir", "حليب", "ألبان", "لبن", "زبادي", "قشطة", "زبدة") ->
                ProductCategory.DAIRY
            hasAny("meat", "chicken", "beef", "lamb", "poultry", "fish", "tuna", "sausage", "salami", "لحم", "دجاج", "سمك", "تونة", "نقانق", "مرتديلا") ->
                ProductCategory.MEAT
            hasAny("cleaning", "detergent", "dishwash", "bleach", "laundry", "soap", "shampoo", "shower", "cleanser", "تنظيف", "منظف", "صابون", "غسيل", "شامبو", "معطر") ->
                ProductCategory.CLEANING
            hasAny("household", "paper-towel", "tissue", "napkin", "toilet-paper", "foil", "garbage", "منزلي", "مناديل", "كلينكس", "أكياس", "أدوات") ->
                ProductCategory.HOUSEHOLD_ITEMS
            hasAny("chocolate", "candy", "confection", "sweet", "cake", "pastry", "biscuit", "cookie", "wafer", "dessert", "honey", "jam", "حلو", "شوكولا", "بسكويت", "كيك", "كوكيز", "ويفر", "عسل", "مربى") ->
                ProductCategory.SWEETS
            hasAny("snack", "chip", "crisp", "popcorn", "cracker", "nut", "مقرمش", "شيبس", "بوشار", "مكسرات") ->
                ProductCategory.SNACKS
            hasAny("bread", "bakery", "toast", "croissant", "baguette", "flour", "خبز", "مخبز", "صمون", "توست", "كرواسان", "طحين", "دقيق") ->
                ProductCategory.BAKERY
            hasAny("fruit", "vegetable", "produce", "dates", "خضار", "خضروات", "فواكه", "فاكهة", "تمر", "تمور") ->
                ProductCategory.PRODUCE
            hasAny("beverage", "drink", "water", "tea", "coffee", "cocoa", "مشروب", "مياه", "ماء", "شاي", "قهوة", "نسكافيه") ->
                ProductCategory.BEVERAGES
            hasAny("canned", "preserved", "sauce", "oil", "pasta", "rice", "bean", "lentil", "condiment", "spice", "tomato", "معلب", "صلصة", "معجون", "زيت", "معكرونة", "أرز", "رز", "بقول", "بهار", "توابل") ->
                ProductCategory.CANNED
            sourceLabel == SOURCE_PRODUCTS -> ProductCategory.HOME_SUPPLIES
            sourceLabel == SOURCE_BEAUTY -> ProductCategory.HOUSEHOLD_ITEMS
            else -> ProductCategory.OTHER
        }
    }

    internal fun inferUnit(quantityText: String, packagingRaw: String, hintsLower: String): String {
        val qty = quantityText.lowercase(Locale.ROOT)
        val pkg = packagingRaw.lowercase(Locale.ROOT)
        return when {
            pkg.contains("bottle") || pkg.contains("زجاج") || hintsLower.contains("bottle") -> "زجاجة"
            pkg.contains("can") || pkg.contains("tin") || pkg.contains("علب") || pkg.contains("عبو") -> "علبة"
            pkg.contains("bag") || pkg.contains("pouch") || pkg.contains("sachet") || pkg.contains("كيس") -> "كيس"
            pkg.contains("box") || pkg.contains("carton") || pkg.contains("كرتون") -> "كرتون"
            pkg.contains("pack") || pkg.contains("ربط") -> "ربطة"
            qty.contains("kg") || qty.contains("كيلو") || qty.contains("كغم") -> "كيلو"
            Regex("""\b\d+([.,]\d+)?\s*(l|lt|ltr|liter|litre)\b""").containsMatchIn(qty) || qty.contains("لتر") -> "لتر"
            qty.contains("ml") || qty.contains("مل") -> "عبوة"
            qty.contains("g") || qty.contains("غ") || qty.contains("جم") -> "عبوة"
            else -> "حبة"
        }
    }

    private fun buildDisplayName(rawName: String, quantityText: String): String {
        val cleanName = rawName.trim()
        val cleanQty = quantityText.trim()
        if (cleanQty.isBlank()) return cleanName
        return if (cleanName.contains(cleanQty, ignoreCase = true)) {
            cleanName
        } else {
            "$cleanName ($cleanQty)"
        }
    }

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() }?.trim().orEmpty()

    private data class LookupSource(val label: String, val baseUrl: String)

    companion object {
        private const val SOURCE_FOOD = "Open Food Facts"
        private const val SOURCE_PRODUCTS = "Open Products Facts"
        private const val SOURCE_BEAUTY = "Open Beauty Facts"
        private const val USER_AGENT = "AswaqiMarketsApp/1.0 (https://k9rde.github.io/Markets/)"
        private const val REQUESTED_FIELDS =
            "product_name,product_name_ar,product_name_en,generic_name,generic_name_ar,brands,quantity,packaging,categories_tags,categories"

        private val LOOKUP_SOURCES = listOf(
            LookupSource(SOURCE_FOOD, "https://world.openfoodfacts.org"),
            LookupSource(SOURCE_PRODUCTS, "https://world.openproductsfacts.org"),
            LookupSource(SOURCE_BEAUTY, "https://world.openbeautyfacts.org")
        )

        fun normalizeBarcode(raw: String): String {
            return NumberInputUtils.normalizeDigits(raw)
                .trim()
                .replace(Regex("""\s+"""), "")
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }
}
