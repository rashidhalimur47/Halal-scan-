package com.example.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@JsonClass(generateAdapter = true)
data class GeminiProductAnalysis(
    @Json(name = "is_food") val isFood: Boolean,
    @Json(name = "product_name") val productName: String,
    @Json(name = "brand") val brand: String?,
    @Json(name = "ingredients") val ingredients: String,
    @Json(name = "additives") val additives: String?,
    @Json(name = "overall_status") val overallStatus: String, // "HALAL", "HARAM", "MASHBUH", "UNKNOWN"
    @Json(name = "status_summary") val statusSummary: String
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    internal const val PRIMARY_TIMEOUT_MS = 25_000L
    internal const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val MAX_IMAGE_DIMENSION_PX = 1600

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:429|503|504)\b""")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:400|401|403)\b""")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val productAnalysisSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "is_food" to Schema.boolean(description = "True if the product is an edible, cosmetic, or pharmaceutical item with recognizable composition; false if unrecognized or non-ingredient noise."),
                "product_name" to Schema.string(description = "Recognized product name or Unknown if unrecognized"),
                "brand" to Schema.string(description = "Brand name if known", nullable = true),
                "ingredients" to Schema.string(description = "Clean comma-separated list of actual ingredients only"),
                "additives" to Schema.string(description = "Comma-separated E-numbers or additives found", nullable = true),
                "overall_status" to Schema.enumeration(
                    values = listOf("HALAL", "HARAM", "MASHBUH", "UNKNOWN"),
                    description = "Halal verdict; must be UNKNOWN or MASHBUH whenever ingredients are missing, blurry, or unverified."
                ),
                "status_summary" to Schema.string(description = "Brief English Halal ruling summary (1-2 concise sentences)")
            ),
            optionalProperties = listOf("brand", "additives")
        )
    }

    // Lazily constructed per-fiqhSchool model pairs so Firebase.ai is never evaluated eagerly on class load
    private val modelPairsBySchool = ConcurrentHashMap<String, Pair<GenerativeModel, GenerativeModel>>()

    private fun getOrCreateModelPair(fiqhSchool: String): Pair<GenerativeModel, GenerativeModel> {
        val normalizedSchool = fiqhSchool.trim().ifBlank { "Islamic" }
        return modelPairsBySchool.getOrPut(normalizedSchool) {
            val sysInstruction = content { text(buildSystemInstruction(normalizedSchool)) }
            val primary = Firebase.ai.generativeModel(
                modelName = PRIMARY_MODEL,
                generationConfig = createAnalysisConfig(ThinkingLevel.LOW),
                systemInstruction = sysInstruction
            )
            val fallback = Firebase.ai.generativeModel(
                modelName = FALLBACK_MODEL,
                generationConfig = createAnalysisConfig(ThinkingLevel.MINIMAL),
                systemInstruction = sysInstruction
            )
            primary to fallback
        }
    }

    private fun createAnalysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = productAnalysisSchema
        temperature = 0.1f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    internal fun redactUrl(message: String?): String {
        if (message == null) return ""
        return message
            .replace(Regex("(?:api_)?key=[a-zA-Z0-9_.\\-]+"), "key=[REDACTED_API_KEY]")
            .replace(Regex("x-goog-api-key\\s*[:=]\\s*[^\\s,;]+", RegexOption.IGNORE_CASE), "x-goog-api-key=[REDACTED_API_KEY]")
    }

    internal fun isValidBarcodeInput(barcode: String): Boolean {
        return barcode.trim().matches(Regex("^[A-Za-z0-9\\-_.]{4,32}$"))
    }

    internal fun isTransientServerMessage(rawMessage: String?): Boolean {
        val message = rawMessage.orEmpty().lowercase(Locale.ROOT)
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return isTransientServerMessage(e.message)
        }
        return false
    }

    internal suspend fun <T> runWithFallback(
        primaryAttempt: suspend () -> T,
        fallbackAttempt: suspend () -> T,
        isTransient: (Exception) -> Boolean = ::isTransientAiFailure
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { primaryAttempt() }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { fallbackAttempt() }
    }

    private suspend fun generateStructuredJson(
        fiqhSchool: String,
        promptContent: Content
    ): GeminiProductAnalysis {
        val (primary, fallback) = getOrCreateModelPair(fiqhSchool)
        val jsonText = runWithFallback(
            primaryAttempt = { collectStreamText(primary, promptContent) },
            fallbackAttempt = { collectStreamText(fallback, promptContent) }
        )
        if (jsonText.isBlank()) {
            throw Exception("AI service returned an empty response. Please try again.")
        }
        val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
        return adapter.fromJson(jsonText)
            ?: throw Exception("Unable to parse AI analysis result. Please try again.")
    }

    private suspend fun collectStreamText(
        model: GenerativeModel,
        promptContent: Content
    ): String {
        val accumulated = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
            }
        }
        return accumulated.toString()
    }

    internal fun buildSystemInstruction(fiqhSchool: String): String {
        val schoolNote = when (fiqhSchool.trim().lowercase(Locale.ROOT)) {
            "hanafi" -> "Apply Hanafi jurisprudence where relevant (e.g., strict avoidance of all non-fish aquatic animals like shellfish/crustaceans as Makruh Tahrimi/avoided, and all intoxicating alcohol/porcine derivatives as Haram)."
            "shafi'i", "shafii" -> "Apply Shafi'i jurisprudence (seafood generally Halal; Istihala rules applied conservatively for porcine/najis derivatives)."
            "maliki" -> "Apply Maliki jurisprudence (seafood permissible; intoxicants and swine strictly Haram)."
            "hanbali" -> "Apply Hanbali jurisprudence (all intoxicants, swine, and uncertified slaughter strictly Haram)."
            else -> "Apply mainstream universal Islamic Halal dietary guidelines."
        }
        return """
            You are an expert Islamic Halal compliance classifier ($fiqhSchool). $schoolNote
            - Pure plant, synthetic, mineral, dairy (with microbial/plant rennet), and permissible fish: HALAL.
            - Pork, swine derivatives, carmine (E120), blood, intoxicants, added beverage alcohol: HARAM.
            - Unverified animal gelatin, enzymes, rennet, whey without certified microbial/halal origin, unverified E471/E422/emulsifiers/flavorings: MASHBUH.
            - If the product or ingredient list is missing, blurry, incomplete, or uncertain: return overall_status = "UNKNOWN" or "MASHBUH" — NEVER guess "HALAL".
            - Keep status_summary concise (1-2 short sentences).
        """.trimIndent()
    }

    suspend fun lookupAndAnalyzeBarcode(
        barcode: String,
        fiqhSchool: String = "Islamic",
        productName: String? = null,
        brand: String? = null
    ): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val safeBarcode = barcode.trim()
        if (!isValidBarcodeInput(safeBarcode)) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Rejected invalid barcode input before Gemini lookup.")
            return@withContext null
        }

        val safeProductName = productName?.replace(Regex("[\\r\\n]+"), " ")?.trim()?.take(120)
        val safeBrand = brand?.replace(Regex("[\\r\\n]+"), " ")?.trim()?.take(80)

        val prompt = """
            Product barcode: $safeBarcode.
            ${if (!safeProductName.isNullOrBlank()) "Database product name: $safeProductName${if (!safeBrand.isNullOrBlank()) " (Brand: $safeBrand)" else ""}.\n" else ""}
            Identify this product's name, brand, ingredients, and additives, and evaluate its Halal status under $fiqhSchool guidelines.

            CRITICAL ANTI-HALLUCINATION RULE:
            - If you are NOT certain of the exact product and its verified ingredients, set "is_food" to false, "product_name" to "Unknown", "overall_status" to "UNKNOWN", and "status_summary" to "Product unverified. Please scan the ingredients label printed on packaging."
            - NEVER guess "HALAL" when ingredients are unknown.
            - The "ingredients" field must contain ONLY comma-separated actual ingredients (exclude nutrition facts, addresses, weights, slogans).
        """.trimIndent()

        try {
            return@withContext generateStructuredJson(
                fiqhSchool = fiqhSchool,
                promptContent = content { text(prompt) }
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Barcode AI lookup timed out", e)
            throw Exception("AI lookup timed out. Please try scanning the ingredients label directly.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up barcode via Firebase AI: ${redactUrl(e.message)}", e)
            throw Exception(redactUrl(e.message).ifBlank { "AI barcode lookup failed. Please try again." })
        }
    }

    suspend fun analyzeIngredientsText(
        ingredientsText: String,
        category: String = "FOOD",
        fiqhSchool: String = "Islamic"
    ): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val cleanedText = preFilterOcrText(ingredientsText)
        if (cleanedText.isBlank()) return@withContext null

        val prompt = """
            Analyze the following scanned package text for a $category product under $fiqhSchool Islamic guidelines:
            $cleanedText

            RULES:
            1. Isolate and evaluate ONLY formal ingredients and additives (ignore calories, nutrition tables, manufacturer addresses, weights, slogans).
            2. If no clear ingredients list is present, set "is_food" to false, "overall_status" to "UNKNOWN", and "status_summary" to "No ingredients list found in text. Please scan the ingredients clearly."
            3. If any ingredient origin is ambiguous (e.g., unverified gelatin, E471, glycerin, flavorings), classify as "MASHBUH", never "HALAL".
            4. Put ONLY comma-separated actual ingredients in "ingredients".
        """.trimIndent()

        try {
            return@withContext generateStructuredJson(
                fiqhSchool = fiqhSchool,
                promptContent = content { text(prompt) }
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Ingredients text AI analysis timed out", e)
            throw Exception("AI analysis timed out. Showing local rule analysis instead.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing ingredients text via Firebase AI: ${redactUrl(e.message)}", e)
            throw Exception(redactUrl(e.message).ifBlank { "AI text analysis failed." })
        }
    }

    suspend fun analyzeIngredientsImage(
        base64Image: String,
        category: String = "FOOD",
        fiqhSchool: String = "Islamic"
    ): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val bitmap = decodeAndScaleBitmap(base64Image)
            ?: throw Exception("Unable to read the captured image. Please take another clear photo of the ingredients list.")

        val prompt = """
            Analyze this product packaging image for a $category product under $fiqhSchool Islamic guidelines.

            RULES:
            1. Visually locate ONLY the formal ingredients list printed on packaging (ignore nutrition facts, weights, addresses, marketing claims).
            2. If no ingredients list is visible or readable, set "is_food" to false, "overall_status" to "UNKNOWN", and "status_summary" to "No readable ingredients list found on packaging. Please take a clearer photo."
            3. Never guess "HALAL" if the label is blurry, cut off, or ambiguous — return "UNKNOWN" or "MASHBUH".
            4. Put ONLY comma-separated actual ingredients in "ingredients".
        """.trimIndent()

        try {
            val multimodalContent = content {
                image(bitmap)
                text(prompt)
            }
            return@withContext generateStructuredJson(
                fiqhSchool = fiqhSchool,
                promptContent = multimodalContent
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Multimodal AI image analysis timed out", e)
            throw Exception("AI image analysis timed out. Please try again with a closer photo of the ingredients.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing image via Firebase AI: ${redactUrl(e.message)}", e)
            throw Exception(redactUrl(e.message).ifBlank { "Unable to analyze product image." })
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun decodeAndScaleBitmap(base64Image: String): Bitmap? {
        return try {
            val bytes = Base64.decode(base64Image, Base64.DEFAULT)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > MAX_IMAGE_DIMENSION_PX ||
                (boundsOpts.outHeight / sampleSize) > MAX_IMAGE_DIMENSION_PX
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode base64 image for AI analysis", e)
            null
        }
    }

    private fun preFilterOcrText(rawText: String): String {
        if (rawText.isBlank()) return rawText
        val lines = rawText.lines()
        val filteredLines = mutableListOf<String>()
        var foundIngredientsKeyword = false

        for (line in lines) {
            val lower = line.lowercase(Locale.ROOT)
            if (lower.contains("ingredient") || lower.contains("ingredients") || lower.contains("উপাদান") || lower.contains("contains:") || lower.contains("composition")) {
                foundIngredientsKeyword = true
            }
            val isNutritionNoise = lower.contains("kcal") || lower.contains("calories") || lower.contains("protein") ||
                lower.contains("carbohydrate") || lower.contains("fat:") || lower.contains("sodium") ||
                lower.contains("manufactured by") || lower.contains("marketed by") || lower.contains("net weight")

            if (!isNutritionNoise || foundIngredientsKeyword) {
                filteredLines.add(line)
            }
        }
        val cleaned = filteredLines.joinToString("\n")
        return if (cleaned.length > 1500) cleaned.substring(0, 1500) else cleaned
    }
}
