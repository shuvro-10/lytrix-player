package com.musicplayer.lytrix.sync

import android.content.Context
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.spotify.SpotifyTrackResolver
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber

/**
 * Coordinates Meld-aligned two-way mutations with YouTube Music:
 * - Guards on signed-in session + ytmSync preference
 * - Updates [YtmDeletionTracker] before remote mutation
 * - Enqueues into [YtmOutbox] on offline / transient errors for automatic retry
 * - Preserves `setVideoId` in playlist caches for safe track removal
 */
object YtmSyncMutations {
    private val YT_VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun isYouTubeVideoId(id: String?): Boolean =
        !id.isNullOrBlank() && YT_VIDEO_ID_REGEX.matches(id.trim())

    fun isSyncableYouTubeTrack(songId: String, imageUrl: String = "", mediaUrl: String = ""): Boolean {
        if (songId.startsWith("spotify_")) return false
        if (imageUrl.contains("saavn", ignoreCase = true) || mediaUrl.contains("saavn", ignoreCase = true)) return false
        return isYouTubeVideoId(songId)
    }

    /** True only for real YouTube Music podcast IDs (never Apple/RSS numeric IDs, Spotify, or JioSaavn). */
    fun isSyncableYouTubePodcastId(id: String?): Boolean {
        val clean = id?.trim().orEmpty()
        if (clean.isBlank() || clean.startsWith("spotify_") || clean.startsWith("saavn_")) return false
        return clean.startsWith("MPSP") ||
            clean.startsWith("PL") ||
            clean.startsWith("VL") ||
            clean.startsWith("OLAK")
    }

    suspend fun canSyncWithAccount(context: Context): Boolean {
        if (!YouTube.hasLoginCookie()) return false
        return YoutubePreferencesManager(context.applicationContext).ytmSync.first()
    }

    suspend fun syncSongLike(
        context: Context,
        songId: String,
        liked: Boolean,
        imageUrl: String = "",
        mediaUrl: String = "",
    ): Boolean = syncSongLikeInternal(context, songId, liked, imageUrl, mediaUrl) { id, isLiked ->
        YouTube.likeVideo(id, like = isLiked)
    }

    internal suspend fun syncSongLikeInternal(
        context: Context,
        songId: String,
        liked: Boolean,
        imageUrl: String = "",
        mediaUrl: String = "",
        remoteLikeCall: suspend (String, Boolean) -> Result<Unit>,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!isSyncableYouTubeTrack(songId, imageUrl, mediaUrl)) return@withContext false
        if (!canSyncWithAccount(appCtx)) return@withContext false

