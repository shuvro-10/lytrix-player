package com.musicplayer.lytrix.sync

import android.content.Context
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.AlbumItem
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.EpisodeItem
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.PodcastItem
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.YTItem
import com.musicplayer.lytrix.innertube.utils.completed
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber

/**
 * Meld-inspired safe YouTube Music library sync engine:
 * - Account-key isolated (supports multi-account / brand channel switching)
 * - 5-minute TTL + Mutex coalescing to prevent redundant refresh bursts
 * - Lazy metadata sync for playlists/albums/podcasts (zero N+1 track fetch flooding on startup)
 * - Preserves pre-login local saves via [KEY_WAS_SAVED_LOCALLY] on logout
 * - Respects [YtmDeletionTracker] and flushes [YtmOutbox] before pulling remote state
 */
object YoutubeSyncManager {
    internal const val LIBRARY_REFRESH_TTL_MILLIS = 5 * 60 * 1000L
    internal const val FOREGROUND_REFRESH_TTL_MILLIS = 30 * 1000L

    private const val KEY_IS_YTM_SYNC = "isYtmSync"
    private const val KEY_WAS_SAVED_LOCALLY = "wasSavedLocally"

    private const val BROWSE_LIKED_SONGS = "FEmusic_liked_videos"
    private const val BROWSE_LIKED_PLAYLISTS = "FEmusic_liked_playlists"
    private const val BROWSE_LIKED_ALBUMS = "FEmusic_liked_albums"
    private const val BROWSE_LIBRARY_PODCASTS = "FEmusic_library_non_music_audio_list"
    private const val BROWSE_LIBRARY_PODCAST_CHANNELS = "FEmusic_library_non_music_audio_channels_list"
    private const val BROWSE_SUBSCRIBED_ARTISTS = "FEmusic_library_corpus_artists"

    private val syncMutex = Mutex()

    private val _syncVersion = MutableStateFlow(0L)
    val syncVersion: StateFlow<Long> = _syncVersion.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    internal fun interface LibraryCategoryFetcher {
        suspend fun fetch(browseId: String): Result<List<YTItem>>
    }

    private val defaultFetcher = LibraryCategoryFetcher { browseId ->
        YouTube.library(browseId).completed().map { it.items }
    }

    suspend fun syncAll(
        context: Context,
        force: Boolean = false,
        ttlMillis: Long = LIBRARY_REFRESH_TTL_MILLIS,
    ) = withContext(Dispatchers.IO) {
        syncAllInternal(
            context = context.applicationContext,
            force = force,
            ttlMillis = ttlMillis,
            hasSession = { YouTube.hasLoginCookie() },
            fetcher = defaultFetcher,
            nowMs = System.currentTimeMillis(),
        )
    }

