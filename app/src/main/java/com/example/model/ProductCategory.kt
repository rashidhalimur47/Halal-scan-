package com.example.model

enum class ProductCategory(
    val title: String,
    val emoji: String,
    val description: String
) {
    FOOD(
        title = "Food & Groceries",
        emoji = "🍏",
        description = "Snacks, beverages, dairy, meat, sauces and packaged ingredients."
    ),
    COSMETICS(
        title = "Cosmetics & Skincare",
        emoji = "💄",
        description = "Skincare, lotions, makeup, lipsticks, soaps, perfumes, and haircare."
    ),
    PHARMACEUTICALS(
        title = "Medicines & Supplements",
        emoji = "💊",
        description = "Vitamins, softgel capsules, cough syrups, tablets, and healthcare supplements."
    )
}
