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
    private val context: android.content.Context,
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

    private fun isOnline(): Boolean {
        val connectivityManager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        if (connectivityManager != null) {
            val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            if (capabilities != null) {
                return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        return false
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
        if (!isOnline()) {
            return@withContext Result.failure(
                Exception("An active internet connection is required for accurate AI analysis. Please enable your internet connection and try again.")
            )
        }

        val cleanBarcode = barcode.trim()

        // 1. Check Offline Verified Product Catalog (Instant, High Precision & Fiqh-Verified)
        val offlineMatch = com.example.data.local.OfflineProductDatabase.findByBarcode(cleanBarcode)
        if (offlineMatch != null) {
            val result = com.example.data.local.OfflineProductDatabase.toProductAnalysisResult(offlineMatch, scanMode)
            saveScanHistory(result)
            return@withContext Result.success(result)
        }

        // 1.5. Check Local History Cache (Zero API/AI requests for repeated scans!)
        val localCachedRecord = scanHistoryDao.getByBarcode(cleanBarcode)
        if (localCachedRecord != null) {
            val result = localCachedRecord.toDomain().copy(scanMode = scanMode, scanTimestamp = System.currentTimeMillis())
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
                    var result = engine.analyze(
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

                    // Hybrid Deep AI Check: Since offline database is limited in keyword count, if the product
                    // is not certified Halal/Vegan, and contains ingredients list, let's trigger a comprehensive
                    // AI scan using GeminiClient to check all scientific terms/additives.
                    if (!isHalalCertified && !isVeganCertified && combinedText.isNotBlank()) {
                        try {
                            val aiResult = com.example.data.remote.GeminiClient.analyzeIngredientsText(
                                combinedText, 
                                category.name,
                                userProfile.fiqhSchool
                            )
                            if (aiResult != null) {
                                val finalStatus = when (aiResult.overallStatus.uppercase()) {
                                    "HARAM" -> com.example.model.IngredientStatus.HARAM
                                    "MASHBUH" -> com.example.model.IngredientStatus.MASHBUH
                                    else -> com.example.model.IngredientStatus.HALAL
                                }
                                result = result.copy(
                                    overallStatus = finalStatus,
                                    statusSummary = aiResult.statusSummary + " [Verified by AI Deep Scan]"
                                )
                            } else {
                                return@withContext Result.failure(
                                    Exception("Failed to connect to the AI server. Please check your internet connection and try again.")
                                )
                            }
                        } catch (e: Exception) {
                            return@withContext Result.failure(
                                Exception("Failed to connect to the AI server. Please check your internet connection and try again.")
                            )
                        }
                    }

                    saveScanHistory(result)
                    apiResult = Result.success(result)
                }
            }
        } catch (e: Exception) {
            Log.e("HalalRepository", "Open Food Facts API lookup failed for $cleanBarcode", e)
            return@withContext Result.failure(
                Exception("Could not look up the product online. Please check your internet connection.")
            )
        }

        if (apiResult != null) {
            return@withContext apiResult
        }

        // 3. Fallback: Prevent LLM Barcode Guessing/Hallucinations. 
        // To avoid any spiritual/religious liability of wrong barcode guessing, we do not let the AI guess product details.
        // Instead, we prompt the user to use the 100% accurate Camera Ingredient Scan mode.
        Result.failure(
            Exception(
                "Product barcode ($cleanBarcode) was not found in our verified database. To ensure 100% accuracy and avoid any doubt, please use the Camera Scan mode to scan the ingredients list printed on the product packaging directly."
            )
        )
    }

    /**
     * Analyze raw OCR text from camera (Strictly online-only AI scan)
     */
    suspend fun analyzeOcrIngredients(
        ocrText: String,
        userProfile: UserProfile,
        category: ProductCategory = ProductCategory.FOOD,
        scanMode: String = "OCR"
    ): ProductAnalysisResult = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            throw Exception("An active internet connection is required for accurate AI analysis. Please enable your internet connection and try again.")
        }

        val cleanOcrText = ocrText.trim()
        if (cleanOcrText.length > 5) {
            val localCachedRecord = scanHistoryDao.getByIngredientsText(cleanOcrText)
            if (localCachedRecord != null) {
                return@withContext localCachedRecord.toDomain().copy(scanMode = scanMode, scanTimestamp = System.currentTimeMillis())
            }
        }

        val engine = HalalAnalysisEngine(cachedECodesMap)
        val defaultName = when (category) {
            ProductCategory.COSMETICS -> "Live OCR Cosmetic Scan"
            ProductCategory.PHARMACEUTICALS -> "Live OCR Medicine Scan"
            ProductCategory.FOOD -> "Live OCR Ingredient Scan"
        }
        var result = engine.analyze(
            rawText = ocrText,
            barcode = null,
            productName = defaultName,
            brand = null,
            imageUrl = null,
            userProfile = userProfile,
            scanMode = scanMode,
            category = category
        )

        // Run deep AI scan for OCR text to ensure zero missed ingredients/additives if online
        if (ocrText.isNotBlank() && ocrText.length > 5) {
            try {
                val aiResult = com.example.data.remote.GeminiClient.analyzeIngredientsText(
                    ocrText, 
                    category.name,
                    userProfile.fiqhSchool
                )
                if (aiResult != null) {
                    val finalStatus = when (aiResult.overallStatus.uppercase()) {
                        "HARAM" -> com.example.model.IngredientStatus.HARAM
                        "MASHBUH" -> com.example.model.IngredientStatus.MASHBUH
                        else -> com.example.model.IngredientStatus.HALAL
                    }
                    result = result.copy(
                        overallStatus = finalStatus,
                        statusSummary = aiResult.statusSummary + " [Verified by AI Deep Scan]"
                    )
                } else {
                    throw Exception("Failed to connect to the AI server. Please check your internet connection and try again.")
                }
            } catch (e: Exception) {
                Log.e("HalalRepository", "OCR AI Deep Scan failed.", e)
                throw Exception(e.message ?: "Failed to connect to the AI server. Please check your internet connection and try again.")
            }
            saveScanHistory(result)
        } else {
            throw Exception("Ingredients list could not be read. Please capture a clear photo with sufficient lighting.")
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
