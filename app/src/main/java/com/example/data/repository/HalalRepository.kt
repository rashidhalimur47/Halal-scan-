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

                    // Step 2: Automated Live AI Barcode Lookup Fallback if ingredients list is empty or classified as UNKNOWN
                    val isPlaceholderName = productName.startsWith("Product (") || productName.equals("Unknown", ignoreCase = true)
                    var aiSucceeded = false

                    if ((combinedText.isBlank() || result.overallStatus == com.example.model.IngredientStatus.UNKNOWN) && !isHalalCertified && !isVeganCertified) {
                        if (isPlaceholderName) {
                            return@withContext Result.failure(
                                Exception("We do not know whether this product is Halal, Haram, or Mashbuh. No ingredients were found in the database and the correct product name could not be identified. To be 100% safe, please capture a clear photo of the ingredients list on the packaging instead.")
                            )
                        } else {
                            try {
                                Log.d("HalalRepository", "Product ingredients are blank but has valid name: $productName. Initiating automated AI lookup fallback.")
                                val aiResult = analyzeBarcodeWithAi(
                                    barcode = cleanBarcode,
                                    userProfile = userProfile,
                                    category = category,
                                    productName = productName,
                                    brand = brand
                                )
                                if (aiResult != null && !aiResult.productName.startsWith("Product (") && !aiResult.productName.equals("Unknown", ignoreCase = true)) {
                                    result = aiResult
                                    aiSucceeded = true
                                } else {
                                    return@withContext Result.failure(
                                        Exception("We do not know whether this product is Halal, Haram, or Mashbuh. The AI could not recognize this specific product or brand. To be 100% safe, please capture a clear photo of the ingredients list on the packaging instead.")
                                    )
                                }
                            } catch (e: Exception) {
                                Log.e("HalalRepository", "Automated AI barcode lookup fallback failed", e)
                                return@withContext Result.failure(
                                    Exception("We do not know whether this product is Halal, Haram, or Mashbuh. The AI could not recognize this specific product or brand. To be 100% safe, please capture a clear photo of the ingredients list on the packaging instead.")
                                )
                            }
                        }
                    }

                    // Strict protection: If ingredients list is empty AND the product is not Halal/Vegan certified AND we didn't succeed with AI lookup,
                    // DO NOT declare the product Halal based on local analysis of a blank ingredients list/placeholder name!
                    if (combinedText.isBlank() && !isHalalCertified && !isVeganCertified && !aiSucceeded) {
                        return@withContext Result.failure(
                            Exception("We do not know whether this product is Halal, Haram, or Mashbuh. Please capture a clear photo of the ingredients list on the packaging to analyze its ingredients directly.")
                        )
                    }

                    // Hybrid Deep AI Check: Since offline database is limited in keyword count, if the product
                    // is not certified Halal/Vegan, contains ingredients list, and is not already verified by lookup, let's trigger a comprehensive
                    // AI scan using GeminiClient to check all scientific terms/additives.
                    if (!isHalalCertified && !isVeganCertified && combinedText.isNotBlank() && result.overallStatus != com.example.model.IngredientStatus.UNKNOWN) {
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
                                Log.w("HalalRepository", "AI deep scan returned null; falling back to local analysis.")
                            }
                        } catch (e: Exception) {
                            Log.e("HalalRepository", "AI deep scan failed, falling back to local analysis", e)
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
     * Analyze product using direct multimodal image input via Gemini (Zero ML Kit reliance!)
     */
    suspend fun analyzeImageMultimodal(
        base64Image: String,
        userProfile: UserProfile,
        category: ProductCategory = ProductCategory.FOOD,
        scanMode: String = "CAMERA_AI"
    ): ProductAnalysisResult = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            throw Exception("An active internet connection is required for accurate AI analysis. Please enable your internet connection and try again.")
        }

        try {
            val aiResult = com.example.data.remote.GeminiClient.analyzeIngredientsImage(
                base64Image,
                category.name,
                userProfile.fiqhSchool
            )
            if (aiResult != null) {
                val finalStatus = when (aiResult.overallStatus.uppercase()) {
                    "HARAM" -> com.example.model.IngredientStatus.HARAM
                    "MASHBUH" -> com.example.model.IngredientStatus.MASHBUH
                    else -> com.example.model.IngredientStatus.HALAL
                }
                
                val engine = HalalAnalysisEngine(cachedECodesMap)
                val defaultResult = engine.analyze(
                    rawText = aiResult.ingredients,
                    barcode = null,
                    productName = aiResult.productName,
                    brand = aiResult.brand,
                    imageUrl = null,
                    userProfile = userProfile,
                    scanMode = scanMode,
                    category = category
                )
                
                val result = defaultResult.copy(
                    productName = aiResult.productName,
                    brand = aiResult.brand ?: "Brand Unknown",
                    overallStatus = finalStatus,
                    statusSummary = aiResult.statusSummary + " [Direct AI Vision Analysis]"
                )
                
                saveScanHistory(result)
                result
            } else {
                throw Exception("Failed to analyze image with AI. Please ensure the ingredients list and product packaging are clearly visible and try again.")
            }
        } catch (e: Exception) {
            Log.e("HalalRepository", "Multimodal AI Scan failed.", e)
            throw Exception(e.message ?: "Failed to connect to the AI server. Please check your internet connection and try again.")
        }
    }

    /**
     * Analyze barcode using Gemini AI knowledge lookup
     */
    suspend fun analyzeBarcodeWithAi(
        barcode: String,
        userProfile: UserProfile,
        category: ProductCategory = ProductCategory.FOOD,
        productName: String? = null,
        brand: String? = null
    ): ProductAnalysisResult? = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            throw Exception("An active internet connection is required for AI deep lookup. Please check your internet and try again.")
        }
        val aiResult = com.example.data.remote.GeminiClient.lookupAndAnalyzeBarcode(
            barcode = barcode,
            fiqhSchool = userProfile.fiqhSchool,
            productName = productName,
            brand = brand
        )
        if (aiResult != null) {
            if (!aiResult.isFood || aiResult.productName.equals("Unknown", ignoreCase = true)) {
                throw Exception("Shariah AI Deep Lookup did not recognize this product name or barcode. To ensure a 100% accurate Halal verdict, please take a clear photo of the ingredients list instead.")
            }
            val finalStatus = when (aiResult.overallStatus.uppercase()) {
                "HARAM" -> com.example.model.IngredientStatus.HARAM
                "MASHBUH" -> com.example.model.IngredientStatus.MASHBUH
                else -> com.example.model.IngredientStatus.HALAL
            }
            
            val engine = HalalAnalysisEngine(cachedECodesMap)
            val defaultResult = engine.analyze(
                rawText = aiResult.ingredients,
                barcode = barcode,
                productName = aiResult.productName,
                brand = aiResult.brand,
                imageUrl = null,
                userProfile = userProfile,
                scanMode = "CAMERA_AI",
                category = category
            )
            
            val result = defaultResult.copy(
                productName = aiResult.productName,
                brand = aiResult.brand ?: "Brand Unknown",
                overallStatus = finalStatus,
                statusSummary = aiResult.statusSummary + " [Live AI Deep Lookup]"
            )
            saveScanHistory(result)
            result
        } else {
            null
        }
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
                    Log.w("HalalRepository", "OCR AI Deep Scan returned null; falling back to local analysis.")
                }
            } catch (e: Exception) {
                Log.e("HalalRepository", "OCR AI Deep Scan failed, falling back to local analysis", e)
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
