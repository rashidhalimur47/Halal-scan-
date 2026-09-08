package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val category: String = "Pantry", // Pantry, Dairy, Meat & Poultry, Snacks, Cosmetics, Medicine, General
    val status: String = "HALAL", // HALAL, MASHBUH, HARAM, UNKNOWN
    val isChecked: Boolean = false,
    val notes: String? = null,
    val quantity: Int = 1,
    val addedAt: Long = System.currentTimeMillis()
)
