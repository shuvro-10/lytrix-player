@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.listentogether.replyPreviewText

import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.data.preferences.dataStore

import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.imageLoader
import com.musicplayer.lytrix.data.SongScanner
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.service.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Deferred
import kotlin.random.Random

// 🔥 DataStore Imports
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import com.musicplayer.lytrix.LytrixSongItem
import com.musicplayer.lytrix.RetrofitInstance
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.ServiceList
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.MusicVideoCounterpart
import com.musicplayer.lytrix.innertube.CounterpartPositionMap
import com.musicplayer.lytrix.innertube.CounterpartSegment
import com.musicplayer.lytrix.utils.InnerTubeXPlayer
import com.musicplayer.lytrix.innertube.pages.HomePage
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.utils.completed
import org.schabi.newpipe.extractor.timeago.patterns.it
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.musicplayer.lytrix.shazam.Shazam
import com.musicplayer.lytrix.shazam.ShazamSignatureGenerator
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.musicplayer.lytrix.model.ListenRoom
import com.musicplayer.lytrix.model.RoomMember
import com.musicplayer.lytrix.model.SyncState
import com.musicplayer.lytrix.listentogether.metro.MetroManager
import com.musicplayer.lytrix.listentogether.metro.MetroRoomRole
import com.musicplayer.lytrix.listentogether.metro.PlaybackActions
import com.musicplayer.lytrix.listentogether.metro.TrackInfo
import kotlinx.coroutines.tasks.await


internal fun PlayerViewModel.remainingExploreChips(): List<com.musicplayer.lytrix.innertube.pages.HomePage.Chip> {
    return _archiveToonMoods.value
        .filter { chip ->
            val p = chip.endpoint?.params
            !p.isNullOrBlank() &&
                !chip.title.contains("Podcast", ignoreCase = true) &&
                "${chip.title.lowercase()}|$p" !in usedExploreChipKeys
        }
        .distinctBy { it.endpoint?.params }
}

fun PlayerViewModel.loadNextExploreChipFeed() {
    if (_isLoadingExploreChipFeed.value) return
    val nextChip = remainingExploreChips().firstOrNull()
    if (nextChip == null) {
        _hasMoreExploreChipFeeds.value = false
        return
    }
    val chipKey = "${nextChip.title.lowercase()}|${nextChip.endpoint?.params.orEmpty()}"
    usedExploreChipKeys.add(chipKey)
    _isLoadingExploreChipFeed.value = true
    exploreChipFeedJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val page = com.musicplayer.lytrix.innertube.YouTube.home(params = nextChip.endpoint?.params).getOrNull()
            val existingItemSets = (_exploreYtMusicSections.value + _exploreChipFeeds.value.flatMap { it.sections })
                .map { sec -> sec.tracks.map { it.id }.toSet() }
                .toMutableList()
            val notInterested = _notInterestedSongIds.value
            val parsed = page?.sections.orEmpty().mapNotNull { section ->
                val tracks = section.items
                    .mapNotNull { it.toYtMusicTrack() }
                    .distinctBy { it.id }
                    .filterNot { notInterested.contains(it.id) }
                if (tracks.isEmpty()) return@mapNotNull null
                val idSet = tracks.map { it.id }.toSet()
                if (existingItemSets.any { it == idSet }) return@mapNotNull null
                existingItemSets.add(idSet)
                PlayerViewModel.YtMusicSection(
                    title = section.title,
                    tracks = tracks,
                    subtitle = section.label,
                    iconUrl = section.thumbnail,
                    artistId = section.endpoint?.takeIf { it.isArtistEndpoint }?.browseId,
                    browseId = section.endpoint?.browseId,
                    params = section.endpoint?.params,
                )
            }
            if (parsed.isNotEmpty()) {
                _exploreChipFeeds.value = _exploreChipFeeds.value + PlayerViewModel.YtChipFeedGroup(
                    chipTitle = nextChip.title,
                    chipParams = nextChip.endpoint?.params,
                    sections = parsed,
                )
            }
        } catch (e: Throwable) {
            android.util.Log.e("EXPLORE_DEBUG", "loadNextExploreChipFeed failed: ${e.message}", e)
        } finally {
            _isLoadingExploreChipFeed.value = false
            _hasMoreExploreChipFeeds.value = remainingExploreChips().isNotEmpty()
        }
    }
}

suspend fun PlayerViewModel.fetchBrowseSectionTracks(browseId: String, params: String?): List<PlayerViewModel.YtMusicTrack> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val browse = com.musicplayer.lytrix.innertube.YouTube.browse(browseId, params).getOrNull()
            val tracks = browse?.items.orEmpty()
                .flatMap { it.items }
                .mapNotNull { it.toYtMusicTrack() }
                .distinctBy { it.id }
            if (tracks.isNotEmpty()) return@withContext tracks
            val homeFallback = com.musicplayer.lytrix.innertube.YouTube.home(params = params).getOrNull()
            homeFallback?.sections.orEmpty()
                .flatMap { it.items }
                .mapNotNull { it.toYtMusicTrack() }
                .distinctBy { it.id }
        } catch (_: Throwable) {
            emptyList()
        }
    }

fun PlayerViewModel.loadArchiveToonData(chip: com.musicplayer.lytrix.innertube.pages.HomePage.Chip? = null) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            if (com.musicplayer.lytrix.innertube.YouTube.cookie.isNullOrBlank()) {
                appContext?.let { ctx ->
                    try {
                        val pref = com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager(ctx)
                        val c = pref.cookie.first()
                        if (c.isNotBlank()) {
                            val vd = pref.visitorData.first()
                            val ds = pref.dataSyncId.first()
                            val au = pref.authUser.first()
                            val ul = pref.useLoginForBrowse.first()
                            com.musicplayer.lytrix.innertube.YouTube.authState = com.musicplayer.lytrix.innertube.PlaybackAuthState(
                                cookie = c,
                                visitorData = vd.ifBlank { null },
                                dataSyncId = ds.ifBlank { null },
                                authUser = au.ifBlank { null }
                            )
                            com.musicplayer.lytrix.innertube.YouTube.useLoginForBrowse = ul
                        }

                    } catch (_: Exception) {}
                }
            }

            if (chip != null) {
                _homeYtMusicSections.value = emptyList()
            } else {
                _featuredCards.value = emptyList()
                exploreChipFeedJob?.cancel()
                usedExploreChipKeys.clear()
                _exploreChipFeeds.value = emptyList()
                _isLoadingExploreChipFeed.value = false
                if (_exploreMoodSections.value.isEmpty() && _explorePageMoods.value.isEmpty()) {
                    loadExploreMoods()
                }
            }

            if (chip?.title?.contains("Podcast", ignoreCase = true) == true && chip.endpoint?.params == null) {
                // Fallback only when the chip has no YouTube params (e.g. guest or missing from initial cloud)
                val podcastSections = mutableListOf<PlayerViewModel.YtMusicSection>()
                try {
                    val savedShows = com.musicplayer.lytrix.innertube.YouTube.savedPodcastShows().getOrNull()
                    val showTracks = savedShows?.mapNotNull { it.toYtMusicTrack() }?.filter { it.id != "SE" && it.id != "VLSE" }
                    if (!showTracks.isNullOrEmpty()) {
                        podcastSections.add(PlayerViewModel.YtMusicSection("Your Shows", showTracks))
                    }

                    val laterEpisodes = com.musicplayer.lytrix.innertube.YouTube.episodesForLater().getOrNull()
                    val laterTracks = laterEpisodes?.mapNotNull { it.toYtMusicTrack() }
                    if (!laterTracks.isNullOrEmpty()) {
                        podcastSections.add(PlayerViewModel.YtMusicSection("Episodes for Later", laterTracks))
                    }

                    val showsSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                        "Podcasts",
                        com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PODCAST,
                        useAccountContext = false
                    ).getOrNull()
                    showsSearch?.items?.mapNotNull { it.toYtMusicTrack() }?.takeIf { it.isNotEmpty() }?.let {
                        podcastSections.add(PlayerViewModel.YtMusicSection("Shows for you", it))
                    }

                    val episodesSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                        "Episodes",
                        com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_EPISODE,
                        useAccountContext = false
                    ).getOrNull()
                    episodesSearch?.items?.mapNotNull { it.toYtMusicTrack() }?.takeIf { it.isNotEmpty() }?.let {
                        podcastSections.add(PlayerViewModel.YtMusicSection("Episodes for you", it))
                    }

                } catch (_: Exception) {}
                _homeYtMusicSections.value = podcastSections
                return@launch
            }

            val result = com.musicplayer.lytrix.innertube.YouTube.home(params = chip?.endpoint?.params)
            val homePage = result.getOrNull()
            if (homePage != null) {
                if (chip == null && homePage.chips != null) {
                    _archiveToonMoods.value = homePage.chips!!
                    _hasMoreExploreChipFeeds.value = remainingExploreChips().isNotEmpty()
                }

                val finalSections = mutableListOf<PlayerViewModel.YtMusicSection>()
                val localSections = getLocalYtSections()
                val remoteSections = mutableListOf<PlayerViewModel.YtMusicSection>()
                var remoteHasQuickPicks = false
                var remoteHasKeepListening = false
                homePage.sections.forEach { section ->
                    if (section.title.contains("Quick pick", ignoreCase = true)) remoteHasQuickPicks = true
                    if (section.title.contains("Listen again", ignoreCase = true) ||
                        section.title.contains("Keep listening", ignoreCase = true) ||
                        section.endpoint?.browseId?.startsWith("FEmusic_listen_again") == true
                    ) {
                        remoteHasKeepListening = true
                    }
                    val sectionTracks = section.items.mapNotNull { ytItem ->
                        ytItem.toYtMusicTrack()
                    }.distinctBy { it.id }

                    if (sectionTracks.isNotEmpty()) {
                        remoteSections.add(
                            PlayerViewModel.YtMusicSection(
                                title = section.title,
                                tracks = sectionTracks,
                                subtitle = section.label,
                                iconUrl = section.thumbnail,
                                artistId = section.endpoint?.takeIf { it.isArtistEndpoint }?.browseId,
                                browseId = section.endpoint?.browseId,
                                params = section.endpoint?.params,
                            )
                        )
                    }
                }

                if (chip == null) {
                    if (!remoteHasKeepListening) {
                        localSections.find { it.title == "Keep listening" }?.let { finalSections.add(it) }
                    }
                    if (remoteHasQuickPicks) {
                        remoteSections.find { it.title.contains("Quick pick", ignoreCase = true) }?.let { finalSections.add(it) }
                    } else {
                        localSections.find { it.title == "Your Quick picks" || it.title == "Quick picks" }?.let { finalSections.add(it) }
                    }
                }

                val communitySections = mutableListOf<PlayerViewModel.YtMusicSection>()
                val standardRemoteSections = mutableListOf<PlayerViewModel.YtMusicSection>()
                remoteSections.forEach { section ->
                    val isCommunity = section.title.contains("trending community", ignoreCase = true)
                    if (isCommunity && section.tracks.isNotEmpty()) {
                        communitySections.add(section)
                    } else {
                        standardRemoteSections.add(section)
                    }
                }

                if (chip == null) {
                    _communityPlaylistSections.value = communitySections
                    val newFeaturedCards = communitySections.flatMap { it.tracks }.map { track ->
                        PlayerViewModel.FeaturedPlaylistCard(
                            id = track.id,
                            title = track.title,
                            subtitle = track.playCount.takeIf { it.isNotBlank() } ?: track.artist,
                            thumbnailUrl = track.thumbnailUrl
                        )
                    }

                    _featuredCards.value = newFeaturedCards
                    if (newFeaturedCards.isNotEmpty()) {
                        loadPlaylistPreviews(newFeaturedCards)
                    }
                }

                finalSections.addAll(standardRemoteSections.filterNot { it.title.contains("Quick pick", ignoreCase = true) })
                if (chip == null) {
                    // Ensure "Shows for you" is present in the main feed if user has saved podcast shows
                    val isAuth = com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() || !com.musicplayer.lytrix.innertube.YouTube.cookie.isNullOrBlank()
                    if (isAuth) {
                        try {
                            val savedShows = com.musicplayer.lytrix.innertube.YouTube.savedPodcastShows().getOrNull()
                            val showTracks = savedShows?.mapNotNull { it.toYtMusicTrack() }?.filter { it.id != "SE" && it.id != "VLSE" }
                            if (!showTracks.isNullOrEmpty()) {
                                finalSections.removeAll { it.title.equals("Shows for you", ignoreCase = true) }
                                val insertIdx = if (finalSections.size > 1) 1 else finalSections.size
                                finalSections.add(insertIdx, PlayerViewModel.YtMusicSection("Shows for you", showTracks))
                            }

                        } catch (_: Exception) {}
                    }
                }

                if (chip?.title?.contains("Podcast", ignoreCase = true) == true) {
                    try {
                        val laterEpisodes = com.musicplayer.lytrix.innertube.YouTube.episodesForLater().getOrNull()
                        val laterTracks = laterEpisodes?.mapNotNull { it.toYtMusicTrack() }
                        if (!laterTracks.isNullOrEmpty()) {
                            finalSections.add(0, PlayerViewModel.YtMusicSection("Episodes for Later", laterTracks))
                        }

                    } catch (_: Exception) {}
                }

                val filterCfg = appContext?.let {
                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it)
                }
                val filteredSections = finalSections.map { sec ->
                    sec.copy(tracks = sec.tracks.filterNot { track ->
                        _notInterestedSongIds.value.contains(track.id) ||
                            (filterCfg != null && com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                                artist = track.artist,
                                explicit = track.explicit,
                                config = filterCfg,
                            ))
                    })
                }.filter { it.tracks.isNotEmpty() }.toMutableList()
                if (chip == null) {
                    _exploreYtMusicSections.value = filteredSections
                    loadExpandedExploreSections()
                }
                else _homeYtMusicSections.value = filteredSections
                loadSpeedDial() // Refresh speed dial with home sections (Meld-style)
                // 🔥 Fetch continuations dynamically (like YouTube Music & Meld)
                var currentContinuation = homePage.continuation
                var fetchCount = 0
                while (currentContinuation != null && fetchCount < 5) { // up to 5 more pages
                    val nextResult = com.musicplayer.lytrix.innertube.YouTube.home(continuation = currentContinuation)
                    val nextHomePage = nextResult.getOrNull() ?: break
                    val moreCommunity = mutableListOf<PlayerViewModel.YtMusicSection>()
                    val moreStandard = mutableListOf<PlayerViewModel.YtMusicSection>()
                    nextHomePage.sections.forEach { section ->
                        val sectionTracks = section.items.mapNotNull { ytItem -> ytItem.toYtMusicTrack() }.distinctBy { it.id }
                        if (sectionTracks.isNotEmpty()) {
                            val sec = PlayerViewModel.YtMusicSection(
                                title = section.title,
                                tracks = sectionTracks,
                                subtitle = section.label,
                                iconUrl = section.thumbnail,
                                artistId = section.endpoint?.takeIf { it.isArtistEndpoint }?.browseId,
                                browseId = section.endpoint?.browseId,
                                params = section.endpoint?.params,
                            )
                            if (section.title.contains("trending community", ignoreCase = true)) {
                                moreCommunity.add(sec)
                            } else {
                                moreStandard.add(sec)
                            }
                        }
                    }

                    if (chip == null && moreCommunity.isNotEmpty()) {
                        val currentCards = _featuredCards.value.toMutableList()
                        val newCards = moreCommunity.flatMap { it.tracks }.map { track ->
                            PlayerViewModel.FeaturedPlaylistCard(track.id, track.title, track.playCount.takeIf { it.isNotBlank() } ?: track.artist, track.thumbnailUrl)
                        }

                        if (newCards.isNotEmpty()) {
                            currentCards.addAll(newCards)
                            _featuredCards.value = currentCards
                            loadPlaylistPreviews(newCards)
                        }
                    }

                    if (moreStandard.isNotEmpty()) {
                        val contFilterCfg = appContext?.let {
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it)
                        }
                        val notInterested = _notInterestedSongIds.value
                        val cleanedMore = moreStandard.mapNotNull { sec ->
                            val cleanTracks = sec.tracks.filterNot { track ->
                                notInterested.contains(track.id) ||
                                    (contFilterCfg != null && com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                                        artist = track.artist,
                                        explicit = track.explicit,
                                        config = contFilterCfg,
                                    ))
                            }
                            if (cleanTracks.isEmpty()) null else sec.copy(tracks = cleanTracks)
                        }
                        if (chip == null) {
                            val current = _exploreYtMusicSections.value
                            val existingTitles = current.map { it.title.trim().lowercase() }.toSet()
                            val deduped = cleanedMore.filterNot { it.title.trim().lowercase() in existingTitles }
                            if (deduped.isNotEmpty()) {
                                _exploreYtMusicSections.value = current + deduped
                            }
                        } else {
                            val current = _homeYtMusicSections.value
                            val existingTitles = current.map { it.title.trim().lowercase() }.toSet()
                            val deduped = cleanedMore.filterNot { it.title.trim().lowercase() in existingTitles }
                            if (deduped.isNotEmpty()) {
                                _homeYtMusicSections.value = current + deduped
                            }
                        }
                    }

                    currentContinuation = nextHomePage.continuation
                    fetchCount++
                }
            }

        } catch (e: Throwable) { e.printStackTrace() } // 🔥 Throwable দেওয়া হলো যাতে ক্র্যাশ না করে
    }
}

