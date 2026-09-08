package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ProductResponseDto(
    @Json(name = "status") val status: Int? = null,
    @Json(name = "status_verbose") val statusVerbose: String? = null,
    @Json(name = "code") val code: String? = null,
    @Json(name = "product") val product: ProductDto? = null
)

@JsonClass(generateAdapter = true)
data class ProductDto(
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "product_name_en") val productNameEn: String? = null,
    @Json(name = "generic_name") val genericName: String? = null,
    @Json(name = "generic_name_en") val genericNameEn: String? = null,
    @Json(name = "brands") val brands: String? = null,
    @Json(name = "ingredients_text") val ingredientsText: String? = null,
    @Json(name = "ingredients_text_en") val ingredientsTextEn: String? = null,
    @Json(name = "ingredients_text_fr") val ingredientsTextFr: String? = null,
    @Json(name = "ingredients_text_de") val ingredientsTextDe: String? = null,
    @Json(name = "ingredients_text_ar") val ingredientsTextAr: String? = null,
    @Json(name = "additives_tags") val additivesTags: List<String>? = null,
    @Json(name = "labels_tags") val labelsTags: List<String>? = null,
    @Json(name = "labels") val labels: String? = null,
    @Json(name = "categories_tags") val categoriesTags: List<String>? = null,
    @Json(name = "ingredients_analysis_tags") val ingredientsAnalysisTags: List<String>? = null,
    @Json(name = "image_front_url") val imageFrontUrl: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "allergens_tags") val allergensTags: List<String>? = null,
    @Json(name = "traces_tags") val tracesTags: List<String>? = null
)
