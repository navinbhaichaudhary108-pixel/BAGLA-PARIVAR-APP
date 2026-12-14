package com.example

import com.example.ai.GeminiDirectClient
import com.example.domain.ParivarMusicMood
import com.example.domain.ParivarMusicStudioEngine
import com.example.viewmodel.SarthiAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavinAiEnhancementsTest {

    @Test
    fun buildChatRequestBody_includesGoogleSearchToolWhenEnabled() {
        val body = GeminiDirectClient.buildChatRequestBody(
            systemInstruction = "Be helpful",
            history = emptyList(),
            userPrompt = "ગુજરાતની સરકારી યોજનાઓ જણાવો",
            enableGoogleSearch = true
        )
        val tools = body.optJSONArray("tools")
        assertNotNull("tools array must be present when enableGoogleSearch=true", tools)
        assertEquals(1, tools!!.length())
        assertTrue(tools.getJSONObject(0).has("googleSearch"))
    }

    @Test
    fun buildChatRequestBody_omitsToolsWhenSearchDisabled() {
        val body = GeminiDirectClient.buildChatRequestBody(
            systemInstruction = "Be helpful",
            history = emptyList(),
            userPrompt = "બગલા પરિવારના સભ્યો",
            enableGoogleSearch = false
        )
        assertFalse("tools must be omitted when enableGoogleSearch=false", body.has("tools"))
    }

    @Test
    fun extractGroundingMetadata_parsesSafeWebSourcesAndRejectsUnsafeSchemes() {
        val sampleChunk = """
            {
              "candidates": [
                {
                  "groundingMetadata": {
                    "webSearchQueries": ["Gujarat PMJAY scheme 2026"],
                    "groundingChunks": [
                      {"web": {"uri": "https://digitalgujarat.gov.in/schemes", "title": "Digital Gujarat"}},
                      {"web": {"uri": "javascript:alert(1)", "title": "Bad Link"}},
                      {"web": {"uri": "https://pmjay.gov.in/about", "title": "PM-JAY Official"}}
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val (sources, queries) = GeminiDirectClient.extractGroundingMetadataFromChunk(sampleChunk)
        assertEquals(2, sources.size)
        assertEquals("Digital Gujarat", sources[0].title)
        assertEquals("https://digitalgujarat.gov.in/schemes", sources[0].uri)
        assertEquals("PM-JAY Official", sources[1].title)
        assertEquals(listOf("Gujarat PMJAY scheme 2026"), queries)
    }

    @Test
    fun shouldEnableGoogleSearch_detectsLiveQueriesAndSkipsPureFamilyQueries() {
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("ગુજરાતની સરકારી યોજનાઓ કઈ છે?"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("આજનું હવામાન કેવું છે?"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("GPSC exam date 2026"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("PM Kisan yojana status"))

        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("બગલા પરિવારના સભ્ય બતાવો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("વંશવૃક્ષ બતાવો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("જન્મદિવસ શુભેચ્છા લખો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("સરકારી યોજના", hasAttachment = true))
    }

    @Test
    fun musicStudioEngine_synthesizesValidNonSilentWavForAllMoods() {
        ParivarMusicMood.entries.forEach { mood ->
            val plan = ParivarMusicStudioEngine.buildHeritagePlan(mood, "શુભ પ્રસંગ")
            val pcm = ParivarMusicStudioEngine.synthesizePcmSamples(
                plan = plan,
                mood = mood,
                durationSeconds = 6,
                sampleRate = ParivarMusicStudioEngine.SAMPLE_RATE
            )
            assertEquals(6 * ParivarMusicStudioEngine.SAMPLE_RATE, pcm.size)
            assertTrue("PCM audio must not be silent for $mood", pcm.any { kotlin.math.abs(it.toInt()) > 2000 })

            val wav = ParivarMusicStudioEngine.encodePcm16MonoWav(pcm, ParivarMusicStudioEngine.SAMPLE_RATE)
            assertEquals(44 + pcm.size * 2, wav.size)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
            assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

            val bars = ParivarMusicStudioEngine.computeWaveformBars(pcm, barCount = 36)
            assertEquals(36, bars.size)
            assertTrue(bars.all { it in 0.18f..1.0f })
        }
    }

    @Test
    fun musicStudioEngine_parsesValidGeminiCompositionJson() {
        val raw = """
            ```json
            {"titleGu":"શુભ લગ્ન શરણાઈ","titleEn":"Wedding Shehnai","bpm":100,"timbre":"shehnai","notes":[[0,1.0],[2,0.5],[4,1.0],[7,1.5],[9,1.0],[12,1.0],[9,1.0],[7,1.0],[4,1.0],[0,2.0]]}
            ```
        """.trimIndent()
        val plan = ParivarMusicStudioEngine.parseAiCompositionJson(raw, ParivarMusicMood.LAGNA_SHARNAI)
        assertNotNull(plan)
        assertEquals("શુભ લગ્ન શરણાઈ", plan!!.titleGu)
        assertEquals(100, plan.bpm)
        assertEquals("shehnai", plan.timbre)
        assertEquals(10, plan.notes.size)
    }
}
