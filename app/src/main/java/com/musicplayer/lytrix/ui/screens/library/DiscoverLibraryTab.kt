package com.musicplayer.lytrix.ui.screens.library

import com.musicplayer.lytrix.ui.enqueueOnlineSongs
import com.musicplayer.lytrix.ui.loadYtPlaylistDetails
import com.musicplayer.lytrix.ui.saveYtPlaylistSilently

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.PodcastEpisode
import com.musicplayer.lytrix.PodcastInfo
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.PodcastDao
import com.musicplayer.lytrix.db.PodcastEntity
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.media.MediaHubCard
import com.musicplayer.lytrix.media.MediaHubKind
import com.musicplayer.lytrix.media.MediaHubSource
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.saavn.JioSaavnLiveRepository
import com.musicplayer.lytrix.saavn.SaavnItemType
import com.musicplayer.lytrix.spotify.SpotifyAuth
import com.musicplayer.lytrix.spotify.SpotifyPreferencesManager
import com.musicplayer.lytrix.spotify.SpotifyRepository
import com.musicplayer.lytrix.storage.SongAudioCacheManager
import com.musicplayer.lytrix.ui.LytrixMediaDetailHero
import com.musicplayer.lytrix.ui.MetroLibraryMediaCollectionScreen
import com.musicplayer.lytrix.ui.screens.album.MetroLibraryPlaylistScreen
import com.musicplayer.lytrix.ui.library.MetroPodcastShowDetailScreen
import com.musicplayer.lytrix.ui.downloadAudiobookSecurely
import com.musicplayer.lytrix.ui.downloadPodcastSecurely
import com.musicplayer.lytrix.ui.downloadSongSecurely
import com.musicplayer.lytrix.ui.downloadSongsBatchSecurely
import com.musicplayer.lytrix.ui.library.MetroAutoPlaylistCard
import com.musicplayer.lytrix.ui.library.MetroChannelRow
import com.musicplayer.lytrix.ui.library.MetroDownloadSortHeader
import com.musicplayer.lytrix.ui.library.MetroEmptyState
import com.musicplayer.lytrix.ui.library.MetroEpisodeRow
import com.musicplayer.lytrix.ui.library.MetroSectionLabel
import com.musicplayer.lytrix.ui.library.MetroShowRow
import com.musicplayer.lytrix.ui.library.MetroSubTabChips
import com.musicplayer.lytrix.ui.performSilentSync
import com.musicplayer.lytrix.ui.playAudiobookWithAd
import com.musicplayer.lytrix.ui.playLytrixPlaylistWithAd
import com.musicplayer.lytrix.ui.playOnlineSongWithAd
import com.musicplayer.lytrix.ui.playPodcastWithAd
import com.musicplayer.lytrix.ui.playUnifiedMediaEpisode
import com.musicplayer.lytrix.ui.toggleMediaHubEpisodeLiked
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private fun isDiscoverSongActive(currentSong: Song?, song: JioSaavnSong): Boolean =
    currentSong != null && (
        currentSong.id.toString() == song.id ||
            currentSong.originalId == song.id ||
            (currentSong.title.equals(song.name, ignoreCase = true) && currentSong.artist.equals(song.artist, ignoreCase = true))
        )

