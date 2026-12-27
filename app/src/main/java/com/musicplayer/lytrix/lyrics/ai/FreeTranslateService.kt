package com.musicplayer.lytrix.lyrics.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Keyless free lyrics translation service.
 * Primary: public Google Translate web endpoint (client=gtx, batched by character limit).
 * Fallback: public MyMemory API if Google rate-limits or rejects a request.
 * Always preserves exact input line count and blank lines so synced timestamps never drift.
 */
object FreeTranslateService {
    const val PROVIDER_NAME = "Free (No Key)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun translate(
        lines: List<String>,
        targetLanguage: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) {
            return@withContext Result.failure(Exception("Input lyrics are empty"))
        }
        val normalizedLang = normalizeTargetLanguage(targetLanguage)
        val nonBlankIndices = lines.mapIndexedNotNull { idx, line -> if (line.isNotBlank()) idx else null }
        if (nonBlankIndices.isEmpty()) {
            return@withContext Result.success(lines.map { "" })
        }

        val nonBlankLines = nonBlankIndices.map { lines[it] }
        val chunks = chunkLinesByLength(nonBlankLines, maxChars = 1400)
        val translatedNonBlank = ArrayList<String>(nonBlankLines.size)

        for ((chunkIdx, chunk) in chunks.withIndex()) {
            if (chunkIdx > 0) delay(150L)
            val batchText = chunk.joinToString("\n")
            val primary = translateWithGoogle(batchText, normalizedLang, expectedCount = chunk.size)
            val resolved = primary.getOrElse {
                translateWithMyMemory(chunk, normalizedLang).getOrElse { fallbackErr ->
                    return@withContext Result.failure(fallbackErr)
                }
            }
            translatedNonBlank.addAll(resolved)
        }

        val output = MutableList(lines.size) { "" }
        nonBlankIndices.forEachIndexed { pos, originalIdx ->
            output[originalIdx] = translatedNonBlank.getOrElse(pos) { lines[originalIdx] }
        }
        Result.success(output)
    }

    internal fun normalizeTargetLanguage(raw: String): String {
        val clean = raw.trim().lowercase()
        return when (clean) {
            "zh-cn", "zh-hans" -> "zh-CN"
            "zh-tw", "zh-hant" -> "zh-TW"
            "pt-br" -> "pt"
            "" -> "en"
            else -> clean.substringBefore('-')
        }
    }

    internal fun chunkLinesByLength(lines: List<String>, maxChars: Int): List<List<String>> {
        val chunks = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        var currentLen = 0
        for (line in lines) {
            val addLen = line.length + 1
            if (current.isNotEmpty() && currentLen + addLen > maxChars) {
                chunks.add(current)
                current = mutableListOf()
                currentLen = 0
            }
            current.add(line)
            currentLen += addLen
        }
        if (current.isNotEmpty()) chunks.add(current)
        return chunks
    }

    internal fun parseGoogleGtxResponse(body: String, expectedCount: Int): List<String>? = runCatching {
        val root = JSONArray(body)
        val sentences = root.optJSONArray(0) ?: return@runCatching null
        val joined = buildString {
            for (i in 0 until sentences.length()) {
                val seg = sentences.optJSONArray(i) ?: continue
                append(seg.optString(0, ""))
            }
        }
        if (joined.isBlank()) return@runCatching null
        alignLineCount(joined.lines(), expectedCount)
    }.getOrNull()

    internal fun alignLineCount(rawLines: List<String>, expectedCount: Int): List<String> {
        if (expectedCount <= 0) return emptyList()
        if (rawLines.size == expectedCount) return rawLines.map { it.trim() }
        if (rawLines.size > expectedCount) {
            val trimmed = rawLines.take(expectedCount - 1).map { it.trim() }.toMutableList()
            trimmed.add(rawLines.drop(expectedCount - 1).joinToString(" ") { it.trim() }.trim())
            return trimmed
        }
        return rawLines.map { it.trim() } + List(expectedCount - rawLines.size) { "" }
    }

    private fun translateWithGoogle(
        text: String,
        targetLang: String,
        expectedCount: Int,
    ): Result<List<String>> = runCatching {
        val encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8.name())
        val encodedLang = URLEncoder.encode(targetLang, StandardCharsets.UTF_8.name())
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$encodedLang&dt=t&q=$encodedText"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Free translation HTTP ${response.code}")
            }
            val body = response.body.string()
            parseGoogleGtxResponse(body, expectedCount)
                ?: throw Exception("Could not parse free translation response")
        }
    }

    private fun translateWithMyMemory(
        chunk: List<String>,
        targetLang: String,
    ): Result<List<String>> = runCatching {
        val joined = chunk.joinToString("\n")
        val encodedText = URLEncoder.encode(joined, StandardCharsets.UTF_8.name())
        val pair = URLEncoder.encode("autodetect|$targetLang", StandardCharsets.UTF_8.name())
        val url = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=$pair"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "LytrixPlayer/1.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Fallback translation HTTP ${response.code}")
            }
            val body = response.body.string()
            val translatedText = JSONObject(body)
                .optJSONObject("responseData")
                ?.optString("translatedText")
                ?.trim()
                .orEmpty()
            if (translatedText.isBlank()) {
                throw Exception("Fallback translation returned empty text")
            }
            alignLineCount(translatedText.lines(), chunk.size)
        }
    }
}