internal fun PlayerViewModel.ensureRelatedNetworkRecoveryCallback() {
    val ctx = appContext ?: return
    if (relatedNetworkCallbackRegistered) return
    synchronized(this) {
        if (relatedNetworkCallbackRegistered) return
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val request = android.net.NetworkRequest.Builder()
            .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: android.net.Network,
                networkCapabilities: android.net.NetworkCapabilities,
            ) {
                val hasNet = networkCapabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (!hasNet) return
                val pending = pendingRelatedRetrySong ?: return
                if (_currentSong.value?.id != pending.id) return
                if (_isNowPlayingRelatedLoading.value) return
                if (System.currentTimeMillis() - lastRelatedAttemptAtMs < 8_000L) return
                viewModelScope.launch(Dispatchers.Main) {
                    retryPendingNowPlayingRecommendationsIfOnline(pending)
                }
            }
        }
        runCatching {
            cm.registerNetworkCallback(request, callback)
            relatedNetworkCallbackRegistered = true
        }
    }
}

fun PlayerViewModel.retryPendingNowPlayingRecommendationsIfOnline(song: Song) {
    val pending = pendingRelatedRetrySong ?: return
    if (pending.id != song.id) return
    if (_isNowPlayingRelatedLoading.value) return
    val ctx = appContext ?: return
    if (!isDeviceOnline(ctx)) return
    if (System.currentTimeMillis() - lastRelatedAttemptAtMs < 8_000L) return
    pendingRelatedRetrySong = null
    loadNowPlayingRecommendations(song, forceRefresh = true)
}

fun PlayerViewModel.loadNowPlayingRecommendations(song: Song, forceRefresh: Boolean = false) {
    if (isLocalDeviceAudio(song)) {
        nowPlayingRelatedJob?.cancel()
        pendingRelatedRetrySong = null
        _isNowPlayingRelatedLoading.value = false
        _nowPlayingRelatedData.value = null
        return
    }
    val rawArtistName = song.artist.trim()
    val cleanPrimaryArtist = rawArtistName
        .split(",", "&", " feat.", " ft.", "/")
        .firstOrNull { it.isNotBlank() }
        ?.trim() ?: rawArtistName
    val currentSongTitle = song.title
    var videoId = extractYouTubeVideoId(song)
    val now = System.currentTimeMillis()
    if (!forceRefresh && !videoId.isNullOrBlank()) {
        val cached = nowPlayingRelatedCache[videoId]
        if (cached != null &&
            (now - cached.timestamp) < CACHE_EXPIRATION_MS &&
            (cached.moreFromArtist.isNotEmpty() || cached.similarTracks.isNotEmpty())
        ) {
            pendingRelatedRetrySong = null
            _nowPlayingRelatedData.value = cached.copy(songKey = song.id.toString())
            _isNowPlayingRelatedLoading.value = false
            return
        }
    }

    // Guard against offline spam: skip network work when offline and mark once for automatic recovery
    val ctx = appContext
    if (ctx != null && !isDeviceOnline(ctx)) {
        pendingRelatedRetrySong = song
        lastRelatedAttemptAtMs = now
        ensureRelatedNetworkRecoveryCallback()
        _isNowPlayingRelatedLoading.value = false
        _nowPlayingRelatedData.value = null
        return
    }

    lastRelatedAttemptAtMs = now
    nowPlayingRelatedJob?.cancel()
    _isNowPlayingRelatedLoading.value = true
    _nowPlayingRelatedData.value = null
    nowPlayingRelatedJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            if (videoId.isNullOrBlank()) {
                val searchResult = com.musicplayer.lytrix.innertube.YouTube.searchSummary("$currentSongTitle $cleanPrimaryArtist").getOrNull()
                videoId = searchResult?.summaries?.flatMap { it.items }?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.firstOrNull()?.id
            }

            if (videoId.isNullOrBlank()) {
                _isNowPlayingRelatedLoading.value = false
                return@launch
            }

            val targetId = videoId!!
            val nextResult = com.musicplayer.lytrix.innertube.YouTube.next(
                endpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(videoId = targetId)
            ).getOrNull()
            // Extract primary artist metadata from the queue item or fallback to song's clean artist
            val matchedSongItem = nextResult?.items?.find { it.id == targetId }
                ?: nextResult?.items?.getOrNull(nextResult.currentIndex ?: 0)
            val songPrimaryArtist = matchedSongItem?.artists?.firstOrNull()
            val targetArtistName = songPrimaryArtist?.name?.takeIf { it.isNotBlank() } ?: cleanPrimaryArtist
            var artistBrowseId = songPrimaryArtist?.id
            val relatedEndpoint = nextResult?.relatedEndpoint
            if (relatedEndpoint == null) {
                val searchResult = com.musicplayer.lytrix.innertube.YouTube.searchSummary(targetArtistName).getOrNull()
                val fallbackTracks = searchResult?.summaries?.flatMap { it.items }?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.map {
                    PlayerViewModel.YtMusicTrack(
                        id = it.id,
                        title = it.title,
                        artist = it.artists?.joinToString(", ") { a -> a.name } ?: targetArtistName,
                        thumbnailUrl = it.thumbnail ?: "",
                        explicit = it.explicit,
                    )
                } ?: emptyList()
                val matchedArtist = searchResult?.summaries?.flatMap { it.items }
                    ?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()
                    ?.firstOrNull { it.title.contains(targetArtistName, ignoreCase = true) || targetArtistName.contains(it.title, ignoreCase = true) }
                val data = PlayerViewModel.NowPlayingRelatedData(
                    artistName = targetArtistName,
                    artistThumbnail = matchedArtist?.thumbnail?.takeIf { it.isNotBlank() },
                    artistSubscribers = matchedArtist?.subscriberCountText ?: "Artist",
                    artistBrowseId = matchedArtist?.id,
                    moreFromArtist = fallbackTracks.take(8),
                    similarTracks = fallbackTracks.drop(8),
                    timestamp = System.currentTimeMillis(),
                    songKey = song.id.toString()
                )
                if (data.moreFromArtist.isNotEmpty() || data.similarTracks.isNotEmpty()) {
                    pendingRelatedRetrySong = null
                    nowPlayingRelatedCache[targetId] = data
                    val activeSongId = _currentSong.value?.id
                    if (activeSongId == null || activeSongId == song.id) {
                        _nowPlayingRelatedData.value = data
                    }
                } else {
                    pendingRelatedRetrySong = song
                    ensureRelatedNetworkRecoveryCallback()
                }
                _isNowPlayingRelatedLoading.value = false
                return@launch
            }

            // Check artist info cache first
            var cachedArtistItem = if (!artistBrowseId.isNullOrBlank()) artistInfoCache[artistBrowseId] else null
            if (cachedArtistItem == null) {
                cachedArtistItem = artistInfoCache[targetArtistName.lowercase()]
            }

            // Fetch related recommendations and known artist metadata in parallel
            val initialArtistId = artistBrowseId?.takeIf { it.startsWith("UC") || it.startsWith("FE") }
            var resolvedArtistItem = cachedArtistItem
            val (relatedResult, prefetchedArtist) = kotlinx.coroutines.coroutineScope {
                val relatedDeferred = async {
                    com.musicplayer.lytrix.innertube.YouTube.nowPlayingRelated(
                        endpoint = relatedEndpoint,
                        targetArtistName = targetArtistName
                    ).getOrNull()
                }
                val artistDeferred = if (cachedArtistItem == null && initialArtistId != null) {
                    async {
                        com.musicplayer.lytrix.innertube.YouTube.artist(initialArtistId).getOrNull()?.artist
                    }
                } else null
                relatedDeferred.await() to artistDeferred?.await()
            }
            if (resolvedArtistItem == null) {
                resolvedArtistItem = prefetchedArtist
            }
            if (artistBrowseId.isNullOrBlank()) {
                artistBrowseId = relatedResult?.moreFromArtist?.firstOrNull()?.artists?.firstOrNull { it.id != null }?.id
            }
            if (resolvedArtistItem == null && !artistBrowseId.isNullOrBlank() && artistBrowseId != initialArtistId && (artistBrowseId!!.startsWith("UC") || artistBrowseId!!.startsWith("FE"))) {
                resolvedArtistItem = com.musicplayer.lytrix.innertube.YouTube.artist(artistBrowseId!!).getOrNull()?.artist
            }
            // If still null, check if relatedResult found a matching artist (not from similar shelf)
            if (resolvedArtistItem == null && relatedResult?.artist != null) {
                val rArtist = relatedResult.artist
                if (rArtist.title.contains(targetArtistName, ignoreCase = true) || targetArtistName.contains(rArtist.title, ignoreCase = true)) {
                    resolvedArtistItem = rArtist
                }
            }

            // Fallback to quick search summary query if thumbnail is still missing
            if (resolvedArtistItem == null || resolvedArtistItem.thumbnail.isNullOrBlank()) {
                val searchResult = com.musicplayer.lytrix.innertube.YouTube.searchSummary(targetArtistName).getOrNull()
                val searchArtist = searchResult?.summaries?.flatMap { it.items }
                    ?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()
                    ?.firstOrNull {
                        it.title.contains(targetArtistName, ignoreCase = true) ||
                        targetArtistName.contains(it.title, ignoreCase = true)
                    }

                if (searchArtist != null) {
                    resolvedArtistItem = searchArtist
                    if (artistBrowseId.isNullOrBlank()) {
                        artistBrowseId = searchArtist.id
                    }
                }
            }

            // Store resolved artist in cache
            if (resolvedArtistItem != null) {
                if (!artistBrowseId.isNullOrBlank()) {
                    artistInfoCache[artistBrowseId!!] = resolvedArtistItem
                }

                artistInfoCache[targetArtistName.lowercase()] = resolvedArtistItem
            }

            // Exclude the currently playing song from recommendations
            var moreTracks = relatedResult?.moreFromArtist
                ?.filter { it.id != targetId }
                ?.map { songItem ->
                    PlayerViewModel.YtMusicTrack(
                        id = songItem.id,
                        title = songItem.title,
                        artist = songItem.artists?.joinToString(", ") { it.name } ?: targetArtistName,
                        thumbnailUrl = songItem.thumbnail ?: "",
                        explicit = songItem.explicit,
                    )
                } ?: emptyList()
            var similarTracks = relatedResult?.similarSongs
                ?.filter { it.id != targetId }
                ?.map { songItem ->
                    PlayerViewModel.YtMusicTrack(
                        id = songItem.id,
                        title = songItem.title,
                        artist = songItem.artists?.joinToString(", ") { it.name } ?: "Unknown",
                        thumbnailUrl = songItem.thumbnail ?: "",
                        explicit = songItem.explicit,
                    )
                } ?: emptyList()
            // If similarTracks is empty, supplement from nextResult queue (automix radio recommendations)
            if (similarTracks.isEmpty() && nextResult?.items != null) {
                val queueItems = nextResult.items
                    .filter { it.id != targetId }
                    .map { songItem ->
                        PlayerViewModel.YtMusicTrack(
                            id = songItem.id,
                            title = songItem.title,
                            artist = songItem.artists?.joinToString(", ") { it.name } ?: "Unknown",
                            thumbnailUrl = songItem.thumbnail ?: "",
                            explicit = songItem.explicit,
                        )
                    }

                if (queueItems.isNotEmpty()) {
                    similarTracks = queueItems
                }
            }

            if (moreTracks.isEmpty() && similarTracks.isNotEmpty()) {
                val cleanTarget = targetArtistName.lowercase().trim()
                val (artistSongs, otherSongs) = similarTracks.partition { track ->
                    val cleanSongArtist = track.artist.lowercase().trim()
                    cleanSongArtist.contains(cleanTarget) || cleanTarget.contains(cleanSongArtist)
                }

                if (artistSongs.isNotEmpty()) {
                    moreTracks = artistSongs
                    similarTracks = otherSongs
                }
            }

            if (moreTracks.isEmpty()) {
                val searchResult = com.musicplayer.lytrix.innertube.YouTube.searchSummary(targetArtistName).getOrNull()
                val searchSongs = searchResult?.summaries?.flatMap { it.items }
                    ?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()
                    ?.filter { it.id != targetId }
                    ?.map {
                        PlayerViewModel.YtMusicTrack(
                            id = it.id,
                            title = it.title,
                            artist = it.artists?.joinToString(", ") { a -> a.name } ?: targetArtistName,
                            thumbnailUrl = it.thumbnail ?: "",
                            explicit = it.explicit,
                        )
                    } ?: emptyList()
                if (searchSongs.isNotEmpty()) {
                    moreTracks = searchSongs.take(10)
                }
            }

            val finalArtistThumbnail = resolvedArtistItem?.thumbnail?.takeIf { it.isNotBlank() }
            val finalArtistSubscribers = when {
                !resolvedArtistItem?.monthlyListenerCountText.isNullOrBlank() -> {
                    val count = resolvedArtistItem!!.monthlyListenerCountText!!.trim()
                    if (count.contains("listener", ignoreCase = true) || count.contains("monthly", ignoreCase = true)) {
                        count
                    } else {
                        "$count monthly listeners"
                    }
                }

                !resolvedArtistItem?.subscriberCountText.isNullOrBlank() -> {
                    val count = resolvedArtistItem!!.subscriberCountText!!.trim()
                    if (count.contains("subscriber", ignoreCase = true)) {
                        count
                    } else {
                        "$count subscribers"
                    }
                }
                else -> "Artist"
            }

            val notInterested = _notInterestedSongIds.value
            val recFilterCfg = appContext?.let { com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it) }
            val finalMoreTracks = moreTracks.filterNot { track ->
                notInterested.contains(track.id) ||
                    (recFilterCfg != null && com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                        artist = track.artist,
                        explicit = track.explicit,
                        config = recFilterCfg,
                        artistId = track.primaryArtistId,
                    ))
            }
            val finalSimilarTracks = similarTracks.filterNot { track ->
                notInterested.contains(track.id) ||
                    (recFilterCfg != null && com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                        artist = track.artist,
                        explicit = track.explicit,
                        config = recFilterCfg,
                        artistId = track.primaryArtistId,
                    ))
            }
            val data = PlayerViewModel.NowPlayingRelatedData(
                artistName = targetArtistName,
                artistThumbnail = finalArtistThumbnail,
                artistSubscribers = finalArtistSubscribers,
                artistBrowseId = artistBrowseId,
                moreFromArtist = finalMoreTracks,
                similarTracks = finalSimilarTracks,
                timestamp = System.currentTimeMillis(),
                songKey = song.id.toString()
            )
            if (finalMoreTracks.isNotEmpty() || finalSimilarTracks.isNotEmpty()) {
                pendingRelatedRetrySong = null
                nowPlayingRelatedCache[targetId] = data
                val activeSongId = _currentSong.value?.id
                if (activeSongId == null || activeSongId == song.id) {
                    _nowPlayingRelatedData.value = data
                }
            } else {
                pendingRelatedRetrySong = song
                ensureRelatedNetworkRecoveryCallback()
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                pendingRelatedRetrySong = song
                ensureRelatedNetworkRecoveryCallback()
            }
            android.util.Log.e("PlayerViewModel", "loadNowPlayingRecommendations error: ${e.message}", e)
        } finally {
            _isNowPlayingRelatedLoading.value = false
        }
    }
}