    internal suspend fun syncAllInternal(
        context: Context,
        force: Boolean = false,
        ttlMillis: Long = LIBRARY_REFRESH_TTL_MILLIS,
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        fetcher: LibraryCategoryFetcher = defaultFetcher,
        outboxFlush: suspend (String) -> Int = { accountKey -> YtmOutbox.flush(context, accountKey) },
        playbackFlush: suspend (String) -> Int = { accountKey -> YtmPlaybackReportStore.flush(context, accountKey) },
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = syncMutex.withLock {
        val appCtx = context.applicationContext
        val prefManager = YoutubePreferencesManager(appCtx)
        if (!hasSession()) {
            clearYtmSyncData(appCtx)
            return@withLock false
        }
        val ytmSyncEnabled = prefManager.ytmSync.first()
        if (!ytmSyncEnabled) {
            // Meld/Metrolist style: turning Auto-sync OFF pauses sync without wiping cached items.
            return@withLock false
        }

        val accountKey = prefManager.currentAccountKey()
        val lastAccount = prefManager.lastLibraryRefreshAccount.first()
        val lastEpoch = prefManager.lastLibraryRefreshEpoch.first()
        val accountChanged = lastAccount.isNotBlank() && lastAccount != accountKey

        if (accountChanged) {
            clearYtmSyncDataInternal(appCtx, clearOutboxForOldAccount = lastAccount)
        }

        val elapsed = nowMs - lastEpoch
        if (!force && !accountChanged && lastAccount == accountKey && elapsed in 0L until ttlMillis) {
            runCatching { outboxFlush(accountKey) }
            runCatching { playbackFlush(accountKey) }
            return@withLock false
        }

        _isSyncing.value = true
        try {
            // Flush pending offline mutations before pulling remote state (Meld SongLikeState ordering).
            runCatching { outboxFlush(accountKey) }
            runCatching { playbackFlush(accountKey) }

            val results = coroutineScope {
                val songsDef = async { fetcher.fetch(BROWSE_LIKED_SONGS) }
                val playlistsDef = async { fetcher.fetch(BROWSE_LIKED_PLAYLISTS) }
                val albumsDef = async { fetcher.fetch(BROWSE_LIKED_ALBUMS) }
                val podcastsDef = async { fetcher.fetch(BROWSE_LIBRARY_PODCASTS) }
                val podcastChannelsDef = async {
                    runCatching { fetcher.fetch(BROWSE_LIBRARY_PODCAST_CHANNELS) }.getOrElse { Result.failure(it) }
                }
                val artistsDef = async { fetcher.fetch(BROWSE_SUBSCRIBED_ARTISTS) }
                LibraryFetchBundle(
                    songs = songsDef.await(),
                    playlists = playlistsDef.await(),
                    albums = albumsDef.await(),
                    podcasts = podcastsDef.await(),
                    podcastChannels = podcastChannelsDef.await(),
                    artists = artistsDef.await(),
                )
            }

            val allResults = listOf(results.songs, results.playlists, results.albums, results.podcasts, results.artists)
            val expiredError = allResults.firstNotNullOfOrNull { res ->
                res.exceptionOrNull()?.takeIf { YtmSyncState.isSessionExpiredError(it, hasSession()) }
            }
            if (expiredError != null) {
                YtmSyncState.notifySessionExpired()
                return@withLock false
            }

            val activeRemoteKeys = mutableSetOf<String>()
            var allSucceeded = true

            results.songs.fold(
                onSuccess = { items ->
                    syncCategory(appCtx, items, "online_liked_songs", "song_data_", "liked_ids", activeRemoteKeys)
                },
                onFailure = { error ->
                    allSucceeded = false
                    Timber.w(error, "YoutubeSyncManager: liked songs sync failed")
                },
            )
            results.playlists.fold(
                onSuccess = { items ->
                    syncCollectionMetadata(appCtx, items, "online_playlists_meta", "Playlist", activeRemoteKeys, nowMs)
                },
                onFailure = { error ->
                    allSucceeded = false
                    Timber.w(error, "YoutubeSyncManager: playlists sync failed")
                },
            )
            results.albums.fold(
                onSuccess = { items ->
                    syncCollectionMetadata(appCtx, items, "online_albums_meta", "Album", activeRemoteKeys, nowMs)
                },
                onFailure = { error ->
                    allSucceeded = false
                    Timber.w(error, "YoutubeSyncManager: albums sync failed")
                },
            )
            results.podcasts.fold(
                onSuccess = { items ->
                    syncCollectionMetadata(appCtx, items, "online_podcasts_meta", "Podcast", activeRemoteKeys, nowMs)
                },
                onFailure = { error ->
                    allSucceeded = false
                    Timber.w(error, "YoutubeSyncManager: podcasts sync failed")
                },
            )
            // Podcast channels feed is optional/best-effort so accounts without podcast channels never fail sync.
            results.podcastChannels.onSuccess { items ->
                syncCategory(appCtx, items, "subscribed_podcast_channels_prefs", "channel_data_", "subscribed_ids", activeRemoteKeys)
            }.onFailure { error ->
                Timber.d(error, "YoutubeSyncManager: optional podcast channels sync skipped")
            }
            results.artists.fold(
                onSuccess = { items ->
                    syncCategory(appCtx, items, "subscribed_artists_prefs", "artist_data_", "subscribed_ids", activeRemoteKeys)
                },
                onFailure = { error ->
                    allSucceeded = false
                    Timber.w(error, "YoutubeSyncManager: subscribed artists sync failed")
                },
            )

            if (allSucceeded) {
                YtmDeletionTracker.reconcile(appCtx, activeRemoteKeys, nowMs)
                prefManager.recordLibraryRefresh(accountKey, nowMs)
                YtmSyncState.succeeded("library")
                YtmSyncState.recordSyncedAt(nowMs)
            } else {
                YtmSyncState.failed("library") { syncAll(appCtx, force = true) }
            }

            _syncVersion.value = _syncVersion.value + 1L
            allSucceeded
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "YoutubeSyncManager: syncAll failed")
            YtmSyncState.failed("library") { syncAll(appCtx, force = true) }
            false
        } finally {
            _isSyncing.value = false
        }
    }

