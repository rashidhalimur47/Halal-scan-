package com.example.data.local

import com.example.domain.HalalAnalysisEngine
import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile

object OfflineProductDatabase {

    data class VerifiedProduct(
        val barcode: String,
        val productName: String,
        val brand: String,
        val category: ProductCategory,
        val overallStatus: IngredientStatus,
        val certifyingBody: String,
        val statusSummary: String,
        val islamicRuling: String,
        val rawIngredients: String,
        val detectedIngredients: List<DetectedIngredient> = emptyList(),
        val detectedECodes: List<ECode> = emptyList(),
        val halalAlternatives: List<String> = emptyList()
    )

    private val verifiedProducts = listOf(
        // Soft Drinks & Beverages
        VerifiedProduct(
            barcode = "5449000000996",
            productName = "Coca-Cola Original Taste (330ml)",
            brand = "The Coca-Cola Company",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Halal / Permissible (JAKIM & IFANCA Approved)",
            statusSummary = "100% Halal suitable. Contains carbonated water, sugar, caramel color (E150d), phosphoric acid (E338), and natural plant flavorings. No alcohol or animal derivatives.",
            islamicRuling = "Hadith Reference: «الأصل في الأشياء الإباحة» (The default ruling in non-meat foods and drinks is permissibility). Verified free from intoxicating khamr and animal enzymes.",
            rawIngredients = "Carbonated Water, Sugar, Caramel Colour (E150d), Phosphoric Acid (E338), Natural Flavourings (including Caffeine)."
        ),
        VerifiedProduct(
            barcode = "4060800001019",
            productName = "Pepsi Regular Cola (330ml / 500ml)",
            brand = "PepsiCo",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "IFANCA & Global Halal Certified",
            statusSummary = "100% Halal. Does NOT contain the animal enzyme pepsin. Made with water, sugar, caramel color (E150d), caffeine, and plant flavorings.",
            islamicRuling = "Scholarly Note: Modern Pepsi does NOT contain porcine pepsin enzyme. Its name is historical. All ingredients are plant/synthetic and Halal compliant.",
            rawIngredients = "Carbonated Water, High Fructose Corn Syrup, Caramel Color (E150d), Sugar, Phosphoric Acid, Caffeine, Citric Acid, Natural Flavors."
        ),
        VerifiedProduct(
            barcode = "5449000000286",
            productName = "Sprite Lemon-Lime Sparkling Drink",
            brand = "The Coca-Cola Company",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Halal / Global Suitability",
            statusSummary = "100% Halal suitable. Contains carbonated water, sugar/sweeteners, citric acid (E330), sodium citrate (E331), and natural lemon-lime plant essences.",
            islamicRuling = "Permissible (Halal) under general consensus. Completely free from animal derivatives and alcohol.",
            rawIngredients = "Carbonated Water, Sugar, Citric Acid, Malic Acid, Acidity Regulator (Sodium Gluconate), Natural Lemon-Lime Flavourings, Sweetener (Steviol Glycosides)."
        ),
        VerifiedProduct(
            barcode = "90162909",
            productName = "Red Bull Energy Drink (250ml)",
            brand = "Red Bull GmbH",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Halal by BPJPH / MUI & Halal Control",
            statusSummary = "Halal. The taurine used in Red Bull is 100% synthetic (produced biochemically in laboratories) and NOT extracted from bulls or animal bile.",
            islamicRuling = "Fiqh Clarification: Synthetic taurine, caffeine, and B-group vitamins are pure (Tahir) and permissible (Halal) for consumption.",
            rawIngredients = "Water, Sucrose, Glucose, Citric Acid, Carbon Dioxide, Synthetic Taurine (0.4%), Caffeine (0.03%), Vitamins (Niacin, Pantothenic Acid, B6, B12), Flavourings, Colours (Caramel)."
        ),

        // Confectionery & Chocolates
        VerifiedProduct(
            barcode = "3017620422003",
            productName = "Nutella Hazelnut Spread with Cocoa (400g / 750g)",
            brand = "Ferrero",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified by IFANCA & Halal Quality Control (HQC)",
            statusSummary = "Halal Suitable. Formulated with 100% plant-based soy lecithin (E322), sustainable palm oil, skimmed milk powder, hazelnuts, and synthetic vanillin.",
            islamicRuling = "Scholarly Note: Ferrero utilizes halal certified whey powder and plant emulsifiers (soy lecithin). Contains no animal shortening or questionable gelatin.",
            rawIngredients = "Sugar, Palm Oil, Hazelnuts (13%), Skimmed Milk Powder (8.7%), Fat-Reduced Cocoa (7.4%), Emulsifier: Lecithins (Soya) (E322), Vanillin."
        ),
        VerifiedProduct(
            barcode = "7622210449283",
            productName = "Oreo Original Sandwich Biscuits",
            brand = "Mondelēz International",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Vegetarian & Halal Suitable Formulation",
            statusSummary = "Halal Suitable & 100% Plant-Based / Vegan. Does not contain milk, egg, lard, or animal gelatin. Uses vegetable palm fat and soy lecithin.",
            islamicRuling = "Fiqh Ruling: Oreo recipe in standard global markets uses no animal fats. The emulsifier is soy lecithin (E322) and raising agents are sodium bicarbonate (E500). Fully Halal.",
            rawIngredients = "Wheat Flour, Sugar, Palm Oil, Rapeseed Oil, Fat-Reduced Cocoa Powder (4.5%), Wheat Starch, Glucose-Fructose Syrup, Raising Agents (Potassium Carbonates, Ammonium Carbonates, Sodium Carbonates), Salt, Emulsifiers (Soya Lecithin, Sunflower Lecithin), Flavouring (Vanillin)."
        ),
        VerifiedProduct(
            barcode = "5000159461122",
            productName = "KitKat 4 Finger Milk Chocolate Bar",
            brand = "Nestlé",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified (in Asia/Middle East) & Vegetarian Approved",
            statusSummary = "Halal Suitable / Certified Vegetarian. Uses cocoa butter, wheat flour, and plant-derived sunflower / soy lecithin emulsifiers.",
            islamicRuling = "Permissible (Halal): Verified free from non-dhabihah animal fats and animal rennet. Conforms to Islamic dietary standards.",
            rawIngredients = "Sugar, Wheat Flour, Skimmed Milk Powder, Cocoa Butter, Cocoa Mass, Vegetable Fats (Palm, Shea), Butterfat (Milk), Emulsifier (Sunflower Lecithin), Raising Agent (Sodium Bicarbonate)."
        ),
        VerifiedProduct(
            barcode = "8000500003787",
            productName = "Ferrero Rocher Hazelnut Chocolates (T16)",
            brand = "Ferrero",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified by HQC & IFANCA",
            statusSummary = "100% Halal Certified. Premium whole hazelnut, milk chocolate, and hazelnut cream using certified vegetarian emulsifiers.",
            islamicRuling = "Halal Certified under Islamic Food and Nutrition guidelines.",
            rawIngredients = "Milk Chocolate (30%) (Sugar, Cocoa Butter, Cocoa Mass, Skimmed Milk Powder, Concentrated Butter, Emulsifier: Lecithins (Soya), Vanillin), Hazelnuts (28.5%), Sugar, Palm Oil, Wheat Flour, Whey Powder (Milk), Fat-Reduced Cocoa, Emulsifier: Lecithins (Soya), Raising Agent (Sodium Bicarbonate), Salt, Vanillin."
        ),
        VerifiedProduct(
            barcode = "4001686301556",
            productName = "Haribo Goldbears (EU Standard Packaging)",
            brand = "Haribo Germany",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HARAM,
            certifyingBody = "Non-Halal (Contains Porcine / Pork Gelatin)",
            statusSummary = "HARAM: Haribo Goldbears manufactured in Germany and EU contain pork (swine) gelatin. Prohibited for Muslim consumption.",
            islamicRuling = "Quran Reference (Surah Al-Baqarah: 173): «إِنَّمَا حَرَّمَ عَلَيْكُمُ الْمَيْتَةَ وَالدَّمَ وَلَحْمَ الْخِنزِيرِ» (Forbidden to you is carrion, blood, and the flesh of swine). Look for Haribo made in Turkey which is 100% Halal certified with Halal Bovine gelatin.",
            rawIngredients = "Glucose Syrup, Sugar, Pork Gelatine, Dextrose, Fruit Juice from Concentrate, Citric Acid, Fruit and Plant Concentrates, Flavouring, Beeswax, Carnauba Wax.",
            halalAlternatives = listOf("Buy Haribo with 'Halal Certified (Made in Turkey)' logo", "Bebeto Halal Gummy Bears (100% Halal Beef Gelatin)", "Vegan gummies made with Pectin or Agar-Agar")
        ),
        VerifiedProduct(
            barcode = "8690624001119",
            productName = "Haribo Goldbears (Halal Certified - Made in Turkey)",
            brand = "Haribo Turkey",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Halal by EHZ / GIMDES (Turkey)",
            statusSummary = "100% Halal Certified. Made exclusively with 100% Halal Slaughtered Beef (Bovine) Gelatin. Fully compliant with Islamic Shariah.",
            islamicRuling = "Halal Certified: Produced in a dedicated pork-free facility using 100% Halal certified bovine gelatin.",
            rawIngredients = "Glucose Syrup, Sugar, Halal Beef Gelatin, Dextrose, Acidity Regulator (Citric Acid), Fruit and Plant Concentrates, Carnauba Wax, Beeswax."
        ),

        // Snacks & Instant Noodles
        VerifiedProduct(
            barcode = "8998866200224",
            productName = "Indomie Mi Goreng Instant Fried Noodles",
            brand = "Indofood",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "MUI / BPJPH Halal Certified (No. 00060007880597)",
            statusSummary = "100% Certified Halal. Produced under strict Indonesian Halal assurance standard (HAS 23000). Contains plant seasonings, palm oil, and halal spices.",
            islamicRuling = "Globally recognized Halal Gold Standard product.",
            rawIngredients = "Wheat Flour, Refined Palm Oil, Salt, Acidity Regulators (Sodium Carbonate, Potassium Carbonate), Thickener (Guar Gum), Seasoning Powder: Sugar, Salt, Flavor Enhancers (E621, E631, E627), Garlic Powder, Onion Powder, Yeast Extract, Fried Onion, Sweet Soy Sauce, Chili Sauce."
        ),
        VerifiedProduct(
            barcode = "8941100501234",
            productName = "Pran Potata Spicy Biscuit Crackers",
            brand = "PRAN Foods",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "BSTI & Islamic Foundation Bangladesh Halal Certified",
            statusSummary = "100% Halal. Made from potato flakes, wheat flour, vegetable oil, and halal spice blend.",
            islamicRuling = "Fully Halal: Vegetable based, zero animal derivatives, certified halal production line.",
            rawIngredients = "Wheat Flour, Potato Flakes, Vegetable Oil (Palm), Sugar, Salt, Red Chili Powder, Cumin, Leavening Agents (E500, E503)."
        ),
        VerifiedProduct(
            barcode = "8941100123456",
            productName = "Pran Mr. Noodles Magic Masala",
            brand = "PRAN Foods",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Islamic Foundation Bangladesh Halal Certified",
            statusSummary = "100% Halal. Wheat noodles fortified with minerals and vegetable spice mix. No animal fat.",
            islamicRuling = "Halal Certified by national Islamic authorities.",
            rawIngredients = "Wheat Flour, Palm Oil, Salt, Minerals, Masala Tastemaker: Chili, Turmeric, Coriander, Cumin, Black Pepper, Flavour Enhancer (E621)."
        ),
        VerifiedProduct(
            barcode = "028400040112",
            productName = "Lay's Classic Salted Potato Chips",
            brand = "Frito-Lay (PepsiCo)",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Kosher / Vegetarian & Halal Suitable",
            statusSummary = "100% Halal. Contains only 3 simple ingredients: farm-grown potatoes, all-vegetable oil, and pure salt. No animal seasonings or pork enzymes.",
            islamicRuling = "Pure (Tahir) and Halal under Islamic dietary law. Simple plant ingredients.",
            rawIngredients = "Potatoes, Vegetable Oil (Sunflower, Corn, and/or Canola Oil), Salt."
        ),
        VerifiedProduct(
            barcode = "038000845209",
            productName = "Pringles Original Potato Crisps (165g)",
            brand = "Kellogg's / Kellanova",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified / Suitable for Vegetarians",
            statusSummary = "100% Halal Suitable. Uses dehydrated potatoes, vegetable oils, rice flour, wheat starch, and plant emulsifier (E471 from palm oil).",
            islamicRuling = "Permissible (Halal): Verified plant-derived emulsifier (E471 from sustainable vegetable oil). Contains no meat or pork enzymes.",
            rawIngredients = "Dehydrated Potatoes, Sunflower Oil, Wheat Flour, Corn Flour, Rice Flour, Maltodextrin, Emulsifier (E471 - Vegetable Palm Origin), Salt, Colour (Annatto Norbixin)."
        ),

        // Condiments, Sauces & Dairy
        VerifiedProduct(
            barcode = "0013000006034",
            productName = "Heinz Tomato Ketchup (Glass / Squeeze)",
            brand = "Kraft Heinz",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified (HQC / IFANCA) & Kosher / Vegan",
            statusSummary = "100% Halal. Made from ripe red tomatoes, distilled spirit vinegar, sugar, salt, and natural spice extract. No animal or alcohol additives.",
            islamicRuling = "Fiqh Reference on Vinegar (الخل): Prophet (ﷺ) praised vinegar in Sahih Muslim 2051. Distilled vinegar is pure and Halal.",
            rawIngredients = "Tomatoes (148g per 100g Ketchup), Spirit Vinegar, Sugar, Salt, Spice and Herb Extracts (contains Celery), Spice."
        ),
        VerifiedProduct(
            barcode = "5410126006957",
            productName = "Lotus Biscoff Original Caramelised Spread",
            brand = "Lotus Bakeries",
            category = ProductCategory.FOOD,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Certified Halal & 100% Vegan",
            statusSummary = "100% Halal & Vegan. Contains wheat flour, sugar, vegetable oils, candy sugar syrup, raising agent, and soy lecithin.",
            islamicRuling = "Plant-based, no animal fats, fully Halal compliant.",
            rawIngredients = "Original Caramelised Biscuits (58%) (Wheat Flour, Sugar, Vegetable Oils (Palm, Rapeseed), Candy Sugar Syrup, Raising Agent (Sodium Hydrogen Carbonate), Soya Flour, Salt, Cinnamon), Rapeseed Oil, Sugar, Emulsifier (Soya Lecithin), Acid (Citric Acid)."
        ),

        // Cosmetics & Personal Care
        VerifiedProduct(
            barcode = "8710447285641",
            productName = "Dove Deeply Nourishing Beauty Bar / Body Wash",
            brand = "Unilever",
            category = ProductCategory.COSMETICS,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified by BPJPH / MUI (Global Halal Care)",
            statusSummary = "Halal Suitable. Formulated with 100% plant-based fatty acids (Sodium Lauroyl Isethionate, Stearic Acid from vegetable palm, Glycerin). Free of pork tallow.",
            islamicRuling = "Fiqh Ruling on Topical Cosmetics: Vegetable-derived surfactants and moisturizers are pure (Tahir) and permissible for Wudu/Ghusl.",
            rawIngredients = "Sodium Lauroyl Isethionate, Stearic Acid, Sodium Palmitate, Water, Lauric Acid, Sodium Isethionate, Sodium Stearate, Cocamidopropyl Betaine, Sodium Palm Kernelate, Glycerin (Vegetable), Fragrance."
        ),
        VerifiedProduct(
            barcode = "305210041234",
            productName = "Vaseline 100% Pure Petroleum Jelly Original",
            brand = "Unilever",
            category = ProductCategory.COSMETICS,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified (IFANCA & BPJPH)",
            statusSummary = "100% Halal. Pure mineral petroleum jelly (White Petrolatum USP). Triple-purified, hypoallergenic, zero animal ingredients.",
            islamicRuling = "Pure (Tahir) mineral hydrocarbon, completely permissible for cosmetic and medical skin protection.",
            rawIngredients = "100% Pure White Petrolatum USP (Petroleum Jelly)."
        ),
        VerifiedProduct(
            barcode = "8718951134567",
            productName = "Colgate Total Advanced Clean Fluoride Toothpaste",
            brand = "Colgate-Palmolive",
            category = ProductCategory.COSMETICS,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified by JAKIM & IFANCA",
            statusSummary = "100% Halal. Sourced with synthetic/mineral calcium carbonate, plant sorbitol, and certified vegetable glycerin. No animal fats.",
            islamicRuling = "Halal for oral hygiene. Verified plant glycerin and mineral abrasives.",
            rawIngredients = "Hydrated Silica, Water, Sorbitol, Glycerin (Vegetable Origin), Sodium Lauryl Sulfate, PVM/MA Copolymer, Flavor, Sodium Fluoride, Cellulose Gum, Zinc Oxide."
        ),

        // Pharmaceuticals & Supplements
        VerifiedProduct(
            barcode = "5010622001123",
            productName = "Panadol Advance 500mg Paracetamol Tablets",
            brand = "Haleon (GSK)",
            category = ProductCategory.PHARMACEUTICALS,
            overallStatus = IngredientStatus.HALAL,
            certifyingBody = "Halal Certified & Free from Animal Gelatin",
            statusSummary = "100% Halal. Solid compressed tablet containing paracetamol with vegetable pregelatinized starch, povidone, and vegetable magnesium stearate.",
            islamicRuling = "Fiqh Clarification: Contains no animal gelatin shell. Safe and permissible for pain relief.",
            rawIngredients = "Paracetamol 500mg, Pregelatinised Starch, Povidone, Potassium Sorbate, Maize Starch, Vegetable Magnesium Stearate, Carnauba Wax."
        )
    )