fun PlayerViewModel.clearNowPlayingRecommendations() {
    nowPlayingRelatedJob?.cancel()
    _nowPlayingRelatedData.value = null
    _isNowPlayingRelatedLoading.value = false
}

internal suspend fun PlayerViewModel.buildSimilarSection(videoId: String, label: String): PlayerViewModel.YtMusicSection? {
    return try {
        val nextResult = com.musicplayer.lytrix.innertube.YouTube.next(
            endpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(videoId = videoId)
        ).getOrNull() ?: return null
        val relatedEndpoint = nextResult.relatedEndpoint ?: return null
        val related = com.musicplayer.lytrix.innertube.YouTube.related(relatedEndpoint).getOrNull() ?: return null
        val tracks = mutableListOf<PlayerViewModel.YtMusicTrack>()
        tracks += related.songs.map {
            PlayerViewModel.YtMusicTrack(
                id = it.id,
                title = it.title,
                artist = it.artists?.joinToString(", ") { a -> a.name } ?: "Unknown",
                thumbnailUrl = it.thumbnail ?: "",
                explicit = it.explicit,
            )
        }
        tracks += related.artists.map { PlayerViewModel.YtMusicTrack(it.id, it.title, "Artist", it.thumbnail ?: "") }
        tracks += related.albums.map { PlayerViewModel.YtMusicTrack(it.browseId, it.title, "Album • " + (it.artists?.joinToString(", ") { a -> a.name } ?: ""), it.thumbnail ?: "") }
        tracks += related.playlists.map { PlayerViewModel.YtMusicTrack(it.id, it.title, "Playlist", it.thumbnail ?: "") }
        if (tracks.isEmpty()) null else PlayerViewModel.YtMusicSection("Similar to $label", tracks.take(15))
    } catch (e: Throwable) {
        android.util.Log.e("EXPLORE_DEBUG", "buildSimilarSection failed for $videoId: ${e.message}", e)
        null
    }
}

internal fun PlayerViewModel.loadMultipleSimilarSections() {
    similarSectionsJob?.cancel()
    similarSectionsJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val context = appContext ?: return@launch
        try {
            val prefs = context.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
            val jsonArray = org.json.JSONArray(prefs.getString("history_list", "[]") ?: "[]")
            if (jsonArray.length() == 0) return@launch
            val seen = mutableSetOf<String>()
            val picks = mutableListOf<Pair<String, String>>()
            for (i in 0 until jsonArray.length()) {
                if (picks.size >= 3) break
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                val title = obj.getString("title")
                if (seen.add(id)) picks.add(id to title)
            }

            picks.forEach { (id, title) ->
                buildSimilarSection(id, title)?.let { section ->
                    val simFilterCfg = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(context)
                    val cleanTracks = section.tracks.filterNot { track ->
                        _notInterestedSongIds.value.contains(track.id) ||
                            com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                                artist = track.artist,
                                explicit = track.explicit,
                                config = simFilterCfg,
                            )
                    }
                    if (cleanTracks.isNotEmpty()) {
                        _exploreYtMusicSections.value = _exploreYtMusicSections.value + section.copy(tracks = cleanTracks)
                    }
                }
            }

        } catch (e: Throwable) { android.util.Log.e("EXPLORE_DEBUG", "loadMultipleSimilarSections crash: ${e.message}", e) }
    }
}

internal fun PlayerViewModel.loadExpandedExploreSections() {
    expandedExploreJob?.cancel() // 🔥 আগেরটা চলতে থাকলে বাতিল — ডুপ্লিকেট বন্ধ করবে
    expandedExploreJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val context = appContext ?: return@launch
        val newSections = mutableListOf<PlayerViewModel.YtMusicSection>()
        try {
            val existingTitles = _exploreYtMusicSections.value.map { it.title.trim().lowercase() }.toSet()
            val alreadyHasSimilar = _exploreYtMusicSections.value.any {
                it.title.startsWith("Similar to", ignoreCase = true) ||
                    it.subtitle.equals("Similar to", ignoreCase = true)
            }
            val alreadyHasForgotten = existingTitles.any { it.contains("forgotten") }
            val alreadyHasNewReleases = existingTitles.any { it.contains("new release") }
            val isSignedIn = com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() ||
                !com.musicplayer.lytrix.innertube.YouTube.cookie.isNullOrBlank()

            // ১. লোকাল হিস্ট্রি থেকে শুধু মিসিং পার্সোনালাইজড ব্যাকআপ (Lytrix policy)
            val prefs = context.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
            val historyJson = prefs.getString("history_list", "[]") ?: "[]"
            val jsonArray = org.json.JSONArray(historyJson)
            val historyList = mutableListOf<PlayerViewModel.YtMusicTrack>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                historyList.add(PlayerViewModel.YtMusicTrack(obj.getString("id"), obj.getString("title"), obj.getString("artist"), obj.getString("thumbnailUrl")))
            }

            val deferredSections = mutableListOf<Deferred<List<PlayerViewModel.YtMusicSection>>>()

            // ২. আসল YouTube Explore (New Releases + Moods & Genres) — কোনো হার্ডকোড সার্চ নয়
            deferredSections.add(async {
                val results = mutableListOf<PlayerViewModel.YtMusicSection>()
                val explorePage = com.musicplayer.lytrix.innertube.YouTube.explore().getOrNull()
                if (explorePage != null) {
                    if (explorePage.moodAndGenres.isNotEmpty() && _explorePageMoods.value.isEmpty()) {
                        _explorePageMoods.value = explorePage.moodAndGenres
                    }
                    if (!alreadyHasNewReleases && explorePage.newReleaseAlbums.isNotEmpty()) {
                        val albumTracks = explorePage.newReleaseAlbums.mapNotNull { it.toYtMusicTrack() }.distinctBy { it.id }
                        if (albumTracks.isNotEmpty()) {
                            results.add(
                                PlayerViewModel.YtMusicSection(
                                    title = "New releases",
                                    tracks = albumTracks,
                                    browseId = "FEmusic_new_releases_albums",
                                )
                            )
                        }
                    }
                }
                results
            })

            // ৩. আসল YouTube Charts (লগআউট থাকলে বা চার্টস না থাকলে)
            if (!isSignedIn) {
                deferredSections.add(async {
                    val results = mutableListOf<PlayerViewModel.YtMusicSection>()
                    val charts = com.musicplayer.lytrix.innertube.YouTube.getChartsPage().getOrNull()
                    charts?.sections?.forEach { chartSection ->
                        val tracks = chartSection.items.mapNotNull { it.toYtMusicTrack() }.distinctBy { it.id }
                        if (tracks.isNotEmpty()) {
                            results.add(
                                PlayerViewModel.YtMusicSection(
                                    title = chartSection.title,
                                    tracks = tracks,
                                    browseId = "FEmusic_charts",
                                )
                            )
                        }
                    }
                    results
                })
            }

            if (historyList.isNotEmpty()) {
                // a. "Forgotten favorites" (API থেকে না এলে লোকাল ব্যাকআপ)
                if (!alreadyHasForgotten && historyList.size > 15) {
                    val forgotten = historyList.drop(10).shuffled().take(12).distinctBy { it.id }
                    if (forgotten.isNotEmpty()) {
                        deferredSections.add(async { listOf(PlayerViewModel.YtMusicSection("Forgotten favorites", forgotten)) })
                    }
                }

                // b. সর্বোচ্চ ১টা "Similar to [Artist]" (API থেকে Similar না এলে)
                if (!alreadyHasSimilar) {
                    deferredSections.add(async {
                        val allArtistsList = historyList
                            .filter { !it.artist.contains("Playlist", true) && !it.artist.contains("Album", true) && !it.artist.contains("Station", true) }
                            .map { it.artist.split(Regex("[,|]")).first().trim() }
                            .filter { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                        val topArtist = allArtistsList.groupBy { it }.entries.sortedByDescending { it.value.size }.map { it.key }.firstOrNull()
                        if (topArtist != null) {
                            val artistSearch = com.musicplayer.lytrix.innertube.YouTube.searchSummary(query = topArtist, useAccountContext = false).getOrNull()
                            val artistTracks = artistSearch?.summaries?.flatMap { it.items }
                                ?.mapNotNull { it.toYtMusicTrack() }
                                ?.map { track ->
                                    if (track.artist.isBlank() || track.artist.equals("Unknown", ignoreCase = true)) {
                                        track.copy(artist = topArtist)
                                    } else track
                                }
                                ?.distinctBy { it.id }
                                ?.take(12)
                            val artistItem = artistSearch?.summaries?.flatMap { it.items }?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()?.firstOrNull()
                            val artistThumb = artistItem?.thumbnail ?: artistTracks?.firstOrNull()?.thumbnailUrl
                            if (!artistTracks.isNullOrEmpty()) {
                                listOf(
                                    PlayerViewModel.YtMusicSection(
                                        title = topArtist,
                                        tracks = artistTracks,
                                        subtitle = "Similar to",
                                        iconUrl = artistThumb,
                                        artistId = artistItem?.id,
                                    )
                                )
                            } else emptyList()
                        } else emptyList()
                    })
                }
            }

            // ৪. Subscribed Artists থেকে ১টা ডায়নামিক সাজেশন
            deferredSections.add(async {
                val subPrefs = context.getSharedPreferences("subscribed_artists_prefs", android.content.Context.MODE_PRIVATE)
                val subIds = subPrefs.getStringSet("subscribed_ids", emptySet())?.toList()
                if (!subIds.isNullOrEmpty()) {
                    val randomArtistId = subIds.random()
                    var artistName = "Your Subscriptions"
                    subPrefs.getString("artist_data_$randomArtistId", null)?.let {
                        try { artistName = org.json.JSONObject(it).getString("name") } catch (_: Exception) {}
                    }
                    val artistPage = com.musicplayer.lytrix.innertube.YouTube.artist(randomArtistId).getOrNull()
                    val artistSongs = artistPage?.sections?.flatMap { it.items }
                        ?.mapNotNull { it.toYtMusicTrack() }
                        ?.map { track ->
                            if (track.artist.isBlank() || track.artist.equals("Unknown", ignoreCase = true)) {
                                track.copy(artist = artistName)
                            } else track
                        }
                        ?.distinctBy { it.id }
                        ?.take(12)
                    if (!artistSongs.isNullOrEmpty()) {
                        listOf(
                            PlayerViewModel.YtMusicSection(
                                title = artistName,
                                tracks = artistSongs,
                                subtitle = "From your subscriptions",
                                iconUrl = artistPage.artist.thumbnail,
                                artistId = randomArtistId,
                            )
                        )
                    } else emptyList()
                } else emptyList()
            })

            val allFetchedSections = awaitAll(*deferredSections.toTypedArray()).flatten()
            newSections.addAll(allFetchedSections)
        } catch (e: Throwable) { android.util.Log.e("EXPLORE_DEBUG", "Explore supplementary fetch crash: ${e.message}", e) }

        val currentSections = _exploreYtMusicSections.value
        val currentTitles = currentSections.map { it.title.trim().lowercase() }.toMutableSet()
        val notInterested = _notInterestedSongIds.value
        val expFilterCfg = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(context)
        val filteredNewSections = newSections.mapNotNull { sec ->
            val titleKey = sec.title.trim().lowercase()
            if (!currentTitles.add(titleKey)) return@mapNotNull null
            val cleanTracks = sec.tracks.distinctBy { it.id }.filterNot { track ->
                notInterested.contains(track.id) ||
                    com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                        artist = track.artist,
                        explicit = track.explicit,
                        config = expFilterCfg,
                    )
            }
            if (cleanTracks.isEmpty()) null else sec.copy(tracks = cleanTracks)
        }
        if (filteredNewSections.isNotEmpty()) {
            _exploreYtMusicSections.value = currentSections + filteredNewSections
        }
        _hasMoreExploreChipFeeds.value = remainingExploreChips().isNotEmpty()
    }
}

