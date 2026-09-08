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
    @Json(name = "temperature") val temperature: Double? = null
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

    suspend fun lookupAndAnalyzeBarcode(barcode: String): GeminiProductAnalysis? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured or is a placeholder.")
            return@withContext null
        }

        val prompt = """
            You are a global food database and Halal food analysis expert.
            Search your knowledge base and find the product details with barcode: $barcode.
            You must determine:
            1. Is this a food product? (True if it is a food, beverage, snack, confection, ingredient used in food, or edible item. False if it is a book, electronics, toy, clothing, non-food item, cosmetic, or medicine).
            2. What is the product name?
            3. What is the brand?
            4. What is the ingredients list?
            5. What are the food additives (E-numbers / INS-numbers)?
            6. Based on the ingredients, what is the Halal status (HALAL, HARAM, or MASHBUH)?
            7. Explain the reason in English.

            Please return a JSON object with the following fields:
            {
              "is_food": boolean,
              "product_name": "...",
              "brand": "...",
              "ingredients": "...",
              "additives": "...",
              "overall_status": "HALAL" | "HARAM" | "MASHBUH",
              "status_summary": "Detailed explanation of the ingredients and Halal status in English"
            }
            Do not include any other text outside of the JSON object.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2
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
}
