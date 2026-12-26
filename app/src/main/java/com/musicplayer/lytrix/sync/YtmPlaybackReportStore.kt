package com.musicplayer.lytrix.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.YouTubeClient
import com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber

data class YtmPendingPlaybackReport(
    val id: String,
    val videoId: String,
    val playlistId: String?,
    val playbackUrl: String,
    val accountKey: String,
    val createdAtMs: Long,
    val nextAttemptAtMs: Long,
    val attemptCount: Int,
)

/**
 * Persistent account-scoped playback reporting & offline queue for YouTube Music.
 * Modeled on Meld's PendingYouTubePlaybackReportStore and YouTubePlaybackTracking:
 * - Reports only actual playback starts (never background preloads)
 * - Respects Pause Online Listen History and Podcast/Audiobook isolation
 * - Queues transient/offline failures with exponential backoff up to 200 entries
 */
object YtmPlaybackReportStore {
    private const val PREFS_NAME = "ytm_playback_reports_prefs"
    private const val KEY_QUEUE_JSON = "pending_reports_json"
    internal const val MAX_REPORTS = 200
    internal const val MAX_ATTEMPTS = 8
    private const val BASE_BACKOFF_MS = 30_000L
    private const val MAX_BACKOFF_MS = 60 * 60 * 1000L
    private const val MIN_FLUSH_SPACING_MS = 300L
    private const val TRACKING_URL_CACHE_TTL_MS = 10 * 60 * 1000L

    private data class CachedTrackingUrl(
        val url: String,
        val fetchedAtMs: Long,
    )

    private val queueLock = Any()
    private val flushMutex = Mutex()
    private val trackingUrlCache = ConcurrentHashMap<String, CachedTrackingUrl>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var networkCallbackRegistered = false

    internal fun interface PlaybackReporter {
        suspend fun report(playlistId: String?, playbackUrl: String): Result<Unit>
    }

    internal fun interface TrackingUrlResolver {
        suspend fun resolve(videoId: String, playlistId: String?): String?
    }

    private val defaultReporter = PlaybackReporter { playlistId, playbackUrl ->
        YouTube.registerPlayback(
            playlistId = playlistId,
            playbackTracking = playbackUrl,
            authState = YouTube.currentPlaybackAuthState(),
        ).onSuccess { response ->
            Timber.tag("YTM_HISTORY").d("registerPlayback ok status=%s", response.status.value)
        }.onFailure { err ->
            Timber.tag("YTM_HISTORY").w(err, "registerPlayback failed")
        }.map { Unit }
    }

    private val defaultTrackingUrlResolver = TrackingUrlResolver { videoId, playlistId ->
        runCatching {
            YouTube.player(
                videoId = videoId,
                playlistId = playlistId,
                client = YouTubeClient.WEB_REMIX,
                setLogin = true,
                authState = YouTube.currentPlaybackAuthState(),
            ).getOrNull()
                ?.playbackTracking
                ?.videostatsPlaybackUrl
                ?.baseUrl
                ?.takeIf { it.isNotBlank() }
        }.onFailure { err ->
            Timber.tag("YTM_HISTORY").w(err, "Failed to resolve WEB_REMIX playbackTracking for %s", videoId)
        }.getOrNull()
    }

