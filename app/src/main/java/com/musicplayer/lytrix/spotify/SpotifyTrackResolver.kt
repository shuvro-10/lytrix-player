package com.musicplayer.lytrix.spotify

import android.content.Context
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.spotify.match.CandidateKind
import com.musicplayer.lytrix.spotify.match.MatchCandidate
import com.musicplayer.lytrix.spotify.match.MatchQuery
import com.musicplayer.lytrix.spotify.match.SearchScope
import com.musicplayer.lytrix.spotify.match.TrackMatcher
import com.musicplayer.lytrix.spotify.match.buildSearchPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

data class SpotifyYoutubeCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int?,
    val thumbnailUrl: String,
)

data class SpotifyTrackMatchMeta(
    val albumName: String? = null,
    val durationMs: Long? = null,
    val explicit: Boolean? = null,
)

/**
 * Resolves Spotify track metadata (Title, Artist, Album, Duration, Explicit) to a playable
 * YouTube Video ID using Meld's exact TrackMatcher + SearchPlan, Semaphore(3) concurrency cap,
 * in-flight deduplication, 7-day NoMatch TTL, and manual override preservation.
 */
object SpotifyTrackResolver {
    private val memoryCache = ConcurrentHashMap<String, String>()
    private val metadataCache = ConcurrentHashMap<String, SpotifyTrackMatchMeta>()
    private val inFlightResolves = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val searchSemaphore = Semaphore(3)
    private val _matchStateVersion = MutableStateFlow(0)
    val matchStateVersion: StateFlow<Int> = _matchStateVersion.asStateFlow()
    private const val PREFS_NAME = "spotify_yt_matches"
    private const val MANUAL_PREFIX = "manual_"
    private const val MISSING_PREFIX = "missing_"
    private const val MISSING_TS_PREFIX = "missing_ts_"
    private const val VERSION_PREFIX = "ver_"
    internal const val MATCHER_VERSION = 5
    private const val NO_MATCH_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private const val RETRY_DELAY_MS = 1000L

    fun cacheTrackMetadata(
        spotifyTrackId: String,
        albumName: String? = null,
        durationMs: Long? = null,
        explicit: Boolean? = null,
    ) {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        if (cleanId.isBlank()) return
        val existing = metadataCache[cleanId]
        metadataCache[cleanId] = SpotifyTrackMatchMeta(
            albumName = albumName?.takeIf { it.isNotBlank() } ?: existing?.albumName,
            durationMs = durationMs?.takeIf { it > 0L } ?: existing?.durationMs,
            explicit = explicit ?: existing?.explicit,
        )
    }
    private val YT_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val YT_URL_PATTERNS = listOf(
        Regex("[?&]v=([A-Za-z0-9_-]{11})"),
        Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/shorts/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/embed/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/live/([A-Za-z0-9_-]{11})"),
    )

    fun normalizeSpotifyId(spotifyTrackId: String): String =
        spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()

