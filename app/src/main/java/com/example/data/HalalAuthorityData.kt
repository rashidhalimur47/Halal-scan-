package com.example.data

import com.example.model.HalalAlternativeItem
import com.example.model.HalalAuthority

object HalalAuthorityData {

    val authorities: List<HalalAuthority> = listOf(
        HalalAuthority(
            id = "jakim",
            acronym = "JAKIM",
            fullName = "Jabatan Kemajuan Islam Malaysia",
            country = "Malaysia",
            region = "Southeast Asia",
            flagEmoji = "🇲🇾",
            status = "Global Gold Standard (Government Body)",
            description = "Malaysia's federal government agency overseeing Halal certification. Recognised worldwide as one of the strictest and most comprehensive standards (MS 1500).",
            slaughterStandard = "Strict Zabiha, manual slaughter, reversible stunning under tight supervision.",
            verificationUrl = "https://www.halal.gov.my",
            logoDescription = "Circular emblem with 8-pointed star, 'HALAL' in Arabic (حلال) and Roman text, featuring Malaysia MS standard."
        ),
        HalalAuthority(
            id = "muis",
            acronym = "MUIS",
            fullName = "Majlis Ugama Islam Singapura",
            country = "Singapore",
            region = "Southeast Asia",
            flagEmoji = "🇸🇬",
            status = "Statutory Government Authority",
            description = "Statutory board of the Singapore Government under the Ministry of Culture, Community and Youth. Administers Halal certification for local and exported goods.",
            slaughterStandard = "Zabiha slaughter requirements, zero animal stunning exceptions without veterinary compliance.",
            verificationUrl = "https://www.muis.gov.sg",
            logoDescription = "Circular badge with distinct black-and-green 'HALAL SINGAPORE' ring with MUIS crescent moon crest."
        ),
        HalalAuthority(
            id = "ifanca",
            acronym = "IFANCA",
            fullName = "Islamic Food and Nutrition Council of America",
            country = "United States & Global",
            region = "North America & International",
            flagEmoji = "🇺🇸",
            status = "Leading Global Certifier (NGO)",
            description = "Based in Chicago, USA. One of the oldest and largest non-profit Halal certifying agencies, certifying thousands of global brands including PepsiCo, Abbott, and Cargill.",
            slaughterStandard = "Requires Muslim slaughterman, blessing before dispatch, full traceability.",
            verificationUrl = "https://www.ifanca.org",
            logoDescription = "Distinctive 'Crescent-M' (a stylized crescent moon wrapping around the letter M) with the word 'HALAL' inside."
        ),
        HalalAuthority(
            id = "hmc",
            acronym = "HMC",
            fullName = "Halal Monitoring Committee",
            country = "United Kingdom",
            region = "Europe",
            flagEmoji = "🇬🇧",
            status = "Strict Non-Stun Standard (UK)",
            description = "The UK's most rigorous non-governmental certification and daily monitoring service for meat and processed poultry products.",
            slaughterStandard = "100% Non-Stunned, hand-slaughtered by practicing Muslims with daily on-site physical monitors.",
            verificationUrl = "https://www.halalhmc.org",
            logoDescription = "Green shield with bold white letters 'HMC' and serialized certificate authorization code."
        ),
        HalalAuthority(
            id = "bpjph_mui",
            acronym = "BPJPH / MUI",
            fullName = "Badan Penyelenggara Jaminan Produk Halal & Majelis Ulama Indonesia",
            country = "Indonesia",
            region = "Southeast Asia",
            flagEmoji = "🇮🇩",
            status = "National Mandatory Authority",
            description = "Under Indonesia's Ministry of Religious Affairs. Regulates the mandatory Halal law for all food, beverage, and cosmetics circulating in Indonesia.",
            slaughterStandard = "HAS 23000 standard with complete halal supply chain assurance.",
            verificationUrl = "https://halal.go.id",
            logoDescription = "Modern stylized purple Gunungan / dome crest containing Arabic calligraphy of 'Halal'."
        ),
        HalalAuthority(
            id = "sanha",
            acronym = "SANHA",
            fullName = "South African National Halaal Authority",
            country = "South Africa",
            region = "Africa",
            flagEmoji = "🇿🇦",
            status = "Leading African Certifier",
            description = "Premier non-profit Islamic organization dedicated to certifying and monitoring Halaal food products throughout Southern Africa and exported worldwide.",
            slaughterStandard = "Muslim slaughterers with dedicated Halaal operational inspection team.",
            verificationUrl = "https://www.sanha.org.za",
            logoDescription = "Circular emblem with green SANHA typography, globe background, and Arabic 'حلال'."
        ),
        HalalAuthority(
            id = "hfce",
            acronym = "HFCE",
            fullName = "Halal Food Council of Europe",
            country = "Belgium & EU",
            region = "Europe",
            flagEmoji = "🇪🇺",
            status = "European Standard Certifier",
            description = "Based in Brussels, Belgium. Specializes in auditing European manufacturing plants that export halal dairy, confectionery, and meat globally.",
            slaughterStandard = "European Union hygiene compliance combined with traditional Shariah slaughter protocols.",
            verificationUrl = "https://www.hfce.eu",
            logoDescription = "Oval badge with 'Halal Food Council of Europe' text surrounding green crescent."
        ),
        HalalAuthority(
            id = "esma_gso",
            acronym = "ESMA / GSO",
            fullName = "Gulf Standardization Organization & Halal National Mark",
            country = "United Arab Emirates & GCC",
            region = "Middle East",
            flagEmoji = "🇦🇪",
            status = "GCC Unified Standard",
            description = "The official national standard of the UAE and Gulf Cooperation Council (GSO 2055-1) regulating all food imports and domestic manufacturing.",
            slaughterStandard = "Unified GCC Halal standard, strictly prohibiting porcine elements and unapproved stunning.",
            verificationUrl = "https://www.gso.org.sa",
            logoDescription = "National Halal Mark of UAE featuring the golden Falcon and Arabic calligraphy."
        )
    )

