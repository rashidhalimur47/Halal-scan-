package com.example.data.repository

import com.example.data.local.ECodePrepopulationData
import com.example.data.local.HalalDatabase
import com.example.data.local.entity.ECodeEntity
import com.example.data.local.entity.SavedItemEntity
import com.example.data.local.entity.ScanRecordEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.remote.NetworkClient
import com.example.data.remote.BarcodeWaterfallService
import com.example.domain.HalalAnalysisEngine
import com.example.model.ECode
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class HalalRepository(
    private val context: android.content.Context,
    private val database: HalalDatabase,
    private val isOnlineOverride: (() -> Boolean)? = null
) {
    companion object {
        internal fun resolveAiProductVerdict(
            aiStatusRaw: String?,
            localStatus: com.example.model.IngredientStatus,
            isFood: Boolean = true
        ): com.example.model.IngredientStatus {
            val parsedAi = when (aiStatusRaw?.trim()?.uppercase(Locale.ROOT)) {
                "HARAM" -> com.example.model.IngredientStatus.HARAM
                "MASHBUH" -> com.example.model.IngredientStatus.MASHBUH
                "HALAL" -> if (isFood) com.example.model.IngredientStatus.HALAL else com.example.model.IngredientStatus.UNKNOWN
                else -> com.example.model.IngredientStatus.UNKNOWN
            }
            return when {
                localStatus == com.example.model.IngredientStatus.HARAM ||
                    parsedAi == com.example.model.IngredientStatus.HARAM -> com.example.model.IngredientStatus.HARAM
                localStatus == com.example.model.IngredientStatus.MASHBUH ||
                    parsedAi == com.example.model.IngredientStatus.MASHBUH -> com.example.model.IngredientStatus.MASHBUH
                localStatus == com.example.model.IngredientStatus.UNKNOWN -> parsedAi
                else -> if (parsedAi == com.example.model.IngredientStatus.UNKNOWN) {
                    com.example.model.IngredientStatus.UNKNOWN
                } else {
                    localStatus
                }
            }
        }
    }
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
        isOnlineOverride?.let { return it() }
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
        val cleanBarcode = barcode.trim()

        // 1. Check Offline Verified Product Catalog first (works 100% offline with live UserProfile allergen/lifestyle checks)
        val offlineMatch = com.example.data.local.OfflineProductDatabase.findByBarcode(cleanBarcode)
        if (offlineMatch != null) {
            val result = com.example.data.local.OfflineProductDatabase.toProductAnalysisResult(
                product = offlineMatch,
                scanMode = scanMode,
                userProfile = userProfile
            )
            saveScanHistory(result)
            return@withContext Result.success(result)
        }

        // 2. Check Local History Cache before requiring network, re-running analysis with current UserProfile & preserved certification
        val online = isOnline()
        val localCachedRecord = scanHistoryDao.getByBarcode(cleanBarcode)
        if (localCachedRecord != null && localCachedRecord.rawIngredientsText.isNotBlank()) {
            val isFresh = (System.currentTimeMillis() - localCachedRecord.scanTimestamp) < (7L * 24 * 60 * 60 * 1000L)
            if (isFresh || !online || userProfile.offlinePriority) {
                val engine = HalalAnalysisEngine(cachedECodesMap)
                val refreshedResult = engine.analyze(
                    rawText = localCachedRecord.rawIngredientsText,
                    barcode = cleanBarcode,
                    productName = localCachedRecord.productName,
                    brand = localCachedRecord.brand,
                    imageUrl = localCachedRecord.imageUrl,
                    userProfile = userProfile,
                    scanMode = scanMode,
                    category = category,
                    isCertifiedHalal = localCachedRecord.isCertifiedHalal,
                    certifierName = localCachedRecord.certifierBadge
                ).copy(
                    scanTimestamp = System.currentTimeMillis()
                )
                return@withContext Result.success(refreshedResult)
            }
        }

        // 3. Require internet only for remote food database and AI lookups
        if (!online) {
            return@withContext Result.failure(
                Exception("This product is not in your offline database or recent history. Connect to the internet or scan the ingredients label directly.")
            )
        }

        // 2. Fetch using 2-Tier Barcode Waterfall Pipeline:
        // Tier 1: Open Food Facts API (Global, Free, Detailed)
        // Tier 2: USDA FoodData Central (US/International Branded Foods)
        val waterfallService = BarcodeWaterfallService(NetworkClient)
        val fetchedProduct = waterfallService.resolveBarcode(cleanBarcode)

        if (fetchedProduct != null) {
            val productName = fetchedProduct.productName
            val brand = fetchedProduct.brand
            val combinedText = fetchedProduct.rawIngredients
            val imageUrl = fetchedProduct.imageUrl
            val isHalalCertified = fetchedProduct.isCertifiedHalal
            val isVeganCertified = fetchedProduct.isCertifiedVegan
            val certifier = fetchedProduct.certifierName
            val dataSource = fetchedProduct.dataSource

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

            // If ingredients list is empty or status is UNKNOWN, and not certified, use AI analysis with product name & brand
            val isPlaceholderName = productName.startsWith("Product (") || productName.equals("Unknown", ignoreCase = true)
            var aiSucceeded = false

            if ((combinedText.isBlank() || result.overallStatus == com.example.model.IngredientStatus.UNKNOWN) && !isHalalCertified && !isVeganCertified) {
                if (!isPlaceholderName) {
                    try {
                        Log.d("HalalRepository", "Ingredients blank from $dataSource, analyzing via AI with product name: $productName")
                        val aiResult = analyzeBarcodeWithAi(
                            barcode = cleanBarcode,
                            userProfile = userProfile,
                            category = category,
                            productName = productName,
                            brand = brand
                        )
                        if (aiResult != null && !aiResult.productName.startsWith("Product (") && !aiResult.productName.equals("Unknown", ignoreCase = true)) {
                            result = aiResult.copy(
                                imageUrl = imageUrl ?: aiResult.imageUrl,
                                statusSummary = "${aiResult.statusSummary} [$dataSource]"
                            )
                            aiSucceeded = true
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("HalalRepository", "AI product analysis failed for $productName", e)
                    }
                }
            }

            // Deep AI Scan: if not certified and ingredients list is non-empty, run Gemini deep scan
            if (!isHalalCertified && !isVeganCertified && combinedText.isNotBlank() && result.overallStatus != com.example.model.IngredientStatus.UNKNOWN) {
                try {
                    val aiResult = com.example.data.remote.GeminiClient.analyzeIngredientsText(
                        combinedText,
                        category.name,
                        userProfile.fiqhSchool
                    )
                    if (aiResult != null) {
                        val finalStatus = resolveAiProductVerdict(
                            aiStatusRaw = aiResult.overallStatus,
                            localStatus = result.overallStatus,
                            isFood = aiResult.isFood
                        )
                        result = result.copy(
                            overallStatus = finalStatus,
                            statusSummary = "${aiResult.statusSummary} [Verified by AI Deep Scan | $dataSource]"
                        )
                    } else {
                        result = result.copy(
                            statusSummary = "${result.statusSummary} [Source: $dataSource]"
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("HalalRepository", "AI deep scan failed, preserving local analysis", e)
                    result = result.copy(
                        statusSummary = "${result.statusSummary} [Source: $dataSource]"
                    )
                }
            } else if (!aiSucceeded) {
                result = result.copy(
                    statusSummary = "${result.statusSummary} [Source: $dataSource]"
                )
            }

            saveScanHistory(result)
            return@withContext Result.success(result)
        }

        // 3. Fallback: Not found in Open Food Facts or USDA databases
        Result.failure(
            Exception(
                "Product barcode ($cleanBarcode) was not found in Open Food Facts or USDA FoodData Central. To ensure 100% accuracy, please scan the ingredients list printed on the packaging directly."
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
                if (!aiResult.isFood && aiResult.ingredients.isBlank()) {
                    throw Exception(
                        aiResult.statusSummary.ifBlank {
                            "No readable ingredients list found on packaging. Please take a clearer photo of the ingredients."
                        }
                    )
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

                val finalStatus = resolveAiProductVerdict(
                    aiStatusRaw = aiResult.overallStatus,
                    localStatus = defaultResult.overallStatus,
                    isFood = aiResult.isFood
                )

                val result = defaultResult.copy(
                    productName = aiResult.productName.ifBlank { "Scanned Packaging" },
                    brand = aiResult.brand ?: "Brand Unknown",
                    overallStatus = finalStatus,
                    statusSummary = aiResult.statusSummary + " [Direct AI Vision Analysis]"
                )
                
                saveScanHistory(result)
                result
            } else {
                throw Exception("Failed to analyze image with AI. Please ensure the ingredients list and product packaging are clearly visible and try again.")
            }
        } catch (e: CancellationException) {
            throw e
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

            val finalStatus = resolveAiProductVerdict(
                aiStatusRaw = aiResult.overallStatus,
                localStatus = defaultResult.overallStatus,
                isFood = aiResult.isFood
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
        val engine = HalalAnalysisEngine(cachedECodesMap)
        if (cleanOcrText.length > 5) {
            val localCachedRecord = scanHistoryDao.getByIngredientsText(cleanOcrText)
            if (localCachedRecord != null) {
                val reanalyzed = engine.analyze(
                    rawText = localCachedRecord.rawIngredientsText,
                    barcode = localCachedRecord.barcode,
                    productName = localCachedRecord.productName,
                    brand = localCachedRecord.brand,
                    imageUrl = localCachedRecord.imageUrl,
                    userProfile = userProfile,
                    scanMode = scanMode,
                    category = category,
                    isCertifiedHalal = localCachedRecord.isCertifiedHalal,
                    certifierName = localCachedRecord.certifierBadge
                )
                return@withContext reanalyzed.copy(scanTimestamp = System.currentTimeMillis())
            }
        }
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
                    val finalStatus = resolveAiProductVerdict(
                        aiStatusRaw = aiResult.overallStatus,
                        localStatus = result.overallStatus,
                        isFood = aiResult.isFood
                    )
                    result = result.copy(
                        overallStatus = finalStatus,
                        statusSummary = aiResult.statusSummary + " [Verified by AI Deep Scan]"
                    )
                } else {
                    Log.w("HalalRepository", "OCR AI Deep Scan returned null; falling back to local analysis.")
                }
            } catch (e: CancellationException) {
                throw e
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