fun PlayerViewModel.loadMoodArtwork(params: String) {
    if (!requestedMoodParams.add(params)) return
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val result = com.musicplayer.lytrix.innertube.YouTube.browse(
                "FEmusic_moods_and_genres_category",
                params
            ).getOrNull()
            val thumb = result?.thumbnail
                ?: result?.items?.firstNotNullOfOrNull { section ->
                    section.items.firstNotNullOfOrNull { item ->
                        item.thumbnail?.ifBlank { null }
                    }
                }
            if (thumb != null) {
                _moodArtworks.value = _moodArtworks.value + (params to thumb)
            }
        } catch (_: Throwable) {}
    }
}

fun PlayerViewModel.loadExploreMoods() {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val fullMoodAndGenres = com.musicplayer.lytrix.innertube.YouTube.moodAndGenres().getOrNull()
            if (!fullMoodAndGenres.isNullOrEmpty()) {
                _exploreMoodSections.value = fullMoodAndGenres
            }
            val result = com.musicplayer.lytrix.innertube.YouTube.explore()
            val explorePage = result.getOrNull()
            if (explorePage != null && explorePage.moodAndGenres != null) {
                _explorePageMoods.value = explorePage.moodAndGenres!!
            }
        } catch (e: Throwable) { e.printStackTrace() }
    }
}

fun PlayerViewModel.loadExploreCategory(endpoint: com.musicplayer.lytrix.innertube.models.BrowseEndpoint) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        _exploreCategoryPlaylists.value = emptyList() // Loading state
        try {
            val result = com.musicplayer.lytrix.innertube.YouTube.browse(
                endpoint.browseId ?: "",
                endpoint.params ?: ""
            )
            val browseResult = result.getOrNull()
            val parsedSections = mutableListOf<PlayerViewModel.YtMusicSection>()
            browseResult?.items?.forEach { section ->
                val sectionTracks = section.items.mapNotNull { ytItem ->
                    ytItem.toYtMusicTrack()
                }

                // 🔥 ফিক্স ২: String? এরর ফিক্স করা হলো (null থাকলে ফাঁকা স্ট্রিং বসবে)
                if (sectionTracks.isNotEmpty()) parsedSections.add(PlayerViewModel.YtMusicSection(section.title ?: "", sectionTracks))
            }

            _exploreCategoryPlaylists.value = parsedSections
        } catch (e: Throwable) { e.printStackTrace() }
    }
}

fun PlayerViewModel.loadExploreSuggestions(context: android.content.Context) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val suggestions = mutableListOf<PlayerViewModel.YtMusicSection>()
            // ১. লোকাল হিস্ট্রি থেকে Unique Songs এবং Unique Artists বের করা
            val prefs = context.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
            val historyJson = prefs.getString("history_list", "[]") ?: "[]"
            val jsonArray = org.json.JSONArray(historyJson)
            val historyList = mutableListOf<PlayerViewModel.YtMusicTrack>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                historyList.add(PlayerViewModel.YtMusicTrack(obj.getString("id"), obj.getString("title"), obj.getString("artist"), obj.getString("thumbnailUrl")))
            }

            if (historyList.isNotEmpty()) {
                val uniqueSongs = historyList.distinctBy { it.id }.shuffled().take(10)
                if (uniqueSongs.isNotEmpty()) {
                    suggestions.add(PlayerViewModel.YtMusicSection("Unique Songs", uniqueSongs))
                }

                val uniqueArtists = historyList.distinctBy { it.artist }.shuffled().take(10).map {
                    PlayerViewModel.YtMusicTrack(it.id, it.artist, "Artist", it.thumbnailUrl)
                }

                if (uniqueArtists.isNotEmpty()) {
                    suggestions.add(PlayerViewModel.YtMusicSection("Unique Artists", uniqueArtists))
                }
            }

            // ২. Lytrix এর ExplorePage থেকে Top Albums লোড করা
            val result = com.musicplayer.lytrix.innertube.YouTube.explore()
            val explorePage = result.getOrNull()
            if (explorePage != null && explorePage.newReleaseAlbums.isNotEmpty()) {
                val topAlbums = explorePage.newReleaseAlbums.map { album ->
                    PlayerViewModel.YtMusicTrack(album.browseId, album.title, album.artists?.joinToString(", ") { it.name } ?: "Unknown", album.thumbnail)
                }

                suggestions.add(PlayerViewModel.YtMusicSection("Top Albums", topAlbums))
            }

            _exploreSuggestions.value = suggestions
        } catch (e: Throwable) { e.printStackTrace() }
    }
}

internal fun PlayerViewModel.isGenericAlbumPlaceholder(name: String?): Boolean {
    if (name.isNullOrBlank()) return true
    val trimmed = name.trim()
    return trimmed.equals("Online Stream", ignoreCase = true) ||
        trimmed.equals("YouTube Music", ignoreCase = true) ||
        trimmed.equals("YouTube Playlist", ignoreCase = true) ||
        trimmed.equals("Lytrix Original", ignoreCase = true) ||
        trimmed.equals("Offline Downloaded", ignoreCase = true) ||
        trimmed.equals("Unknown Album", ignoreCase = true) ||
        trimmed.startsWith("MPREb_") ||
        trimmed.startsWith("FEmusic_library_album_")
}