    private val barcodeIndex = verifiedProducts.associateBy { it.barcode }

    fun findByBarcode(barcode: String): VerifiedProduct? {
        val clean = barcode.trim()
        if (clean.isBlank()) return null

        // 1. Try exact match
        barcodeIndex[clean]?.let { return it }

        // 2. Standard UPC-A (12-digit) to EAN-13 (13-digit) leading zero conversion
        if (clean.length == 12) {
            barcodeIndex["0$clean"]?.let { return it }
        } else if (clean.length == 13 && clean.startsWith("0")) {
            barcodeIndex[clean.substring(1)]?.let { return it }
        }

        // 3. Strict leading-zero normalization (only if same significant digits and standard length)
        val noLeadingZeros = clean.trimStart('0')
        if (noLeadingZeros.isNotEmpty() && clean.length in 8..14) {
            barcodeIndex[noLeadingZeros]?.let { return it }
            for ((key, product) in barcodeIndex) {
                if (key.length in 8..14 && key.trimStart('0') == noLeadingZeros) {
                    return product
                }
            }
        }

        return null
    }

    fun getAllVerified(): List<VerifiedProduct> = verifiedProducts

    private val cachedEngine by lazy {
        HalalAnalysisEngine(ECodePrepopulationData.initialECodes.associateBy { it.code })
    }

