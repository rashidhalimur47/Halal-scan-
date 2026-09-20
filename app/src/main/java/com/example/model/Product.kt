package com.example.model

data class DetectedIngredient(
    val name: String,
    val status: IngredientStatus,
    val reason: String,
    val isECode: Boolean = false,
    val eCodeDetails: ECode? = null,
    val subCategoryName: String? = null
)

data class ProductAnalysisResult(
    val barcode: String? = null,
    val productName: String,
    val brand: String? = null,
    val imageUrl: String? = null,
    val rawIngredientsText: String,
    val overallStatus: IngredientStatus,
    val statusSummary: String,
    val detectedIngredients: List<DetectedIngredient> = emptyList(),
    val detectedECodes: List<ECode> = emptyList(),
    val haramCount: Int = 0,
    val mashbuhCount: Int = 0,
    val halalCount: Int = 0,
    val allergenAlerts: List<String> = emptyList(),
    val lifestyleAlerts: List<String> = emptyList(),
    val halalAlternatives: List<String> = emptyList(),
    val smartAlternativeItems: List<HalalAlternativeItem> = emptyList(),
    val category: ProductCategory = ProductCategory.FOOD,
    val categoryAdvisory: String? = null,
    val islamicScholarlyNote: String? = null,
    val certifierBadge: String? = null,
    val scanTimestamp: Long = System.currentTimeMillis(),
    val scanMode: String = "BARCODE" // "BARCODE", "OCR", "MANUAL", "GALLERY", "BATCH"
)
