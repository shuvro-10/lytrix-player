package com.musicplayer.lytrix.car

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaConstants
import com.musicplayer.lytrix.data.SongScanner
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.PlaylistEntity
import com.musicplayer.lytrix.db.PlaylistSongCrossRef
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE
import com.musicplayer.lytrix.feature.radio.RadioStation
import com.musicplayer.lytrix.feature.radio.RadioStore
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.VideoItem
import com.musicplayer.lytrix.innertube.models.WatchEndpoint
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.service.NotificationLikeHelper
import com.musicplayer.lytrix.storage.SongAudioCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import kotlin.random.Random

object AutomotiveMediaIds {
    const val ROOT = "lytrix_auto_root"
    const val COLLECTIONS = "lytrix_auto_collections"
    const val PINNED_PLAYLISTS = "lytrix_auto_pinned_playlists"
    const val HOME = "lytrix_auto_home"
    const val RECENT_HISTORY = "lytrix_auto_recent_history"
    const val LIKED_LOCAL = "lytrix_auto_liked_local"
    const val LIKED_ONLINE = "lytrix_auto_liked_online"
    const val DOWNLOADED = "lytrix_auto_downloaded"
    const val LOCAL_SONGS = "lytrix_auto_local_songs"
    const val PLAYLISTS = "lytrix_auto_playlists"
    const val LIVE_RADIO = "lytrix_auto_live_radio"

    const val PINNED_PREFIX = "lytrix_auto_pinned:"
    const val LOCAL_PLAYLIST_PREFIX = "lytrix_auto_local_pl:"
    const val ONLINE_PLAYLIST_PREFIX = "lytrix_auto_online_pl:"
    const val SHUFFLE_SUFFIX = "/__shuffle__"
    const val SONG_PREFIX = "lytrix_auto_song:"
    const val SEARCH_PARENT_PREFIX = "auto:search:"

    data class BrowseSongSelection(
        val parentId: String,
        val index: Int,
        val songKey: String,
    )

    fun pinnedPlaylist(entry: AutomotivePinnedPlaylist): String =
        "$PINNED_PREFIX${entry.source.wireName}:${encodePart(entry.id)}"

    fun parsePinnedPlaylist(mediaId: String?): AutomotivePinnedPlaylist? {
        if (mediaId == null || !mediaId.startsWith(PINNED_PREFIX)) return null
        val rest = mediaId.removePrefix(PINNED_PREFIX)
        val sep = rest.indexOf(':')
        if (sep <= 0 || sep >= rest.lastIndex) return null
        val source = AutomotivePlaylistSource.fromWireName(rest.substring(0, sep)) ?: return null
        val id = decodePart(rest.substring(sep + 1)).takeIf { it.isNotBlank() } ?: return null
        if (source == AutomotivePlaylistSource.AUTO && AutomotiveAutoPlaylist.fromId(id) == null) {
            return null
        }
        return AutomotivePinnedPlaylist(source = source, id = id)
    }

    fun localPlaylist(playlistId: Long): String = "$LOCAL_PLAYLIST_PREFIX$playlistId"

    fun parseLocalPlaylistId(mediaId: String?): Long? =
        mediaId?.takeIf { it.startsWith(LOCAL_PLAYLIST_PREFIX) }
            ?.removePrefix(LOCAL_PLAYLIST_PREFIX)
            ?.toLongOrNull()

    fun onlinePlaylist(name: String): String = "$ONLINE_PLAYLIST_PREFIX${encodePart(name)}"

    fun parseOnlinePlaylistName(mediaId: String?): String? =
        mediaId?.takeIf { it.startsWith(ONLINE_PLAYLIST_PREFIX) }
            ?.removePrefix(ONLINE_PLAYLIST_PREFIX)
            ?.let(::decodePart)
            ?.takeIf { it.isNotBlank() }

    fun shuffleRow(parentId: String): String = "$parentId$SHUFFLE_SUFFIX"

    fun parseShuffleParent(mediaId: String?): String? =
        mediaId?.takeIf { it.endsWith(SHUFFLE_SUFFIX) }
            ?.removeSuffix(SHUFFLE_SUFFIX)
            ?.takeIf { it.isNotBlank() }

    fun searchParent(query: String): String = "$SEARCH_PARENT_PREFIX${encodePart(query)}"

    fun parseSearchQuery(parentId: String?): String? =
        parentId?.takeIf { it.startsWith(SEARCH_PARENT_PREFIX) }
            ?.removePrefix(SEARCH_PARENT_PREFIX)
            ?.let(::decodePart)

    fun browseSong(parentId: String, index: Int, songKey: String): String =
        "$SONG_PREFIX${encodePart(parentId)}:$index:${encodePart(songKey)}"

    fun parseBrowseSong(mediaId: String?): BrowseSongSelection? {
        if (mediaId == null || !mediaId.startsWith(SONG_PREFIX)) return null
        val rest = mediaId.removePrefix(SONG_PREFIX)
        val firstColon = rest.indexOf(':')
        if (firstColon <= 0) return null
        val secondColon = rest.indexOf(':', firstColon + 1)
        if (secondColon <= firstColon + 1 || secondColon >= rest.lastIndex) return null
        val parentId = decodePart(rest.substring(0, firstColon)).takeIf { it.isNotBlank() } ?: return null
        val index = rest.substring(firstColon + 1, secondColon).toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val songKey = decodePart(rest.substring(secondColon + 1)).takeIf { it.isNotBlank() } ?: return null
        return BrowseSongSelection(parentId = parentId, index = index, songKey = songKey)
    }

    private fun encodePart(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun decodePart(value: String): String =
        runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)
}

object AutomotivePaging {
    fun <T> page(
        items: List<T>,
        page: Int,
        pageSize: Int,
    ): List<T> {
        if (page < 0 || pageSize <= 0 || items.isEmpty()) return emptyList()
        val fromIndex = page.toLong() * pageSize.toLong()
        if (fromIndex >= items.size.toLong()) return emptyList()
        val start = fromIndex.toInt()
        val end = minOf(items.size.toLong(), fromIndex + pageSize.toLong()).toInt()
        return items.subList(start, end)
    }
}

data class AutomotiveSongQueue(
    val songs: List<Song>,
    val startIndex: Int,
    val shuffle: Boolean = false,
)

data class AutomotivePlaylistOption(
    val source: AutomotivePlaylistSource,
    val id: String,
    val title: String,
    val subtitle: String,
) {
    val pinnedEntry: AutomotivePinnedPlaylist
        get() = AutomotivePinnedPlaylist(source = source, id = id)
}

data class AutomotiveQuickAddOption(
    val target: AutomotiveQuickAddTarget,
    val title: String,
    val subtitle: String,
)

data class QuickAddOutcome(
    val success: Boolean,
    val message: String,
)

