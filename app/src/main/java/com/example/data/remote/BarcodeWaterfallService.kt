package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WaterfallProductResult(
    val barcode: String,
    val productName: String,
    val brand: String?,
    val rawIngredients: String,
    val imageUrl: String?,
    val isCertifiedHalal: Boolean = false,
    val isCertifiedVegan: Boolean = false,
    val certifierName: String? = null,
    val dataSource: String, // "Open Food Facts" or "USDA FoodData Central"
    val tierLevel: Int // 1 or 2
)

/**
 * High-performance barcode resolution engine.
 * Exclusively queries:
 * 1. Open Food Facts API (Global, Free, Community verified)
 * 2. USDA FoodData Central API (US/International Branded Foods, USDA_API_KEY / DEMO_KEY)
 */
class BarcodeWaterfallService(
    private val networkClient: NetworkClient = NetworkClient
) {
    companion object {
        private const val TAG = "BarcodeWaterfall"
        private val VALID_BARCODE_REGEX = Regex("^[A-Za-z0-9\\-_.]{4,32}$")
        private val NEGATIVE_HALAL_REGEX = Regex("""\b(not[\s_-]?halal|non[\s_-]?halal|no[\s_-]?halal|without[\s_-]?halal|haram|contains[\s_-]?pork|contains[\s_-]?alcohol)\b""")
        private val NEGATIVE_VEGAN_REGEX = Regex("""\b(not[\s_-]?vegan|non[\s_-]?vegan|not[\s_-]?vegetarian|non[\s_-]?vegetarian)\b""")
        private val POSITIVE_HALAL_REGEX = Regex("""\b(halal|certified[\s_-]?halal|halal[\s_-]?certified|jakim|ifanca|bpjph|lppom[\s_-]?mui|mui|hmc|sanha|muis|hfce|gimdes)\b""")
        private val POSITIVE_VEGAN_REGEX = Regex("""\b(vegan|vegetarian|plant[\s_-]?based)\b""")

        internal data class OffLabelMatch(
            val isCertifiedHalal: Boolean,
            val isCertifiedVegan: Boolean,
            val certifierName: String?
        )

        internal fun parseOpenFoodFactsLabels(
            labels: String?,
            labelsTags: List<String>?
        ): OffLabelMatch {
            val normalizedTokens = buildList {
                labelsTags.orEmpty().forEach { tag ->
                    val cleaned = tag.lowercase()
                        .replace(Regex("^[a-z]{2,3}:"), "")
                        .trim()
                    if (cleaned.isNotEmpty()) add(cleaned)
                }
                labels.orEmpty()
                    .split(',', ';', '/')
                    .map { it.lowercase().trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { add(it) }
            }

            if (normalizedTokens.isEmpty()) {
                return OffLabelMatch(isCertifiedHalal = false, isCertifiedVegan = false, certifierName = null)
            }

            val hasNegativeHalal = normalizedTokens.any { NEGATIVE_HALAL_REGEX.containsMatchIn(it) }
            val positiveHalalTokens = if (hasNegativeHalal) {
                emptyList()
            } else {
                normalizedTokens.filter { POSITIVE_HALAL_REGEX.containsMatchIn(it) }
            }
            val isHalal = !hasNegativeHalal && positiveHalalTokens.isNotEmpty()

            val hasNegativeVegan = normalizedTokens.any { NEGATIVE_VEGAN_REGEX.containsMatchIn(it) }
            val isVegan = !hasNegativeVegan && normalizedTokens.any { POSITIVE_VEGAN_REGEX.containsMatchIn(it) }

            val joinedPositive = positiveHalalTokens.joinToString(" ")
            val certifier = if (isHalal) {
                when {
                    Regex("""\bjakim\b""").containsMatchIn(joinedPositive) -> "JAKIM Malaysia Certified (Community Label)"
                    Regex("""\bifanca\b""").containsMatchIn(joinedPositive) -> "IFANCA USA Certified (Community Label)"
                    Regex("""\b(lppom[\s_-]?mui|mui|bpjph)\b""").containsMatchIn(joinedPositive) -> "MUI / BPJPH Indonesia Certified (Community Label)"
                    Regex("""\bhmc\b""").containsMatchIn(joinedPositive) -> "HMC UK Certified (Community Label)"
                    Regex("""\bsanha\b""").containsMatchIn(joinedPositive) -> "SANHA South Africa Certified (Community Label)"
                    Regex("""\bmuis\b""").containsMatchIn(joinedPositive) -> "MUIS Singapore Certified (Community Label)"
                    else -> "Halal Certified (Open Food Facts Community Label)"
                }
            } else if (isVegan) {
                "Certified Vegan / Vegetarian (Community Label)"
            } else {
                null
            }

            return OffLabelMatch(
                isCertifiedHalal = isHalal,
                isCertifiedVegan = isVegan,
                certifierName = certifier
            )
        }
    }

    suspend fun resolveBarcode(barcode: String): WaterfallProductResult? = withContext(Dispatchers.IO) {
        val cleanBarcode = barcode.trim()
        if (!cleanBarcode.matches(VALID_BARCODE_REGEX)) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Rejected invalid barcode query.")
            return@withContext null
        }

        // Tier 1: Open Food Facts API (100% Free, Global, Detailed)
        val tier1Result = tryTier1OpenFoodFacts(cleanBarcode)
        if (tier1Result != null) {
            if (BuildConfig.DEBUG) Log.d(TAG, "Tier 1 (Open Food Facts) found: ${tier1Result.productName}")
            return@withContext tier1Result
        }

        // Tier 2: USDA FoodData Central (Free US/International Branded Foods)
        val tier2Result = tryTier2UsdaFoodData(cleanBarcode)
        if (tier2Result != null) {
            if (BuildConfig.DEBUG) Log.d(TAG, "Tier 2 (USDA FoodData Central) found: ${tier2Result.productName}")
            return@withContext tier2Result
        }

        if (BuildConfig.DEBUG) Log.w(TAG, "Barcode $cleanBarcode not found in Open Food Facts or USDA FoodData Central.")
        null
    }

    private suspend fun tryTier1OpenFoodFacts(barcode: String): WaterfallProductResult? {
        try {
            var response = networkClient.api.getProductByBarcode(barcode)
            if (!response.isSuccessful || response.body()?.product == null) {
                // Try alternate barcode length (UPC-A to EAN-13 or vice-versa)
                val alt = if (barcode.length == 12) "0$barcode"
                else if (barcode.length == 13 && barcode.startsWith("0")) barcode.substring(1)
                else null
                if (alt != null) {
                    val altResponse = networkClient.api.getProductByBarcode(alt)
                    if (altResponse.isSuccessful && altResponse.body()?.product != null) {
                        response = altResponse
                    }
                }
            }

            if (response.isSuccessful && response.body() != null) {
                val p = response.body()?.product
                if (p != null) {
                    val name = p.productNameEn ?: p.productName ?: p.genericNameEn ?: p.genericName
                    val brand = p.brands
                    val rawIngredients = listOfNotNull(
                        p.ingredientsTextEn,
                        p.ingredientsText,
                        p.ingredientsTextFr,
                        p.ingredientsTextDe,
                        p.ingredientsTextAr
                    ).firstOrNull { it.isNotBlank() } ?: ""
                    val additives = p.additivesTags?.joinToString(", ") {
                        it.replace(Regex("^[a-z]{2,3}:"), "")
                    } ?: ""
                    val combinedIngredients = listOf(rawIngredients.trim(), additives.trim())
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                    val imageUrl = p.imageFrontUrl ?: p.imageUrl

                    val labelMatch = parseOpenFoodFactsLabels(p.labels, p.labelsTags)
                    val isHalal = labelMatch.isCertifiedHalal
                    val isVegan = labelMatch.isCertifiedVegan
                    val certifier = labelMatch.certifierName

                    if (!name.isNullOrBlank() || combinedIngredients.isNotBlank()) {
                        return WaterfallProductResult(
                            barcode = barcode,
                            productName = name ?: "Product ($barcode)",
                            brand = brand,
                            rawIngredients = combinedIngredients,
                            imageUrl = imageUrl,
                            isCertifiedHalal = isHalal,
                            isCertifiedVegan = isVegan,
                            certifierName = certifier,
                            dataSource = "Open Food Facts",
                            tierLevel = 1
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Tier 1 (Open Food Facts) lookup exception: ${e.message}")
        }
        return null
    }

    private suspend fun tryTier2UsdaFoodData(barcode: String): WaterfallProductResult? {
        try {
            val apiKey = try {
                val key = BuildConfig.USDA_API_KEY.trim('"', ' ')
                if (key.isBlank() || key.startsWith("MY_")) "DEMO_KEY" else key
            } catch (e: Throwable) {
                "DEMO_KEY"
            }

            val response = networkClient.usdaApi.searchFoods(
                query = barcode,
                dataType = "Branded",
                pageSize = 1,
                apiKey = apiKey
            )

            if (response.isSuccessful && response.body() != null) {
                val foods = response.body()?.foods
                val food = foods?.firstOrNull()
                if (food != null && !food.description.isNullOrBlank()) {
                    val rawIngredients = food.ingredients.orEmpty().trim()
                    val brand = food.brandName ?: food.brandOwner
                    return WaterfallProductResult(
                        barcode = barcode,
                        productName = food.description,
                        brand = brand,
                        rawIngredients = rawIngredients,
                        imageUrl = null,
                        dataSource = "USDA FoodData Central",
                        tierLevel = 2
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Tier 2 (USDA FoodData) lookup exception: ${e.message}")
        }
        return null
    }
}