internal fun PlayerViewModel.updateCurrentSongAlbumState(song: Song?) {
    resolveSongAlbumJob?.cancel()
    if (song == null) {
        _currentSongAlbumInfo.value = null
        return
    }
    val rawId = song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()
    val cached = resolvedSongAlbumCache[rawId]
    if (cached != null) {
        _currentSongAlbumInfo.value = PlayerViewModel.ResolvedSongAlbum(rawId, cached.first, cached.second)
        return
    }
    // Reset immediately on track change so NowPlaying 3-dots NEVER shows the previous song's album!
    val directId = song.album.takeIf { it.startsWith("MPREb_") || it.startsWith("FEmusic_library_album_") }
    val directName = song.album.takeIf { !isGenericAlbumPlaceholder(it) }
    _currentSongAlbumInfo.value = if (directId != null || directName != null) {
        PlayerViewModel.ResolvedSongAlbum(rawId, directId, directName)
    } else {
        null
    }

    val isYtSong = song.filePath in listOf("ONLINE_LYTRIX", "ONLINE") &&
        !(song.albumArtUriString?.contains("saavn", ignoreCase = true) ?: false)
    if (!isYtSong || rawId.isBlank() || rawId == "0") return

    resolveSongAlbumJob = viewModelScope.launch(Dispatchers.IO) {
        try {
            val endpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(videoId = rawId)
            // followAutomixPreview = false avoids the extra 2nd /next network roundtrip!
            val nextResult = com.musicplayer.lytrix.innertube.YouTube
                .next(endpoint, followAutomixPreview = false)
                .getOrNull()
            val matchedItem = nextResult?.items?.firstOrNull { it.id == rawId }
                ?: nextResult?.items?.firstOrNull()
            val album = matchedItem?.album
            val resolvedId = album?.id?.takeIf { it.isNotBlank() } ?: directId
            val resolvedName = album?.name?.takeIf { !isGenericAlbumPlaceholder(it) } ?: directName
            if (resolvedId != null || resolvedName != null) {
                resolvedSongAlbumCache[rawId] = resolvedId to resolvedName
                val curRaw = _currentSong.value?.let { it.originalId?.takeIf(String::isNotBlank) ?: it.id.toString() }
                if (curRaw == rawId) {
                    _currentSongAlbumInfo.value = PlayerViewModel.ResolvedSongAlbum(rawId, resolvedId, resolvedName)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {}
    }
}

fun PlayerViewModel.openAlbumForSong(context: android.content.Context, song: com.musicplayer.lytrix.model.Song) {
    val rawId = song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()
    if (rawId.startsWith("spotify_")) {
        val cachedSp = com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedTrackAlbum(rawId, context)
        if (cachedSp != null) {
            requestOpenSpotifyCollection(
                com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                    id = cachedSp.first.removePrefix("spotify_album_"),
                    title = cachedSp.second,
                    subtitle = song.artist,
                    imageUrl = song.albumArtUriString.orEmpty(),
                    type = com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM,
                ),
            )
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val fetchedPair = com.musicplayer.lytrix.spotify.SpotifyRepository.fetchTrackAlbumInfo(context, rawId)
            if (fetchedPair != null) {
                withContext(Dispatchers.Main) {
                    requestOpenSpotifyCollection(
                        com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                            id = fetchedPair.first.removePrefix("spotify_album_"),
                            title = fetchedPair.second,
                            subtitle = song.artist,
                            imageUrl = song.albumArtUriString.orEmpty(),
                            type = com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM,
                        ),
                    )
                }
                return@launch
            }
            // Fallback to YouTube /next lookup of the resolved YouTube video ID
            val ytFallbackId = getEffectiveYouTubeVideoId(context, song)
            if (!ytFallbackId.isNullOrBlank() && !ytFallbackId.startsWith("spotify_")) {
                val ep = com.musicplayer.lytrix.innertube.models.WatchEndpoint(videoId = ytFallbackId)
                val alb = runCatching { com.musicplayer.lytrix.innertube.YouTube.next(ep, followAutomixPreview = false).getOrNull() }
                    .getOrNull()?.items?.firstOrNull()?.album
                if (alb?.id != null) {
                    withContext(Dispatchers.Main) {
                        loadYtPlaylistDetails(alb.id, "Album", alb.name.takeIf { it.isNotBlank() } ?: "Album")
                    }
                    return@launch
                }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Spotify album not found for this track", Toast.LENGTH_SHORT).show()
            }
        }
        return
    }
    val cached = resolvedSongAlbumCache[rawId]
    val currentResolved = _currentSongAlbumInfo.value?.takeIf { it.songKey == rawId }
    val immediateAlbumId = cached?.first
        ?: currentResolved?.albumId
        ?: song.album.takeIf { it.startsWith("MPREb_") || it.startsWith("FEmusic_library_album_") }
    val immediateAlbumTitle = cached?.second
        ?: currentResolved?.albumName
        ?: song.album.takeIf { !isGenericAlbumPlaceholder(it) }

    // Fast path (0ms): albumId was already resolved while the song was playing!
    if (!immediateAlbumId.isNullOrBlank()) {
        loadYtPlaylistDetails(immediateAlbumId, "Album", immediateAlbumTitle ?: "Album")
        return
    }

    // Show Album screen immediately with loading state instead of freezing on Home for 2-3s!
    ytPlaylistType.value = "Album"
    ytPlaylistId.value = ""
    _ytPlaylistName.value = immediateAlbumTitle ?: "Album"
    ytAlbumPageDetails.value = null
    ytPlaylistPageDetails.value = null
    isYtPlaylistLoading.value = true
    _ytPlaylistDetails.value = emptyList()

    viewModelScope.launch(Dispatchers.IO) {
        var foundAlbumId: String? = null
        var foundAlbumTitle: String? = immediateAlbumTitle

        // 1. Single fast /next lookup (followAutomixPreview = false)
        if (rawId.isNotBlank() && rawId != "0") {
            try {
                val endpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(videoId = rawId)
                val nextResult = com.musicplayer.lytrix.innertube.YouTube
                    .next(endpoint, followAutomixPreview = false)
                    .getOrNull()
                val album = nextResult?.items?.firstOrNull { it.id == rawId }?.album
                    ?: nextResult?.items?.firstOrNull()?.album
                if (album?.id != null) {
                    foundAlbumId = album.id
                    if (!album.name.isNullOrBlank()) {
                        foundAlbumTitle = album.name
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PlayerViewModel", "Error fetching album via next()", e)
            }
        }

        // 2. Fallback: Search for album only if still null
        if (foundAlbumId == null && !foundAlbumTitle.isNullOrBlank()) {
            try {
                val searchRes = com.musicplayer.lytrix.innertube.YouTube.search(
                    "$foundAlbumTitle ${song.artist}",
                    com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_ALBUM,
                ).getOrNull()
                val topAlbum = searchRes?.items?.firstOrNull() as? com.musicplayer.lytrix.innertube.models.AlbumItem
                if (topAlbum != null) {
                    foundAlbumId = topAlbum.browseId
                    foundAlbumTitle = topAlbum.title
                }
            } catch (e: Exception) {
                android.util.Log.e("PlayerViewModel", "Error fetching album via search", e)
            }
        }

        if (foundAlbumId != null) {
            resolvedSongAlbumCache[rawId] = foundAlbumId to foundAlbumTitle
            withContext(Dispatchers.Main) {
                loadYtPlaylistDetails(foundAlbumId, "Album", foundAlbumTitle ?: "Album")
            }
        } else {
            withContext(Dispatchers.Main) {
                isYtPlaylistLoading.value = false
                _ytPlaylistDetails.value = null
                android.widget.Toast.makeText(context, "Album not found for this track", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.openAlbumForOnlineSong(context: android.content.Context, song: com.musicplayer.lytrix.model.JioSaavnSong) {
    val isJioSaavn = song.downloadUrl.isNotBlank() ||
        song.imageUrl.contains("saavn", ignoreCase = true)
    if (isJioSaavn) return

    val directAlbumId = song.albumId?.takeIf { it.isNotBlank() }
        ?: if (song.id.startsWith("spotify_")) {
            com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedTrackAlbum(song.id, context)?.first
        } else null
    if (directAlbumId != null) {
        val resolvedAlbumTitle = song.albumName?.takeIf { it.isNotBlank() }
            ?: com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedTrackAlbum(song.id, context)?.second
            ?: "Album"
        if (directAlbumId.startsWith("spotify_album_") || song.id.startsWith("spotify_")) {
            requestOpenSpotifyCollection(
                com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                    id = directAlbumId.removePrefix("spotify_album_"),
                    title = resolvedAlbumTitle,
                    subtitle = song.artist,
                    imageUrl = song.imageUrl,
                    type = com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM,
                ),
            )
        } else {
            loadYtPlaylistDetails(directAlbumId, "Album", resolvedAlbumTitle)
        }
        return
    }

    val resolvedPlayableUri = if (song.id.startsWith("spotify_")) {
        val cachedYt = com.musicplayer.lytrix.spotify.SpotifyTrackResolver.getCurrentMatchId(context, song.id)
        cachedYt?.let { "https://www.youtube.com/watch?v=$it" } ?: ""
    } else {
        "https://www.youtube.com/watch?v=${song.id}"
    }
    val tempSong = com.musicplayer.lytrix.model.Song(
        id = song.id.hashCode().toLong(),
        title = song.name,
        artist = song.artist,
        album = song.albumName ?: "",
        duration = 0L,
        uriString = resolvedPlayableUri,
        filePath = "ONLINE_LYTRIX",
        albumArtUriString = song.imageUrl,
        originalId = song.id
    )
    openAlbumForSong(context, tempSong)
}

fun PlayerViewModel.loadYtPlaylistDetails(id: String, type: String, title: String) {
    if (id.startsWith("spotify_album_") || id.startsWith("spotify_playlist_")) {
        val isAlb = id.startsWith("spotify_album_")
        requestOpenSpotifyCollection(
            com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                id = id.removePrefix("spotify_album_").removePrefix("spotify_playlist_"),
                title = title.ifBlank { if (isAlb) "Album" else "Playlist" },
                subtitle = "Spotify",
                imageUrl = globalActiveYtCover,
                type = if (isAlb) com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM else com.musicplayer.lytrix.spotify.SpotifyCardType.PLAYLIST,
            ),
        )
        return
    }
    ytPlaylistType.value = type
    ytPlaylistId.value = id
    if (type == "Album") {
        val cachedAlbum = albumPageCache[id]
        if (cachedAlbum != null) {
            ytAlbumPageDetails.value = cachedAlbum
            ytPlaylistPageDetails.value = null
            _ytPlaylistName.value = cachedAlbum.album.title.ifBlank { title }
            _ytPlaylistDetails.value = cachedAlbum.songs.map { ytItem ->
                val durStr = ytItem.duration?.let { secs ->
                    val m = secs / 60
                    val s = secs % 60
                    "$m:${s.toString().padStart(2, '0')}"
                } ?: ""
                PlayerViewModel.YtMusicTrack(
                    id = ytItem.id,
                    title = ytItem.title,
                    artist = ytItem.artists?.joinToString(", ") { a -> a.name }
                        ?: cachedAlbum.album.artists?.joinToString(", ") { it.name }
                        ?: "Unknown",
                    thumbnailUrl = ytItem.thumbnail ?: cachedAlbum.album.thumbnail,
                    playCount = durStr,
                    itemType = "Song",
                    explicit = ytItem.explicit,
                )
            }
            isYtPlaylistLoading.value = false
            return
        }
    }
    isYtPlaylistLoading.value = true
    _ytPlaylistDetails.value = emptyList()
    if (type != "Album") {
        ytAlbumPageDetails.value = null
    } else if (ytAlbumPageDetails.value?.album?.browseId != id) {
        ytAlbumPageDetails.value = null
    }
    if (type == "Album") {
        ytPlaylistPageDetails.value = null
    } else if (ytPlaylistPageDetails.value?.playlist?.id != id.removePrefix("VL")) {
        ytPlaylistPageDetails.value = null
    }
    viewModelScope.launch(Dispatchers.IO) {
        _ytPlaylistName.value = title
        try {
            val items = if (id.startsWith("spotify_album_") || id.startsWith("spotify_playlist_")) {
                val ctx = appContext ?: com.musicplayer.lytrix.LytrixApplication.instance
                val spSongs = if (id.startsWith("spotify_album_")) {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemoteAlbumTracks(ctx, id)
                } else {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemotePlaylistTracks(ctx, id)
                }
                ytAlbumPageDetails.value = null
                ytPlaylistPageDetails.value = null
                spSongs.map { s ->
                    PlayerViewModel.YtMusicTrack(
                        id = s.id,
                        title = s.name,
                        artist = s.artist,
                        thumbnailUrl = s.imageUrl,
                        itemType = "Song",
                    )
                }
            } else if (type == "Album") {
                val albumPage = com.musicplayer.lytrix.innertube.YouTube.album(id).getOrNull()
                if (albumPage != null) {
                    albumPageCache[id] = albumPage
                }
                ytAlbumPageDetails.value = albumPage
                if (albumPage != null && albumPage.album.title.isNotBlank()) {
                    _ytPlaylistName.value = albumPage.album.title
                }
                albumPage?.songs?.mapNotNull { ytItem ->
                    val durStr = ytItem.duration?.let { secs ->
                        val m = secs / 60
                        val s = secs % 60
                        "$m:${s.toString().padStart(2, '0')}"
                    } ?: ""
                    PlayerViewModel.YtMusicTrack(
                        id = ytItem.id,
                        title = ytItem.title,
                        artist = ytItem.artists?.joinToString(", ") { a -> a.name } ?: albumPage.album.artists?.joinToString(", ") { it.name } ?: "Unknown",
                        thumbnailUrl = ytItem.thumbnail ?: albumPage.album.thumbnail,
                        playCount = durStr,
                        itemType = "Song",
                        explicit = ytItem.explicit,
                    )
                }

            } else if (type == "Podcast" || id.startsWith("MPSP")) {
                val podcastPage = com.musicplayer.lytrix.innertube.YouTube.podcast(id).getOrNull()
                if (podcastPage != null && podcastPage.podcast.title.isNotBlank()) {
                    _ytPlaylistName.value = podcastPage.podcast.title
                }
                var epList = podcastPage?.episodes?.mapNotNull { ep ->
                    val rawArtist = ep.author?.name ?: podcastPage.podcast.author?.name ?: title
                    val artistName = cleanArtistDisplayName(rawArtist)
                    val dur = ep.duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) } ?: ""
                    val meta = listOfNotNull(ep.publishDateText, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                    PlayerViewModel.YtMusicTrack(ep.id, ep.title, artistName, ep.thumbnail, meta, itemType = "Episode")
                }

                var plResult: com.musicplayer.lytrix.innertube.pages.PlaylistPage? = null
                if (epList.isNullOrEmpty()) {
                    val cleanId = if (id.startsWith("MPSP")) id.removePrefix("MPSP") else id.removePrefix("VL")
                    val targetId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"
                    plResult = com.musicplayer.lytrix.innertube.YouTube.playlist(targetId).getOrNull()
                    if (plResult != null && plResult.playlist.title.isNotBlank()) {
                        _ytPlaylistName.value = plResult.playlist.title
                    }
                    epList = plResult?.songs?.mapNotNull { ytItem ->
                        val cleanArtists = ytItem.artists?.filterNot {
                            val n = it.name.lowercase()
                            n.contains("view") || n.contains("play") || n.contains("sub") || it.name.matches(Regex("""\d+[\d.,]*\s*[kmbKMB]?"""))
                        }

                        val rawArtist = cleanArtists?.joinToString(", ") { a -> a.name }?.ifBlank { null }
                            ?: ytItem.artists?.firstOrNull()?.name
                            ?: podcastPage?.podcast?.author?.name
                            ?: title
                        val artistName = cleanArtistDisplayName(rawArtist)
                        val dur = ytItem.duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) } ?: ""
                        val meta = listOfNotNull(ytItem.viewCountText, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                        PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, artistName, ytItem.thumbnail ?: "", meta, itemType = "Episode")
                    }
                }

                if (epList.isNullOrEmpty()) {
                    val playEndpoint = podcastPage?.podcast?.playEndpoint
                    val watchPlId = playEndpoint?.playlistId?.takeIf { it.isNotBlank() }
                    val nextEp = playEndpoint ?: watchPlId?.let {
                        com.musicplayer.lytrix.innertube.models.WatchEndpoint(playlistId = it)
                    }
                    if (nextEp != null) {
                        val nextRes = com.musicplayer.lytrix.innertube.YouTube.next(nextEp).getOrNull()
                        epList = nextRes?.items?.map { ytItem ->
                            val rawArtist = ytItem.artists?.joinToString(", ") { a -> a.name }
                                ?: podcastPage?.podcast?.author?.name
                                ?: title
                            val dur = ytItem.duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) } ?: ""
                            PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, cleanArtistDisplayName(rawArtist), ytItem.thumbnail ?: "", dur, itemType = "Episode")
                        }
                    }
                }

                ytPlaylistPageDetails.value = when {
                    plResult != null && plResult.songs.isNotEmpty() -> plResult
                    podcastPage != null -> {
                        val p = podcastPage.podcast
                        val mappedSongs = podcastPage.episodes.map { ep ->
                            com.musicplayer.lytrix.innertube.models.SongItem(
                                id = ep.id,
                                title = ep.title,
                                artists = listOfNotNull(ep.author ?: p.author),
                                album = ep.podcast,
                                duration = ep.duration,
                                thumbnail = ep.thumbnail,
                                endpoint = ep.endpoint,
                            )
                        }
                        com.musicplayer.lytrix.innertube.pages.PlaylistPage(
                            playlist = com.musicplayer.lytrix.innertube.models.PlaylistItem(
                                id = p.id,
                                title = p.title.ifBlank { _ytPlaylistName.value },
                                author = p.author,
                                songCountText = p.episodeCountText ?: epList?.size?.takeIf { it > 0 }?.let { "$it episodes" },
                                thumbnail = p.thumbnail,
                                playEndpoint = p.playEndpoint,
                                shuffleEndpoint = p.shuffleEndpoint,
                                radioEndpoint = null,
                            ),
                            songs = mappedSongs,
                            songsContinuation = null,
                            continuation = null,
                        )
                    }
                    else -> null
                }

                epList
            } else {
                val cleanId = id.removePrefix("VL")
                val plPage = com.musicplayer.lytrix.innertube.YouTube.playlist(cleanId).getOrNull()
                ytPlaylistPageDetails.value = plPage
                if (plPage != null && plPage.playlist.title.isNotBlank()) {
                    _ytPlaylistName.value = plPage.playlist.title
                }
                plPage?.songs?.mapNotNull { ytItem ->
                    val durStr = ytItem.duration?.let { secs ->
                        val m = secs / 60
                        val s = secs % 60
                        "$m:${s.toString().padStart(2, '0')}"
                    } ?: ""
                    PlayerViewModel.YtMusicTrack(
                        id = ytItem.id,
                        title = ytItem.title,
                        artist = ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown",
                        thumbnailUrl = ytItem.thumbnail ?: plPage.playlist.thumbnail ?: "",
                        playCount = durStr,
                        itemType = "Song",
                        explicit = ytItem.explicit,
                        setVideoId = ytItem.setVideoId,
                    )
                }
            }

            _ytPlaylistDetails.value = items ?: emptyList()
        } catch (e: Exception) {
            _ytPlaylistDetails.value = emptyList()
        } finally {
            isYtPlaylistLoading.value = false
        }
    }
}

