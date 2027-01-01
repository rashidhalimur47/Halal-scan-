package com.example

import com.example.data.remote.GeminiClient
import com.example.data.remote.GeminiProductAnalysis
import com.example.data.remote.NetworkClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiClientTest {

    @Test
    fun testGeminiProductAnalysisParsing() {
        val json = """
            {
              "is_food": true,
              "product_name": "Premium Soy Sauce",
              "brand": "Halal Foods Corp",
              "ingredients": "Soybeans, wheat, salt, water, alcohol",
              "additives": "E150",
              "overall_status": "MASHBUH",
              "status_summary": "Contains naturally brewed alcohol under Shafi'i school guidelines."
            }
        """.trimIndent()

        val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertEquals(true, parsed?.isFood)
        assertEquals("Premium Soy Sauce", parsed?.productName)
        assertEquals("Halal Foods Corp", parsed?.brand)
        assertEquals("Soybeans, wheat, salt, water, alcohol", parsed?.ingredients)
        assertEquals("E150", parsed?.additives)
        assertEquals("MASHBUH", parsed?.overallStatus)
        assertEquals("Contains naturally brewed alcohol under Shafi'i school guidelines.", parsed?.statusSummary)
    }

    @Test
    fun testGeminiProductAnalysisUnknownParsing() {
        val json = """
            {
              "is_food": false,
              "product_name": "Unknown",
              "brand": null,
              "ingredients": "",
              "additives": null,
              "overall_status": "UNKNOWN",
              "status_summary": "Label is unclear. Please scan the ingredients list."
            }
        """.trimIndent()

        val adapter = NetworkClient.moshi.adapter(GeminiProductAnalysis::class.java)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertEquals(false, parsed?.isFood)
        assertEquals("UNKNOWN", parsed?.overallStatus)
    }

    @Test
    fun testBuildSystemInstruction_PropagatesFiqhSchoolRules() {
        val hanafi = GeminiClient.buildSystemInstruction("Hanafi")
        assertTrue(hanafi.contains("Hanafi"))
        assertTrue(hanafi.contains("shellfish/crustaceans"))
        assertTrue(hanafi.contains("UNKNOWN"))

        val shafii = GeminiClient.buildSystemInstruction("Shafi'i")
        assertTrue(shafii.contains("Shafi'i"))
        assertTrue(shafii.contains("seafood generally Halal"))
    }

    @Test
    fun testIsTransientServerMessage_DistinguishesRetryableAndNonRetryableErrors() {
        assertTrue(GeminiClient.isTransientServerMessage("503 Service Unavailable"))
        assertTrue(GeminiClient.isTransientServerMessage("429 Too Many Requests"))
        assertTrue(GeminiClient.isTransientServerMessage("Model overloaded due to high demand"))
        assertTrue(GeminiClient.isTransientServerMessage("504 Deadline exceeded"))

        assertFalse(GeminiClient.isTransientServerMessage("400 Bad Request: invalid schema"))
        assertFalse(GeminiClient.isTransientServerMessage("403 App Check token rejected"))
        assertFalse(GeminiClient.isTransientAiFailure(IllegalArgumentException("bad local arg")))
    }

    @Test
    fun testRunWithFallback_FailsOverOnTransientErrorAndDoesNotSwallowNonTransientOrCancellation() = runBlocking {
        // 1. Transient error triggers fallback
        val transientResult = GeminiClient.runWithFallback(
            primaryAttempt = { throw RuntimeException("503 Service Unavailable") },
            fallbackAttempt = { "fallback-ok" },
            isTransient = { err -> GeminiClient.isTransientServerMessage(err.message) }
        )
        assertEquals("fallback-ok", transientResult)

        // 2. Non-transient error does not fail over
        var fallbackCalledOnNonTransient = false
        var nonTransientThrown = false
        try {
            GeminiClient.runWithFallback(
                primaryAttempt = { throw RuntimeException("403 App Check token rejected") },
                fallbackAttempt = {
                    fallbackCalledOnNonTransient = true
                    "should-not-run"
                },
                isTransient = { err -> GeminiClient.isTransientServerMessage(err.message) }
            )
        } catch (_: RuntimeException) {
            nonTransientThrown = true
        }
        assertTrue(nonTransientThrown)
        assertFalse(fallbackCalledOnNonTransient)

        // 3. CancellationException propagates cleanly
        var fallbackCalledOnCancel = false
        var cancelThrown = false
        try {
            GeminiClient.runWithFallback(
                primaryAttempt = {
                    delay(10)
                    throw CancellationException("caller cancelled")
                },
                fallbackAttempt = {
                    fallbackCalledOnCancel = true
                    "should-not-run"
                }
            )
        } catch (_: CancellationException) {
            cancelThrown = true
        }
        assertTrue(cancelThrown)
        assertFalse(fallbackCalledOnCancel)
    }
}
