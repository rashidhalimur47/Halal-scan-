package com.example.model

data class HalalAuthority(
    val id: String,
    val acronym: String,
    val fullName: String,
    val country: String,
    val region: String,
    val flagEmoji: String,
    val status: String = "Internationally Recognized",
    val description: String,
    val slaughterStandard: String,
    val verificationUrl: String,
    val logoDescription: String
)

data class HalalAlternativeItem(
    val originalIngredient: String,
    val recommendedAlternative: String,
    val category: String,
    val certifiedBrands: List<String>,
    val reasonWhySafe: String
)
