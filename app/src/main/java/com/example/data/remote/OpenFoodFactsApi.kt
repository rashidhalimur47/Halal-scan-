package com.example.data.remote

import com.example.data.remote.dto.ProductResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenFoodFactsApi {

    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "product_name,product_name_en,generic_name,generic_name_en,brands,ingredients_text,ingredients_text_en,ingredients_text_fr,ingredients_text_de,ingredients_text_ar,additives_tags,labels_tags,labels,categories_tags,ingredients_analysis_tags,image_front_url,image_url,allergens_tags,traces_tags"
    ): Response<ProductResponseDto>
}
