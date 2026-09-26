package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.repository.HalalRepository
import com.example.data.repository.BillingRepository
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import com.example.ui.components.ScannerMode
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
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
    val billingRepository: BillingRepository
) : ViewModel() {

    val isPremium: StateFlow<Boolean> = billingRepository.isPremium

    fun canUserScan() = billingRepository.canUserScan()
    fun getRemainingScans() = billingRepository.getRemainingScans()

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
        _userProfile.value = profile
    }

    fun changeFiqhSchool(school: String) {
        _userProfile.value = _userProfile.value.copy(fiqhSchool = school)
    }

    fun onBarcodeScanned(barcode: String) {
        val now = System.currentTimeMillis()
        if (barcode == lastScannedBarcode && (now - lastBarcodeScanTime) < 2000) {
            return // Debounce same barcode within 2 seconds
        }

        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
            return
        }

        lastScannedBarcode = barcode
        lastBarcodeScanTime = now

        if (_isBatchMode.value) {
            processBatchBarcodeScan(barcode)
        } else {
            analyzeBarcode(barcode)
        }
    }

    private fun processBatchBarcodeScan(barcode: String) {
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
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
                // If not in OFF db, create quick offline entry
                val offlineItem = repository.analyzeOcrIngredients(
                    ocrText = "Barcode: $barcode",
                    userProfile = _userProfile.value,
                    category = _selectedCategory.value,
                    scanMode = "BATCH"
                ).copy(barcode = barcode, productName = "Item ($barcode)")
                
                billingRepository.recordScan()
                val current = _batchBasket.value.toMutableList()
                current.add(0, offlineItem)
                _batchBasket.value = current
                _batchFlashItem.value = offlineItem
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
        if (barcode.isBlank()) return
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Searching product database for barcode $barcode...")
            val result = repository.fetchAndAnalyzeBarcode(
                barcode = barcode.trim(),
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
                    barcode = barcode
                )
            }
        }
    }

    fun analyzeBarcodeWithAi(barcode: String) {
        if (barcode.isBlank()) return
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
            return
        }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Activating Live Shariah AI Deep Lookup for barcode $barcode...")
            try {
                val productResult = repository.analyzeBarcodeWithAi(
                    barcode = barcode.trim(),
                    userProfile = _userProfile.value,
                    category = _selectedCategory.value
                )
                if (productResult != null) {
                    billingRepository.recordScan()
                    _lastAnalyzedResult.value = productResult
                    _uiState.value = ScanUiState.Success(productResult)
                } else {
                    _uiState.value = ScanUiState.Error(
                        message = "AI lookup did not return a valid analysis for barcode $barcode.",
                        barcode = barcode
                    )
                }
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "AI deep lookup failed.",
                    barcode = barcode
                )
            }
        }
    }

    fun onOcrTextCaptured(text: String) {
        if (text.isBlank() || text.length < 5) return
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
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
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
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
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "An active internet connection is required for accurate AI analysis. Please enable your internet connection."
                )
            }
        }
    }

    fun analyzeGalleryImage(context: Context, uri: Uri) {
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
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
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error("Unable to open selected image: ${e.localizedMessage}")
            }
        }
    }

    fun analyzeImageForIngredients(context: Context, uri: Uri) {
        if (!canUserScan()) {
            _uiState.value = ScanUiState.Error("You have reached your daily limit of 3 free scans. Please upgrade to HalalScan Pro for unlimited scanning.")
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
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error("Unable to open selected image for text recognition: ${e.localizedMessage}")
            }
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
        private val billingRepository: BillingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScanViewModel(repository, billingRepository) as T
        }
    }
}
