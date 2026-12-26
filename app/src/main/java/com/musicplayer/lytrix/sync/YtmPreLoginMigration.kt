package com.musicplayer.lytrix.sync

import android.content.Context
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber

data class PreLoginUnsyncedSummary(
    val songIds: List<String> = emptyList(),
    val playlistNames: List<String> = emptyList(),
    val albumNames: List<String> = emptyList(),
    val artistIds: List<String> = emptyList(),
) {
    val songCount: Int get() = songIds.size
    val collectionCount: Int get() = playlistNames.size + albumNames.size
    val artistCount: Int get() = artistIds.size
    val totalCount: Int get() = songCount + collectionCount + artistCount

    fun describe(): String {
        val parts = mutableListOf<String>()
        if (songCount > 0) parts += "$songCount ${if (songCount == 1) "song" else "songs"}"
        if (collectionCount > 0) parts += "$collectionCount ${if (collectionCount == 1) "collection" else "collections"}"
        if (artistCount > 0) parts += "$artistCount ${if (artistCount == 1) "artist" else "artists"}"
        return if (parts.isEmpty()) "No pre-login YouTube saves waiting" else parts.joinToString(", ")
    }
}

data class PreLoginMigrationResult(
    val syncedSongs: Int = 0,
    val syncedCollections: Int = 0,
    val syncedArtists: Int = 0,
    val failedCount: Int = 0,
    val abortedBySessionExpiry: Boolean = false,
    val abortedByTransportError: Boolean = false,
) {
    val syncedTotal: Int get() = syncedSongs + syncedCollections + syncedArtists
}

/**
 * Explicit user-triggered uploader for YouTube saves accumulated before signing into YouTube Music.
 * Custom mixed playlists (containing JioSaavn/Spotify/mixed entries) and JioSaavn items stay untouched.
 */
object YtmPreLoginMigration {
    internal const val PACE_DELAY_MS = 600L

    internal interface MigrationCallbacks {
        suspend fun likeSong(songId: String): Result<Unit>
        suspend fun likeCollection(collectionId: String): Result<Unit>
        suspend fun resolveAlbumPlaylistId(browseId: String): String? = null
        suspend fun resolveArtistChannelId(artistId: String): String
        suspend fun subscribeArtist(channelId: String): Result<Unit>
    }

    private val defaultCallbacks = object : MigrationCallbacks {
        override suspend fun likeSong(songId: String): Result<Unit> =
            YouTube.likeVideo(songId, like = true)

        override suspend fun likeCollection(collectionId: String): Result<Unit> =
            YouTube.likePlaylist(collectionId, like = true)

        override suspend fun resolveAlbumPlaylistId(browseId: String): String? =
            runCatching {
                YouTube.album(browseId, withSongs = false).getOrNull()?.album?.playlistId
                    ?.removePrefix("VL")
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()

        override suspend fun resolveArtistChannelId(artistId: String): String =
            YouTube.getChannelId(artistId)

        override suspend fun subscribeArtist(channelId: String): Result<Unit> =
            YouTube.subscribeChannel(channelId, subscribe = true)
    }

    fun summarize(context: Context): PreLoginUnsyncedSummary {
        val appCtx = context.applicationContext

        val likedPrefs = appCtx.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        val songIds = (likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet())
            .filter { id ->
                if (id.startsWith("spotify_")) return@filter false
                val raw = likedPrefs.getString("song_data_$id", "").orEmpty()
                val json = raw.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
                if (json?.optBoolean("isYtmSync", false) == true) return@filter false
                val img = json?.optString("imageUrl").orEmpty()
                    .ifBlank { json?.optString("image").orEmpty() }
                    .ifBlank { json?.optString("thumbnail").orEmpty() }
                val mediaUrl = json?.optString("url").orEmpty()
                    .ifBlank { json?.optString("downloadUrl").orEmpty() }
                YtmSyncMutations.isSyncableYouTubeTrack(id, img, mediaUrl)
            }
            .sorted()

        val sourcePrefs = appCtx.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefs = appCtx.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)

        val playlistNames = (appCtx.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet()) ?: emptySet())
            .filter { name ->
                isMigratableCollection(
                    source = sourcePrefs.getString(name, "").orEmpty(),
                    remoteId = idPrefs.getString(name, "").orEmpty(),
                    isAlbum = false,
                )
            }
            .sorted()