    suspend fun clearYtmSyncData(
        context: Context,
        clearQueuesForAccount: String? = null,
    ) = withContext(Dispatchers.IO) {
        clearYtmSyncDataInternal(
            appCtx = context.applicationContext,
            clearOutboxForOldAccount = clearQueuesForAccount,
        )
    }

    private suspend fun clearYtmSyncDataInternal(
        appCtx: Context,
        clearOutboxForOldAccount: String?,
    ) {
        clearCategory(appCtx, "online_liked_songs", "song_data_", "liked_ids")
        clearCollectionType(appCtx, "online_playlists_meta", "Playlist")
        clearCollectionType(appCtx, "online_albums_meta", "Album")
        clearCollectionType(appCtx, "online_podcasts_meta", "Podcast")
        clearCategory(appCtx, "subscribed_podcast_channels_prefs", "channel_data_", "subscribed_ids")
        clearCategory(appCtx, "subscribed_artists_prefs", "artist_data_", "subscribed_ids")
        YtmDeletionTracker.clear(appCtx)
        if (clearOutboxForOldAccount != null) {
            YtmOutbox.clearForAccount(appCtx, clearOutboxForOldAccount)
            YtmPlaybackReportStore.clearForAccount(appCtx, clearOutboxForOldAccount)
        }
        YoutubePreferencesManager(appCtx).clearSyncMetadata()
        YtmSyncState.clear()
        _syncVersion.value = _syncVersion.value + 1L
    }

    private fun extractMetadata(item: YTItem): Map<String, String>? =
        when (item) {
            is SongItem -> mapOf(
                "id" to item.id,
                "title" to item.title,
                "subtitle" to item.artists.joinToString(", ") { it.name },
                "thumbnail" to (item.thumbnail ?: ""),
            )
            is PlaylistItem -> mapOf(
                "id" to item.id,
                "title" to item.title,
                "subtitle" to (item.author?.name ?: ""),
                "thumbnail" to (item.thumbnail ?: ""),
                "songCount" to (item.songCountText?.filter { it.isDigit() } ?: "0"),
                "isEditable" to item.isEditable.toString(),
            )
            is AlbumItem -> mapOf(
                "id" to item.browseId,
                "title" to item.title,
                "subtitle" to item.artists?.joinToString(", ") { it.name }.orEmpty(),
                "thumbnail" to (item.thumbnail ?: ""),
            )
            is ArtistItem -> mapOf(
                "id" to item.id,
                "title" to item.title,
                "subtitle" to "Artist",
                "thumbnail" to (item.thumbnail ?: ""),
            )
            is PodcastItem -> mapOf(
                "id" to item.id,
                "title" to item.title,
                "subtitle" to (item.author?.name ?: "Podcast"),
                "thumbnail" to (item.thumbnail ?: ""),
                "songCount" to (item.episodeCountText?.filter { it.isDigit() } ?: "0"),
            )
            is EpisodeItem -> mapOf(
                "id" to item.id,
                "title" to item.title,
                "subtitle" to (item.podcast?.name ?: item.author?.name ?: "Episode"),
                "thumbnail" to (item.thumbnail ?: ""),
            )
            else -> null
        }