    val smartAlternatives: List<HalalAlternativeItem> = listOf(
        HalalAlternativeItem(
            originalIngredient = "Pork Gelatin / Unspecified Gelatin",
            recommendedAlternative = "Agar-Agar (E406), Fruit Pectin (E440), Carrageenan (E407), or 100% Halal Bovine / Fish Gelatin",
            category = "Gelling & Confectionery",
            certifiedBrands = listOf("Halal Haribo (Turkey)", "Bebeto Gummies", "Dandies Vegan Marshmallows", "Purely Delicious Pectin Treats"),
            reasonWhySafe = "Agar-Agar and Pectin are 100% plant-derived from sea algae and fruit peels, making them naturally Halal."
        ),
        HalalAlternativeItem(
            originalIngredient = "E120 Carmine / Cochineal Red Dye",
            recommendedAlternative = "Beetroot Red / Beet Juice (E162), Anthocyanins (E163), Paprika Extract (E160c), Lycopene (E160d)",
            category = "Food Coloring",
            certifiedBrands = listOf("Red 40 (Synthetic)", "Natural Beetroot Concentrates", "Organic Berry Extracts"),
            reasonWhySafe = "Plant extracts and mineral pigments carry zero insect or animal residue, complying with all Sunni madhahib."
        ),
        HalalAlternativeItem(
            originalIngredient = "Doubtful E471 (Mono- and Diglycerides)",
            recommendedAlternative = "100% Plant-Origin Soy Lecithin (E322), Sunflower Lecithin, or Certified Vegetable E471",
            category = "Emulsifiers & Bakery",
            certifiedBrands = listOf("Dave's Killer Bread", "Nature's Own (Kosher/Halal)", "Almarai Bakery", "Schär Gluten-Free"),
            reasonWhySafe = "Vegetable-derived fatty acids and plant lecithins avoid all slaughter and porcine cross-contamination."
        ),
        HalalAlternativeItem(
            originalIngredient = "Animal Rennet & Non-Vegetarian Whey",
            recommendedAlternative = "Microbial Rennet, Fungal Enzymes, or Plant-Based Cultured Cheeses",
            category = "Dairy & Cheese",
            certifiedBrands = listOf("Kerrygold (Vegetarian Rennet)", "Cabot Halal Certified Cheddar", "Puck Cheese", "Almarai"),
            reasonWhySafe = "Microbial enzymes are produced via fermentation without any calf stomach extraction."
        ),
        HalalAlternativeItem(
            originalIngredient = "Pork Bacon / Ham / Sausage",
            recommendedAlternative = "100% Halal Certified Dhabihah Beef Bacon, Turkey Bacon, or Plant Bacon",
            category = "Meat & Charcuterie",
            certifiedBrands = listOf("Midamar Halal", "Crescent Foods", "Al Safa Halal", "Tahir Halal Meats"),
            reasonWhySafe = "Hand-slaughtered by practicing Muslims according to strict Islamic Zabiha regulations."
        ),
        HalalAlternativeItem(
            originalIngredient = "Alcohol / Wine Extracts in Desserts & Sauces",
            recommendedAlternative = "Pure Vanilla in Vegetable Glycerin, Pomegranate Molasses, Sparkling Apple Cider (0.0%)",
            category = "Flavorings & Sauces",
            certifiedBrands = listOf("Simply Organic Alcohol-Free Vanilla", "Trader Joe's Non-Alcoholic Extracts", "Martinelli's Sparkling Juice"),
            reasonWhySafe = "Glycerin and water extractions provide rich aroma without intoxicating ethanol compounds."
        ),
        HalalAlternativeItem(
            originalIngredient = "L-Cysteine (E920) from Human Hair / Animal Feathers",
            recommendedAlternative = "Microbial / Synthetic L-Cysteine or Ascorbic Acid (Vitamin C / E300) Dough Conditioners",
            category = "Bread & Bakery Dough",
            certifiedBrands = listOf("Bimbo Halal Lines", "Al-Kabeer Breads", "Artisan Sourdough with Long Fermentation"),
            reasonWhySafe = "Synthetic and microbial conditioners eliminate human hair and unslaughtered poultry feather usage."
        )
    )