fun PlayerViewModel.saveYtPlaylistSilently(
    id: String,
    type: String,
    title: String,
    thumbnailUrl: String,
    context: android.content.Context,
    callRemoteSave: Boolean = true,
) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val safeTitle = title.replace('/', '_')
        val dbName = if (type == "Album") "online_albums_meta" else if (type == "Podcast") "online_podcasts_meta" else "online_playlists_meta"
        val prefix = if (type == "Album") "online_album_" else if (type == "Podcast") "online_podcast_" else "online_pl_"
        val targetPrefs = context.getSharedPreferences(dbName, android.content.Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", android.content.Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", android.content.Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", android.content.Context.MODE_PRIVATE)
        val songPrefs = context.getSharedPreferences("$prefix$safeTitle", android.content.Context.MODE_PRIVATE)
        try {
            // ১. ইনারটিউব API দিয়ে চোখের পলকে সব গান ফেচ করে আনা হচ্ছে (NewPipe বাদ!)
            val items = if (type == "Album") {
                com.musicplayer.lytrix.innertube.YouTube.album(id).getOrNull()?.songs?.mapNotNull { ytItem ->
                    PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown", ytItem.thumbnail ?: "")
                }

            } else if (type == "Podcast" || id.startsWith("MPSP")) {
                var epItems = com.musicplayer.lytrix.innertube.YouTube.podcast(id).getOrNull()?.episodes?.mapNotNull { ep ->
                    val artistName = cleanArtistDisplayName(ep.author?.name ?: title)
                    PlayerViewModel.YtMusicTrack(ep.id, ep.title, artistName, ep.thumbnail, ep.publishDateText ?: "", itemType = "Episode")
                }

                if (epItems.isNullOrEmpty()) {
                    val cleanId = if (id.startsWith("MPSP")) id.removePrefix("MPSP") else id.removePrefix("VL")
                    val targetId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"
                    epItems = com.musicplayer.lytrix.innertube.YouTube.playlist(targetId).getOrNull()?.songs?.mapNotNull { ytItem ->
                        val rawArtist = ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown"
                        val artistName = cleanArtistDisplayName(rawArtist)
                        PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, artistName, ytItem.thumbnail ?: "", itemType = "Episode")
                    }
                }

                epItems
            } else {
                // "VL" প্রিফিক্স থাকলে রিমুভ করে নেবে, যাতে ইনারটিউব কনফিউজড না হয়
                val cleanId = id.removePrefix("VL")
                val plPage = com.musicplayer.lytrix.innertube.YouTube.playlist(cleanId).getOrNull()
                if (plPage != null && type == "Playlist") {
                    targetPrefs.edit().putBoolean("editable_$title", plPage.playlist.isEditable).apply()
                }
                plPage?.songs?.mapNotNull { ytItem ->
                    PlayerViewModel.YtMusicTrack(
                        id = ytItem.id,
                        title = ytItem.title,
                        artist = ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown",
                        thumbnailUrl = ytItem.thumbnail ?: "",
                        setVideoId = ytItem.setVideoId,
                    )
                }
            }

            val tracks = items ?: emptyList()
            // ২. গানগুলো ডাটাবেসে সেভ করা হচ্ছে
            val editor = songPrefs.edit()
            editor.clear() // পুরনো ডাটা থাকলে ক্লিন করে নেবে
            tracks.forEachIndexed { idx, track ->
                val obj = org.json.JSONObject()
                obj.put("id", track.id)
                obj.put("originalId", track.id)
                obj.put("title", track.title)
                obj.put("name", track.title)
                obj.put("artist", track.artist)
                // 🔥 গানের নিজস্ব ছবি থাকলে সেটা, না থাকলে এলবামের ছবি বসবে
                obj.put("imageUrl", track.thumbnailUrl.ifEmpty { thumbnailUrl })
                obj.put("downloadUrl", "")
                obj.put("order_index", idx)
                if (!track.setVideoId.isNullOrBlank()) obj.put("setVideoId", track.setVideoId)
                val entryKey = if (!track.setVideoId.isNullOrBlank()) "song_${track.id}_${track.setVideoId}" else track.id
                editor.putString(entryKey, obj.toString())
            }

            editor.apply()
            // ৩. এলবাম/প্লেলিস্টের মেটাডেটা সেভ করা হচ্ছে
            val isPodType = type.equals("Podcast", ignoreCase = true)
            val canSyncRemote = (!isPodType || com.musicplayer.lytrix.sync.YtmSyncMutations.isSyncableYouTubePodcastId(id))
            val isYtmSynced = canSyncRemote &&
                com.musicplayer.lytrix.sync.YtmSyncMutations.canSyncWithAccount(context)
            val sourceLabel = if (isYtmSynced) "$type • YouTube Sync" else "YouTube"
            val set = targetPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
            set.add(safeTitle)
            targetPrefs.edit()
                .putStringSet("names", set)
                .putInt("count_$safeTitle", tracks.size)
                .commit()
            coverPrefs.edit().putString(safeTitle, thumbnailUrl).commit()
            timePrefs.edit().putLong(safeTitle, System.currentTimeMillis()).commit()
            idPrefs.edit().putString(safeTitle, id).commit()
            context.getSharedPreferences("playlist_source", android.content.Context.MODE_PRIVATE)
                .edit()
                .putString(safeTitle, sourceLabel)
                .commit()
            if (callRemoteSave && canSyncRemote && id.isNotBlank()) {
                com.musicplayer.lytrix.sync.YtmSyncMutations.syncCollectionSave(
                    context = context,
                    collectionId = id,
                    isAlbum = type.equals("Album", ignoreCase = true),
                    isPodcast = isPodType,
                    saved = true,
                    collectionTitle = safeTitle,
                )
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                android.widget.Toast.makeText(context, "$type Synced! (${tracks.size} tracks saved)", android.widget.Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                android.widget.Toast.makeText(context, "Failed to sync $type tracks.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.downloadYtPlaylistSilently(id: String, type: String, title: String, context: android.content.Context) {
    android.widget.Toast.makeText(context, "Fetching tracks for '$title' to download...", android.widget.Toast.LENGTH_SHORT).show()
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val prefix = if (type == "Album") "online_album_" else if (type == "Podcast") "online_podcast_" else "online_pl_"
        val songPrefs = context.getSharedPreferences("$prefix$title", android.content.Context.MODE_PRIVATE)
        val tracksToDownload = mutableListOf<PlayerViewModel.YtMusicTrack>()
        // ১. যদি অলরেডি সেভ করা থাকে, লোকাল প্রেফ থেকে গানগুলো নিয়ে নেবে
        val allEntries = songPrefs.all
        if (allEntries.isNotEmpty()) {
            allEntries.values.forEach { v ->
                try {
                    val obj = org.json.JSONObject(v.toString())
                    val trackId = obj.optString("id", "")
                    val trackTitle = obj.optString("title", obj.optString("name", "Unknown"))
                    val trackArtist = obj.optString("artist", "Unknown Artist")
                    val trackImg = obj.optString("imageUrl", "")
                    if (trackId.isNotBlank()) {
                        tracksToDownload.add(PlayerViewModel.YtMusicTrack(trackId, trackTitle, trackArtist, trackImg))
                    }

                } catch (_: Exception) {}
            }
        }

        // ২. লোকাল প্রেফে না থাকলে অনলাইন থেকে গানগুলো আনবে
        if (tracksToDownload.isEmpty()) {
            try {
                val fetched = if (type == "Album") {
                    com.musicplayer.lytrix.innertube.YouTube.album(id).getOrNull()?.songs?.mapNotNull { ytItem ->
                        PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown", ytItem.thumbnail ?: "")
                    }

                } else if (type == "Podcast" || id.startsWith("MPSP")) {
                    var epItems = com.musicplayer.lytrix.innertube.YouTube.podcast(id).getOrNull()?.episodes?.mapNotNull { ep ->
                        PlayerViewModel.YtMusicTrack(ep.id, ep.title, ep.author?.name ?: title, ep.thumbnail, ep.publishDateText ?: "", itemType = "Episode")
                    }

                    if (epItems.isNullOrEmpty()) {
                        val cleanId = if (id.startsWith("MPSP")) id.removePrefix("MPSP") else id.removePrefix("VL")
                        val targetId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"
                        epItems = com.musicplayer.lytrix.innertube.YouTube.playlist(targetId).completed().getOrNull()?.songs?.mapNotNull { ytItem ->
                            PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown", ytItem.thumbnail ?: "", itemType = "Episode")
                        }
                    }

                    epItems
                } else {
                    val cleanId = id.removePrefix("VL")
                    com.musicplayer.lytrix.innertube.YouTube.playlist(cleanId).completed().getOrNull()?.songs?.mapNotNull { ytItem ->
                        PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown", ytItem.thumbnail ?: "")
                    }
                }

                if (!fetched.isNullOrEmpty()) {
                    tracksToDownload.addAll(fetched)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (tracksToDownload.isEmpty()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                android.widget.Toast.makeText(context, "Could not load tracks for '$title'", android.widget.Toast.LENGTH_SHORT).show()
            }

            return@launch
        }

        // ৩. প্রতিটা গানের ডাউনলোড শুরু করা
        var startedCount = 0
        tracksToDownload.forEach { track ->
            if (!com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, track.id, track.title)) {
                com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
                    context, track.id, track.title, track.artist, track.thumbnailUrl ?: "", ""
                )
                startedCount++
            }
        }

        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            if (startedCount > 0) {
                android.widget.Toast.makeText(context, "Downloading $startedCount tracks from '$title'...", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(context, "All tracks from '$title' are already downloaded!", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.closeYtPlaylist() {
    _ytPlaylistDetails.value = null
    ytAlbumPageDetails.value = null
    ytPlaylistPageDetails.value = null
}

internal suspend fun PlayerViewModel.resolveYtTrackToAppSong(
    context: Context,
    track: PlayerViewModel.YtMusicTrack,
    resolvedAlbum: String,
): Song? {
    val localFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(
        context,
        track.id,
        track.title,
    )
    val cleanArtist = cleanArtistDisplayName(track.artist)
    if (localFile != null && localFile.exists()) {
        return Song(
            id = track.id.hashCode().toLong(),
            title = track.title,
            artist = cleanArtist,
            album = if (resolvedAlbum.isNotBlank()) resolvedAlbum else "Offline Downloaded",
            duration = 0L,
            uriString = "file://" + localFile.absolutePath,
            filePath = "OFFLINE",
            albumArtUriString = track.thumbnailUrl,
            isVideo = false,
            hasLyrics = false,
            originalId = track.id,
        )
    }
    val thumb = track.thumbnailUrl
    var realId = if (thumb.contains("ytimg.com/vi/")) {
        thumb.substringAfter("vi/").substringBefore("/")
    } else {
        track.id
    }
    if (realId.startsWith("spotify_")) {
        realId = com.musicplayer.lytrix.spotify.SpotifyTrackResolver.resolveToYouTubeId(
            context = context,
            title = track.title,
            artist = track.artist,
            spotifyTrackId = realId,
        )
    }
    if (realId.isBlank() || realId.startsWith("spotify_")) return null
    return Song(
        id = realId.hashCode().toLong(),
        title = track.title,
        artist = cleanArtist,
        album = resolvedAlbum,
        duration = 0L,
        uriString = "https://www.youtube.com/watch?v=$realId",
        filePath = "ONLINE_LYTRIX",
        albumArtUriString = track.thumbnailUrl,
        isVideo = false,
        hasLyrics = false,
        originalId = track.id,
    )
}

internal fun PlayerViewModel.trackNeedsNetworkSpotifyResolve(context: Context, track: PlayerViewModel.YtMusicTrack): Boolean {
    val thumb = track.thumbnailUrl
    val idCandidate = if (thumb.contains("ytimg.com/vi/")) {
        thumb.substringAfter("vi/").substringBefore("/")
    } else {
        track.id
    }
    return idCandidate.startsWith("spotify_") &&
        com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(context, track.id, track.title)?.exists() != true &&
        com.musicplayer.lytrix.spotify.SpotifyTrackResolver.getCurrentMatchId(context, idCandidate) == null &&
        !com.musicplayer.lytrix.spotify.SpotifyTrackResolver.isKnownMissingOnYouTube(context, idCandidate)
}

fun PlayerViewModel.playLytrixPlaylist(
    tracks: List<PlayerViewModel.YtMusicTrack>,
    startIndex: Int,
    context: android.content.Context,
    albumTitle: String? = null,
    isShuffle: Boolean = false,
) {
    if (shouldBlockGuestPlayback()) {
        Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
        return
    }
    if (tracks.isEmpty()) return
    val safeStartIndex = startIndex.coerceIn(tracks.indices)
    // Do NOT stamp stale ytPlaylistName.value as the song's album name!
    // Only use an explicit albumTitle when actually launching from an Album screen.
    val resolvedAlbum = albumTitle?.takeIf { it.isNotBlank() } ?: ""
    val clickedTrack = tracks[safeStartIndex]
    saveToYtHistory(clickedTrack)
    val loadGen = playlistLoadGeneration.incrementAndGet()
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val batchSize = 5
        try {
            val firstAppSong = runCatching { resolveYtTrackToAppSong(context, clickedTrack, resolvedAlbum) }.getOrNull()
            if (firstAppSong == null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    Toast.makeText(context, "Could not find a playable YouTube version for ${clickedTrack.title}", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (loadGen != playlistLoadGeneration.get()) return@withContext
                playSongInternal(firstAppSong, listOf(firstAppSong), cancelLoaderOnNewQueue = false)
            }

            // Previous tracks — nearest-first chunks of 5 behind current song
            val rawPrev = tracks.take(safeStartIndex)
            val prevToLoad = if (
                isShuffle ||
                _shuffleModeEnabled.value ||
                rawPrev.size <= 40 ||
                !rawPrev.any { trackNeedsNetworkSpotifyResolve(context, it) }
            ) {
                rawPrev
            } else {
                rawPrev.takeLast(40)
            }
            val prevChunksNearestFirst = prevToLoad.reversed().chunked(batchSize).map { it.reversed() }
            for ((prevIdx, prevChunk) in prevChunksNearestFirst.withIndex()) {
                if (loadGen != playlistLoadGeneration.get()) break
                if (prevIdx > 0 && prevChunk.any { trackNeedsNetworkSpotifyResolve(context, it) }) {
                    delay(800L)
                    if (loadGen != playlistLoadGeneration.get()) break
                }
                if (loadGen == playlistLoadGeneration.get()) _isPlaylistQueueLoading.value = true
                val resolvedPrev = coroutineScope {
                    prevChunk.map { track ->
                        async { runCatching { resolveYtTrackToAppSong(context, track, resolvedAlbum) }.getOrNull() }
                    }.awaitAll().filterNotNull()
                }
                if (resolvedPrev.isEmpty()) continue
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (loadGen != playlistLoadGeneration.get()) return@withContext
                    val controller = mediaController ?: return@withContext
                    if (controller.mediaItemCount == 0) return@withContext
                    val curIdx = controller.currentMediaItemIndex.coerceAtLeast(0)
                    val resumePosMs = controller.currentPosition.coerceAtLeast(0L)
                    val prevMediaItems = resolvedPrev.map { song -> buildSongMediaItem(song) }
                    controller.addMediaItems(0, prevMediaItems)
                    val targetIdx = curIdx + resolvedPrev.size
                    if (controller.currentMediaItemIndex != targetIdx) {
                        controller.seekTo(targetIdx, resumePosMs)
                    }
                    val updatedList = _currentQueueList.value.toMutableList()
                    resolvedPrev.reversed().forEach { updatedList.add(0, it) }
                    _currentQueueList.value = updatedList
                    lastSentQueueList = updatedList
                }
            }

            // Upcoming tracks — first 5 immediately, then smoothly over time (5 every ~0.85s)
            // up to ~70 uncached Spotify tracks ahead, and pacing naturally with playback on 100+ track lists
            // so playlists of 50-100 songs complete without stopping while avoiding YouTube IP blocks.
            val nextChunks = tracks.drop(safeStartIndex + 1).chunked(batchSize)
            var uncachedSpotifyBatchesResolved = 0
            for ((chunkIndex, chunk) in nextChunks.withIndex()) {
                if (loadGen != playlistLoadGeneration.get()) break

                val chunkNeedsNetworkResolve = chunk.any { trackNeedsNetworkSpotifyResolve(context, it) }

                if (chunkIndex > 0) {
                    if (chunkNeedsNetworkResolve) {
                        val gentleDelayMs = if (uncachedSpotifyBatchesResolved >= 14) 1800L else 1500L
                        delay(gentleDelayMs)
                        if (loadGen != playlistLoadGeneration.get()) break

                        // On very large uncached Spotify playlists (80+ tracks), hold at ~70 ahead until playback advances
                        if (uncachedSpotifyBatchesResolved >= 14 && !isShuffle && !_shuffleModeEnabled.value) {
                            _isPlaylistQueueLoading.value = false
                            while (loadGen == playlistLoadGeneration.get() && !isShuffle && !_shuffleModeEnabled.value) {
                                val aheadCount = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    val c = mediaController
                                    if (c == null || c.mediaItemCount == 0) -1
                                    else (c.mediaItemCount - 1 - c.currentMediaItemIndex)
                                }
                                if (aheadCount in 0 until 60) break
                                delay(800L)
                            }
                            if (loadGen != playlistLoadGeneration.get()) break
                        }
                    } else {
                        delay(30L)
                        if (loadGen != playlistLoadGeneration.get()) break
                    }
                }

                if (loadGen == playlistLoadGeneration.get()) _isPlaylistQueueLoading.value = true
                val resolvedChunk = coroutineScope {
                    chunk.map { track ->
                        async { runCatching { resolveYtTrackToAppSong(context, track, resolvedAlbum) }.getOrNull() }
                    }.awaitAll().filterNotNull()
                }
                if (chunkNeedsNetworkResolve) uncachedSpotifyBatchesResolved++
                if (resolvedChunk.isEmpty()) continue
                if (loadGen != playlistLoadGeneration.get()) break

                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (loadGen != playlistLoadGeneration.get()) return@withContext
                    val controller = mediaController ?: return@withContext
                    val mediaItems = resolvedChunk.map { buildSongMediaItem(it) }
                    val currentList = _currentQueueList.value.toMutableList()
                    currentList.addAll(resolvedChunk)
                    _currentQueueList.value = currentList
                    lastSentQueueList = currentList
                    controller.addMediaItems(mediaItems)
                }
            }
        } finally {
            if (loadGen == playlistLoadGeneration.get()) {
                _isPlaylistQueueLoading.value = false
            }
        }
    }
}

fun PlayerViewModel.startSongRadio(context: Context, song: com.musicplayer.lytrix.model.JioSaavnSong) {
    val rawId = song.id.trim()
    val isJio = song.downloadUrl.contains("saavn", ignoreCase = true) ||
        song.imageUrl.contains("saavn", ignoreCase = true)
    if (rawId.isBlank() || isJio) {
        Toast.makeText(context, "Radio mix is available for YouTube Music tracks", Toast.LENGTH_SHORT).show()
        return
    }
    Toast.makeText(context, "Starting radio for ${song.name}...", Toast.LENGTH_SHORT).show()
    viewModelScope.launch(Dispatchers.IO) {
        val nextResult = com.musicplayer.lytrix.innertube.YouTube.next(
            com.musicplayer.lytrix.innertube.models.WatchEndpoint(
                videoId = rawId,
                playlistId = "RDAMVM$rawId"
            )
        ).getOrNull()
        val radioFilterCfg = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(context)
        val mixTracks = nextResult?.items.orEmpty().map { item ->
            val artistId = item.artists?.firstOrNull { !it.id.isNullOrBlank() }?.id
            PlayerViewModel.YtMusicTrack(
                id = item.id,
                title = item.title,
                artist = item.artists?.joinToString(", ") { it.name } ?: "Unknown",
                thumbnailUrl = item.thumbnail ?: song.imageUrl,
                playCount = "",
                itemType = "Song",
                explicit = item.explicit,
                primaryArtistId = artistId,
            )
        }.filterNot { track ->
            _notInterestedSongIds.value.contains(track.id) ||
                com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
                    artist = track.artist,
                    explicit = track.explicit,
                    config = radioFilterCfg,
                    artistId = track.primaryArtistId,
                )
        }.distinctBy { it.id }

        withContext(Dispatchers.Main) {
            if (mixTracks.isEmpty()) {
                Toast.makeText(context, "Could not start radio for this song", Toast.LENGTH_SHORT).show()
            } else {
                playLytrixPlaylist(mixTracks, 0, context)
            }
        }
    }
}

internal suspend fun PlayerViewModel.fetchYtCollectionTracks(id: String, type: String, title: String): List<PlayerViewModel.YtMusicTrack> {
    return when {
        type == "Album" -> {
            com.musicplayer.lytrix.innertube.YouTube.album(id).getOrNull()?.songs?.mapNotNull { ytItem ->
                PlayerViewModel.YtMusicTrack(
                    ytItem.id,
                    ytItem.title,
                    ytItem.artists?.joinToString(", ") { it.name } ?: "Unknown",
                    ytItem.thumbnail ?: ""
                )
            }.orEmpty()
        }
        type == "Podcast" || id.startsWith("MPSP") -> {
            val podcastEps = com.musicplayer.lytrix.innertube.YouTube.podcast(id).getOrNull()?.episodes?.mapNotNull { ep ->
                PlayerViewModel.YtMusicTrack(ep.id, ep.title, ep.author?.name ?: title, ep.thumbnail, itemType = "Episode")
            }.orEmpty()
            if (podcastEps.isNotEmpty()) podcastEps else {
                val cleanId = id.removePrefix("MPSP").removePrefix("VL")
                com.musicplayer.lytrix.innertube.YouTube.playlist("VL$cleanId").getOrNull()?.songs?.mapNotNull { ytItem ->
                    PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { it.name } ?: "Unknown", ytItem.thumbnail ?: "", itemType = "Episode")
                }.orEmpty()
            }
        }
        else -> {
            val cleanId = id.removePrefix("VL")
            com.musicplayer.lytrix.innertube.YouTube.playlist(cleanId).getOrNull()?.songs?.mapNotNull { ytItem ->
                PlayerViewModel.YtMusicTrack(ytItem.id, ytItem.title, ytItem.artists?.joinToString(", ") { it.name } ?: "Unknown", ytItem.thumbnail ?: "")
            }.orEmpty()
        }
    }
}

fun PlayerViewModel.playYtPlaylistShuffle(context: Context, id: String, type: String, title: String) {
    Toast.makeText(context, "Shuffling $title...", Toast.LENGTH_SHORT).show()
    viewModelScope.launch(Dispatchers.IO) {
        val fetched = fetchYtCollectionTracks(id, type, title)
        withContext(Dispatchers.Main) {
            if (fetched.isEmpty()) {
                Toast.makeText(context, "Could not load tracks for $title", Toast.LENGTH_SHORT).show()
            } else {
                val albumArg = if (type == "Album") title else null
                playLytrixPlaylist(fetched.shuffled(), 0, context, albumTitle = albumArg, isShuffle = true)
            }
        }
    }
}

fun PlayerViewModel.playNextYtPlaylist(context: Context, id: String, type: String, title: String) {
    Toast.makeText(context, "Adding $title to Play Next...", Toast.LENGTH_SHORT).show()
    viewModelScope.launch(Dispatchers.IO) {
        val fetched = fetchYtCollectionTracks(id, type, title)
        if (fetched.isEmpty()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Could not load tracks for $title", Toast.LENGTH_SHORT).show()
            }
            return@launch
        }
        val albumArg = if (type == "Album") title else ""
        val songs = fetched.take(30).map { track ->
            val thumb = track.thumbnailUrl
            val realId = if (thumb.contains("ytimg.com/vi/")) thumb.substringAfter("vi/").substringBefore("/") else track.id
            Song(
                id = realId.hashCode().toLong(),
                title = track.title,
                artist = cleanArtistDisplayName(track.artist),
                album = albumArg.ifBlank { "Play Next" },
                duration = 0L,
                uriString = "https://www.youtube.com/watch?v=$realId",
                filePath = "ONLINE_LYTRIX",
                albumArtUriString = track.thumbnailUrl,
                isVideo = false,
                hasLyrics = false,
                originalId = track.id
            )
        }
        withContext(Dispatchers.Main) {
            val controller = mediaController
            if (controller == null || _currentQueueList.value.isEmpty()) {
                playSong(songs.first(), songs)
                return@withContext
            }
            val currentList = _currentQueueList.value.toMutableList()
            val currentIndex = controller.currentMediaItemIndex
            val preventDuplicates = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.isPreventDuplicates(context)
            if (preventDuplicates) {
                val plan = com.musicplayer.lytrix.data.preferences.QueueDeduplicationHelper.plan(
                    existing = currentList,
                    currentIndex = currentIndex,
                    incoming = songs,
                )
                for (rmIdx in plan.indicesToRemove.asReversed()) {
                    currentList.removeAt(rmIdx)
                    if (rmIdx < controller.mediaItemCount) controller.removeMediaItem(rmIdx)
                }
                if (plan.filteredAdditions.isNotEmpty()) {
                    val insertAt = (plan.adjustedCurrentIndex + 1).coerceIn(0, currentList.size)
                    val items = plan.filteredAdditions.map { s -> buildSongMediaItem(s) }
                    currentList.addAll(insertAt, plan.filteredAdditions)
                    controller.addMediaItems(insertAt, items)
                }
                _currentQueueList.value = currentList
                val added = plan.filteredAdditions.size
                val msg = if (added > 0) "Added $added tracks to Play Next!" else "Already playing or in queue"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } else {
                val insertAt = (currentIndex + 1).coerceIn(0, currentList.size)
                val items = songs.map { s -> buildSongMediaItem(s) }
                currentList.addAll(insertAt, songs)
                _currentQueueList.value = currentList
                controller.addMediaItems(insertAt, items)
                Toast.makeText(context, "Added ${songs.size} tracks to Play Next!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.saveToYtHistory(track: PlayerViewModel.YtMusicTrack) {
    val context = appContext ?: return
    if (com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isPauseListenHistory(context)) return
    if (currentMediaCategory.value in listOf("PODCAST", "AUDIOBOOK")) return
    if (track.id.startsWith("pod_") || track.id.startsWith("ab_") || track.id.startsWith("spotify_")) return
    if (track.title.contains("audiobook", ignoreCase = true) || track.title.contains("podcast", ignoreCase = true) ||
        track.artist.contains("audiobook", ignoreCase = true) || track.artist.contains("podcast", ignoreCase = true) ||
        track.artist.contains("Peaks Audiobooks", ignoreCase = true)) return
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
            val historyJson = prefs.getString("history_list", "[]") ?: "[]"
            val jsonArray = org.json.JSONArray(historyJson)
            val newList = mutableListOf<PlayerViewModel.YtMusicTrack>()
            newList.add(track) // নতুন প্লে করা গানটা সবার ওপরে থাকবে
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                // ডুপ্লিকেট গান বাদ দেওয়া হচ্ছে এবং ম্যাক্সিমাম ৫০ টা গান সেভ থাকবে
                if (id != track.id && newList.size < 50) {
                    newList.add(PlayerViewModel.YtMusicTrack(id, obj.getString("title"), obj.getString("artist"), obj.getString("thumbnailUrl"), explicit = obj.optBoolean("explicit", false)))
                }
            }

            val newArray = org.json.JSONArray()
            newList.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("title", it.title)
                obj.put("artist", it.artist)
                obj.put("thumbnailUrl", it.thumbnailUrl)
                obj.put("explicit", it.explicit)
                newArray.put(obj)
            }

            prefs.edit().putString("history_list", newArray.toString()).apply()
        } catch (e: Exception) { e.printStackTrace() }
    }
}

suspend fun PlayerViewModel.getOrFetchPlaylistPreviewTracks(playlistId: String): List<PlayerViewModel.YtMusicTrack> {
    val cleanId = playlistId.removePrefix("VL").trim()
    if (cleanId.isBlank()) return emptyList()
    val now = System.currentTimeMillis()
    synchronized(playlistPreviewCacheLock) {
        val cached = playlistPreviewCache[cleanId]
        if (cached != null && now - cached.first < playlistPreviewTtlMs) {
            val hiddenIds = _notInterestedSongIds.value
            return cached.second.filterNot { hiddenIds.contains(it.id) }
        }
    }
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val playlistSongs = com.musicplayer.lytrix.innertube.YouTube.playlist(cleanId).getOrNull()?.songs ?: return@withContext emptyList()
            val hiddenIds = _notInterestedSongIds.value
            val tracks = playlistSongs.filterNot { hiddenIds.contains(it.id) }.take(7).mapNotNull { ytItem ->
                val durationString = ytItem.duration?.let { seconds ->
                    val min = seconds / 60
                    val sec = seconds % 60
                    String.format("%d:%02d", min, sec)
                } ?: ""
                PlayerViewModel.YtMusicTrack(
                    id = ytItem.id,
                    title = ytItem.title,
                    artist = ytItem.artists?.joinToString(", ") { a -> a.name } ?: "Unknown",
                    thumbnailUrl = ytItem.thumbnail ?: "",
                    playCount = durationString,
                    explicit = ytItem.explicit,
                )
            }
            synchronized(playlistPreviewCacheLock) {
                if (playlistPreviewCache.size >= 40) {
                    val firstKey = playlistPreviewCache.keys.firstOrNull()
                    if (firstKey != null) playlistPreviewCache.remove(firstKey)
                }
                playlistPreviewCache[cleanId] = now to tracks
            }
            tracks
        } catch (_: Exception) {
            emptyList()
        }
    }
}