@Composable
fun DiscoverLibraryTab(
    viewModel: PlayerViewModel,
    currentLibraryView: String,
    onLibraryViewChange: (String) -> Unit,
    selectedLibraryFilter: DiscoverLibraryFilter?,
    onSelectLibraryFilter: (DiscoverLibraryFilter?) -> Unit,
    librarySpotifyOnly: Boolean,
    onLibrarySpotifyOnlyChange: (Boolean) -> Unit,
    isLibrarySearchActive: Boolean,
    onLibrarySearchActiveChange: (Boolean) -> Unit,
    librarySearchQuery: String,
    onLibrarySearchQueryChange: (String) -> Unit,
    selectedPlaylistName: String,
    onSelectedPlaylistNameChange: (String) -> Unit,
    refreshTriggerLocal: Int,
    onRefresh: () -> Unit,
    bgColor: Color,
    onBgColor: Color,
    cardBgColor: Color,
    accentColor: Color,
    bottomListPadding: Dp,
    nestedScrollConnection: NestedScrollConnection,
    topBarContent: @Composable () -> Unit = {},
    onShowCreatePlaylistDialog: () -> Unit,
    onShowCreateShowsPlaylistDialog: () -> Unit,
    onOpenSongSheet: (JioSaavnSong) -> Unit,
    onOpenPodcastSheet: (PodcastEpisode) -> Unit,
    onOpenMediaHubSheet: (MediaHubCard, List<MediaHubCard>) -> Unit,
    onNavigateToArtist: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    val podcastDaoLocal = remember { AppDatabase.getDatabase(context).podcastDao() }
    val downloadedPodcastsLocal by podcastDaoLocal.getAllDownloadedPodcasts().collectAsState(initial = emptyList())
    val podcastLikedPrefsLocal = context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
    val audiobookLikedPrefsLocal = context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)

    val spotifyPrefManager = remember { SpotifyPreferencesManager(context) }
    val isSpotifyLoggedIn by spotifyPrefManager.isActiveFlow.collectAsState(initial = false)
    val spotifyPlaylistsEnabled by spotifyPrefManager.playlistsEnabled.collectAsState(initial = true)
    val isSpotifyAvailable = isSpotifyLoggedIn && spotifyPlaylistsEnabled
    val ytmSyncVersion by com.musicplayer.lytrix.sync.YoutubeSyncManager.syncVersion.collectAsState()

    LaunchedEffect(ytmSyncVersion) {
        if (ytmSyncVersion > 0L) {
            onRefresh()
        }
    }

    LaunchedEffect(isSpotifyAvailable) {
        if (isSpotifyAvailable) {
            withContext(Dispatchers.IO) {
                SpotifyRepository.syncAll(context)
            }
            onRefresh()
        }
    }

    LaunchedEffect(Unit) {
        if (com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie()) {
            withContext(Dispatchers.IO) {
                com.musicplayer.lytrix.sync.YoutubeSyncManager.syncAll(
                    context = context,
                    force = false,
                    ttlMillis = com.musicplayer.lytrix.sync.YoutubeSyncManager.FOREGROUND_REFRESH_TTL_MILLIS,
                )
            }
            onRefresh()
        }
    }

    // Auto-refresh Library UI immediately whenever likes/playlists/albums/podcasts/artists change anywhere in the app
    DisposableEffect(context) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val refreshRunnable = Runnable { onRefresh() }
        val watchedPrefs = listOf(
            "online_liked_songs",
            "online_liked_podcasts",
            "online_liked_audiobooks",
            "online_playlists_meta",
            "online_albums_meta",
            "online_podcasts_meta",
            "online_audiobooks_meta",
            "online_shows_playlists_meta",
            "playlist_source",
            "playlist_covers",
            "subscribed_artists_prefs",
            "subscribed_podcast_channels_prefs",
            "subscribed_audiobook_authors_prefs",
            "spotify_liked_songs_cache",
        ).map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            mainHandler.removeCallbacks(refreshRunnable)
            mainHandler.postDelayed(refreshRunnable, 80L)
        }
        watchedPrefs.forEach { it.registerOnSharedPreferenceChangeListener(listener) }
        onDispose {
            mainHandler.removeCallbacks(refreshRunnable)
            watchedPrefs.forEach { it.unregisterOnSharedPreferenceChangeListener(listener) }
        }
    }

    var isPullRefreshing by remember { mutableStateOf(false) }
    val triggerPullRefresh: () -> Unit = {
        if (!isPullRefreshing) {
            isPullRefreshing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        if (com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie()) {
                            runCatching {
                                com.musicplayer.lytrix.sync.YoutubeSyncManager.syncAll(
                                    context = context,
                                    force = true,
                                )
                            }
                        }
                        if (isSpotifyAvailable) {
                            runCatching { SpotifyRepository.syncAll(context) }
                        }
                    }
                    onRefresh()
                } finally {
                    isPullRefreshing = false
                }
            }
        }
    }

    val likedPrefsLocal = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
    val likedSongsLocal = remember(likedPrefsLocal.getStringSet("liked_ids", emptySet()), refreshTriggerLocal) {
        (likedPrefsLocal.getStringSet("liked_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
            val json = likedPrefsLocal.getString("song_data_$id", null) ?: return@mapNotNull null
            try {
                val obj = JSONObject(json)
                JioSaavnSong(
                    id = obj.optString("id", ""),
                    name = obj.optString("name", "Unknown"),
                    artist = obj.optString("artist", "Unknown Artist"),
                    imageUrl = obj.optString("imageUrl", ""),
                    downloadUrl = obj.optString("downloadUrl", ""),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    val likedPodcastsListLocal = remember(podcastLikedPrefsLocal.getStringSet("liked_ids", emptySet()), refreshTriggerLocal) {
        (podcastLikedPrefsLocal.getStringSet("liked_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
            val json = podcastLikedPrefsLocal.getString("song_data_$id", null)
                ?: podcastLikedPrefsLocal.getString("podcast_data_$id", null)
                ?: return@mapNotNull null
            try {
                val obj = JSONObject(json)
                PodcastEpisode(
                    id = obj.optString("id", id),
                    title_original = obj.optString("title_original").ifBlank { obj.optString("title", obj.optString("name", "Unknown")) },
                    audio = obj.optString("audio").ifBlank { obj.optString("url", obj.optString("downloadUrl", "")) },
                    image = obj.optString("image").ifBlank { obj.optString("imageUrl", obj.optString("image_url", "")) },
                    audio_length_sec = obj.optInt("audio_length_sec", 0),
                    podcast = PodcastInfo(
                        publisher_original = obj.optString("publisher").ifBlank { obj.optString("artist", obj.optString("subtitle", "Unknown")) },
                        channelId = obj.optString("channelId", null),
                    ),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    val likedAudiobooksListLocal = remember(audiobookLikedPrefsLocal.getStringSet("liked_ids", emptySet()), refreshTriggerLocal) {
        (audiobookLikedPrefsLocal.getStringSet("liked_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
            val json = audiobookLikedPrefsLocal.getString("song_data_$id", null)
                ?: audiobookLikedPrefsLocal.getString("audiobook_data_$id", null)
                ?: return@mapNotNull null
            try {
                val obj = JSONObject(json)
                PodcastEpisode(
                    id = obj.optString("id", id),
                    title_original = obj.optString("title_original").ifBlank { obj.optString("title", obj.optString("name", "Unknown")) },
                    audio = obj.optString("audio").ifBlank { obj.optString("url", obj.optString("downloadUrl", "")) },
                    image = obj.optString("image").ifBlank { obj.optString("imageUrl", obj.optString("image_url", "")) },
                    audio_length_sec = obj.optInt("audio_length_sec", 0),
                    podcast = PodcastInfo(
                        publisher_original = obj.optString("publisher").ifBlank { obj.optString("artist", obj.optString("subtitle", "Unknown")) },
                        channelId = obj.optString("channelId", null),
                    ),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    val downloadedSongsLocal = remember(currentLibraryView, refreshTriggerLocal) {
        val prefs = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
        prefs.all.mapNotNull { (key, value) ->
            try {
                val jsonStr = value.toString()
                if (jsonStr.startsWith("{")) {
                    val obj = JSONObject(jsonStr)
                    JioSaavnSong(
                        id = obj.optString("id", key),
                        name = obj.optString("name", "Unknown"),
                        artist = obj.optString("artist", "Unknown"),
                        imageUrl = obj.optString("imageUrl", ""),
                        downloadUrl = obj.optString("downloadUrl", ""),
                    )
                } else null
            } catch (_: Exception) {
                null
            }
        }
    }

    val downloadedAudiobooksLocal = remember(currentLibraryView, refreshTriggerLocal) {
        val prefs = context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE)
        prefs.all.mapNotNull { (key, value) ->
            try {
                val jsonStr = value.toString()
                if (jsonStr.startsWith("{")) {
                    val obj = JSONObject(jsonStr)
                    PodcastEpisode(
                        id = obj.optString("id", key.replace("audiobook_", "")),
                        title_original = obj.optString("title_original", "Unknown"),
                        audio = obj.optString("audio", ""),
                        image = obj.optString("image", ""),
                        audio_length_sec = 0,
                        podcast = PodcastInfo(obj.optString("publisher", "Unknown")),
                    )
                } else null
            } catch (_: Exception) {
                null
            }
        }.distinctBy { it.title_original }
    }

    val plPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
    val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
    val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
    val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
    val idPrefsMain = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
    val pinnedPrefs = context.getSharedPreferences("pinned_playlists", Context.MODE_PRIVATE)

    fun detectCollectionSource(name: String, songsPrefs: SharedPreferences, isAlbum: Boolean): String {
        val explicit = sourcePrefs.getString(name, null)?.trim().orEmpty()
        if (explicit.equals("Spotify", ignoreCase = true)) return "Spotify"
        if (explicit.contains("YouTube", ignoreCase = true)) return "YouTube"
        if (explicit.equals("JioSaavn", ignoreCase = true)) return "JioSaavn"
        if (explicit.equals("Custom", ignoreCase = true)) return "Custom"
        val savedId = idPrefsMain.getString(name, null)?.trim().orEmpty()
        if (savedId.startsWith("saavn_", ignoreCase = true)) return "JioSaavn"
        if (savedId.isNotEmpty()) return "YouTube"
        val firstRaw = songsPrefs.all.values.firstOrNull()?.toString().orEmpty()
        if (firstRaw.contains("saavncdn", ignoreCase = true)) return "JioSaavn"
        if (isAlbum) return "YouTube"
        return "Custom"
    }

    val allPlaylistData = remember(plPrefs.getStringSet("names", emptySet()), refreshTriggerLocal) {
        val names = plPrefs.getStringSet("names", emptySet())
            ?.filterNot { it.equals("Liked Songs", ignoreCase = true) }
            ?.toList()
            ?: emptyList()
        names.map { plName ->
            val plSongsPrefs = context.getSharedPreferences("online_pl_$plName", Context.MODE_PRIVATE)
            val customCover = coverPrefs.getString(plName, null)
            val plSource = detectCollectionSource(plName, plSongsPrefs, isAlbum = false)
            val time = timePrefs.getLong(plName, 0L)
            var firstThumb = ""
            if (plSongsPrefs.all.isNotEmpty()) {
                try {
                    firstThumb = JSONObject(plSongsPrefs.all.values.firstOrNull()?.toString() ?: "").optString("imageUrl", "")
                } catch (_: Exception) {}
            }
            val storedCount = plPrefs.getInt("count_$plName", -1)
            val isSpotify = plSource.equals("Spotify", ignoreCase = true)
            val isSessionSynced = SpotifyRepository.isPlaylistSyncedInSession(plName)
            val finalCount = when {
                isSpotify && !isSessionSynced && plSongsPrefs.all.isEmpty() -> -1
                plSongsPrefs.all.isNotEmpty() -> plSongsPrefs.all.size
                storedCount > 0 -> storedCount
                else -> 0
            }
            mapOf("name" to plName, "cover" to (customCover ?: firstThumb), "count" to finalCount, "source" to plSource, "time" to time)
        }
    }

    val albumPrefsLocal = context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
    val allAlbumDataLocal = remember(albumPrefsLocal.getStringSet("names", emptySet()), refreshTriggerLocal) {
        val names = albumPrefsLocal.getStringSet("names", emptySet())?.toList() ?: emptyList()
        names.map { albumName ->
            val albumSongsPrefs = context.getSharedPreferences("online_album_$albumName", Context.MODE_PRIVATE)
            val customCover = coverPrefs.getString(albumName, null)
            val albSource = detectCollectionSource(albumName, albumSongsPrefs, isAlbum = true)
            val time = timePrefs.getLong(albumName, 0L)
            var firstThumb = ""
            if (albumSongsPrefs.all.isNotEmpty()) {
                try {
                    firstThumb = JSONObject(albumSongsPrefs.all.values.firstOrNull()?.toString() ?: "").optString("imageUrl", "")
                } catch (_: Exception) {}
            }
            val storedCount = albumPrefsLocal.getInt("count_$albumName", plPrefs.getInt("count_$albumName", -1))
            val finalCount = when {
                albumSongsPrefs.all.isNotEmpty() -> albumSongsPrefs.all.size
                storedCount > 0 -> storedCount
                else -> 0
            }
            mapOf("name" to albumName, "cover" to (customCover ?: firstThumb), "count" to finalCount, "source" to albSource, "time" to time)
        }
    }

    val subscribedArtistsLocal = remember(refreshTriggerLocal) {
        val prefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        (prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
            val json = prefs.getString("artist_data_$id", null) ?: return@mapNotNull null
            try {
                val obj = JSONObject(json)
                ArtistItem(
                    id = obj.optString("id", ""),
                    title = obj.optString("name", "Unknown"),
                    thumbnail = obj.optString("thumbnail", ""),
                    thumbnailWidth = null,
                    thumbnailHeight = null,
                    channelId = null,
                    shuffleEndpoint = null,
                    radioEndpoint = null,
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    var currentMediaType by remember { mutableStateOf("MUSIC") }
    var currentSubTab by remember { mutableStateOf("PLAYLISTS") }
    var librarySort by rememberSaveable { mutableStateOf(DiscoverLibrarySort.RECENT) }
    var librarySortAscending by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selectedLibraryFilter) {
        currentMediaType = if (selectedLibraryFilter == DiscoverLibraryFilter.SHOWS) "SHOWS" else "MUSIC"
        currentSubTab = when (selectedLibraryFilter) {
            DiscoverLibraryFilter.ALBUMS -> "ALBUMS"
            DiscoverLibraryFilter.SONGS -> "SONGS"
            DiscoverLibraryFilter.ARTISTS -> "ARTISTS"
            else -> "PLAYLISTS"
        }
        if (selectedLibraryFilter == DiscoverLibraryFilter.SHOWS && librarySpotifyOnly) {
            onLibrarySpotifyOnlyChange(false)
        }
        if (!librarySort.isAvailableFor(selectedLibraryFilter)) {
            librarySort = DiscoverLibrarySort.RECENT
        }
    }

    var isGridView by rememberSaveable { mutableStateOf(true) }
    var songsToCopyToCustomPlaylist by remember { mutableStateOf<List<JioSaavnSong>?>(null) }
    var showOuterRenameDialog by remember { mutableStateOf(false) }
    var showOuterDeleteWarning by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf("") }
    var playlistToDelete by remember { mutableStateOf("") }
    var songFilter by remember { mutableStateOf("All Songs") }
    var artistFilter by remember { mutableStateOf("Subscribed") }

    val autoPodcastTitles = remember { setOf("new episodes", "episodes for later", "continue listening", "books for later") }
    val podcastPrefsLocal = context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
    val audiobookPrefsLocal = context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE)

    LaunchedEffect(Unit) {
        val rawPodcastNames = podcastPrefsLocal.getStringSet("names", emptySet()) ?: emptySet()
        val poisonedPods = rawPodcastNames.filter { it.trim().lowercase() in autoPodcastTitles }
        if (poisonedPods.isNotEmpty()) {
            val cleaned = rawPodcastNames.toMutableSet().apply { removeAll(poisonedPods.toSet()) }
            podcastPrefsLocal.edit().putStringSet("names", cleaned).commit()
        }
        val rawAbNames = audiobookPrefsLocal.getStringSet("names", emptySet()) ?: emptySet()
        val poisonedAbs = rawAbNames.filter { it.trim().lowercase() in autoPodcastTitles }
        if (poisonedAbs.isNotEmpty()) {
            val cleaned = rawAbNames.toMutableSet().apply { removeAll(poisonedAbs.toSet()) }
            audiobookPrefsLocal.edit().putStringSet("names", cleaned).commit()
        }
        val podChanPrefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
        val subChanIds = podChanPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
        val poisonedChans = subChanIds.filter { id ->
            val json = podChanPrefs.getString("channel_data_$id", null)
            val name = try { JSONObject(json ?: "{}").optString("name", "") } catch (_: Exception) { "" }
            name.trim().lowercase() in autoPodcastTitles || id.trim().lowercase() in autoPodcastTitles
        }
        if (poisonedChans.isNotEmpty()) {
            val cleanChanIds = subChanIds.toMutableSet().apply { removeAll(poisonedChans.toSet()) }
            val editor = podChanPrefs.edit().putStringSet("subscribed_ids", cleanChanIds)
            poisonedChans.forEach { editor.remove("channel_data_$it") }
            editor.commit()
        }
    }

    val allPodcastDataLocal = remember(podcastPrefsLocal.getStringSet("names", emptySet()), refreshTriggerLocal) {
        val names = podcastPrefsLocal.getStringSet("names", emptySet())?.toList() ?: emptyList()
        names.filter { it.trim().lowercase() !in autoPodcastTitles }.map { podName ->
            val podSongsPrefs = context.getSharedPreferences("online_podcast_$podName", Context.MODE_PRIVATE)
            val customCover = coverPrefs.getString(podName, null)
            val time = timePrefs.getLong(podName, 0L)
            val src = sourcePrefs.getString(podName, "Podcast") ?: "Podcast"
            var firstThumb = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745"
            if (podSongsPrefs.all.isNotEmpty()) {
                try {
                    firstThumb = JSONObject(podSongsPrefs.all.values.firstOrNull()?.toString() ?: "").optString("imageUrl", firstThumb)
                } catch (_: Exception) {}
            }
            val storedCount = podcastPrefsLocal.getInt("count_$podName", -1)
            val finalCount = if (storedCount != -1) storedCount else podSongsPrefs.all.size
            mapOf("name" to podName, "cover" to (customCover ?: firstThumb), "count" to finalCount, "time" to time, "source" to src)
        }
    }

    val allAudiobookDataLocal = remember(audiobookPrefsLocal.getStringSet("names", emptySet()), refreshTriggerLocal) {
        val names = audiobookPrefsLocal.getStringSet("names", emptySet())?.toList() ?: emptyList()
        names.filter { it.trim().lowercase() !in autoPodcastTitles }.map { abName ->
            val abSongsPrefs = context.getSharedPreferences("online_ab_$abName", Context.MODE_PRIVATE)
            val customCover = coverPrefs.getString(abName, null)
            val time = timePrefs.getLong(abName, 0L)
            val src = sourcePrefs.getString(abName, "Audiobook") ?: "Audiobook"
            var firstThumb = "https://images.unsplash.com/photo-1512820790803-83ca734da794"
            if (abSongsPrefs.all.isNotEmpty()) {
                try {
                    firstThumb = JSONObject(abSongsPrefs.all.values.firstOrNull()?.toString() ?: "").optString("imageUrl", firstThumb)
                } catch (_: Exception) {}
            }
            val storedCount = audiobookPrefsLocal.getInt("count_$abName", -1)
            val finalCount = if (storedCount != -1) storedCount else abSongsPrefs.all.size
            mapOf("name" to abName, "cover" to (customCover ?: firstThumb), "count" to finalCount, "time" to time, "source" to src)
        }
    }

    var podcastSubTab by remember { mutableStateOf("Episodes") }
    var podcastDownloadSort by remember { mutableStateOf("Date Added") }
    var podcastDownloadDescending by remember { mutableStateOf(true) }
    var audiobookDownloadSort by remember { mutableStateOf("Date Added") }
    var audiobookDownloadDescending by remember { mutableStateOf(true) }

    if (currentLibraryView == "MAIN") {
        val density = LocalDensity.current
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val defaultHeaderHeight = statusBarTop + (if (isLandscape) 54.dp else 62.dp) + 98.dp
        var measuredHeaderHeightPx by remember { mutableFloatStateOf(0f) }
        val headerHeightDp by remember(defaultHeaderHeight, density) {
            derivedStateOf {
                if (measuredHeaderHeightPx > 0f) with(density) { measuredHeaderHeightPx.toDp() }
                else defaultHeaderHeight
            }
        }
        val currentHeaderMaxCollapsePx by rememberUpdatedState(
            if (measuredHeaderHeightPx > 0f) measuredHeaderHeightPx else with(density) { defaultHeaderHeight.toPx() }
        )
        var libraryHeaderOffsetPx by remember { mutableFloatStateOf(0f) }
        val libraryHeaderCollapseFraction by remember {
            derivedStateOf {
                val maxCollapse = currentHeaderMaxCollapsePx
                if (maxCollapse > 0f) (-libraryHeaderOffsetPx / maxCollapse).coerceIn(0f, 1f) else 0f
            }
        }
        val libraryNestedScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    val maxCollapse = currentHeaderMaxCollapsePx
                    if (maxCollapse > 0f && dy != 0f) {
                        libraryHeaderOffsetPx = (libraryHeaderOffsetPx + dy).coerceIn(-maxCollapse, 0f)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 0f) {
                        val maxCollapse = currentHeaderMaxCollapsePx
                        if (maxCollapse > 0f) {
                            libraryHeaderOffsetPx = (libraryHeaderOffsetPx + available.y).coerceIn(-maxCollapse, 0f)
                        }
                    }
                    return Offset.Zero
                }
            }
        }
        LaunchedEffect(selectedLibraryFilter, podcastSubTab, isLibrarySearchActive, librarySpotifyOnly) {
            libraryHeaderOffsetPx = 0f
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            val autoPlaylistFilterSet = setOf("new episodes", "episodes for later", "continue listening", "books for later")
            val podcastChannels = remember(refreshTriggerLocal) {
                val podcastChannelPrefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
                (podcastChannelPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
                    val json = podcastChannelPrefs.getString("channel_data_$id", null) ?: return@mapNotNull null
                    try {
                        val obj = JSONObject(json)
                        val cName = obj.optString("name", "Unknown Channel")
                        if (cName.trim().lowercase() !in autoPlaylistFilterSet) {
                            mapOf("name" to cName, "cover" to obj.optString("thumbnail", ""), "id" to id)
                        } else null
                    } catch (_: Exception) {
                        null
                    }
                }.distinctBy { (it["name"] as? String)?.trim()?.lowercase() }
            }

            val sortedPodcastDl = remember(downloadedPodcastsLocal, podcastDownloadSort, podcastDownloadDescending) {
                val sorted = when (podcastDownloadSort) {
                    "Name" -> downloadedPodcastsLocal.sortedBy { it.title.lowercase() }
                    "Artist" -> downloadedPodcastsLocal.sortedBy { it.publisher.lowercase() }
                    else -> downloadedPodcastsLocal.sortedBy { it.addedTime }
                }
                if (podcastDownloadDescending) sorted.reversed() else sorted
            }

            val audiobookAuthors = remember(allAudiobookDataLocal, refreshTriggerLocal) {
                val authorPrefs = context.getSharedPreferences("subscribed_audiobook_authors_prefs", Context.MODE_PRIVATE)
                val fromSubscribed = (authorPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).mapNotNull { id ->
                    val json = authorPrefs.getString("author_data_$id", null) ?: return@mapNotNull null
                    try {
                        val obj = JSONObject(json)
                        val aName = obj.optString("name", "Unknown Author")
                        if (aName.trim().lowercase() !in autoPlaylistFilterSet) {
                            mapOf("name" to aName, "cover" to obj.optString("thumbnail", ""), "id" to id)
                        } else null
                    } catch (_: Exception) {
                        null
                    }
                }
                val fromPlaylists = allAudiobookDataLocal.mapNotNull { data ->
                    val src = data["source"] as? String
                    val cover = data["cover"] as? String
                    if (!src.isNullOrBlank() && src != "Audiobook") {
                        mapOf("name" to src, "cover" to cover, "id" to src)
                    } else null
                }
                (fromSubscribed + fromPlaylists).distinctBy { (it["name"] as? String)?.trim()?.lowercase() }
            }

            val sortedAudiobookDl = remember(downloadedAudiobooksLocal, audiobookDownloadSort, audiobookDownloadDescending) {
                val sorted = when (audiobookDownloadSort) {
                    "Name" -> downloadedAudiobooksLocal.sortedBy { it.title_original.lowercase() }
                    "Artist" -> downloadedAudiobooksLocal.sortedBy { it.podcast.publisher_original.lowercase() }
                    else -> downloadedAudiobooksLocal
                }
                if (audiobookDownloadDescending) sorted.reversed() else sorted
            }

            // Full-bleed scrollable content underneath the collapsing Library header
            if (selectedLibraryFilter != DiscoverLibraryFilter.SHOWS) {
                val effectiveSpotifyOnly = librarySpotifyOnly && isSpotifyAvailable
                val pinnedPlaylists = pinnedPrefs.getStringSet("names", emptySet()) ?: emptySet()
                val spotifyLikedSongs = if (isSpotifyAvailable) {
                    SpotifyRepository.getCachedLikedSongs(context)
                } else {
                    emptyList()
                }
                val playedPrefsMain = remember { context.getSharedPreferences("playlist_last_played", Context.MODE_PRIVATE) }
                val playlistEntries = remember(allPlaylistData, pinnedPlaylists, librarySearchQuery, effectiveSpotifyOnly, librarySort, librarySortAscending, refreshTriggerLocal) {
                    val mapped = allPlaylistData.map { plData ->
                        val plName = plData["name"] as String
                        DiscoverCollectionEntry(
                            name = plName,
                            coverUrl = plData["cover"] as String,
                            count = plData["count"] as Int,
                            source = plData["source"] as String,
                            addedTimeMs = plData["time"] as Long,
                            isAlbum = false,
                            isPinned = pinnedPlaylists.contains(plName),
                            lastPlayedTimeMs = playedPrefsMain.getLong(plName, 0L),
                        )
                    }
                    DiscoverLibraryMath.filterAndSortCollections(
                        items = mapped,
                        query = librarySearchQuery,
                        spotifyOnly = effectiveSpotifyOnly,
                        sort = librarySort,
                        ascending = librarySortAscending,
                    )
                }
                val albumEntries = remember(allAlbumDataLocal, librarySearchQuery, effectiveSpotifyOnly, librarySort, librarySortAscending, refreshTriggerLocal) {
                    val mapped = allAlbumDataLocal.map { plData ->
                        val plName = plData["name"] as String
                        DiscoverCollectionEntry(
                            name = plName,
                            coverUrl = plData["cover"] as String,
                            count = plData["count"] as Int,
                            source = (plData["source"] as? String) ?: "YouTube",
                            addedTimeMs = plData["time"] as Long,
                            isAlbum = true,
                            isPinned = false,
                            lastPlayedTimeMs = playedPrefsMain.getLong(plName, 0L),
                        )
                    }
                    DiscoverLibraryMath.filterAndSortCollections(
                        items = mapped,
                        query = librarySearchQuery,
                        spotifyOnly = effectiveSpotifyOnly,
                        sort = librarySort,
                        ascending = librarySortAscending,
                    )
                }
                val artistSummaries = remember(subscribedArtistsLocal) {
                    subscribedArtistsLocal.map {
                        DiscoverArtistSummary(id = it.id, title = it.title, thumbnail = it.thumbnail ?: "")
                    }
                }
                val spotifyArtistSummaries = remember(isSpotifyAvailable, refreshTriggerLocal) {
                    if (!isSpotifyAvailable) {
                        emptyList()
                    } else {
                        SpotifyRepository.getCachedFollowedArtists(context).map {
                            DiscoverArtistSummary(id = it.id, title = it.name, thumbnail = it.coverUrl, isSpotify = true)
                        }
                    }
                }
                val libraryPullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
                androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                    isRefreshing = isPullRefreshing,
                    onRefresh = triggerPullRefresh,
                    state = libraryPullState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                            state = libraryPullState,
                            isRefreshing = isPullRefreshing,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = headerHeightDp),
                        )
                    },
                ) {
                DiscoverLibraryMusicGrid(
                    selectedFilter = selectedLibraryFilter,
                    isGridView = isGridView,
                    isSpotifyAvailable = isSpotifyAvailable,
                    effectiveSpotifyOnly = effectiveSpotifyOnly,
                    searchQuery = librarySearchQuery,
                    sort = librarySort,
                    sortAscending = librarySortAscending,
                    songFilter = songFilter,
                    artistFilter = artistFilter,
                    playlistEntries = playlistEntries,
                    albumEntries = albumEntries,
                    subscribedArtists = artistSummaries,
                    spotifyFollowedArtists = spotifyArtistSummaries,
                    likedSongs = likedSongsLocal,
                    downloadedSongs = downloadedSongsLocal,
                    spotifyLikedSongs = spotifyLikedSongs,
                    topContentPadding = headerHeightDp,
                    bottomListPadding = bottomListPadding,
                    nestedScrollConnection = libraryNestedScrollConnection,
                    onOpenAutoSongs = { targetFilter ->
                            songFilter = targetFilter
                            onSelectLibraryFilter(DiscoverLibraryFilter.SONGS)
                        },
                        onOpenSpecialAutoView = { targetView ->
                            onLibraryViewChange(targetView)
                        },
                        onCopySpotifyLikedToPlaylist = {
                            if (spotifyLikedSongs.isNotEmpty()) {
                                songsToCopyToCustomPlaylist = spotifyLikedSongs
                            }
                        },
                        onOpenCollection = { name, type ->
                            onSelectedPlaylistNameChange(name)
                            viewModel.ytPlaylistType.value = type
                            onLibraryViewChange("PLAYLIST_DETAIL")
                        },
                        onRenameCollection = { name, type ->
                            playlistToRename = name
                            viewModel.ytPlaylistType.value = type
                            showOuterRenameDialog = true
                        },
                        onDeleteCollection = { name, type ->
                            playlistToDelete = name
                            viewModel.ytPlaylistType.value = type
                            showOuterDeleteWarning = true
                        },
                        onPinPlaylist = { name ->
                            val set = pinnedPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                            if (set.contains(name)) set.remove(name) else set.add(name)
                            pinnedPrefs.edit().putStringSet("names", set).apply()
                            onRefresh()
                        },
                        onCopyPlaylistTracks = { name, colType, srcName ->
                            val prefPrefix = if (colType.equals("Album", true)) "online_album_" else "online_pl_"
                            val srcPrefs = context.getSharedPreferences("$prefPrefix$name", Context.MODE_PRIVATE)
                            val cachedTracks = loadOrderedSongsFromPlaylistPrefs(srcPrefs)
                            if (cachedTracks.isNotEmpty()) {
                                songsToCopyToCustomPlaylist = cachedTracks
                            } else {
                                val savedId = idPrefsMain.getString(name, null)
                                if (!savedId.isNullOrBlank() && srcName.equals("Spotify", true)) {
                                    Toast.makeText(context, "Loading Spotify tracks...", Toast.LENGTH_SHORT).show()
                                    scope.launch(Dispatchers.IO) {
                                        val fetched = if (colType.equals("Album", true) || savedId.startsWith("spotify_album_")) {
                                            SpotifyRepository.fetchAlbumTracks(context, savedId, name)
                                        } else {
                                            SpotifyRepository.fetchPlaylistTracks(context, savedId, name)
                                        }
                                        withContext(Dispatchers.Main) {
                                            if (fetched.isNotEmpty()) {
                                                onRefresh()
                                                songsToCopyToCustomPlaylist = fetched
                                            } else {
                                                Toast.makeText(context, "Could not load Spotify tracks", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, "Open collection once to load tracks first", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onSpotifyCollectionAction = { name, isAlbumEntry, action ->
                            val savedId = idPrefsMain.getString(name, null).orEmpty()
                            val prefPrefix = if (isAlbumEntry) "online_album_" else "online_pl_"
                            scope.launch(Dispatchers.IO) {
                                val prefTracks = loadOrderedSongsFromPlaylistPrefs(
                                    context.getSharedPreferences("$prefPrefix$name", Context.MODE_PRIVATE),
                                )
                                val tracks = prefTracks.ifEmpty {
                                    if (savedId.isBlank()) emptyList()
                                    else if (isAlbumEntry || savedId.startsWith("spotify_album_")) {
                                        SpotifyRepository.fetchRemoteAlbumDetails(context, savedId, name).tracks
                                    } else {
                                        SpotifyRepository.fetchRemotePlaylistDetails(context, savedId, name).tracks
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    if (tracks.isEmpty()) {
                                        Toast.makeText(context, "No playable tracks found", Toast.LENGTH_SHORT).show()
                                        return@withContext
                                    }
                                    when (action) {
                                        "PLAY" -> {
                                            SpotifyRepository.recordCollectionPlayed(context, name)
                                            onRefresh()
                                            viewModel.playOnlineSongWithAd(context, tracks.first(), tracks)
                                        }
                                        "SHUFFLE" -> {
                                            SpotifyRepository.recordCollectionPlayed(context, name)
                                            onRefresh()
                                            val shuffled = tracks.shuffled()
                                            viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled, isShuffle = true)
                                        }
                                        "NEXT" -> viewModel.enqueueOnlineSongs(context, tracks, playNext = true)
                                        "QUEUE" -> viewModel.enqueueOnlineSongs(context, tracks, playNext = false)
                                    }
                                }
                            }
                        },
                        onSelectSongFilter = { songFilter = it },
                        onPlaySongs = { song, list ->
                            viewModel.playOnlineSongWithAd(context, song, list)
                        },
                        onCopySongsToPlaylist = { songs ->
                            songsToCopyToCustomPlaylist = songs
                        },
                        onSelectArtistFilter = { artistFilter = it },
                        onOpenArtist = { artistName ->
                            val spArtist = spotifyArtistSummaries.firstOrNull {
                                it.title.equals(artistName, ignoreCase = true) && it.id.isNotBlank()
                            }
                            if (spArtist != null && isSpotifyAvailable) {
                                viewModel.requestOpenSpotifyCollection(
                                    com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                                        id = spArtist.id,
                                        title = spArtist.title,
                                        subtitle = "Artist",
                                        imageUrl = spArtist.thumbnail,
                                        type = com.musicplayer.lytrix.spotify.SpotifyCardType.ARTIST,
                                    ),
                                )
                            } else {
                                onNavigateToArtist(artistName)
                            }
                        },
                        songRowContent = { idx, totalCount, song, list ->
                            val isActive = isDiscoverSongActive(currentSong, song)
                            DiscoverGroupedOnlineSongRow(
                                index = idx,
                                count = totalCount,
                                song = song,
                                isCurrent = isActive,
                                isPlaying = isActive && isPlaying,
                                onClick = { viewModel.playOnlineSongWithAd(context, song, list) },
                                onMoreClick = { onOpenSongSheet(song) },
                            )
                        },
                        emptyStateContent = { msg -> MetroEmptyState(msg) },
                    )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(libraryNestedScrollConnection),
                        contentPadding = PaddingValues(top = headerHeightDp, bottom = bottomListPadding),
                    ) {
                        when (podcastSubTab.lowercase()) {
                            "episodes", "books" -> {
                                item(key = "pod_auto_new") {
                                    MetroAutoPlaylistCard(
                                        title = "New episodes",
                                        subtitle = "Auto playlist",
                                        coverRes = R.drawable.library_cover_podcasts,
                                        fallbackIcon = Icons.Default.Mic,
                                        onClick = {
                                            onSelectedPlaylistNameChange("New episodes")
                                            viewModel.ytPlaylistType.value = "Podcast"
                                            onLibraryViewChange("PLAYLIST_DETAIL")
                                        },
                                    )
                                }
                                item(key = "pod_auto_later") {
                                    MetroAutoPlaylistCard(
                                        title = "Episodes for later",
                                        subtitle = "Auto playlist",
                                        coverRes = R.drawable.library_cover_episodes_for_later,
                                        fallbackIcon = Icons.Default.Bookmark,
                                        onClick = {
                                            onSelectedPlaylistNameChange("Episodes for later")
                                            viewModel.ytPlaylistType.value = "Podcast"
                                            onLibraryViewChange("PLAYLIST_DETAIL")
                                        },
                                    )
                                }
                                item(key = "ab_auto_continue") {
                                    MetroAutoPlaylistCard(
                                        title = "Continue Listening",
                                        subtitle = "Auto playlist",
                                        coverRes = R.drawable.library_cover_episodes_for_later,
                                        fallbackIcon = Icons.Default.PlayArrow,
                                        onClick = {
                                            onSelectedPlaylistNameChange("Continue Listening")
                                            viewModel.ytPlaylistType.value = "Audiobook"
                                            onLibraryViewChange("PLAYLIST_DETAIL")
                                        },
                                    )
                                }
                                item(key = "ab_auto_later") {
                                    MetroAutoPlaylistCard(
                                        title = "Books for later",
                                        subtitle = "Auto playlist",
                                        coverRes = R.drawable.library_cover_liked,
                                        fallbackIcon = Icons.Default.Bookmark,
                                        onClick = {
                                            onSelectedPlaylistNameChange("Books for later")
                                            viewModel.ytPlaylistType.value = "Audiobook"
                                            onLibraryViewChange("PLAYLIST_DETAIL")
                                        },
                                    )
                                }

                                val customShowsPlPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                                val customShowsPlNames = customShowsPlPrefs.getStringSet("names", emptySet())?.toList() ?: emptyList()
                                item(key = "shows_custom_header") {
                                    Text(
                                        text = "Shows Playlists",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                                    )
                                }
                                if (customShowsPlNames.isNotEmpty()) {
                                    items(customShowsPlNames, key = { "custom_show_pl_$it" }) { plName ->
                                        val plDataPrefs = context.getSharedPreferences("online_show_pl_$plName", Context.MODE_PRIVATE)
                                        val count = plDataPrefs.all.size
                                        val firstItemJson = plDataPrefs.all.values.firstOrNull()?.toString()
                                        val coverUrl = try {
                                            if (firstItemJson != null) JSONObject(firstItemJson).optString("imageUrl", "") else ""
                                        } catch (_: Exception) {
                                            ""
                                        }
                                        MetroShowRow(
                                            title = plName,
                                            author = "Shows Playlist • $count tracks",
                                            thumbnailUrl = coverUrl,
                                            trackCount = count,
                                            onClick = {
                                                onSelectedPlaylistNameChange(plName)
                                                viewModel.ytPlaylistType.value = "ShowsPlaylist"
                                                onLibraryViewChange("PLAYLIST_DETAIL")
                                            },
                                            onMenuClick = {
                                                playlistToDelete = plName
                                                viewModel.ytPlaylistType.value = "ShowsPlaylist"
                                                showOuterDeleteWarning = true
                                            },
                                        )
                                    }
                                }

                                val searchedShows = allPodcastDataLocal.filter {
                                    val name = (it["name"] as? String)?.trim()?.lowercase().orEmpty()
                                    name !in autoPodcastTitles && (librarySearchQuery.isBlank() || name.contains(librarySearchQuery.trim().lowercase()))
                                }
                                val searchedBooks = allAudiobookDataLocal.filter {
                                    val name = (it["name"] as? String)?.trim()?.lowercase().orEmpty()
                                    name !in autoPodcastTitles && (librarySearchQuery.isBlank() || name.contains(librarySearchQuery.trim().lowercase()))
                                }
                                if (searchedShows.isNotEmpty()) {
                                    item(key = "pod_shows_header") { MetroSectionLabel("Podcasts") }
                                    items(searchedShows, key = { "pod_${it["name"]}" }) { podData ->
                                        val plName = podData["name"] as String
                                        val src = podData["source"] as? String ?: "Podcast"
                                        MetroShowRow(
                                            title = plName,
                                            author = "$src • Podcast",
                                            thumbnailUrl = podData["cover"] as String,
                                            trackCount = podData["count"] as? Int,
                                            onClick = {
                                                onSelectedPlaylistNameChange(plName)
                                                viewModel.ytPlaylistType.value = "Podcast"
                                                onLibraryViewChange("PLAYLIST_DETAIL")
                                            },
                                            onMenuClick = {
                                                playlistToDelete = plName
                                                viewModel.ytPlaylistType.value = "Podcast"
                                                showOuterDeleteWarning = true
                                            },
                                        )
                                    }
                                }
                                if (searchedBooks.isNotEmpty()) {
                                    item(key = "ab_header") { MetroSectionLabel("Audiobooks") }
                                    items(searchedBooks, key = { "ab_${it["name"]}" }) { abData ->
                                        val abName = abData["name"] as String
                                        val src = abData["source"] as? String ?: "Audiobook"
                                        MetroShowRow(
                                            title = abName,
                                            author = "$src • Audiobook",
                                            thumbnailUrl = abData["cover"] as String,
                                            trackCount = abData["count"] as? Int,
                                            onClick = {
                                                onSelectedPlaylistNameChange(abName)
                                                viewModel.ytPlaylistType.value = "Audiobook"
                                                onLibraryViewChange("PLAYLIST_DETAIL")
                                            },
                                            onMenuClick = {
                                                playlistToDelete = abName
                                                viewModel.ytPlaylistType.value = "Audiobook"
                                                showOuterDeleteWarning = true
                                            },
                                        )
                                    }
                                }
                                if (searchedShows.isEmpty() && searchedBooks.isEmpty()) {
                                    item(key = "shows_empty") { MetroEmptyState("Your library is empty") }
                                }
                            }
                            "channels", "authors" -> {
                                if (podcastChannels.isNotEmpty()) {
                                    item(key = "channels_header") { MetroSectionLabel("Podcast Channels") }
                                    items(podcastChannels, key = { "chan_${it["name"]}" }) { channel ->
                                        val name = channel["name"] as String
                                        val cover = channel["cover"] as? String
                                        MetroChannelRow(
                                            name = name,
                                            thumbnailUrl = cover,
                                            subtitle = "Podcast Channel",
                                            onClick = {
                                                val chanId = channel["id"] as? String
                                                if (!chanId.isNullOrBlank()) {
                                                    onNavigateToArtist(chanId)
                                                } else {
                                                    onNavigateToArtist(name)
                                                }
                                            },
                                        )
                                    }
                                }
                                if (audiobookAuthors.isNotEmpty()) {
                                    item(key = "ab_authors_header") { MetroSectionLabel("Audiobook Authors") }
                                    items(audiobookAuthors, key = { "ab_auth_${it["name"]}" }) { author ->
                                        val name = author["name"] as String
                                        val cover = author["cover"] as? String
                                        MetroChannelRow(
                                            name = name,
                                            thumbnailUrl = cover,
                                            subtitle = "Author",
                                            onClick = {
                                                onSelectedPlaylistNameChange(name)
                                                viewModel.ytPlaylistType.value = "Audiobook"
                                                onLibraryViewChange("PLAYLIST_DETAIL")
                                            },
                                        )
                                    }
                                }
                                if (podcastChannels.isEmpty() && audiobookAuthors.isEmpty()) {
                                    item(key = "no_channels_authors") { MetroEmptyState("No subscribed channels or authors") }
                                }
                            }
                            "downloaded" -> {
                                val totalDl = downloadedPodcastsLocal.size + downloadedAudiobooksLocal.size
                                if (totalDl > 0) {
                                    item(key = "shows_dl_sort") {
                                        MetroDownloadSortHeader(
                                            sort = podcastDownloadSort,
                                            descending = podcastDownloadDescending,
                                            onSortSelected = {
                                                podcastDownloadSort = it
                                                audiobookDownloadSort = it
                                            },
                                            onToggleDirection = {
                                                podcastDownloadDescending = !podcastDownloadDescending
                                                audiobookDownloadDescending = !audiobookDownloadDescending
                                            },
                                            count = totalDl,
                                        )
                                    }
                                    if (downloadedPodcastsLocal.isNotEmpty()) {
                                        items(sortedPodcastDl, key = { "dl_pod_${it.id}" }) { ep ->
                                            MetroEpisodeRow(
                                                title = ep.title,
                                                subtitle = "${ep.publisher} • Podcast",
                                                thumbnailUrl = ep.image,
                                                durationText = if (ep.durationMs > 0) "${ep.durationMs / 60000} min" else null,
                                                onClick = {
                                                    val podEp = PodcastEpisode(
                                                        id = ep.id,
                                                        title_original = ep.title,
                                                        audio = ep.audioUrl,
                                                        image = ep.image,
                                                        audio_length_sec = (ep.durationMs / 1000).toInt(),
                                                        podcast = PodcastInfo(publisher_original = ep.publisher),
                                                    )
                                                    viewModel.playPodcastWithAd(context, podEp, listOf(podEp))
                                                },
                                                onMenuClick = {
                                                    onOpenPodcastSheet(
                                                        PodcastEpisode(
                                                            id = ep.id,
                                                            title_original = ep.title,
                                                            audio = ep.audioUrl,
                                                            image = ep.image,
                                                            audio_length_sec = (ep.durationMs / 1000).toInt(),
                                                            podcast = PodcastInfo(publisher_original = ep.publisher),
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                    }
                                    if (downloadedAudiobooksLocal.isNotEmpty()) {
                                        items(sortedAudiobookDl, key = { "dl_ab_${it.id}" }) { ep ->
                                            MetroEpisodeRow(
                                                title = ep.title_original,
                                                subtitle = "${ep.podcast.publisher_original} • Audiobook",
                                                thumbnailUrl = ep.image,
                                                durationText = if (ep.audio_length_sec > 0) "${ep.audio_length_sec / 60} min" else null,
                                                onClick = {
                                                    viewModel.playAudiobookWithAd(context, ep, sortedAudiobookDl)
                                                },
                                                onMenuClick = { onOpenPodcastSheet(ep) },
                                            )
                                        }
                                    }
                                } else {
                                    item(key = "no_dl_shows") { MetroEmptyState("No downloaded shows") }
                                }
                            }
                            "liked" -> {
                                val totalLiked = likedPodcastsListLocal.size + likedAudiobooksListLocal.size
                                if (totalLiked > 0) {
                                    item(key = "shows_liked_header") { MetroSectionLabel("Liked Shows ($totalLiked)") }
                                    items(likedPodcastsListLocal, key = { "liked_pod_${it.id}" }) { ep ->
                                        MetroEpisodeRow(
                                            title = ep.title_original,
                                            subtitle = "${ep.podcast.publisher_original} • Podcast",
                                            thumbnailUrl = ep.image,
                                            durationText = if (ep.audio_length_sec > 0) "${ep.audio_length_sec / 60} min" else null,
                                            onClick = { viewModel.playPodcastWithAd(context, ep, likedPodcastsListLocal) },
                                            onMenuClick = { onOpenPodcastSheet(ep) },
                                        )
                                    }
                                    items(likedAudiobooksListLocal, key = { "liked_ab_${it.id}" }) { ep ->
                                        MetroEpisodeRow(
                                            title = ep.title_original,
                                            subtitle = "${ep.podcast.publisher_original} • Audiobook",
                                            thumbnailUrl = ep.image,
                                            durationText = if (ep.audio_length_sec > 0) "${ep.audio_length_sec / 60} min" else null,
                                            onClick = { viewModel.playAudiobookWithAd(context, ep, likedAudiobooksListLocal) },
                                            onMenuClick = { onOpenPodcastSheet(ep) },
                                        )
                                    }
                                } else {
                                    item(key = "no_liked_shows") { MetroEmptyState("No liked shows") }
                                }
                            }
                        }
                    }
                }

                if (showOuterDeleteWarning) {
                    DiscoverLibraryDeleteDialog(
                        onConfirm = {
                            val currentDbType = viewModel.ytPlaylistType.value
                            val dbName = when {
                                currentMediaType == "PODCAST" || currentDbType == "Podcast" -> "online_podcasts_meta"
                                currentMediaType == "AUDIOBOOK" || currentDbType == "Audiobook" -> "online_audiobooks_meta"
                                currentSubTab == "ALBUMS" || currentDbType == "Album" -> "online_albums_meta"
                                else -> "online_playlists_meta"
                            }
                            val prefix = when {
                                currentMediaType == "PODCAST" || currentDbType == "Podcast" -> "online_podcast_"
                                currentMediaType == "AUDIOBOOK" || currentDbType == "Audiobook" -> "online_ab_"
                                currentSubTab == "ALBUMS" || currentDbType == "Album" -> "online_album_"
                                else -> "online_pl_"
                            }
                            val targetPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
                            val deletedSource = sourcePrefs.getString(playlistToDelete, "").orEmpty()
                            val deletedSavedId = idPrefsMain.getString(playlistToDelete, "").orEmpty()
                            val isAlbumDel = currentSubTab == "ALBUMS" || currentDbType == "Album" || deletedSavedId.startsWith("spotify_album_")
                            val isPodcastDel = currentMediaType == "PODCAST" || currentDbType == "Podcast"
                            val isOwnerYtDel = targetPrefs.getBoolean("editable_$playlistToDelete", false)
                            syncDeletedCollectionWithRemote(
                                context = context,
                                scope = scope,
                                source = deletedSource,
                                savedId = deletedSavedId,
                                isAlbum = isAlbumDel,
                                isPodcast = isPodcastDel,
                                isOwnerEditablePlaylist = isOwnerYtDel,
                            )
                            val set = targetPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                            set.remove(playlistToDelete)
                            targetPrefs.edit().putStringSet("names", set).remove("count_$playlistToDelete").remove("editable_$playlistToDelete").apply()
                            context.getSharedPreferences("$prefix$playlistToDelete", Context.MODE_PRIVATE).edit().clear().apply()
                            coverPrefs.edit().remove(playlistToDelete).apply()
                            sourcePrefs.edit().remove(playlistToDelete).apply()
                            idPrefsMain.edit().remove(playlistToDelete).apply()
                            val file = File(context.filesDir, "cover_${playlistToDelete.replace(" ", "_")}.jpg")
                            if (file.exists()) file.delete()
                            onRefresh()
                            showOuterDeleteWarning = false
                            onLibraryViewChange("MAIN")
                        },
                        onDismiss = { showOuterDeleteWarning = false },
                    )
                }

                if (showOuterRenameDialog) {
                    DiscoverLibraryRenameDialog(
                        initialName = playlistToRename,
                        cardBgColor = cardBgColor,
                        accentColor = accentColor,
                        onSave = { trimmedNew ->
                            if (trimmedNew.isNotBlank() && trimmedNew != playlistToRename) {
                                renameCollectionLocallyAndSync(
                                    context = context,
                                    scope = scope,
                                    metaPrefs = plPrefs,
                                    songPrefix = "online_pl_",
                                    coverPrefs = coverPrefs,
                                    sourcePrefs = sourcePrefs,
                                    idPrefs = idPrefsMain,
                                    pinnedPrefs = pinnedPrefs,
                                    oldName = playlistToRename,
                                    newName = trimmedNew,
                                )
                                onRefresh()
                                showOuterRenameDialog = false
                            }
                        },
                        onDismiss = { showOuterRenameDialog = false },
                    )
                }

            // Soft status-bar scrim that gently fades in ONLY as the Library header scrolls away
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 26.dp)
                    .zIndex(11f)
                    .graphicsLayer { alpha = libraryHeaderCollapseFraction }
                    .background(
                        Brush.verticalGradient(
                            0f to bgColor.copy(alpha = 0.92f),
                            0.58f to bgColor.copy(alpha = 0.56f),
                            1f to Color.Transparent,
                        )
                    ),
            )

            // Unified Meld-style collapsing header ("Library" + tabs + sort/search/view toolbar + optional Shows sub-tabs)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(12f)
                    .onSizeChanged { size ->
                        val newHeight = size.height.toFloat()
                        if (newHeight > 0f) {
                            measuredHeaderHeightPx = newHeight
                            libraryHeaderOffsetPx = libraryHeaderOffsetPx.coerceIn(-newHeight, 0f)
                        }
                    }
                    .graphicsLayer {
                        translationY = libraryHeaderOffsetPx
                        alpha = 1f - (libraryHeaderCollapseFraction * 0.25f)
                    }
                    .background(
                        Brush.verticalGradient(
                            0f to bgColor.copy(alpha = 0.94f),
                            0.84f to bgColor.copy(alpha = 0.86f),
                            1f to Color.Transparent,
                        )
                    ),
            ) {
                topBarContent()
                DiscoverLibraryHeader(
                    selectedFilter = selectedLibraryFilter,
                    isSpotifyAvailable = isSpotifyAvailable,
                    spotifyOnly = librarySpotifyOnly && isSpotifyAvailable,
                    sort = librarySort,
                    ascending = librarySortAscending,
                    isGridView = isGridView,
                    isSearchOpen = isLibrarySearchActive,
                    searchQuery = librarySearchQuery,
                    accentColor = accentColor,
                    onFilterChange = onSelectLibraryFilter,
                    onToggleSpotifyOnly = {
                        if (selectedLibraryFilter == DiscoverLibraryFilter.SHOWS) {
                            onSelectLibraryFilter(null)
                        }
                        onLibrarySpotifyOnlyChange(!librarySpotifyOnly)
                    },
                    onSortChange = { librarySort = it },
                    onToggleAscending = { librarySortAscending = !librarySortAscending },
                    onGridViewChange = { isGridView = it },
                    onSearchToggle = {
                        if (isLibrarySearchActive) {
                            onLibrarySearchActiveChange(false)
                            onLibrarySearchQueryChange("")
                        } else {
                            onLibrarySearchActiveChange(true)
                        }
                    },
                    onSearchQueryChange = onLibrarySearchQueryChange,
                )

                if (selectedLibraryFilter == DiscoverLibraryFilter.SHOWS) {
                    MetroSubTabChips(
                        options = listOf("Episodes / Books", "Channels / Authors", "Downloaded", "Liked"),
                        selected = when (podcastSubTab.lowercase()) {
                            "channels", "authors" -> "Channels / Authors"
                            "downloaded" -> "Downloaded"
                            "liked" -> "Liked"
                            else -> "Episodes / Books"
                        },
                        onSelect = { selectedTitle ->
                            podcastSubTab = when (selectedTitle) {
                                "Channels / Authors" -> "channels"
                                "Downloaded" -> "downloaded"
                                "Liked" -> "liked"
                                else -> "episodes"
                            }
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                        trailingContent = {
                            FilledTonalIconButton(
                                onClick = {
                                    if (isLibrarySearchActive) {
                                        onLibrarySearchActiveChange(false)
                                        onLibrarySearchQueryChange("")
                                    } else {
                                        onLibrarySearchActiveChange(true)
                                    }
                                },
                                modifier = Modifier.size(34.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (isLibrarySearchActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    contentColor = if (isLibrarySearchActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                ),
                            ) {
                                Icon(
                                    imageVector = if (isLibrarySearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Search shows",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                }
            }

            val showNewFab = selectedLibraryFilter == null ||
                selectedLibraryFilter == DiscoverLibraryFilter.PLAYLISTS ||
                selectedLibraryFilter == DiscoverLibraryFilter.SHOWS
            if (showNewFab) {
                DiscoverLibraryNewPlaylistFab(
                    isShowsTab = selectedLibraryFilter == DiscoverLibraryFilter.SHOWS,
                    onClick = {
                        if (selectedLibraryFilter == DiscoverLibraryFilter.SHOWS) {
                            onShowCreateShowsPlaylistDialog()
                        } else {
                            onShowCreatePlaylistDialog()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = bottomListPadding),
                )
            }
        }
    } else if (
        currentLibraryView == "LIKED" ||
        currentLibraryView == "LIKED_PODCASTS" ||
        currentLibraryView == "LIKED_AUDIOBOOKS" ||
        currentLibraryView == "PODCAST_DOWNLOADS" ||
        currentLibraryView == "AUDIOBOOK_DOWNLOADS" ||
        currentLibraryView == "DOWNLOADS" ||
        currentLibraryView == "TOP_100" ||
        currentLibraryView == "CACHED_SONGS"
    ) {
        DiscoverLibrarySecondaryView(
            currentLibraryView = currentLibraryView,
            likedSongsLocal = likedSongsLocal,
            downloadedSongsLocal = downloadedSongsLocal,
            likedPodcastsListLocal = likedPodcastsListLocal,
            likedAudiobooksListLocal = likedAudiobooksListLocal,
            downloadedPodcastsLocal = downloadedPodcastsLocal,
            downloadedAudiobooksLocal = downloadedAudiobooksLocal,
            bgColor = bgColor,
            bottomListPadding = bottomListPadding,
            context = context,
            viewModel = viewModel,
            podcastDao = podcastDaoLocal,
            scope = scope,
            onBack = { onLibraryViewChange("MAIN") },
            onRefresh = onRefresh,
            onSongMoreClick = onOpenSongSheet,
        )
    } else if (currentLibraryView == "PLAYLIST_DETAIL") {
        val rawDbType by viewModel.ytPlaylistType.collectAsState()
        val isShowsPlaylist = remember(selectedPlaylistName, refreshTriggerLocal) {
            context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
        }
        val isMusicPlaylist = remember(selectedPlaylistName, refreshTriggerLocal) {
            context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
        }
        val isPodcastShow = remember(selectedPlaylistName, refreshTriggerLocal) {
            context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
        }
        val isAudiobookShow = remember(selectedPlaylistName, refreshTriggerLocal) {
            context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
        }
        val isAlbumShow = remember(selectedPlaylistName, refreshTriggerLocal) {
            context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
        }
        val dbType = when {
            isShowsPlaylist -> "ShowsPlaylist"
            isMusicPlaylist -> "Playlist"
            isPodcastShow -> "Podcast"
            isAudiobookShow -> "Audiobook"
            isAlbumShow -> "Album"
            selectedPlaylistName.trim().lowercase() in setOf("episodes for later", "new episodes", "continue listening") -> "Podcast"
            selectedPlaylistName.trim().lowercase() == "books for later" -> "Audiobook"
            else -> rawDbType
        }
        val dbName = when (dbType) {
            "Album" -> "online_albums_meta"
            "Podcast" -> "online_podcasts_meta"
            "Audiobook" -> "online_audiobooks_meta"
            "ShowsPlaylist" -> "online_shows_playlists_meta"
            else -> "online_playlists_meta"
        }
        val prefix = when (dbType) {
            "Album" -> "online_album_"
            "Podcast" -> "online_podcast_"
            "Audiobook" -> "online_ab_"
            "ShowsPlaylist" -> "online_show_pl_"
            else -> "online_pl_"
        }
        val plDetailPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
        val plSongsPrefs = context.getSharedPreferences("$prefix$selectedPlaylistName", Context.MODE_PRIVATE)
        var customCoverUri by remember(selectedPlaylistName, refreshTriggerLocal) {
            mutableStateOf(coverPrefs.getString(selectedPlaylistName, null))
        }
        var showCoverMenu by remember { mutableStateOf(false) }
        var songToRemoveFromPlaylist by remember { mutableStateOf<JioSaavnSong?>(null) }

        if (dbType == "Podcast" || dbType == "Audiobook" || dbType == "ShowsPlaylist") {
            val autoCoverRes: Any? = when (selectedPlaylistName.trim().lowercase()) {
                "new episodes" -> R.drawable.library_cover_podcasts
                "episodes for later" -> R.drawable.library_cover_episodes_for_later
                "continue listening" -> R.drawable.library_cover_episodes_for_later
                "books for later" -> R.drawable.library_cover_liked
                else -> null
            }
            val podcastSongs = remember(selectedPlaylistName, refreshTriggerLocal) {
                val lower = selectedPlaylistName.trim().lowercase()
                when (lower) {
                    "new episodes" -> {
                        val direct = plSongsPrefs.all.values.mapNotNull { value ->
                            try {
                                val jsonStr = value.toString()
                                if (jsonStr.startsWith("{")) {
                                    val obj = JSONObject(jsonStr)
                                    JioSaavnSong(
                                        id = obj.optString("id", ""),
                                        name = obj.optString("name", obj.optString("title", "Episode")),
                                        artist = obj.optString("artist", obj.optString("publisher", "")),
                                        imageUrl = obj.optString("imageUrl", obj.optString("image", "")),
                                        downloadUrl = obj.optString("downloadUrl", obj.optString("mediaUrl", obj.optString("audio", ""))),
                                        albumName = obj.optString("album", selectedPlaylistName),
                                    )
                                } else null
                            } catch (_: Exception) {
                                null
                            }
                        }
                        val fromShows = allPodcastDataLocal.flatMap { podData ->
                            val plName = podData["name"] as String
                            if (plName.trim().lowercase() !in setOf("new episodes", "episodes for later", "continue listening", "books for later")) {
                                val prefs = context.getSharedPreferences("online_podcast_$plName", Context.MODE_PRIVATE)
                                prefs.all.values.mapNotNull { v ->
                                    try {
                                        val jsonStr = v.toString()
                                        if (jsonStr.startsWith("{")) {
                                            val obj = JSONObject(jsonStr)
                                            JioSaavnSong(
                                                id = obj.optString("id", ""),
                                                name = obj.optString("name", obj.optString("title", "Episode")),
                                                artist = obj.optString("artist", obj.optString("publisher", "")),
                                                imageUrl = obj.optString("imageUrl", obj.optString("image", "")),
                                                downloadUrl = obj.optString("downloadUrl", obj.optString("mediaUrl", obj.optString("audio", ""))),
                                                albumName = obj.optString("album", plName),
                                            )
                                        } else null
                                    } catch (_: Exception) {
                                        null
                                    }
                                }.take(5)
                            } else emptyList()
                        }
                        (direct + fromShows).distinctBy { it.id }
                    }
                    "continue listening" -> {
                        val abPrefs = context.getSharedPreferences("online_ab_Continue Listening", Context.MODE_PRIVATE)
                        val podPrefs = context.getSharedPreferences("online_podcast_Continue Listening", Context.MODE_PRIVATE)
                        (abPrefs.all.values + podPrefs.all.values).mapNotNull { value ->
                            try {
                                val jsonStr = value.toString()
                                if (jsonStr.startsWith("{")) {
                                    val obj = JSONObject(jsonStr)
                                    JioSaavnSong(
                                        id = obj.optString("id", ""),
                                        name = obj.optString("name", obj.optString("title", "Episode")),
                                        artist = obj.optString("artist", obj.optString("publisher", "")),
                                        imageUrl = obj.optString("imageUrl", obj.optString("image", "")),
                                        downloadUrl = obj.optString("downloadUrl", obj.optString("mediaUrl", obj.optString("audio", ""))),
                                        albumName = obj.optString("album", "Continue Listening"),
                                    )
                                } else null
                            } catch (_: Exception) {
                                null
                            }
                        }.distinctBy { it.id }
                    }
                    else -> {
                        plSongsPrefs.all.values.mapNotNull { value ->
                            try {
                                val jsonStr = value.toString()
                                if (jsonStr.startsWith("{")) {
                                    val obj = JSONObject(jsonStr)
                                    JioSaavnSong(
                                        id = obj.optString("id", ""),
                                        name = obj.optString("name", obj.optString("title", "Episode")),
                                        artist = obj.optString("artist", obj.optString("publisher", "")),
                                        imageUrl = obj.optString("imageUrl", obj.optString("image", "")),
                                        downloadUrl = obj.optString("downloadUrl", obj.optString("mediaUrl", obj.optString("audio", ""))),
                                        albumName = obj.optString("album", selectedPlaylistName),
                                    )
                                } else null
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }
                }
            }
            val isShowSaved = plDetailPrefs.getStringSet("names", emptySet())?.contains(selectedPlaylistName) == true
            val showAuthor = sourcePrefs.getString(selectedPlaylistName, null)?.takeIf { it != "Podcast" && it != "Audiobook" }
                ?: podcastSongs.firstOrNull()?.artist
            val heroThumb: Any = customCoverUri ?: autoCoverRes ?: podcastSongs.firstOrNull()?.imageUrl.orEmpty()

            val targetCategory = if (dbType == "Audiobook") "AUDIOBOOK" else "PODCAST"
            val laterName = if (dbType == "Podcast") "Episodes for later" else "Books for later"
            val targetPrefix = if (dbType == "Podcast") "online_podcast_" else "online_ab_"
            val laterPrefs = remember(dbType, laterName, refreshTriggerLocal) {
                context.getSharedPreferences("$targetPrefix$laterName", Context.MODE_PRIVATE)
            }
            val savedForLaterIds = remember(laterPrefs, refreshTriggerLocal) { laterPrefs.all.keys.toSet() }
            val likedPrefName = if (dbType == "Audiobook") "online_liked_audiobooks" else "online_liked_podcasts"
            val likedEpisodePrefs = remember(likedPrefName, refreshTriggerLocal) {
                context.getSharedPreferences(likedPrefName, Context.MODE_PRIVATE)
            }
            val likedEpisodeIds = remember(likedEpisodePrefs, refreshTriggerLocal) {
                likedEpisodePrefs.getStringSet("liked_ids", emptySet())?.toSet() ?: emptySet()
            }
            val savedChannelId = remember(selectedPlaylistName, refreshTriggerLocal) {
                idPrefsMain.getString(selectedPlaylistName, null)
            }

            MetroPodcastShowDetailScreen(
                title = selectedPlaylistName,
                author = showAuthor,
                thumbnailUrl = heroThumb,
                episodes = podcastSongs,
                isSaved = isShowSaved,
                onToggleSave = {
                    if (selectedPlaylistName.trim().lowercase() !in autoPodcastTitles) {
                        val currentNames = plDetailPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                        if (currentNames.contains(selectedPlaylistName)) {
                            currentNames.remove(selectedPlaylistName)
                        } else {
                            currentNames.add(selectedPlaylistName)
                        }
                        plDetailPrefs.edit().putStringSet("names", currentNames).commit()
                        onRefresh()
                        runCatching { performSilentSync(context) }
                    }
                },
                onPlayEpisode = { ep, list ->
                    val eps = list.map { s ->
                        PodcastEpisode(
                            id = s.id,
                            title_original = s.name,
                            audio = s.downloadUrl.ifBlank { "yt:${s.id}" },
                            image = s.imageUrl,
                            audio_length_sec = 0,
                            podcast = PodcastInfo(s.artist, savedChannelId),
                            channelId = savedChannelId,
                        )
                    }
                    val targetEp = eps.find { it.id == ep.id } ?: eps.first()
                    playUnifiedMediaEpisode(context, viewModel, targetEp, eps, mediaCategory = targetCategory)
                },
                onToggleLikeEpisode = { ep ->
                    val set = likedEpisodePrefs.getStringSet("liked_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
                    val itemDataKey = if (dbType == "Audiobook") "audiobook_data_${ep.id}" else "podcast_data_${ep.id}"
                    if (set.contains(ep.id)) {
                        set.remove(ep.id)
                        likedEpisodePrefs.edit()
                            .remove(itemDataKey)
                            .remove("song_data_${ep.id}")
                            .putStringSet("liked_ids", set)
                            .commit()
                        Toast.makeText(context, "Removed from Liked", Toast.LENGTH_SHORT).show()
                    } else {
                        set.add(ep.id)
                        val jsonObj = JSONObject().apply {
                            put("id", ep.id); put("title", ep.name); put("name", ep.name)
                            put("subtitle", ep.artist); put("artist", ep.artist); put("image", ep.imageUrl)
                            put("imageUrl", ep.imageUrl); put("url", ep.downloadUrl); put("downloadUrl", ep.downloadUrl)
                            savedChannelId?.let { put("channelId", it) }
                        }
                        likedEpisodePrefs.edit()
                            .putString(itemDataKey, jsonObj.toString())
                            .putString("song_data_${ep.id}", jsonObj.toString())
                            .putStringSet("liked_ids", set)
                            .commit()
                        Toast.makeText(context, "Saved to Liked", Toast.LENGTH_SHORT).show()
                    }
                    runCatching { performSilentSync(context) }
                    onRefresh()
                },
                likedEpisodeIds = likedEpisodeIds,
                onSaveForLater = { ep ->
                    if (laterPrefs.contains(ep.id)) {
                        laterPrefs.edit().remove(ep.id).commit()
                        Toast.makeText(context, "Removed from $laterName", Toast.LENGTH_SHORT).show()
                    } else {
                        val json = JSONObject().apply {
                            put("id", ep.id)
                            put("name", ep.name)
                            put("artist", ep.artist)
                            put("imageUrl", ep.imageUrl)
                            put("downloadUrl", ep.downloadUrl)
                            put("albumName", ep.albumName ?: selectedPlaylistName)
                            savedChannelId?.let { put("channelId", it) }
                        }
                        laterPrefs.edit().putString(ep.id, json.toString()).commit()
                        Toast.makeText(context, "Saved to $laterName", Toast.LENGTH_SHORT).show()
                    }
                    onRefresh()
                },
                savedForLaterIds = savedForLaterIds,
                onMoreClick = { s ->
                    val isAb = dbType == "Audiobook"
                    val isPod = dbType == "Podcast" || dbType == "ShowsPlaylist"
                    onOpenSongSheet(
                        s.copy(albumName = if (isAb) "Audiobook" else if (isPod) "Podcast" else s.albumName),
                    )
                },
                onChannelClick = onNavigateToArtist,
                channelId = savedChannelId,
                onBackClick = { onLibraryViewChange("MAIN") },
            )
        } else {
            val plSongs = remember(selectedPlaylistName, refreshTriggerLocal) {
                loadOrderedSongsFromPlaylistPrefs(plSongsPrefs)
            }
            val detailSource = remember(selectedPlaylistName, dbType, refreshTriggerLocal) {
                detectCollectionSource(selectedPlaylistName, plSongsPrefs, isAlbum = dbType.equals("Album", ignoreCase = true))
            }
            val savedYtIdForEdit = remember(selectedPlaylistName, refreshTriggerLocal) {
                idPrefsMain.getString(selectedPlaylistName, null).orEmpty()
            }
            val ytDetailsPageSnapshot by viewModel.ytPlaylistPageDetails.collectAsState()
            val isEditableYtPlaylist = remember(detailSource, dbType, savedYtIdForEdit, ytDetailsPageSnapshot, refreshTriggerLocal) {
                detailSource.equals("YouTube", ignoreCase = true) &&
                    !dbType.equals("Album", ignoreCase = true) &&
                    !dbType.equals("Podcast", ignoreCase = true) &&
                    !dbType.equals("Audiobook", ignoreCase = true) &&
                    savedYtIdForEdit.isNotBlank() &&
                    (plDetailPrefs.getBoolean("editable_$selectedPlaylistName", false) ||
                        (viewModel.ytPlaylistName.value == selectedPlaylistName &&
                            ytDetailsPageSnapshot?.playlist?.isEditable == true))
            }
            val isEditableCollection = remember(detailSource, dbType, isEditableYtPlaylist) {
                (detailSource.equals("Custom", ignoreCase = true) || isEditableYtPlaylist) &&
                    !dbType.equals("Album", ignoreCase = true) &&
                    !dbType.equals("Podcast", ignoreCase = true) &&
                    !dbType.equals("Audiobook", ignoreCase = true)
            }

            if (songToRemoveFromPlaylist != null) {
                val targetSongToRemove = songToRemoveFromPlaylist!!
                AlertDialog(
                    onDismissRequest = { songToRemoveFromPlaylist = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text("Remove from Playlist?", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                    text = { Text("Are you sure you want to remove '${targetSongToRemove.name}' from $selectedPlaylistName?", color = Color.LightGray) },
                    confirmButton = {
                        TextButton(onClick = {
                            if (isEditableYtPlaylist) {
                                songToRemoveFromPlaylist = null
                                scope.launch {
                                    val ok = com.musicplayer.lytrix.sync.YtmSyncMutations.removeSongFromYouTubePlaylist(
                                        context = context,
                                        playlistName = selectedPlaylistName,
                                        playlistId = savedYtIdForEdit,
                                        songId = targetSongToRemove.id,
                                    )
                                    onRefresh()
                                    Toast.makeText(
                                        context,
                                        if (ok) "Removed from YouTube playlist" else "Song removed locally (queued)",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            } else {
                                val songPrefs = context.getSharedPreferences("$prefix$selectedPlaylistName", Context.MODE_PRIVATE)
                                songPrefs.edit().remove(targetSongToRemove.id).apply()
                                onRefresh()
                                Toast.makeText(context, "Song removed", Toast.LENGTH_SHORT).show()
                                songToRemoveFromPlaylist = null
                            }
                        }) { Text("Remove", color = Color.Red, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = { TextButton(onClick = { songToRemoveFromPlaylist = null }) { Text("Cancel", color = Color.White) } },
                )
            }

            val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                uri?.let {
                    try {
                        val inputStream = context.contentResolver.openInputStream(it)
                        val bytes = inputStream?.readBytes()
                        inputStream?.close()
                        if (bytes == null || bytes.isEmpty()) return@let
                        if (isEditableYtPlaylist) {
                            scope.launch {
                                val uploadRes = com.musicplayer.lytrix.sync.YtmSyncMutations.updateYouTubePlaylistCover(
                                    context = context,
                                    playlistId = savedYtIdForEdit,
                                    imageBytes = bytes,
                                )
                                val remoteThumb = uploadRes.getOrNull()
                                if (!remoteThumb.isNullOrBlank()) {
                                    coverPrefs.edit().putString(selectedPlaylistName, remoteThumb).apply()
                                    customCoverUri = remoteThumb
                                    onRefresh()
                                    Toast.makeText(context, "Cover updated on YouTube", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Could not upload cover to YouTube", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            val file = File(context.filesDir, "cover_${selectedPlaylistName.replace(" ", "_")}.jpg")
                            FileOutputStream(file).use { out -> out.write(bytes) }
                            val localPath = file.absolutePath
                            customCoverUri = localPath
                            coverPrefs.edit().putString(selectedPlaylistName, localPath).apply()
                            onRefresh()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            val ytDetails by viewModel.ytPlaylistDetails.collectAsState()
            LaunchedEffect(selectedPlaylistName) {
                val savedId = idPrefsMain.getString(selectedPlaylistName, null)
                val isSpotify = detailSource.equals("Spotify", ignoreCase = true)
                val isSaavn = detailSource.equals("JioSaavn", ignoreCase = true) || savedId?.startsWith("saavn_", ignoreCase = true) == true
                val isSessionSynced = SpotifyRepository.isPlaylistSyncedInSession(selectedPlaylistName)

                if (plSongs.isEmpty() || (isSpotify && !isSessionSynced)) {
                    if (isSpotify) {
                        if (selectedPlaylistName.equals("Liked Songs", ignoreCase = true) || savedId == "collection") {
                            val likedSongs = SpotifyRepository.getCachedLikedSongs(context)
                            if (likedSongs.isNotEmpty()) {
                                val editor = plSongsPrefs.edit().clear()
                                likedSongs.forEachIndexed { idx, song ->
                                    val obj = JSONObject().apply {
                                        put("id", song.id)
                                        put("name", song.name)
                                        put("artist", song.artist)
                                        put("imageUrl", song.imageUrl)
                                        put("downloadUrl", "")
                                        put("order_index", idx)
                                    }
                                    editor.putString(song.id, obj.toString())
                                }
                                editor.apply()
                                plDetailPrefs.edit().putInt("count_Liked Songs", likedSongs.size).apply()
                                SpotifyRepository.markPlaylistSyncedInSession("Liked Songs")
                                onRefresh()
                            }
                        } else if (savedId != null) {
                            withContext(Dispatchers.IO) {
                                if (dbType.equals("Album", ignoreCase = true) || savedId.startsWith("spotify_album_")) {
                                    SpotifyRepository.fetchAlbumTracks(context, savedId, selectedPlaylistName)
                                } else {
                                    SpotifyRepository.fetchPlaylistTracks(context, savedId, selectedPlaylistName)
                                }
                            }
                            onRefresh()
                        }
                    } else if (isSaavn && savedId != null) {
                        val isAlb = savedId.startsWith("saavn_album_", ignoreCase = true) || dbType.equals("Album", ignoreCase = true)
                        val rawSaavnId = savedId.removePrefix("saavn_album_").removePrefix("saavn_playlist_").removePrefix("saavn_")
                        val fetched = withContext(Dispatchers.IO) {
                            JioSaavnLiveRepository.fetchCollectionDetails(
                                id = rawSaavnId,
                                type = if (isAlb) SaavnItemType.ALBUM else SaavnItemType.PLAYLIST,
                                titleHint = selectedPlaylistName,
                                imageHint = customCoverUri.orEmpty(),
                            )
                        }
                        if (fetched != null && fetched.songs.isNotEmpty()) {
                            val editor = plSongsPrefs.edit().clear()
                            fetched.songs.forEach { s ->
                                val obj = JSONObject().apply {
                                    put("id", s.id); put("title", s.name); put("name", s.name)
                                    put("artist", s.artist); put("imageUrl", s.imageUrl); put("downloadUrl", s.downloadUrl)
                                }
                                editor.putString(s.id, obj.toString())
                            }
                            editor.apply()
                            plDetailPrefs.edit().putInt("count_$selectedPlaylistName", fetched.songs.size).apply()
                            onRefresh()
                        }
                    } else if (savedId != null) {
                        viewModel.loadYtPlaylistDetails(savedId, dbType, selectedPlaylistName)
                    }
                }
            }

            LaunchedEffect(ytDetails) {
                if (plSongs.isEmpty() && ytDetails != null && ytDetails!!.isNotEmpty() && viewModel.ytPlaylistName.value == selectedPlaylistName) {
                    val editor = plSongsPrefs.edit()
                    ytDetails!!.forEachIndexed { idx, track ->
                        val obj = JSONObject().apply {
                            put("id", track.id)
                            put("originalId", track.id)
                            put("title", track.title)
                            put("name", track.title)
                            put("artist", track.artist)
                            put("imageUrl", track.thumbnailUrl ?: customCoverUri ?: "")
                            put("downloadUrl", "")
                            put("order_index", idx)
                            if (!track.setVideoId.isNullOrBlank()) put("setVideoId", track.setVideoId)
                        }
                        val entryKey = if (!track.setVideoId.isNullOrBlank()) "song_${track.id}_${track.setVideoId}" else track.id
                        editor.putString(entryKey, obj.toString())
                    }
                    editor.apply()
                    val isEditablePl = viewModel.ytPlaylistPageDetails.value?.playlist?.isEditable == true
                    plDetailPrefs.edit()
                        .putInt("count_$selectedPlaylistName", ytDetails!!.size)
                        .apply {
                            if (dbType == "Playlist") putBoolean("editable_$selectedPlaylistName", isEditablePl)
                        }
                        .apply()
                    onRefresh()
                    Toast.makeText(context, "$dbType Synced for Offline!", Toast.LENGTH_SHORT).show()
                }
            }

            var downloadedCount by remember { mutableStateOf(0) }
            LaunchedEffect(plSongs) {
                downloadedCount = plSongs.count { DownloadFileHelper.isSongDownloaded(context, it.id, it.name) }
            }
            val isFullyDownloaded = plSongs.isNotEmpty() && downloadedCount == plSongs.size
            val isSpotifyLibraryPlaylist = detailSource.equals("Spotify", ignoreCase = true)
            val savedSourceId = remember(selectedPlaylistName, refreshTriggerLocal) {
                idPrefsMain.getString(selectedPlaylistName, null)
            }
            val displayCover = customCoverUri ?: plSongs.firstOrNull()?.imageUrl
                ?: "https://images.unsplash.com/photo-1470225620780-dba8ba36b745"

            Box(modifier = Modifier.fillMaxSize()) {
                if (isSpotifyLibraryPlaylist && !savedSourceId.isNullOrBlank()) {
                    val isSpotifyAlbum = dbType.equals("Album", ignoreCase = true) || savedSourceId.startsWith("spotify_album_")
                    val isLikedPl = selectedPlaylistName.equals("Liked Songs", ignoreCase = true) || savedSourceId.equals("collection", ignoreCase = true)
                    var spLiveDetails by remember(selectedPlaylistName, savedSourceId) {
                        mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyCollectionDetailsResult?>(null)
                    }
                    var spLiveTracks by remember(selectedPlaylistName, savedSourceId, plSongs) {
                        mutableStateOf(plSongs)
                    }
                    var spLiveLoading by remember(selectedPlaylistName, savedSourceId) { mutableStateOf(plSongs.isEmpty()) }
                    var spReloadTick by remember(selectedPlaylistName) { mutableStateOf(0) }
                    LaunchedEffect(selectedPlaylistName, savedSourceId, spReloadTick) {
                        spLiveLoading = true
                        val details = withContext(Dispatchers.IO) {
                            when {
                                isLikedPl -> {
                                    val liked = SpotifyRepository.fetchLikedSongs(context)
                                    com.musicplayer.lytrix.spotify.SpotifyCollectionDetailsResult(
                                        id = "liked_songs",
                                        title = "Liked Songs",
                                        subtitle = "Spotify",
                                        imageUrl = displayCover,
                                        isAlbum = false,
                                        totalCount = liked.size,
                                        tracks = liked,
                                        errorMessage = if (liked.isEmpty() && SpotifyAuth.isSessionExpired) {
                                            "Spotify session expired — reconnect in Settings"
                                        } else null,
                                    )
                                }
                                isSpotifyAlbum -> SpotifyRepository.fetchRemoteAlbumDetails(context, savedSourceId, selectedPlaylistName, displayCover)
                                else -> SpotifyRepository.fetchRemotePlaylistDetails(context, savedSourceId, selectedPlaylistName, displayCover)
                            }
                        }
                        spLiveDetails = details
                        if (details.tracks.isNotEmpty()) {
                            spLiveTracks = details.tracks
                        }
                        spLiveLoading = false
                    }
                    val resolverVersion by com.musicplayer.lytrix.spotify.SpotifyTrackResolver.matchStateVersion.collectAsState()
                    val spMissingTrackIds = remember(spLiveTracks, spLiveDetails?.unplayableTrackIds, resolverVersion) {
                        SpotifyRepository.collectMissingOnYouTubeIds(
                            context = context,
                            tracks = spLiveTracks,
                            unplayableIds = spLiveDetails?.unplayableTrackIds.orEmpty(),
                        )
                    }
                    com.musicplayer.lytrix.ui.screens.spotify.MeldSpotifyCollectionScreen(
                        viewModel = viewModel,
                        collectionId = savedSourceId,
                        title = spLiveDetails?.title?.ifBlank { selectedPlaylistName } ?: selectedPlaylistName,
                        subtitle = spLiveDetails?.subtitle?.ifBlank { "Spotify" } ?: "Spotify",
                        artworkUrl = spLiveDetails?.imageUrl?.ifBlank { displayCover } ?: displayCover,
                        songs = spLiveTracks,
                        isAlbum = isSpotifyAlbum,
                        isLoading = spLiveLoading && spLiveTracks.isEmpty(),
                        isSaved = true,
                        isFullyDownloaded = isFullyDownloaded,
                        description = spLiveDetails?.description.orEmpty(),
                        missingOnYouTubeCount = spMissingTrackIds.size,
                        missingTrackIds = spMissingTrackIds,
                        errorMessage = spLiveDetails?.errorMessage,
                        canEditDetails = spLiveDetails?.canEditDetails == true,
                        canEditItems = spLiveDetails?.canEditItems == true,
                        canDelete = !isLikedPl,
                        trackUids = spLiveDetails?.trackUids.orEmpty(),
                        onBack = {
                            viewModel.ytPlaylistType.value = "Playlist"
                            onLibraryViewChange("MAIN")
                        },
                        onRetry = { spReloadTick++ },
                        onToggleSave = {
                            playlistToDelete = selectedPlaylistName
                            showOuterDeleteWarning = true
                        },
                        onDownloadAll = {
                            if (!isFullyDownloaded) {
                                downloadSongsBatchSecurely(context, selectedPlaylistName, spLiveTracks)
                            }
                        },
                        onPlayTrack = { clickedSong, orderedSongs, _ ->
                            viewModel.playOnlineSongWithAd(context, clickedSong, orderedSongs)
                        },
                        onShufflePlay = { orderedSongs ->
                            val shuffled = orderedSongs.shuffled()
                            if (shuffled.isNotEmpty()) viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled, isShuffle = true)
                        },
                        onTrackMenuClick = { song -> onOpenSongSheet(song) },
                        onPlayNextAll = { orderedSongs -> viewModel.enqueueOnlineSongs(context, orderedSongs, playNext = true) },
                        onAddToQueueAll = { orderedSongs -> viewModel.enqueueOnlineSongs(context, orderedSongs, playNext = false) },
                        onCopyToLocalPlaylist = { tracksToCopy -> songsToCopyToCustomPlaylist = tracksToCopy },
                        onEditDetails = { newName, newDesc ->
                            scope.launch {
                                val ok = SpotifyRepository.editSpotifyPlaylistDetails(
                                    context = context,
                                    playlistId = savedSourceId,
                                    name = newName,
                                    description = newDesc,
                                )
                                Toast.makeText(
                                    context,
                                    if (ok) "Spotify playlist updated" else "Could not update Spotify playlist",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                if (ok) spReloadTick++
                            }
                        },
                        onDeletePlaylist = {
                            playlistToDelete = selectedPlaylistName
                            showOuterDeleteWarning = true
                        },
                        onRemoveTrackFromSpotify = { targetSong, uid ->
                            scope.launch {
                                val ok = SpotifyRepository.removeTrackFromSpotifyPlaylist(context, savedSourceId, uid)
                                if (ok) {
                                    spLiveTracks = spLiveTracks.filterNot { it.id == targetSong.id }
                                    Toast.makeText(context, "Removed from Spotify playlist", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Could not remove track", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onMoveTrackInSpotify = { fromUid, beforeUid, reordered ->
                            spLiveTracks = reordered
                            scope.launch {
                                val ok = SpotifyRepository.moveTrackInSpotifyPlaylist(context, savedSourceId, fromUid, beforeUid)
                                if (!ok) {
                                    Toast.makeText(context, "Reorder failed — reloading", Toast.LENGTH_SHORT).show()
                                    spReloadTick++
                                }
                            }
                        },
                        bottomPadding = bottomListPadding,
                    )
                } else {
                MetroLibraryPlaylistScreen(
                    viewModel = viewModel,
                    playlistName = selectedPlaylistName,
                    dbType = dbType,
                    artworkUrl = displayCover,
                    songs = plSongs,
                    isFullyDownloaded = isFullyDownloaded,
                    isSpotifyPlaylist = isSpotifyLibraryPlaylist,
                    source = detailSource,
                    isEditable = isEditableCollection,
                    onBack = {
                        viewModel.ytPlaylistType.value = "Playlist"
                        onLibraryViewChange("MAIN")
                    },
                    onPlayTrack = { clickedSong, orderedSongs, index ->
                        if (dbType == "Podcast" || dbType == "Audiobook") {
                            val eps = orderedSongs.map { s ->
                                PodcastEpisode(
                                    id = s.id,
                                    title_original = s.name,
                                    audio = s.downloadUrl.ifBlank { "yt:${s.id}" },
                                    image = s.imageUrl,
                                    audio_length_sec = 0,
                                    podcast = PodcastInfo(s.artist),
                                )
                            }
                            playUnifiedMediaEpisode(context, viewModel, eps.getOrElse(index) { eps.first() }, eps)
                        } else if (clickedSong.downloadUrl.isEmpty()) {
                            val ytList = orderedSongs.map { PlayerViewModel.YtMusicTrack(it.id, it.name, it.artist, it.imageUrl) }
                            viewModel.playLytrixPlaylistWithAd(ytList, index, context)
                        } else {
                            viewModel.playOnlineSongWithAd(context, clickedSong, orderedSongs)
                        }
                    },
                    onShufflePlay = { orderedSongs ->
                        val shuffled = orderedSongs.shuffled()
                        val first = shuffled.first()
                        if (dbType == "Podcast" || dbType == "Audiobook") {
                            val eps = shuffled.map { s ->
                                PodcastEpisode(
                                    id = s.id,
                                    title_original = s.name,
                                    audio = s.downloadUrl.ifBlank { "yt:${s.id}" },
                                    image = s.imageUrl,
                                    audio_length_sec = 0,
                                    podcast = PodcastInfo(s.artist),
                                )
                            }
                            playUnifiedMediaEpisode(context, viewModel, eps.first(), eps)
                        } else if (first.downloadUrl.isEmpty()) {
                            val ytList = shuffled.map { PlayerViewModel.YtMusicTrack(it.id, it.name, it.artist, it.imageUrl) }
                            viewModel.playLytrixPlaylistWithAd(ytList, 0, context, isShuffle = true)
                        } else {
                            viewModel.playOnlineSongWithAd(context, first, shuffled, isShuffle = true)
                        }
                    },
                    onTrackMenuClick = { song ->
                        if (dbType == "Podcast" || dbType == "Audiobook") {
                            val kind = if (dbType == "Audiobook") MediaHubKind.AUDIOBOOK else MediaHubKind.PODCAST
                            val isYt = song.downloadUrl.isBlank() || song.downloadUrl.startsWith("yt:")
                            val sheetCard = MediaHubCard(
                                id = song.id,
                                title = song.name,
                                subtitle = song.artist,
                                imageUrl = song.imageUrl,
                                kind = kind,
                                source = if (isYt) MediaHubSource.YOUTUBE else MediaHubSource.APPLE,
                                isCollection = false,
                                audioUrl = song.downloadUrl.ifBlank { "yt:${song.id}" },
                            )
                            val sheetQueue = plSongs.map { s ->
                                val sYt = s.downloadUrl.isBlank() || s.downloadUrl.startsWith("yt:")
                                MediaHubCard(
                                    id = s.id,
                                    title = s.name,
                                    subtitle = s.artist,
                                    imageUrl = s.imageUrl,
                                    kind = kind,
                                    source = if (sYt) MediaHubSource.YOUTUBE else MediaHubSource.APPLE,
                                    isCollection = false,
                                    audioUrl = s.downloadUrl.ifBlank { "yt:${s.id}" },
                                )
                            }
                            onOpenMediaHubSheet(sheetCard, sheetQueue)
                        } else {
                            onOpenSongSheet(song)
                        }
                    },
                    onTrackLongClick = { song ->
                        if (isEditableCollection) songToRemoveFromPlaylist = song
                    },
                    onDownloadAll = {
                        if (dbType == "Podcast" || dbType == "Audiobook") {
                            val mp3Items = plSongs.filter { it.downloadUrl.isNotBlank() && !it.downloadUrl.startsWith("yt:") }
                            if (mp3Items.isEmpty()) {
                                Toast.makeText(context, "Stream-only YouTube episodes cannot be bulk downloaded", Toast.LENGTH_SHORT).show()
                            } else {
                                mp3Items.forEach { s ->
                                    val ep = PodcastEpisode(
                                        id = s.id,
                                        title_original = s.name,
                                        audio = s.downloadUrl,
                                        image = s.imageUrl,
                                        audio_length_sec = 0,
                                        podcast = PodcastInfo(s.artist),
                                    )
                                    if (dbType == "Audiobook") downloadAudiobookSecurely(context, ep) else downloadPodcastSecurely(context, ep)
                                }
                            }
                        } else if (!isFullyDownloaded) {
                            downloadSongsBatchSecurely(context, selectedPlaylistName, plSongs)
                        }
                    },
                    onRenameClick = {
                        if (isEditableCollection) {
                            playlistToRename = selectedPlaylistName
                            showOuterRenameDialog = true
                        }
                    },
                    onChangeCoverClick = {
                        if (isEditableCollection) showCoverMenu = true
                    },
                    onSyncYouTubeClick = if (detailSource.equals("YouTube", ignoreCase = true) && !savedSourceId.isNullOrBlank()) {
                        {
                            Toast.makeText(context, "Syncing from YouTube...", Toast.LENGTH_SHORT).show()
                            viewModel.saveYtPlaylistSilently(
                                id = savedSourceId,
                                type = dbType,
                                title = selectedPlaylistName,
                                thumbnailUrl = displayCover,
                                context = context,
                                callRemoteSave = false,
                            )
                            scope.launch {
                                delay(1800)
                                onRefresh()
                            }
                        }
                    } else null,
                    onSyncSpotifyClick = if (isSpotifyLibraryPlaylist && !savedSourceId.isNullOrBlank()) {
                        {
                            Toast.makeText(context, "Syncing from Spotify...", Toast.LENGTH_SHORT).show()
                            scope.launch(Dispatchers.IO) {
                                val synced = if (selectedPlaylistName.equals("Liked Songs", ignoreCase = true) ||
                                    savedSourceId.equals("collection", ignoreCase = true)
                                ) {
                                    SpotifyRepository.fetchLikedSongs(context)
                                } else {
                                    SpotifyRepository.fetchPlaylistTracks(context, savedSourceId, selectedPlaylistName)
                                }
                                val hasToken = if (synced.isEmpty()) !SpotifyAuth.ensureValidToken(context).isNullOrBlank() else true
                                withContext(Dispatchers.Main) {
                                    if (synced.isNotEmpty()) {
                                        onRefresh()
                                        Toast.makeText(context, "Synced ${synced.size} tracks from Spotify", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val msg = if (!hasToken) {
                                            "Spotify session expired — reconnect Spotify in Settings"
                                        } else {
                                            "Could not sync from Spotify"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    } else null,
                    onCopyToPlaylistClick = if (plSongs.isNotEmpty()) {
                        { songsToCopyToCustomPlaylist = plSongs }
                    } else null,
                    onSyncSaavnClick = if (detailSource.equals("JioSaavn", ignoreCase = true) && !savedSourceId.isNullOrBlank()) {
                        {
                            val isAlb = savedSourceId.startsWith("saavn_album_", ignoreCase = true) || dbType.equals("Album", ignoreCase = true)
                            val rawId = savedSourceId.removePrefix("saavn_album_").removePrefix("saavn_playlist_").removePrefix("saavn_")
                            Toast.makeText(context, "Syncing from JioSaavn...", Toast.LENGTH_SHORT).show()
                            scope.launch(Dispatchers.IO) {
                                val fetched = JioSaavnLiveRepository.fetchCollectionDetails(
                                    id = rawId,
                                    type = if (isAlb) SaavnItemType.ALBUM else SaavnItemType.PLAYLIST,
                                    titleHint = selectedPlaylistName,
                                    imageHint = displayCover,
                                )
                                withContext(Dispatchers.Main) {
                                    if (fetched != null && fetched.songs.isNotEmpty()) {
                                        val editor = plSongsPrefs.edit().clear()
                                        fetched.songs.forEach { s ->
                                            val obj = JSONObject().apply {
                                                put("id", s.id); put("title", s.name); put("name", s.name)
                                                put("artist", s.artist); put("imageUrl", s.imageUrl); put("downloadUrl", s.downloadUrl)
                                            }
                                            editor.putString(s.id, obj.toString())
                                        }
                                        editor.apply()
                                        plDetailPrefs.edit().putInt("count_$selectedPlaylistName", fetched.songs.size).apply()
                                        onRefresh()
                                        Toast.makeText(context, "Synced ${fetched.songs.size} tracks from JioSaavn", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Could not sync from JioSaavn", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    } else null,
                    onDeleteClick = {
                        playlistToDelete = selectedPlaylistName
                        showOuterDeleteWarning = true
                    },
                    bottomPadding = bottomListPadding,
                )
                }

                if (showCoverMenu && isEditableCollection) {
                    var coverUrlInput by remember(selectedPlaylistName, showCoverMenu) {
                        mutableStateOf(
                            customCoverUri?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }.orEmpty(),
                        )
                    }
                    AlertDialog(
                        onDismissRequest = { showCoverMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        title = { Text("Change Cover", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        showCoverMenu = false
                                        imagePickerLauncher.launch("image/*")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Choose from Gallery")
                                }
                                if (!isEditableYtPlaylist) {
                                    OutlinedTextField(
                                        value = coverUrlInput,
                                        onValueChange = { coverUrlInput = it },
                                        label = { Text("Or paste Image URL") },
                                        placeholder = { Text("https://...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (customCoverUri != null || isEditableYtPlaylist) {
                                    TextButton(
                                        onClick = {
                                            if (isEditableYtPlaylist) {
                                                showCoverMenu = false
                                                scope.launch {
                                                    val resetRes = com.musicplayer.lytrix.sync.YtmSyncMutations.resetYouTubePlaylistCover(
                                                        context = context,
                                                        playlistId = savedYtIdForEdit,
                                                    )
                                                    val remoteUrl = resetRes.getOrNull()
                                                    if (resetRes.isSuccess) {
                                                        if (!remoteUrl.isNullOrBlank()) {
                                                            coverPrefs.edit().putString(selectedPlaylistName, remoteUrl).apply()
                                                            customCoverUri = remoteUrl
                                                        } else {
                                                            coverPrefs.edit().remove(selectedPlaylistName).apply()
                                                            customCoverUri = null
                                                        }
                                                        onRefresh()
                                                        Toast.makeText(context, "YouTube cover reset", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "Could not reset YouTube cover", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            } else {
                                                coverPrefs.edit().remove(selectedPlaylistName).apply()
                                                val f = File(context.filesDir, "cover_${selectedPlaylistName.replace(" ", "_")}.jpg")
                                                if (f.exists()) f.delete()
                                                customCoverUri = null
                                                onRefresh()
                                                showCoverMenu = false
                                                Toast.makeText(context, "Cover reset to default", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.End),
                                    ) {
                                        Text("Reset to Default", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            if (!isEditableYtPlaylist) {
                                TextButton(
                                    enabled = coverUrlInput.trim().startsWith("http://", true) || coverUrlInput.trim().startsWith("https://", true),
                                    onClick = {
                                        val cleanUrl = coverUrlInput.trim()
                                        coverPrefs.edit().putString(selectedPlaylistName, cleanUrl).apply()
                                        customCoverUri = cleanUrl
                                        onRefresh()
                                        showCoverMenu = false
                                        Toast.makeText(context, "Cover updated", Toast.LENGTH_SHORT).show()
                                    },
                                ) { Text("Apply URL", fontWeight = FontWeight.Bold) }
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCoverMenu = false }) { Text("Cancel") }
                        },
                    )
                }

                if (showOuterDeleteWarning) {
                    AlertDialog(
                        onDismissRequest = { showOuterDeleteWarning = false },
                        containerColor = Color(0xFF1C1C1C),
                        title = { Text("Delete $dbType?", color = Color.White, fontWeight = FontWeight.Bold) },
                        text = { Text("Are you sure you want to delete this $dbType? This action cannot be undone.", color = Color.LightGray) },
                        confirmButton = {
                            TextButton(onClick = {
                                val dbNameDel = when (dbType) {
                                    "Album" -> "online_albums_meta"
                                    "Podcast" -> "online_podcasts_meta"
                                    "Audiobook" -> "online_audiobooks_meta"
                                    "ShowsPlaylist" -> "online_shows_playlists_meta"
                                    else -> "online_playlists_meta"
                                }
                                val prefixDel = when (dbType) {
                                    "Album" -> "online_album_"
                                    "Podcast" -> "online_podcast_"
                                    "Audiobook" -> "online_ab_"
                                    "ShowsPlaylist" -> "online_show_pl_"
                                    else -> "online_pl_"
                                }
                                val targetPrefs = context.getSharedPreferences(dbNameDel, Context.MODE_PRIVATE)
                                val deletedSource = sourcePrefs.getString(playlistToDelete, "").orEmpty()
                                val deletedSavedId = idPrefsMain.getString(playlistToDelete, "").orEmpty()
                                val isOwnerYtDel = targetPrefs.getBoolean("editable_$playlistToDelete", false)
                                syncDeletedCollectionWithRemote(
                                    context = context,
                                    scope = scope,
                                    source = deletedSource,
                                    savedId = deletedSavedId,
                                    isAlbum = dbType == "Album" || deletedSavedId.startsWith("spotify_album_"),
                                    isPodcast = dbType == "Podcast",
                                    isOwnerEditablePlaylist = isOwnerYtDel,
                                )
                                val set = targetPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                                set.remove(playlistToDelete)
                                targetPrefs.edit().putStringSet("names", set).remove("count_$playlistToDelete").remove("editable_$playlistToDelete").apply()
                                context.getSharedPreferences("$prefixDel$playlistToDelete", Context.MODE_PRIVATE).edit().clear().apply()
                                coverPrefs.edit().remove(playlistToDelete).apply()
                                idPrefsMain.edit().remove(playlistToDelete).apply()
                                sourcePrefs.edit().remove(playlistToDelete).apply()
                                val file = File(context.filesDir, "cover_${playlistToDelete.replace(" ", "_")}.jpg")
                                if (file.exists()) file.delete()
                                onRefresh()
                                showOuterDeleteWarning = false
                                onLibraryViewChange("MAIN")
                            }) { Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = { TextButton(onClick = { showOuterDeleteWarning = false }) { Text("Cancel", color = Color.White) } },
                    )
                }

                if (showOuterRenameDialog) {
                    DiscoverLibraryRenameDialog(
                        initialName = playlistToRename,
                        cardBgColor = cardBgColor,
                        accentColor = accentColor,
                        onSave = { trimmedNew ->
                            if (trimmedNew.isNotBlank() && trimmedNew != playlistToRename) {
                                val migratedCover = renameCollectionLocallyAndSync(
                                    context = context,
                                    scope = scope,
                                    metaPrefs = plDetailPrefs,
                                    songPrefix = prefix,
                                    coverPrefs = coverPrefs,
                                    sourcePrefs = sourcePrefs,
                                    idPrefs = idPrefsMain,
                                    pinnedPrefs = pinnedPrefs,
                                    oldName = playlistToRename,
                                    newName = trimmedNew,
                                )
                                onSelectedPlaylistNameChange(trimmedNew)
                                customCoverUri = migratedCover
                                onRefresh()
                                showOuterRenameDialog = false
                            }
                        },
                        onDismiss = { showOuterRenameDialog = false },
                    )
                }
            }
        }
    }

    val pendingCopyTracks = songsToCopyToCustomPlaylist
    if (pendingCopyTracks != null) {
        val customTargetNames = remember(allPlaylistData, refreshTriggerLocal) {
            allPlaylistData
                .filter { (it["source"] as? String).equals("Custom", ignoreCase = true) }
                .mapNotNull { it["name"] as? String }
        }
        CopyTracksToPlaylistDialog(
            tracks = pendingCopyTracks,
            customPlaylistNames = customTargetNames,
            onCopyToExisting = { targetName ->
                val added = SpotifyRepository.copySongsToCustomPlaylist(context, targetName, pendingCopyTracks)
                onRefresh()
                songsToCopyToCustomPlaylist = null
                Toast.makeText(
                    context,
                    if (added > 0) "Copied $added tracks to $targetName" else "All tracks already in $targetName",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onCreateAndCopy = { name ->
                val added = SpotifyRepository.copySongsToCustomPlaylist(context, name, pendingCopyTracks)
                onRefresh()
                songsToCopyToCustomPlaylist = null
                Toast.makeText(context, "Copied $added tracks to $name", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { songsToCopyToCustomPlaylist = null },
        )
    }
}

@Composable
private fun DiscoverLibrarySecondaryView(
    currentLibraryView: String,
    likedSongsLocal: List<JioSaavnSong>,
    downloadedSongsLocal: List<JioSaavnSong>,
    likedPodcastsListLocal: List<PodcastEpisode>,
    likedAudiobooksListLocal: List<PodcastEpisode>,
    downloadedPodcastsLocal: List<PodcastEntity>,
    downloadedAudiobooksLocal: List<PodcastEpisode>,
    bgColor: Color,
    bottomListPadding: Dp,
    context: Context,
    viewModel: PlayerViewModel,
    podcastDao: PodcastDao,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    when (currentLibraryView) {
        "LIKED" -> {
            val lazyListState = rememberLazyListState()
            val heroScope = rememberCoroutineScope()
            val isScrolled by remember { derivedStateOf { lazyListState.firstVisibleItemIndex > 0 } }
            val reversedLiked = remember(likedSongsLocal) { likedSongsLocal.reversed() }
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomListPadding),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    item(key = "liked_hero") {
                        LytrixMediaDetailHero(
                            title = "Liked Songs",
                            songCount = reversedLiked.size,
                            thumbnailUrl = reversedLiked.firstOrNull()?.imageUrl ?: "",
                            onPlay = {
                                if (reversedLiked.isNotEmpty()) {
                                    viewModel.playOnlineSongWithAd(context, reversedLiked.first(), reversedLiked)
                                }
                            },
                            onShuffle = {
                                if (reversedLiked.isNotEmpty()) {
                                    val shuffledLiked = reversedLiked.shuffled()
                                    viewModel.playOnlineSongWithAd(context, shuffledLiked.first(), shuffledLiked, isShuffle = true)
                                }
                            },
                            onScrollToList = if (reversedLiked.isNotEmpty()) {
                                { heroScope.launch { lazyListState.animateScrollToItem(1) } }
                            } else null,
                        )
                    }
                    items(count = reversedLiked.size, key = { idx -> "liked_${reversedLiked[idx].id}_$idx" }) { idx ->
                        val song = reversedLiked[idx]
                        val isActive = isDiscoverSongActive(currentSong, song)
                        DiscoverGroupedOnlineSongRow(
                            index = idx,
                            count = reversedLiked.size,
                            song = song,
                            isCurrent = isActive,
                            isPlaying = isActive && isPlaying,
                            onClick = { viewModel.playOnlineSongWithAd(context, song, reversedLiked) },
                            onMoreClick = { onSongMoreClick(song) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isScrolled) bgColor else Color.Transparent)
                        .padding(top = 32.dp, start = 8.dp, end = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            }
        }
        "LIKED_PODCASTS" -> {
            MetroLibraryMediaCollectionScreen(
                title = "Liked Podcasts",
                subtitle = "${likedPodcastsListLocal.size} episodes",
                kind = MediaHubKind.PODCAST,
                episodes = likedPodcastsListLocal,
                isDownloadedView = false,
                context = context,
                viewModel = viewModel,
                onBack = onBack,
                onToggleLike = { ep ->
                    toggleMediaHubEpisodeLiked(context, MediaHubKind.PODCAST, ep)
                    onRefresh()
                },
                onDownload = { ep -> downloadPodcastSecurely(context, ep) },
                bottomPadding = bottomListPadding,
            )
        }
        "LIKED_AUDIOBOOKS" -> {
            MetroLibraryMediaCollectionScreen(
                title = "Liked Audiobooks",
                subtitle = "${likedAudiobooksListLocal.size} items",
                kind = MediaHubKind.AUDIOBOOK,
                episodes = likedAudiobooksListLocal,
                isDownloadedView = false,
                context = context,
                viewModel = viewModel,
                onBack = onBack,
                onToggleLike = { ep ->
                    toggleMediaHubEpisodeLiked(context, MediaHubKind.AUDIOBOOK, ep)
                    onRefresh()
                },
                onDownload = { ep -> downloadAudiobookSecurely(context, ep) },
                bottomPadding = bottomListPadding,
            )
        }
        "PODCAST_DOWNLOADS" -> {
            val dlPodcastEpisodes = remember(downloadedPodcastsLocal) {
                downloadedPodcastsLocal.map { dbPodcast ->
                    PodcastEpisode(
                        id = dbPodcast.id,
                        title_original = dbPodcast.title,
                        audio = dbPodcast.audioUrl,
                        image = dbPodcast.image,
                        audio_length_sec = (dbPodcast.durationMs / 1000).toInt(),
                        podcast = PodcastInfo(dbPodcast.publisher),
                    )
                }
            }
            MetroLibraryMediaCollectionScreen(
                title = "Downloaded Podcasts",
                subtitle = "${dlPodcastEpisodes.size} offline episodes",
                kind = MediaHubKind.PODCAST,
                episodes = dlPodcastEpisodes,
                isDownloadedView = true,
                context = context,
                viewModel = viewModel,
                onBack = onBack,
                onToggleLike = { },
                onEpisodeClick = { clickedEp, queue ->
                    val offlineQueue = queue.map { ep ->
                        val localPath = context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS)?.absolutePath + "/${ep.id}.mp3"
                        Song(
                            id = ep.id.hashCode().toLong(),
                            title = ep.title_original ?: "Podcast",
                            artist = ep.podcast?.publisher_original ?: "Podcast",
                            album = "Offline Podcast",
                            duration = ep.audio_length_sec * 1000L,
                            uriString = "file://$localPath",
                            filePath = "OFFLINE_PODCAST",
                            albumArtUriString = ep.image ?: "",
                            isVideo = false,
                            hasLyrics = false,
                        )
                    }
                    val target = offlineQueue.firstOrNull { it.id == clickedEp.id.hashCode().toLong() } ?: offlineQueue.first()
                    viewModel.playSong(target, offlineQueue)
                },
                onDeleteDownload = { ep ->
                    val match = downloadedPodcastsLocal.firstOrNull { it.id == ep.id }
                    if (match != null) {
                        val localFile = File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "${match.id}.mp3")
                        if (localFile.exists()) localFile.delete()
                        scope.launch(Dispatchers.IO) { podcastDao.deletePodcast(match) }
                    }
                },
                bottomPadding = bottomListPadding,
            )
        }
        "AUDIOBOOK_DOWNLOADS" -> {
            MetroLibraryMediaCollectionScreen(
                title = "Downloaded Audiobooks",
                subtitle = "${downloadedAudiobooksLocal.size} offline books",
                kind = MediaHubKind.AUDIOBOOK,
                episodes = downloadedAudiobooksLocal,
                isDownloadedView = true,
                context = context,
                viewModel = viewModel,
                onBack = onBack,
                onToggleLike = { },
                onEpisodeClick = { clickedEp, queue ->
                    val offlineQueue = queue.map { ep ->
                        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "AB_${ep.id}.mp3")
                        Song(
                            id = ep.id.hashCode().toLong(),
                            title = ep.title_original ?: "Audiobook",
                            artist = ep.podcast?.publisher_original ?: "Audiobook",
                            album = "Offline Audiobook",
                            duration = ep.audio_length_sec * 1000L,
                            uriString = "file://${file.absolutePath}",
                            filePath = "OFFLINE_PODCAST",
                            albumArtUriString = ep.image ?: "",
                            isVideo = false,
                            hasLyrics = false,
                        )
                    }
                    val target = offlineQueue.firstOrNull { it.id == clickedEp.id.hashCode().toLong() } ?: offlineQueue.first()
                    viewModel.playSong(target, offlineQueue)
                },
                onDeleteDownload = { ep ->
                    val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "AB_${ep.id}.mp3")
                    if (file.exists()) file.delete()
                    context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE)
                        .edit().remove("audiobook_${ep.id}").apply()
                    onRefresh()
                },
                bottomPadding = bottomListPadding,
            )
        }
        "DOWNLOADS" -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp, bottom = 12.dp, start = 8.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = "Downloaded",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomListPadding),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    items(count = downloadedSongsLocal.size, key = { idx -> "dl_${downloadedSongsLocal[idx].id}_$idx" }) { idx ->
                        val song = downloadedSongsLocal[idx]
                        val isActive = isDiscoverSongActive(currentSong, song)
                        DiscoverGroupedOnlineSongRow(
                            index = idx,
                            count = downloadedSongsLocal.size,
                            song = song,
                            isCurrent = isActive,
                            isPlaying = isActive && isPlaying,
                            onClick = { viewModel.playOnlineSongWithAd(context, song, downloadedSongsLocal) },
                            onMoreClick = { onSongMoreClick(song) },
                        )
                    }
                }
            }
        }
        "TOP_100" -> {
            val historyDao = remember { AppDatabase.getDatabase(context).onlineHistoryDao() }
            val allHistory by historyDao.getAllOnlineHistory().collectAsState(initial = emptyList())
            val topSongs = remember(allHistory) {
                allHistory.groupBy { it.songId }
                    .values
                    .sortedByDescending { it.size }
                    .take(100)
                    .mapNotNull { list ->
                        val latest = list.firstOrNull() ?: return@mapNotNull null
                        JioSaavnSong(
                            id = latest.songId,
                            name = latest.title,
                            artist = "${latest.artist} • ${list.size} plays",
                            imageUrl = latest.imageUrl,
                            downloadUrl = latest.uriString,
                        )
                    }
            }
            var topDownloadedCount by remember { mutableStateOf(0) }
            LaunchedEffect(topSongs) {
                topDownloadedCount = topSongs.count { DownloadFileHelper.isSongDownloaded(context, it.id, it.name) }
            }
            MetroLibraryPlaylistScreen(
                viewModel = viewModel,
                playlistName = "My top 100",
                dbType = "Playlist",
                artworkUrl = topSongs.firstOrNull()?.imageUrl.orEmpty(),
                songs = topSongs,
                isFullyDownloaded = topSongs.isNotEmpty() && topDownloadedCount == topSongs.size,
                isSpotifyPlaylist = false,
                source = "Auto",
                isEditable = false,
                onBack = onBack,
                onPlayTrack = { clickedSong, orderedSongs, _ ->
                    viewModel.playOnlineSongWithAd(context, clickedSong, orderedSongs)
                },
                onShufflePlay = { orderedSongs ->
                    val shuffled = orderedSongs.shuffled()
                    if (shuffled.isNotEmpty()) viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled)
                },
                onTrackMenuClick = { song -> onSongMoreClick(song) },
                onTrackLongClick = { song -> onSongMoreClick(song) },
                onDownloadAll = {
                    downloadSongsBatchSecurely(context, "My Top 100", topSongs)
                },
                onRenameClick = {},
                onChangeCoverClick = {},
                onDeleteClick = {},
                bottomPadding = bottomListPadding,
            )
        }
        "CACHED_SONGS" -> {
            val historyDao = remember { AppDatabase.getDatabase(context).onlineHistoryDao() }
            val allHistory by historyDao.getAllOnlineHistory().collectAsState(initial = emptyList())
            val cachedSongs = remember(allHistory) {
                val keys = SongAudioCacheManager.getCachedResourceKeys(context)
                if (keys.isEmpty()) {
                    emptyList()
                } else {
                    allHistory.distinctBy { it.songId }.filter { h ->
                        keys.contains("yt_${h.songId}") || keys.contains("saavn_${h.songId}") || keys.contains(h.songId)
                    }.map { h ->
                        JioSaavnSong(
                            id = h.songId,
                            name = h.title,
                            artist = h.artist,
                            imageUrl = h.imageUrl,
                            downloadUrl = h.uriString,
                        )
                    }
                }
            }
            var cachedDownloadedCount by remember { mutableStateOf(0) }
            LaunchedEffect(cachedSongs) {
                cachedDownloadedCount = cachedSongs.count { DownloadFileHelper.isSongDownloaded(context, it.id, it.name) }
            }
            MetroLibraryPlaylistScreen(
                viewModel = viewModel,
                playlistName = "Cached",
                dbType = "Playlist",
                artworkUrl = cachedSongs.firstOrNull()?.imageUrl.orEmpty(),
                songs = cachedSongs,
                isFullyDownloaded = cachedSongs.isNotEmpty() && cachedDownloadedCount == cachedSongs.size,
                isSpotifyPlaylist = false,
                source = "Auto",
                isEditable = false,
                onBack = onBack,
                onPlayTrack = { clickedSong, orderedSongs, _ ->
                    viewModel.playOnlineSongWithAd(context, clickedSong, orderedSongs)
                },
                onShufflePlay = { orderedSongs ->
                    val shuffled = orderedSongs.shuffled()
                    if (shuffled.isNotEmpty()) viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled)
                },
                onTrackMenuClick = { song -> onSongMoreClick(song) },
                onTrackLongClick = { song -> onSongMoreClick(song) },
                onDownloadAll = {
                    downloadSongsBatchSecurely(context, "Cached", cachedSongs)
                },
                onRenameClick = {},
                onChangeCoverClick = {},
                onDeleteClick = {},
                bottomPadding = bottomListPadding,
            )
        }
    }
}

private fun syncDeletedCollectionWithRemote(
    context: Context,
    scope: CoroutineScope,
    source: String,
    savedId: String,
    isAlbum: Boolean,
    isPodcast: Boolean,
    isOwnerEditablePlaylist: Boolean,
) {
    if (savedId.isBlank()) return
    when {
        source.equals("Spotify", ignoreCase = true) -> {
            scope.launch(Dispatchers.IO) {
                SpotifyRepository.setSpotifyCollectionInAccount(
                    context = context,
                    collectionId = savedId,
                    isAlbum = isAlbum,
                    save = false,
                )
            }
        }
        source.contains("YouTube Sync", ignoreCase = true) ||
            (source.equals("YouTube", ignoreCase = true) && !savedId.startsWith("saavn_")) -> {
            scope.launch(Dispatchers.IO) {
                com.musicplayer.lytrix.sync.YtmSyncMutations.deleteOrUnsaveYouTubeCollection(
                    context = context,
                    collectionId = savedId,
                    isAlbum = isAlbum,
                    isPodcast = isPodcast,
                    isOwnerEditablePlaylist = isOwnerEditablePlaylist,
                )
            }
        }
    }
}

private fun renameCollectionLocallyAndSync(
    context: Context,
    scope: CoroutineScope,
    metaPrefs: SharedPreferences,
    songPrefix: String,
    coverPrefs: SharedPreferences,
    sourcePrefs: SharedPreferences,
    idPrefs: SharedPreferences,
    pinnedPrefs: SharedPreferences,
    oldName: String,
    newName: String,
): String? {
    val set = metaPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
    set.remove(oldName)
    set.add(newName)
    val oldCount = metaPrefs.getInt("count_$oldName", -1)
    val oldEditable = metaPrefs.getBoolean("editable_$oldName", false)
    metaPrefs.edit()
        .putStringSet("names", set)
        .remove("count_$oldName")
        .remove("editable_$oldName")
        .apply {
            if (oldCount >= 0) putInt("count_$newName", oldCount)
            if (oldEditable) putBoolean("editable_$newName", true)
        }
        .apply()

    val oldSongsPrefs = context.getSharedPreferences("$songPrefix$oldName", Context.MODE_PRIVATE)
    val newSongsPrefs = context.getSharedPreferences("$songPrefix$newName", Context.MODE_PRIVATE)
    val editor = newSongsPrefs.edit()
    oldSongsPrefs.all.forEach { (key, value) -> editor.putString(key, value.toString()) }
    editor.apply()
    oldSongsPrefs.edit().clear().apply()

    val oldFile = File(context.filesDir, "cover_${oldName.replace(" ", "_")}.jpg")
    val newFile = File(context.filesDir, "cover_${newName.replace(" ", "_")}.jpg")
    val coverUri = coverPrefs.getString(oldName, null)
    val migratedCover = if (oldFile.exists() && coverUri == oldFile.absolutePath) {
        oldFile.renameTo(newFile)
        newFile.absolutePath
    } else {
        if (oldFile.exists()) oldFile.renameTo(newFile)
        coverUri
    }
    if (migratedCover != null) coverPrefs.edit().remove(oldName).putString(newName, migratedCover).apply()

    val timePrefsLocal = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
    val oldTime = timePrefsLocal.getLong(oldName, System.currentTimeMillis())
    timePrefsLocal.edit().remove(oldName).putLong(newName, oldTime).apply()

    val oldSource = sourcePrefs.getString(oldName, "Custom") ?: "Custom"
    sourcePrefs.edit().remove(oldName).putString(newName, oldSource).apply()

    val oldSavedId = idPrefs.getString(oldName, null)
    if (oldSavedId != null) {
        idPrefs.edit().remove(oldName).putString(newName, oldSavedId).apply()
    }

    val pinnedSet = pinnedPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
    if (pinnedSet.remove(oldName)) {
        pinnedSet.add(newName)
        pinnedPrefs.edit().putStringSet("names", pinnedSet).apply()
    }

    if (oldEditable && !oldSavedId.isNullOrBlank() &&
        (oldSource.contains("YouTube Sync", ignoreCase = true) || oldSource.equals("YouTube", ignoreCase = true))
    ) {
        scope.launch(Dispatchers.IO) {
            com.musicplayer.lytrix.sync.YtmSyncMutations.renameYouTubePlaylist(context, oldSavedId, newName)
        }
    }
    return migratedCover
}
