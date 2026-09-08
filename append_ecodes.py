import re

new_ecodes = """
        ECode(code = "E104", name = "Quinoline Yellow", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic yellow food dye.", commonIn = "Drinks, confectionery, desserts"),
        ECode(code = "E123", name = "Amaranth", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic dark red to purple food dye.", commonIn = "Cake mixes, fruit fillings"),
        ECode(code = "E124", name = "Ponceau 4R", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic strawberry red dye.", commonIn = "Jellies, soups, drinks"),
        ECode(code = "E127", name = "Erythrosine", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic cherry-pink dye.", commonIn = "Candied cherries, sweets"),
        ECode(code = "E131", name = "Patent Blue V", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic dark bluish dye.", commonIn = "Sweets, drinks"),
        ECode(code = "E132", name = "Indigo Carmine", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic blue color.", commonIn = "Ice cream, sweets, baked goods"),
        ECode(code = "E141", name = "Copper complexes of chlorophylls", status = IngredientStatus.HALAL, category = "Colours", source = "Plant/Synthetic", description = "Olive-green colour from chlorophyll.", commonIn = "Chewing gum, ice cream"),
        ECode(code = "E142", name = "Green S", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic green dye.", commonIn = "Mint sauce, desserts, peas"),
        ECode(code = "E150b", name = "Caustic sulfite caramel", status = IngredientStatus.HALAL, category = "Colours", source = "Plant", description = "Caramel color produced with sulfite compounds.", commonIn = "Tea, whiskey, brandy"),
        ECode(code = "E150c", name = "Ammonia caramel", status = IngredientStatus.HALAL, category = "Colours", source = "Plant", description = "Caramel color produced with ammonium compounds.", commonIn = "Soy sauce, beer"),
        ECode(code = "E150d", name = "Sulfite ammonia caramel", status = IngredientStatus.HALAL, category = "Colours", source = "Plant", description = "Caramel color produced with both sulfite and ammonium.", commonIn = "Colas, soft drinks"),
        ECode(code = "E160b", name = "Annatto, bixin, norbixin", status = IngredientStatus.HALAL, category = "Colours", source = "Plant extract (Achiote tree)", description = "Natural orange-red pigment.", commonIn = "Cheese, butter, margarine"),
        ECode(code = "E160d", name = "Lycopene", status = IngredientStatus.HALAL, category = "Colours", source = "Plant extract (Tomatoes)", description = "Natural red pigment.", commonIn = "Soups, sauces"),
        ECode(code = "E161b", name = "Lutein", status = IngredientStatus.HALAL, category = "Colours", source = "Plant extract", description = "Natural yellow pigment.", commonIn = "Soups, dressings, pastries"),
        ECode(code = "E162", name = "Beetroot Red, betanin", status = IngredientStatus.HALAL, category = "Colours", source = "Plant extract (Beetroot)", description = "Natural red-purple pigment.", commonIn = "Yogurts, ice cream"),
        ECode(code = "E163", name = "Anthocyanins", status = IngredientStatus.HALAL, category = "Colours", source = "Plant extract", description = "Natural red/purple/blue pigments.", commonIn = "Jellies, drinks"),
        ECode(code = "E170", name = "Calcium carbonate", status = IngredientStatus.HALAL, category = "Colours / Anti-caking", source = "Mineral", description = "White colour and anti-caking agent.", commonIn = "Bread, toothpaste"),
        ECode(code = "E171", name = "Titanium dioxide", status = IngredientStatus.HALAL, category = "Colours", source = "Mineral", description = "White food colorant.", commonIn = "Sweets, chewing gum"),
        ECode(code = "E172", name = "Iron oxides and hydroxides", status = IngredientStatus.HALAL, category = "Colours", source = "Mineral", description = "Yellow, red, and black colorants.", commonIn = "Cake decorations, salmon paste"),
        ECode(code = "E173", name = "Aluminium", status = IngredientStatus.HALAL, category = "Colours", source = "Mineral", description = "Metallic surface colorant.", commonIn = "Cake decorations"),
        ECode(code = "E174", name = "Silver", status = IngredientStatus.HALAL, category = "Colours", source = "Mineral", description = "Silver colour used for surface decoration.", commonIn = "Chocolates, sweets"),
        ECode(code = "E175", name = "Gold", status = IngredientStatus.HALAL, category = "Colours", source = "Mineral", description = "Gold colour used for surface decoration.", commonIn = "Chocolates, liqueurs"),
        ECode(code = "E210", name = "Benzoic acid", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Antibacterial and antifungal preservative.", commonIn = "Drinks, preserves"),
        ECode(code = "E212", name = "Potassium benzoate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative preventing mold and yeast.", commonIn = "Soft drinks"),
        ECode(code = "E221", name = "Sodium sulfite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative and antioxidant.", commonIn = "Wine, dried fruit"),
        ECode(code = "E223", name = "Sodium metabisulfite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative and antioxidant.", commonIn = "Baking, wine"),
        ECode(code = "E252", name = "Potassium nitrate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Mineral/Synthetic", description = "Curing salt for meats.", commonIn = "Cured meats, cheese"),
        ECode(code = "E260", name = "Acetic acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant/Synthetic", description = "Vinegar component used as acidity regulator.", commonIn = "Pickles, sauces"),
        ECode(code = "E262", name = "Sodium acetates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator and preservative.", commonIn = "Chips, snacks"),
        ECode(code = "E282", name = "Calcium propionate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Mold inhibitor in bakery products.", commonIn = "Bread, baked goods"),
        ECode(code = "E296", name = "Malic acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Sourness provider.", commonIn = "Candies, drinks"),
        ECode(code = "E301", name = "Sodium ascorbate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Vitamin C sodium salt.", commonIn = "Cured meats"),
        ECode(code = "E319", name = "Tert-butylhydroquinone (TBHQ)", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Preservative for unsaturated vegetable oils.", commonIn = "Frying oils, chips"),
        ECode(code = "E320", name = "Butylated hydroxyanisole (BHA)", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant preventing fat rancidity.", commonIn = "Butter, meats, cereals"),
        ECode(code = "E321", name = "Butylated hydroxytoluene (BHT)", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant preventing fat rancidity.", commonIn = "Chewing gum, shortening"),
        ECode(code = "E331", name = "Sodium citrates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Sodium salts of citric acid.", commonIn = "Energy drinks, gelatin desserts"),
        ECode(code = "E338", name = "Phosphoric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Provides tangy or sour taste.", commonIn = "Colas, jams"),
        ECode(code = "E401", name = "Sodium alginate", status = IngredientStatus.HALAL, category = "Thickeners", source = "Seaweed", description = "Extract from brown algae used for thickening.", commonIn = "Ice cream, syrups"),
        ECode(code = "E414", name = "Acacia gum (gum arabic)", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant extract (Acacia tree)", description = "Natural gum used as stabilizer.", commonIn = "Candies, soft drinks"),
        ECode(code = "E432", name = "Polysorbate 20", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal fatty acids", description = "Emulsifier. Requires verification of lauric acid source.", commonIn = "Ice drops, cosmetics"),
        ECode(code = "E433", name = "Polysorbate 80", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal fatty acids", description = "Emulsifier. Requires verification of oleic acid source.", commonIn = "Ice cream, pickles"),
        ECode(code = "E466", name = "Carboxy methyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant cellulose", description = "Viscosity modifier.", commonIn = "Ice cream, gluten-free baking"),
        ECode(code = "E472b", name = "Lactic acid esters of mono- and diglycerides", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant oils or Animal fats", description = "Origin of fatty acids must be verified.", commonIn = "Desserts, bakery goods"),
        ECode(code = "E472c", name = "Citric acid esters of mono- and diglycerides", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant oils or Animal fats", description = "Origin of fatty acids must be verified.", commonIn = "Sausages, infant formula"),
        ECode(code = "E501", name = "Potassium carbonates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Acidity regulator and raising agent.", commonIn = "Cocoa powders, gingerbread"),
        ECode(code = "E503", name = "Ammonium carbonates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral/Synthetic", description = "Raising agent for flat baked goods.", commonIn = "Crackers, cookies"),
        ECode(code = "E551", name = "Silicon dioxide", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Prevents powders from clumping.", commonIn = "Spices, dry soups"),
        ECode(code = "E950", name = "Acesulfame K", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Synthetic", description = "Calorie-free artificial sweetener.", commonIn = "Diet drinks, chewing gum"),
        ECode(code = "E951", name = "Aspartame", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Synthetic", description = "Low-calorie artificial sweetener.", commonIn = "Diet sodas, sugar-free gum"),
        ECode(code = "E953", name = "Isomalt", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Sugar", description = "Sugar alcohol used as a sugar substitute.", commonIn = "Sugar-free candies"),
        ECode(code = "E960", name = "Steviol glycosides", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Plant extract (Stevia)", description = "Natural zero-calorie sweetener.", commonIn = "Diet drinks, yogurts"),
        ECode(code = "E968", name = "Erythritol", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Fermentation of plant sugars", description = "Zero-calorie sugar alcohol.", commonIn = "Low-carb foods, diet drinks")
"""

with open("app/src/main/java/com/example/data/local/ECodePrepopulationData.kt", "r") as f:
    content = f.read()

target = "    )\n}"
replacement = ",\n" + new_ecodes + "    )\n}"

if target in content:
    with open("app/src/main/java/com/example/data/local/ECodePrepopulationData.kt", "w") as f:
        f.write(content.replace(target, replacement))
    print("Success")
else:
    print("Failed to find target")
