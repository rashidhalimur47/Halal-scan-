package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.remote.NetworkClient
import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types

@JsonClass(generateAdapter = true)
data class StoredIngredientDto(
    val name: String,
    val status: String,
    val reason: String,
    val isECode: Boolean = false,
    val subCategoryName: String? = null
)

@JsonClass(generateAdapter = true)
data class StoredECodeDto(
    val code: String,
    val name: String,
    val status: String,
    val category: String,
    val source: String,
    val description: String,
    val commonIn: String = ""
)

@Entity(tableName = "scan_history")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String?,
    val productName: String,
    val brand: String?,
    val imageUrl: String?,
    val rawIngredientsText: String,
    val overallStatus: String, // "HALAL", "HARAM", "MASHBUH", "UNKNOWN"
    val statusSummary: String,
    val detectedHaramJson: String,
    val detectedMashbuhJson: String,
    val allergenAlertsJson: String,
    val scanTimestamp: Long,
    val scanMode: String,
    val isCertifiedHalal: Boolean = false,
    val certifierBadge: String? = null,
    val detectedIngredientsJson: String = "",
    val detectedECodesJson: String = "",
    val lifestyleAlertsJson: String = "",
    val islamicScholarlyNote: String? = null,
    val category: String = "FOOD",
    val categoryAdvisory: String? = null
) {
    fun toDomain(): ProductAnalysisResult {
        val statusEnum = parseStatus(overallStatus)
        val categoryEnum = try {
            ProductCategory.valueOf(category)
        } catch (_: Exception) {
            ProductCategory.FOOD
        }

        val decodedIngredients = decodeIngredients(detectedIngredientsJson)
        val decodedECodes = decodeECodes(detectedECodesJson)
        val allergenList = decodeStringList(allergenAlertsJson)
        val lifestyleList = decodeStringList(lifestyleAlertsJson)

        val haramCount = if (decodedIngredients.isNotEmpty()) {
            decodedIngredients.count { it.status == IngredientStatus.HARAM }
        } else {
            decodeStringList(detectedHaramJson).size
        }
        val mashbuhCount = if (decodedIngredients.isNotEmpty()) {
            decodedIngredients.count { it.status == IngredientStatus.MASHBUH }
        } else {
            decodeStringList(detectedMashbuhJson).size
        }
        val halalCount = decodedIngredients.count { it.status == IngredientStatus.HALAL }

        return ProductAnalysisResult(
            barcode = barcode,
            productName = productName,
            brand = brand,
            imageUrl = imageUrl,
            rawIngredientsText = rawIngredientsText,
            overallStatus = statusEnum,
            statusSummary = statusSummary,
            detectedIngredients = decodedIngredients,
            detectedECodes = decodedECodes,
            haramCount = haramCount,
            mashbuhCount = mashbuhCount,
            halalCount = halalCount,
            allergenAlerts = allergenList,
            lifestyleAlerts = lifestyleList,
            category = categoryEnum,
            categoryAdvisory = categoryAdvisory,
            islamicScholarlyNote = islamicScholarlyNote,
            certifierBadge = certifierBadge,
            scanTimestamp = scanTimestamp,
            scanMode = scanMode
        )
    }

    companion object {
        private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
        private val ingredientListType = Types.newParameterizedType(List::class.java, StoredIngredientDto::class.java)
        private val eCodeListType = Types.newParameterizedType(List::class.java, StoredECodeDto::class.java)

        private fun parseStatus(raw: String): IngredientStatus {
            return try {
                IngredientStatus.valueOf(raw)
            } catch (_: Exception) {
                IngredientStatus.UNKNOWN
            }
        }

        private fun encodeStringList(items: List<String>): String {
            if (items.isEmpty()) return ""
            return NetworkClient.moshi.adapter<List<String>>(stringListType).toJson(items)
        }

        private fun decodeStringList(raw: String): List<String> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return emptyList()
            if (trimmed.startsWith("[")) {
                try {
                    return NetworkClient.moshi.adapter<List<String>>(stringListType).fromJson(trimmed).orEmpty()
                } catch (_: Exception) {
                    // Fall through to legacy delimiter support
                }
            }
            return trimmed.split("||").filter { it.isNotBlank() }
        }

        private fun encodeIngredients(items: List<DetectedIngredient>): String {
            if (items.isEmpty()) return ""
            val dtos = items.map {
                StoredIngredientDto(
                    name = it.name,
                    status = it.status.name,
                    reason = it.reason,
                    isECode = it.isECode,
                    subCategoryName = it.subCategoryName
                )
            }
            return NetworkClient.moshi.adapter<List<StoredIngredientDto>>(ingredientListType).toJson(dtos)
        }

        private fun decodeIngredients(raw: String): List<DetectedIngredient> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
            return try {
                NetworkClient.moshi.adapter<List<StoredIngredientDto>>(ingredientListType)
                    .fromJson(trimmed)
                    .orEmpty()
                    .map {
                        DetectedIngredient(
                            name = it.name,
                            status = parseStatus(it.status),
                            reason = it.reason,
                            isECode = it.isECode,
                            subCategoryName = it.subCategoryName
                        )
                    }
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun encodeECodes(items: List<ECode>): String {
            if (items.isEmpty()) return ""
            val dtos = items.map {
                StoredECodeDto(
                    code = it.code,
                    name = it.name,
                    status = it.status.name,
                    category = it.category,
                    source = it.source,
                    description = it.description,
                    commonIn = it.commonIn
                )
            }
            return NetworkClient.moshi.adapter<List<StoredECodeDto>>(eCodeListType).toJson(dtos)
        }

        private fun decodeECodes(raw: String): List<ECode> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
            return try {
                NetworkClient.moshi.adapter<List<StoredECodeDto>>(eCodeListType)
                    .fromJson(trimmed)
                    .orEmpty()
                    .map {
                        ECode(
                            code = it.code,
                            name = it.name,
                            status = parseStatus(it.status),
                            category = it.category,
                            source = it.source,
                            description = it.description,
                            commonIn = it.commonIn
                        )
                    }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun fromDomain(result: ProductAnalysisResult): ScanRecordEntity {
            val harams = encodeStringList(
                result.detectedIngredients.filter { it.status == IngredientStatus.HARAM }.map { it.name }
            )
            val mashbuhs = encodeStringList(
                result.detectedIngredients.filter { it.status == IngredientStatus.MASHBUH }.map { it.name }
            )
            val allergens = encodeStringList(result.allergenAlerts)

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
                scanMode = result.scanMode,
                isCertifiedHalal = !result.certifierBadge.isNullOrBlank(),
                certifierBadge = result.certifierBadge,
                detectedIngredientsJson = encodeIngredients(result.detectedIngredients),
                detectedECodesJson = encodeECodes(result.detectedECodes),
                lifestyleAlertsJson = encodeStringList(result.lifestyleAlerts),
                islamicScholarlyNote = result.islamicScholarlyNote,
                category = result.category.name,
                categoryAdvisory = result.categoryAdvisory
            )
        }
    }
}