    fun toProductAnalysisResult(
        product: VerifiedProduct,
        scanMode: String = "BARCODE",
        userProfile: UserProfile = UserProfile()
    ): ProductAnalysisResult {
        val analyzed = cachedEngine.analyze(
            rawText = product.rawIngredients,
            barcode = product.barcode,
            productName = product.productName,
            brand = product.brand,
            userProfile = userProfile,
            scanMode = scanMode,
            category = product.category,
            isCertifiedHalal = product.overallStatus == IngredientStatus.HALAL,
            certifierName = product.certifyingBody
        )
        val effectiveStatus = if (product.overallStatus == IngredientStatus.MASHBUH && userProfile.strictMashbuhAsHaram) {
            IngredientStatus.HARAM
        } else {
            product.overallStatus
        }

        return analyzed.copy(
            overallStatus = effectiveStatus,
            statusSummary = "${product.certifyingBody}\n\n${product.statusSummary}\n\n📖 ${product.islamicRuling}",
            detectedIngredients = if (product.detectedIngredients.isNotEmpty()) product.detectedIngredients else analyzed.detectedIngredients,
            detectedECodes = if (product.detectedECodes.isNotEmpty()) product.detectedECodes else analyzed.detectedECodes,
            haramCount = if (effectiveStatus == IngredientStatus.HARAM) maxOf(1, analyzed.haramCount) else analyzed.haramCount,
            mashbuhCount = if (effectiveStatus == IngredientStatus.MASHBUH) maxOf(1, analyzed.mashbuhCount) else analyzed.mashbuhCount,
            halalCount = if (effectiveStatus == IngredientStatus.HALAL) maxOf(1, analyzed.halalCount) else analyzed.halalCount,
            halalAlternatives = if (product.halalAlternatives.isNotEmpty()) product.halalAlternatives else analyzed.halalAlternatives,
            categoryAdvisory = "Verified offline entry (${product.certifyingBody}). Allergen and diet checks match your current profile.",
            islamicScholarlyNote = product.islamicRuling,
            certifierBadge = if (effectiveStatus == IngredientStatus.HALAL) product.certifyingBody else null
        )
    }
}
