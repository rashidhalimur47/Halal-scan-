package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProfilePreferencesRepository
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.repository.HalalRepository
import com.example.data.repository.BillingRepository
import com.example.util.AdMobManager
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import com.example.ui.components.ScannerMode
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    object Idle : ScanUiState
    data class Loading(val message: String = "Analyzing product...") : ScanUiState
    data class Success(val result: ProductAnalysisResult) : ScanUiState
    data class Error(val message: String, val barcode: String? = null) : ScanUiState
}

class ScanViewModel(
    private val repository: HalalRepository,
    val billingRepository: BillingRepository,
    private val profileRepository: ProfilePreferencesRepository? = null
) : ViewModel() {

    init {
        profileRepository?.let { repo ->
            viewModelScope.launch {
                repo.userProfileFlow.collect { saved ->
                    _userProfile.value = saved
                }
            }
        }
    }

    val isPremium: StateFlow<Boolean> = billingRepository.isPremium
    val remainingDailyScans: StateFlow<Int> = billingRepository.remainingDailyScans

    fun canUserScan() = billingRepository.canUserScan()
    fun getRemainingScans() = billingRepository.getRemainingScans()
    fun refreshScanQuota() = billingRepository.refreshRemainingScans()

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _scannerMode = MutableStateFlow(ScannerMode.BARCODE)
    val scannerMode: StateFlow<ScannerMode> = _scannerMode.asStateFlow()

    private val _isBatchMode = MutableStateFlow(false)
    val isBatchMode: StateFlow<Boolean> = _isBatchMode.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ProductCategory.FOOD)
    val selectedCategory: StateFlow<ProductCategory> = _selectedCategory.asStateFlow()

    private val _batchBasket = MutableStateFlow<List<ProductAnalysisResult>>(emptyList())
    val batchBasket: StateFlow<List<ProductAnalysisResult>> = _batchBasket.asStateFlow()

    private val _batchFlashItem = MutableStateFlow<ProductAnalysisResult?>(null)
    val batchFlashItem: StateFlow<ProductAnalysisResult?> = _batchFlashItem.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _lastAnalyzedResult = MutableStateFlow<ProductAnalysisResult?>(null)
    val lastAnalyzedResult: StateFlow<ProductAnalysisResult?> = _lastAnalyzedResult.asStateFlow()

    private val _showPaywall = MutableStateFlow(false)
    val showPaywall: StateFlow<Boolean> = _showPaywall.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showQuotaDialog = MutableStateFlow(false)
    val showQuotaDialog: StateFlow<Boolean> = _showQuotaDialog.asStateFlow()

    private val _isAdLoading = MutableStateFlow(false)
    val isAdLoading: StateFlow<Boolean> = _isAdLoading.asStateFlow()

    private var _adMobManager: AdMobManager? = null
    val adMobManager: AdMobManager
        get() = _adMobManager ?: AdMobManager(billingRepository.context).also { _adMobManager = it }

    override fun onCleared() {
        super.onCleared()
        _adMobManager?.destroy()
        _adMobManager = null
        billingRepository.destroy()
    }

    companion object {
        private val VALID_BARCODE_REGEX = Regex("^[A-Za-z0-9\\-_.]{4,32}$")

        fun isValidProductBarcode(rawBarcode: String): Boolean {
            return rawBarcode.trim().matches(VALID_BARCODE_REGEX)
        }
    }

    fun getTotalAllowedScansToday(): Int = billingRepository.getTotalAllowedScansToday()
    fun canWatchRewardedAdToday(): Boolean = billingRepository.canWatchRewardedAdToday()

    fun openQuotaDialog() {
        _showQuotaDialog.value = true
    }

    fun closeQuotaDialog() {
        if (!_isAdLoading.value) {
            _showQuotaDialog.value = false
        }
    }

    fun watchRewardedAd(activity: Activity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        _isAdLoading.value = true
        adMobManager.showRewardedAd(
            activity = activity,
            onRewarded = { rewardAmount ->
                _isAdLoading.value = false
                billingRepository.grantRewardedScans(rewardAmount)
                _showQuotaDialog.value = false
                onSuccess()
            },
            onFailure = { errorMsg ->
                _isAdLoading.value = false
                _showQuotaDialog.value = false
                // Per user explicit choice: Prompt user directly to upgrade to Premium
                openPaywall()
                onError(errorMsg)
            }
        )
    }

    fun openPaywall() {
        _showPaywall.value = true
        billingRepository.querySubscriptionProducts()
    }

    fun closePaywall() {
        _showPaywall.value = false
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    private var lastScannedBarcode: String? = null
    private var lastBarcodeScanTime = 0L

    fun setUiState(state: ScanUiState) {
        _uiState.value = state
    }

    fun setScannerMode(mode: ScannerMode) {
        _scannerMode.value = mode
        _uiState.value = ScanUiState.Idle
    }

    fun setBatchMode(enabled: Boolean) {
        _isBatchMode.value = enabled
        _uiState.value = ScanUiState.Idle
    }

    fun setProductCategory(category: ProductCategory) {
        _selectedCategory.value = category
    }

    fun toggleTorch() {
        _isTorchOn.value = !_isTorchOn.value
    }

    fun updateUserProfile(profile: UserProfile) {
        if (_userProfile.value == profile) return
        _userProfile.value = profile
        profileRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveProfile(profile)
            }
        }
    }

    fun changeFiqhSchool(school: String) {
        val updated = _userProfile.value.copy(fiqhSchool = school)
        updateUserProfile(updated)
    }

    fun onBarcodeScanned(barcode: String) {
        val cleanBarcode = barcode.trim()
        if (!isValidProductBarcode(cleanBarcode)) {
            return // Ignore non-product QR/arbitrary payloads from live viewfinder
        }

        val now = System.currentTimeMillis()
        if (cleanBarcode == lastScannedBarcode && (now - lastBarcodeScanTime) < 2000) {
            return // Debounce same barcode within 2 seconds
        }

        if (!canUserScan()) {
            openQuotaDialog()
            return
        }

        lastScannedBarcode = cleanBarcode
        lastBarcodeScanTime = now

        if (_isBatchMode.value) {
            processBatchBarcodeScan(cleanBarcode)
        } else {
            analyzeBarcode(cleanBarcode)
        }
    }

    private fun processBatchBarcodeScan(barcode: String) {
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            val result = repository.fetchAndAnalyzeBarcode(
                barcode = barcode.trim(),
                userProfile = _userProfile.value,
                category = _selectedCategory.value,
                scanMode = "BATCH"
            )
            result.onSuccess { product ->
                billingRepository.recordScan()
                // Avoid direct duplicate in basket or add to top
                val current = _batchBasket.value.toMutableList()
                val existingIndex = current.indexOfFirst { it.barcode == barcode }
                if (existingIndex >= 0) {
                    val existing = current.removeAt(existingIndex)
                    current.add(0, existing)
                } else {
                    current.add(0, product)
                }
                _batchBasket.value = current
                _batchFlashItem.value = product
            }.onFailure {
                // Record unverified item locally without burning user scan quota or sending fake text to AI
                val unverifiedItem = ProductAnalysisResult(
                    barcode = barcode,
                    productName = "Unverified ($barcode)",
                    brand = null,
                    rawIngredientsText = "",
                    overallStatus = IngredientStatus.UNKNOWN,
                    statusSummary = "Product not found in database. Scan the printed ingredients label to verify.",
                    category = _selectedCategory.value,
                    scanMode = "BATCH"
                )

                val current = _batchBasket.value.toMutableList()
                val existingIndex = current.indexOfFirst { it.barcode == barcode }
                if (existingIndex >= 0) {
                    current.removeAt(existingIndex)
                }
                current.add(0, unverifiedItem)
                _batchBasket.value = current
                _batchFlashItem.value = unverifiedItem
            }
        }
    }

    fun clearBatchFlash() {
        _batchFlashItem.value = null
    }

    fun clearBatchBasket() {
        _batchBasket.value = emptyList()
        _batchFlashItem.value = null
    }

    fun removeBatchItem(item: ProductAnalysisResult) {
        val current = _batchBasket.value.toMutableList()
        current.removeAll { it.barcode == item.barcode && it.productName == item.productName }
        _batchBasket.value = current
    }

    fun saveBatchBasketToShoppingList() {
        viewModelScope.launch {
            val entities = _batchBasket.value.map { item ->
                ShoppingItemEntity(
                    id = item.barcode ?: item.productName.hashCode().toString(),
                    name = item.productName,
                    brand = item.brand,
                    barcode = item.barcode,
                    category = when (item.category) {
                        ProductCategory.COSMETICS -> "Cosmetics & Skincare"
                        ProductCategory.PHARMACEUTICALS -> "Medicine"
                        ProductCategory.FOOD -> "Pantry"
                    },
                    status = item.overallStatus.name,
                    isChecked = false,
                    notes = item.statusSummary.take(100)
                )
            }
            repository.addShoppingItems(entities)
        }
    }

    fun addProductToShoppingList(result: ProductAnalysisResult, customCategory: String? = null) {
        viewModelScope.launch {
            val cat = customCategory ?: when (result.category) {
                ProductCategory.COSMETICS -> "Cosmetics & Skincare"
                ProductCategory.PHARMACEUTICALS -> "Medicine"
                ProductCategory.FOOD -> "Pantry"
            }
            val entity = ShoppingItemEntity(
                id = result.barcode ?: result.productName.hashCode().toString(),
                name = result.productName,
                brand = result.brand,
                barcode = result.barcode,
                category = cat,
                status = result.overallStatus.name,
                isChecked = false,
                notes = result.statusSummary.take(120)
            )
            repository.addShoppingItem(entity)
        }
    }

    fun analyzeBarcode(barcode: String) {
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isBlank()) return
        if (!isValidProductBarcode(cleanBarcode)) {
            _uiState.value = ScanUiState.Error(
                message = "Invalid product barcode format. Please enter 4–32 valid barcode characters.",
                barcode = null
            )
            return
        }
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Searching global food databases (Open Food Facts, USDA)...")
            val result = repository.fetchAndAnalyzeBarcode(
                barcode = cleanBarcode,
                userProfile = _userProfile.value,
                category = _selectedCategory.value,
                scanMode = "BARCODE"
            )
            result.onSuccess { productResult ->
                billingRepository.recordScan()
                _lastAnalyzedResult.value = productResult
                _uiState.value = ScanUiState.Success(productResult)
            }.onFailure { error ->
                _uiState.value = ScanUiState.Error(
                    message = error.localizedMessage ?: "Product not found or network unavailable.",
                    barcode = cleanBarcode
                )
            }
        }
    }

    fun analyzeBarcodeWithAi(barcode: String) {
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isBlank()) return
        if (!isValidProductBarcode(cleanBarcode)) {
            _uiState.value = ScanUiState.Error(
                message = "Invalid product barcode format for AI lookup.",
                barcode = null
            )
            return
        }
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Activating Live Shariah AI Deep Lookup for barcode $cleanBarcode...")
            try {
                val productResult = repository.analyzeBarcodeWithAi(
                    barcode = cleanBarcode,
                    userProfile = _userProfile.value,
                    category = _selectedCategory.value
                )
                if (productResult != null) {
                    billingRepository.recordScan()
                    _lastAnalyzedResult.value = productResult
                    _uiState.value = ScanUiState.Success(productResult)
                } else {
                    _uiState.value = ScanUiState.Error(
                        message = "AI lookup did not return a valid analysis for barcode $cleanBarcode.",
                        barcode = cleanBarcode
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "AI deep lookup failed.",
                    barcode = cleanBarcode
                )
            }
        }
    }

    fun onOcrTextCaptured(text: String) {
        if (text.isBlank() || text.length < 5) return
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Analyzing ingredient text (${_selectedCategory.value.title})...")
            try {
                val productResult = repository.analyzeOcrIngredients(
                    ocrText = text,
                    userProfile = _userProfile.value,
                    category = _selectedCategory.value,
                    scanMode = "OCR"
                )
                billingRepository.recordScan()
                _lastAnalyzedResult.value = productResult
                _uiState.value = ScanUiState.Success(productResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "An active internet connection is required for accurate AI analysis. Please enable your internet connection."
                )
            }
        }
    }

    fun analyzeRawManualIngredients(ingredientsText: String) {
        if (ingredientsText.isBlank()) return
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Analyzing ingredients (${_selectedCategory.value.title})...")
            try {
                val productResult = repository.analyzeOcrIngredients(
                    ocrText = ingredientsText,
                    userProfile = _userProfile.value,
                    category = _selectedCategory.value,
                    scanMode = "MANUAL"
                )
                billingRepository.recordScan()
                _lastAnalyzedResult.value = productResult
                _uiState.value = ScanUiState.Success(productResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "An active internet connection is required for accurate AI analysis. Please enable your internet connection."
                )
            }
        }
    }

    fun analyzeGalleryImage(context: Context, uri: Uri) {
        if (!canUserScan()) {
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Scanning photo for barcode...")
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val barcodeScanner = BarcodeScanning.getClient()
                barcodeScanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val barcodeValue = barcodes.firstOrNull()?.rawValue
                        if (!barcodeValue.isNullOrBlank()) {
                            analyzeBarcode(barcodeValue)
                        } else {
                            _uiState.value = ScanUiState.Error("No barcode found in this photo. Please upload a clear photo containing a product barcode.")
                        }
                    }
                    .addOnFailureListener { e ->
                        _uiState.value = ScanUiState.Error("Failed to scan barcode: ${e.localizedMessage}")
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error("Unable to open selected image: ${e.localizedMessage}")
            }
        }
    }

    fun analyzeImageForIngredients(context: Context, uri: Uri) {
        if (!canUserScan()) {
            cleanupTempCameraFile(context, uri)
            openQuotaDialog()
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Reading ingredients text from packaging using Google ML Kit...")
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val recognizedText = visionText.text
                        if (recognizedText.isBlank()) {
                            _uiState.value = ScanUiState.Error("Google ML Kit could not recognize any text on this packaging. Please ensure the packaging is well-lit, text is clear, and the camera is fully focused.")
                        } else {
                            viewModelScope.launch {
                                _uiState.value = ScanUiState.Loading("Analyzing extracted ingredients with Shariah AI...")
                                try {
                                    val result = repository.analyzeOcrIngredients(
                                        ocrText = recognizedText,
                                        userProfile = _userProfile.value,
                                        category = _selectedCategory.value,
                                        scanMode = "OCR"
                                    )
                                    billingRepository.recordScan()
                                    _lastAnalyzedResult.value = result
                                    _uiState.value = ScanUiState.Success(result)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    _uiState.value = ScanUiState.Error(
                                        message = e.localizedMessage ?: "Failed to analyze extracted ingredients text."
                                    )
                                }
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        _uiState.value = ScanUiState.Error("Google ML Kit Text Recognition failed: ${e.localizedMessage}. Please try again.")
                    }
                    .addOnCompleteListener {
                        cleanupTempCameraFile(context, uri)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cleanupTempCameraFile(context, uri)
                _uiState.value = ScanUiState.Error("Unable to open selected image for text recognition: ${e.localizedMessage}")
            }
        }
    }

    private fun cleanupTempCameraFile(context: Context, uri: Uri) {
        try {
            val cameraTempDir = java.io.File(context.cacheDir, "camera_temp").canonicalFile
            when (uri.scheme) {
                "file" -> {
                    val path = uri.path ?: return
                    val file = java.io.File(path).canonicalFile
                    if (file.parentFile == cameraTempDir && file.exists()) {
                        file.delete()
                    }
                }
                "content" -> {
                    if (uri.authority == "${context.packageName}.fileprovider") {
                        val name = uri.lastPathSegment ?: return
                        val file = java.io.File(cameraTempDir, name).canonicalFile
                        if (file.parentFile == cameraTempDir && file.exists()) {
                            file.delete()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Best-effort cleanup of transient capture cache
        }
    }

    fun resetState() {
        _uiState.value = ScanUiState.Idle
        lastScannedBarcode = null
    }

    fun toggleSave(result: ProductAnalysisResult, isSaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSaveItem(result, isSaved)
        }
    }

    fun isItemSaved(id: String) = repository.isSaved(id)

    class Factory(
        private val repository: HalalRepository,
        private val billingRepository: BillingRepository,
        private val profileRepository: ProfilePreferencesRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScanViewModel(repository, billingRepository, profileRepository) as T
        }
    }
}
