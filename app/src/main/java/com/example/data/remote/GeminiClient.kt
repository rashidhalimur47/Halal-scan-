package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String // Base64 encoded string
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "temperature") val temperature: Double? = null,
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiProductAnalysis(
    @Json(name = "is_food") val isFood: Boolean,
    @Json(name = "product_name") val productName: String,
    @Json(name = "brand") val brand: String?,
    @Json(name = "ingredients") val ingredients: String,
    @Json(name = "additives") val additives: String?,
    @Json(name = "overall_status") val overallStatus: String, // "HALAL", "HARAM", "MASHBUH"
    @Json(name = "status_summary") val statusSummary: String
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: Any
    ): Response<GeminiResponse>
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(NetworkClient.moshi))
        .build()

    val api: GeminiApi = retrofit.create(GeminiApi::class.java)

    private fun buildSystemInstruction(fiqhSchool: String): String {
        return """
            You are a decisive, expert Islamic Halal food compliance AI. Determine Halal status under universal, standard Islamic guidelines (no Madhabs).
            - Plant, synthetic, dairy, mineral, seafood (fish/prawns/crabs): HALAL.
            - Pork, pork-gelatin, blood, intoxicants, added alcohol: HARAM.
            - Animal-derived gelatin, enzymes, emulsifiers (E471/E472) without halal source: MASHBUH (doubtful).
            - Decisive: Do not say unknown if product is widely recognized in training (e.g., Horlicks, Nutella).
            - Extremely Concise: Keep explanations very brief (1-2 short sentences max) to minimize tokens.
        """.trimIndent()
    }

    private fun getApiKey(): String {
        val envKey = System.getenv("GEMINI_API_KEY")
        if (!envKey.isNullOrBlank() && envKey != "MY_GEMINI_API_KEY") {
            return envKey
        }
        val buildKey = BuildConfig.GEMINI_API_KEY
        if (!buildKey.isNullOrBlank() && buildKey != "MY_GEMINI_API_KEY") {
            return buildKey
        }
        throw Exception("GEMINI_API_KEY is missing or configured with a placeholder. Please go to the Secrets panel (the key icon) in the AI Studio sidebar, add 'GEMINI_API_KEY' with your real Gemini API key, and restart the build.")
    }

    suspend fun lookupAndAnalyzeBarcode(
        barcode: String,
        fiqhSchool: String = "Islamic",
        productName: String? = null,
        brand: String? = null
    ): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()

        val prompt = """
            Product barcode: ${barcode.trim()}.
            ${if (!productName.isNullOrBlank()) "The database identified this product name as: $productName${if (!brand.isNullOrBlank()) " (Brand: $brand)" else ""}.\n" else ""}
            Perform a lookup using your vast knowledge base to identify this product's name, brand, ingredients, and additives, and evaluate its overall Halal status under universal Islamic guidelines.
            
            *** CRITICAL ANTI-HALLUCINATION RULE ***
            If you do NOT recognize this barcode or product name, or are NOT 100% certain what ingredients are in it, you MUST set "is_food" to false, "product_name" to "Unknown", "brand" to "Unknown", and "status_summary" to "Product unrecognized by AI. Please take a photo of the ingredients list instead."
            Do NOT hallucinate or guess a product name or ingredients if you don't know it. This is a strict Shariah requirement.
            
            *** STRICT INGREDIENTS ONLY RULE ***
            The "ingredients" field MUST contain ONLY a clean, comma-separated list of actual food/product ingredients (e.g. "Sugar, Wheat Flour, Cocoa Butter, Soy Lecithin").
            It MUST NOT contain any barcode numbers, batch numbers, net weights (like "100g", "150g", "5g"), expiry/manufacturing dates, nutrition facts (like calories, fats, carbs, vitamins), address details, or random non-ingredient numbers.
            
            Return JSON only matching this schema strictly:
            {
              "is_food": true,
              "product_name": "Product Name",
              "brand": "Brand Name",
              "ingredients": "Clean comma-separated list of actual ingredients only",
              "additives": "E-numbers found",
              "overall_status": "HALAL"|"HARAM"|"MASHBUH",
              "status_summary": "English status explanation. Keep under 2 sentences max (saves tokens)."
            }
        """.trimIndent()

        val requestMap = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            ),
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json",
                "temperature" to 0.1,
                "maxOutputTokens" to 200
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(
                    mapOf("text" to buildSystemInstruction("Islamic"))
                )
            )
        )

        try {
            val response = api.generateContent(apiKey, requestMap)
            if (response.isSuccessful && response.body() != null) {
                val responseText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!responseText.isNullOrBlank()) {
                    val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
                    return@withContext adapter.fromJson(responseText)
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Gemini API call failed: ${response.code()} ${response.message()} - Error: $errorBody")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up barcode via Gemini API", e)
        }
        return@withContext null
    }

    suspend fun analyzeIngredientsText(ingredientsText: String, category: String = "FOOD", fiqhSchool: String = "Islamic"): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()

        val prompt = """
            Analyze these ingredients/text for a $category product under universal Islamic guidelines:
            $ingredientsText
            
            *** STRICT INGREDIENTS ONLY RULE ***
            The "ingredients" field MUST contain ONLY a clean, comma-separated list of actual food/product ingredients.
            Do NOT simply copy the raw OCR text. Clean it thoroughly to REMOVE all non-ingredient text, barcode numbers, batch numbers, weights (like "100g", "150g"), expiry dates, nutrition facts, address details, or random numbers.
            
            Return JSON only matching this schema strictly:
            {
              "is_food": true,
              "product_name": "Product Name",
              "brand": "Brand Name",
              "ingredients": "Clean comma-separated list of actual ingredients only",
              "additives": "E-numbers found",
              "overall_status": "HALAL"|"HARAM"|"MASHBUH",
              "status_summary": "English status explanation. Keep under 2 sentences max (saves tokens)."
            }
        """.trimIndent()

        val requestMap = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            ),
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json",
                "temperature" to 0.1,
                "maxOutputTokens" to 200
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(
                    mapOf("text" to buildSystemInstruction("Islamic"))
                )
            )
        )

        try {
            val response = api.generateContent(apiKey, requestMap)
            if (response.isSuccessful && response.body() != null) {
                val responseText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!responseText.isNullOrBlank()) {
                    val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
                    return@withContext adapter.fromJson(responseText)
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Gemini API call failed: ${response.code()} ${response.message()} - Error: $errorBody")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing ingredients text via Gemini API", e)
        }
        return@withContext null
    }

    suspend fun analyzeIngredientsImage(base64Image: String, category: String = "FOOD", fiqhSchool: String = "Islamic"): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()

        val prompt = """
            Analyze this product packaging/ingredients list image for a $category product under universal Islamic guidelines.
            Look at any visible brand name, product name, logo, or ingredients list printed on the packaging to identify the product.
            Then perform a complete Shariah-compliance evaluation under universal Islamic guidelines.
            
            *** STRICT INGREDIENTS ONLY RULE ***
            The "ingredients" field MUST strictly contain ONLY a clean, comma-separated list of the actual ingredients printed on the packaging.
            It MUST NOT contain any barcode numbers, batch numbers, net weights (like "100g", "150g", "5g"), expiry/manufacturing dates, nutrition facts (calories, fats, carbs, vitamins), manufacturer addresses, or random OCR numbers.
            
            Return JSON only matching this schema strictly:
            {
              "is_food": true,
              "product_name": "Product Name",
              "brand": "Brand Name",
              "ingredients": "Clean comma-separated list of actual ingredients only",
              "additives": "Detected E-numbers/additives",
              "overall_status": "HALAL"|"HARAM"|"MASHBUH",
              "status_summary": "English status explanation. Keep under 2 sentences max (saves tokens)."
            }
        """.trimIndent()

        val requestMap = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt),
                        mapOf("inlineData" to mapOf("mimeType" to "image/jpeg", "data" to base64Image))
                    )
                )
            ),
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json",
                "temperature" to 0.1,
                "maxOutputTokens" to 250
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(
                    mapOf("text" to buildSystemInstruction("Islamic"))
                )
            )
        )

        try {
            val response = api.generateContent(apiKey, requestMap)
            if (response.isSuccessful && response.body() != null) {
                val responseText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!responseText.isNullOrBlank()) {
                    val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
                    return@withContext adapter.fromJson(responseText)
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Gemini API call failed: ${response.code()} ${response.message()} - Error: $errorBody")
                throw Exception("Gemini API call failed with code ${response.code()}: $errorBody")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing image via Gemini API", e)
            throw e
        }
        return@withContext null
    }
}
