package com.example.data.repository

import com.example.data.local.ECodePrepopulationData
import com.example.data.local.HalalDatabase
import com.example.data.local.entity.ECodeEntity
import com.example.data.local.entity.SavedItemEntity
import com.example.data.local.entity.ScanRecordEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.remote.NetworkClient
import com.example.domain.HalalAnalysisEngine
import com.example.model.ECode
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class HalalRepository(
    private val database: HalalDatabase
) {
    private val eCodeDao = database.eCodeDao()
    private val scanHistoryDao = database.scanHistoryDao()
    private val savedItemDao = database.savedItemDao()
    private val shoppingItemDao = database.shoppingItemDao()

    private val cachedECodesMap = ConcurrentHashMap<String, ECode>()

    init {
        // Pre-fill memory cache from defaults immediately for super-fast offline parsing
        ECodePrepopulationData.initialECodes.forEach {
            cachedECodesMap[it.code] = it
        }
    }

    suspend fun ensureECodesLoaded() = withContext(Dispatchers.IO) {
        val count = eCodeDao.getCount()
        if (count == 0) {
            eCodeDao.insertAll(ECodePrepopulationData.initialECodes.map { ECodeEntity.fromDomain(it) })
        }
    }

    fun getAllECodes(): Flow<List<ECode>> {
        return eCodeDao.getAllECodes().map { entities ->
            if (entities.isEmpty()) {
                ECodePrepopulationData.initialECodes
            } else {
                entities.map { it.toDomain() }
            }
        }
    }

    fun searchECodes(query: String): Flow<List<ECode>> {
        return eCodeDao.searchECodes(query).map { list ->
            if (list.isEmpty() && query.isBlank()) {
                ECodePrepopulationData.initialECodes
            } else if (list.isEmpty()) {
                // Fallback in-memory search
                ECodePrepopulationData.initialECodes.filter {
                    it.code.contains(query, ignoreCase = true) ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
                }
            } else {
                list.map { it.toDomain() }
            }
        }
    }

    fun getECodesByStatus(status: String): Flow<List<ECode>> {
        return eCodeDao.getECodesByStatus(status).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getECode(code: String): ECode? = withContext(Dispatchers.IO) {
        cachedECodesMap[code] ?: eCodeDao.getByCode(code)?.toDomain()
    }

    /**
     * Look up barcode via Offline Verified Database first, then Open Food Facts API with smart multi-tier fallback
     */
    suspend fun fetchAndAnalyzeBarcode(
        barcode: String,
        userProfile: UserProfile,
        category: ProductCategory = ProductCategory.FOOD,
        scanMode: String = "BARCODE"
    ): Result<ProductAnalysisResult> = withContext(Dispatchers.IO) {
        val cleanBarcode = barcode.trim()

        // 1. Check Offline Verified Product Catalog (Instant, High Precision & Fiqh-Verified)
        val offlineMatch = com.example.data.local.OfflineProductDatabase.findByBarcode(cleanBarcode)
        if (offlineMatch != null) {
            val result = com.example.data.local.OfflineProductDatabase.toProductAnalysisResult(offlineMatch, scanMode)
            saveScanHistory(result)
            return@withContext Result.success(result)
        }

        // 2. Fetch from Open Food Facts API
        var apiResult: Result<ProductAnalysisResult>? = null
        try {
            var response = NetworkClient.api.getProductByBarcode(cleanBarcode)
            if (!response.isSuccessful || response.body()?.product == null) {
                // Try alternate format (e.g., UPC-A to EAN-13 or vice versa)
                val alternateBarcode = if (cleanBarcode.length == 12) {
                    "0$cleanBarcode"
                } else if (cleanBarcode.length == 13 && cleanBarcode.startsWith("0")) {
                    cleanBarcode.substring(1)
                } else null

                if (alternateBarcode != null) {
                    val altResponse = NetworkClient.api.getProductByBarcode(alternateBarcode)
                    if (altResponse.isSuccessful && altResponse.body()?.product != null) {
                        response = altResponse
                    }
                }
            }

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val p = body.product
                if (p != null) {
                    val productName = p.productNameEn ?: p.productName ?: p.genericNameEn ?: p.genericName ?: "Product ($cleanBarcode)"
                    val brand = p.brands
                    val rawIngredients = listOfNotNull(
                        p.ingredientsTextEn,
                        p.ingredientsText,
                        p.ingredientsTextFr,
                        p.ingredientsTextDe,
                        p.ingredientsTextAr
                    ).firstOrNull { it.isNotBlank() } ?: ""
                    val imageUrl = p.imageFrontUrl ?: p.imageUrl

                    val additives = p.additivesTags?.joinToString(" ") { it.replace("en:", "") } ?: ""
                    val combinedText = "$rawIngredients $additives".trim()

                    // Check labels for Halal or Vegan certification
                    val labelsText = listOfNotNull(
                        p.labels,
                        p.labelsTags?.joinToString(" ")
                    ).joinToString(" ").lowercase()

                    val isHalalCertified = labelsText.contains("halal") ||
                        labelsText.contains("jakim") ||
                        labelsText.contains("ifanca") ||
                        labelsText.contains("mui") ||
                        labelsText.contains("bpjph") ||
                        labelsText.contains("sanha") ||
                        labelsText.contains("hmc")

                    val isVeganCertified = labelsText.contains("vegan") ||
                        labelsText.contains("vegetarian") ||
                        labelsText.contains("plant-based")

                    val certifier = if (isHalalCertified) {
                        if (labelsText.contains("jakim")) "JAKIM Malaysia Certified"
                        else if (labelsText.contains("ifanca")) "IFANCA USA Certified"
                        else if (labelsText.contains("mui") || labelsText.contains("bpjph")) "MUI / BPJPH Indonesia Certified"
                        else if (labelsText.contains("hmc")) "HMC UK Certified"
                        else if (labelsText.contains("sanha")) "SANHA South Africa Certified"
                        else "Halal Certified (Open Food Facts Labels)"
                    } else if (isVeganCertified) {
                        "Certified Vegan / Vegetarian"
                    } else null

                    val engine = HalalAnalysisEngine(cachedECodesMap)
                    val result = engine.analyze(
                        rawText = if (combinedText.isNotBlank()) combinedText else productName,
                        barcode = cleanBarcode,
                        productName = productName,
                        brand = brand,
                        imageUrl = imageUrl,
                        userProfile = userProfile,
                        scanMode = scanMode,
                        category = category,
                        isCertifiedHalal = isHalalCertified,
                        isCertifiedVegan = isVeganCertified,
                        certifierName = certifier
                    )

                    saveScanHistory(result)
                    apiResult = Result.success(result)
                }
            }
        } catch (e: Exception) {
            Log.e("HalalRepository", "Open Food Facts API lookup failed for $cleanBarcode", e)
        }

        if (apiResult != null) {
            return@withContext apiResult
        }

        // 3. Fallback: Use Gemini API for global lookup and smart food-only filtering
        try {
            val geminiResult = com.example.data.remote.GeminiClient.lookupAndAnalyzeBarcode(cleanBarcode)
            if (geminiResult != null) {
                if (!geminiResult.isFood) {
                    return@withContext Result.failure(
                        Exception(
                            "Sorry, this is not a food product! This scanner is designed to only scan barcodes of food products."
                        )
                    )
                }

                val productName = geminiResult.productName
                val brand = geminiResult.brand
                val rawIngredients = geminiResult.ingredients
                val engine = HalalAnalysisEngine(cachedECodesMap)

                val result = engine.analyze(
                    rawText = if (rawIngredients.isNotBlank()) rawIngredients else productName,
                    barcode = cleanBarcode,
                    productName = productName,
                    brand = brand,
                    imageUrl = null,
                    userProfile = userProfile,
                    scanMode = scanMode,
                    category = category
                )

                val parsedStatus = try {
                    com.example.model.IngredientStatus.valueOf(geminiResult.overallStatus.uppercase())
                } catch (e: Exception) {
                    result.overallStatus
                }

                val finalResult = result.copy(
                    overallStatus = parsedStatus,
                    statusSummary = geminiResult.statusSummary
                )

                saveScanHistory(finalResult)
                return@withContext Result.success(finalResult)
            }
        } catch (e: Exception) {
            Log.e("HalalRepository", "Gemini fallback call failed", e)
        }

        // 4. Default failure message
        Result.failure(
            Exception(
                "Barcode ($cleanBarcode) was not found in the database. Please scan the ingredients list on the packaging using the camera scanner directly."
            )
        )
    }

    /**
     * Analyze raw OCR text from camera (100% offline)
     */
    suspend fun analyzeOcrIngredients(
        ocrText: String,
        userProfile: UserProfile,
        category: ProductCategory = ProductCategory.FOOD,
        scanMode: String = "OCR"
    ): ProductAnalysisResult = withContext(Dispatchers.IO) {
        val engine = HalalAnalysisEngine(cachedECodesMap)
        val defaultName = when (category) {
            ProductCategory.COSMETICS -> "Live OCR Cosmetic Scan"
            ProductCategory.PHARMACEUTICALS -> "Live OCR Medicine Scan"
            ProductCategory.FOOD -> "Live OCR Ingredient Scan"
        }
        val result = engine.analyze(
            rawText = ocrText,
            barcode = null,
            productName = defaultName,
            brand = null,
            imageUrl = null,
            userProfile = userProfile,
            scanMode = scanMode,
            category = category
        )
        if (ocrText.isNotBlank() && ocrText.length > 5) {
            saveScanHistory(result)
        }
        result
    }

    // History & Saved Items
    fun getScanHistory(): Flow<List<ProductAnalysisResult>> {
        return scanHistoryDao.getAllScanHistory().map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun saveScanHistory(result: ProductAnalysisResult) = withContext(Dispatchers.IO) {
        scanHistoryDao.insertScanRecord(ScanRecordEntity.fromDomain(result))
    }

    suspend fun deleteScanHistory(id: Long) = withContext(Dispatchers.IO) {
        scanHistoryDao.deleteScanRecord(id)
    }

    suspend fun clearScanHistory() = withContext(Dispatchers.IO) {
        scanHistoryDao.clearAllHistory()
    }

    fun getSavedItems(): Flow<List<SavedItemEntity>> {
        return savedItemDao.getAllSavedItems()
    }

    fun isSaved(id: String): Flow<Boolean> {
        return savedItemDao.isItemSaved(id)
    }

    suspend fun toggleSaveItem(result: ProductAnalysisResult, isCurrentlySaved: Boolean) = withContext(Dispatchers.IO) {
        val itemId = result.barcode ?: result.productName.hashCode().toString()
        if (isCurrentlySaved) {
            savedItemDao.deleteSavedItem(itemId)
        } else {
            savedItemDao.insertSavedItem(
                SavedItemEntity(
                    id = itemId,
                    productName = result.productName,
                    brand = result.brand,
                    barcode = result.barcode,
                    imageUrl = result.imageUrl,
                    overallStatus = result.overallStatus.name,
                    statusSummary = result.statusSummary
                )
            )
        }
    }

    // Shopping List & Safe Pantry
    fun getAllShoppingItems(): Flow<List<ShoppingItemEntity>> {
        return shoppingItemDao.getAllShoppingItems()
    }

    suspend fun addShoppingItem(item: ShoppingItemEntity) = withContext(Dispatchers.IO) {
        shoppingItemDao.insertItem(item)
    }

    suspend fun addShoppingItems(items: List<ShoppingItemEntity>) = withContext(Dispatchers.IO) {
        shoppingItemDao.insertAll(items)
    }

    suspend fun updateShoppingItemChecked(id: String, isChecked: Boolean) = withContext(Dispatchers.IO) {
        shoppingItemDao.updateCheckedStatus(id, isChecked)
    }

    suspend fun deleteShoppingItem(id: String) = withContext(Dispatchers.IO) {
        shoppingItemDao.deleteItem(id)
    }

    suspend fun clearCompletedShoppingItems() = withContext(Dispatchers.IO) {
        shoppingItemDao.clearCompletedItems()
    }

    suspend fun clearAllShoppingItems() = withContext(Dispatchers.IO) {
        shoppingItemDao.clearAll()
    }
}
