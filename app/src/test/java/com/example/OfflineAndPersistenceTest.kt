package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HalalDatabase
import com.example.data.local.ProfilePreferencesRepository
import com.example.data.local.entity.ScanRecordEntity
import com.example.data.repository.HalalRepository
import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.model.UserProfile
import com.example.ui.viewmodel.ProfileViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineAndPersistenceTest {

    @Test
    fun `room migration 2 to 3 preserves legacy rows and stores full v3 scan details`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        // Create schema v2 manually using SQLite helper
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `e_codes` (
                            `code` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `category` TEXT NOT NULL,
                            `source` TEXT NOT NULL,
                            `description` TEXT NOT NULL,
                            `commonIn` TEXT NOT NULL,
                            PRIMARY KEY(`code`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `scan_history` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `barcode` TEXT,
                            `productName` TEXT NOT NULL,
                            `brand` TEXT,
                            `imageUrl` TEXT,
                            `rawIngredientsText` TEXT NOT NULL,
                            `overallStatus` TEXT NOT NULL,
                            `statusSummary` TEXT NOT NULL,
                            `detectedHaramJson` TEXT NOT NULL,
                            `detectedMashbuhJson` TEXT NOT NULL,
                            `allergenAlertsJson` TEXT NOT NULL,
                            `scanTimestamp` INTEGER NOT NULL,
                            `scanMode` TEXT NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `saved_items` (
                            `id` TEXT NOT NULL,
                            `productName` TEXT NOT NULL,
                            `brand` TEXT,
                            `barcode` TEXT,
                            `imageUrl` TEXT,
                            `overallStatus` TEXT NOT NULL,
                            `statusSummary` TEXT NOT NULL,
                            `savedAtTimestamp` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `shopping_items` (
                            `id` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `brand` TEXT,
                            `barcode` TEXT,
                            `category` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `isChecked` INTEGER NOT NULL,
                            `notes` TEXT,
                            `quantity` INTEGER NOT NULL,
                            `addedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO scan_history (
                            barcode, productName, brand, imageUrl, rawIngredientsText,
                            overallStatus, statusSummary, detectedHaramJson, detectedMashbuhJson,
                            allergenAlertsJson, scanTimestamp, scanMode
                        ) VALUES (
                            '111222333444', 'Legacy Biscuit', 'LegacyBrand', NULL, 'Wheat flour, milk, E471',
                            'MASHBUH', 'Contains E471', '', 'E471', 'Dairy / Milk / Lactose||Gluten / Wheat', 1700000000000, 'BARCODE'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, HalalDatabase::class.java, dbName)
            .addMigrations(HalalDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val legacyRecord = migratedDb.scanHistoryDao().getByBarcode("111222333444")
            assertEquals("Legacy Biscuit", legacyRecord?.productName)
            val legacyDomain = legacyRecord?.toDomain()
            assertEquals(IngredientStatus.MASHBUH, legacyDomain?.overallStatus)
            assertEquals(listOf("Dairy / Milk / Lactose", "Gluten / Wheat"), legacyDomain?.allergenAlerts)
            assertEquals(1, legacyDomain?.mashbuhCount)

            val v3Sample = ProductAnalysisResult(
                barcode = "999888777666",
                productName = "V3 Certified Yogurt",
                brand = "Al-Noor",
                rawIngredientsText = "Milk, Live Cultures, E471",
                overallStatus = IngredientStatus.HALAL,
                statusSummary = "Certified Halal",
                detectedIngredients = listOf(
                    DetectedIngredient("Milk", IngredientStatus.HALAL, "Pure dairy"),
                    DetectedIngredient("E471 - Mono- and Diglycerides", IngredientStatus.HALAL, "Certified plant source", isECode = true)
                ),
                detectedECodes = listOf(
                    ECode("E471", "Mono- and Diglycerides", IngredientStatus.HALAL, "Emulsifiers", "Plant", "Certified")
                ),
                allergenAlerts = listOf("Dairy / Milk / Lactose"),
                lifestyleAlerts = listOf("Contains non-vegan ingredient: milk"),
                certifierBadge = "JAKIM",
                islamicScholarlyNote = "Halal certified",
                category = ProductCategory.FOOD
            )
            migratedDb.scanHistoryDao().insertScanRecord(ScanRecordEntity.fromDomain(v3Sample))
            val reloaded = migratedDb.scanHistoryDao().getByBarcode("999888777666")
            assertTrue(reloaded?.isCertifiedHalal == true)
            val domainReloaded = reloaded?.toDomain()
            assertEquals("JAKIM", domainReloaded?.certifierBadge)
            assertEquals(2, domainReloaded?.detectedIngredients?.size)
            assertEquals(1, domainReloaded?.detectedECodes?.size)
            assertEquals(listOf("Contains non-vegan ingredient: milk"), domainReloaded?.lifestyleAlerts)
        } finally {
            migratedDb.close()
            File(dbFile.path).delete()
        }
    }

    @Test
    fun `offline repository evaluates verified products and cached certified records with live user profile`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HalalDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = HalalRepository(
                context = context,
                database = db,
                isOnlineOverride = { false } // Force strict offline mode
            )

            // 1. Offline verified product (Nutella) succeeds offline AND flags Tree Nuts / Dairy for user
            val nutellaResult = repo.fetchAndAnalyzeBarcode(
                barcode = "3017620422003",
                userProfile = UserProfile(avoidTreeNuts = true, avoidDairy = true, isVegan = true)
            )
            assertTrue(nutellaResult.isSuccess)
            val nutella = nutellaResult.getOrThrow()
            assertEquals(IngredientStatus.HALAL, nutella.overallStatus)
            assertTrue(nutella.allergenAlerts.contains("Tree Nuts"))
            assertTrue(nutella.allergenAlerts.contains("Dairy / Milk / Lactose"))
            assertTrue(nutella.lifestyleAlerts.isNotEmpty())

            // 2. Cached Halal-certified record with E471 + Milk preserves certification offline and applies new allergies
            val cachedCertified = ProductAnalysisResult(
                barcode = "5550001112223",
                productName = "Certified Wafer",
                brand = "Al-Barakah",
                rawIngredientsText = "Wheat flour, milk powder, emulsifier E471",
                overallStatus = IngredientStatus.HALAL,
                statusSummary = "Certified Halal",
                certifierBadge = "IFANCA",
                scanTimestamp = System.currentTimeMillis()
            )
            repo.saveScanHistory(cachedCertified)

            val cachedOffline = repo.fetchAndAnalyzeBarcode(
                barcode = "5550001112223",
                userProfile = UserProfile(avoidDairy = true, strictMashbuhAsHaram = true)
            )
            assertTrue(cachedOffline.isSuccess)
            val cachedDomain = cachedOffline.getOrThrow()
            assertEquals(IngredientStatus.HALAL, cachedDomain.overallStatus)
            assertEquals("IFANCA", cachedDomain.certifierBadge)
            assertTrue(cachedDomain.allergenAlerts.contains("Dairy / Milk / Lactose"))

            // 3. Unknown barcode fails cleanly offline without crashing
            val unknownOffline = repo.fetchAndAnalyzeBarcode(
                barcode = "9999999999999",
                userProfile = UserProfile()
            )
            assertFalse(unknownOffline.isSuccess)
        } finally {
            db.close()
        }
    }

    @Test
    fun `profile preferences repository persists dietary and fiqh settings across reads`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = ProfilePreferencesRepository(context)
        prefsRepo.resetToDefaults()

        val vm = ProfileViewModel(prefsRepo)
        vm.toggleTreeNuts(true)
        vm.toggleStrictMashbuh(true)
        vm.changeFiqhSchool("Shafi'i")
        vm.toggleOfflinePriority(true)

        // Wait until DataStore and Main looper flush all queued writes
        var persisted = prefsRepo.userProfileFlow.first()
        var attempts = 0
        while ((!persisted.avoidTreeNuts || !persisted.strictMashbuhAsHaram || !persisted.offlinePriority || persisted.fiqhSchool != "Shafi'i") && attempts < 40) {
            shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(50)
            persisted = prefsRepo.userProfileFlow.first()
            attempts++
        }

        assertTrue(persisted.avoidTreeNuts)
        assertTrue(persisted.strictMashbuhAsHaram)
        assertTrue(persisted.offlinePriority)
        assertEquals("Shafi'i", persisted.fiqhSchool)
    }
}