    fun getAlternativesForIngredients(ingredientsText: String): List<HalalAlternativeItem> {
        val lower = ingredientsText.lowercase()
        return smartAlternatives.filter { alt ->
            when {
                alt.originalIngredient.contains("Gelatin", ignoreCase = true) && (lower.contains("gelatin") || lower.contains("gelatine") || lower.contains("e441")) -> true
                alt.originalIngredient.contains("Carmine", ignoreCase = true) && (lower.contains("carmine") || lower.contains("cochineal") || lower.contains("e120")) -> true
                alt.originalIngredient.contains("E471", ignoreCase = true) && (lower.contains("e471") || lower.contains("diglyceride") || lower.contains("monoglyceride")) -> true
                alt.originalIngredient.contains("Rennet", ignoreCase = true) && (lower.contains("rennet") || lower.contains("whey") || lower.contains("pepsin")) -> true
                alt.originalIngredient.contains("Bacon", ignoreCase = true) && (lower.contains("bacon") || lower.contains("pork") || lower.contains("ham") || lower.contains("lard")) -> true
                alt.originalIngredient.contains("Alcohol", ignoreCase = true) && (lower.contains("alcohol") || lower.contains("wine") || lower.contains("rum") || lower.contains("beer") || lower.contains("liqueur")) -> true
                alt.originalIngredient.contains("L-Cysteine", ignoreCase = true) && (lower.contains("l-cysteine") || lower.contains("e920") || lower.contains("cysteine")) -> true
                else -> false
            }
        }.ifEmpty {
            // Default generic fallback alternatives for any doubtful/prohibited food item
            listOf(smartAlternatives[0], smartAlternatives[2])
        }
    }
}
