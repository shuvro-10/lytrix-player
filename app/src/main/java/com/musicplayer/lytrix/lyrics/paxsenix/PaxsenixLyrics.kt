/*
 * Lytrix Player (2026)
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */
package com.musicplayer.lytrix.lyrics.paxsenix

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.lyrics.paxsenix.models.AppleMusicLyricsResponse
import com.musicplayer.lytrix.lyrics.paxsenix.models.PaxsenixStats
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs

object PaxsenixLyrics {
    private const val BASE_URL = "https://api.paxsenix.org/"
    private const val LYRICS_PAXSENIX_APPLE_URL = "https://lyrics.paxsenix.org/apple-music/lyrics"
    private const val APPLE_MUSIC_API_BASE = "https://amp-api.music.apple.com/v1/catalog"
    private const val APPLE_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:95.0) Gecko/20100101 Firefox/95.0"
    private const val STATS_URL = "https://lyrics.paxsenix.org/api/stats"

    @Volatile
    private var apiKey: String = ""

    @Volatile
    private var cachedAppleToken: String? = null
    private val appleTokenMutex = Mutex()

    var userAgent: String = "LytrixPlayer"
        private set

    fun setUserAgent(
        appName: String,
        versionName: String,
    ) {
        userAgent = "$appName/$versionName"
    }

    fun setApiKey(apiKey: String) {
        this.apiKey = apiKey.trim()
    }

    private val json =
        Json {
            isLenient = true
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(json)
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 15_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 15_000
            }

            defaultRequest {
                url(BASE_URL)
                header(HttpHeaders.UserAgent, userAgent)
                header(HttpHeaders.Accept, "application/json, text/plain, */*")
                header(HttpHeaders.AcceptLanguage, "en-US,en;q=0.9")
            }

            expectSuccess = false
        }
    }

    private suspend fun apiGet(
        path: String,
        request: HttpRequestBuilder.() -> Unit = {},
    ): HttpResponse {
        val currentApiKey = apiKey
        check(currentApiKey.isNotEmpty()) { "Paxsenix API key is not configured" }

        return client.get(path) {
            header(HttpHeaders.Authorization, "Bearer $currentApiKey")
            request()
        }
    }

    private suspend fun apiBody(
        path: String,
        request: HttpRequestBuilder.() -> Unit = {},
    ): String {
        val response = apiGet(path, request)
        val body = response.body<String>()
        check(response.status.value in 200..299) {
            "Paxsenix request failed with HTTP ${response.status.value}"
        }
        return body
    }

    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }

    private fun resolveDurationMs(durationSeconds: Int): Long =
        durationSeconds.coerceAtLeast(0) * 1_000L

    private val lyricsContentKeys =
        listOf(
            "lyrics",
            "lrc",
            "content",
            "lines",
            "text",
            "plainLyrics",
            "syncedLyrics",
            "line",
            "lyric",
        )

    private fun cleanJsonLyrics(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val payload = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return trimmed
        return extractLyrics(payload)
    }

    private fun parseLyrics(raw: String): String? {
        val timedLyrics = runCatching { json.decodeFromString<AppleMusicLyricsResponse>(raw) }.getOrNull()
        return timedLyrics
            ?.takeIf { it.content.isNotEmpty() }
            ?.let(::convertAppleMusicToLrc)
            ?.takeIf(String::isNotBlank)
            ?: cleanJsonLyrics(raw)
    }

    private fun extractLyrics(element: JsonElement): String? =
        when (element) {
            JsonNull -> null
            is JsonPrimitive -> {
                if (!element.isString) {
                    null
                } else {
                    val value = element.content.trim()
                    if (value.isEmpty()) {
                        null
                    } else {
                        val nestedPayload = runCatching { json.parseToJsonElement(value) }.getOrNull()
                        if (nestedPayload != null && nestedPayload !is JsonPrimitive) {
                            extractLyrics(nestedPayload)
                        } else {
                            value
                        }
                    }
                }
            }

            is JsonArray ->
                element
                    .mapNotNull(::extractLyrics)
                    .joinToString("\n")
                    .trim()
                    .takeIf(String::isNotEmpty)

            is JsonObject -> {
                if (element.isErrorPayload()) {
                    null
                } else {
                    lyricsContentKeys
                        .asSequence()
                        .mapNotNull { key -> element[key]?.let(::extractLyrics) }
                        .firstOrNull()
                        ?: (element["metadata"] as? JsonObject)?.let { metadata ->
                            lyricsContentKeys
                                .asSequence()
                                .mapNotNull { key -> metadata[key]?.let(::extractLyrics) }
                                .firstOrNull()
                        }
                        ?: element["words"]?.let { words ->
                            when (words) {
                                is JsonArray ->
                                    words
                                        .mapNotNull(::extractLyrics)
                                        .joinToString(" ")
                                        .trim()
                                        .takeIf(String::isNotEmpty)

                                else -> extractLyrics(words)
                            }
                        }
                }
            }
        }

    private fun JsonObject.isErrorPayload(): Boolean {
        if ((this["isError"] as? JsonPrimitive)?.booleanOrNull == true) return true
        if ((this["ok"] as? JsonPrimitive)?.booleanOrNull == false) return true

        return when (val error = this["error"]) {
            null, JsonNull -> false
            is JsonPrimitive -> error.booleanOrNull ?: error.content.trim().isNotEmpty()
            is JsonArray -> error.isNotEmpty()
            is JsonObject -> error.isNotEmpty()
        }
    }

    private suspend fun searchTrackId(
        path: String,
        title: String,
        artist: String,
        durationMs: Long,
    ): String? {
        val raw =
            apiBody(path) {
                parameter("q", "$title $artist")
            }
        val payload = json.parseToJsonElement(raw)
        val candidates = buildList { payload.collectTrackCandidates(this) }
        return candidates
            .map { candidate -> candidate to candidate.score(title, artist, durationMs) }
            .maxByOrNull { (_, score) -> score }
            ?.takeIf { (_, score) -> score >= MINIMUM_MATCH_SCORE }
            ?.first
            ?.id
    }

    private fun JsonElement.collectTrackCandidates(destination: MutableList<TrackCandidate>) {
        when (this) {
            is JsonArray -> forEach { it.collectTrackCandidates(destination) }
            is JsonObject -> {
                toTrackCandidate()?.let(destination::add)
                values.forEach { it.collectTrackCandidates(destination) }
            }

            else -> Unit
        }
    }

    private fun JsonObject.toTrackCandidate(): TrackCandidate? {
        val attributes = this["attributes"] as? JsonObject
        val details = attributes ?: this
        val id = firstString(TRACK_ID_KEYS) ?: details.firstString(TRACK_ID_KEYS) ?: return null
        val title = details.firstString(TRACK_TITLE_KEYS) ?: return null
        val artist = details.firstString(TRACK_ARTIST_KEYS) ?: details.artistNames()
        val duration = details.firstLong(TRACK_DURATION_KEYS).toDurationMs()
        return TrackCandidate(id = id, title = title, artist = artist.orEmpty(), durationMs = duration)
    }

    private fun JsonObject.firstString(keys: List<String>): String? =
        keys
            .asSequence()
            .mapNotNull { key -> (this[key] as? JsonPrimitive)?.contentOrNull }
            .map(String::trim)
            .firstOrNull(String::isNotEmpty)

    private fun JsonObject.firstLong(keys: List<String>): Long? =
        keys
            .asSequence()
            .mapNotNull { key -> (this[key] as? JsonPrimitive)?.longOrNull }
            .firstOrNull()

    private fun JsonObject.artistNames(): String? {
        val artists = this["artists"] ?: this["artist"] ?: return null
        return when (artists) {
            is JsonPrimitive -> artists.contentOrNull
            is JsonObject -> artists.firstString(listOf("name", "artistName", "title"))
            is JsonArray ->
                artists
                    .mapNotNull { artist ->
                        when (artist) {
                            is JsonPrimitive -> artist.contentOrNull
                            is JsonObject -> artist.firstString(listOf("name", "artistName", "title"))
                            else -> null
                        }
                    }.joinToString(", ")
                    .takeIf(String::isNotEmpty)

            else -> null
        }
    }

    private fun Long?.toDurationMs(): Long =
        when {
            this == null || this <= 0L -> 0L
            this < 10_000L -> this * 1_000L
            else -> this
        }

    private fun TrackCandidate.score(
        requestedTitle: String,
        requestedArtist: String,
        requestedDurationMs: Long,
    ): Int {
        var score = 0
        score += textMatchScore(title, requestedTitle, exactScore = 20, partialScore = 10)
        score += textMatchScore(artist, requestedArtist, exactScore = 15, partialScore = 5)
        if (requestedDurationMs > 0L && durationMs > 0L) {
            val difference = abs(durationMs - requestedDurationMs)
            score +=
                when {
                    difference < 3_000L -> 10
                    difference < 10_000L -> 5
                    else -> 0
                }
        }
        return score
    }

    private fun textMatchScore(
        candidate: String,
        requested: String,
        exactScore: Int,
        partialScore: Int,
    ): Int {
        if (candidate.isBlank() || requested.isBlank()) return 0
        return when {
            candidate.equals(requested, ignoreCase = true) -> exactScore
            candidate.contains(requested, ignoreCase = true) ||
                requested.contains(candidate, ignoreCase = true) -> partialScore
            else -> 0
        }
    }

    suspend fun getAppleMusicLyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
    ): Result<String> =
        resultOf {
            val songId =
                searchTrackId(
                    path = "apple-music/search",
                    title = title,
                    artist = artist,
                    durationMs = resolveDurationMs(durationSeconds),
                ) ?: throw IllegalStateException("Apple Music lyrics unavailable")
            val raw =
                apiBody("lyrics/applemusic") {
                    parameter("id", songId)
                }
            parseLyrics(raw)
                ?: throw IllegalStateException("Apple Music lyrics unavailable")
        }

    suspend fun getSpotifyLyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
    ): Result<String> =
        resultOf {
            val trackId =
                searchTrackId(
                    path = "spotify/search",
                    title = title,
                    artist = artist,
                    durationMs = resolveDurationMs(durationSeconds),
                ) ?: throw IllegalStateException("Spotify lyrics unavailable")
            parseLyrics(
                apiBody("lyrics/spotify") {
                    parameter("id", trackId)
                },
            ) ?: throw IllegalStateException("Spotify lyrics unavailable")
        }

    suspend fun getMusixmatchLyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
    ): Result<String> =
        resultOf {
            parseLyrics(
                apiBody("lyrics/musixmatch") {
                    parameter("t", title)
                    parameter("a", artist)
                    parameter("d", durationSeconds.toString())
                },
            ) ?: throw IllegalStateException("Musixmatch lyrics unavailable")
        }

    suspend fun getLyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
        album: String? = null,
    ): Result<String> =
        resultOf {
            if (apiKey.isNotEmpty()) {
                val paid =
                    runCatching {
                        parseLyrics(
                            apiBody("lyrics/lrcget") {
                                parameter("q", "$title $artist")
                            },
                        )
                    }.getOrNull()
                if (!paid.isNullOrBlank()) return@resultOf paid
            }
            getAppleMusicLyricsKeyless(
                title = title,
                artist = artist,
                durationMs = resolveDurationMs(durationSeconds),
                album = album,
            ) ?: throw IllegalStateException("Lyrics unavailable from Paxsenix for $title")
        }

    @Serializable
    private data class AppleSearchResponse(
        val results: AppleSearchResults = AppleSearchResults(),
        val resources: AppleSearchResources? = null,
    )

    @Serializable
    private data class AppleSearchResults(
        val songs: AppleSongsList? = null,
    )

    @Serializable
    private data class AppleSongsList(
        val data: List<AppleSongId> = emptyList(),
    )

    @Serializable
    private data class AppleSongId(
        val id: String,
    )

    @Serializable
    private data class AppleSearchResources(
        val songs: Map<String, AppleSongDetail>? = null,
    )

    @Serializable
    private data class AppleSongDetail(
        val attributes: AppleSongAttributes,
    )

    @Serializable
    private data class AppleSongAttributes(
        val name: String = "",
        val artistName: String = "",
        val albumName: String? = null,
        val durationInMillis: Long? = null,
    )

    @Serializable
    private data class PaxsenixAppleResponse(
        val type: String? = null,
        val content: List<com.musicplayer.lytrix.lyrics.paxsenix.models.AppleMusicLine> = emptyList(),
        val elrc: String? = null,
        val elrcMultiPerson: String? = null,
        val ttmlContent: String? = null,
        val plain: String? = null,
    )

    private suspend fun getAppleToken(): String =
        cachedAppleToken ?: appleTokenMutex.withLock {
            cachedAppleToken?.let { return@withLock it }
            val mainPageResp = client.get("https://beta.music.apple.com")
            check(mainPageResp.status.isSuccess()) { "Failed to load Apple Music page" }
            val mainPage = mainPageResp.bodyAsText()
            val indexJs =
                Regex("""/assets/index~[^/]+\.js""").find(mainPage)?.value
                    ?: error("Could not find Apple Music index JS")
            val jsResp = client.get("https://beta.music.apple.com$indexJs")
            check(jsResp.status.isSuccess()) { "Failed to load Apple Music script" }
            val js = jsResp.bodyAsText()
            val token =
                Regex("""eyJ[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+""").find(js)?.value
                    ?: error("Could not find Apple Music token")
            cachedAppleToken = token
            token
        }

    private suspend fun searchAppleMusicTracks(query: String): List<TrackCandidate> {
        val country = YouTube.locale.gl.lowercase().ifBlank { "us" }
        suspend fun execute(token: String): HttpResponse =
            client.get("$APPLE_MUSIC_API_BASE/$country/search") {
                parameter("term", query)
                parameter("types", "songs")
                parameter("limit", "25")
                parameter("extend", "artistUrl")
                parameter("l", YouTube.locale.hl.ifBlank { "en-US" })
                header(HttpHeaders.Authorization, "Bearer $token")
                header("Origin", "https://music.apple.com")
                header("Referer", "https://music.apple.com/")
                header(HttpHeaders.UserAgent, APPLE_USER_AGENT)
                header(HttpHeaders.Accept, "application/json")
                header("x-apple-renewal", "true")
            }

        var response = execute(getAppleToken())
        if (response.status == HttpStatusCode.Unauthorized) {
            appleTokenMutex.withLock { cachedAppleToken = null }
            response = execute(getAppleToken())
        }
        if (!response.status.isSuccess()) return emptyList()
        val body = runCatching { json.decodeFromString<AppleSearchResponse>(response.bodyAsText()) }.getOrNull() ?: return emptyList()
        val songs = body.results.songs?.data.orEmpty()
        return songs.mapNotNull { item ->
            val attr = body.resources?.songs?.get(item.id)?.attributes ?: return@mapNotNull null
            TrackCandidate(
                id = item.id,
                title = attr.name,
                artist = attr.artistName,
                durationMs = attr.durationInMillis ?: 0L,
            )
        }
    }

    private suspend fun fetchKeylessPaxsenixLyrics(appleTrackId: String): String? {
        for (attempt in 0..1) {
            val response =
                client.get(LYRICS_PAXSENIX_APPLE_URL) {
                    parameter("id", appleTrackId)
                    header(HttpHeaders.UserAgent, userAgent)
                }
            if (response.status == HttpStatusCode.ServiceUnavailable && attempt == 0) {
                delay(1_000L)
                continue
            }
            if (!response.status.isSuccess()) return null
            val raw = response.bodyAsText()
            val parsed = runCatching { json.decodeFromString<PaxsenixAppleResponse>(raw) }.getOrNull()
            if (parsed != null) {
                parsed.ttmlContent?.takeIf { it.isNotBlank() && it.contains("<tt", ignoreCase = true) }?.let { return it }
                parsed.elrcMultiPerson?.takeIf { it.isNotBlank() }?.let { return it }
                parsed.elrc?.takeIf { it.isNotBlank() }?.let { return it }
                if (parsed.content.isNotEmpty()) {
                    val lrc =
                        parsed.content.joinToString("\n") { line ->
                            val minutes = line.timestamp / 1_000 / 60
                            val seconds = (line.timestamp / 1_000) % 60
                            val hundredths = (line.timestamp % 1_000) / 10
                            val time = String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, hundredths)
                            val text = line.text.joinToString("") { it.text }.trim()
                            "$time$text"
                        }.trim()
                    if (lrc.isNotBlank()) return lrc
                }
                parsed.plain?.takeIf { it.isNotBlank() }?.let { return it }
            }
            return parseLyrics(raw)
        }
        return null
    }

    private suspend fun getAppleMusicLyricsKeyless(
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
    ): String? {
        val cleanTitle = title.replace(Regex("""\s*[\(\[](?:official|video|audio|lyrics|visualizer).*?[\)\]]""", RegexOption.IGNORE_CASE), "").trim()
        val queries =
            listOfNotNull(
                "$cleanTitle $artist".trim().takeIf { it.isNotBlank() },
                cleanTitle.takeIf { it.isNotBlank() },
                album?.takeIf { it.isNotBlank() }?.let { "$cleanTitle $artist $it".trim() },
            ).distinct()

        val candidatesById = LinkedHashMap<String, Pair<TrackCandidate, Int>>()
        for (q in queries) {
            searchAppleMusicTracks(q).forEach { cand ->
                val score = cand.score(cleanTitle, artist, durationMs)
                if (score >= MINIMUM_MATCH_SCORE) {
                    val prev = candidatesById[cand.id]
                    if (prev == null || score > prev.second) {
                        candidatesById[cand.id] = cand to score
                    }
                }
            }
            if (candidatesById.values.any { it.second >= 35 }) break
        }
        val ranked = candidatesById.values.sortedByDescending { it.second }.take(5)
        for ((candidate, _) in ranked) {
            fetchKeylessPaxsenixLyrics(candidate.id)?.let { return it }
        }
        return null
    }

    private fun convertAppleMusicToLrc(response: AppleMusicLyricsResponse): String =
        response.content.joinToString("\n") { line ->
            val minutes = line.timestamp / 1_000 / 60
            val seconds = (line.timestamp / 1_000) % 60
            val hundredths = (line.timestamp % 1_000) / 10
            val time = String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, hundredths)
            val text = line.text.joinToString(" ") { it.text.trim() }
            "$time$text"
        }

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        callback: (String) -> Unit,
    ) {
        getLyrics(title, artist, duration).onSuccess(callback)
    }

    suspend fun getStats(): Result<PaxsenixStats> =
        resultOf {
            val response = client.get(STATS_URL)
            check(response.status.value in 200..299) {
                "Paxsenix stats request failed with HTTP ${response.status.value}"
            }
            response.body<PaxsenixStats>()
        }

    private data class TrackCandidate(
        val id: String,
        val title: String,
        val artist: String,
        val durationMs: Long,
    )

    private const val MINIMUM_MATCH_SCORE = 10
    private val TRACK_ID_KEYS = listOf("id", "trackId", "track_id", "realId")
    private val TRACK_TITLE_KEYS = listOf("name", "title", "trackName", "track_name")
    private val TRACK_ARTIST_KEYS = listOf("artistName", "artist_name")
    private val TRACK_DURATION_KEYS = listOf("durationInMillis", "durationMs", "duration_ms", "duration")
}