        val albumNames = (appCtx.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet()) ?: emptySet())
            .filter { name ->
                isMigratableCollection(
                    source = sourcePrefs.getString(name, "").orEmpty(),
                    remoteId = idPrefs.getString(name, "").orEmpty(),
                    isAlbum = true,
                )
            }
            .sorted()

        val artistPrefs = appCtx.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        val artistIds = (artistPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet())
            .filter { id ->
                if (id.startsWith("spotify_")) return@filter false
                val raw = artistPrefs.getString("artist_data_$id", "").orEmpty()
                if (raw.contains("saavn", ignoreCase = true)) return@filter false
                val json = raw.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
                if (json?.optBoolean("isYtmSync", false) == true) return@filter false
                val channelId = json?.optString("channelId").orEmpty()
                id.startsWith("UC") || id.startsWith("MPLA") || id.startsWith("FEmusic") || channelId.startsWith("UC")
            }
            .sorted()

        return PreLoginUnsyncedSummary(
            songIds = songIds,
            playlistNames = playlistNames,
            albumNames = albumNames,
            artistIds = artistIds,
        )
    }

    private fun isMigratableCollection(
        source: String,
        remoteId: String,
        isAlbum: Boolean,
    ): Boolean {
        val cleanSource = source.trim()
        if (cleanSource.equals("Spotify", ignoreCase = true)) return false
        if (cleanSource.equals("Custom", ignoreCase = true)) return false
        if (cleanSource.equals("JioSaavn", ignoreCase = true)) return false
        if (cleanSource.contains("YouTube Sync", ignoreCase = true)) return false
        val normalizedId = remoteId.trim().removePrefix("VL")
        if (normalizedId.isBlank() || normalizedId.startsWith("spotify_")) return false
        // Skip dynamic auto-generated radio mixes that YouTube cannot bookmark via likePlaylist.
        if (normalizedId.startsWith("RDAM") || normalizedId.startsWith("RDAT") || normalizedId.startsWith("RDEM")) {
            return false
        }
        if (cleanSource.contains("YouTube", ignoreCase = true)) return true
        return if (isAlbum) {
            normalizedId.startsWith("MPRE") || normalizedId.startsWith("OLAK")
        } else {
            normalizedId.startsWith("PL") || normalizedId.startsWith("RDCLAK") || normalizedId.startsWith("OLAK")
        }
    }

    suspend fun pushPreLoginItemsToYouTube(
        context: Context,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): PreLoginMigrationResult = pushPreLoginItemsInternal(
        context = context.applicationContext,
        callbacks = defaultCallbacks,
        hasSession = { YouTube.hasLoginCookie() },
        delayMs = PACE_DELAY_MS,
        triggerRefresh = true,
        onProgress = onProgress,
    )

    internal suspend fun pushPreLoginItemsInternal(
        context: Context,
        callbacks: MigrationCallbacks = defaultCallbacks,
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        delayMs: Long = PACE_DELAY_MS,
        triggerRefresh: Boolean = false,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): PreLoginMigrationResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!hasSession()) {
            return@withContext PreLoginMigrationResult()
        }
        val prefManager = YoutubePreferencesManager(appCtx)
        if (!prefManager.ytmSync.first()) {
            prefManager.setYtmSync(true)
        }

        val summary = summarize(appCtx)
        val total = summary.totalCount
        if (total == 0) {
            onProgress(0, 0)
            return@withContext PreLoginMigrationResult()
        }

        var completed = 0
        var syncedSongs = 0
        var syncedCollections = 0
        var syncedArtists = 0
        var failedCount = 0

        onProgress(0, total)

        suspend fun paceIfNeeded(stepIndex: Int) {
            if (stepIndex > 0 && delayMs > 0L) delay(delayMs)
        }

        fun checkAbortError(error: Throwable?): Pair<Boolean, Boolean> {
            if (error == null) return false to false
            if (YtmSyncState.isSessionExpiredError(error, hasSession())) {
                YtmSyncState.notifySessionExpired()
                return true to false
            }
            if (YtmSyncState.isTransportError(error)) {
                return false to true
            }
            return false to false
        }

        var step = 0

        val likedPrefs = appCtx.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        for (songId in summary.songIds) {
            paceIfNeeded(step++)
            val res = runCatching { callbacks.likeSong(songId) }.getOrElse { Result.failure(it) }
            if (res.isSuccess) {
                syncedSongs++
                markItemSynced(likedPrefs, "song_data_$songId")
            } else {
                val (expired, transport) = checkAbortError(res.exceptionOrNull())
                if (expired || transport) {
                    return@withContext PreLoginMigrationResult(
                        syncedSongs = syncedSongs,
                        syncedCollections = syncedCollections,
                        syncedArtists = syncedArtists,
                        failedCount = failedCount,
                        abortedBySessionExpiry = expired,
                        abortedByTransportError = transport,
                    )
                }
                failedCount++
            }
            completed++
            onProgress(completed, total)
        }

        val sourcePrefs = appCtx.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefs = appCtx.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)

        for (playlistName in summary.playlistNames) {
            val rawId = idPrefs.getString(playlistName, "").orEmpty().trim().removePrefix("VL")
            if (rawId.isBlank()) continue
            val targetId = if (rawId.startsWith("MPRE")) {
                callbacks.resolveAlbumPlaylistId(rawId).orEmpty()
            } else {
                rawId
            }
            if (targetId.isBlank()) {
                Timber.tag("YTM_MIGRATE").w("Skipping playlist %s: could not resolve playlistId from %s", playlistName, rawId)
                failedCount++
                completed++
                onProgress(completed, total)
                continue
            }
            paceIfNeeded(step++)
            val res = runCatching { callbacks.likeCollection(targetId) }.getOrElse { Result.failure(it) }
            if (res.isSuccess) {
                syncedCollections++
                sourcePrefs.edit().putString(playlistName, "Playlist • YouTube Sync").commit()
            } else {
                val err = res.exceptionOrNull()
                Timber.tag("YTM_MIGRATE").w(err, "Failed migrating playlist %s (%s)", playlistName, targetId)
                val (expired, transport) = checkAbortError(err)
                if (expired || transport) {
                    return@withContext PreLoginMigrationResult(
                        syncedSongs = syncedSongs,
                        syncedCollections = syncedCollections,
                        syncedArtists = syncedArtists,
                        failedCount = failedCount,
                        abortedBySessionExpiry = expired,
                        abortedByTransportError = transport,
                    )
                }
                failedCount++
            }
            completed++
            onProgress(completed, total)
        }

        for (albumName in summary.albumNames) {
            val rawId = idPrefs.getString(albumName, "").orEmpty().trim().removePrefix("VL")
            if (rawId.isBlank()) continue
            val targetPlaylistId = if (rawId.startsWith("OLAK") || rawId.startsWith("PL")) {
                rawId
            } else {
                callbacks.resolveAlbumPlaylistId(rawId).orEmpty()
            }
            if (targetPlaylistId.isBlank()) {
                Timber.tag("YTM_MIGRATE").w("Skipping album %s: could not resolve playlistId from %s", albumName, rawId)
                failedCount++
                completed++
                onProgress(completed, total)
                continue
            }
            paceIfNeeded(step++)
            val res = runCatching { callbacks.likeCollection(targetPlaylistId) }.getOrElse { Result.failure(it) }
            if (res.isSuccess) {
                syncedCollections++
                sourcePrefs.edit().putString(albumName, "Album • YouTube Sync").commit()
            } else {
                val err = res.exceptionOrNull()
                Timber.tag("YTM_MIGRATE").w(err, "Failed migrating album %s (%s -> %s)", albumName, rawId, targetPlaylistId)
                val (expired, transport) = checkAbortError(err)
                if (expired || transport) {
                    return@withContext PreLoginMigrationResult(
                        syncedSongs = syncedSongs,
                        syncedCollections = syncedCollections,
                        syncedArtists = syncedArtists,
                        failedCount = failedCount,
                        abortedBySessionExpiry = expired,
                        abortedByTransportError = transport,
                    )
                }
                failedCount++
            }
            completed++
            onProgress(completed, total)
        }

        val artistPrefs = appCtx.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        for (artistId in summary.artistIds) {
            val raw = artistPrefs.getString("artist_data_$artistId", "").orEmpty()
            val storedChannelId = runCatching { JSONObject(raw).optString("channelId") }.getOrDefault("")
            val resolvedChannel = when {
                storedChannelId.startsWith("UC") -> storedChannelId
                artistId.startsWith("UC") -> artistId
                artistId.startsWith("MPLAUC") -> artistId.removePrefix("MPLA")
                else -> runCatching { callbacks.resolveArtistChannelId(artistId) }.getOrDefault("")
            }
            if (resolvedChannel.isBlank()) {
                failedCount++
                completed++
                onProgress(completed, total)
                continue
            }
            paceIfNeeded(step++)
            val res = runCatching { callbacks.subscribeArtist(resolvedChannel) }.getOrElse { Result.failure(it) }
            if (res.isSuccess) {
                syncedArtists++
                markItemSynced(artistPrefs, "artist_data_$artistId", resolvedChannel)
            } else {
                val (expired, transport) = checkAbortError(res.exceptionOrNull())
                if (expired || transport) {
                    return@withContext PreLoginMigrationResult(
                        syncedSongs = syncedSongs,
                        syncedCollections = syncedCollections,
                        syncedArtists = syncedArtists,
                        failedCount = failedCount,
                        abortedBySessionExpiry = expired,
                        abortedByTransportError = transport,
                    )
                }
                failedCount++
            }
            completed++
            onProgress(completed, total)
        }

        val result = PreLoginMigrationResult(
            syncedSongs = syncedSongs,
            syncedCollections = syncedCollections,
            syncedArtists = syncedArtists,
            failedCount = failedCount,
        )
        if (triggerRefresh && result.syncedTotal > 0) {
            try {
                YoutubeSyncManager.syncAll(appCtx, force = true)
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
            }
        }
        result
    }

    private fun markItemSynced(
        prefs: android.content.SharedPreferences,
        key: String,
        resolvedChannelId: String? = null,
    ) {
        val raw = prefs.getString(key, "").orEmpty()
        val json = if (raw.isNotBlank()) runCatching { JSONObject(raw) }.getOrDefault(JSONObject()) else JSONObject()
        json.put("isYtmSync", true)
        json.remove("wasSavedLocally")
        if (!resolvedChannelId.isNullOrBlank() && json.optString("channelId").isBlank()) {
            json.put("channelId", resolvedChannelId)
        }
        prefs.edit().putString(key, json.toString()).commit()
    }
}
