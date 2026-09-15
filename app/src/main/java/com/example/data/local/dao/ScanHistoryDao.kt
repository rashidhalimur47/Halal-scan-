package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ScanRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY scanTimestamp DESC")
    fun getAllScanHistory(): Flow<List<ScanRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanRecord(record: ScanRecordEntity): Long

    @Query("SELECT * FROM scan_history WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): ScanRecordEntity?

    @Query("SELECT * FROM scan_history WHERE rawIngredientsText = :rawText LIMIT 1")
    suspend fun getByIngredientsText(rawText: String): ScanRecordEntity?

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteScanRecord(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clearAllHistory()
}
