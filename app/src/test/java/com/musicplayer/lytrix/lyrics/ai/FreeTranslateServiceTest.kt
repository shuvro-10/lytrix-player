package com.musicplayer.lytrix.lyrics.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FreeTranslateServiceTest {

    @Test
    fun normalizesTargetLanguageCodes() {
        assertEquals("bn", FreeTranslateService.normalizeTargetLanguage("bn"))
        assertEquals("en", FreeTranslateService.normalizeTargetLanguage("en-US"))
        assertEquals("zh-CN", FreeTranslateService.normalizeTargetLanguage("zh-hans"))
        assertEquals("zh-TW", FreeTranslateService.normalizeTargetLanguage("zh-Hant"))
        assertEquals("en", FreeTranslateService.normalizeTargetLanguage(""))
    }

    @Test
    fun chunksLinesRespectingMaxChars() {
        val lines = List(10) { "A".repeat(400) }
        val chunks = FreeTranslateService.chunkLinesByLength(lines, maxChars = 1000)
        assertEquals(5, chunks.size)
        assertEquals(10, chunks.sumOf { it.size })
    }

    @Test
    fun parsesGoogleGtxResponseAndAlignsLines() {
        val sampleJson = """
            [
              [
                ["আমি তোমাকে ভালোবাসি\n", "I love you\n", null, null, 1],
                ["সারা রাত ধরে", "All night long", null, null, 1]
              ],
              null,
              "en"
            ]
        """.trimIndent()
        val parsed = FreeTranslateService.parseGoogleGtxResponse(sampleJson, expectedCount = 2)
        assertNotNull(parsed)
        assertEquals(listOf("আমি তোমাকে ভালোবাসি", "সারা রাত ধরে"), parsed)
    }

    @Test
    fun alignsExtraOrMissingLinesSafely() {
        assertEquals(listOf("a", "b c"), FreeTranslateService.alignLineCount(listOf("a", "b", "c"), 2))
        assertEquals(listOf("a", "", ""), FreeTranslateService.alignLineCount(listOf("a"), 3))
        assertNull(FreeTranslateService.parseGoogleGtxResponse("not-json", 2))
    }
}
