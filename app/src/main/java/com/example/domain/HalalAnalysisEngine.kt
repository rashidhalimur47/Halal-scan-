package com.example.domain

import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import java.util.Locale

class HalalAnalysisEngine(
    private val localECodesMap: Map<String, ECode>
) {

    data class HaramRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val alternativeTip: String = "",
        val applicableCategory: ProductCategory? = null
    )

    data class MashbuhRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val alternativeTip: String = "",
        val applicableCategory: ProductCategory? = null
    )

    data class SpecialHalalRule(
        val keyword: String,
        val reason: String,
        val fiqhRef: String,
        val applicableCategory: ProductCategory? = null
    )

    private val specialHalalRules = listOf(
        // Vinegars (الخل) - Sahih Muslim 2051 & Istihala Fiqh principle
        SpecialHalalRule("wine vinegar", "100% Permissible (Halal): Under Islamic Fiqh consensus (Hanafi, Maliki, Shafi'i, Hanbali) and complete chemical transformation (Istihala), wine completely converted into vinegar is pure (Tahir) and Halal.", "Hadith: «نِعْمَ الْإِدَامُ الْخَلُّ» (Sahih Muslim 2051: 'What an excellent condiment vinegar is!')"),
        SpecialHalalRule("red wine vinegar", "Permissible (Halal): Transformed vinegar. Chemical alcohol is fully converted to acetic acid (Istihala).", "Fiqh Principle: Complete transformation of intoxicant into non-intoxicant acidic vinegar renders it pure."),
        SpecialHalalRule("white wine vinegar", "Permissible (Halal): Completely fermented and converted acetic vinegar.", "Sahih Muslim 2051"),
        SpecialHalalRule("cider vinegar", "Permissible (Halal): Apple cider vinegar completely converted to acetic acid.", "Islamic Fiqh Academy Standard"),
        SpecialHalalRule("spirit vinegar", "Permissible (Halal): Distilled agricultural vinegar.", "Sahih Muslim 2051"),
        SpecialHalalRule("balsamic vinegar", "Permissible (Halal): Traditional grape must vinegar.", "Permissible condiment"),

        // Fatty Alcohols (Non-intoxicating solid waxes in cosmetics/creams)
        SpecialHalalRule("cetyl alcohol", "Permissible (Halal): 100% plant-derived fatty alcohol from coconut or palm oil. Non-intoxicating solid wax used in skincare. Pure (Tahir) for Wudu.", "Contemporary Fiqh Academy Fatwa on Cosmetic Emollients", ProductCategory.COSMETICS),
        SpecialHalalRule("stearyl alcohol", "Permissible (Halal): Solid fatty alcohol wax for skin hydration. Non-intoxicating and permissible.", "OIC Fiqh Academy", ProductCategory.COSMETICS),
        SpecialHalalRule("cetearyl alcohol", "Permissible (Halal): Blend of cetyl and stearyl fatty alcohols. Waxy emulsifier safe for Halal personal care.", "JAKIM & MUIS Cosmetic Standard", ProductCategory.COSMETICS),
        SpecialHalalRule("myristyl alcohol", "Permissible (Halal): Fatty alcohol emollient from coconut oil.", "Permissible plant wax", ProductCategory.COSMETICS),
        SpecialHalalRule("behenyl alcohol", "Permissible (Halal): Plant-derived long-chain fatty alcohol wax.", "Permissible", ProductCategory.COSMETICS),
        SpecialHalalRule("benzyl alcohol", "Permissible (Halal): Aromatic preservative used in topical cosmetics/pharma.", "European Fatwa Council", ProductCategory.COSMETICS),

        // Sugar Alcohols / Polyols (Sweeteners)
        SpecialHalalRule("sorbitol", "Permissible (Halal): Sugar alcohol (polyol) derived from corn glucose. Non-intoxicating sweetener.", "Default Permissibility (Al-Asl al-Ibahah)"),
        SpecialHalalRule("mannitol", "Permissible (Halal): Plant sugar polyol. Non-intoxicating.", "Default Permissibility"),
        SpecialHalalRule("xylitol", "Permissible (Halal): Birch/corn plant sugar polyol.", "Default Permissibility"),
        SpecialHalalRule("erythritol", "Permissible (Halal): Fermented glucose sweetener.", "Default Permissibility"),
        SpecialHalalRule("maltitol", "Permissible (Halal): Hydrogenated maltose polyol.", "Default Permissibility"),

        // Natural Extracts / Plant Lecithin
        SpecialHalalRule("soy lecithin", "100% Halal: Extracted from soybean oil (E322).", "Plant Origin"),
        SpecialHalalRule("soya lecithin", "100% Halal: Extracted from soybean oil (E322).", "Plant Origin"),
        SpecialHalalRule("sunflower lecithin", "100% Halal: Extracted from sunflower seeds (E322).", "Plant Origin"),
        SpecialHalalRule("rapeseed lecithin", "100% Halal: Plant derived (E322).", "Plant Origin"),
        SpecialHalalRule("marine collagen", "Permissible (Halal): Extracted from fish scales and skin. All fish/sea creatures are Halal.", "Quran (Surah Al-Ma'idah: 96): «أُحِلَّ لَكُمْ صَيْدُ الْبَحْرِ وَطَعَامُهُ»"),
        SpecialHalalRule("fish gelatin", "100% Halal: Gelatin extracted from sea fish collagen.", "Surah Al-Ma'idah: 96"),
        SpecialHalalRule("agar-agar", "100% Halal: Plant gelling agent from red seaweed (E406).", "Plant/Algae Origin"),
        SpecialHalalRule("pectin", "100% Halal: Gelling agent extracted from citrus fruit peels and apples (E440).", "Fruit Origin"),
        SpecialHalalRule("carrageenan", "100% Halal: Extracted from edible red seaweed (E407).", "Sea Plant Origin"),
        SpecialHalalRule("hpmc capsule", "100% Halal: Plant cellulose capsule shell (Hydroxypropyl Methylcellulose).", "Vegetable Origin", ProductCategory.PHARMACEUTICALS),
        SpecialHalalRule("pullulan capsule", "100% Halal: Plant fermented vegetable capsule shell.", "Vegetable Origin", ProductCategory.PHARMACEUTICALS),
        SpecialHalalRule("vegetable squalane", "100% Halal: Botanical squalane derived from Spanish olives.", "Plant Origin", ProductCategory.COSMETICS),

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
        HaramRule("pork", "Derived from pig/swine. Strictly prohibited (Haram) in Islam.", "Quran (2:173, 5:3): «إِنَّمَا حَرَّمَ عَلَيْكُمُ الْمَيْتَةَ وَالدَّمَ وَلَحْمَ الْخِنزِيرِ»", "Choose certified Halal beef, lamb, poultry, or plant proteins."),
        HaramRule("swine", "Swine/pig derivative.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal certified meats."),
        HaramRule("porcine", "Pig/swine derivative. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Look for bovine halal or vegetable derivatives."),
        HaramRule("lard", "Rendered pig fat. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use vegetable shortening, olive oil, sunflower oil, or butter."),
        HaramRule("pork fat", "Swine adipose fat.", "Quran (Surah Al-Baqarah: 173)", "Use 100% vegetable oils."),
        HaramRule("pork gelatin", "Gelatin extracted from pig skin and bones. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use Agar-Agar (E406), Pectin (E440), or 100% Halal Bovine Gelatin."),
        HaramRule("porcine gelatin", "Swine bone/skin collagen.", "Quran (Surah Al-Baqarah: 173)", "Look for Halal Bovine or Fish Gelatin."),
        HaramRule("bacon", "Cured pork meat.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal Beef Bacon or Smoked Turkey Bacon."),
        HaramRule("ham", "Cured pork leg.", "Quran (Surah Al-Baqarah: 173)", "Choose Halal deli slices."),
        HaramRule("pepperoni", "Traditional pepperoni contains pork unless explicitly marked Halal Beef.", "Quran (Surah Al-Baqarah: 173)", "Select 100% Halal Certified Beef Pepperoni."),
        HaramRule("porcine pepsin", "Enzyme extracted from swine stomach mucosa.", "Quran (Surah Al-Baqarah: 173)", "Choose microbial or plant enzymes (Papain, Bromelain)."),

        // Cochineal / Carmine (E120)
        HaramRule("carmine", "Red dye (E120 / CI 75470) made by crushing female cochineal insects. Prohibited in food and lip cosmetics under majority jurists (Hanafi, Shafi'i, Hanbali).", "Scholarly Consensus against land insects as Khaba'ith (Impure). Quran 7:157.", "Look for Beetroot Red (E162), Lycopene (E160d), or Anthocyanins (E163)."),
        HaramRule("cochineal", "Crimson dye from crushed insects (E120).", "Majority Fiqh prohibition on consuming insects", "Choose plant-based natural food colours."),
        HaramRule("carminic acid", "Acidic extract of cochineal insects (E120).", "Prohibited under standard Halal criteria (JAKIM/SANHA/HMC)", "Use fruit and vegetable colorants."),
        HaramRule("ci 75470", "Carmine crimson colorant from crushed cochineal insects (lipsticks/blushes).", "Not suitable for Halal personal care.", "Choose mineral iron oxides (CI 77491) or plant dyes."),

        // Ingestible Alcohol / Khamr
        HaramRule("alcohol", "Intoxicating beverage or additive. Strictly prohibited for consumption.", "Quran (Surah Al-Ma'idah: 90): «إِنَّمَا الْخَمْرُ وَالْمَيْسِرُ... رِجْسٌ مِّنْ عَمَلِ الشَّيْطَانِ فَاجْتَنِبُوهُ»", "Choose non-alcoholic and zero-alcohol drinks."),
        HaramRule("ethanol", "Alcoholic solvent/additive for ingestion.", "Quran (Surah Al-Ma'idah: 90)", "Choose water or glycerin-based flavorings."),
        HaramRule("ethyl alcohol", "Alcohol compound.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free products."),
        HaramRule("wine", "Fermented alcoholic grape wine.", "Quran (Surah Al-Ma'idah: 90)", "Use pure grape juice or pomegranate molasses."),
        HaramRule("beer", "Fermented alcoholic malt beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose 0.0% non-alcoholic malt drinks."),
        HaramRule("rum", "Distilled alcoholic sugarcane spirit.", "Quran (Surah Al-Ma'idah: 90)", "Use non-alcoholic rum flavoring essences."),
        HaramRule("liquor", "Distilled alcoholic beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free beverages."),
        HaramRule("brandy", "Distilled wine spirit.", "Quran (Surah Al-Ma'idah: 90)", "Choose non-alcoholic fruit extracts."),
        HaramRule("liqueur", "Sweetened alcoholic beverage.", "Quran (Surah Al-Ma'idah: 90)", "Choose alcohol-free confectionery."),
        HaramRule("mirin", "Sweet Japanese cooking wine (contains 14% alcohol).", "Quran (Surah Al-Ma'idah: 90)", "Use Hon-Mirin substitute (Kotteri Mirin with 0% alcohol) or honey with vinegar."),
        HaramRule("sake", "Japanese rice wine (alcoholic).", "Quran (Surah Al-Ma'idah: 90)", "Use rice vinegar with a pinch of sugar."),

        // Blood, Animal Placenta, Human derivatives
        HaramRule("blood", "Animal blood or blood albumin.", "Quran (Surah Al-Baqarah: 173): «حُرِّمَتْ عَلَيْكُمُ الْمَيْتَةُ وَالدَّمُ»", "Choose vegetable or egg albumin."),
        HaramRule("placenta extract", "Animal or human placenta tissue. Prohibited in Islamic jurisprudence.", "Violation of human dignity (Quran 17:70) & impure animal matter", "Choose plant botanical peptides.", ProductCategory.COSMETICS),
        HaramRule("human hair", "Harvested for uncertified L-cysteine (E920). Prohibited by Islamic Fiqh Academy.", "Quran (17:70): «وَلَقَدْ كَرَّمْنَا بَنِي آدَمَ» (Human body is sanctified)", "Choose synthetic or microbial fermented L-cysteine."),
        HaramRule("bone phosphate", "E542 derived from unslaughtered animal bones.", "Haram animal bone extract", "Look for mineral dicalcium phosphate."),
        HaramRule("gelatin (porcine)", "Gelatin explicitly sourced from pig skin and bones. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)", "Use Agar-Agar or Pectin."),
        HaramRule("gelatine (porcine)", "Gelatin explicitly sourced from pigs. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)"),
        HaramRule("pork collagen", "Collagen protein sourced from swine tissue. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)"),
        HaramRule("porcine collagen", "Collagen protein sourced from pigs. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)"),
        HaramRule("boar", "Wild pig meat. Strictly Haram.", "Quran (Surah Al-Baqarah: 173)"),
        HaramRule("beer batter", "Batter made with alcoholic beer.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("white wine", "Contains intoxicating white wine.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("red wine", "Contains intoxicating red wine.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("sherry", "Intoxicating fortified wine.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("port wine", "Intoxicating fortified wine.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("bourbon", "Intoxicating American whiskey.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("whiskey", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("vodka", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("tequila", "Intoxicating distilled alcohol.", "Quran (Surah Al-Ma'idah: 90)"),
        HaramRule("cochineal extract", "Crimson colorant (E120) derived from crushed cochineal insects.", "Consuming land insects is prohibited under standard Fiqh (Quran 7:157)"),
        HaramRule("e120", "E120 (Carmine/Cochineal) is a crimson food dye extracted from insects. Prohibited under standard Halal criteria (JAKIM/SANHA/HMC).", "Quran (Surah Al-A'raf: 157)"),
        HaramRule("carmine dye", "Colorant E120 sourced from crushed cochineal insects.", "Prohibited under standard Halal criteria"),
        HaramRule("carmine lake", "Aluminium salt of carmine dye (E120) from crushed insects.", "Prohibited under standard Halal criteria"),
        HaramRule("natural red 4", "Chemical synonym for Carmine/Cochineal (E120). Prohibited insect dye.", "Prohibited under standard Halal criteria")
    )

    private val mashbuhRules = listOf(
        // Gelatin (Ambiguous source)
        MashbuhRule("gelatin", "Gelling agent from animal collagen. Halal ONLY if certified 100% Halal Bovine (Beef) or Fish. Mashbuh if uncertified in Western foods.", "Hadith Nu'man ibn Bashir (Bukhari 52, Muslim 1599): «فَمَنِ اتَّقَى الشُّبُهَاتِ اسْتَبْرَأَ لِدِينِهِ وَعِرْضِهِ»", "Look for Agar-Agar (E406), Pectin (E440), or certified Halal beef gelatin."),
        MashbuhRule("gelatine", "Animal collagen of unverified origin (could be pork or non-dhabihah cattle).", "Bukhari 52, Muslim 1599", "Look for certified Halal gelatin or plant jellies."),
        MashbuhRule("softgel capsule", "Capsule shells in pharmacy are predominantly made from animal gelatin.", "Guidance on verifying vegetarian HPMC capsules", "Request vegetarian / HPMC capsule alternatives.", ProductCategory.PHARMACEUTICALS),
        MashbuhRule("gelatin capsule", "Pharmaceutical capsule shell made of animal gelatin.", "Consult Muslim physician/pharmacist for alternatives", "Choose liquid or vegetable capsule (HPMC) formulations.", ProductCategory.PHARMACEUTICALS),

        // Animal Collagen, Tallow & Keratin
        MashbuhRule("collagen", "Animal connective tissue protein. Sourced from bovine or porcine hides unless specified Marine/Fish.", "Doubtful origin without Halal/Marine certification", "Look for 100% Marine Collagen or plant peptides."),
        MashbuhRule("sodium tallowate", "Soap base made from animal tallow (often pig or unslaughtered cattle fat).", "Doubtful animal fat in non-halal cosmetics", "Choose 100% vegetable soap bases (Sodium Palmate, Sodium Cocoate, Olive Castile soap).", ProductCategory.COSMETICS),
        MashbuhRule("tallow", "Rendered animal fat. Doubtful/prohibited if from swine or non-halal cattle.", "Doubtful animal fat", "Use vegetable palm fat or olive oil.", ProductCategory.COSMETICS),
        MashbuhRule("lanolin", "Waxy ester from sheep's wool. Generally permissible if purified, but check for uncertified animal additives.", "Permissible if cleaned; doubtful with animal additives", "Look for plant squalane, shea butter, or certified Halal lanolin.", ProductCategory.COSMETICS),
        MashbuhRule("keratin", "Protein hydrolyzed from poultry feathers, animal horns, or pig bristles.", "Doubtful origin", "Choose hydrolyzed wheat protein, pea peptide, or rice protein.", ProductCategory.COSMETICS),
        MashbuhRule("squalene", "Emollient historically harvested from deep-sea shark liver or animal tissue.", "Doubtful unless olive-derived squalane", "Look for plant Squalane (from olives or sugarcane).", ProductCategory.COSMETICS),

        // Emulsifiers & Fatty Acids (E471, E472, Glycerin, Stearic Acid)
        MashbuhRule("mono and diglycerides", "Fatty acid emulsifier (E471). Halal if plant-derived (palm/soy); Doubtful if animal tallow.", "Hadith on avoiding doubtful matters (Bukhari 52)", "Look for labels stating '100% Vegetable Origin' or Halal Certification."),
        MashbuhRule("mono- and diglycerides", "Fatty acid emulsifier (E471). Plant or animal origin.", "Bukhari 52", "Look for 'Vegetable Mono- and Diglycerides'."),
        MashbuhRule("monoglycerides", "Emulsifier from fats of unknown origin.", "Bukhari 52", "Check for plant-based declaration."),
        MashbuhRule("diglycerides", "Emulsifier from fats of unknown origin.", "Bukhari 52", "Check for plant-based declaration."),
        MashbuhRule("glycerol", "Humectant (E422). Halal if plant-based; doubtful if animal tallow.", "Bukhari 52", "Choose vegetable glycerin / vegetable glycerol."),
        MashbuhRule("glycerin", "Humectant (E422). May be animal or plant source.", "Bukhari 52", "Choose vegetable glycerin."),
        MashbuhRule("polysorbate", "Emulsifiers (E432-E436). Often synthesised with stearic acid from animal or plant fats.", "Doubtful fatty acid source", "Look for plant-derived emulsifiers."),
        MashbuhRule("stearic acid", "Fatty acid (E570) from animal tallow or plant oils.", "Doubtful fat source", "Choose vegetable stearic acid."),
        MashbuhRule("magnesium stearate", "Tablet lubricant (E572). Doubtful if animal source; Halal if vegetable source.", "Bukhari 52", "Look for 'Vegetable Magnesium Stearate'."),

        // Rennet & Enzymes in Cheese
        MashbuhRule("rennet", "Enzyme for cheese curdling. Halal if microbial/vegetarian or halal calf; doubtful if non-slaughtered calf.", "Fiqh Clarification: Microbial rennet is 100% Halal. Animal rennet from non-slaughtered calf has difference of opinion (Imam Abu Hanifah permits, Jumhur forbids).", "Look for 'Microbial Rennet' or 'Vegetarian Cheese'."),
        MashbuhRule("animal rennet", "Derived from stomach of unverified calves.", "Classical Fiqh difference (Abu Hanifah vs Jumhur)", "Look for microbial or fungal rennet."),
        MashbuhRule("whey", "Cheese byproduct. Permissible if cheese used microbial rennet; doubtful if animal rennet was used.", "Bukhari 52", "Look for vegetarian whey or halal certified whey."),
        MashbuhRule("enzymes", "May be microbial/plant (Halal) or porcine/animal (Haram/Doubtful).", "Doubtful origin", "Look for 'Microbial enzymes' or 'Plant enzymes'."),
        MashbuhRule("lipase", "Fat-splitting enzyme. Can be animal pancreatic (often porcine) or microbial.", "Doubtful enzyme source", "Look for microbial lipase."),
        MashbuhRule("shortening", "Can contain mix of animal and vegetable fats if unlabelled.", "Bukhari 52", "Choose certified 100% all-vegetable shortening."),
        MashbuhRule("shellac", "Resin secreted by lac bugs (E904). Mashbuh / minor dispute among scholars.", "Majority consider it permissible glazing, some avoid bug secretions", "Choose carnauba wax (E903) glazing."),
        MashbuhRule("confectioner's glaze", "Often contains shellac (E904).", "Minor dispute among scholars", "Look for carnauba wax or pectin glaze."),
        MashbuhRule("l-cysteine", "Dough conditioner (E920). Sourced from duck feathers, synthetic, or pig bristles.", "Human/Porcine source prohibited; Duck feather/Synthetic allowed", "Choose bread with synthetic/microbial dough conditioners."),
        MashbuhRule("heparin", "Anticoagulant medication sourced from porcine (pig) intestinal tissue.", "Medical necessity (Dharurah - Quran 2:173) applies if no halal alternative exists", "Consult physician for synthetic or bovine heparin.", ProductCategory.PHARMACEUTICALS),
        MashbuhRule("alcohol denat", "Topical denatured solvent in cosmetics/perfumes. Non-potable; permissible for external application according to modern Fatawa.", "Contemporary Fiqh consensus on external topical use", "External cosmetic application is permitted.", ProductCategory.COSMETICS),
        MashbuhRule("sd alcohol", "Topical denatured alcohol in cosmetics. Allowed for external use; not for oral consumption.", "External cosmetic application is permitted.", "External cosmetic application is permitted.", ProductCategory.COSMETICS),

        // Strict non-Dhabihah animal meats & byproducts
        MashbuhRule("chicken", "Doubtful (Mashbuh): Sourced from chicken meat. Only Halal if certified slaughtered according to Islamic Shariah (Zabiha/Dhabihah). Non-certified poultry is typically non-dhabihah (not permissible).", "Quran (Surah Al-Ma'idah: 3): «حُرِّمَتْ عَلَيْكُمُ الْمَيْتَةُ... وَمَا أُهِلَّ لِغَيْرِ اللَّهِ بِهِ»"),
        MashbuhRule("beef", "Doubtful (Mashbuh): Sourced from bovine meat. Only Halal if certified slaughtered according to Islamic Shariah (Zabiha/Dhabihah).", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("lamb", "Doubtful (Mashbuh): Sourced from sheep meat. Only Halal if slaughtered according to Islamic Shariah (Zabiha/Dhabihah).", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("mutton", "Doubtful (Mashbuh): Sourced from sheep meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("turkey", "Doubtful (Mashbuh): Sourced from turkey meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("duck", "Doubtful (Mashbuh): Sourced from duck meat.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("meat", "Doubtful (Mashbuh): Unspecified animal meat. Must be certified Halal slaughtered to be permissible.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("poultry", "Doubtful (Mashbuh): Unspecified poultry meat. Must be certified Halal slaughtered to be permissible.", "Quran (Surah Al-Ma'idah: 3)"),
        MashbuhRule("animal fat", "Doubtful (Mashbuh): Fat from animal source. May contain non-dhabihah beef/sheep fat or swine fat.", "Bukhari 52, Muslim 1599"),
        MashbuhRule("animal protein", "Doubtful (Mashbuh): Protein derived from animal sources.", "Bukhari 52"),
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
        MashbuhRule("glycerides", "Doubtful (Mashbuh): Glycerides of potentially animal origin.", "Bukhari 52"),
        MashbuhRule("gelatin (bovine)", "Bovine (beef) gelatin. Halal only if certified from animals slaughtered according to Shariah. In Western/non-certified products, it is often from non-dhabihah animals.", "Bukhari 52, Muslim 1599", "Look for certified Halal beef gelatin, fish gelatin, or plant alternatives."),
        MashbuhRule("bovine gelatin", "Gelatin sourced from cows/cattle of unknown slaughter origin.", "Bukhari 52, Muslim 1599"),
        MashbuhRule("beef gelatin", "Beef gelatin of unknown slaughter origin.", "Bukhari 52, Muslim 1599"),
        MashbuhRule("whey protein", "Whey protein from cheese-making. May involve animal rennet from non-slaughtered animals.", "Bukhari 52", "Look for vegetarian-labeled whey protein or Halal-certified whey."),
        MashbuhRule("whey powder", "Whey byproduct of cheese production.", "Bukhari 52"),
        MashbuhRule("whey isolate", "Highly filtered whey protein byproduct.", "Bukhari 52"),
        MashbuhRule("pepsin", "Enzyme often extracted from pig or uncertified calf stomachs. Haram if porcine; Mashbuh if bovine.", "Quran (Surah Al-Ma'idah: 3) & Bukhari 52"),
        MashbuhRule("l-cystine", "L-cystine amino acid. Can be sourced from duck feathers or animal hair.", "Bukhari 52"),
        MashbuhRule("calcium stearate", "Tablet binder (E470a) made with stearic acid. Can be animal-derived or plant-derived.", "Bukhari 52"),
        MashbuhRule("sodium stearate", "Emulsifier/soap base (E470a) made from stearic acid. May be of animal fat origin.", "Bukhari 52"),
        MashbuhRule("potassium stearate", "Emulsifier (E470a) made from stearic acid.", "Bukhari 52"),
        MashbuhRule("stearyl tartrate", "Bread improver (E483). Sourced from animal or vegetable fatty acids.", "Bukhari 52"),
        MashbuhRule("monostearate", "Fatty acid ester compound. May be sourced from animal fats.", "Bukhari 52"),
        MashbuhRule("distearate", "Fatty acid ester compound of potentially animal fat origin.", "Bukhari 52"),
        MashbuhRule("tristearate", "Fatty acid ester compound of potentially animal fat origin.", "Bukhari 52"),
        MashbuhRule("rennet casein", "Casein protein curdled with animal rennet.", "Bukhari 52"),
        MashbuhRule("cheese powder", "Powdered cheese product. Might contain animal rennet from non-slaughtered cattle.", "Bukhari 52"),
        MashbuhRule("disodium inosinate", "Flavor enhancer (E631). Can be sourced from meat/fish or plant/microbial fermentation.", "Bukhari 52", "Look for vegetarian/vegan labeling or Halal certificate."),
        MashbuhRule("disodium guanylate", "Flavor enhancer (E627). Can be sourced from animal, fish, yeast, or seaweed.", "Bukhari 52"),
        MashbuhRule("collagen peptides", "Hydrolyzed animal collagen hides/bones.", "Bukhari 52"),
        MashbuhRule("bone meal", "Crushed animal bone fertilizer or supplement.", "Bukhari 52"),
        MashbuhRule("amino acids", "Amino acid compounds. Sourced from feathers, hair, or synthetic processes.", "Bukhari 52"),
        MashbuhRule("polyglycerol polyricinoleate", "Chocolate emulsifier (E476). Glycerol component can be animal-derived.", "Bukhari 52"),
        MashbuhRule("pgpr", "Chocolate emulsifier (E476) synthesized from castor oil and animal/vegetable glycerol.", "Bukhari 52"),
        MashbuhRule("sodium stearoyl lactylate", "Dough conditioner (E481) made with stearic acid of unknown origin.", "Bukhari 52"),
        MashbuhRule("ssl", "E481 (Sodium Stearoyl Lactylate) emulsifier.", "Bukhari 52"),
        MashbuhRule("polysorbate 60", "Emulsifier (E435) containing stearic acid of potentially animal origin.", "Bukhari 52"),
        MashbuhRule("polysorbate 80", "Emulsifier (E433) containing oleic acid of potentially animal origin.", "Bukhari 52"),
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
                        reason = "${special.reason} [${special.fiqhRef}]"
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
            val eCode = localECodesMap[standardCode] ?: ECode(
                code = standardCode,
                name = "Additive $standardCode",
                status = if (isCertifiedHalal || isCertifiedVegan) IngredientStatus.HALAL else IngredientStatus.UNKNOWN,
                category = "Food / Cosmetic Additives",
                source = if (isCertifiedHalal || isCertifiedVegan) "Certified Halal/Plant Origin" else "Chemical or Natural",
                description = "Additive classified under code $standardCode."
            )

            // If product is certified Halal or Vegan, ambiguous E-codes (like E471, E422, E472e) become Halal!
            val effectiveStatus = if ((isCertifiedHalal || isCertifiedVegan) && eCode.status == IngredientStatus.MASHBUH) {
                IngredientStatus.HALAL
            } else {
                eCode.status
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
                        eCodeDetails = eCode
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
                            reason = "${rule.reason} [${rule.fiqhRef}]"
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
                                reason = reasonText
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
                                reason = "${rule.reason} [${rule.fiqhRef}]"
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
