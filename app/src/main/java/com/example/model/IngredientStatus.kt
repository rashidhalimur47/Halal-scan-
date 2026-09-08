package com.example.model

enum class IngredientStatus {
    HALAL,
    HARAM,
    MASHBUH,
    UNKNOWN;

    val displayName: String
        get() = when (this) {
            HALAL -> "Halal"
            HARAM -> "Haram"
            MASHBUH -> "Mashbuh (Doubtful)"
            UNKNOWN -> "Unknown Origin"
        }
}