        if (liked) {
            YtmDeletionTracker.clearDeleted(appCtx, YtmDeletionTracker.songKey(songId))
            markPrefEntryAsYtmSynced(appCtx, "online_liked_songs", "song_data_$songId", markSynced = true)
        } else {
            YtmDeletionTracker.trackDeletedSong(appCtx, songId)
        }

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        val opType = if (liked) YtmOutboxOpType.LIKE_SONG else YtmOutboxOpType.UNLIKE_SONG
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = opType,
            targetId = songId,
            remoteCall = { remoteLikeCall(songId, liked) },
        )
    }

    suspend fun syncCollectionSave(
        context: Context,
        collectionId: String,
        playlistIdHint: String? = null,
        isAlbum: Boolean,
        isPodcast: Boolean = false,
        saved: Boolean,
        collectionTitle: String? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (collectionId.isBlank() || collectionId.startsWith("spotify_") || collectionId.startsWith("saavn_")) {
            return@withContext false
        }
        if (isPodcast && !isSyncableYouTubePodcastId(collectionId)) {
            return@withContext false
        }
        if (!canSyncWithAccount(appCtx)) return@withContext false

        val delKey = when {
            isAlbum -> YtmDeletionTracker.albumKey(collectionId)
            isPodcast -> YtmDeletionTracker.podcastKey(collectionId)
            else -> YtmDeletionTracker.playlistKey(collectionId)
        }
        if (saved) {
            YtmDeletionTracker.clearDeleted(appCtx, delKey)
            if (!collectionTitle.isNullOrBlank()) {
                val expectedPrefix = when {
                    isAlbum -> "Album • YouTube Sync"
                    isPodcast -> "Podcast • YouTube Sync"
                    else -> "Playlist • YouTube Sync"
                }
                appCtx.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
                    .edit()
                    .putString(collectionTitle.replace('/', '_'), expectedPrefix)
                    .commit()
            }
        } else {
            YtmDeletionTracker.trackDeleted(appCtx, delKey)
        }

        val targetPlaylistId = resolveRemotePlaylistId(collectionId, playlistIdHint, isAlbum, isPodcast)
            ?: return@withContext false
        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        val opType = if (saved) YtmOutboxOpType.SAVE_COLLECTION else YtmOutboxOpType.UNSAVE_COLLECTION
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = opType,
            targetId = targetPlaylistId,
            remoteCall = { YouTube.likePlaylist(targetPlaylistId, like = saved) },
        )
    }

    suspend fun syncPodcastChannelSubscription(
        context: Context,
        channelId: String,
        subscribed: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cleanId = channelId.trim().removePrefix("MPLA")
        if (!cleanId.startsWith("UC")) return@withContext false
        if (!canSyncWithAccount(appCtx)) return@withContext false

        if (subscribed) {
            YtmDeletionTracker.clearDeleted(appCtx, YtmDeletionTracker.artistKey(cleanId))
            markPrefEntryAsYtmSynced(appCtx, "subscribed_podcast_channels_prefs", "channel_data_$channelId", markSynced = true)
        } else {
            YtmDeletionTracker.trackDeletedArtist(appCtx, cleanId)
        }

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        val opType = if (subscribed) YtmOutboxOpType.SUBSCRIBE_ARTIST else YtmOutboxOpType.UNSUBSCRIBE_ARTIST
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = opType,
            targetId = cleanId,
            remoteCall = { YouTube.subscribeChannel(cleanId, subscribe = subscribed) },
        )
    }

    suspend fun syncArtistSubscription(
        context: Context,
        artistId: String,
        channelId: String? = null,
        subscribed: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (artistId.isBlank() || artistId.startsWith("spotify_")) return@withContext false
        if (!canSyncWithAccount(appCtx)) return@withContext false

        val normalizedId = if (artistId.startsWith("MPLAUC")) artistId.removePrefix("MPLA") else artistId
        val targetChannelId = channelId?.takeIf { it.startsWith("UC") }
            ?: normalizedId.takeIf { it.startsWith("UC") }
            ?: runCatching { YouTube.getChannelId(normalizedId) }.getOrDefault("").takeIf { it.isNotBlank() }
            ?: return@withContext false

        if (subscribed) {
            YtmDeletionTracker.clearDeleted(appCtx, YtmDeletionTracker.artistKey(normalizedId))
            YtmDeletionTracker.clearDeleted(appCtx, YtmDeletionTracker.artistKey(targetChannelId))
            markPrefEntryAsYtmSynced(appCtx, "subscribed_artists_prefs", "artist_data_$artistId", markSynced = true)
        } else {
            YtmDeletionTracker.trackDeletedArtist(appCtx, normalizedId)
            if (targetChannelId != normalizedId) {
                YtmDeletionTracker.trackDeletedArtist(appCtx, targetChannelId)
            }
        }

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        val opType = if (subscribed) YtmOutboxOpType.SUBSCRIBE_ARTIST else YtmOutboxOpType.UNSUBSCRIBE_ARTIST
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = opType,
            targetId = targetChannelId,
            remoteCall = { YouTube.subscribeChannel(targetChannelId, subscribe = subscribed) },
        )
    }

    suspend fun createYouTubePlaylist(
        context: Context,
        title: String,
        initialVideoIds: List<String> = emptyList(),
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty playlist title"))
        if (!canSyncWithAccount(appCtx)) return@withContext Result.failure(IllegalStateException("YouTube sync is unavailable"))

        val safeName = cleanTitle.replace('/', '_')
        val createRes = YouTube.createPlaylist(cleanTitle, initialVideoIds)
        createRes.onSuccess { remoteId ->
            val plMeta = appCtx.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            val names = plMeta.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
            names += safeName
            plMeta.edit()
                .putStringSet("names", names)
                .putInt("count_$safeName", initialVideoIds.size)
                .putBoolean("editable_$safeName", true)
                .commit()
            appCtx.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
                .edit().putString(safeName, "Playlist • YouTube Sync").commit()
            appCtx.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
                .edit().putString(safeName, remoteId).commit()
            appCtx.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
                .edit().putLong(safeName, System.currentTimeMillis()).commit()
            YtmDeletionTracker.clearDeleted(appCtx, YtmDeletionTracker.playlistKey(remoteId))
        }.onFailure { err ->
            if (YtmSyncState.isSessionExpiredError(err, YouTube.hasLoginCookie())) {
                YtmSyncState.notifySessionExpired()
            }
        }
        createRes
    }

    sealed class AddToYtPlaylistResult {
        data class Added(val videoId: String, val syncedRemotely: Boolean) : AddToYtPlaylistResult()
        data object MissingOnYouTube : AddToYtPlaylistResult()
        data class Failed(val error: Throwable?) : AddToYtPlaylistResult()
    }

    suspend fun addSongToYouTubePlaylist(
        context: Context,
        playlistName: String,
        playlistId: String,
        song: JioSaavnSong,
    ): AddToYtPlaylistResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val isSpotify = song.id.startsWith("spotify_") || song.imageUrl.contains("scdn.co", ignoreCase = true)
        val resolvedVideoId = when {
            isSpotify -> SpotifyTrackResolver.resolveToYouTubeId(
                context = appCtx,
                title = song.name,
                artist = song.artist,
                spotifyTrackId = song.id,
            ).takeIf { isYouTubeVideoId(it) }
            isSyncableYouTubeTrack(song.id, song.imageUrl, song.downloadUrl) -> song.id
            else -> null
        } ?: return@withContext AddToYtPlaylistResult.MissingOnYouTube

        if (!canSyncWithAccount(appCtx)) {
            return@withContext AddToYtPlaylistResult.Failed(IllegalStateException("YouTube sync unavailable"))
        }

        val remoteResult = YouTube.addToPlaylist(playlistId, resolvedVideoId)
        val setVideoId = remoteResult.getOrNull().orEmpty()

        val plSongsPrefs = appCtx.getSharedPreferences("online_pl_$playlistName", Context.MODE_PRIVATE)
        val orderIndex = plSongsPrefs.all.size
        val entryKey = if (setVideoId.isNotBlank()) "song_${resolvedVideoId}_$setVideoId" else resolvedVideoId
        val obj = JSONObject().apply {
            put("id", resolvedVideoId)
            put("originalId", resolvedVideoId)
            put("title", song.name)
            put("name", song.name)
            put("artist", song.artist)
            put("imageUrl", song.imageUrl)
            put("downloadUrl", "")
            put("order_index", orderIndex)
            if (setVideoId.isNotBlank()) put("setVideoId", setVideoId)
            put("isYtmSync", true)
        }
        plSongsPrefs.edit().putString(entryKey, obj.toString()).commit()

        val plMeta = appCtx.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        plMeta.edit().putInt("count_$playlistName", plSongsPrefs.all.size).commit()

        if (remoteResult.isSuccess) {
            AddToYtPlaylistResult.Added(resolvedVideoId, syncedRemotely = true)
        } else {
            val err = remoteResult.exceptionOrNull()
            if (err != null && YtmSyncState.isSessionExpiredError(err, YouTube.hasLoginCookie())) {
                YtmSyncState.notifySessionExpired()
                AddToYtPlaylistResult.Failed(err)
            } else {
                val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
                YtmOutbox.enqueue(
                    context = appCtx,
                    accountKey = accountKey,
                    type = YtmOutboxOpType.ADD_TO_PLAYLIST,
                    targetId = playlistId,
                    secondaryId = resolvedVideoId,
                )
                AddToYtPlaylistResult.Added(resolvedVideoId, syncedRemotely = false)
            }
        }
    }

    suspend fun removeSongFromYouTubePlaylist(
        context: Context,
        playlistName: String,
        playlistId: String,
        songId: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val plSongsPrefs = appCtx.getSharedPreferences("online_pl_$playlistName", Context.MODE_PRIVATE)
        var resolvedSetVideoId = ""
        val keysToRemove = mutableListOf<String>()

        for ((key, value) in plSongsPrefs.all) {
            val json = runCatching { JSONObject(value.toString()) }.getOrNull() ?: continue
            val entryId = json.optString("id", key)
            if (entryId == songId || key == songId || key == "song_$songId") {
                if (resolvedSetVideoId.isBlank()) {
                    resolvedSetVideoId = json.optString("setVideoId", "")
                }
                keysToRemove += key
                break
            }
        }

        if (keysToRemove.isNotEmpty()) {
            val editor = plSongsPrefs.edit()
            keysToRemove.forEach(editor::remove)
            editor.commit()
            appCtx.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                .edit().putInt("count_$playlistName", plSongsPrefs.all.size).commit()
        }

        if (!canSyncWithAccount(appCtx) || playlistId.isBlank()) return@withContext false

        if (resolvedSetVideoId.isBlank()) {
            resolvedSetVideoId = YouTube.playlistEntrySetVideoIds(playlistId, songId)
                .getOrNull()
                ?.firstOrNull()
                .orEmpty()
        }
        if (resolvedSetVideoId.isBlank()) {
            Timber.w("YtmSyncMutations: missing setVideoId for $songId in $playlistId")
            return@withContext false
        }

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = YtmOutboxOpType.REMOVE_FROM_PLAYLIST,
            targetId = playlistId,
            secondaryId = songId,
            extraText = resolvedSetVideoId,
            remoteCall = { YouTube.removeFromPlaylist(playlistId, songId, resolvedSetVideoId).map { Unit } },
        )
    }

    suspend fun renameYouTubePlaylist(
        context: Context,
        playlistId: String,
        newTitle: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cleanTitle = newTitle.trim()
        if (playlistId.isBlank() || cleanTitle.isBlank()) return@withContext false
        if (!canSyncWithAccount(appCtx)) return@withContext false

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        sendOrEnqueue(
            context = appCtx,
            accountKey = accountKey,
            opType = YtmOutboxOpType.RENAME_PLAYLIST,
            targetId = playlistId,
            extraText = cleanTitle,
            remoteCall = { YouTube.renamePlaylist(playlistId, cleanTitle).map { Unit } },
        )
    }

    suspend fun deleteOrUnsaveYouTubeCollection(
        context: Context,
        collectionId: String,
        isAlbum: Boolean,
        isPodcast: Boolean = false,
        isOwnerEditablePlaylist: Boolean,
    ): Boolean = deleteOrUnsaveYouTubeCollectionInternal(
        context = context,
        collectionId = collectionId,
        isAlbum = isAlbum,
        isPodcast = isPodcast,
        isOwnerEditablePlaylist = isOwnerEditablePlaylist,
    )

    internal suspend fun deleteOrUnsaveYouTubeCollectionInternal(
        context: Context,
        collectionId: String,
        isAlbum: Boolean,
        isPodcast: Boolean = false,
        isOwnerEditablePlaylist: Boolean,
        remoteCallOverride: (suspend () -> Result<Unit>)? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (collectionId.isBlank()) return@withContext false

        val delKey = when {
            isAlbum -> YtmDeletionTracker.albumKey(collectionId)
            isPodcast -> YtmDeletionTracker.podcastKey(collectionId)
            else -> YtmDeletionTracker.playlistKey(collectionId)
        }
        YtmDeletionTracker.trackDeleted(appCtx, delKey)

        if (!canSyncWithAccount(appCtx)) return@withContext false

        val accountKey = YoutubePreferencesManager(appCtx).currentAccountKey()
        if (isOwnerEditablePlaylist && !isAlbum && !isPodcast) {
            sendOrEnqueue(
                context = appCtx,
                accountKey = accountKey,
                opType = YtmOutboxOpType.DELETE_PLAYLIST,
                targetId = collectionId,
                remoteCall = remoteCallOverride ?: { YouTube.deletePlaylist(collectionId).map { Unit } },
            )
        } else {
            val targetId = resolveRemotePlaylistId(collectionId, playlistIdHint = null, isAlbum = isAlbum)
                ?: return@withContext false
            sendOrEnqueue(
                context = appCtx,
                accountKey = accountKey,
                opType = YtmOutboxOpType.UNSAVE_COLLECTION,
                targetId = targetId,
                remoteCall = remoteCallOverride ?: { YouTube.likePlaylist(targetId, like = false) },
            )
        }
    }

    suspend fun updateYouTubePlaylistCover(
        context: Context,
        playlistId: String,
        imageBytes: ByteArray,
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!canSyncWithAccount(appCtx)) {
            return@withContext Result.failure(IllegalStateException("YouTube sync unavailable"))
        }
        YouTube.uploadCustomPlaylistCover(playlistId, imageBytes).onFailure { err ->
            if (YtmSyncState.isSessionExpiredError(err, YouTube.hasLoginCookie())) {
                YtmSyncState.notifySessionExpired()
            }
        }
    }

    suspend fun resetYouTubePlaylistCover(
        context: Context,
        playlistId: String,
    ): Result<String?> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!canSyncWithAccount(appCtx)) {
            return@withContext Result.failure(IllegalStateException("YouTube sync unavailable"))
        }
        YouTube.removeCustomPlaylistCover(playlistId).onFailure { err ->
            if (YtmSyncState.isSessionExpiredError(err, YouTube.hasLoginCookie())) {
                YtmSyncState.notifySessionExpired()
            }
        }
    }

    private suspend fun resolveRemotePlaylistId(
        collectionId: String,
        playlistIdHint: String?,
        isAlbum: Boolean,
        isPodcast: Boolean = false,
    ): String? {
        val hint = playlistIdHint?.trim()?.takeIf { it.isNotBlank() }?.removePrefix("MPSP")?.removePrefix("VL")
        if (hint != null) return hint
        if (isPodcast) return collectionId.removePrefix("MPSP").removePrefix("VL").takeIf { it.isNotBlank() }
        if (!isAlbum) return collectionId.removePrefix("VL").takeIf { it.isNotBlank() }
        if (collectionId.startsWith("OLAK") || collectionId.startsWith("PL") || collectionId.startsWith("VL")) {
            return collectionId.removePrefix("VL")
        }
        return runCatching { YouTube.album(collectionId, withSongs = false).getOrNull()?.album?.playlistId }
            .getOrNull()
            ?.removePrefix("VL")
            ?.takeIf { it.isNotBlank() }
    }

    private fun markPrefEntryAsYtmSynced(
        context: Context,
        prefsName: String,
        entryKey: String,
        markSynced: Boolean,
    ) {
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val raw = prefs.getString(entryKey, null) ?: return
        runCatching {
            val json = JSONObject(raw)
            val wasAlreadySynced = json.optBoolean("isYtmSync", false)
            if (markSynced && !wasAlreadySynced) {
                // Keep track if this entry existed before YTM sync touched it.
                json.put("wasSavedLocally", json.optBoolean("wasSavedLocally", false))
                json.put("isYtmSync", true)
                prefs.edit().putString(entryKey, json.toString()).commit()
            }
        }
    }

    private suspend fun sendOrEnqueue(
        context: Context,
        accountKey: String,
        opType: YtmOutboxOpType,
        targetId: String,
        secondaryId: String = "",
        extraText: String = "",
        remoteCall: suspend () -> Result<Unit>,
    ): Boolean {
        val result = remoteCall()
        if (result.isSuccess) {
            YtmSyncState.succeeded(opType.name)
            return true
        }
        val err = result.exceptionOrNull()
        if (err != null && YtmSyncState.isSessionExpiredError(err, YouTube.hasLoginCookie())) {
            YtmSyncState.notifySessionExpired()
            return false
        }
        if (err == null || !YtmSyncState.isPermanentClientError(err)) {
            YtmOutbox.enqueue(
                context = context,
                accountKey = accountKey,
                type = opType,
                targetId = targetId,
                secondaryId = secondaryId,
                extraText = extraText,
            )
            Timber.w(err, "YtmSyncMutations: queued ${opType.name} ($targetId) for retry")
        }
        return false
    }
}
