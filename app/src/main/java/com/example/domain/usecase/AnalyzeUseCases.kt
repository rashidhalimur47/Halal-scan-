package com.example.domain.usecase

import com.example.data.repository.HalalRepository
import com.example.model.ProductAnalysisResult
import com.example.model.UserProfile

class AnalyzeBarcodeUseCase(private val repository: HalalRepository) {
    suspend operator fun invoke(barcode: String, userProfile: UserProfile): Result<ProductAnalysisResult> {
        return repository.fetchAndAnalyzeBarcode(barcode, userProfile)
    }
}

class AnalyzeIngredientsUseCase(private val repository: HalalRepository) {
    suspend operator fun invoke(ocrText: String, userProfile: UserProfile): ProductAnalysisResult {
        return repository.analyzeOcrIngredients(ocrText, userProfile)
    }
}