    /** Extracts a YouTube 11-character video ID from a URL or raw ID. */
    fun extractYouTubeVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null
        if (YT_ID_REGEX.matches(trimmed)) return trimmed
        for (pattern in YT_URL_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun isManuallyOverridden(context: Context, spotifyTrackId: String): Boolean {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        if (cleanId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getString("$MANUAL_PREFIX$cleanId", null).isNullOrBlank()
    }

    fun getCurrentMatchId(context: Context, spotifyTrackId: String): String? {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        if (cleanId.isBlank()) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString("$MANUAL_PREFIX$cleanId", null)?.takeIf { it.isNotBlank() }?.let { return it }
        memoryCache[cleanId]?.takeIf { it.isNotBlank() }?.let { return it }
        if (prefs.getInt("$VERSION_PREFIX$cleanId", 0) < MATCHER_VERSION) return null
        return prefs.getString(cleanId, null)?.takeIf { it.isNotBlank() }
    }

    private fun isMissingFreshInPrefs(prefs: android.content.SharedPreferences, cleanId: String): Boolean {
        if (!prefs.getString("$MANUAL_PREFIX$cleanId", null).isNullOrBlank()) return false
        if (prefs.getInt("$VERSION_PREFIX$cleanId", 0) < MATCHER_VERSION) return false
        if (!prefs.getBoolean("$MISSING_PREFIX$cleanId", false)) return false
        val ts = prefs.getLong("$MISSING_TS_PREFIX$cleanId", 0L)
        if (ts > 0L && (System.currentTimeMillis() - ts) > NO_MATCH_TTL_MS) return false
        return true
    }

    fun isKnownMissingOnYouTube(context: Context, spotifyTrackId: String): Boolean {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        if (cleanId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return isMissingFreshInPrefs(prefs, cleanId)
    }

    fun collectMissingOnYouTubeIds(context: Context, trackIds: Collection<String>): Set<String> {
        if (trackIds.isEmpty()) return emptySet()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return trackIds.filterTo(linkedSetOf()) { id ->
            val cleanId = normalizeSpotifyId(id)
            cleanId.isNotBlank() && isMissingFreshInPrefs(prefs, cleanId)
        }
    }

    fun saveManualOverride(context: Context, spotifyTrackId: String, youtubeVideoId: String) {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        val cleanYtId = youtubeVideoId.trim()
        if (cleanId.isBlank() || cleanYtId.isBlank()) return
        memoryCache[cleanId] = cleanYtId
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$MANUAL_PREFIX$cleanId", cleanYtId)
            .putString(cleanId, cleanYtId)
            .putInt("$VERSION_PREFIX$cleanId", MATCHER_VERSION)
            .remove("$MISSING_PREFIX$cleanId")
            .remove("$MISSING_TS_PREFIX$cleanId")
            .apply()
        _matchStateVersion.value = _matchStateVersion.value + 1
    }

    fun clearManualOverride(context: Context, spotifyTrackId: String) {
        val cleanId = normalizeSpotifyId(spotifyTrackId)
        if (cleanId.isBlank()) return
        memoryCache.remove(cleanId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$MANUAL_PREFIX$cleanId")
            .remove(cleanId)
            .remove("$VERSION_PREFIX$cleanId")
            .remove("$MISSING_PREFIX$cleanId")
            .remove("$MISSING_TS_PREFIX$cleanId")
            .apply()
        _matchStateVersion.value = _matchStateVersion.value + 1
    }

    suspend fun searchCandidates(
        context: Context,
        title: String,
        artist: String,
        spotifyTrackId: String,
    ): List<SpotifyYoutubeCandidate> = withContext(Dispatchers.IO) {
        val query = "$title $artist".trim()
        val found = LinkedHashMap<String, SpotifyYoutubeCandidate>()
        val filters = listOf(YouTube.SearchFilter.FILTER_SONG, YouTube.SearchFilter.FILTER_VIDEO)
        for (filter in filters) {
            try {
                val res = YouTube.search(query, filter).getOrNull()
                res?.items.orEmpty().filterIsInstance<SongItem>().forEach { item ->
                    if (item.id.isNotBlank() && !found.containsKey(item.id)) {
                        found[item.id] = SpotifyYoutubeCandidate(
                            id = item.id,
                            title = item.title,
                            artist = item.artists.joinToString(", ") { it.name }.ifBlank { artist },
                            durationSec = item.duration,
                            thumbnailUrl = item.thumbnail,
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "SpotifyTrackResolver: candidate search failed for $query (${filter.value})")
            }
        }
        val currentId = getCurrentMatchId(context, spotifyTrackId)
        val ordered = found.values.toMutableList()
        if (!currentId.isNullOrBlank()) {
            val idx = ordered.indexOfFirst { it.id == currentId }
            if (idx > 0) {
                val active = ordered.removeAt(idx)
                ordered.add(0, active)
            } else if (idx < 0 && !currentId.startsWith("spotify_")) {
                ordered.add(
                    0,
                    SpotifyYoutubeCandidate(
                        id = currentId,
                        title = title,
                        artist = artist,
                        durationSec = null,
                        thumbnailUrl = "https://i.ytimg.com/vi/$currentId/hqdefault.jpg",
                    ),
                )
            }
        }
        ordered.take(25)
    }

    /**
     * Exact Meld TrackMatcher scoring: evaluates title similarity, artist similarity, duration delta,
     * album similarity, and one-sided version markers (slowed/reverb/cover/karaoke/instrumental/live/remix).
     */
    internal fun selectBestYouTubeMatch(
        title: String,
        artist: String,
        candidates: List<SpotifyYoutubeCandidate>,
        albumName: String? = null,
        durationMs: Long? = null,
        explicit: Boolean? = null,
        candidateKind: CandidateKind = CandidateKind.SONG,
    ): SpotifyYoutubeCandidate? {
        if (candidates.isEmpty()) return null
        val query = MatchQuery(
            title = title,
            artists = listOf(artist).filter { it.isNotBlank() },
            album = albumName,
            durationMs = durationMs?.takeIf { it > 0L },
            explicit = explicit,
        )
        val mapped = candidates.map { cand ->
            MatchCandidate(
                id = cand.id,
                title = cand.title,
                artists = listOf(cand.artist).filter { it.isNotBlank() },
                durationMs = cand.durationSec?.takeIf { it > 0 }?.times(1000L),
                kind = candidateKind,
            )
        }
        val bestId = TrackMatcher.best(query, mapped)?.candidate?.id ?: return null
        return candidates.firstOrNull { it.id == bestId }
    }

    suspend fun resetToAutomatic(
        context: Context,
        title: String,
        artist: String,
        spotifyTrackId: String,
    ): String {
        clearManualOverride(context, spotifyTrackId)
        return resolveToYouTubeId(context, title, artist, spotifyTrackId)
    }

    suspend fun resolveToYouTubeId(
        context: Context,
        title: String,
        artist: String,
        spotifyTrackId: String
    ): String = withContext(Dispatchers.IO) {
        val cleanSpotifyId = normalizeSpotifyId(spotifyTrackId)
        if (cleanSpotifyId.isBlank()) return@withContext ""
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. User-selected manual override always wins
        val manual = prefs.getString("$MANUAL_PREFIX$cleanSpotifyId", null)
        if (!manual.isNullOrBlank()) {
            memoryCache[cleanSpotifyId] = manual
            return@withContext manual
        }

        // 2. In-memory cache
        memoryCache[cleanSpotifyId]?.let { return@withContext it }

        // 3. Persistent auto-match & 7-day NoMatch cache (invalidate versions older than MATCHER_VERSION)
        val cachedVersion = prefs.getInt("$VERSION_PREFIX$cleanSpotifyId", 0)
        val cached = prefs.getString(cleanSpotifyId, null)
        if (cachedVersion >= MATCHER_VERSION && !cached.isNullOrBlank() && !cached.startsWith("spotify_")) {
            memoryCache[cleanSpotifyId] = cached
            return@withContext cached
        }
        if (isMissingFreshInPrefs(prefs, cleanSpotifyId)) {
            return@withContext ""
        }
        if (cachedVersion < MATCHER_VERSION && (!cached.isNullOrBlank() || prefs.contains("$MISSING_PREFIX$cleanSpotifyId"))) {
            prefs.edit()
                .remove(cleanSpotifyId)
                .remove("$MISSING_PREFIX$cleanSpotifyId")
                .remove("$MISSING_TS_PREFIX$cleanSpotifyId")
                .commit()
        }

        // 4. Deduplicate concurrent in-flight resolves & limit concurrent YouTube searches to 3
        while (true) {
            val existing = inFlightResolves[cleanSpotifyId]
            if (existing != null) {
                return@withContext existing.await()
            }
            val created = CompletableDeferred<String>()
            if (inFlightResolves.putIfAbsent(cleanSpotifyId, created) == null) {
                try {
                    val result = resolveViaSearchLocked(prefs, title, artist, cleanSpotifyId)
                    created.complete(result)
                    return@withContext result
                } catch (t: Throwable) {
                    created.completeExceptionally(t)
                    throw t
                } finally {
                    inFlightResolves.remove(cleanSpotifyId, created)
                }
            }
        }
        return@withContext ""
    }

    private suspend fun searchStepWithRetry(
        stepText: String,
        scope: SearchScope,
    ): Result<List<SongItem>> {
        val filter = if (scope == SearchScope.VIDEOS) {
            YouTube.SearchFilter.FILTER_VIDEO
        } else {
            YouTube.SearchFilter.FILTER_SONG
        }
        suspend fun attempt(): Result<List<SongItem>> = searchSemaphore.withPermit {
            YouTube.search(stepText, filter).map { res ->
                res.items.filterIsInstance<SongItem>().filter { it.id.isNotBlank() }
            }
        }
        val first = try {
            attempt()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (first.isSuccess) return first
        delay(RETRY_DELAY_MS)
        return try {
            attempt()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun resolveViaSearchLocked(
        prefs: android.content.SharedPreferences,
        title: String,
        artist: String,
        cleanSpotifyId: String,
    ): String {
        val meta = metadataCache[cleanSpotifyId]
        val query = MatchQuery(
            title = title,
            artists = listOf(artist).filter { it.isNotBlank() },
            album = meta?.albumName,
            durationMs = meta?.durationMs,
            explicit = meta?.explicit,
        )
        val steps = buildSearchPlan(query, includeIsrc = false)
            .filter { it.scope == SearchScope.SONGS }
        Timber.d("SpotifyTrackResolver: Resolving '${query.title} - $artist' via ${steps.size} YTM steps...")

        var anyStepSucceeded = false
        var matchedYtId: String? = null

        for (step in steps) {
            val res = searchStepWithRetry(step.text, step.scope)
            if (res.isFailure) {
                Timber.w(res.exceptionOrNull(), "SpotifyTrackResolver: step '${step.text}' (${step.scope}) failed")
                continue
            }
            anyStepSucceeded = true
            val items = res.getOrNull().orEmpty()
            if (items.isEmpty()) continue
            val kind = if (step.scope == SearchScope.VIDEOS) CandidateKind.VIDEO else CandidateKind.SONG
            val candidates = items.map { item ->
                MatchCandidate(
                    id = item.id,
                    title = item.title,
                    artists = item.artists.map { it.name }.filter { it.isNotBlank() },
                    album = item.album?.name,
                    durationMs = item.duration?.takeIf { it > 0 }?.times(1000L),
                    explicit = item.explicit,
                    kind = kind,
                )
            }
            val best = TrackMatcher.best(query, candidates)
            if (best != null) {
                matchedYtId = best.candidate.id
                break
            }
        }

        if (!matchedYtId.isNullOrBlank()) {
            memoryCache[cleanSpotifyId] = matchedYtId
            prefs.edit()
                .putString(cleanSpotifyId, matchedYtId)
                .putInt("$VERSION_PREFIX$cleanSpotifyId", MATCHER_VERSION)
                .remove("$MISSING_PREFIX$cleanSpotifyId")
                .remove("$MISSING_TS_PREFIX$cleanSpotifyId")
                .commit()
            _matchStateVersion.value = _matchStateVersion.value + 1
            Timber.d("SpotifyTrackResolver: Match found! '$title' -> $matchedYtId")
            return matchedYtId
        }

        // Only cache NoMatch when YouTube Music actually answered cleanly (never on transient network failure)
        if (anyStepSucceeded) {
            prefs.edit()
                .putBoolean("$MISSING_PREFIX$cleanSpotifyId", true)
                .putLong("$MISSING_TS_PREFIX$cleanSpotifyId", System.currentTimeMillis())
                .putInt("$VERSION_PREFIX$cleanSpotifyId", MATCHER_VERSION)
                .commit()
            _matchStateVersion.value = _matchStateVersion.value + 1
            Timber.d("SpotifyTrackResolver: Confirmed missing on YouTube Music: '$title - $artist'")
        }
        return ""
    }
}
