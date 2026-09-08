import os, re

file_path = "app/src/main/java/com/example/data/local/ECodePrepopulationData.kt"

additional = """
        ECode(code = "E620", name = "Glutamic acid", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Microbial", description = "Flavour enhancer.", commonIn = "Savoury products"),
        ECode(code = "E622", name = "Monopotassium glutamate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Microbial", description = "Flavour enhancer.", commonIn = "Low-sodium foods"),
        ECode(code = "E623", name = "Calcium diglutamate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Microbial", description = "Flavour enhancer.", commonIn = "Savoury products"),
        ECode(code = "E624", name = "Monoammonium glutamate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Microbial", description = "Flavour enhancer.", commonIn = "Savoury products"),
        ECode(code = "E625", name = "Magnesium diglutamate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Microbial", description = "Flavour enhancer.", commonIn = "Savoury products"),
        ECode(code = "E203", name = "Calcium sorbate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Calcium salt of sorbic acid.", commonIn = "Cheese, baked goods"),
        ECode(code = "E213", name = "Calcium benzoate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Calcium salt of benzoic acid.", commonIn = "Beverages, foods"),
        ECode(code = "E215", name = "Sodium ethyl p-hydroxybenzoate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungal preservative.", commonIn = "Confectionery"),
        ECode(code = "E218", name = "Methylparaben", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungal preservative.", commonIn = "Cosmetics, food"),
        ECode(code = "E219", name = "Sodium methyl p-hydroxybenzoate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungal preservative.", commonIn = "Cosmetics, food"),
        ECode(code = "E230", name = "Biphenyl / Diphenyl", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Used for citrus fruits.", commonIn = "Citrus fruits"),
        ECode(code = "E231", name = "Orthophenyl phenol", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Agricultural fungicide.", commonIn = "Citrus fruits"),
        ECode(code = "E232", name = "Sodium orthophenyl phenol", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungicide.", commonIn = "Citrus fruits"),
        ECode(code = "E233", name = "Thiabendazole", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungicide.", commonIn = "Bananas, citrus fruits"),
        ECode(code = "E234", name = "Nisin", status = IngredientStatus.HALAL, category = "Preservatives", source = "Microbial", description = "Antibacterial preservative.", commonIn = "Cheese, meats"),
        ECode(code = "E235", name = "Natamycin", status = IngredientStatus.HALAL, category = "Preservatives", source = "Microbial", description = "Fungal preservative.", commonIn = "Cheese rind"),
        ECode(code = "E239", name = "Hexamethylene tetramine", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative against fungi and bacteria.", commonIn = "Provolone cheese"),
        ECode(code = "E242", name = "Dimethyl dicarbonate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Beverage preservative.", commonIn = "Wine, cider"),
        ECode(code = "E249", name = "Potassium nitrite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Meat curing agent.", commonIn = "Cured meats"),
        ECode(code = "E261", name = "Potassium acetate", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Sauces"),
        ECode(code = "E263", name = "Calcium acetate", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Desserts"),
        ECode(code = "E297", name = "Fumaric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic/Plant", description = "Acidity regulator.", commonIn = "Beverages"),
        ECode(code = "E302", name = "Calcium ascorbate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Vitamin C salt.", commonIn = "Bouillons"),
        ECode(code = "E304", name = "Fatty acid esters of ascorbic acid", status = IngredientStatus.MUSHBOOH, category = "Antioxidants", source = "Plant or Animal", description = "Derived from ascorbic and fatty acids.", commonIn = "Margarine"),
        ECode(code = "E308", name = "Synthetic gamma-tocopherol", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Synthetic Vitamin E.", commonIn = "Fats"),
        ECode(code = "E309", name = "Synthetic delta-tocopherol", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Synthetic Vitamin E.", commonIn = "Fats"),
        ECode(code = "E310", name = "Propyl gallate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant for fats.", commonIn = "Margarine, chewing gum"),
        ECode(code = "E311", name = "Octyl gallate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant for fats.", commonIn = "Fats"),
        ECode(code = "E312", name = "Dodecyl gallate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant for fats.", commonIn = "Fats"),
        ECode(code = "E315", name = "Erythorbic acid", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant.", commonIn = "Meat products"),
        ECode(code = "E316", name = "Sodium erythorbate", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant.", commonIn = "Meat products"),
        ECode(code = "E325", name = "Sodium lactate", status = IngredientStatus.MUSHBOOH, category = "Antioxidants", source = "Plant or Animal", description = "Lactic acid salt.", commonIn = "Sweets, cheeses"),
        ECode(code = "E326", name = "Potassium lactate", status = IngredientStatus.MUSHBOOH, category = "Antioxidants", source = "Plant or Animal", description = "Lactic acid salt.", commonIn = "Cheeses"),
        ECode(code = "E327", name = "Calcium lactate", status = IngredientStatus.MUSHBOOH, category = "Antioxidants", source = "Plant or Animal", description = "Lactic acid salt.", commonIn = "Cheeses"),
        ECode(code = "E332", name = "Potassium citrates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Citric acid salt.", commonIn = "Cheeses"),
        ECode(code = "E333", name = "Calcium citrates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Citric acid salt.", commonIn = "Cheeses"),
        ECode(code = "E335", name = "Sodium tartrates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant/Synthetic", description = "Tartaric acid salt.", commonIn = "Biscuits"),
        ECode(code = "E336", name = "Potassium tartrates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant/Synthetic", description = "Tartaric acid salt.", commonIn = "Biscuits"),
        ECode(code = "E337", name = "Sodium potassium tartrate", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant/Synthetic", description = "Tartaric acid salt.", commonIn = "Biscuits"),
        ECode(code = "E339", name = "Sodium phosphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Phosphoric acid salt.", commonIn = "Cheese, baking powder"),
        ECode(code = "E340", name = "Potassium phosphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Phosphoric acid salt.", commonIn = "Cheese, baking powder"),
        ECode(code = "E341", name = "Calcium phosphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral/Animal", description = "Phosphoric acid salt. Check if derived from animal bones.", commonIn = "Cheese, baking powder"),
        ECode(code = "E343", name = "Magnesium phosphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Phosphoric acid salt.", commonIn = "Cheese, baking powder"),
        ECode(code = "E416", name = "Karaya gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Ice cream"),
        ECode(code = "E417", name = "Tara gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Ice cream"),
        ECode(code = "E418", name = "Gellan gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Microbial", description = "Thickening agent.", commonIn = "Ice cream"),
        ECode(code = "E425", name = "Konjac", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Jellies"),
        ECode(code = "E431", name = "Polyoxyethylene (40) stearate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of stearic acid source.", commonIn = "Baked goods"),
        ECode(code = "E434", name = "Polysorbate 40", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of palmitic acid source.", commonIn = "Baked goods"),
        ECode(code = "E435", name = "Polysorbate 60", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of stearic acid source.", commonIn = "Baked goods"),
        ECode(code = "E436", name = "Polysorbate 65", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of stearic acid source.", commonIn = "Baked goods"),
        ECode(code = "E442", name = "Ammonium phosphatides", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of fatty acids source.", commonIn = "Chocolate"),
        ECode(code = "E444", name = "Sucrose acetate isobutyrate", status = IngredientStatus.HALAL, category = "Emulsifiers", source = "Synthetic", description = "Emulsifier.", commonIn = "Beverages"),
        ECode(code = "E445", name = "Glycerol esters of wood rosins", status = IngredientStatus.HALAL, category = "Emulsifiers", source = "Plant", description = "Emulsifier.", commonIn = "Beverages"),
        ECode(code = "E450", name = "Diphosphates", status = IngredientStatus.HALAL, category = "Emulsifiers", source = "Mineral", description = "Emulsifier.", commonIn = "Cheese, meat"),
        ECode(code = "E451", name = "Triphosphates", status = IngredientStatus.HALAL, category = "Emulsifiers", source = "Mineral", description = "Emulsifier.", commonIn = "Cheese, meat"),
        ECode(code = "E452", name = "Polyphosphates", status = IngredientStatus.HALAL, category = "Emulsifiers", source = "Mineral", description = "Emulsifier.", commonIn = "Cheese, meat"),
        ECode(code = "E459", name = "Beta-cyclodextrin", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Beverages"),
        ECode(code = "E460", name = "Cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E461", name = "Methyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E462", name = "Ethyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E463", name = "Hydroxypropyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E464", name = "Hydroxypropyl methyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E465", name = "Ethyl methyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E468", name = "Cross-linked sodium carboxymethyl cellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E469", name = "Enzymatically hydrolysed carboxymethylcellulose", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Diet foods"),
        ECode(code = "E477", name = "Propane-1,2-diol esters of fatty acids", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of fatty acids source.", commonIn = "Baked goods"),
        ECode(code = "E479b", name = "Thermally oxidized soya bean oil interacted with mono- and diglycerides of fatty acids", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Requires verification of fatty acids source.", commonIn = "Baked goods"),
        ECode(code = "E504", name = "Magnesium carbonates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E507", name = "Hydrochloric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E511", name = "Magnesium chloride", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Tofu"),
        ECode(code = "E512", name = "Stannous chloride", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Antioxidant.", commonIn = "Canned asparagus"),
        ECode(code = "E513", name = "Sulphuric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E514", name = "Sodium sulphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E515", name = "Potassium sulphates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E516", name = "Calcium sulphate", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Tofu"),
        ECode(code = "E517", name = "Ammonium sulphate", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cheese"),
        ECode(code = "E520", name = "Aluminium sulphate", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Candied fruits"),
        ECode(code = "E521", name = "Aluminium sodium sulphate", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Candied fruits"),
        ECode(code = "E522", name = "Aluminium potassium sulphate", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Candied fruits"),
        ECode(code = "E523", name = "Aluminium ammonium sulphate", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Candied fruits"),
        ECode(code = "E524", name = "Sodium hydroxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Pretzels"),
        ECode(code = "E525", name = "Potassium hydroxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E526", name = "Calcium hydroxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E527", name = "Ammonium hydroxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E528", name = "Magnesium hydroxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E529", name = "Calcium oxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E530", name = "Magnesium oxide", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Cocoa"),
        ECode(code = "E535", name = "Sodium ferrocyanide", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Synthetic", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E536", name = "Potassium ferrocyanide", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Synthetic", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E538", name = "Calcium ferrocyanide", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Synthetic", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E541", name = "Sodium aluminium phosphate", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Synthetic", description = "Acidity regulator.", commonIn = "Baked goods"),
        ECode(code = "E552", name = "Calcium silicate", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E553a", name = "Magnesium silicate", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E553b", name = "Talc", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Rice"),
        ECode(code = "E554", name = "Sodium aluminium silicate", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E555", name = "Potassium aluminium silicate", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E556", name = "Calcium aluminium silicate", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Salt"),
        ECode(code = "E558", name = "Bentonite", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Wine"),
        ECode(code = "E559", name = "Aluminium silicate (Kaolin)", status = IngredientStatus.HALAL, category = "Anti-caking agents", source = "Mineral", description = "Anti-caking agent.", commonIn = "Wine")
"""

with open(file_path, "r") as f:
    content = f.read()

lines_to_add = []
for line in additional.strip().split('\n'):
    code_match = re.search(r'code\s*=\s*"([^"]+)"', line)
    if code_match:
        code = code_match.group(1)
        if f'code = "{code}"' not in content:
            lines_to_add.append(line.strip())

if lines_to_add:
    target = "    )\n}"
    replacement = ",\n        " + ",\n        ".join(lines_to_add) + "\n    )\n}"
    if target in content:
        with open(file_path, "w") as f:
            f.write(content.replace(target, replacement))
        print(f"Added {len(lines_to_add)} new E-codes.")
    else:
        print("Failed to find target '    )\\n}'")
else:
    print("No new E-codes to add.")
