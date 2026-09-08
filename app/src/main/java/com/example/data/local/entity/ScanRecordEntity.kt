package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult

@Entity(tableName = "scan_history")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String?,
    val productName: String,
    val brand: String?,
    val imageUrl: String?,
    val rawIngredientsText: String,
    val overallStatus: String, // "HALAL", "HARAM", "MASHBUH"
    val statusSummary: String,
    val detectedHaramJson: String, // comma or json formatted string
    val detectedMashbuhJson: String,
    val allergenAlertsJson: String,
    val scanTimestamp: Long,
    val scanMode: String
) {
    fun toDomain(): ProductAnalysisResult {
        val statusEnum = try {
            IngredientStatus.valueOf(overallStatus)
        } catch (_: Exception) {
            IngredientStatus.UNKNOWN
        }
        val haramList = if (detectedHaramJson.isBlank()) emptyList() else detectedHaramJson.split("||").filter { it.isNotBlank() }
        val mashbuhList = if (detectedMashbuhJson.isBlank()) emptyList() else detectedMashbuhJson.split("||").filter { it.isNotBlank() }
        val allergenList = if (allergenAlertsJson.isBlank()) emptyList() else allergenAlertsJson.split("||").filter { it.isNotBlank() }

        return ProductAnalysisResult(
            barcode = barcode,
            productName = productName,
            brand = brand,
            imageUrl = imageUrl,
            rawIngredientsText = rawIngredientsText,
            overallStatus = statusEnum,
            statusSummary = statusSummary,
            haramCount = haramList.size,
            mashbuhCount = mashbuhList.size,
            allergenAlerts = allergenList,
            scanTimestamp = scanTimestamp,
            scanMode = scanMode
        )
    }

    companion object {
        fun fromDomain(result: ProductAnalysisResult): ScanRecordEntity {
            val harams = result.detectedIngredients.filter { it.status == IngredientStatus.HARAM }.map { it.name }.joinToString("||")
            val mashbuhs = result.detectedIngredients.filter { it.status == IngredientStatus.MASHBUH }.map { it.name }.joinToString("||")
            val allergens = result.allergenAlerts.joinToString("||")

            return ScanRecordEntity(
                barcode = result.barcode,
                productName = result.productName,
                brand = result.brand,
                imageUrl = result.imageUrl,
                rawIngredientsText = result.rawIngredientsText,
                overallStatus = result.overallStatus.name,
                statusSummary = result.statusSummary,
                detectedHaramJson = harams,
                detectedMashbuhJson = mashbuhs,
                allergenAlertsJson = allergens,
                scanTimestamp = result.scanTimestamp,
                scanMode = result.scanMode
            )
        }
    }
}
