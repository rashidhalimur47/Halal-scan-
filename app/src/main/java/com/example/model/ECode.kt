package com.example.model

data class ECode(
    val code: String, // e.g. "E120", "E471"
    val name: String, // e.g. "Carmine / Cochineal", "Mono- and diglycerides of fatty acids"
    val status: IngredientStatus,
    val category: String, // e.g. "Colours", "Emulsifiers", "Preservatives"
    val source: String, // e.g. "Crushed insects (cochineal beetles)", "Plant or animal fat"
    val description: String,
    val commonIn: String = "" // e.g. "Candies, yogurts, juices"
)
