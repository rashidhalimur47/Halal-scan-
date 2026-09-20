package com.example.domain

import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import java.util.Locale

enum class FoodSubCategory(val displayName: String) {
    ANIMAL_FATS("Animal Fats & Lipids"),
    ENZYMES_CULTURES("Enzymes & Cultures"),
    COLORS_PRESERVATIVES("Food Colors & Preservatives"),
    ECODES_EMULSIFIERS("E-Codes & Emulsifiers")
}

class HalalAnalysisEngine(
    private val localECodesMap: Map<String, ECode>
) {

    data class HaramRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val alternativeTip: String = "",
        val applicableCategory: ProductCategory? = null,
        val subCategory: FoodSubCategory? = null
    )

    data class MashbuhRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val alternativeTip: String = "",
        val applicableCategory: ProductCategory? = null,
        val subCategory: FoodSubCategory? = null
    )

    data class SpecialHalalRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val applicableCategory: ProductCategory? = null,
        val subCategory: FoodSubCategory? = null
    )

    private val specialHalalRules = listOf(
        // Vinegars (الخل) - Sahih Muslim 2051 & Istihala Fiqh principle
        SpecialHalalRule("wine vinegar", "100% Permissible (Halal): Under Islamic Fiqh consensus (Hanafi, Maliki, Shafi'i, Hanbali) and complete chemical transformation (Istihala), wine completely converted into vinegar is pure (Tahir) and Halal.", "Hadith: «نِعْمَ الْإِدَامُ الْخَلُّ» (Sahih Muslim 2051: 'What an excellent condiment vinegar is!')", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("red wine vinegar", "Permissible (Halal): Transformed vinegar. Chemical alcohol is fully converted to acetic acid (Istihala).", "Fiqh Principle: Complete transformation of intoxicant into non-intoxicant acidic vinegar renders it pure.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("white wine vinegar", "Permissible (Halal): Completely fermented and converted acetic vinegar.", "Sahih Muslim 2051", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("cider vinegar", "Permissible (Halal): Apple cider vinegar completely converted to acetic acid.", "Islamic Fiqh Academy Standard", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("spirit vinegar", "Permissible (Halal): Distilled agricultural vinegar.", "Sahih Muslim 2051", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("balsamic vinegar", "Permissible (Halal): Traditional grape must vinegar.", "Permissible condiment", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),

        // Sugar Alcohols / Polyols (Sweeteners)
        SpecialHalalRule("sorbitol", "Permissible (Halal): Sugar alcohol (polyol) derived from corn glucose. Non-intoxicating sweetener.", "Default Permissibility (Al-Asl al-Ibahah)", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("mannitol", "Permissible (Halal): Plant sugar polyol. Non-intoxicating.", "Default Permissibility", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("xylitol", "Permissible (Halal): Birch/corn plant sugar polyol.", "Default Permissibility", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("erythritol", "Permissible (Halal): Fermented glucose sweetener.", "Default Permissibility", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("maltitol", "Permissible (Halal): Hydrogenated maltose polyol.", "Default Permissibility", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),

        // Natural Extracts / Plant Lecithin
        SpecialHalalRule("soy lecithin", "100% Halal: Extracted from soybean oil (E322).", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("soya lecithin", "100% Halal: Extracted from soybean oil (E322).", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("sunflower lecithin", "100% Halal: Extracted from sunflower seeds (E322).", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("rapeseed lecithin", "100% Halal: Plant derived (E322).", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("marine collagen", "Permissible (Halal): Extracted from fish scales and skin. All fish/sea creatures are Halal.", "Quran (Surah Al-Ma'idah: 96): «أُحِلَّ لَكُمْ صَيْدُ الْبَحْرِ وَطَعَامُهُ»", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("fish gelatin", "100% Halal: Gelatin extracted from sea fish collagen.", "Surah Al-Ma'idah: 96", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("agar-agar", "100% Halal: Plant gelling agent from red seaweed (E406).", "Plant/Algae Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("pectin", "100% Halal: Gelling agent extracted from citrus fruit peels and apples (E440).", "Fruit Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("carrageenan", "100% Halal: Extracted from edible red seaweed (E407).", "Sea Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),

        // New Plant, Mineral and Inherently Halal Food Additives
        SpecialHalalRule("plant lecithin", "100% Halal: Plant derived emulsifier E322.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("vegetable lecithin", "100% Halal: Botanical emulsifier E322.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("lecithin", "100% Halal: Sourced from soybean, sunflower, or rapeseed E322.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("cocoa butter", "100% Halal: Extracted from cacao beans.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("shea butter", "100% Halal: Natural vegetable fat from shea tree nuts.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("palm oil", "100% Halal: Sourced from palm fruit.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("coconut oil", "100% Halal: Sourced from coconuts.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("sunflower oil", "100% Halal: Sourced from sunflower seeds.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("soybean oil", "100% Halal: Sourced from soybeans.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("olive oil", "100% Halal: Sourced from olives.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("canola oil", "100% Halal: Sourced from rapeseed.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("corn oil", "100% Halal: Sourced from corn.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("vegetable oil", "100% Halal: Plant derived edible oil.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("vegetable oils", "100% Halal: Blend of plant oils.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("vegetable fat", "100% Halal: Plant derived shortening/fat.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("vegetable fats", "100% Halal: Plant fats.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("vegetable shortening", "100% Halal: Sourced entirely from plant oils.", "Plant Origin", subCategory = FoodSubCategory.ANIMAL_FATS),
        SpecialHalalRule("corn starch", "100% Halal: Plant starch.", "Plant Origin"),
        SpecialHalalRule("potato starch", "100% Halal: Plant starch.", "Plant Origin"),
        SpecialHalalRule("tapioca starch", "100% Halal: Plant starch.", "Plant Origin"),
        SpecialHalalRule("wheat starch", "100% Halal: Plant starch.", "Plant Origin"),
        SpecialHalalRule("modified starch", "100% Halal: Food starch.", "Plant Origin"),
        SpecialHalalRule("dextrose", "100% Halal: Simple glucose from corn.", "Plant Origin"),
        SpecialHalalRule("glucose", "100% Halal: Simple sugar from corn.", "Plant Origin"),
        SpecialHalalRule("fructose", "100% Halal: Fruit sugar.", "Plant Origin"),
        SpecialHalalRule("sucrose", "100% Halal: Sugar cane/beet sweetener.", "Plant Origin"),
        SpecialHalalRule("lactose", "100% Halal: Milk sugar from dairy. Pure and permissible.", "Default Permissibility"),
        SpecialHalalRule("stevia", "100% Halal: Plant sweetener.", "Plant Origin"),
        SpecialHalalRule("aspartame", "100% Halal: Synthetic sweetener.", "Default Permissibility"),
        SpecialHalalRule("sucralose", "100% Halal: Synthetic sweetener.", "Default Permissibility"),
        SpecialHalalRule("acesulfame potassium", "100% Halal: Synthetic sweetener E950.", "Default Permissibility"),
        SpecialHalalRule("acesulfame k", "100% Halal: Synthetic sweetener.", "Default Permissibility"),
        SpecialHalalRule("sodium benzoate", "100% Halal: Preservative E211.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("potassium sorbate", "100% Halal: Preservative E202.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("ascorbic acid", "100% Halal: Vitamin C antioxidant E300.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("tocopherol", "100% Halal: Vitamin E antioxidant E306.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("gum arabic", "100% Halal: Tree gum E414.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("guar gum", "100% Halal: Seed gum E412.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("xanthan gum", "100% Halal: Fermented plant sugar E415.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("locust bean gum", "100% Halal: Carob seed gum E410.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("gellan gum", "100% Halal: Fermented plant sugar E418.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("cellulose", "100% Halal: Plant fiber E460.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("microcrystalline cellulose", "100% Halal: Refined plant fiber.", "Plant Origin", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("baking powder", "100% Halal: Mineral leavening agent.", "Default Permissibility"),
        SpecialHalalRule("baking soda", "100% Halal: Mineral leavening agent.", "Default Permissibility"),
        SpecialHalalRule("sodium bicarbonate", "100% Halal: Mineral leavening agent.", "Default Permissibility"),
        SpecialHalalRule("monosodium glutamate", "100% Halal: Flavor enhancer MSG E621 from plant starch.", "Default Permissibility"),
        SpecialHalalRule("msg", "100% Halal: Flavor enhancer E621 from plant starch.", "Default Permissibility"),
        SpecialHalalRule("citric acid monohydrate", "100% Halal: Food acidulant E330.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("malic acid", "100% Halal: Fruit acidulant E296.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("lactic acid", "100% Halal: Fermented plant carbohydrate E270.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("tartaric acid", "100% Halal: Grape fruit acidulant E334.", "Default Permissibility", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        SpecialHalalRule("calcium phosphate", "100% Halal: Mineral supplement E341.", "Default Permissibility"),
        SpecialHalalRule("sodium phosphate", "100% Halal: Mineral emulsifying salt E339.", "Default Permissibility", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        SpecialHalalRule("carmine-free", "100% Halal: Verified free from E120 insect colorant.", "Safeguard Guarantee"),
        SpecialHalalRule("gelatin-free", "100% Halal: Verified free from animal gelatin.", "Safeguard Guarantee"),

        // Common pure plant/mineral/inherently Halal ingredients
        SpecialHalalRule("water", "100% Halal: Pure water is the baseline of purity in Islam (Tahir & Mutahir).", "Quran (Surah Al-Anfal: 11): «وَيُنَزِّلُ عَلَيْكُم مِّنَ السَّمَاءِ مَاءً لِّيُطَهِّرَكُم بِهِ»"),
        SpecialHalalRule("salt", "100% Halal: Pure mineral sodium chloride.", "Default Permissibility"),
        SpecialHalalRule("sugar", "100% Halal: Sucrose derived from sugarcane or sugar beets.", "Plant Origin"),
        SpecialHalalRule("rice", "100% Halal: Pure agricultural cereal grain.", "Plant Origin"),
        SpecialHalalRule("wheat", "100% Halal: Pure grain gluten protein.", "Plant Origin"),
        SpecialHalalRule("flour", "100% Halal: Ground grain flour.", "Plant Origin"),
        SpecialHalalRule("coconut", "100% Halal: Botanical fruit.", "Plant Origin"),
        SpecialHalalRule("garlic", "100% Halal: Botanical vegetable.", "Plant Origin"),
        SpecialHalalRule("onion", "100% Halal: Botanical vegetable.", "Plant Origin"),
        SpecialHalalRule("pepper", "100% Halal: Botanical spice.", "Plant Origin"),
        SpecialHalalRule("chili", "100% Halal: Botanical spice.", "Plant Origin"),
        SpecialHalalRule("spices", "100% Halal: Ground botanical herbs/spices.", "Plant Origin"),
        SpecialHalalRule("yeast", "100% Halal: Standard fungal baker's/active dry yeast (Saccharomyces cerevisiae).", "Fungal Origin"),
        SpecialHalalRule("milk", "100% Halal: Pure milk from clean animals (cattle/sheep/goats).", "Quran (Surah An-Nahl: 66): «مِّمَّا فِي بُطُونِهِ مِن بَيْنِ فَرْثٍ وَدَمٍ لَّبَنًا خَالِصًا سَائِغًا لِّلشَّارِبِينَ»"),
        SpecialHalalRule("honey", "100% Halal: Natural bee honey.", "Quran (Surah An-Nahl: 69): «يَخْرُجُ مِن بُطُونِهَا شَرَابٌ مُّخْتَلِفٌ أَلْوَانُهُ فِيهِ شِفَاءٌ لِّلنَّاسِ»"),
        SpecialHalalRule("citric acid", "100% Halal: Plant/microbial fermented acidulant (E330).", "Default Permissibility"),
        SpecialHalalRule("potato", "100% Halal: Pure botanical starch.", "Plant Origin"),
        SpecialHalalRule("tomato", "100% Halal: Pure botanical fruit/vegetable.", "Plant Origin"),
        SpecialHalalRule("vanilla", "100% Halal: Vanilla bean extract (non-alcoholic carrier/powder).", "Plant Origin"),
        SpecialHalalRule("cocoa", "100% Halal: Ground cocoa bean powder.", "Plant Origin"),
        SpecialHalalRule("chocolate", "100% Halal: Cocoa bean and sugar derivative.", "Plant Origin"),
        SpecialHalalRule("campa", "Permissible (Halal): Campa / Campa Cola carbonated soft drink is 100% Halal. All its ingredients (carbonated water, sugar, caffeine, caramel colour, citric acid, and plant-derived flavourings) are completely lawful.", "All non-alcoholic soft drinks/sodas are permissible (Halal) by default.")
    )

    private val haramRules = listOf(
        // Pork / Swine & Derivatives
        HaramRule("pork", "Derived from pig/swine. Strictly prohibited (Haram) in Islam.", "Quran (2:173, 5:3): «إِنَّمَا حَرَّمَ عَلَيْكُمُ الْمَيْتَةُ وَالدَّمَ وَلَحْمَ الْخِنزِيرِ»", "Choose certified Halal beef, lamb, poultry, or plant proteins.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("swine", "Swine/pig derivative.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal certified meats.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("porcine", "Pig/swine derivative. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Look for bovine halal or vegetable derivatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("lard", "Rendered pig fat. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use vegetable shortening, olive oil, sunflower oil, or butter.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork fat", "Swine adipose fat.", "Quran (Surah Al-Baqarah: 173)", "Use 100% vegetable oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork gelatin", "Gelatin extracted from pig skin and bones. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use Agar-Agar (E406), Pectin (E440), or 100% Halal Bovine Gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("porcine gelatin", "Swine bone/skin collagen.", "Quran (Surah Al-Baqarah: 173)", "Look for Halal Bovine or Fish Gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("bacon", "Cured pork meat.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal Beef Bacon or Smoked Turkey Bacon.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("ham", "Cured pork leg.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal deli slices.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pepperoni", "Traditional pepperoni contains pork unless explicitly marked Halal Beef.", "Quran (Surah Al-Baqarah: 173)", "Select 100% Halal Certified Beef Pepperoni.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("porcine pepsin", "Enzyme extracted from swine stomach mucosa.", "Quran (Surah Al-Baqarah: 173)", "Choose microbial or plant enzymes (Papain, Bromelain).", subCategory = FoodSubCategory.ENZYMES_CULTURES),

        // 50+ New Pork & Haram Derivatives
        HaramRule("gelatin (pig)", "Gelatin sourced from swine.", "Quran (2:173)", "Use Agar-agar or bovine halal gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork lard", "Pig fat shortening.", "Quran (2:173)", "Use vegetable oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork byproduct", "Any food ingredient derived from pigs.", "Quran (2:173)", "Choose 100% Halal certified items.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("swine fat", "Adipose pig fat tissue.", "Quran (2:173)", "Choose vegetable oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pig skin", "Swine pork skin. Prohibited.", "Quran (2:173)", "Avoid pig derivatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("bacon grease", "Fat rendering from pork bacon. Haram.", "Quran (2:173)", "Use vegetable butter.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("animal fat (pork)", "Pork fat used in processed goods.", "Quran (2:173)", "Select vegetable fat.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("hog fat", "Pig fat. Strictly Haram.", "Quran (2:173)", "Choose palm or soy fat.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("porcine liver", "Pig liver ingredient.", "Quran (2:173)", "Choose Halal beef/poultry.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pig brain", "Swine brain tissue. Haram.", "Quran (2:173)", "Choose Halal certified food.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork meat", "Pork meat. Prohibited.", "Quran (2:173)", "Choose halal meats.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork sausage", "Sausage casing or meat containing pork.", "Quran (2:173)", "Select halal chicken/beef sausage.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork rind", "Crisp pig skin snack.", "Quran (2:173)", "Choose potato chips or plant snacks.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork bone", "Swine bone broth or calcium.", "Quran (2:173)", "Choose mineral alternatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pig blood", "Pig blood or animal blood. Prohibited.", "Quran (2:173)", "Choose vegetable alternatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork enzyme", "Enzymes from swine stomach or pancreas.", "Quran (2:173)", "Choose plant-derived or microbial enzymes.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        HaramRule("pig pancreas", "Sourced from pig organs.", "Quran (2:173)", "Choose microbial alternatives.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        HaramRule("sow meat", "Female pig meat. Prohibited.", "Quran (2:173)", "Choose halal meat.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("gelatine porcine", "Pork gelatine.", "Quran (2:173)", "Choose fish gelatin or agar-agar.", subCategory = FoodSubCategory.ANIMAL_FATS),

        // Cochineal / Carmine (E120)
        HaramRule("carmine", "Red dye (E120 / CI 75470) made by crushing female cochineal insects. Prohibited in food and lip cosmetics under majority jurists (Hanafi, Shafi'i, Hanbali).", "Scholarly Consensus against land insects as Khaba'ith (Impure). Quran 7:157.", "Look for Beetroot Red (E162), Lycopene (E160d), or Anthocyanins (E163).", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("cochineal", "Crimson dye from crushed insects (E120).", "Majority Fiqh prohibition on consuming insects", "Choose plant-based natural food colours.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("carminic acid", "Acidic extract of cochineal insects (E120).", "Prohibited under standard Halal criteria (JAKIM/SANHA/HMC)", "Use fruit and vegetable colorants.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("ci 75470", "Carmine crimson colorant from crushed cochineal insects (lipsticks/blushes).", "Not suitable for Halal personal care.", "Choose mineral iron oxides (CI 77491) or plant dyes.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("carmine cochineal", "Insects-based red colorant.", "Consuming land insects is prohibited", "Use vegetable colors.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("e120 cochineal", "Red dye E120 from insect source.", "Impure bug extract", "Use lycopene.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("cochineal red", "Crimson red insect color E120.", "Impure bug extract", "Use paprika extract.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("carmine CI 75470", "Crushed insect colorant E120.", "Impure bug extract", "Use mineral color.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),

        // Ingestible Alcohol / Khamr
        HaramRule("alcohol", "Intoxicating beverage or additive. Strictly prohibited for consumption.", "Quran (Surah Al-Ma'idah: 90): «إِنَّمَا الْخَمْرُ وَالْمَيْسِرُ... رِجْسٌ مِّنْ عَمَلِ الشَّيْطَانِ فَاجْتَنِبُوهُ»", "Choose non-alcoholic and zero-alcohol drinks.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("ethanol", "Alcoholic solvent/additive for ingestion.", "Quran (Surah Al-Ma'idah: 90)", "Choose water or glycerin-based flavorings.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("ethyl alcohol", "Alcohol compound.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free products.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("wine", "Fermented alcoholic grape wine.", "Quran (Surah Al-Ma'idah: 90)", "Use pure grape juice or pomegranate molasses.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("beer", "Fermented alcoholic malt beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose 0.0% non-alcoholic malt drinks.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("rum", "Distilled alcoholic sugarcane spirit.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic rum flavoring essences.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("liquor", "Distilled alcoholic beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free beverages.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("brandy", "Distilled wine spirit.", "Quran (Surah Al-Ma'idah: 90)", "Choose non-alcoholic fruit extracts.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("liqueur", "Sweetened alcoholic beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free confectionery.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("mirin", "Sweet Japanese cooking wine (contains 14% alcohol).", "Quran (Surah Al-Ma'idah: 90)", "Use Hon-Mirin substitute (Kotteri Mirin with 0% alcohol) or honey with vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("sake", "Japanese rice wine (alcoholic).", "Quran (Surah Al-Ma'idah: 90)", "Use rice vinegar with a pinch of sugar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("calvados", "Apple brandy (contains alcohol).", "Quran (5:90)", "Choose non-alcoholic apple extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("cognac", "Grape brandy (contains alcohol).", "Quran (5:90)", "Choose non-alcoholic grape extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("vermouth", "Fortified alcoholic wine.", "Quran (5:90)", "Choose plant vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("cointreau", "Orange liqueur (alcoholic).", "Quran (5:90)", "Use orange zest/extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("grand marnier", "Orange liqueur (alcoholic).", "Quran (5:90)", "Use orange flavor extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("amaretto", "Almond liqueur (alcoholic).", "Quran (5:90)", "Use almond extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("schnapps", "Flavor distilled spirit.", "Quran (5:90)", "Use non-alcoholic fruit syrup.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("kahlua", "Coffee liqueur (contains alcohol).", "Quran (5:90)", "Use black coffee extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("baileys", "Irish cream liqueur.", "Quran (5:90)", "Use non-alcoholic milk flavor.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("champagne", "Sparkling wine (alcoholic).", "Quran (5:90)", "Use non-alcoholic sparkling apple juice.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("alcoholic cider", "Fermented apple juice.", "Quran (5:90)", "Use standard apple cider vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("absinthe", "Distilled anise spirit.", "Quran (5:90)", "Use aniseed spice extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("gin", "Distilled juniper spirit.", "Quran (5:90)", "Use herbal extracts.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("ale", "Fermented beer type.", "Quran (5:90)", "Use zero-alcohol soda.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("lager", "Fermented beer type.", "Quran (5:90)", "Use zero-alcohol soda.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("stout", "Dark fermented beer.", "Quran (5:90)", "Use carbonated water.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("mead", "Fermented honey wine.", "Quran (5:90)", "Use pure organic honey.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("ouzo", "Greek anise spirit.", "Quran (5:90)", "Use licorice or aniseed.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("soju", "Korean rice distilled spirit.", "Quran (5:90)", "Use sparkling water.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("grappa", "Grape brandy spirit.", "Quran (5:90)", "Use grape juice.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),

        // Blood, Animal Placenta, Human derivatives
        HaramRule("blood", "Animal blood or blood albumin.", "Quran (Surah Al-Baqarah: 173): «حُرِّمَتْ عَلَيْكُمُ الْمَيْتَةُ وَالدَّمُ»", "Choose vegetable or egg albumin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("placenta extract", "Animal or human placenta tissue. Prohibited in Islamic jurisprudence.", "Violation of human dignity (Quran 17:70) & impure animal matter", "Choose plant botanical peptides.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("human hair", "Harvested for uncertified L-cysteine (E920). Prohibited by Islamic Fiqh Academy.", "Quran (17:70): «وَلَقَدْ كَرَّمْنَا بَنِي آدَمَ» (Human body is sanctified)", "Choose synthetic or microbial fermented L-cysteine.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        HaramRule("bone phosphate", "E542 derived from unslaughtered animal bones.", "Haram animal bone extract", "Look for mineral dicalcium phosphate.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("gelatin (porcine)", "Gelatin explicitly sourced from pig skin and bones. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use Agar-Agar or Pectin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("gelatine (porcine)", "Gelatin explicitly sourced from pigs. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use Agar-Agar or Pectin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("pork collagen", "Collagen protein sourced from swine tissue. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use fish collagen or plant peptides.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("porcine collagen", "Collagen protein sourced from pigs. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use marine collagen.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("boar", "Wild pig meat. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use halal meats.", subCategory = FoodSubCategory.ANIMAL_FATS),
        HaramRule("beer batter", "Batter made with alcoholic beer.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic seltzer batter.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("white wine", "Contains intoxicating white wine.", "Quran (Surah Al-Ma'idah: 90)", "Use white wine vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("red wine", "Contains intoxicating red wine.", "Quran (Surah Al-Ma'idah: 90)", "Use red wine vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("sherry", "Intoxicating fortified wine.", "Quran (Surah Al-Ma'idah: 90)", "Use red cider vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("port wine", "Intoxicating fortified wine.", "Quran (Surah Al-Ma'idah: 90)", "Use vinegar.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("bourbon", "Intoxicating American whiskey.", "Quran (Surah Al-Ma'idah: 90)", "Use barley extract.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("whiskey", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic alternative.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("vodka", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic alternative.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("tequila", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic alternative.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        HaramRule("cochineal extract", "Crimson colorant (E120) derived from crushed cochineal insects.", "Consuming land insects is prohibited under standard Fiqh (Quran 7:157)", "Use red beetroot juice.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("e120", "E120 (Carmine/Cochineal) is a crimson food dye extracted from insects. Prohibited under standard Halal criteria (JAKIM/SANHA/HMC).", "Quran (Surah Al-A'raf: 157)", "Use vegetable coloring.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("carmine dye", "Colorant E120 sourced from crushed cochineal insects.", "Prohibited under standard Halal criteria", "Use organic food colors.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("carmine lake", "Aluminium salt of carmine dye (E120) from crushed insects.", "Prohibited under standard Halal criteria", "Use beetroot or paprika.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        HaramRule("natural red 4", "Chemical synonym for Carmine/Cochineal (E120). Prohibited insect dye.", "Prohibited under standard Halal criteria", "Use lycopene.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES)
    )

    private val mashbuhRules = listOf(
        // Gelatin
        MashbuhRule("gelatin", "Gelling agent from animal collagen. Halal ONLY if certified 100% Halal Bovine (Beef) or Fish. Mashbuh if uncertified in Western foods.", "Hadith Nu'man ibn Bashir (Bukhari 52, Muslim 1599): «فَمَنِ اتَّقَى الشُّبُهَاتِ اسْتَبْرَأَ لِدِينِهِ وَعِرْضِهِ»", "Look for Agar-Agar (E406), Pectin (E440), or certified Halal beef gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("gelatine", "Animal collagen of unverified origin (could be pork or non-dhabihah cattle).", "Bukhari 52, Muslim 1599", "Look for certified Halal gelatin or plant jellies.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("softgel capsule", "Capsule shells in pharmacy are predominantly made from animal gelatin.", "Guidance on verifying vegetarian HPMC capsules", "Request vegetarian / HPMC capsule alternatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("gelatin capsule", "Pharmaceutical capsule shell made of animal gelatin.", "Consult Muslim physician/pharmacist for alternatives", "Choose liquid or vegetable capsule (HPMC) formulations.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("beef gelatin", "Beef gelatin of unknown slaughter origin.", "Bukhari 52, Muslim 1599", "Choose certified Halal beef gelatin or fish gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("bovine gelatin", "Gelatin sourced from cows/cattle of unknown slaughter origin.", "Bukhari 52, Muslim 1599", "Select certified Halal bovine gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("gelatin (bovine)", "Bovine (beef) gelatin. Halal only if certified from animals slaughtered according to Shariah. In Western/non-certified products, it is often from non-dhabihah animals.", "Bukhari 52, Muslim 1599", "Look for certified Halal beef gelatin, fish gelatin, or plant alternatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("gelatin (animal)", "Gelatin of unverified animal source.", "Bukhari 52", "Select plant-derived alternatives like agar.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal gelatin", "Gelatin sourced from animals of unknown slaughter status.", "Bukhari 52", "Choose certified Halal or plant gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("bone gelatin", "Gelatin extracted from animal bones.", "Bukhari 52", "Choose plant or fish gelatin.", subCategory = FoodSubCategory.ANIMAL_FATS),

        // 60+ New Mashbuh Additives & Food Ingredients
        MashbuhRule("calf rennet", "Rennet enzyme from calf stomach. Mashbuh if calf was not slaughtered according to Shariah.", "Bukhari 52", "Choose microbial or fungal rennet.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("animal rennet", "Rennet from animal stomach. Doubtful unless certified Halal.", "Bukhari 52", "Look for microbial rennet.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("rennet", "Enzyme for cheese curdling. Halal if microbial/vegetarian; doubtful if from unverified animal source.", "Universal Islamic Guidance: Microbial rennet is 100% Halal. Animal rennet from uncertified slaughtered animals is classified as Mashbuh (doubtful).", "Look for 'Microbial Rennet' or 'Vegetarian Cheese'.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("pepsin", "Enzyme often extracted from pig or uncertified calf stomachs. Haram if porcine; Mashbuh if bovine.", "Quran (Surah Al-Ma'idah: 3) & Bukhari 52", "Choose plant or microbial enzyme.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("lipase", "Fat-splitting enzyme. Can be animal pancreatic (often porcine) or microbial.", "Doubtful enzyme source", "Look for microbial lipase.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("animal lipase", "Lipase fat-splitting enzyme from animal source.", "Bukhari 52", "Choose microbial lipase.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("pancreatin", "Enzyme mixture from animal pancreas.", "Bukhari 52", "Choose microbial alternatives.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("trypsin", "Proteolytic enzyme of animal origin.", "Bukhari 52", "Choose plant proteolytic enzymes (papain).", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("amylase (animal)", "Starch breaking enzyme from animal salivary glands.", "Bukhari 52", "Choose microbial amylase.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("whey powder", "Whey byproduct of cheese production.", "Bukhari 52", "Look for vegetarian whey powder.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("whey", "Cheese byproduct. Permissible if cheese used microbial rennet; doubtful if animal rennet was used.", "Bukhari 52", "Look for vegetarian whey or halal certified whey.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("sweet whey", "Whey byproduct from cheese coagulated with animal/microbial rennet.", "Bukhari 52", "Verify if rennet was microbial.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("demineralized whey", "Filtered whey byproduct.", "Bukhari 52", "Verify if rennet was microbial.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("whey protein isolate", "Highly filtered whey protein byproduct.", "Bukhari 52", "Choose vegetarian whey protein.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("whey protein concentrate", "Filtered whey protein byproduct.", "Bukhari 52", "Choose vegetarian whey protein.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("shortening (animal)", "Fat used in baking. Mashbuh if sourced from unslaughtered bovine.", "Bukhari 52", "Use vegetable shortening.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal shortening", "Fat used in baking from animal fat.", "Bukhari 52", "Use vegetable shortening.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("shortening", "Can contain mix of animal and vegetable fats if unlabelled.", "Bukhari 52", "Choose certified 100% all-vegetable shortening.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("stearic acid", "Fatty acid (E570) from animal tallow or plant oils.", "Doubtful fat source", "Choose vegetable stearic acid.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("magnesium stearate", "Tablet lubricant (E572). Doubtful if animal source; Halal if vegetable source.", "Bukhari 52", "Look for 'Vegetable Magnesium Stearate'.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("calcium stearate", "Tablet binder (E470a) made with stearic acid. Can be animal-derived or plant-derived.", "Bukhari 52", "Select vegetable source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("sodium stearate", "Emulsifier/soap base (E470a) made from stearic acid. May be of animal fat origin.", "Bukhari 52", "Select vegetable source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("potassium stearate", "Emulsifier (E470a) made from stearic acid.", "Bukhari 52", "Select vegetable source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("stearin", "Glycerol ester of stearic acid. Animal or plant source.", "Bukhari 52", "Choose palm oil stearin.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal fat", "Doubtful (Mashbuh): Fat from animal source. May contain non-dhabihah beef/sheep fat or swine fat.", "Bukhari 52, Muslim 1599", "Choose 100% vegetable oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal fats", "Doubtful (Mashbuh): Unspecified animal fats.", "Bukhari 52", "Choose vegetable fats.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal lipid", "Fatty tissue derivative.", "Bukhari 52", "Choose plant oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal oil", "Oil from animal sources.", "Bukhari 52", "Choose vegetable oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal oils", "Oils from animal sources.", "Bukhari 52", "Choose vegetable oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("glyceryl monostearate", "Emulsifier E471 from animal fat or plant oils.", "Bukhari 52", "Select vegetable GMS.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("glycerin", "Humectant (E422). May be animal or plant source.", "Bukhari 52", "Choose vegetable glycerin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("glycerine", "Humectant (E422). Sourced from animal fat or plant oil.", "Bukhari 52", "Choose vegetable glycerine.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("polysorbate 60", "Emulsifier (E435) containing stearic acid of potentially animal origin.", "Bukhari 52", "Choose vegetable-based polysorbates.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("polysorbate 65", "Emulsifier E436 containing stearic acid.", "Bukhari 52", "Choose vegetable-based polysorbates.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("polysorbate 80", "Emulsifier (E433) containing oleic acid of potentially animal origin.", "Bukhari 52", "Choose vegetable-based polysorbates.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("polysorbate", "Emulsifiers (E432-E436). Often synthesised with stearic acid from animal or plant fats.", "Doubtful fatty acid source", "Look for plant-derived emulsifiers.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e471", "Mono- and diglycerides of fatty acids (E471). Extremely common emulsifier. Halal if 100% vegetable; Mashbuh if animal fat.", "Bukhari 52", "Verify if labeled vegetable origin or Halal.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472a", "Acetic acid esters of mono- and diglycerides.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472b", "Lactic acid esters of mono- and diglycerides.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472c", "Citric acid esters of mono- and diglycerides.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472d", "Tartaric acid esters of mono- and diglycerides.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472e", "Diacetyltartaric acid esters of mono- and diglycerides (DATEM).", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e472f", "Mixed acetic and tartaric acid esters.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e473", "Sucrose esters of fatty acids.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e474", "Sucroglycerides E474.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e475", "Polyglycerol esters of fatty acids.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e476", "Polyglycerol polyricinoleate (PGPR). chocolate emulsifier. Glycerol may be animal derived.", "Bukhari 52", "Verify Halal certification.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e477", "Propane-1,2-diol esters of fatty acids.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e478", "Lactylated fatty acid esters.", "Bukhari 52", "Check vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e481", "Sodium stearoyl-2-lactylate. Emulsifier of doubtful source.", "Bukhari 52", "Verify vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e482", "Calcium stearoyl-2-lactylate.", "Bukhari 52", "Verify vegetable origin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e904", "Shellac insect wax coating.", "Minor dispute among scholars", "Choose plant waxes.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        MashbuhRule("shellac", "Resin secreted by lac bugs (E904). Mashbuh / minor dispute among scholars.", "Majority consider it permissible glazing, some avoid bug secretions", "Choose carnauba wax (E903) glazing.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        MashbuhRule("confectioner's glaze", "Often contains shellac (E904).", "Minor dispute among scholars", "Look for carnauba wax or pectin glaze.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        MashbuhRule("l-cysteine", "Dough conditioner (E920). Sourced from duck feathers, synthetic, or pig bristles.", "Human/Porcine source prohibited; Duck feather/Synthetic allowed", "Choose bread with synthetic/microbial dough conditioners.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("l-cysteine hydrochloride", "E920 dough conditioner of unverified origin.", "Bukhari 52", "Choose synthetic.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("e920", "L-cysteine dough conditioner E920. Sourced from human/swine hair unless synthetic.", "Human hair is prohibited for consumption", "Look for synthetic E920.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("e921", "L-cystine dough conditioner E921.", "Bukhari 52", "Look for synthetic.", subCategory = FoodSubCategory.ENZYMES_CULTURES),
        MashbuhRule("disodium inosinate", "Flavor enhancer (E631). Can be sourced from meat/fish or plant/microbial fermentation.", "Bukhari 52", "Look for vegetarian/vegan labeling or Halal certificate.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("disodium guanylate", "Flavor enhancer (E627). Can be sourced from animal, fish, yeast, or seaweed.", "Bukhari 52", "Choose plant-derived MSG/flavorings.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e631", "Disodium inosinate E631. Flavor enhancer of potentially animal origin.", "Bukhari 52", "Select vegetarian alternatives.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("e627", "Disodium guanylate E627. Flavor enhancer of potentially animal origin.", "Bukhari 52", "Select vegetarian alternatives.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("sodium 5'-inosinate", "Chemical synonym of disodium inosinate E631.", "Bukhari 52", "Check vegetarian source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("calcium 5'-inosinate", "Chemical synonym of E631.", "Bukhari 52", "Check vegetarian source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("nucleotides", "Flavor enhancer from nucleic acids. Potentially animal derived.", "Bukhari 52", "Check vegetarian source.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("bone char", "Used in refining cane sugar to white color. High likelihood of using animal bones.", "Bukhari 52", "Choose organic sugar or beet sugar.", subCategory = FoodSubCategory.COLORS_PRESERVATIVES),
        MashbuhRule("bone ash", "Animal bone product used in glazing or refining.", "Bukhari 52", "Choose mineral alternatives.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("civet absolute", "Animal fragrance or flavoring secretion.", "Bukhari 52", "Use synthetic vanillin or botanical extracts.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("castoreum", "Animal beaver secretion used as flavoring.", "Bukhari 52", "Use plant-derived flavorings.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("ambergris", "Sperm whale secretion used as perfume or spice.", "Minority permissibility, majority doubtful", "Choose synthetic vanillin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("chitosan", "Shellfish derived fiber. Hanafi Haram; Shafi'i permissible but doubtful processing.", "Bukhari 52", "Use plant pectin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("glucosamine", "Shellfish derived nutrient.", "Bukhari 52", "Select plant fermented glucosamine.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("isinglass", "Fish bladder gelatin used to clarify beer/wine. Doubtful processing.", "Bukhari 52", "Choose clay-clarified juices/vinegars.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("hydrolyzed animal protein", "Protein derived from animal hide or connective tissues.", "Bukhari 52", "Use hydrolyzed soy protein.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("hydrolysed animal protein", "Animal hide protein hydrolysate.", "Bukhari 52", "Use plant protein.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal protein", "Protein derived from unspecified animal sources.", "Bukhari 52", "Use vegetable protein.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("animal lecithin", "Lecithin E322 of unverified animal origin.", "Bukhari 52", "Choose soybean or sunflower lecithin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("egg lecithin", "Permissible egg-derived emulsifier E322. Pure by default, but verify for animal processing.", "Al-Asl al-Ibahah", "Use plant lecithin.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("lard oil", "Pig fat oil. Haram, but mapped as Mashbuh for redundant scanning safety.", "Quran (2:173)", "Choose palm oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("tallow fat", "Rendered cow/pig fat tissue of unknown slaughter.", "Bukhari 52", "Use vegetable fats.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("bovine collagen", "Collagen hide protein from cattle of unknown slaughter.", "Bukhari 52", "Choose marine or vegetable peptides.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("glycerides", "Fatty acid esters of unknown origin.", "Bukhari 52", "Choose vegetable mono- and diglycerides.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("triglycerides", "Lipid esters of animal or plant source.", "Bukhari 52", "Choose vegetable oils.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("medium chain triglycerides", "MCT lipid compound of animal/plant origin.", "Bukhari 52", "Select coconut MCT oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("mct oil", "MCT oil. Sourced from coconut oil (Halal) or animal fats (Doubtful).", "Bukhari 52", "Choose 100% coconut MCT oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("collagen", "Animal connective tissue protein. Sourced from bovine or porcine hides unless specified Marine/Fish.", "Doubtful origin without Halal/Marine certification", "Look for 100% Marine Collagen or plant peptides.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("tallow", "Rendered animal fat. Doubtful/prohibited if from swine or non-halal cattle.", "Doubtful animal fat", "Use vegetable palm fat or olive oil.", subCategory = FoodSubCategory.ANIMAL_FATS),
        MashbuhRule("mono and diglycerides", "Fatty acid emulsifier (E471). Halal if plant-derived (palm/soy); Doubtful if animal tallow.", "Hadith on avoiding doubtful matters (Bukhari 52)", "Look for labels stating '100% Vegetable Origin' or Halal Certification.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("mono- and diglycerides", "Fatty acid emulsifier (E471). Plant or animal origin.", "Bukhari 52", "Look for 'Vegetable Mono- and Diglycerides'.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("monoglycerides", "Emulsifier from fats of unknown origin.", "Bukhari 52", "Check for plant-based declaration.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("diglycerides", "Emulsifier from fats of unknown origin.", "Bukhari 52", "Check for plant-based declaration.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),
        MashbuhRule("glycerol", "Humectant (E422). Halal if plant-based; doubtful if animal tallow.", "Bukhari 52", "Choose vegetable glycerin / vegetable glycerol.", subCategory = FoodSubCategory.ECODES_EMULSIFIERS),

        // Strict non-Dhabihah animal meats & byproducts
        MashbuhRule("chicken", "Doubtful (Mashbuh): Sourced from chicken meat. Only Halal if certified slaughtered according to Islamic Shariah (Zabiha/Dhabihah). Non-certified poultry is typically non-dhabihah (not permissible).", "Quran (Surah Al-Ma'idah: 3): «حُرِّمَتْ عَلَيْكُمُ الْمَيْتَةُ... وَمَا أُهِلَّ لِغَيْرِ اللَّهِ بِهِ»"),
        MashbuhRule("beef", "Doubtful (Mashbuh): Sourced from bovine meat. Only Halal if certified slaughtered according to Islamic Shariah (Zabiha/Dhabihah).", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("lamb", "Doubtful (Mashbuh): Sourced from sheep meat. Only Halal if slaughtered according to Islamic Shariah (Zabiha/Dhabihah).", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("mutton", "Doubtful (Mashbuh): Sourced from sheep meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("turkey", "Doubtful (Mashbuh): Sourced from turkey meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("duck", "Doubtful (Mashbuh): Sourced from duck meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("meat", "Doubtful (Mashbuh): Unspecified animal meat. Must be certified Halal slaughtered to be permissible.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("poultry", "Doubtful (Mashbuh): Unspecified poultry meat. Must be certified Halal slaughtered to be permissible.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("broth", "Doubtful (Mashbuh): Sourced from animal meat boiling. Permissible only if from certified Halal meats.", "Bukhari 52"),
        MashbuhRule("stock", "Doubtful (Mashbuh): Meat stock (e.g. beef stock, chicken stock). Only Halal if from certified Halal meats.", "Bukhari 52"),
        MashbuhRule("gravy", "Doubtful (Mashbuh): Meat gravy. Origin must be verified.", "Bukhari 52"),
        MashbuhRule("brewer's yeast", "Doubtful (Mashbuh): Yeast derived from beer brewing process. Might contain microscopic alcohol traces unless purified and certified Halal.", "Hadith: «مَا أَسْكَرَ كَثِيرُهُ فَقَلِيلُهُ حَرَامٌ»"),

        // General ambiguous categories of potential animal origin
        MashbuhRule("emulsifier", "Doubtful (Mashbuh): Unspecified emulsifier. Emulsifiers are frequently synthesized from animal tallow fatty acids (e.g., pork lard or non-dhabihah beef). Safe only if labeled 100% vegetable or certified Halal.", "Hadith on avoiding doubtful matters (Bukhari 52)"),
        MashbuhRule("emulsifiers", "Doubtful (Mashbuh): Unspecified emulsifiers. May contain animal-derived fatty acids.", "Bukhari 52"),
        MashbuhRule("natural flavor", "Doubtful (Mashbuh): Unspecified natural flavor. Can contain animal-derived components or alcohol solvents used during extraction.", "Bukhari 52"),
        MashbuhRule("natural flavoring", "Doubtful (Mashbuh): Unspecified natural flavoring.", "Bukhari 52"),
        MashbuhRule("natural flavors", "Doubtful (Mashbuh): Unspecified natural flavors.", "Bukhari 52"),
        MashbuhRule("artificial flavor", "Doubtful (Mashbuh): May contain alcohol carriers/solvents.", "Bukhari 52"),
        MashbuhRule("artificial flavoring", "Doubtful (Mashbuh): May contain alcohol carriers/solvents.", "Bukhari 52"),
        MashbuhRule("flavoring", "Doubtful (Mashbuh): May contain animal-derived components or alcohol solvents.", "Bukhari 52"),
        MashbuhRule("flavours", "Doubtful (Mashbuh): May contain animal-derived components or alcohol solvents.", "Bukhari 52"),
        MashbuhRule("enzyme", "Doubtful (Mashbuh): Unspecified enzyme. Can be extracted from animal organs (e.g. pig pancreas or calf stomach). Safest when specified as microbial or plant-derived.", "JAKIM Halal Standard / OIC Fiqh Academy"),
        MashbuhRule("enzymes", "Doubtful (Mashbuh): Unspecified enzymes.", "JAKIM Halal Standard / OIC Fiqh Academy"),
        MashbuhRule("animal derivative", "Doubtful (Mashbuh): Explicit animal-derived substance of unknown slaughter origin.", "Bukhari 52"),
        MashbuhRule("animal derivatives", "Doubtful (Mashbuh): Explicit animal-derived substances.", "Bukhari 52"),
        MashbuhRule("fat", "Doubtful (Mashbuh): Unspecified fat. Can originate from animal tallow (swine/porcine fat or non-dhabihah bovine fat). Safest when specified as vegetable fat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("fats", "Doubtful (Mashbuh): Unspecified fats.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("fatty acid", "Doubtful (Mashbuh): Fatty acids can be sourced from animal fats (e.g. lard/tallow) or vegetable oils.", "Bukhari 52"),
        MashbuhRule("fatty acids", "Doubtful (Mashbuh): Fatty acids of potentially animal origin.", "Bukhari 52"),
        MashbuhRule("stearate", "Doubtful (Mashbuh): Stearate compound (from stearic acid). Often derived from animal fat unless explicitly labeled as vegetable-derived.", "Bukhari 52"),
        MashbuhRule("stearates", "Doubtful (Mashbuh): Stearate compounds of potentially animal origin.", "Bukhari 52"),
        MashbuhRule("glyceride", "Doubtful (Mashbuh): Glyceride emulsifier. Can be derived from animal fats or vegetable oils.", "Bukhari 52"),
        MashbuhRule("animal byproduct", "Explicit animal derivative from unknown slaughter source.", "Bukhari 52"),
        MashbuhRule("animal source", "Ingredient labeled as originating from unspecified animal.", "Bukhari 52")
    )

    private val allergenPatterns = mapOf(
        "Peanuts" to listOf("peanut", "peanuts", "arachis oil", "groundnut", "peanut butter", "peanut flour"),
        "Gluten / Wheat" to listOf("wheat", "gluten", "barley", "rye", "spelt", "semolina", "durum", "malt", "wheat flour", "farina"),
        "Dairy / Milk / Lactose" to listOf("milk", "dairy", "butter", "cheese", "cream", "lactose", "casein", "whey", "buttermilk", "ghee", "milk solids", "milk powder"),
        "Soy / Soya" to listOf("soy", "soya", "soybeans", "soybean", "tofu", "edamame", "soy lecithin", "soy protein", "tamari"),
        "Eggs / Albumin" to listOf("egg", "eggs", "egg yolk", "egg white", "albumin", "ovalbumin", "lysozyme", "mayonnaise"),
        "Fish" to listOf("fish", "cod", "salmon", "tuna", "anchovy", "gelatin (fish)", "isinglass"),
        "Shellfish / Crustaceans" to listOf("shrimp", "shrimps", "prawn", "prawns", "crab", "crabs", "lobster", "crawfish", "clam", "clams", "mussel", "mussels", "oyster", "oysters", "scallop"),
        "Tree Nuts" to listOf("almond", "almonds", "walnut", "walnuts", "cashew", "cashews", "pistachio", "pistachios", "pecan", "pecans", "hazelnut", "hazelnuts", "macadamia", "brazil nut", "chestnut")
    )

    /**
     * Comprehensive analysis for barcode or raw OCR text across Food, Cosmetics, and Pharma
     */
    fun analyze(
        rawText: String,
        barcode: String? = null,
        productName: String = "Scanned Item",
        brand: String? = null,
        imageUrl: String? = null,
        userProfile: UserProfile = UserProfile(),
        scanMode: String = "BARCODE",
        category: ProductCategory = ProductCategory.FOOD,
        isCertifiedHalal: Boolean = false,
        isCertifiedVegan: Boolean = false,
        certifierName: String? = null
    ): ProductAnalysisResult {
        val normalizedText = FuzzyStringMatcher.normalizeOcrText(rawText)
        val lowerText = normalizedText.lowercase(Locale.ROOT)
        val lowerName = productName.lowercase(Locale.ROOT)
        val isKnownHalalSoda = lowerText.contains("campa") ||
                lowerText.contains("pepsi") ||
                lowerText.contains("coca-cola") ||
                lowerText.contains("coca cola") ||
                lowerText.contains("sprite") ||
                lowerText.contains("fanta") ||
                lowerText.contains("7up") ||
                lowerText.contains("seven up") ||
                lowerText.contains("mirinda") ||
                lowerText.contains("limca") ||
                lowerText.contains("thums up") ||
                lowerText.contains("mountain dew") ||
                lowerText.contains("dr pepper") ||
                lowerText.contains("carbonated water") ||
                lowerText.contains("soda") ||
                lowerName.contains("campa") ||
                lowerName.contains("pepsi") ||
                lowerName.contains("coca-cola") ||
                lowerName.contains("coca cola") ||
                lowerName.contains("sprite") ||
                lowerName.contains("fanta")

        val sodaSafeKeywords = setOf(
            "flavor", "flavoring", "flavorings", "flavours", "natural flavor", "natural flavoring", "natural flavors", "artificial flavor", "artificial flavoring", "caramel", "color", "colour", "acid"
        )

        val detectedIngredients = mutableListOf<DetectedIngredient>()
        val detectedECodes = mutableListOf<ECode>()
        val allergenAlerts = mutableListOf<String>()
        val lifestyleAlerts = mutableListOf<String>()
        val alternativeTips = mutableSetOf<String>()
        val fiqhNotesList = mutableListOf<String>()
        var categoryAdvisory: String? = null

        // 1. Check special Halal clarifications first (e.g. Cetyl Alcohol, Wine Vinegar, Plant Lecithin)
        for (special in specialHalalRules) {
            if (FuzzyStringMatcher.containsFuzzy(normalizedText, special.keyword)) {
                detectedIngredients.add(
                    DetectedIngredient(
                        name = special.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
                        status = IngredientStatus.HALAL,
                        reason = "${special.reason} [${special.fiqhRef}]",
                        subCategoryName = special.subCategory?.displayName
                    )
                )
                fiqhNotesList.add("${special.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }}: ${special.reason} (${special.fiqhRef})")
            }
        }

        // 2. Extract and check E-Codes (including INS codes normalized to E-codes)
        val eCodeRegex = Regex("""(?i)\bE\s*[-–—]?\s*([0-9]{3,4}[a-z]?)\b""")
        val matches = eCodeRegex.findAll(normalizedText)
        for (match in matches) {
            val codeNumber = match.groupValues[1]
            val standardCode = "E$codeNumber".uppercase(Locale.ROOT)
            
            // Strictly require that the matched E-code exists in our database of recognized additives
            // to prevent false-positives from OCR noise, weights, prices, dates, or other numbers.
            val eCode = localECodesMap[standardCode] ?: continue

            // If product is certified Halal or Vegan, ambiguous E-codes (like E471, E422, E472e) become Halal!
            val effectiveStatus = if ((isCertifiedHalal || isCertifiedVegan) && eCode.status == IngredientStatus.MASHBUH) {
                IngredientStatus.HALAL
            } else {
                eCode.status
            }

            val num = codeNumber.filter { it.isDigit() }.toIntOrNull()
            val eCodeSubCategory = if (num != null && num in 100..299) {
                FoodSubCategory.COLORS_PRESERVATIVES.displayName
            } else {
                FoodSubCategory.ECODES_EMULSIFIERS.displayName
            }

            if (detectedECodes.none { it.code.equals(standardCode, ignoreCase = true) }) {
                detectedECodes.add(eCode.copy(status = effectiveStatus))
                detectedIngredients.add(
                    DetectedIngredient(
                        name = "${eCode.code} - ${eCode.name}",
                        status = effectiveStatus,
                        reason = if (effectiveStatus == IngredientStatus.HALAL && eCode.status == IngredientStatus.MASHBUH) {
                            "Vegetable/Halal certified origin verified by product certification."
                        } else {
                            "${eCode.source}. ${eCode.description}"
                        },
                        isECode = true,
                        eCodeDetails = eCode,
                        subCategoryName = eCodeSubCategory
                    )
                )
            }
        }

        // 3. Check for explicit Haram keywords
        for (rule in haramRules) {
            if (FuzzyStringMatcher.containsFuzzy(normalizedText, rule.keyword)) {
                // Avoid false alarms on fatty alcohols like Cetyl alcohol or Stearyl alcohol when matching "alcohol"
                if (rule.keyword == "alcohol" || rule.keyword == "ethanol") {
                    if (normalizedText.contains("cetyl alcohol") ||
                        normalizedText.contains("stearyl alcohol") ||
                        normalizedText.contains("cetearyl alcohol") ||
                        normalizedText.contains("myristyl alcohol") ||
                        normalizedText.contains("behenyl alcohol") ||
                        normalizedText.contains("benzyl alcohol") ||
                        normalizedText.contains("sugar alcohol") ||
                        normalizedText.contains("polyol") ||
                        (category == ProductCategory.COSMETICS && (normalizedText.contains("alcohol denat") || normalizedText.contains("sd alcohol")))
                    ) {
                        // Skip treating fatty alcohol or cosmetic denatured alcohol as beverage alcohol
                        continue
                    }
                }

                // Avoid false alarms for vinegar containing "wine" or "cider" (e.g. "red wine vinegar", "cider vinegar")
                if (rule.keyword == "wine" || rule.keyword == "cider") {
                    if (normalizedText.contains("wine vinegar") ||
                        normalizedText.contains("cider vinegar") ||
                        normalizedText.contains("balsamic vinegar")
                    ) {
                        continue
                    }
                }

                // Avoid false alarm on "pepsin" when text only has "pepsi"
                if (rule.keyword == "pepsin" && normalizedText.contains("pepsi") && !normalizedText.contains("pepsin")) {
                    continue
                }

                if (detectedIngredients.none { it.name.contains(rule.keyword, ignoreCase = true) }) {
                    detectedIngredients.add(
                        DetectedIngredient(
                            name = rule.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
                            status = IngredientStatus.HARAM,
                            reason = "${rule.reason} [${rule.fiqhRef}]",
                            subCategoryName = rule.subCategory?.displayName
                        )
                    )
                    fiqhNotesList.add("${rule.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }}: ${rule.reason} (Reference: ${rule.fiqhRef})")
                    if (rule.alternativeTip.isNotBlank()) {
                        alternativeTips.add(rule.alternativeTip)
                    }
                }
            }
        }

        // 4. Check for explicit Mashbuh keywords
        for (rule in mashbuhRules) {
            if (FuzzyStringMatcher.containsFuzzy(normalizedText, rule.keyword)) {
                if (detectedIngredients.none { it.name.contains(rule.keyword, ignoreCase = true) }) {
                    val isSodaSafeKeyword = isKnownHalalSoda && sodaSafeKeywords.any { rule.keyword.contains(it) || it.contains(rule.keyword) }
                    val isQualifiedHalal = isQualifiedPlantOrHalal(normalizedText, rule.keyword) || isCertifiedHalal || isCertifiedVegan || isSodaSafeKeyword

                    if (isQualifiedHalal) {
                        val reasonText = if (isSodaSafeKeyword) {
                            "Permissible (Halal): Flavorings, colorings, or acidulants in standard non-alcoholic soft drinks are purely plant/synthetic based."
                        } else {
                            "Identified with certified plant/halal origin in formulation. [${rule.fiqhRef}]"
                        }
                        detectedIngredients.add(
                            DetectedIngredient(
                                name = rule.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() } + " (Plant/Halal Source)",
                                status = IngredientStatus.HALAL,
                                reason = reasonText,
                                subCategoryName = rule.subCategory?.displayName
                            )
                        )
                    } else {
                        // Topical alcohol in cosmetics is permissible for external application
                        val isCosmeticTopical = category == ProductCategory.COSMETICS &&
                            (rule.keyword.contains("alcohol denat") || rule.keyword.contains("sd alcohol"))

                        val status = if (isCosmeticTopical) {
                            IngredientStatus.HALAL
                        } else if (userProfile.strictMashbuhAsHaram) {
                            IngredientStatus.HARAM
                        } else {
                            IngredientStatus.MASHBUH
                        }

                        detectedIngredients.add(
                            DetectedIngredient(
                                name = rule.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
                                status = status,
                                reason = "${rule.reason} [${rule.fiqhRef}]",
                                subCategoryName = rule.subCategory?.displayName
                            )
                        )
                        fiqhNotesList.add("${rule.keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }}: ${rule.reason} (${rule.fiqhRef})")
                        if (rule.alternativeTip.isNotBlank()) {
                            alternativeTips.add(rule.alternativeTip)
                        }
                    }
                }
            }
        }

        // 5. Category-specific context advisories
        if (category == ProductCategory.COSMETICS) {
            categoryAdvisory = "Cosmetics & Skincare Mode: Analyzed for animal tallow (soaps), cochineal dye (lipsticks), animal collagen, and non-intoxicating fatty alcohols (Cetyl/Cetearyl alcohol)."
        } else if (category == ProductCategory.PHARMACEUTICALS) {
            categoryAdvisory = "Medicines & Supplements Mode: Checked for gelatin capsule shells, magnesium stearate binders, porcine heparin, and liquid alcohol solvents."
        }

        // 6. Allergen checks against user profile
        for (allergenName in userProfile.getActiveAllergens()) {
            val keywords = allergenPatterns[allergenName] ?: listOf(allergenName.lowercase())
            for (keyword in keywords) {
                if (FuzzyStringMatcher.containsFuzzy(normalizedText, keyword)) {
                    if (!allergenAlerts.contains(allergenName)) {
                        allergenAlerts.add(allergenName)
                    }
                    break
                }
            }
        }

        // 7. Lifestyle checks (Vegan, Vegetarian)
        if (userProfile.isVegan) {
            val nonVeganKeywords = listOf("milk", "butter", "cheese", "whey", "casein", "egg", "honey", "gelatin", "carmine", "pork", "beef", "chicken", "lard", "shellac", "tallow", "lanolin", "collagen")
            for (k in nonVeganKeywords) {
                if (FuzzyStringMatcher.containsFuzzy(normalizedText, k)) {
                    lifestyleAlerts.add("Contains non-vegan ingredient: $k")
                    break
                }
            }
        } else if (userProfile.isVegetarian) {
            val nonVegKeywords = listOf("pork", "beef", "chicken", "meat", "gelatin", "lard", "carmine", "pepsin", "rennet", "tallow")
            for (k in nonVegKeywords) {
                if (FuzzyStringMatcher.containsFuzzy(normalizedText, k)) {
                    lifestyleAlerts.add("Contains non-vegetarian ingredient: $k")
                    break
                }
            }
        }

        // 8. Compute overall classification
        val haramCount = detectedIngredients.count { it.status == IngredientStatus.HARAM }
        val mashbuhCount = detectedIngredients.count { it.status == IngredientStatus.MASHBUH }
        val halalCount = detectedIngredients.count { it.status == IngredientStatus.HALAL }

        val overallStatus: IngredientStatus
        val statusSummary: String

        if (haramCount > 0) {
            overallStatus = IngredientStatus.HARAM
            statusSummary = when (category) {
                ProductCategory.COSMETICS -> "Contains $haramCount non-Halal substance(s) (e.g. carmine/pork tallow). Prohibited for Halal beauty routine."
                ProductCategory.PHARMACEUTICALS -> "Contains $haramCount prohibited compound(s). In case of life-saving medical necessity (الضرورة تبيح المحظورات), consult a pious Muslim physician."
                ProductCategory.FOOD -> "Contains $haramCount confirmed non-Halal (Haram) ingredient(s). Strictly prohibited in Islamic dietary guidelines (Quran 2:173, 5:90)."
            }
        } else if (mashbuhCount > 0) {
            overallStatus = IngredientStatus.MASHBUH
            statusSummary = when (category) {
                ProductCategory.COSMETICS -> "Contains $mashbuhCount doubtful ingredient(s) of potential animal origin (e.g. collagen, unverified glycerin). Look for plant-derived statement."
                ProductCategory.PHARMACEUTICALS -> "Contains $mashbuhCount doubtful ingredient(s) (e.g. gelatin capsule shell). Verify if capsule is vegetarian HPMC."
                ProductCategory.FOOD -> "Contains $mashbuhCount doubtful (Mashbuh) ingredient(s) of ambiguous animal/plant origin. Recommended to avoid according to Hadith (Bukhari 52) unless Halal certified."
            }
        } else if (isCertifiedHalal) {
            overallStatus = IngredientStatus.HALAL
            statusSummary = "100% Halal Certified by recognized authority (${certifierName ?: "Accredited Halal Agency"}). All ingredients and processing comply with Islamic Shariah."
        } else if (rawText.isNotBlank() && rawText.length > 5 && haramCount == 0 && mashbuhCount == 0) {
            overallStatus = IngredientStatus.HALAL
            statusSummary = when (category) {
                ProductCategory.COSMETICS -> "No harmful or prohibited substances detected. Safe for Halal personal care by default permissibility (الأصل في الأشياء الإباحة)."
                ProductCategory.PHARMACEUTICALS -> "No doubtful or animal-derived excipients detected. Formulation appears compliant with Halal guidelines by default permissibility (الأصل في الأشياء الإباحة)."
                ProductCategory.FOOD -> "No Haram or Mashbuh ingredients detected. All identified ingredients comply with Shariah. Default permissibility (الأصل في الأشياء الإباحة) applies."
            }
        } else if (detectedIngredients.isNotEmpty() && detectedIngredients.all { it.status == IngredientStatus.HALAL }) {
            overallStatus = IngredientStatus.HALAL
            statusSummary = when (category) {
                ProductCategory.COSMETICS -> "All detected cosmetic ingredients are plant-based, synthetic, or pure (Tahir). Safe for Halal personal care."
                ProductCategory.PHARMACEUTICALS -> "Formulation ingredients and excipients appear compliant with Halal guidelines."
                ProductCategory.FOOD -> "All identified ingredients and food additives are recognized as Halal, plant-based, or synthetic. Default permissibility (الأصل في الأشياء الإباحة) applies."
            }
        } else {
            overallStatus = IngredientStatus.UNKNOWN
            statusSummary = "Information is not available. The ingredients of this product could not be identified or are not in our database. Please inspect the packaging for any trusted Halal certification logo or try scanning the packaging ingredients label directly."
        }

        val smartAlternativesList = if (overallStatus == IngredientStatus.HARAM || overallStatus == IngredientStatus.MASHBUH) {
            com.example.data.HalalAuthorityData.getAlternativesForIngredients(rawText)
        } else {
            emptyList()
        }

        val combinedFiqhNote = if (fiqhNotesList.isNotEmpty()) {
            fiqhNotesList.joinToString("\n• ", prefix = "• ")
        } else if (overallStatus == IngredientStatus.HALAL) {
            "«الأصل في الأطعمة الحل والإباحة» (Surah Al-Baqarah: 29) — All pure food and beverages are inherently permissible (Halal) unless proven prohibited. No prohibited ingredients or animal derivatives were detected in this product."
        } else null

        return ProductAnalysisResult(
            barcode = barcode,
            productName = productName.ifBlank {
                when (category) {
                    ProductCategory.COSMETICS -> "Scanned Cosmetic Product"
                    ProductCategory.PHARMACEUTICALS -> "Scanned Medicine / Supplement"
                    ProductCategory.FOOD -> "Scanned Food Product"
                }
            },
            brand = brand,
            imageUrl = imageUrl,
            rawIngredientsText = rawText,
            overallStatus = overallStatus,
            statusSummary = statusSummary,
            detectedIngredients = detectedIngredients,
            detectedECodes = detectedECodes,
            haramCount = haramCount,
            mashbuhCount = mashbuhCount,
            halalCount = halalCount,
            allergenAlerts = allergenAlerts,
            lifestyleAlerts = lifestyleAlerts,
            halalAlternatives = alternativeTips.toList(),
            smartAlternativeItems = smartAlternativesList,
            category = category,
            categoryAdvisory = categoryAdvisory,
            islamicScholarlyNote = combinedFiqhNote,
            certifierBadge = if (isCertifiedHalal) (certifierName ?: "Halal Certified") else null,
            scanTimestamp = System.currentTimeMillis(),
            scanMode = scanMode
        )
    }

    private fun isQualifiedPlantOrHalal(text: String, keyword: String): Boolean {
        val lower = text.lowercase()
        val plantIndicators = listOf("plant", "vegetable", "vegetarian", "vegan", "soy", "soya", "sunflower", "halal", "kosher", "bovine halal", "beef halal", "fish", "marine", "palm")
        val index = lower.indexOf(keyword.lowercase())
        if (index < 0) return false

        val start = maxOf(0, index - 35)
        val end = minOf(lower.length, index + keyword.length + 35)
        val snippet = lower.substring(start, end)

        return plantIndicators.any { snippet.contains(it) }
    }
}
