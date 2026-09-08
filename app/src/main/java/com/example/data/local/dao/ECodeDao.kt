package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ECodeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ECodeDao {
    @Query("SELECT * FROM e_codes ORDER BY code ASC")
    fun getAllECodes(): Flow<List<ECodeEntity>>

    @Query("SELECT * FROM e_codes WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): ECodeEntity?

    @Query("SELECT * FROM e_codes WHERE code LIKE '%' || :query || '%' OR name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY code ASC")
    fun searchECodes(query: String): Flow<List<ECodeEntity>>

    @Query("SELECT * FROM e_codes WHERE status = :status ORDER BY code ASC")
    fun getECodesByStatus(status: String): Flow<List<ECodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(eCodes: List<ECodeEntity>)

    @Query("SELECT COUNT(*) FROM e_codes")
    suspend fun getCount(): Int
}
