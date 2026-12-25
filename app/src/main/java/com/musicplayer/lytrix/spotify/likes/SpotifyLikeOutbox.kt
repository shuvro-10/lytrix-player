package com.musicplayer.lytrix.spotify.likes

import android.content.Context
import com.musicplayer.lytrix.spotify.SpotifyAuth
import com.musicplayer.lytrix.spotify.SpotifyPreferencesManager
import com.musicplayer.lytrix.spotify.SpotifyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import timber.log.Timber

/**
 * Meld-inspired persistent like/unlike outbox so Spotify track favorites made from any screen
 * (Now Playing, MiniPlayer, Discover, Album/Playlist sheets) reliably reach Spotify even after
 * temporary 401/429 or network glitches instead of failing silently.
 */
object SpotifyLikeOutbox {
    private const val PREFS_NAME = "spotify_like_outbox"
    private const val KEY_MAP = "pending_votes"
    private val outboxMutex = Mutex()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun enqueue(
        context: Context,
        spotifyTrackId: String,
        liked: Boolean,
    ) {
        val cleanId = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (cleanId.isBlank()) return
        val appCtx = context.applicationContext
        if (!SpotifyPreferencesManager.isLoggedIn(appCtx) ||
            !SpotifyPreferencesManager.isLikesPushEnabled(appCtx)
        ) {
            return
        }
        synchronized(this) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val obj = runCatching { JSONObject(prefs.getString(KEY_MAP, "{}") ?: "{}") }.getOrElse { JSONObject() }
            obj.put(cleanId, liked)
            prefs.edit().putString(KEY_MAP, obj.toString()).apply()
        }
        ioScope.launch {
            flush(appCtx)
        }
    }

    suspend fun flush(context: Context): Int {
        val appCtx = context.applicationContext
        if (!SpotifyPreferencesManager.isLoggedIn(appCtx) ||
            !SpotifyPreferencesManager.isLikesPushEnabled(appCtx)
        ) {
            return 0
        }
        return outboxMutex.withLock {
            var sent = 0
            var attempt = 0
            while (attempt < 3) {
                val pending = readPending(appCtx)
                if (pending.isEmpty()) break
                var failedAny = false
                for ((cleanId, liked) in pending) {
                    val ok = SpotifyRepository.setTrackLikedOnSpotify(appCtx, cleanId, liked)
                    if (ok) {
                        removePending(appCtx, cleanId, liked)
                        sent++
                    } else {
                        failedAny = true
                        if (SpotifyAuth.isSessionExpired) break
                    }
                }
                if (!failedAny || SpotifyAuth.isSessionExpired) break
                attempt++
                delay(1_200L * attempt)
            }
            if (sent > 0) {
                runCatching { SpotifyRepository.fetchLikedSongs(appCtx) }
            }
            Timber.d("SpotifyLikeOutbox: flushed $sent vote(s), remaining=${pendingCount(appCtx)}")
            sent
        }
    }

    fun pendingCount(context: Context): Int = readPending(context.applicationContext).size

    fun clear(context: Context) {
        synchronized(this) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().remove(KEY_MAP).apply()
        }
    }

    private fun readPending(context: Context): List<Pair<String, Boolean>> = synchronized(this) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val obj = runCatching { JSONObject(prefs.getString(KEY_MAP, "{}") ?: "{}") }.getOrElse { JSONObject() }
        val keys = obj.keys()
        val list = mutableListOf<Pair<String, Boolean>>()
        while (keys.hasNext()) {
            val k = keys.next()
            list.add(k to obj.optBoolean(k, true))
        }
        list
    }

    private fun removePending(context: Context, cleanId: String, expectedLiked: Boolean) {
        synchronized(this) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val obj = runCatching { JSONObject(prefs.getString(KEY_MAP, "{}") ?: "{}") }.getOrElse { JSONObject() }
            if (obj.has(cleanId) && obj.optBoolean(cleanId) == expectedLiked) {
                obj.remove(cleanId)
                prefs.edit().putString(KEY_MAP, obj.toString()).apply()
            }
        }
    }
}
