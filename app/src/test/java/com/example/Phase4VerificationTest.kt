package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HalalDatabase
import com.example.data.remote.NetworkClient
import com.example.data.repository.BillingRepository
import com.example.data.repository.HalalRepository
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.ui.screens.result.ResultDetailScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ScanViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4VerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val createdRepos = mutableListOf<BillingRepository>()
    private val createdDbs = mutableListOf<HalalDatabase>()

    @After
    fun tearDown() {
        createdRepos.forEach { it.destroy() }
        createdRepos.clear()
        createdDbs.forEach { it.close() }
        createdDbs.clear()
    }

    @Test
    fun `daily scan quota prevents same-boot clock rollback reset and resets on genuine next day`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("halal_scan_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val day1Wall = 1_700_000_000_000L
        val oneDayMs = 86_400_000L
        var currentWall = day1Wall
        var currentElapsed = 100_000L
        val repo = BillingRepository(context) { currentWall to currentElapsed }.also { createdRepos.add(it) }

        // Initialize baseline on Day 1
        assertEquals(BillingRepository.MAX_FREE_SCANS, repo.getRemainingScans())
        repeat(BillingRepository.MAX_FREE_SCANS) {
            repo.recordScan()
        }
        assertEquals(0, repo.getRemainingScans())
        assertFalse(repo.canUserScan())

        // Roll system clock backwards 1 day on the same boot
        currentWall = day1Wall - oneDayMs
        currentElapsed = 120_000L
        assertEquals(0, repo.getRemainingScans())
        assertFalse(repo.canUserScan())

        // Advance forward to genuine Day 2
        currentWall = day1Wall + oneDayMs
        currentElapsed = 240_000L
        assertEquals(BillingRepository.MAX_FREE_SCANS, repo.getRemainingScans())
        assertTrue(repo.canUserScan())
    }

    @Test
    fun `clock rollback helper flags backward shifts on same boot and large cross-reboot rollbacks`() {
        assertTrue(
            BillingRepository.isClockRollbackDetected(
                nowWallMs = 1_000_000L,
                nowElapsedMs = 50_000L,
                lastResetWallMs = 1_100_000L,
                lastResetElapsedMs = 40_000L
            )
        )
        assertFalse(
            BillingRepository.isClockRollbackDetected(
                nowWallMs = 1_200_000L,
                nowElapsedMs = 50_000L,
                lastResetWallMs = 1_100_000L,
                lastResetElapsedMs = 40_000L
            )
        )
        // Cross-reboot 1 day rollback should also be caught
        assertTrue(
            BillingRepository.isClockRollbackDetected(
                nowWallMs = 1_000_000L,
                nowElapsedMs = 10_000L,
                lastResetWallMs = 90_000_000L,
                lastResetElapsedMs = 500_000L
            )
        )
    }

    @Test
    fun `result detail screen shows truthful provenance card and no fabricated community counts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HalalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
            .also { createdDbs.add(it) }
        val halalRepository = HalalRepository(context, db)
        val billingRepository = BillingRepository(context).also { createdRepos.add(it) }
        val scanViewModel = ScanViewModel(halalRepository, billingRepository)

        val sampleResult = ProductAnalysisResult(
            barcode = "5449000000996",
            productName = "Sparkling Water",
            brand = "Pure Spring",
            rawIngredientsText = "Carbonated water, natural lemon extract",
            overallStatus = IngredientStatus.HALAL,
            statusSummary = "Verified Halal plant and mineral ingredients.",
            category = ProductCategory.FOOD,
            scanMode = "BARCODE",
            certifierBadge = "Open Food Facts"
        )

        composeRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                ResultDetailScreen(
                    result = sampleResult,
                    viewModel = scanViewModel,
                    onBackToScan = {}
                )
            }
        }

        composeRule.onNodeWithTag("analysis_provenance_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Certifier / Database: Open Food Facts").assertIsDisplayed()
        composeRule.onNodeWithText("Verified by 1,420 community members", substring = true).assertDoesNotExist()
    }

    @Test
    fun `support email is centralized in strings xml and legacy unused apis are removed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("rashidhalimur47@gmail.com", context.getString(R.string.support_email))

        val networkFields = NetworkClient::class.java.declaredFields.map { it.name }
        assertFalse(networkFields.any { it.contains("nutritionix", ignoreCase = true) })
        assertFalse(networkFields.any { it.contains("upcItemDb", ignoreCase = true) })
    }
}
