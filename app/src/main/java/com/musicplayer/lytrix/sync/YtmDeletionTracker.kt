package com.musicplayer.lytrix.sync

import android.content.Context
import org.json.JSONObject

/**
 * Prevents recently deleted/unliked YTM items from resurrecting if a concurrent
 * library refresh overlaps with the local mutation.
 * Modeled on Meld's LibraryDeletionTracker with a 10-minute suppression window.
 */
object YtmDeletionTracker {
    internal const val DELETION_SUPPRESSION_TIMEOUT_MILLIS = 10 * 60 * 1000L
    private const val PREFS_NAME = "ytm_sync_meta"
    private const val KEY_DELETED_MAP = "deleted_keys_json"

    private val lock = Any()
    private val deletedKeysWithTimestamp = mutableMapOf<String, Long>()
    private var loaded = false

    fun songKey(songId: String): String = "song:$songId"

    fun playlistKey(playlistId: String): String = "playlist:${playlistId.removePrefix("VL")}"

    fun albumKey(albumId: String): String = "album:$albumId"

    fun artistKey(artistId: String): String = "artist:$artistId"

    fun podcastKey(podcastId: String): String = "podcast:${podcastId.removePrefix("VL")}"

    fun trackDeletedSong(context: Context, songId: String, nowMs: Long = System.currentTimeMillis()) =
        trackDeleted(context, songKey(songId), nowMs)

    fun trackDeletedPlaylist(context: Context, playlistId: String, nowMs: Long = System.currentTimeMillis()) =
        trackDeleted(context, playlistKey(playlistId), nowMs)

    fun trackDeletedAlbum(context: Context, albumId: String, nowMs: Long = System.currentTimeMillis()) =
        trackDeleted(context, albumKey(albumId), nowMs)

    fun trackDeletedArtist(context: Context, artistId: String, nowMs: Long = System.currentTimeMillis()) =
        trackDeleted(context, artistKey(artistId), nowMs)

    fun trackDeletedPodcast(context: Context, podcastId: String, nowMs: Long = System.currentTimeMillis()) =
        trackDeleted(context, podcastKey(podcastId), nowMs)

    fun trackDeleted(context: Context, key: String, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            ensureLoaded(context, nowMs)
            deletedKeysWithTimestamp[key] = nowMs
            persist(context)
        }
    }

    fun clearDeleted(context: Context, key: String, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            ensureLoaded(context, nowMs)
            if (deletedKeysWithTimestamp.remove(key) != null) {
                persist(context)
            }
        }
    }

    fun isDeleted(context: Context, key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            ensureLoaded(context, nowMs)
            val timestamp = deletedKeysWithTimestamp[key] ?: return false
            if (nowMs - timestamp > DELETION_SUPPRESSION_TIMEOUT_MILLIS) {
                deletedKeysWithTimestamp.remove(key)
                persist(context)
                return false
            }
            return true
        }
    }

    fun reconcile(context: Context, activeRemoteKeys: Set<String>, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            ensureLoaded(context, nowMs)
            if (deletedKeysWithTimestamp.isEmpty()) return
            val iterator = deletedKeysWithTimestamp.entries.iterator()
            var changed = false
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.key !in activeRemoteKeys || (nowMs - entry.value) > DELETION_SUPPRESSION_TIMEOUT_MILLIS) {
                    iterator.remove()
                    changed = true
                }
            }
            if (changed) {
                persist(context)
            }
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            loaded = true
            deletedKeysWithTimestamp.clear()
            persist(context)
        }
    }

    internal fun resetInMemoryForTest() {
        synchronized(lock) {
            loaded = false
            deletedKeysWithTimestamp.clear()
        }
    }

    private fun ensureLoaded(context: Context, nowMs: Long) {
        if (loaded) return
        loaded = true
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DELETED_MAP, null)
            .orEmpty()
        if (raw.isBlank() || raw == "{}") return
        runCatching {
            val obj = JSONObject(raw)
            obj.keys().forEach { key ->
                val ts = obj.optLong(key, 0L)
                if (ts > 0L && (nowMs - ts) <= DELETION_SUPPRESSION_TIMEOUT_MILLIS) {
                    deletedKeysWithTimestamp[key] = ts
                }
            }
        }
    }

    private fun persist(context: Context) {
        val obj = JSONObject()
        deletedKeysWithTimestamp.forEach { (key, ts) -> obj.put(key, ts) }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DELETED_MAP, obj.toString())
            .commit()
    }
}