    private fun clearCategory(
        context: Context,
        prefsName: String,
        prefix: String,
        idSetKey: String,
    ) {
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val oldSet = prefs.getStringSet(idSetKey, emptySet()) ?: emptySet()
        val newSet = oldSet.toMutableSet()

        for ((key, value) in prefs.all) {
            if (!key.startsWith(prefix) || value !is String) continue
            runCatching {
                val json = JSONObject(value)
                if (json.optBoolean(KEY_IS_YTM_SYNC, false)) {
                    val itemId = key.removePrefix(prefix)
                    if (json.optBoolean(KEY_WAS_SAVED_LOCALLY, false)) {
                        // Preserve pre-login local save when logging out of YTM.
                        json.remove(KEY_IS_YTM_SYNC)
                        json.remove(KEY_WAS_SAVED_LOCALLY)
                        editor.putString(key, json.toString())
                    } else {
                        newSet.remove(itemId)
                        editor.remove(key)
                    }
                }
            }
        }
        editor.putStringSet(idSetKey, newSet)
        editor.commit()
    }

    private fun syncCategory(
        context: Context,
        remoteItems: List<YTItem>,
        prefsName: String,
        prefix: String,
        idSetKey: String,
        activeRemoteKeys: MutableSet<String>,
    ) {
        val items = remoteItems.mapNotNull(::extractMetadata)
        val isArtists = prefsName == "subscribed_artists_prefs" || prefsName == "subscribed_podcast_channels_prefs"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        val preservedLocalIds = mutableSetOf<String>()
        val existingSet = prefs.getStringSet(idSetKey, emptySet()) ?: emptySet()
        val newSet = existingSet.toMutableSet()

        for ((key, value) in prefs.all) {
            if (!key.startsWith(prefix) || value !is String) continue
            runCatching {
                val json = JSONObject(value)
                val itemId = key.removePrefix(prefix)
                val isSynced = json.optBoolean(KEY_IS_YTM_SYNC, false)
                val wasLocal = json.optBoolean(KEY_WAS_SAVED_LOCALLY, false)
                if (!isSynced || wasLocal) {
                    preservedLocalIds += itemId
                }
                if (isSynced) {
                    if (wasLocal) {
                        json.remove(KEY_IS_YTM_SYNC)
                        editor.putString(key, json.toString())
                    } else {
                        newSet.remove(itemId)
                        editor.remove(key)
                    }
                }
            }
        }

        items.forEach { entry ->
            val id = entry["id"]?.takeIf { it.isNotBlank() } ?: return@forEach
            val deletionKey = if (isArtists) YtmDeletionTracker.artistKey(id) else YtmDeletionTracker.songKey(id)
            activeRemoteKeys += deletionKey
            if (YtmDeletionTracker.isDeleted(context, deletionKey)) return@forEach

            val wasLocalBefore = id in preservedLocalIds
            val title = entry["title"].orEmpty()
            val subtitle = entry["subtitle"].orEmpty()
            val thumbnail = entry["thumbnail"].orEmpty()

            val json = JSONObject().apply {
                put("id", id)
                put("originalId", id)
                put("title", title)
                put("name", title)
                put("subtitle", subtitle)
                put("artist", subtitle)
                put("primaryArtists", subtitle)
                put("thumbnail", thumbnail)
                put("image", thumbnail)
                put("imageUrl", thumbnail)
                put("url", "")
                put("downloadUrl", "")
                put(KEY_IS_YTM_SYNC, true)
                if (wasLocalBefore) put(KEY_WAS_SAVED_LOCALLY, true)
            }
            editor.putString("$prefix$id", json.toString())
            newSet.add(id)
        }

        editor.putStringSet(idSetKey, newSet)
        editor.commit()
    }

