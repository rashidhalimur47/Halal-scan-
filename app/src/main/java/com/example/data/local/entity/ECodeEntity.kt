package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ECode
import com.example.model.IngredientStatus

@Entity(tableName = "e_codes")
data class ECodeEntity(
    @PrimaryKey
    val code: String, // e.g. "E120", "E471"
    val name: String,
    val status: String, // "HALAL", "HARAM", "MASHBUH", "UNKNOWN"
    val category: String,
    val source: String,
    val description: String,
    val commonIn: String
) {
    fun toDomain(): ECode {
        val domainStatus = try {
            IngredientStatus.valueOf(status)
        } catch (_: Exception) {
            IngredientStatus.UNKNOWN
        }
        return ECode(
            code = code,
            name = name,
            status = domainStatus,
            category = category,
            source = source,
            description = description,
            commonIn = commonIn
        )
    }

    companion object {
        fun fromDomain(eCode: ECode): ECodeEntity {
            return ECodeEntity(
                code = eCode.code,
                name = eCode.name,
                status = eCode.status.name,
                category = eCode.category,
                source = eCode.source,
                description = eCode.description,
                commonIn = eCode.commonIn
            )
        }
    }
}
