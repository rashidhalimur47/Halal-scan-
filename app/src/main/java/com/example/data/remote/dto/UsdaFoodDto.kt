package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UsdaSearchResponseDto(
    @Json(name = "totalHits") val totalHits: Int? = null,
    @Json(name = "foods") val foods: List<UsdaFoodItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class UsdaFoodItemDto(
    @Json(name = "fdcId") val fdcId: Long? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "brandOwner") val brandOwner: String? = null,
    @Json(name = "brandName") val brandName: String? = null,
    @Json(name = "ingredients") val ingredients: String? = null,
    @Json(name = "gtinUpc") val gtinUpc: String? = null,
    @Json(name = "packageWeight") val packageWeight: String? = null,
    @Json(name = "marketCountry") val marketCountry: String? = null
)