@OptIn(UnstableApi::class)
class AutomotiveMediaLibrary(
    private val context: Context,
    private val isOnlineProvider: () -> Boolean = { defaultIsNetworkConnected(context) },
) {
    private val appContext = context.applicationContext
    private val db by lazy { AppDatabase.getDatabase(appContext) }
    private val cacheLock = Mutex()
    private val localSongsLock = Mutex()
    private val browseQueueCache = LinkedHashMap<String, List<Song>>(16, 0.75f, true)
    private var cachedLocalSongs: List<Song>? = null
    private var cachedLocalSongsAtMs: Long = 0L

    suspend fun rootChildren(
        browsableOnly: Boolean = true,
        childLimit: Int = 4,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val all = allRootChildren(browsableOnly)
        if (all.size <= childLimit) {
            all
        } else {
            val headCount = (childLimit - 1).coerceAtLeast(0)
            all.take(headCount) + folder(
                mediaId = AutomotiveMediaIds.COLLECTIONS,
                title = "Library",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childBrowsableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
    }

    private suspend fun allRootChildren(browsableOnly: Boolean): List<MediaItem> {
        val pins = AndroidAutoSettings.getConfig(appContext).pinnedPlaylists
        val pinnedSection = when {
            pins.isEmpty() -> emptyList()
            browsableOnly -> listOf(
                folder(
                    mediaId = AutomotiveMediaIds.PINNED_PLAYLISTS,
                    title = "Pinned playlists",
                    mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS,
                    childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
                    childBrowsableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
                )
            )
            else -> buildPinnedPlaylistItems(pins)
        }
        return pinnedSection + listOf(
            folder(
                mediaId = AutomotiveMediaIds.HOME,
                title = "Home",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.RECENT_HISTORY,
                title = "Recently played",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.LIKED_ONLINE,
                title = "Liked online",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.DOWNLOADED,
                title = "Downloads",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.LIKED_LOCAL,
                title = "Liked local",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.LOCAL_SONGS,
                title = "Local songs",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.PLAYLISTS,
                title = "Playlists",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS,
                childBrowsableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM,
            ),
            folder(
                mediaId = AutomotiveMediaIds.LIVE_RADIO,
                title = "Live radio",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
            ),
        )
    }

    suspend fun children(
        parentId: String,
        page: Int,
        pageSize: Int,
        maxRootChildren: Int = 4,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        if (page < 0 || pageSize <= 0) return@withContext emptyList()
        val allItems: List<MediaItem> = when {
            parentId == AutomotiveMediaIds.ROOT -> {
                rootChildren(browsableOnly = true, childLimit = maxRootChildren)
            }
            parentId == AutomotiveMediaIds.COLLECTIONS -> {
                val headCount = (maxRootChildren - 1).coerceAtLeast(0)
                allRootChildren(browsableOnly = true).drop(headCount)
            }
            parentId == AutomotiveMediaIds.PINNED_PLAYLISTS -> {
                buildPinnedPlaylistItems(AndroidAutoSettings.getConfig(appContext).pinnedPlaylists)
            }
            parentId == AutomotiveMediaIds.PLAYLISTS -> {
                buildAllPlaylistFolders()
            }
            AutomotiveMediaIds.parsePinnedPlaylist(parentId) != null -> {
                val pinned = AutomotiveMediaIds.parsePinnedPlaylist(parentId)!!
                val songs = filterPlayableByNetwork(songsForPinnedPlaylist(pinned))
                buildTrackBrowseItems(parentId = parentId, songs = songs, includeShuffleRow = true)
            }
            AutomotiveMediaIds.parseLocalPlaylistId(parentId) != null -> {
                val playlistId = AutomotiveMediaIds.parseLocalPlaylistId(parentId)!!
                val songs = filterPlayableByNetwork(loadLocalPlaylistSongs(playlistId))
                buildTrackBrowseItems(parentId = parentId, songs = songs, includeShuffleRow = true)
            }
            AutomotiveMediaIds.parseOnlinePlaylistName(parentId) != null -> {
                val name = AutomotiveMediaIds.parseOnlinePlaylistName(parentId)!!
                val songs = filterPlayableByNetwork(loadOnlinePlaylistSongs(name))
                buildTrackBrowseItems(parentId = parentId, songs = songs, includeShuffleRow = true)
            }
            else -> {
                val songs = filterPlayableByNetwork(songsForCollection(parentId))
                buildTrackBrowseItems(
                    parentId = parentId,
                    songs = songs,
                    includeShuffleRow = parentId != AutomotiveMediaIds.LIVE_RADIO,
                )
            }
        }
        AutomotivePaging.page(allItems, page, pageSize)
    }

    suspend fun item(mediaId: String): MediaItem? = withContext(Dispatchers.IO) {
        when (mediaId) {
            AutomotiveMediaIds.ROOT -> folder(AutomotiveMediaIds.ROOT, "Lytrix Player")
            AutomotiveMediaIds.COLLECTIONS -> folder(AutomotiveMediaIds.COLLECTIONS, "Library")
            AutomotiveMediaIds.PINNED_PLAYLISTS -> folder(AutomotiveMediaIds.PINNED_PLAYLISTS, "Pinned playlists")
            AutomotiveMediaIds.HOME -> folder(AutomotiveMediaIds.HOME, "Home")
            AutomotiveMediaIds.RECENT_HISTORY -> folder(AutomotiveMediaIds.RECENT_HISTORY, "Recently played")
            AutomotiveMediaIds.LIKED_ONLINE -> folder(AutomotiveMediaIds.LIKED_ONLINE, "Liked online")
            AutomotiveMediaIds.DOWNLOADED -> folder(AutomotiveMediaIds.DOWNLOADED, "Downloads")
            AutomotiveMediaIds.LIKED_LOCAL -> folder(AutomotiveMediaIds.LIKED_LOCAL, "Liked local")
            AutomotiveMediaIds.LOCAL_SONGS -> folder(AutomotiveMediaIds.LOCAL_SONGS, "Local songs")
            AutomotiveMediaIds.PLAYLISTS -> folder(AutomotiveMediaIds.PLAYLISTS, "Playlists")
            AutomotiveMediaIds.LIVE_RADIO -> folder(AutomotiveMediaIds.LIVE_RADIO, "Live radio")
            else -> {
                AutomotiveMediaIds.parsePinnedPlaylist(mediaId)?.let { pinned ->
                    return@withContext buildPinnedPlaylistItems(listOf(pinned)).firstOrNull()
                }
                AutomotiveMediaIds.parseShuffleParent(mediaId)?.let { parent ->
                    return@withContext shuffleItem(parent)
                }
                AutomotiveMediaIds.parseBrowseSong(mediaId)?.let { selection ->
                    val queue = resolveCollectionSongsForParent(selection.parentId)
                    val song = queue.getOrNull(selection.index)?.takeIf { songKey(it) == selection.songKey }
                        ?: queue.firstOrNull { songKey(it) == selection.songKey }
                    return@withContext song?.let { toPlayableMediaItem(it, overrideMediaId = mediaId) }
                }
                findSongByAnyKey(mediaId)?.let { toPlayableMediaItem(it) }
            }
        }
    }

    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()
        val offlineHits = collectOfflineSearchSongs(cleanQuery)
        val onlineHits = if (isOnlineProvider()) {
            runCatching {
                YouTube.search(cleanQuery, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty()
                    .filterIsInstance<SongItem>()
                    .map(::youtubeSongItemToSong)
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val merged = (offlineHits + onlineHits)
            .distinctBy { song ->
                val key = songKey(song)
                "${song.title.lowercase(Locale.ROOT)}|${song.artist.lowercase(Locale.ROOT)}|$key"
            }
            .take(40)
        cacheLock.withLock {
            browseQueueCache[AutomotiveMediaIds.searchParent(cleanQuery)] = merged
        }
        merged
    }

    suspend fun getSearchResultItems(
        query: String,
        page: Int,
        pageSize: Int,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val parentId = AutomotiveMediaIds.searchParent(query.trim())
        val songs = cacheLock.withLock { browseQueueCache[parentId] } ?: searchSongs(query)
        val allItems = songs.mapIndexed { index, song ->
            toPlayableMediaItem(
                song = song,
                overrideMediaId = AutomotiveMediaIds.browseSong(parentId, index, songKey(song)),
            )
        }
        AutomotivePaging.page(allItems, page, pageSize)
    }

    suspend fun resolveSetMediaItems(
        mediaItems: List<MediaItem>,
        startIndex: Int,
        random: Random = Random.Default,
    ): AutomotiveSongQueue? = withContext(Dispatchers.IO) {
        if (mediaItems.isEmpty()) return@withContext null
        val requested = mediaItems.getOrNull(startIndex.coerceIn(0, mediaItems.lastIndex)) ?: mediaItems.first()
        val config = AndroidAutoSettings.getConfig(appContext)
        val requestedId = requested.mediaId

        // 1. Voice query ("Hey Google, play ...")
        val searchQuery = requested.requestMetadata.searchQuery?.trim()
        if (searchQuery != null || (requestedId.isBlank() && requested.localConfiguration == null)) {
            val effectiveQuery = searchQuery.orEmpty().ifBlank {
                requested.mediaMetadata.title?.toString().orEmpty()
            }
            return@withContext resolveVoiceSearch(
                query = effectiveQuery,
                extras = requested.requestMetadata.extras ?: requested.mediaMetadata.extras ?: Bundle.EMPTY,
                config = config,
            )
        }

        // 2. Shuffle row inside any folder/playlist
        AutomotiveMediaIds.parseShuffleParent(requestedId)?.let { parentId ->
            val songs = filterPlayableByNetwork(resolveCollectionSongsForParent(parentId))
            if (songs.isEmpty()) return@withContext null
            return@withContext AutomotiveSongQueue(
                songs = songs,
                startIndex = random.nextInt(songs.size),
                shuffle = true,
            )
        }

        // 3. Pinned playlist directly playable (IN_ORDER / SHUFFLE)
        AutomotiveMediaIds.parsePinnedPlaylist(requestedId)?.let { pinned ->
            val songs = filterPlayableByNetwork(songsForPinnedPlaylist(pinned))
            if (songs.isEmpty()) return@withContext null
            val shuffle = config.pinnedPlaylistPlaybackMode == AutomotivePinnedPlaylistPlaybackMode.SHUFFLE
            return@withContext AutomotiveSongQueue(
                songs = songs,
                startIndex = if (shuffle) random.nextInt(songs.size) else 0,
                shuffle = shuffle,
            )
        }

        // 4. Direct collection/playlist click (e.g. "Play Liked online" or local playlist)
        if (isCollectionMediaId(requestedId)) {
            val songs = filterPlayableByNetwork(resolveCollectionSongsForParent(requestedId))
            if (songs.isEmpty()) return@withContext null
            return@withContext AutomotiveSongQueue(songs = songs, startIndex = 0)
        }

        // 5. Browse song selection ("lytrix_auto_song:parent:idx:songKey")
        AutomotiveMediaIds.parseBrowseSong(requestedId)?.let { selection ->
            val parentSongs = filterPlayableByNetwork(resolveCollectionSongsForParent(selection.parentId))
            val selected = parentSongs.getOrNull(selection.index)?.takeIf { songKey(it) == selection.songKey }
                ?: parentSongs.firstOrNull { songKey(it) == selection.songKey }
                ?: findSongByAnyKey(selection.songKey)
                ?: return@withContext null
            return@withContext applySongPlaybackPolicy(
                selectedSong = selected,
                contextSongs = parentSongs,
                mode = config.songPlaybackMode,
            )
        }

        // 6. Direct MediaItem list / playable ID
        val resolvedList = mediaItems.mapNotNull { item ->
            findSongByAnyKey(item.mediaId) ?: NotificationLikeHelper.songFromMediaItem(item)
        }.let(::filterPlayableByNetwork)
        if (resolvedList.isNotEmpty()) {
            val idx = startIndex.coerceIn(0, resolvedList.lastIndex)
            return@withContext applySongPlaybackPolicy(
                selectedSong = resolvedList[idx],
                contextSongs = resolvedList,
                mode = config.songPlaybackMode,
            )
        }
        null
    }

    suspend fun resolveAddMediaItems(mediaItems: List<MediaItem>): List<MediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItem>()
        for (item in mediaItems) {
            val id = item.mediaId
            when {
                AutomotiveMediaIds.parsePinnedPlaylist(id) != null -> {
                    val pinned = AutomotiveMediaIds.parsePinnedPlaylist(id)!!
                    filterPlayableByNetwork(songsForPinnedPlaylist(pinned))
                        .forEach { result.add(toPlayableMediaItem(it)) }
                }
                isCollectionMediaId(id) -> {
                    filterPlayableByNetwork(resolveCollectionSongsForParent(id))
                        .forEach { result.add(toPlayableMediaItem(it)) }
                }
                AutomotiveMediaIds.parseBrowseSong(id) != null -> {
                    val selection = AutomotiveMediaIds.parseBrowseSong(id)!!
                    val songs = filterPlayableByNetwork(resolveCollectionSongsForParent(selection.parentId))
                    val match = songs.getOrNull(selection.index)?.takeIf { songKey(it) == selection.songKey }
                        ?: songs.firstOrNull { songKey(it) == selection.songKey }
                        ?: findSongByAnyKey(selection.songKey)
                    if (match != null) result.add(toPlayableMediaItem(match))
                }
                else -> {
                    val match = findSongByAnyKey(id) ?: NotificationLikeHelper.songFromMediaItem(item)
                    if (match != null && (isOnlineProvider() || isOfflinePlayable(match))) {
                        result.add(toPlayableMediaItem(match))
                    }
                }
            }
        }
        result
    }

    suspend fun resolveVoiceSearch(
        query: String,
        extras: Bundle,
        config: AndroidAutoConfig = AndroidAutoSettings.getConfig(appContext),
    ): AutomotiveSongQueue? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val focus = extras.getString(MediaStore.EXTRA_MEDIA_FOCUS).orEmpty()
        val extraArtist = extras.getString(MediaStore.EXTRA_MEDIA_ARTIST)?.trim().orEmpty()
        val extraTitle = extras.getString(MediaStore.EXTRA_MEDIA_TITLE)?.trim().orEmpty()
        val extraPlaylist = extras.getString(MediaStore.EXTRA_MEDIA_PLAYLIST)?.trim().orEmpty()

        // Blank generic voice command ("Hey Google, play music") -> recent or liked or local
        if (cleanQuery.isEmpty() && extraArtist.isEmpty() && extraTitle.isEmpty() && extraPlaylist.isEmpty()) {
            val fallback = filterPlayableByNetwork(
                loadRecentHistorySongs()
                    .ifEmpty { loadLikedOnlineSongs() + loadLikedLocalSongs() }
                    .ifEmpty { loadDownloadedSongs() }
                    .ifEmpty { loadLocalSongs() }
            )
            return@withContext fallback.takeIf { it.isNotEmpty() }?.let { AutomotiveSongQueue(it, 0) }
        }

        // Playlist voice focus
        if (focus.equals("vnd.android.cursor.item/playlist", ignoreCase = true) || extraPlaylist.isNotEmpty()) {
            val targetName = extraPlaylist.ifBlank { cleanQuery }
            val playlistSongs = findBestPlaylistSongsByName(targetName)
            if (playlistSongs.isNotEmpty()) {
                return@withContext AutomotiveSongQueue(playlistSongs, 0)
            }
        }

        val localCandidates = collectOfflineSearchSongs(cleanQuery.ifBlank { "$extraTitle $extraArtist".trim() })
        val isOnline = isOnlineProvider()

        // Explicit Artist voice focus
        if (focus.equals(MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE, ignoreCase = true) ||
            (extraArtist.isNotEmpty() && extraTitle.isEmpty())
        ) {
            val artistTerm = extraArtist.ifBlank { cleanQuery }
            val remoteArtistSongs = if (isOnline) searchYouTubeArtistSongs(artistTerm) else emptyList()
            val localArtistSongs = localCandidates.filter {
                it.artist.contains(artistTerm, ignoreCase = true)
            }
            val combined = filterPlayableByNetwork((localArtistSongs + remoteArtistSongs).distinctBy(::songKey))
            if (combined.isNotEmpty()) return@withContext AutomotiveSongQueue(combined, 0)
        }

        // Conflict resolution when voice query isn't strictly typed as song vs artist
        val searchTerm = cleanQuery.ifBlank { "$extraTitle $extraArtist".trim() }
        if (isOnline && focus.isEmpty() && searchTerm.isNotBlank()) {
            val summaryItems = runCatching {
                YouTube.search(searchTerm, null).getOrNull()?.items.orEmpty()
            }.getOrDefault(emptyList())
            val bestSong = summaryItems.filterIsInstance<SongItem>()
                .firstOrNull { it.title.equals(searchTerm, ignoreCase = true) }
                ?: summaryItems.filterIsInstance<SongItem>().firstOrNull()
            val bestArtist = summaryItems.filterIsInstance<ArtistItem>()
                .firstOrNull { it.title.equals(searchTerm, ignoreCase = true) }
            if (bestSong != null && bestArtist != null &&
                bestSong.title.equals(searchTerm, ignoreCase = true) &&
                bestArtist.title.equals(searchTerm, ignoreCase = true) &&
                config.voiceSearchNameConflict == AutomotiveVoiceSearchNameConflict.PREFER_ARTIST
            ) {
                val artistQueue = filterPlayableByNetwork(searchYouTubeArtistSongs(bestArtist.title, bestArtist.id))
                if (artistQueue.isNotEmpty()) return@withContext AutomotiveSongQueue(artistQueue, 0)
            }
        }

        val remoteSongs = if (isOnline && searchTerm.isNotBlank()) {
            runCatching {
                YouTube.search(searchTerm, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty()
                    .filterIsInstance<SongItem>()
                    .map(::youtubeSongItemToSong)
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val allMatches = filterPlayableByNetwork((localCandidates + remoteSongs).distinctBy(::songKey))
        if (allMatches.isEmpty()) return@withContext null

        val topSong = allMatches.first()
        applySongPlaybackPolicy(
            selectedSong = topSong,
            contextSongs = allMatches,
            mode = config.songPlaybackMode,
        )
    }

    suspend fun getAllPinnedPlaylistOptions(): List<AutomotivePlaylistOption> = withContext(Dispatchers.IO) {
        val autoOptions = AutomotiveAutoPlaylist.entries.map {
            AutomotivePlaylistOption(
                source = AutomotivePlaylistSource.AUTO,
                id = it.id,
                title = it.displayTitle,
                subtitle = it.subtitle,
            )
        }
        val localOptions = loadLocalPlaylists().map { pl ->
            AutomotivePlaylistOption(
                source = AutomotivePlaylistSource.LOCAL,
                id = pl.id.toString(),
                title = pl.name,
                subtitle = "Local playlist • ${pl.songCount} songs",
            )
        }
        val onlineOptions = loadOnlineSavedPlaylists().map { name ->
            val sp = appContext.getSharedPreferences("online_pl_$name", Context.MODE_PRIVATE)
            AutomotivePlaylistOption(
                source = AutomotivePlaylistSource.ONLINE_SAVED,
                id = name,
                title = name,
                subtitle = "Online playlist • ${sp.all.size} songs",
            )
        }
        autoOptions + localOptions + onlineOptions
    }

    suspend fun getLocalQuickAddOptions(): List<AutomotiveQuickAddOption> = withContext(Dispatchers.IO) {
        loadLocalPlaylists().map { pl ->
            AutomotiveQuickAddOption(
                target = AutomotiveQuickAddTarget.Local(pl.id),
                title = pl.name,
                subtitle = "Local playlist (${pl.songCount} songs)",
            )
        }
    }

    suspend fun getOnlineQuickAddOptions(): List<AutomotiveQuickAddOption> = withContext(Dispatchers.IO) {
        loadOnlineSavedPlaylists()
            .filter { AndroidAutoSettings.isEditableOnlinePlaylist(appContext, it) }
            .map { name ->
                val sp = appContext.getSharedPreferences("online_pl_$name", Context.MODE_PRIVATE)
                AutomotiveQuickAddOption(
                    target = AutomotiveQuickAddTarget.Online(name),
                    title = name,
                    subtitle = "Custom online playlist (${sp.all.size} songs)",
                )
            }
    }

    suspend fun getQuickAddOptions(): List<AutomotiveQuickAddOption> = withContext(Dispatchers.IO) {
        getLocalQuickAddOptions() + getOnlineQuickAddOptions()
    }

    suspend fun quickAddMediaItemToConfiguredPlaylist(item: MediaItem?): QuickAddOutcome = withContext(Dispatchers.IO) {
        if (item == null) {
            return@withContext QuickAddOutcome(false, "No song is playing")
        }
        val extras = item.mediaMetadata.extras
        val filePath = extras?.getString(NotificationLikeHelper.EXTRA_FILE_PATH)
        val uriString = extras?.getString(NotificationLikeHelper.EXTRA_URI)
            ?: item.localConfiguration?.uri?.toString()
            ?: ""
        val mediaType = extras?.getString(NotificationLikeHelper.EXTRA_MEDIA_TYPE)
        val isRadio = filePath == LIVE_RADIO_FILE_PATH ||
            mediaType.equals(LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
        if (isRadio) {
            return@withContext QuickAddOutcome(false, "Live radio stations cannot be added to song playlists")
        }
        val isOnlineTrack = NotificationLikeHelper.isOnlineSource(filePath, uriString)
        val config = AndroidAutoSettings.getConfig(appContext)
        val target = config.quickAddTargetForTrack(
            isOnlineTrack = isOnlineTrack,
            isLiveRadio = false,
        ) ?: return@withContext QuickAddOutcome(
            false,
            if (isOnlineTrack) {
                "No online quick add playlist configured"
            } else {
                "No local quick add playlist configured"
            }
        )
        val localSongId = extras?.getLong(NotificationLikeHelper.EXTRA_SONG_ID, 0L)?.takeIf { it > 0L }
            ?: item.mediaId.toLongOrNull()?.takeIf { it > 0L && !isOnlineTrack }
        val originalId = extras?.getString(NotificationLikeHelper.EXTRA_ORIGINAL_ID)?.takeIf { it.isNotBlank() }

        when (target) {
            is AutomotiveQuickAddTarget.Local -> {
                if (isOnlineTrack || localSongId == null) {
                    return@withContext QuickAddOutcome(
                        false,
                        "Choose an online playlist for quick adding online tracks"
                    )
                }
                val playlistDao = db.playlistDao()
                val pl = playlistDao.getAllPlaylists().first().firstOrNull { it.id == target.playlistId }
                    ?: return@withContext QuickAddOutcome(false, "Selected local playlist no longer exists")
                val existingRefs = playlistDao.getPlaylistCrossRefs(target.playlistId).first()
                if (existingRefs.any { it.songId == localSongId }) {
                    return@withContext QuickAddOutcome(true, "Already in ${pl.name}")
                }
                val nextOrder = (existingRefs.maxOfOrNull { it.orderIndex } ?: -1) + 1
                playlistDao.insertPlaylistSongCrossRef(
                    PlaylistSongCrossRef(
                        playlistId = target.playlistId,
                        songId = localSongId,
                        orderIndex = nextOrder,
                    )
                )
                playlistDao.updatePlaylist(pl.copy(songCount = existingRefs.size + 1))
                QuickAddOutcome(true, "Added to ${pl.name}")
            }
            is AutomotiveQuickAddTarget.Online -> {
                val metaPrefs = appContext.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                val knownNames = metaPrefs.getStringSet("names", emptySet()).orEmpty()
                if (target.playlistName !in knownNames) {
                    return@withContext QuickAddOutcome(false, "Selected online playlist no longer exists")
                }
                if (!AndroidAutoSettings.isEditableOnlinePlaylist(appContext, target.playlistName)) {
                    return@withContext QuickAddOutcome(
                        false,
                        "${target.playlistName} is a read-only playlist"
                    )
                }
                val songKey = originalId ?: item.mediaId.ifBlank { uriString }
                if (songKey.isBlank()) {
                    return@withContext QuickAddOutcome(false, "Unable to identify current track")
                }
                val songPrefs = appContext.getSharedPreferences("online_pl_${target.playlistName}", Context.MODE_PRIVATE)
                val title = item.mediaMetadata.title?.toString()?.ifBlank { null } ?: "Unknown"
                val artist = item.mediaMetadata.artist?.toString()?.ifBlank { null } ?: "Unknown Artist"
                val art = extras?.getString(NotificationLikeHelper.EXTRA_ARTWORK)
                    ?: item.mediaMetadata.artworkUri?.toString().orEmpty()
                val obj = JSONObject().apply {
                    put("id", songKey)
                    put("title", title)
                    put("name", title)
                    put("artist", artist)
                    put("imageUrl", art)
                    put("downloadUrl", uriString)
                }
                songPrefs.edit().putString(songKey, obj.toString()).apply()
                QuickAddOutcome(true, "Added to ${target.playlistName}")
            }
        }
    }

    private suspend fun applySongPlaybackPolicy(
        selectedSong: Song,
        contextSongs: List<Song>,
        mode: AutomotiveSongPlaybackMode,
    ): AutomotiveSongQueue {
        val isRadioStream = selectedSong.filePath == LIVE_RADIO_FILE_PATH ||
            selectedSong.mediaType.equals(LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
        if (isRadioStream || mode == AutomotiveSongPlaybackMode.QUEUE) {
            val idx = contextSongs.indexOfFirst { songKey(it) == songKey(selectedSong) }
                .takeIf { it >= 0 } ?: return AutomotiveSongQueue(listOf(selectedSong), 0)
            return AutomotiveSongQueue(contextSongs, idx)
        }
        if (mode == AutomotiveSongPlaybackMode.SINGLE_SONG) {
            return AutomotiveSongQueue(listOf(selectedSong), 0)
        }
        // AutomotiveSongPlaybackMode.RADIO: YouTube automix continuation around selected song
        if (!isOnlineProvider()) {
            return AutomotiveSongQueue(listOf(selectedSong), 0)
        }
        val videoId = resolveYouTubeVideoId(selectedSong)
        val automix = if (videoId != null) {
            runCatching {
                YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()?.items.orEmpty()
                    .map(::youtubeSongItemToSong)
                    .filter { it.originalId != videoId }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val combined = listOf(selectedSong) + automix.take(25)
        return AutomotiveSongQueue(combined, 0)
    }

    private suspend fun resolveYouTubeVideoId(song: Song): String? {
        val existingUriId = SongAudioCacheManager.extractYouTubeVideoId(runCatching { Uri.parse(song.uriString) }.getOrNull())
        if (!existingUriId.isNullOrBlank()) return existingUriId
        val orig = song.originalId?.trim()
        if (!orig.isNullOrBlank() && orig.length == 11 && song.filePath == "ONLINE_LYTRIX") return orig
        val query = "${song.title} ${song.artist}".trim()
        if (query.isBlank()) return null
        return runCatching {
            YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty()
                .filterIsInstance<SongItem>()
                .firstOrNull()
                ?.id
        }.getOrNull()
    }

    private suspend fun searchYouTubeArtistSongs(artistName: String, channelId: String? = null): List<Song> {
        val summary = runCatching { YouTube.search(artistName, YouTube.SearchFilter.FILTER_SONG).getOrNull() }.getOrNull()
        val songs = summary?.items.orEmpty()
            .filterIsInstance<SongItem>()
            .map(::youtubeSongItemToSong)
        val exact = songs.filter {
            (channelId != null && it.channelId == channelId) ||
                it.artist.contains(artistName, ignoreCase = true)
        }
        return exact.ifEmpty { songs }
    }

    private suspend fun findBestPlaylistSongsByName(targetName: String): List<Song> {
        val q = targetName.trim().lowercase(Locale.ROOT)
        AutomotiveAutoPlaylist.entries.firstOrNull {
            it.displayTitle.lowercase(Locale.ROOT).contains(q)
        }?.let { auto ->
            val songs = filterPlayableByNetwork(songsForAutoPlaylist(auto))
            if (songs.isNotEmpty()) return songs
        }
        loadLocalPlaylists().firstOrNull {
            it.name.lowercase(Locale.ROOT).contains(q)
        }?.let { pl ->
            val songs = filterPlayableByNetwork(loadLocalPlaylistSongs(pl.id))
            if (songs.isNotEmpty()) return songs
        }
        loadOnlineSavedPlaylists().firstOrNull {
            it.lowercase(Locale.ROOT).contains(q)
        }?.let { name ->
            val songs = filterPlayableByNetwork(loadOnlinePlaylistSongs(name))
            if (songs.isNotEmpty()) return songs
        }
        if (isOnlineProvider()) {
            val ytPlaylists = runCatching {
                YouTube.search(targetName, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()?.items.orEmpty()
                    .filterIsInstance<PlaylistItem>()
                    .ifEmpty {
                        YouTube.search(targetName, YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST).getOrNull()?.items.orEmpty()
                            .filterIsInstance<PlaylistItem>()
                    }
            }.getOrDefault(emptyList())
            val best = ytPlaylists.firstOrNull()
            if (best != null) {
                val ep = best.playEndpoint ?: WatchEndpoint(playlistId = best.id.removePrefix("VL"))
                val nextSongs = runCatching {
                    YouTube.next(ep).getOrNull()?.items.orEmpty().map(::youtubeSongItemToSong)
                }.getOrDefault(emptyList())
                if (nextSongs.isNotEmpty()) return filterPlayableByNetwork(nextSongs)
            }
        }
        return emptyList()
    }

    private suspend fun resolveCollectionSongsForParent(parentId: String): List<Song> {
        cacheLock.withLock {
            browseQueueCache[parentId]?.let { cached ->
                if (cached.isNotEmpty()) return cached
            }
        }
        AutomotiveMediaIds.parsePinnedPlaylist(parentId)?.let { pinned ->
            return filterPlayableByNetwork(songsForPinnedPlaylist(pinned))
        }
        AutomotiveMediaIds.parseLocalPlaylistId(parentId)?.let { id ->
            return filterPlayableByNetwork(loadLocalPlaylistSongs(id))
        }
        AutomotiveMediaIds.parseOnlinePlaylistName(parentId)?.let { name ->
            return filterPlayableByNetwork(loadOnlinePlaylistSongs(name))
        }
        AutomotiveMediaIds.parseSearchQuery(parentId)?.let { q ->
            return filterPlayableByNetwork(searchSongs(q))
        }
        return filterPlayableByNetwork(songsForCollection(parentId))
    }

    private suspend fun buildTrackBrowseItems(
        parentId: String,
        songs: List<Song>,
        includeShuffleRow: Boolean,
    ): List<MediaItem> {
        if (songs.isEmpty()) return emptyList()
        cacheLock.withLock { browseQueueCache[parentId] = songs }
        val prefix = if (includeShuffleRow) listOf(shuffleItem(parentId)) else emptyList()
        return prefix + songs.mapIndexed { index, song ->
            val nodeId = AutomotiveMediaIds.browseSong(parentId, index, songKey(song))
            toPlayableMediaItem(song = song, overrideMediaId = nodeId)
        }
    }

    private suspend fun buildPinnedPlaylistItems(pins: List<AutomotivePinnedPlaylist>): List<MediaItem> {
        val mode = AndroidAutoSettings.getConfig(appContext).pinnedPlaylistPlaybackMode
        val browsable = mode == AutomotivePinnedPlaylistPlaybackMode.SHOW_TRACKS
        val localMap = loadLocalPlaylists().associateBy { it.id.toString() }
        val onlineSet = loadOnlineSavedPlaylists().toSet()

        return pins.mapNotNull { entry ->
            val (title, subtitle) = when (entry.source) {
                AutomotivePlaylistSource.AUTO -> {
                    val auto = AutomotiveAutoPlaylist.fromId(entry.id) ?: return@mapNotNull null
                    auto.displayTitle to auto.subtitle
                }
                AutomotivePlaylistSource.LOCAL -> {
                    val pl = localMap[entry.id] ?: return@mapNotNull null
                    pl.name to "${pl.songCount} songs"
                }
                AutomotivePlaylistSource.ONLINE_SAVED -> {
                    if (entry.id !in onlineSet) return@mapNotNull null
                    val sp = appContext.getSharedPreferences("online_pl_${entry.id}", Context.MODE_PRIVATE)
                    entry.id to "${sp.all.size} songs"
                }
            }
            val coverOverride = if (entry.source == AutomotivePlaylistSource.ONLINE_SAVED) {
                appContext.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
                    .getString(entry.id, null)
                    ?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            val firstSongArt = if (coverOverride != null) {
                coverOverride
            } else {
                filterPlayableByNetwork(songsForPinnedPlaylist(entry))
                    .firstOrNull { !it.albumArtUriString.isNullOrBlank() }
                    ?.albumArtUriString
            }
            playlistNode(
                mediaId = AutomotiveMediaIds.pinnedPlaylist(entry),
                title = title,
                subtitle = subtitle,
                artworkUri = firstSongArt,
                isBrowsable = browsable,
                isPlayable = !browsable,
            )
        }
    }

    private suspend fun buildAllPlaylistFolders(): List<MediaItem> {
        val localItems = loadLocalPlaylists().map { pl ->
            folder(
                mediaId = AutomotiveMediaIds.localPlaylist(pl.id),
                title = pl.name,
                subtitle = "Local • ${pl.songCount} songs",
                mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        val onlineItems = loadOnlineSavedPlaylists().map { name ->
            val sp = appContext.getSharedPreferences("online_pl_$name", Context.MODE_PRIVATE)
            folder(
                mediaId = AutomotiveMediaIds.onlinePlaylist(name),
                title = name,
                subtitle = "Online • ${sp.all.size} songs",
                mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
                childPlayableStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        return localItems + onlineItems
    }

    private suspend fun songsForPinnedPlaylist(entry: AutomotivePinnedPlaylist): List<Song> =
        when (entry.source) {
            AutomotivePlaylistSource.AUTO -> {
                val auto = AutomotiveAutoPlaylist.fromId(entry.id) ?: return emptyList()
                songsForAutoPlaylist(auto)
            }
            AutomotivePlaylistSource.LOCAL -> {
                val id = entry.id.toLongOrNull() ?: return emptyList()
                loadLocalPlaylistSongs(id)
            }
            AutomotivePlaylistSource.ONLINE_SAVED -> loadOnlinePlaylistSongs(entry.id)
        }

    private suspend fun songsForAutoPlaylist(auto: AutomotiveAutoPlaylist): List<Song> =
        when (auto) {
            AutomotiveAutoPlaylist.LIKED -> loadLikedLocalSongs()
            AutomotiveAutoPlaylist.ONLINE_LIKED -> loadLikedOnlineSongs()
            AutomotiveAutoPlaylist.DOWNLOADED -> loadDownloadedSongs()
            AutomotiveAutoPlaylist.RECENT_HISTORY -> loadRecentHistorySongs()
            AutomotiveAutoPlaylist.LOCAL_SONGS -> loadLocalSongs()
            AutomotiveAutoPlaylist.LIVE_RADIO -> loadLiveRadioSongs()
        }

    private suspend fun songsForCollection(parentId: String): List<Song> =
        when (parentId) {
            AutomotiveMediaIds.HOME -> {
                val mixed = loadRecentHistorySongs().take(12) +
                    loadLikedOnlineSongs().take(12) +
                    loadDownloadedSongs().take(12) +
                    loadLikedLocalSongs().take(12)
                mixed.distinctBy(::songKey)
            }
            AutomotiveMediaIds.RECENT_HISTORY -> loadRecentHistorySongs()
            AutomotiveMediaIds.LIKED_LOCAL -> loadLikedLocalSongs()
            AutomotiveMediaIds.LIKED_ONLINE -> loadLikedOnlineSongs()
            AutomotiveMediaIds.DOWNLOADED -> loadDownloadedSongs()
            AutomotiveMediaIds.LOCAL_SONGS -> loadLocalSongs()
            AutomotiveMediaIds.LIVE_RADIO -> loadLiveRadioSongs()
            else -> emptyList()
        }

    private suspend fun collectOfflineSearchSongs(query: String): List<Song> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        val pool = (loadLocalSongs() + loadDownloadedSongs() + loadLikedOnlineSongs() + loadLiveRadioSongs())
            .distinctBy(::songKey)
        return pool.filter { song ->
            song.title.lowercase(Locale.ROOT).contains(q) ||
                song.artist.lowercase(Locale.ROOT).contains(q) ||
                song.album.lowercase(Locale.ROOT).contains(q)
        }
    }

    private suspend fun findSongByAnyKey(mediaId: String): Song? {
        val pool = loadLocalSongs() +
            loadDownloadedSongs() +
            loadLikedOnlineSongs() +
            loadRecentHistorySongs() +
            loadLiveRadioSongs()
        pool.firstOrNull { it.id.toString() == mediaId || it.originalId == mediaId }?.let { return it }

        cacheLock.withLock {
            browseQueueCache.values.forEach { songs ->
                songs.firstOrNull { it.id.toString() == mediaId || it.originalId == mediaId }?.let { return it }
            }
        }
        return null
    }

    private suspend fun loadLocalSongs(): List<Song> = localSongsLock.withLock {
        val now = System.currentTimeMillis()
        val cached = cachedLocalSongs
        if (cached != null && (now - cachedLocalSongsAtMs) < 10_000L) {
            return@withLock cached
        }
        val scanned = runCatching {
            val whitelistIds = db.whitelistSongDao().getAllWhitelistSongs().map { it.songId }
            val hiddenIds = db.hiddenSongDao().getAllHiddenSongs().first().map { it.songId }.toSet()
            SongScanner(appContext).scanSongs(whitelistIds).filter { it.id !in hiddenIds }
        }.getOrDefault(emptyList())
        cachedLocalSongs = scanned
        cachedLocalSongsAtMs = now
        scanned
    }

    private suspend fun loadLikedLocalSongs(): List<Song> = runCatching {
        val favIds = db.songMetadataDao().getAllFavoriteSongIds().first()
        if (favIds.isEmpty()) return emptyList()
        val byId = loadLocalSongs().associateBy { it.id }
        favIds.mapNotNull { byId[it] }
    }.getOrDefault(emptyList())

    private suspend fun loadLocalPlaylists(): List<PlaylistEntity> = runCatching {
        db.playlistDao().getAllPlaylists().first().sortedBy { it.name.lowercase(Locale.ROOT) }
    }.getOrDefault(emptyList())

    private suspend fun loadLocalPlaylistSongs(playlistId: Long): List<Song> = runCatching {
        val byId = loadLocalSongs().associateBy { it.id }
        val refs = db.playlistDao().getPlaylistCrossRefs(playlistId).first()
        if (refs.isNotEmpty()) {
            refs.sortedBy { it.orderIndex }.mapNotNull { byId[it.songId] }
        } else {
            val pl = db.playlistDao().getAllPlaylists().first().firstOrNull { it.id == playlistId }
            pl?.songIds?.mapNotNull { byId[it] }.orEmpty()
        }
    }.getOrDefault(emptyList())

    private fun loadOnlineSavedPlaylists(): List<String> = runCatching {
        val prefs = appContext.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        prefs.getStringSet("names", emptySet()).orEmpty().sortedBy { it.lowercase(Locale.ROOT) }
    }.getOrDefault(emptyList())

    private fun loadOnlinePlaylistSongs(playlistName: String): List<Song> {
        val sp = appContext.getSharedPreferences("online_pl_$playlistName", Context.MODE_PRIVATE)
        return sp.all.values.mapNotNull { raw ->
            val rawStr = raw?.toString() ?: return@mapNotNull null
            val song = parseStoredSongJson(rawStr, albumLabel = playlistName) ?: return@mapNotNull null
            val orderIdx = runCatching {
                org.json.JSONObject(rawStr).optInt("order_index", Int.MAX_VALUE)
            }.getOrDefault(Int.MAX_VALUE)
            orderIdx to song
        }.sortedWith(
            compareBy<Pair<Int, Song>> { it.first }
                .thenBy { it.second.title.lowercase(Locale.ROOT) },
        ).map { it.second }
    }

    private fun loadLikedOnlineSongs(): List<Song> {
        val prefs = appContext.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        val likedIds = prefs.getStringSet("liked_ids", emptySet()).orEmpty()
        return likedIds.mapNotNull { id ->
            val raw = prefs.getString("song_data_$id", null) ?: return@mapNotNull null
            parseStoredSongJson(raw, fallbackId = id, albumLabel = "Liked Online")
        }
    }

    private fun loadDownloadedSongs(): List<Song> {
        val prefs = appContext.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
        return prefs.all.mapNotNull { (key, value) ->
            val fallbackId = key.removePrefix("song_")
            val song = parseStoredSongJson(value?.toString(), fallbackId = fallbackId, albumLabel = "Downloads")
                ?: return@mapNotNull null
            song.takeIf { it.filePath == "OFFLINE" && it.uriString.startsWith("file://", ignoreCase = true) }
        }
    }

    private suspend fun loadRecentHistorySongs(): List<Song> {
        val online = runCatching {
            db.onlineHistoryDao().getAllOnlineHistory().first()
                .sortedByDescending { it.timestamp }
                .take(40)
                .map { h ->
                    val localFile = DownloadFileHelper.resolveAudioFile(appContext, h.songId, h.title)
                    val isOffline = localFile != null && localFile.exists()
                    val resolvedUri = when {
                        isOffline -> "file://${localFile!!.absolutePath}"
                        h.uriString.startsWith("http", ignoreCase = true) -> h.uriString
                        else -> "https://www.youtube.com/watch?v=${h.songId}"
                    }
                    Song(
                        id = h.songId.hashCode().toLong(),
                        title = h.title,
                        artist = h.artist,
                        album = "Recently Played",
                        duration = h.duration,
                        uriString = resolvedUri,
                        albumArtUriString = h.imageUrl.ifBlank { null },
                        filePath = when {
                            isOffline -> "OFFLINE"
                            h.source.equals("JIOSAAVN", ignoreCase = true) && h.uriString.startsWith("http") -> "ONLINE"
                            else -> "ONLINE_LYTRIX"
                        },
                        originalId = h.songId,
                    )
                }
        }.getOrDefault(emptyList())

        val localById = loadLocalSongs().associateBy { it.id }
        val localRecent = runCatching {
            db.songMetadataDao().getRecentlyPlayedSongIds().first()
                .take(30)
                .mapNotNull { localById[it] }
        }.getOrDefault(emptyList())

        return (online + localRecent).distinctBy(::songKey)
    }

    private suspend fun loadLiveRadioSongs(): List<Song> = runCatching {
        val store = RadioStore(appContext)
        val combined: List<RadioStation> = (store.favorites() + store.customStations() + store.recent())
            .distinctBy { it.uuid }
        combined.map { station ->
            val subtitle = listOfNotNull(
                station.country.takeIf { it.isNotBlank() },
                station.tags.firstOrNull()?.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Live Radio" }
            Song(
                id = station.uuid.hashCode().toLong(),
                title = station.name,
                artist = subtitle,
                album = "Live Radio",
                duration = 0L,
                uriString = station.preferredStreamUrl,
                albumArtUriString = station.faviconUrl.ifBlank { null },
                filePath = LIVE_RADIO_FILE_PATH,
                originalId = station.uuid,
                channelId = station.countryCode.ifBlank { null },
                mediaType = LIVE_RADIO_MEDIA_TYPE,
            )
        }
    }.getOrDefault(emptyList())

    private fun parseStoredSongJson(
        rawJson: String?,
        fallbackId: String? = null,
        albumLabel: String = "Online",
    ): Song? {
        if (rawJson.isNullOrBlank() || !rawJson.trimStart().startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val trackId = obj.optString("id").ifBlank { fallbackId.orEmpty() }.trim()
            if (trackId.isEmpty()) return@runCatching null
            val trackTitle = obj.optString("title").ifBlank { obj.optString("name", "Unknown") }
            val trackArtist = obj.optString("artist").ifBlank { obj.optString("subtitle", "Unknown Artist") }
            val img = obj.optString("imageUrl").ifBlank { obj.optString("image", "") }
            val dlUrl = obj.optString("downloadUrl").ifBlank { obj.optString("url", "") }
            val localFile = DownloadFileHelper.resolveAudioFile(appContext, trackId, trackTitle)
            val isOffline = localFile != null && localFile.exists()
            val localCover = if (isOffline) DownloadFileHelper.resolveCoverFile(appContext, trackId, trackTitle) else null
            val isSaavn = dlUrl.contains("saavn", ignoreCase = true) || img.contains("saavn", ignoreCase = true)
            val resolvedUri = when {
                isOffline -> "file://${localFile!!.absolutePath}"
                dlUrl.startsWith("http", ignoreCase = true) -> dlUrl
                dlUrl.startsWith("yt:") -> "https://www.youtube.com/watch?v=${dlUrl.removePrefix("yt:").trim()}"
                else -> "https://www.youtube.com/watch?v=$trackId"
            }
            val resolvedArt = when {
                localCover != null && localCover.exists() -> "file://${localCover.absolutePath}"
                img.isNotBlank() -> {
                    val normalized = if (img.startsWith("http://", ignoreCase = true)) {
                        "https://" + img.removePrefix("http://")
                    } else img
                    normalized
                }
                !isSaavn && trackId.length == 11 -> "https://i.ytimg.com/vi/$trackId/hqdefault.jpg"
                else -> null
            }
            Song(
                id = trackId.hashCode().toLong(),
                title = trackTitle,
                artist = trackArtist,
                album = albumLabel,
                duration = obj.optLong("duration", 0L),
                uriString = resolvedUri,
                albumArtUriString = resolvedArt,
                filePath = when {
                    isOffline -> "OFFLINE"
                    isSaavn && dlUrl.startsWith("http", ignoreCase = true) -> "ONLINE"
                    else -> "ONLINE_LYTRIX"
                },
                originalId = trackId,
            )
        }.getOrNull()
    }

    private fun youtubeSongItemToSong(item: SongItem): Song {
        val artistText = item.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
        return Song(
            id = item.id.hashCode().toLong(),
            title = item.title,
            artist = artistText,
            album = item.album?.name ?: "YouTube Music",
            duration = (item.duration ?: 0) * 1000L,
            uriString = "https://www.youtube.com/watch?v=${item.id}",
            albumArtUriString = item.thumbnail.takeIf { it.isNotBlank() },
            filePath = "ONLINE_LYTRIX",
            originalId = item.id,
            channelId = item.artists.firstOrNull()?.id,
        )
    }

    private fun filterPlayableByNetwork(songs: List<Song>): List<Song> {
        if (isOnlineProvider()) return songs
        return filterOfflineSongs(songs)
    }

    internal fun toPlayableMediaItem(
        song: Song,
        overrideMediaId: String? = null,
    ): MediaItem {
        val extras = NotificationLikeHelper.buildMetadataExtras(song).apply {
            if (song.mediaType.equals(LIVE_RADIO_MEDIA_TYPE, ignoreCase = true) ||
                song.filePath == LIVE_RADIO_FILE_PATH
            ) {
                putInt(
                    MediaConstants.EXTRAS_KEY_CONTENT_STYLE_SINGLE_ITEM,
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
                )
            }
        }
        val mediaType = when {
            song.mediaType.equals(LIVE_RADIO_MEDIA_TYPE, ignoreCase = true) ||
                song.filePath == LIVE_RADIO_FILE_PATH -> MediaMetadata.MEDIA_TYPE_RADIO_STATION
            else -> MediaMetadata.MEDIA_TYPE_MUSIC
        }
        val customCacheKey = SongAudioCacheManager.customCacheKeyForSong(
            uriString = song.uriString,
            filePath = song.filePath,
            mediaType = song.mediaType,
            songId = song.id,
            originalId = song.originalId,
        )
        return MediaItem.Builder()
            .setMediaId(overrideMediaId ?: song.id.toString())
            .setUri(song.uriString)
            .apply {
                if (!customCacheKey.isNullOrBlank()) setCustomCacheKey(customCacheKey)
            }
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album.takeIf { it.isNotBlank() })
                    .setArtworkUri(song.albumArtUriString?.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .setMediaType(mediaType)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    private fun shuffleItem(parentId: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(AutomotiveMediaIds.shuffleRow(parentId))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Shuffle")
                    .setSubtitle("Play all songs in random order")
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build()
            )
            .build()

    private fun playlistNode(
        mediaId: String,
        title: String,
        subtitle: String?,
        artworkUri: String?,
        isBrowsable: Boolean,
        isPlayable: Boolean,
    ): MediaItem =
        MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setArtworkUri(artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .setMediaType(MediaMetadata.MEDIA_TYPE_PLAYLIST)
                    .setIsBrowsable(isBrowsable)
                    .setIsPlayable(isPlayable)
                    .setExtras(
                        Bundle().apply {
                            putInt(
                                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
                            )
                            putString(
                                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE,
                                "Pinned playlists",
                            )
                        }
                    )
                    .build()
            )
            .build()

    private fun folder(
        mediaId: String,
        title: String,
        subtitle: String? = null,
        mediaType: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
        childPlayableStyle: Int? = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
        childBrowsableStyle: Int? = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
    ): MediaItem =
        MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setMediaType(mediaType)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setExtras(
                        Bundle().apply {
                            childPlayableStyle?.let {
                                putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, it)
                            }
                            childBrowsableStyle?.let {
                                putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, it)
                            }
                        }
                    )
                    .build()
            )
            .build()

    private fun isCollectionMediaId(mediaId: String): Boolean =
        mediaId == AutomotiveMediaIds.HOME ||
            mediaId == AutomotiveMediaIds.RECENT_HISTORY ||
            mediaId == AutomotiveMediaIds.LIKED_LOCAL ||
            mediaId == AutomotiveMediaIds.LIKED_ONLINE ||
            mediaId == AutomotiveMediaIds.DOWNLOADED ||
            mediaId == AutomotiveMediaIds.LOCAL_SONGS ||
            mediaId == AutomotiveMediaIds.LIVE_RADIO ||
            AutomotiveMediaIds.parseLocalPlaylistId(mediaId) != null ||
            AutomotiveMediaIds.parseOnlinePlaylistName(mediaId) != null

    companion object {
        fun songKey(song: Song): String =
            song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()

        fun isOfflinePlayable(song: Song): Boolean {
            if (song.uriString.startsWith("content://", ignoreCase = true)) return true
            if (song.uriString.startsWith("file://", ignoreCase = true)) {
                val path = runCatching { Uri.parse(song.uriString).path }.getOrNull()
                return path != null && File(path).exists()
            }
            val path = song.filePath
            if (!path.isNullOrBlank() &&
                path != "ONLINE" &&
                path != "ONLINE_LYTRIX" &&
                path != LIVE_RADIO_FILE_PATH
            ) {
                return File(path).exists()
            }
            return false
        }

        fun filterOfflineSongs(songs: List<Song>): List<Song> =
            songs.filter(::isOfflinePlayable)

        fun defaultIsNetworkConnected(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
}
