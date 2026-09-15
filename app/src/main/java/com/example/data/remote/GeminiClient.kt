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
    @Json(name = "text") val text: String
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
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(NetworkClient.moshi))
        .build()

    val api: GeminiApi = retrofit.create(GeminiApi::class.java)

    suspend fun lookupAndAnalyzeBarcode(barcode: String, fiqhSchool: String = "Hanafi"): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured or is a placeholder.")
            return@withContext null
        }

        val prompt = """
            Product barcode: $barcode. Fiqh: $fiqhSchool.
            Find product details, ingredients, additives and evaluate overall Halal status under $fiqhSchool rulings:
            - Hanafi: Seafood except fish (prawns, crabs, lobsters, oysters, octopus, squid, clams, etc.) and E120 (Carmine) are HARAM. Animal enzymes/gelatin without certified Halal slaughter are HARAM.
            - Shafi'i: All sea creatures are HALAL. E120 is HARAM/MASHBUH depending on source.
            - Maliki/Hanbali: Sea creatures and E120 are generally HALAL.
            
            Return JSON only (strictly keep status_summary under 2 sentences in English, focusing purely on $fiqhSchool ruling):
            {
              "is_food": boolean,
              "product_name": "...",
              "brand": "...",
              "ingredients": "...",
              "additives": "E-numbers found",
              "overall_status": "HALAL"|"HARAM"|"MASHBUH",
              "status_summary": "English status explanation under $fiqhSchool."
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.1,
                maxOutputTokens = 350
            )
        )

        try {
            val response = api.generateContent(apiKey, request)
            if (response.isSuccessful && response.body() != null) {
                val responseText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!responseText.isNullOrBlank()) {
                    val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
                    return@withContext adapter.fromJson(responseText)
                }
            } else {
                Log.e(TAG, "Gemini API call failed: ${response.code()} ${response.message()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up barcode via Gemini API", e)
        }
        return@withContext null
    }

    suspend fun analyzeIngredientsText(ingredientsText: String, category: String = "FOOD", fiqhSchool: String = "Hanafi"): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured or is a placeholder.")
            return@withContext null
        }

        val prompt = """
            Analyze these ingredients for a $category product under $fiqhSchool Fiqh rulings:
            $ingredientsText
            
            Evaluate all additives and ingredients based on $fiqhSchool:
            - Hanafi: Seafood except fish (prawns, crabs, lobsters, etc.) and E120 (Carmine) are HARAM. Animal enzymes/gelatin without certified Halal slaughter are HARAM.
            - Shafi'i: All sea creatures are HALAL. E120 is HARAM/MASHBUH depending on source.
            - Maliki/Hanbali: Sea creatures and E120 are generally HALAL.
            
            Status must be:
            - "HALAL": pure plant/synthetic/certified.
            - "HARAM": known pork/non-dhabihah animal derivatives/non-fish seafood if Hanafi/alcohol.
            - "MASHBUH": doubtful emulsifiers E471/E472, enzymes, or gelatin of unknown source.

            Return JSON only (strictly keep status_summary under 2 sentences in English, focusing purely on $fiqhSchool ruling):
            {
              "is_food": true,
              "product_name": "Analyzed Product",
              "brand": "AI Evaluated",
              "ingredients": "$ingredientsText",
              "additives": "E-numbers found",
              "overall_status": "HALAL"|"HARAM"|"MASHBUH",
              "status_summary": "English status explanation under $fiqhSchool."
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.1,
                maxOutputTokens = 350
            )
        )

        try {
            val response = api.generateContent(apiKey, request)
            if (response.isSuccessful && response.body() != null) {
                val responseText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!responseText.isNullOrBlank()) {
                    val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
                    return@withContext adapter.fromJson(responseText)
                }
            } else {
                Log.e(TAG, "Gemini API call failed: ${response.code()} ${response.message()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing ingredients via Gemini API", e)
        }
        return@withContext null
    }
}
