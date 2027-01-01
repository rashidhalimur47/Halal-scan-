package com.example

import com.example.data.local.ECodePrepopulationData
import com.example.domain.FuzzyStringMatcher
import com.example.domain.HalalAnalysisEngine
import com.example.model.IngredientStatus
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HalalAnalysisEngineTest {

    private lateinit var engine: HalalAnalysisEngine

    @Before
    fun setup() {
        val eCodesMap = ECodePrepopulationData.initialECodes.associateBy { it.code }
        engine = HalalAnalysisEngine(eCodesMap)
    }

    @Test
    fun testHaramDetection_PorkLardCarmine() {
        val text = "Ingredients: Sugar, Wheat flour, Pork fat, Carmine (E120), Natural flavorings."
        val result = engine.analyze(text)

        assertEquals(IngredientStatus.HARAM, result.overallStatus)
        assertTrue(result.haramCount >= 2)
        assertTrue(result.detectedIngredients.any { it.name.contains("Pork", ignoreCase = true) })
        assertTrue(result.detectedIngredients.any { it.name.contains("E120", ignoreCase = true) || it.name.contains("Carmine", ignoreCase = true) })
    }

    @Test
    fun testMashbuhDetection_GelatinAndEmulsifier() {
        val text = "Ingredients: Corn syrup, Sugar, Gelatin, Mono- and diglycerides of fatty acids (E471), Citric acid."
        val result = engine.analyze(text)

        assertEquals(IngredientStatus.MASHBUH, result.overallStatus)
        assertTrue(result.mashbuhCount >= 2)
        assertTrue(result.detectedIngredients.any { it.name.contains("Gelatin", ignoreCase = true) })
        assertTrue(result.detectedIngredients.any { it.name.contains("E471", ignoreCase = true) || it.name.contains("Mono", ignoreCase = true) })
    }

    @Test
    fun testHalalDetection_PurePlantIngredients() {
        val text = "Ingredients: Water, Sugar, Citric acid (E330), Pectin (E440), Ascorbic acid (E300), Apple juice concentrate."
        val result = engine.analyze(text)

        assertEquals(IngredientStatus.HALAL, result.overallStatus)
        assertEquals(0, result.haramCount)
        assertEquals(0, result.mashbuhCount)
    }

    @Test
    fun testFuzzyMatching_OcrMistakes() {
        val textWithOcrTypo = "Ingredients: Modified starch, c0chineal extract, agar agar"
        val normalized = FuzzyStringMatcher.normalizeOcrText(textWithOcrTypo)
        val result = engine.analyze(normalized)

        assertEquals(IngredientStatus.HARAM, result.overallStatus)
    }

    @Test
    fun testAllergenFlagging_UserPeanutAllergy() {
        val userProfile = UserProfile(avoidPeanuts = true, avoidDairy = true)
        val text = "Ingredients: Roasted peanuts, Milk solids, Sugar, Vegetable oil."
        val result = engine.analyze(rawText = text, userProfile = userProfile)

        assertTrue(result.allergenAlerts.contains("Peanuts"))
        assertTrue(result.allergenAlerts.contains("Dairy / Milk / Lactose"))
    }

    @Test
    fun testSmartAlternativesGeneration_ForHaramAndMashbuh() {
        val text = "Ingredients: Pork gelatin, Carmine, E471, Artificial flavoring."
        val result = engine.analyze(rawText = text)

        assertEquals(IngredientStatus.HARAM, result.overallStatus)
        assertTrue(result.smartAlternativeItems.isNotEmpty())
        assertTrue(result.smartAlternativeItems.any { it.originalIngredient.contains("Gelatin", ignoreCase = true) })
        assertTrue(result.smartAlternativeItems.any { it.originalIngredient.contains("Carmine", ignoreCase = true) })
    }

    @Test
    fun testAllergenFlagging_TreeNutsKeyAligned() {
        val userProfile = UserProfile(avoidTreeNuts = true)
        val text = "Ingredients: Sugar, Palm oil, Hazelnuts (13%), Cocoa."
        val result = engine.analyze(rawText = text, userProfile = userProfile)

        assertTrue(result.allergenAlerts.contains("Tree Nuts"))
    }

    @Test
    fun testSodaWildcardRemoved_VodkaSodaIsHaram() {
        val text = "Ingredients: Vodka soda, caramel color, natural flavor."
        val result = engine.analyze(rawText = text)

        assertEquals(IngredientStatus.HARAM, result.overallStatus)
    }

    @Test
    fun testClauseQualification_NeighborPalmDoesNotClearGelatin() {
        val text = "Ingredients: Palm oil, gelatin, not suitable for vegan, sugar."
        val result = engine.analyze(rawText = text)

        assertEquals(IngredientStatus.MASHBUH, result.overallStatus)
    }

    @Test
    fun testOcrNormalization_DoesNotConvertZeroDigitWords() {
        val text = "Ingredients: Water, E-ZOO extract, E-SOI protein, sugar."
        val normalized = FuzzyStringMatcher.normalizeOcrText(text)
        assertTrue(normalized.contains("E-ZOO"))
        assertTrue(normalized.contains("E-SOI"))
    }

    @Test
    fun testOpenFoodFactsLabelParsing_RejectsNotHalalAndSubstrings() {
        val nonHalalMatch = com.example.data.remote.BarcodeWaterfallService.parseOpenFoodFactsLabels(
            labels = "Not-Halal, Muirfield",
            labelsTags = listOf("en:not-halal", "en:non-halal")
        )
        assertEquals(false, nonHalalMatch.isCertifiedHalal)

        val validHalalMatch = com.example.data.remote.BarcodeWaterfallService.parseOpenFoodFactsLabels(
            labels = "JAKIM Halal Certified",
            labelsTags = listOf("en:halal", "en:jakim")
        )
        assertEquals(true, validHalalMatch.isCertifiedHalal)
    }

    @Test
    fun testAiVerdictMerge_NeverDefaultsUnknownToHalalAndNeverDowngradesHaram() {
        assertEquals(
            IngredientStatus.UNKNOWN,
            com.example.data.repository.HalalRepository.resolveAiProductVerdict(
                aiStatusRaw = "UNKNOWN",
                localStatus = IngredientStatus.UNKNOWN
            )
        )
        assertEquals(
            IngredientStatus.UNKNOWN,
            com.example.data.repository.HalalRepository.resolveAiProductVerdict(
                aiStatusRaw = "",
                localStatus = IngredientStatus.HALAL
            )
        )
        assertEquals(
            IngredientStatus.HARAM,
            com.example.data.repository.HalalRepository.resolveAiProductVerdict(
                aiStatusRaw = "HALAL",
                localStatus = IngredientStatus.HARAM
            )
        )
        assertEquals(
            IngredientStatus.MASHBUH,
            com.example.data.repository.HalalRepository.resolveAiProductVerdict(
                aiStatusRaw = "HALAL",
                localStatus = IngredientStatus.MASHBUH
            )
        )
    }
}