internal fun PlayerViewModel.loadPlaylistPreviews(cards: List<PlayerViewModel.FeaturedPlaylistCard>) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        cards.take(6).forEach { card ->
            try {
                val tracks = getOrFetchPlaylistPreviewTracks(card.id)
                if (tracks.isNotEmpty()) {
                    val currentCards = _featuredCards.value.toMutableList()
                    val index = currentCards.indexOfFirst { it.id == card.id }
                    if (index != -1) {
                        currentCards[index] = currentCards[index].copy(previewSongs = tracks)
                        _featuredCards.value = currentCards
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

internal fun PlayerViewModel.getLocalYtSections(): List<PlayerViewModel.YtMusicSection> {
    val list = mutableListOf<PlayerViewModel.YtMusicTrack>()
    val context = appContext ?: return emptyList()
    try {
        val prefs = context.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
        val historyJson = prefs.getString("history_list", "[]") ?: "[]"
        val jsonArray = org.json.JSONArray(historyJson)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(PlayerViewModel.YtMusicTrack(obj.getString("id"), obj.getString("title"), obj.getString("artist"), obj.getString("thumbnailUrl"), explicit = obj.optBoolean("explicit", false)))
        }

    } catch (e: Exception) {}
    val sections = mutableListOf<PlayerViewModel.YtMusicSection>()
    if (list.isNotEmpty()) {
        sections.add(PlayerViewModel.YtMusicSection("Keep listening", list.take(15)))
        if (list.size > 3) sections.add(PlayerViewModel.YtMusicSection("Your Quick picks", list.shuffled().take(10)))
    }

    return sections
}

internal suspend fun PlayerViewModel.resolveOnlineSongToAppSong(
    context: Context,
    jioSong: com.musicplayer.lytrix.model.JioSaavnSong,
    onlineAlbumFallback: String,
): Song? {
    val localFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(
        context,
        jioSong.id,
        jioSong.name,
    )
    val isOffline = localFile != null && localFile.exists()
    val finalUri = when {
        isOffline -> "file://" + localFile!!.absolutePath
        jioSong.downloadUrl.startsWith("yt:") ->
            "https://www.youtube.com/watch?v=${jioSong.downloadUrl.removePrefix("yt:").trim()}"
        jioSong.downloadUrl.isNotBlank() -> jioSong.downloadUrl
        jioSong.id.startsWith("spotify_") -> {
            val resolvedId = com.musicplayer.lytrix.spotify.SpotifyTrackResolver.resolveToYouTubeId(
                context = context,
                title = jioSong.name,
                artist = jioSong.artist,
                spotifyTrackId = jioSong.id,
            )
            if (resolvedId.isBlank() || resolvedId.startsWith("spotify_")) ""
            else "https://www.youtube.com/watch?v=$resolvedId"
        }
        jioSong.id.isNotBlank() -> "https://www.youtube.com/watch?v=${jioSong.id}"
        else -> ""
    }
    if (finalUri.isBlank()) return null
    val isYtUri = finalUri.contains("youtube.com", ignoreCase = true) || finalUri.contains("youtu.be", ignoreCase = true)
    return Song(
        id = jioSong.id.hashCode().toLong(),
        title = jioSong.name,
        artist = jioSong.artist,
        album = if (isOffline) "Offline Downloaded" else onlineAlbumFallback,
        duration = 0L,
        uriString = finalUri,
        filePath = when {
            isOffline -> "OFFLINE"
            isYtUri -> "ONLINE_LYTRIX"
            else -> "ONLINE"
        },
        albumArtUriString = jioSong.imageUrl,
        isVideo = false,
        hasLyrics = false,
        originalId = jioSong.id,
    )
}

fun PlayerViewModel.playNextOnline(context: Context, jioSong: com.musicplayer.lytrix.model.JioSaavnSong) {
    viewModelScope.launch(Dispatchers.IO) {
        withContext(Dispatchers.Main) { Toast.makeText(context, "Adding to Play Next...", Toast.LENGTH_SHORT).show() }
        val appSong = resolveOnlineSongToAppSong(context, jioSong, "Play Next")
        if (appSong != null) {
            withContext(Dispatchers.Main) {
                val controller = mediaController ?: return@withContext
                val mediaItem = buildSongMediaItem(appSong)
                val currentList = _currentQueueList.value.toMutableList()
                val currentIndex = controller.currentMediaItemIndex
                val preventDuplicates = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.isPreventDuplicates(context)
                if (preventDuplicates) {
                    val plan = com.musicplayer.lytrix.data.preferences.QueueDeduplicationHelper.plan(
                        existing = currentList,
                        currentIndex = currentIndex,
                        incoming = listOf(appSong),
                    )
                    if (plan.filteredAdditions.isEmpty()) {
                        Toast.makeText(context, "Track is already playing", Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    for (rmIdx in plan.indicesToRemove.asReversed()) {
                        currentList.removeAt(rmIdx)
                        if (rmIdx < controller.mediaItemCount) controller.removeMediaItem(rmIdx)
                    }
                    val insertAt = if (plan.adjustedCurrentIndex in currentList.indices) plan.adjustedCurrentIndex + 1 else currentList.size
                    currentList.add(insertAt, appSong)
                    controller.addMediaItem(insertAt, mediaItem)
                } else if (currentIndex >= 0 && currentIndex < currentList.size) {
                    currentList.add(currentIndex + 1, appSong)
                    controller.addMediaItem(currentIndex + 1, mediaItem)
                } else {
                    currentList.add(appSong)
                    controller.addMediaItem(mediaItem)
                }

                _currentQueueList.value = currentList
                Toast.makeText(context, "Added to Play Next!", Toast.LENGTH_SHORT).show()
            }
        } else {
            val msg = if (jioSong.id.startsWith("spotify_")) {
                "Not available on YouTube Music"
            } else {
                "Failed to load audio!"
            }
            withContext(Dispatchers.Main) { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
        }
    }
}

fun PlayerViewModel.enqueueOnlineSongs(
    context: Context,
    songs: List<com.musicplayer.lytrix.model.JioSaavnSong>,
    playNext: Boolean,
) {
    if (songs.isEmpty()) return
    if (shouldBlockGuestPlayback()) {
        Toast.makeText(context, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
        return
    }
    viewModelScope.launch(Dispatchers.IO) {
        val hasControllerAndQueue = withContext(Dispatchers.Main) {
            mediaController != null && _currentQueueList.value.isNotEmpty()
        }
        if (!hasControllerAndQueue) {
            withContext(Dispatchers.Main) {
                playOnlineSongWithAd(context, songs.first(), songs)
            }
            return@launch
        }

        var addedCount = 0
        var skippedCount = 0
        var insertOffset = 0
        for (chunk in songs.chunked(5)) {
            val resolved = coroutineScope {
                chunk.map { s ->
                    async {
                        resolveOnlineSongToAppSong(
                            context = context,
                            jioSong = s,
                            onlineAlbumFallback = if (playNext) "Play Next" else s.albumName.orEmpty(),
                        )
                    }
                }.awaitAll()
            }
            val validSongs = resolved.filterNotNull()
            skippedCount += resolved.size - validSongs.size
            if (validSongs.isEmpty()) continue

            withContext(Dispatchers.Main) {
                val controller = mediaController ?: return@withContext
                val currentList = _currentQueueList.value.toMutableList()
                val preventDuplicates = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.isPreventDuplicates(context)
                val itemsToAdd = if (preventDuplicates) {
                    val plan = com.musicplayer.lytrix.data.preferences.QueueDeduplicationHelper.plan(
                        existing = currentList,
                        currentIndex = controller.currentMediaItemIndex,
                        incoming = validSongs,
                    )
                    for (rmIdx in plan.indicesToRemove.asReversed()) {
                        currentList.removeAt(rmIdx)
                        if (rmIdx < controller.mediaItemCount) controller.removeMediaItem(rmIdx)
                    }
                    if (plan.filteredAdditions.isNotEmpty()) {
                        val mediaItems = plan.filteredAdditions.map { buildSongMediaItem(it) }
                        if (playNext) {
                            val insertAt = (plan.adjustedCurrentIndex + 1 + insertOffset).coerceIn(0, currentList.size)
                            currentList.addAll(insertAt, plan.filteredAdditions)
                            controller.addMediaItems(insertAt, mediaItems)
                            insertOffset += plan.filteredAdditions.size
                        } else {
                            currentList.addAll(plan.filteredAdditions)
                            controller.addMediaItems(mediaItems)
                        }
                    }
                    plan.filteredAdditions
                } else {
                    val mediaItems = validSongs.map { buildSongMediaItem(it) }
                    if (playNext) {
                        val insertAt = (controller.currentMediaItemIndex + 1 + insertOffset).coerceIn(0, currentList.size)
                        currentList.addAll(insertAt, validSongs)
                        controller.addMediaItems(insertAt, mediaItems)
                        insertOffset += validSongs.size
                    } else {
                        currentList.addAll(validSongs)
                        controller.addMediaItems(mediaItems)
                    }
                    validSongs
                }
                _currentQueueList.value = currentList
                addedCount += itemsToAdd.size
            }
        }

        withContext(Dispatchers.Main) {
            val msg = when {
                addedCount == 0 -> "No playable tracks found on YouTube Music"
                skippedCount > 0 && playNext -> "Playing $addedCount tracks next ($skippedCount skipped)"
                skippedCount > 0 -> "Added $addedCount tracks to queue ($skippedCount skipped)"
                playNext -> "Playing $addedCount tracks next"
                else -> "Added $addedCount tracks to queue"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
}

fun PlayerViewModel.resetPlayNextQueue(context: Context) {
    viewModelScope.launch(Dispatchers.Main) {
        val currentList = _currentQueueList.value.toMutableList()
        val playingId = _currentSong.value?.id
        val controller = mediaController ?: return@launch
        var removedCount = 0
        // পেছনের দিক থেকে স্ক্যান করে রিমুভ করছি যাতে ইনডেক্স ব্রেক না হয়
        for (i in currentList.indices.reversed()) {
            // "Play Next" দিয়ে অ্যাড করা গানগুলোকে আমরা album = "Play Next" দিয়ে ট্যাগ করেছিলাম
            if (currentList[i].album == "Play Next" && currentList[i].id != playingId) {
                controller.removeMediaItem(i)
                currentList.removeAt(i)
                removedCount++
            }
        }

        if (removedCount > 0) {
            _currentQueueList.value = currentList
            Toast.makeText(context, "$removedCount extra songs removed!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "No Play Next songs to remove", Toast.LENGTH_SHORT).show()
        }
    }
}

fun PlayerViewModel.clearQueueExceptCurrent(context: Context) {
    viewModelScope.launch(Dispatchers.Main) {
        val currentList = _currentQueueList.value.toMutableList()
        val playingId = _currentSong.value?.id ?: return@launch
        val controller = mediaController ?: return@launch
        val playingIndex = currentList.indexOfFirst { it.id == playingId }
        if (playingIndex != -1) {
            // বর্তমান গানের পরের সব ডিলিট
            for (i in currentList.size - 1 downTo playingIndex + 1) { controller.removeMediaItem(i) }
            // বর্তমান গানের আগের সব ডিলিট
            for (i in playingIndex - 1 downTo 0) { controller.removeMediaItem(i) }
            _currentQueueList.value = listOf(currentList[playingIndex])
            Toast.makeText(context, "Queue Cleared!", Toast.LENGTH_SHORT).show()
        }
    }
}
