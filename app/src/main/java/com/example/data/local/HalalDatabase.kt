package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ECodeDao
import com.example.data.local.dao.SavedItemDao
import com.example.data.local.dao.ScanHistoryDao
import com.example.data.local.dao.ShoppingItemDao
import com.example.data.local.entity.ECodeEntity
import com.example.data.local.entity.SavedItemEntity
import com.example.data.local.entity.ScanRecordEntity
import com.example.data.local.entity.ShoppingItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ECodeEntity::class,
        ScanRecordEntity::class,
        SavedItemEntity::class,
        ShoppingItemEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class HalalDatabase : RoomDatabase() {

    abstract fun eCodeDao(): ECodeDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun savedItemDao(): SavedItemDao
    abstract fun shoppingItemDao(): ShoppingItemDao

    companion object {
        @Volatile
        private var INSTANCE: HalalDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scan_history ADD COLUMN isCertifiedHalal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN certifierBadge TEXT")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN detectedIngredientsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN detectedECodesJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN lifestyleAlertsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN islamicScholarlyNote TEXT")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN category TEXT NOT NULL DEFAULT 'FOOD'")
                db.execSQL("ALTER TABLE scan_history ADD COLUMN categoryAdvisory TEXT")
            }
        }

        fun getInstance(context: Context): HalalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HalalDatabase::class.java,
                    "halal_scan_db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val entities = ECodePrepopulationData.initialECodes.map {
                                        ECodeEntity.fromDomain(it)
                                    }
                                    getInstance(context).eCodeDao().insertAll(entities)
                                } catch (e: Exception) {
                                    android.util.Log.e("HalalDatabase", "Failed to prepopulate E-Codes: ${e.message}")
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