    suspend fun recordOrEnqueuePlayback(
        context: Context,
        videoId: String,
        playlistId: String?,
        playbackUrl: String? = null,
        isShowOrLocal: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = recordOrEnqueuePlaybackInternal(
        context = context.applicationContext,
        videoId = videoId,
        playlistId = playlistId,
        playbackUrl = playbackUrl,
        isShowOrLocal = isShowOrLocal,
        hasSession = { YouTube.hasLoginCookie() },
        reporter = defaultReporter,
        trackingUrlResolver = defaultTrackingUrlResolver,
        nowMs = nowMs,
    )

    internal suspend fun recordOrEnqueuePlaybackInternal(
        context: Context,
        videoId: String,
        playlistId: String?,
        playbackUrl: String? = null,
        isShowOrLocal: Boolean = false,
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        reporter: PlaybackReporter = defaultReporter,
        trackingUrlResolver: TrackingUrlResolver? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (isShowOrLocal) return@withContext false
        if (!YtmSyncMutations.isYouTubeVideoId(videoId)) return@withContext false
        if (PrivacyPreferencesManager.isPauseListenHistory(appCtx)) return@withContext false
        if (!hasSession()) return@withContext false
        val prefManager = YoutubePreferencesManager(appCtx)
        if (!prefManager.ytmSync.first()) return@withContext false

        val accountKey = prefManager.currentAccountKey()
        if (accountKey.startsWith("signed-out|")) return@withContext false

        // Always prefer an authenticated WEB_REMIX videostatsPlaybackUrl tied to the active account;
        // fallback to the passed playbackUrl (e.g. unit tests) when no resolver is supplied.
        val resolvedPlaybackUrl = if (trackingUrlResolver != null) {
            val cacheKey = "$accountKey|$videoId"
            val cached = trackingUrlCache[cacheKey]?.takeIf {
                (nowMs - it.fetchedAtMs) in 0L until TRACKING_URL_CACHE_TTL_MS
            }
            val authUrl = cached?.url ?: trackingUrlResolver.resolve(videoId, playlistId)?.also {
                trackingUrlCache[cacheKey] = CachedTrackingUrl(it, nowMs)
            }
            authUrl ?: playbackUrl?.takeIf { it.isNotBlank() }
        } else {
            playbackUrl?.takeIf { it.isNotBlank() }
        }

        if (resolvedPlaybackUrl.isNullOrBlank()) {
            Timber.tag("YTM_HISTORY").w("Skipping playback report for %s: no playbackTracking URL", videoId)
            return@withContext false
        }

        val result = runCatching {
            reporter.report(playlistId?.takeIf { it.isNotBlank() }, resolvedPlaybackUrl)
        }.getOrElse { Result.failure(it) }

        if (result.isSuccess) {
            return@withContext true
        }

        val error = result.exceptionOrNull()
        if (error != null && YtmSyncState.isSessionExpiredError(error, hasSession())) {
            YtmSyncState.notifySessionExpired()
            return@withContext false
        }
        if (error != null && YtmSyncState.isPermanentClientError(error)) {
            Timber.w(error, "YtmPlaybackReportStore: dropping permanent failure for %s", videoId)
            return@withContext false
        }

        if (PrivacyPreferencesManager.isQueueYtmHistoryOffline(appCtx)) {
            enqueue(
                context = appCtx,
                videoId = videoId,
                playlistId = playlistId,
                playbackUrl = resolvedPlaybackUrl,
                accountKey = accountKey,
                nowMs = nowMs,
            )
        }
        false
    }

    fun enqueue(
        context: Context,
        videoId: String,
        playlistId: String?,
        playbackUrl: String,
        accountKey: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (!YtmSyncMutations.isYouTubeVideoId(videoId) || playbackUrl.isBlank()) return
        if (accountKey.isBlank() || accountKey.startsWith("signed-out|")) return
        val appCtx = context.applicationContext
        synchronized(queueLock) {
            val current = readLocked(appCtx).toMutableList()
            current += YtmPendingPlaybackReport(
                id = "$accountKey:$videoId:$nowMs:${current.size}",
                videoId = videoId,
                playlistId = playlistId?.takeIf { it.isNotBlank() },
                playbackUrl = playbackUrl,
                accountKey = accountKey,
                createdAtMs = nowMs,
                nextAttemptAtMs = nowMs + BASE_BACKOFF_MS,
                attemptCount = 1,
            )
            val trimmed = if (current.size > MAX_REPORTS) {
                current.drop(current.size - MAX_REPORTS)
            } else {
                current
            }
            writeLocked(appCtx, trimmed)
        }
        ensureNetworkRecoveryCallback(appCtx)
    }

    fun pendingCount(context: Context, accountKey: String? = null): Int {
        synchronized(queueLock) {
            val entries = readLocked(context.applicationContext)
            return if (accountKey == null) entries.size else entries.count { it.accountKey == accountKey }
        }
    }

    fun pendingEntries(context: Context, accountKey: String? = null): List<YtmPendingPlaybackReport> {
        synchronized(queueLock) {
            val entries = readLocked(context.applicationContext)
            return if (accountKey == null) entries else entries.filter { it.accountKey == accountKey }
        }
    }

    fun clearForAccount(context: Context, accountKey: String) {
        val appCtx = context.applicationContext
        synchronized(queueLock) {
            val remaining = readLocked(appCtx).filterNot { it.accountKey == accountKey }
            writeLocked(appCtx, remaining)
        }
    }

    suspend fun flush(
        context: Context,
        accountKey: String,
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        nowMs: Long = System.currentTimeMillis(),
    ): Int = flushInternal(
        context = context.applicationContext,
        accountKey = accountKey,
        hasSession = hasSession,
        reporter = defaultReporter,
        nowMs = nowMs,
    )

    internal suspend fun flushInternal(
        context: Context,
        accountKey: String,
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        reporter: PlaybackReporter = defaultReporter,
        nowMs: Long = System.currentTimeMillis(),
    ): Int = flushMutex.withLock {
        val appCtx = context.applicationContext
        if (accountKey.isBlank() || accountKey.startsWith("signed-out|") || !hasSession()) {
            return@withLock 0
        }
        if (PrivacyPreferencesManager.isPauseListenHistory(appCtx)) {
            return@withLock 0
        }

        val ready = synchronized(queueLock) {
            readLocked(appCtx).filter { it.accountKey == accountKey && it.nextAttemptAtMs <= nowMs }
        }
        if (ready.isEmpty()) return@withLock 0

        var succeededCount = 0
        val dropIds = mutableSetOf<String>()
        val backoffUpdates = mutableMapOf<String, YtmPendingPlaybackReport>()

        for ((index, report) in ready.withIndex()) {
            if (index > 0) delay(MIN_FLUSH_SPACING_MS)
            val result = runCatching {
                reporter.report(report.playlistId, report.playbackUrl)
            }.getOrElse { Result.failure(it) }

            if (result.isSuccess) {
                succeededCount++
                dropIds += report.id
            } else {
                val error = result.exceptionOrNull()
                if (error != null && YtmSyncState.isSessionExpiredError(error, hasSession())) {
                    YtmSyncState.notifySessionExpired()
                    break
                }
                if (error != null && YtmSyncState.isPermanentClientError(error)) {
                    dropIds += report.id
                    continue
                }
                val nextAttempt = report.attemptCount + 1
                if (nextAttempt >= MAX_ATTEMPTS) {
                    dropIds += report.id
                } else {
                    val shift = (nextAttempt - 1).coerceIn(0, 10)
                    val backoff = (BASE_BACKOFF_MS shl shift).coerceAtMost(MAX_BACKOFF_MS)
                    backoffUpdates[report.id] = report.copy(
                        attemptCount = nextAttempt,
                        nextAttemptAtMs = nowMs + backoff,
                    )
                }
                if (error != null && YtmSyncState.isTransportError(error)) {
                    // Stop draining when offline / network unreachable to avoid futile loops.
                    break
                }
            }
        }

        synchronized(queueLock) {
            val current = readLocked(appCtx)
            val updated = current.mapNotNull { entry ->
                when {
                    entry.id in dropIds -> null
                    entry.id in backoffUpdates -> backoffUpdates[entry.id]
                    else -> entry
                }
            }
            writeLocked(appCtx, updated)
        }
        succeededCount
    }

    private fun ensureNetworkRecoveryCallback(appCtx: Context) {
        if (networkCallbackRegistered) return
        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        scope.launch {
                            val pref = YoutubePreferencesManager(appCtx)
                            val ytmEnabled = runCatching { pref.ytmSync.first() }.getOrDefault(false)
                            if (ytmEnabled && YouTube.hasLoginCookie()) {
                                val accountKey = pref.currentAccountKey()
                                flush(appCtx, accountKey)
                            }
                        }
                    }
                },
            )
            networkCallbackRegistered = true
        }.onFailure {
            Timber.d(it, "YtmPlaybackReportStore: skipping network callback registration")
        }
    }

    private fun readLocked(context: Context): List<YtmPendingPlaybackReport> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE_JSON, null)
            ?.takeIf { it.isNotBlank() } ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val videoId = o.optString("videoId")
                    val playbackUrl = o.optString("playbackUrl")
                    val accountKey = o.optString("accountKey")
                    if (videoId.isBlank() || playbackUrl.isBlank() || accountKey.isBlank()) continue
                    add(
                        YtmPendingPlaybackReport(
                            id = o.optString("id"),
                            videoId = videoId,
                            playlistId = o.optString("playlistId").takeIf { it.isNotBlank() },
                            playbackUrl = playbackUrl,
                            accountKey = accountKey,
                            createdAtMs = o.optLong("createdAtMs"),
                            nextAttemptAtMs = o.optLong("nextAttemptAtMs"),
                            attemptCount = o.optInt("attemptCount", 1),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(context: Context, entries: List<YtmPendingPlaybackReport>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("videoId", entry.videoId)
                    put("playlistId", entry.playlistId.orEmpty())
                    put("playbackUrl", entry.playbackUrl)
                    put("accountKey", entry.accountKey)
                    put("createdAtMs", entry.createdAtMs)
                    put("nextAttemptAtMs", entry.nextAttemptAtMs)
                    put("attemptCount", entry.attemptCount)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_JSON, arr.toString())
            .commit()
    }
}
