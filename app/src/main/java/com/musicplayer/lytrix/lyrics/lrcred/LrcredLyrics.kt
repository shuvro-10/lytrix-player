/*
 * Lytrix Player (2026)
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */
package com.musicplayer.lytrix.lyrics.lrcred

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs

object LrcredLyrics {
    private const val BASE_URL = "https://lrc.red/api/v1"
    private const val USER_AGENT = "LytrixPlayer/1.0"

    private val NON_ALPHANUMERIC_OR_SPACE = Regex("""[^\p{L}\p{N}\s]""")
    private val MULTIPLE_SPACES = Regex("""\s+""")
    private val BRACKETED_FEAT =
        Regex("""[\(\[](?:feat\.?|ft\.?|with|prod\.?|bonus track|remaster(?:ed)?)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE)
    private val TRAILING_FEAT =
        Regex("""\b(?:feat\.?|ft\.?|with)\s+.*$""", RegexOption.IGNORE_CASE)
    private val BRACKETED_MEDIA_TAGS =
        Regex(
            """[\(\[](?:official|music video|video|audio|lyrics?|visualizer|album version|explicit)[^\)\]]*[\)\]]""",
            RegexOption.IGNORE_CASE,
        )
    private val ARTIST_DELIMITER =
        Regex("""[,&/]|(?:\b(?:feat\.?|ft\.?|with|x)\b)""", RegexOption.IGNORE_CASE)
    private val VIDEO_TAG_REMOVAL =
        Regex(
            """\s*[\(\[](?:Official\s*(?:Music\s*)?Video|Music\s*Video|Official\s*Audio|Audio|Lyric\s*Video|Official\s*Lyric\s*Video)[\)\]]""",
            RegexOption.IGNORE_CASE,
        )

    private val json =
        Json {
            isLenient = true
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 15_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 15_000
            }
            expectSuccess = false
        }
    }

    @Serializable
    private data class LrcredSearchResponse(
        val results: List<LrcredResult> = emptyList(),
        val source: String? = null,
        val total: Int? = null,
    )

    @Serializable
    private data class LrcredResult(
        val id: String? = null,
        val isrc: String? = null,
        @SerialName("track_name")
        val trackName: String? = null,
        @SerialName("artist_name")
        val artistName: String? = null,
        @SerialName("album_name")
        val albumName: String? = null,
        val duration: Double? = null,
        val lyricsUrl: String? = null,
        @SerialName("timing_type")
        val timingType: String? = null,
    )

    suspend fun getLyrics(
        title: String,
        artist: String,
        durationSeconds: Int = -1,
        album: String? = null,
    ): Result<String> =
        try {
            val cleanedTitle = title.replace(VIDEO_TAG_REMOVAL, "").trim()
            val ttml =
                fetchFromApi(cleanedTitle, artist.trim(), durationSeconds, album)
                    ?: if (cleanedTitle != title.trim()) {
                        fetchFromApi(title.trim(), artist.trim(), durationSeconds, album)
                    } else {
                        null
                    }
            if (!ttml.isNullOrBlank()) {
                Result.success(ttml)
            } else {
                Result.failure(IllegalStateException("Lyrics unavailable from lrc.red"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private suspend fun getTextWithRetry(
        url: String,
        queryParam: String? = null,
    ): String? {
        for (attempt in 0..1) {
            val response =
                client.get(url) {
                    if (queryParam != null) parameter("q", queryParam)
                    headers.append("User-Agent", USER_AGENT)
                    headers.append("Accept", "application/json, application/ttml+xml, text/plain, */*")
                }
            if (response.status == HttpStatusCode.ServiceUnavailable && attempt == 0) {
                val retryAfterSec = response.headers["Retry-After"]?.trim()?.toLongOrNull()?.coerceIn(1L, 3L) ?: 1L
                delay(retryAfterSec * 1_000L)
                continue
            }
            if (response.status == HttpStatusCode.NotFound || response.status == HttpStatusCode.NoContent) return null
            if (!response.status.isSuccess()) return null
            return response.bodyAsText()
        }
        return null
    }

    private suspend fun fetchFromApi(
        title: String,
        artist: String,
        durationSeconds: Int,
        album: String?,
    ): String? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null

        val body = getTextWithRetry(BASE_URL, queryParam = query) ?: return null
        val data = runCatching { json.decodeFromString<LrcredSearchResponse>(body) }.getOrNull() ?: return null
        if (data.results.isEmpty()) return null

        val match =
            findBestMatch(
                results = data.results,
                title = title,
                artist = artist,
                durationSec = durationSeconds.coerceAtLeast(0).toLong(),
                album = album,
            ) ?: return null

        val lyricsUrl = match.lyricsUrl?.takeIf { it.isNotBlank() } ?: return null
        val fullUrl = if (lyricsUrl.startsWith("/")) "https://lrc.red$lyricsUrl" else lyricsUrl
        val ttmlText = getTextWithRetry(fullUrl)?.trim()
        return ttmlText?.takeIf { it.isNotBlank() && it.contains("<tt", ignoreCase = true) }
    }

    private fun normalize(str: String?): String {
        if (str.isNullOrBlank()) return ""
        return str
            .lowercase()
            .replace(NON_ALPHANUMERIC_OR_SPACE, " ")
            .replace(MULTIPLE_SPACES, " ")
            .trim()
    }

    private fun cleanBaseTitle(str: String?): String {
        if (str.isNullOrBlank()) return ""
        var s = str.lowercase()
        s = s.replace(BRACKETED_FEAT, "")
        s = s.replace(TRAILING_FEAT, "")
        s = s.replace(BRACKETED_MEDIA_TAGS, "")
        return normalize(s)
    }

    private fun extractArtists(str: String?): List<String> {
        if (str.isNullOrBlank()) return emptyList()
        return str
            .split(ARTIST_DELIMITER)
            .map { normalize(it) }
            .filter { it.isNotEmpty() }
    }

    private fun findBestMatch(
        results: List<LrcredResult>,
        title: String,
        artist: String,
        durationSec: Long,
        album: String?,
    ): LrcredResult? {
        val targetBaseTitle = cleanBaseTitle(title)
        val targetArtists = extractArtists(artist)
        val targetAlbum = normalize(album)
        val targetDuration = durationSec.toDouble()

        var bestResult: LrcredResult? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for (candidate in results) {
            if (candidate.lyricsUrl.isNullOrBlank()) continue
            val candBaseTitle = cleanBaseTitle(candidate.trackName)
            val candArtists = extractArtists(candidate.artistName)
            val titleMatch = candBaseTitle == targetBaseTitle ||
                (candBaseTitle.isNotEmpty() && targetBaseTitle.isNotEmpty() &&
                    (candBaseTitle.contains(targetBaseTitle) || targetBaseTitle.contains(candBaseTitle)))
            val artistMatch = targetArtists.isEmpty() || candArtists.any { ca ->
                targetArtists.any { ta -> ca == ta || ca.contains(ta) || ta.contains(ca) }
            }
            if (!titleMatch || !artistMatch) continue

            var score = 0.0
            if (candBaseTitle == targetBaseTitle) score += 50.0 else score += 25.0
            if (candArtists.any { ca -> targetArtists.any { it == ca } }) score += 30.0 else score += 15.0
            if (targetAlbum.isNotEmpty() && normalize(candidate.albumName) == targetAlbum) score += 10.0
            if (targetDuration > 0.0 && candidate.duration != null && candidate.duration > 0.0) {
                val diff = abs(candidate.duration - targetDuration)
                score += when {
                    diff <= 2.0 -> 20.0
                    diff <= 5.0 -> 10.0
                    diff <= 15.0 -> 0.0
                    else -> -25.0
                }
            }
            if (candidate.timingType.equals("word", ignoreCase = true)) score += 5.0

            if (score > bestScore && score >= 45.0) {
                bestScore = score
                bestResult = candidate
            }
        }
        return bestResult
    }
}
