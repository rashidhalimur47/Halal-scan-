package com.example.data.remote

import com.example.data.remote.dto.UsdaSearchResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface UsdaFoodApi {
    @GET("fdc/v1/foods/search")
    suspend fun searchFoods(
        @Query("query") query: String,
        @Query("dataType") dataType: String = "Branded",
        @Query("pageSize") pageSize: Int = 1,
        @Query("api_key") apiKey: String
    ): Response<UsdaSearchResponseDto>
}
