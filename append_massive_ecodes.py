import os, re

file_path = "app/src/main/java/com/example/data/local/ECodePrepopulationData.kt"

additional = """
        ECode(code = "E100", name = "Curcumin", status = IngredientStatus.HALAL, category = "Colours", source = "Plant (Turmeric)", description = "Natural yellow-orange colour.", commonIn = "Mustard, margarine"),
        ECode(code = "E101", name = "Riboflavin", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic/Plant", description = "Vitamin B2, yellow colour.", commonIn = "Cereals, sauces"),
        ECode(code = "E102", name = "Tartrazine", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic lemon yellow azo dye.", commonIn = "Soft drinks, sweets"),
        ECode(code = "E110", name = "Sunset Yellow FCF", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic orange azo dye.", commonIn = "Squash, jellies"),
        ECode(code = "E122", name = "Azorubine / Carmoisine", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic red azo dye.", commonIn = "Jams, sweets"),
        ECode(code = "E129", name = "Allura Red AC", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic red azo dye.", commonIn = "Sweets, drinks"),
        ECode(code = "E133", name = "Brilliant Blue FCF", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic blue dye.", commonIn = "Dairy products, sweets"),
        ECode(code = "E143", name = "Fast Green FCF", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic sea green dye.", commonIn = "Canned peas, jellies"),
        ECode(code = "E151", name = "Brilliant Black BN", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic black dye.", commonIn = "Desserts, sweets"),
        ECode(code = "E153", name = "Carbon black", status = IngredientStatus.MUSHBOOH, category = "Colours", source = "Plant or Animal", description = "Can be derived from animal bones (haram) or plant matter (halal).", commonIn = "Confectionery"),
        ECode(code = "E155", name = "Brown HT", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic", description = "Synthetic brown coal tar dye.", commonIn = "Chocolate cakes"),
        ECode(code = "E161g", name = "Canthaxanthin", status = IngredientStatus.HALAL, category = "Colours", source = "Synthetic/Mushroom", description = "Orange-red colour.", commonIn = "Sausages"),
        ECode(code = "E200", name = "Sorbic acid", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative against fungi and yeast.", commonIn = "Cheese, wine"),
        ECode(code = "E202", name = "Potassium sorbate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Potassium salt of sorbic acid.", commonIn = "Cheese, wine, baked goods"),
        ECode(code = "E211", name = "Sodium benzoate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative against yeast and bacteria.", commonIn = "Soft drinks, pickles"),
        ECode(code = "E214", name = "Ethylparaben", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Fungal preservative.", commonIn = "Confectionery"),
        ECode(code = "E220", name = "Sulfur dioxide", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative and antioxidant.", commonIn = "Dried fruits, wine"),
        ECode(code = "E222", name = "Sodium bisulfite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative.", commonIn = "Wine"),
        ECode(code = "E224", name = "Potassium metabisulfite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Preservative.", commonIn = "Wine, beer"),
        ECode(code = "E250", name = "Sodium nitrite", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Curing salt.", commonIn = "Processed meats"),
        ECode(code = "E251", name = "Sodium nitrate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Curing salt.", commonIn = "Processed meats"),
        ECode(code = "E270", name = "Lactic acid", status = IngredientStatus.MUSHBOOH, category = "Preservatives", source = "Plant or Animal", description = "Often from plant fermentation, but can use animal media.", commonIn = "Sweets, dressings"),
        ECode(code = "E280", name = "Propionic acid", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Mold inhibitor.", commonIn = "Bread"),
        ECode(code = "E281", name = "Sodium propionate", status = IngredientStatus.HALAL, category = "Preservatives", source = "Synthetic", description = "Mold inhibitor.", commonIn = "Bakery products"),
        ECode(code = "E300", name = "Ascorbic acid", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Vitamin C.", commonIn = "Fruit juices, bread"),
        ECode(code = "E306", name = "Tocopherol-rich extract", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Plant", description = "Vitamin E.", commonIn = "Vegetable oils"),
        ECode(code = "E307", name = "Alpha-tocopherol", status = IngredientStatus.HALAL, category = "Antioxidants", source = "Synthetic", description = "Synthetic Vitamin E.", commonIn = "Oils, fats"),
        ECode(code = "E322", name = "Lecithins", status = IngredientStatus.MUSHBOOH, category = "Antioxidants", source = "Plant or Animal", description = "Usually from soy (Halal), but can be from animal fat.", commonIn = "Chocolate, baked goods"),
        ECode(code = "E330", name = "Citric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant/Microbial", description = "Natural acid from citrus fruits.", commonIn = "Soft drinks, candy"),
        ECode(code = "E334", name = "Tartaric acid", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Plant", description = "Natural acid.", commonIn = "Wine, sweets"),
        ECode(code = "E406", name = "Agar", status = IngredientStatus.HALAL, category = "Thickeners", source = "Seaweed", description = "Vegetarian gelatin substitute.", commonIn = "Desserts, jellies"),
        ECode(code = "E407", name = "Carrageenan", status = IngredientStatus.HALAL, category = "Thickeners", source = "Seaweed", description = "Thickener and gelling agent.", commonIn = "Dairy products, meats"),
        ECode(code = "E410", name = "Locust bean gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Ice cream"),
        ECode(code = "E412", name = "Guar gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Thickening agent.", commonIn = "Ice cream, sauces"),
        ECode(code = "E415", name = "Xanthan gum", status = IngredientStatus.HALAL, category = "Thickeners", source = "Microbial", description = "Thickening agent.", commonIn = "Salad dressings"),
        ECode(code = "E422", name = "Glycerol", status = IngredientStatus.MUSHBOOH, category = "Sweeteners/Humectants", source = "Plant or Animal", description = "Humectant. Can be from animal fats.", commonIn = "Baked goods, icing"),
        ECode(code = "E440", name = "Pectins", status = IngredientStatus.HALAL, category = "Thickeners", source = "Plant", description = "Gelling agent from fruit.", commonIn = "Jams, jellies"),
        ECode(code = "E471", name = "Mono- and diglycerides of fatty acids", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Often from plant oils, but can be from animal fats.", commonIn = "Bread, ice cream"),
        ECode(code = "E476", name = "Polyglycerol polyricinoleate (PGPR)", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Emulsifier. Usually plant-based but requires verification.", commonIn = "Chocolate"),
        ECode(code = "E481", name = "Sodium stearoyl-2-lactylate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Baked goods"),
        ECode(code = "E491", name = "Sorbitan monostearate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Yeast, baked goods"),
        ECode(code = "E500", name = "Sodium carbonates", status = IngredientStatus.HALAL, category = "Acidity Regulators", source = "Mineral", description = "Baking soda.", commonIn = "Baked goods"),
        ECode(code = "E508", name = "Potassium chloride", status = IngredientStatus.HALAL, category = "Gelling agent", source = "Mineral", description = "Salt substitute.", commonIn = "Low-sodium foods"),
        ECode(code = "E509", name = "Calcium chloride", status = IngredientStatus.HALAL, category = "Firming agent", source = "Mineral", description = "Firming agent.", commonIn = "Canned vegetables"),
        ECode(code = "E542", name = "Bone phosphate", status = IngredientStatus.HARAM, category = "Anti-caking agents", source = "Animal", description = "Derived from animal bones.", commonIn = "Dry powder mixes"),
        ECode(code = "E621", name = "Monosodium glutamate (MSG)", status = IngredientStatus.HALAL, category = "Flavour Enhancers", source = "Plant/Microbial", description = "Flavour enhancer.", commonIn = "Savoury snacks, soups"),
        ECode(code = "E627", name = "Disodium guanylate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Fish", description = "Flavour enhancer.", commonIn = "Snacks, instant noodles"),
        ECode(code = "E631", name = "Disodium inosinate", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant, Animal, or Fish", description = "Often from meat or fish.", commonIn = "Chips, noodles"),
        ECode(code = "E635", name = "Disodium ribonucleotides", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Plant or Animal", description = "Flavour enhancer.", commonIn = "Chips, instant noodles"),
        ECode(code = "E901", name = "Beeswax", status = IngredientStatus.HALAL, category = "Glazing Agents", source = "Insect", description = "Glazing agent from bees.", commonIn = "Confectionery"),
        ECode(code = "E903", name = "Carnauba wax", status = IngredientStatus.HALAL, category = "Glazing Agents", source = "Plant", description = "Glazing agent from palm.", commonIn = "Confectionery"),
        ECode(code = "E904", name = "Shellac", status = IngredientStatus.MUSHBOOH, category = "Glazing Agents", source = "Insect", description = "Glazing agent from lac bug. Acceptability varies by Madhab.", commonIn = "Confectionery, pills"),
        ECode(code = "E954", name = "Saccharin", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Synthetic", description = "Artificial sweetener.", commonIn = "Diet drinks"),
        ECode(code = "E955", name = "Sucralose", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Synthetic", description = "Artificial sweetener.", commonIn = "Diet drinks, baked goods"),
        ECode(code = "E965", name = "Maltitol", status = IngredientStatus.HALAL, category = "Sweeteners", source = "Plant", description = "Sugar alcohol.", commonIn = "Sugar-free sweets"),
        ECode(code = "E1520", name = "Propylene glycol", status = IngredientStatus.HALAL, category = "Solvents", source = "Synthetic", description = "Humectant and solvent.", commonIn = "Flavourings"),
        ECode(code = "E428", name = "Gelatin", status = IngredientStatus.MUSHBOOH, category = "Thickeners", source = "Animal", description = "Derived from animal collagen. Needs halal certification.", commonIn = "Gummy bears, marshmallows"),
        ECode(code = "E441", name = "Gelatin", status = IngredientStatus.MUSHBOOH, category = "Thickeners", source = "Animal", description = "Derived from animal collagen.", commonIn = "Gummy candies, yogurt"),
        ECode(code = "E120", name = "Carmine / Cochineal", status = IngredientStatus.HARAM, category = "Colours", source = "Insect", description = "Red dye extracted from cochineal insects.", commonIn = "Candies, juices"),
        ECode(code = "E472a", name = "Acetic acid esters of mono- and diglycerides", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Fatty acids source must be verified.", commonIn = "Margarine, baked goods"),
        ECode(code = "E472e", name = "DATEM", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Dough conditioner. Source must be verified.", commonIn = "Bread, pastries"),
        ECode(code = "E473", name = "Sucrose esters of fatty acids", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Fatty acids source must be verified.", commonIn = "Ice cream, sauces"),
        ECode(code = "E474", name = "Sucroglycerides", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Fatty acids source must be verified.", commonIn = "Confectionery"),
        ECode(code = "E475", name = "Polyglycerol esters of fatty acids", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Fatty acids source must be verified.", commonIn = "Cakes, cosmetics"),
        ECode(code = "E482", name = "Calcium stearoyl-2-lactylate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Bread, baked goods"),
        ECode(code = "E492", name = "Sorbitan tristearate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Chocolate, margarine"),
        ECode(code = "E493", name = "Sorbitan monolaurate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Cosmetics, food"),
        ECode(code = "E494", name = "Sorbitan monooleate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Yeast, processed foods"),
        ECode(code = "E495", name = "Sorbitan monopalmitate", status = IngredientStatus.MUSHBOOH, category = "Emulsifiers", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Food coatings"),
        ECode(code = "E570", name = "Fatty acids", status = IngredientStatus.MUSHBOOH, category = "Anti-caking agents", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Chewing gum, bakery"),
        ECode(code = "E572", name = "Magnesium stearate", status = IngredientStatus.MUSHBOOH, category = "Anti-caking agents", source = "Plant or Animal", description = "Can be derived from animal fat.", commonIn = "Supplements, candies"),
        ECode(code = "E640", name = "Glycine and its sodium salt", status = IngredientStatus.MUSHBOOH, category = "Flavour Enhancers", source = "Synthetic/Animal", description = "Often synthesized, but can be from animal gelatin.", commonIn = "Sweeteners, bread"),
        ECode(code = "E920", name = "L-cysteine", status = IngredientStatus.MUSHBOOH, category = "Flour treatment agents", source = "Animal/Synthetic", description = "Can be derived from human hair or duck feathers. Synthetic/Microbial is halal.", commonIn = "Bread, pizza dough"),
        ECode(code = "E921", name = "L-cystine", status = IngredientStatus.MUSHBOOH, category = "Flour treatment agents", source = "Animal/Synthetic", description = "Similar to E920. Source matters.", commonIn = "Bakery products"),
        ECode(code = "E1105", name = "Lysozyme", status = IngredientStatus.MUSHBOOH, category = "Preservatives", source = "Animal (Egg)", description = "Derived from egg whites. Usually Halal if eggs are acceptable, but check processing.", commonIn = "Cheese, wine")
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
