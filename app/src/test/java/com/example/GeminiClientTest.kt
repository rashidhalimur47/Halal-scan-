package com.example

import com.example.data.remote.GeminiProductAnalysis
import com.example.data.remote.NetworkClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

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
}