    private fun clearCollectionType(
        context: Context,
        metaPrefsName: String,
        sourceType: String,
    ) {
        val metaPrefs = context.getSharedPreferences(metaPrefsName, Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)

        val expectedPrefix = "$sourceType • YouTube Sync"
        val names = metaPrefs.getStringSet("names", emptySet()) ?: emptySet()
        val toRemove = names.filter { name -> sourcePrefs.getString(name, "")?.startsWith(expectedPrefix) == true }
        if (toRemove.isEmpty()) return

        val metaEditor = metaPrefs.edit()
        val coverEditor = coverPrefs.edit()
        val timeEditor = timePrefs.edit()
        val sourceEditor = sourcePrefs.edit()
        val idEditor = idPrefs.edit()

        val newNames = names.toMutableSet().apply { removeAll(toRemove.toSet()) }
        metaEditor.putStringSet("names", newNames)

        val songPrefix = collectionSongPrefix(metaPrefsName)
        toRemove.forEach { name ->
            coverEditor.remove(name)
            timeEditor.remove(name)
            sourceEditor.remove(name)
            idEditor.remove(name)
            metaEditor.remove("count_$name")
            metaEditor.remove("editable_$name")
            context.getSharedPreferences("$songPrefix$name", Context.MODE_PRIVATE).edit().clear().commit()
        }

        metaEditor.commit()
        coverEditor.commit()
        timeEditor.commit()
        sourceEditor.commit()
        idEditor.commit()
    }

