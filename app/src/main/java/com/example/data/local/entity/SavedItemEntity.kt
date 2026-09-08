package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.IngredientStatus

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey
    val id: String, // barcode or hash of product name
    val productName: String,
    val brand: String?,
    val barcode: String?,
    val imageUrl: String?,
    val overallStatus: String,
    val statusSummary: String,
    val savedAtTimestamp: Long = System.currentTimeMillis()
)
