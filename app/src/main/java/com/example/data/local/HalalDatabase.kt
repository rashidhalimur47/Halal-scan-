package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 2,
    exportSchema = false
)
abstract class HalalDatabase : RoomDatabase() {

    abstract fun eCodeDao(): ECodeDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun savedItemDao(): SavedItemDao
    abstract fun shoppingItemDao(): ShoppingItemDao

    companion object {
        @Volatile
        private var INSTANCE: HalalDatabase? = null

        fun getInstance(context: Context): HalalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HalalDatabase::class.java,
                    "halal_scan_db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Prepopulate default E-Codes on first DB creation
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).eCodeDao()
                                val entities = ECodePrepopulationData.initialECodes.map {
                                    ECodeEntity.fromDomain(it)
                                }
                                dao.insertAll(entities)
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