    /**
     * Lazy metadata sync for playlists, albums, and podcasts: updates collection metadata and IDs
     * without issuing per-collection track fetches on startup. Cached track prefs remain untouched
     * until the user opens the collection in Library.
     */
    private fun syncCollectionMetadata(
        context: Context,
        remoteItems: List<YTItem>,
        metaPrefsName: String,
        sourceType: String,
        activeRemoteKeys: MutableSet<String>,
        nowMs: Long,
    ) {
        val items = remoteItems.mapNotNull(::extractMetadata)
        val metaPrefs = context.getSharedPreferences(metaPrefsName, Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)

        val metaEditor = metaPrefs.edit()
        val coverEditor = coverPrefs.edit()
        val timeEditor = timePrefs.edit()
        val sourceEditor = sourcePrefs.edit()
        val idEditor = idPrefs.edit()

        val names = metaPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
        val expectedSourcePrefix = "$sourceType • YouTube Sync"
        val syncedNames = mutableSetOf<String>()
        val syncedRemoteIds = mutableSetOf<String>()

        // Build lookup of existing synced collection names by normalized remote ID so renamed/matched playlists update cleanly.
        val existingSyncedNameById = mutableMapOf<String, String>()
        names.forEach { existingName ->
            val src = sourcePrefs.getString(existingName, "").orEmpty()
            if (src.startsWith(expectedSourcePrefix)) {
                val savedId = idPrefs.getString(existingName, "").orEmpty().removePrefix("VL").trim()
                if (savedId.isNotBlank()) existingSyncedNameById[savedId] = existingName
            }
        }

        items.forEach { entry ->
            val rawTitle = entry["title"]?.trim()?.takeIf { it.isNotBlank() } ?: return@forEach
            val baseName = rawTitle.replace('/', '_')
            val id = entry["id"]?.takeIf { it.isNotBlank() } ?: return@forEach
            val normalizedId = id.removePrefix("VL").trim()
            val deletionKey = when (sourceType) {
                "Album" -> YtmDeletionTracker.albumKey(id)
                "Podcast" -> YtmDeletionTracker.podcastKey(id)
                else -> YtmDeletionTracker.playlistKey(id)
            }
            activeRemoteKeys += deletionKey
            if (YtmDeletionTracker.isDeleted(context, deletionKey, nowMs)) return@forEach

            val existingNameForId = existingSyncedNameById[normalizedId]
            val targetName = if (existingNameForId != null && existingNameForId != baseName && !names.contains(baseName)) {
                // Keep existing local name if title slightly changed on YTM or migrate cleanly without leaving stale duplicate
                names.remove(existingNameForId)
                coverPrefs.getString(existingNameForId, null)?.let { coverEditor.putString(baseName, it) }
                timePrefs.getLong(existingNameForId, 0L).takeIf { it > 0L }?.let { timeEditor.putLong(baseName, it) }
                coverEditor.remove(existingNameForId)
                timeEditor.remove(existingNameForId)
                sourceEditor.remove(existingNameForId)
                idEditor.remove(existingNameForId)
                metaEditor.remove("count_$existingNameForId")
                metaEditor.remove("editable_$existingNameForId")
                baseName
            } else {
                baseName
            }

            val existingSource = sourcePrefs.getString(targetName, "").orEmpty()
            val isOwnedByOtherManualEntry =
                names.contains(targetName) &&
                    existingSource.isNotBlank() &&
                    !existingSource.startsWith(expectedSourcePrefix)
            if (isOwnedByOtherManualEntry) return@forEach

            syncedNames += targetName
            syncedRemoteIds += normalizedId
            names += targetName

            val thumb = entry["thumbnail"].orEmpty()
            if (thumb.isNotBlank()) coverEditor.putString(targetName, thumb)
            if (timePrefs.getLong(targetName, 0L) == 0L) {
                timeEditor.putLong(targetName, nowMs)
            }
            sourceEditor.putString(targetName, expectedSourcePrefix)
            idEditor.putString(targetName, id)

            val remoteCount = entry["songCount"]?.toIntOrNull() ?: 0
            val existingCount = metaPrefs.getInt("count_$targetName", 0)
            if (remoteCount > 0 || existingCount == 0) {
                metaEditor.putInt("count_$targetName", remoteCount)
            }
            if (sourceType == "Playlist") {
                val editable = entry["isEditable"]?.toBooleanStrictOrNull() ?: false
                metaEditor.putBoolean("editable_$targetName", editable)
            }
        }

        val toRemove = names.filter { name ->
            val src = sourcePrefs.getString(name, "").orEmpty()
            if (!src.startsWith(expectedSourcePrefix)) return@filter false
            val savedId = idPrefs.getString(name, "").orEmpty().removePrefix("VL").trim()
            name !in syncedNames && (savedId.isBlank() || savedId !in syncedRemoteIds)
        }
        if (toRemove.isNotEmpty()) {
            names.removeAll(toRemove.toSet())
            val songPrefix = collectionSongPrefix(metaPrefsName)
            toRemove.forEach { staleName ->
                coverEditor.remove(staleName)
                timeEditor.remove(staleName)
                sourceEditor.remove(staleName)
                idEditor.remove(staleName)
                metaEditor.remove("count_$staleName")
                metaEditor.remove("editable_$staleName")
                context.getSharedPreferences("$songPrefix$staleName", Context.MODE_PRIVATE).edit().clear().commit()
            }
        }

        metaEditor.putStringSet("names", names)
        metaEditor.commit()
        coverEditor.commit()
        timeEditor.commit()
        sourceEditor.commit()
        idEditor.commit()
    }

    private fun collectionSongPrefix(metaPrefsName: String): String =
        when (metaPrefsName) {
            "online_albums_meta" -> "online_album_"
            "online_podcasts_meta" -> "online_podcast_"
            else -> "online_pl_"
        }

    private data class LibraryFetchBundle(
        val songs: Result<List<YTItem>>,
        val playlists: Result<List<YTItem>>,
        val albums: Result<List<YTItem>>,
        val podcasts: Result<List<YTItem>>,
        val podcastChannels: Result<List<YTItem>>,
        val artists: Result<List<YTItem>>,
    )
}
