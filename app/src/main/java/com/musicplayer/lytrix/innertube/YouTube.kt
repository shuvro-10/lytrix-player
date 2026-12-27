/*
 * Lytrix Player (2026)
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.innertube

import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import com.musicplayer.lytrix.innertube.models.AccountChannel
import com.musicplayer.lytrix.innertube.models.AccountInfo
import com.musicplayer.lytrix.innertube.models.AlbumItem
import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.BrowseEndpoint
import com.musicplayer.lytrix.innertube.models.GridRenderer
import com.musicplayer.lytrix.innertube.models.MediaInfo
import com.musicplayer.lytrix.innertube.models.MusicCarouselShelfRenderer
import com.musicplayer.lytrix.innertube.models.MusicPlaylistShelfRenderer
import com.musicplayer.lytrix.innertube.models.MusicResponsiveListItemRenderer
import com.musicplayer.lytrix.innertube.models.MusicShelfRenderer
import com.musicplayer.lytrix.innertube.models.MusicTwoRowItemRenderer
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.SearchSuggestions
import com.musicplayer.lytrix.innertube.models.SectionListRenderer
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.WatchEndpoint
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.musicplayer.lytrix.innertube.models.YTItem
import com.musicplayer.lytrix.innertube.models.YouTubeClient
import com.musicplayer.lytrix.innertube.models.YouTubeClient.Companion.WEB
import com.musicplayer.lytrix.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.musicplayer.lytrix.innertube.models.YouTubeLocale
import com.musicplayer.lytrix.innertube.models.distinctByPlaylistEntry
import com.musicplayer.lytrix.innertube.models.getContinuation
import com.musicplayer.lytrix.innertube.models.getItems
import com.musicplayer.lytrix.innertube.models.oddElements
import com.musicplayer.lytrix.innertube.models.response.AccountMenuResponse
import com.musicplayer.lytrix.innertube.models.response.AddItemYouTubePlaylistResponse
import com.musicplayer.lytrix.innertube.models.response.BrowseResponse
import com.musicplayer.lytrix.innertube.models.response.CreatePlaylistResponse
import com.musicplayer.lytrix.innertube.models.response.EditPlaylistResponse
import com.musicplayer.lytrix.innertube.models.response.GetQueueResponse
import com.musicplayer.lytrix.innertube.models.response.GetSearchSuggestionsResponse
import com.musicplayer.lytrix.innertube.models.response.GetTranscriptResponse
import com.musicplayer.lytrix.innertube.models.response.ImageUploadResponse
import com.musicplayer.lytrix.innertube.models.response.NextResponse
import com.musicplayer.lytrix.innertube.models.response.PlayerResponse
import com.musicplayer.lytrix.innertube.models.response.SearchResponse
import com.musicplayer.lytrix.innertube.pages.AlbumPage
import com.musicplayer.lytrix.innertube.pages.ArtistItemsContinuationPage
import com.musicplayer.lytrix.innertube.pages.ArtistItemsPage
import com.musicplayer.lytrix.innertube.pages.ArtistItemsPageLayout
import com.musicplayer.lytrix.innertube.pages.ArtistPage
import com.musicplayer.lytrix.innertube.pages.BrowseResult
import com.musicplayer.lytrix.innertube.pages.ChartsPage
import com.musicplayer.lytrix.innertube.pages.ExplorePage
import com.musicplayer.lytrix.innertube.pages.HistoryPage
import com.musicplayer.lytrix.innertube.pages.HomePage
import com.musicplayer.lytrix.innertube.pages.LibraryContinuationPage
import com.musicplayer.lytrix.innertube.pages.LibraryPage
import com.musicplayer.lytrix.innertube.pages.MoodAndGenres
import com.musicplayer.lytrix.innertube.pages.NewReleaseAlbumPage
import com.musicplayer.lytrix.innertube.pages.NextPage
import com.musicplayer.lytrix.innertube.pages.NextResult
import com.musicplayer.lytrix.innertube.pages.PlaylistContinuationPage
import com.musicplayer.lytrix.innertube.pages.PlaylistPage
import com.musicplayer.lytrix.innertube.pages.RelatedPage
import com.musicplayer.lytrix.innertube.pages.SearchPage
import com.musicplayer.lytrix.innertube.pages.SearchResult
import com.musicplayer.lytrix.innertube.pages.SearchSuggestionPage
import com.musicplayer.lytrix.innertube.pages.SearchSummary
import com.musicplayer.lytrix.innertube.pages.SearchSummaryPage
import com.musicplayer.lytrix.innertube.proxy.RotatingProxyClient
import com.musicplayer.lytrix.innertube.utils.completed
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.Proxy
import kotlin.random.Random

/**
 * Parse useful data with [InnerTube] sending requests.
 * Modified from [ViMusic](https://github.com/vfsfitvnm/ViMusic)
 */
object YouTube {
    private const val BROWSE_ID_EXPLORE = "FEmusic_explore"
    private const val BROWSE_ID_NEW_RELEASE_ALBUMS = "FEmusic_new_releases_albums"
    private const val BROWSE_ID_MOODS_AND_GENRES = "FEmusic_moods_and_genres"
    private const val PLAYLIST_EDIT_STATUS_SUCCEEDED = "STATUS_SUCCEEDED"
    private const val PLAYLIST_EDIT_THROTTLE_MS = 500L
    private val playlistCoverResponseJson = Json { ignoreUnknownKeys = true }
    private val playlistEditMutex = Mutex()
    private var lastPlaylistEditAtMs = 0L

    private val innerTube = InnerTube()
    private val accountSwitcherClient =
        WEB.copy(
            loginSupported = true,
            supportsCookieAuthentication = true,
        )
    private val mutableAuthState = MutableStateFlow(PlaybackAuthState.EMPTY)

    val authStateFlow: StateFlow<PlaybackAuthState> = mutableAuthState.asStateFlow()

    private val _historySyncEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val historySyncEvent: SharedFlow<Unit> = _historySyncEvent.asSharedFlow()

    fun notifyHistorySynced() {
        _historySyncEvent.tryEmit(Unit)
    }

    var authState: PlaybackAuthState
        get() = mutableAuthState.value
        set(value) {
            val normalized = value.normalized()
            mutableAuthState.value = normalized
            innerTube.applyAuthState(normalized)
        }

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) {
            innerTube.locale = value
        }
    var visitorData: String?
        get() = authState.visitorData
        set(value) {
            authState = authState.copy(visitorData = value)
        }
    var dataSyncId: String?
        get() = authState.dataSyncId
        set(value) {
            authState = authState.copy(dataSyncId = value)
        }
    var cookie: String?
        get() = authState.cookie
        set(value) {
            authState = authState.copy(cookie = value)
        }
    var poToken: String?
        get() = authState.poToken
        set(value) {
            authState = authState.copy(poToken = value)
        }
    var webClientPoTokenEnabled: Boolean
        get() = authState.webClientPoTokenEnabled
        set(value) {
            authState = authState.copy(webClientPoTokenEnabled = value)
        }
    var poTokenGvs: String?
        get() = authState.poTokenGvs ?: authState.poTokenGvsSession
        set(value) {
            authState =
                authState.copy(
                    poTokenGvs = null,
                    poTokenGvsSession = value,
                    poTokenGvsVideoId = null,
                )
        }
    var poTokenPlayer: String?
        get() = authState.poTokenPlayer
        set(value) {
            authState = authState.copy(poTokenPlayer = value)
        }
    var proxy: Proxy?
        get() = innerTube.proxy
        set(value) {
            innerTube.proxy = value
        }
    var proxyUsername: String?
        get() = innerTube.proxyUsername
        set(value) {
            innerTube.proxyUsername = value
        }
    var proxyPassword: String?
        get() = innerTube.proxyPassword
        set(value) {
            innerTube.proxyPassword = value
        }
    var dns: Dns
        get() = innerTube.dns
        set(value) {
            innerTube.dns = value
        }
    var streamBypassProxy: Boolean = false
    val streamProxy: Proxy?
        get() = if (streamBypassProxy) null else proxy
    val streamOkHttpProxy: Proxy
        get() = streamProxy ?: Proxy.NO_PROXY
    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) {
            innerTube.useLoginForBrowse = value
        }

    val rotatingProxyClient = RotatingProxyClient()
    private val _ipRotationActiveCount = MutableStateFlow(0)
    val ipRotationActiveCount: StateFlow<Int> = _ipRotationActiveCount.asStateFlow()

    suspend fun enableIpRotation() {
        withContext(Dispatchers.IO) {
            rotatingProxyClient.fetchAndLoad()
            innerTube.proxySelector = rotatingProxyClient.selector()
            _ipRotationActiveCount.value = rotatingProxyClient.activeCount()
        }
    }

    suspend fun refreshIpRotation() {
        withContext(Dispatchers.IO) {
            if (rotatingProxyClient.activeCount() <= 1) {
                rotatingProxyClient.fetchAndLoad()
            } else {
                rotatingProxyClient.rotate()
            }
            innerTube.proxySelector = rotatingProxyClient.selector()
            _ipRotationActiveCount.value = rotatingProxyClient.activeCount()
        }
    }

    fun disableIpRotation() {
        innerTube.proxySelector = null
        _ipRotationActiveCount.value = 0
    }

    fun applyNetworkConfig(
        builder: OkHttpClient.Builder,
        respectStreamBypass: Boolean = false,
    ): OkHttpClient.Builder =
        builder
            .dns { hostname -> dns.lookup(hostname) }
            .proxySelector(
                object : java.net.ProxySelector() {
                    override fun select(uri: java.net.URI?): List<Proxy> {
                        if (respectStreamBypass && streamBypassProxy) return listOf(Proxy.NO_PROXY)
                        val rotating = innerTube.proxySelector
                        if (rotating != null && uri != null) return rotating.select(uri)
                        return listOf(proxy ?: Proxy.NO_PROXY)
                    }

                    override fun connectFailed(
                        uri: java.net.URI?,
                        sa: java.net.SocketAddress?,
                        ioe: java.io.IOException?,
                    ) {
                        if (!respectStreamBypass || !streamBypassProxy) {
                            innerTube.proxySelector?.connectFailed(uri, sa, ioe)
                        }
                    }
                },
            ).proxyAuthenticator { _, response ->
                val user = proxyUsername?.takeIf { it.isNotBlank() }
                val pass = proxyPassword?.takeIf { it.isNotBlank() }
                if (user != null && pass != null) {
                    val credential = okhttp3.Credentials.basic(user, pass)
                    response.request.newBuilder().header("Proxy-Authorization", credential).build()
                } else {
                    null
                }
            }

    fun currentPlaybackAuthState(): PlaybackAuthState = authState

    fun createDnsOverHttps(url: String): Dns {
        val bootstrapClient = OkHttpClient.Builder().build()
        return DnsOverHttps
            .Builder()
            .client(bootstrapClient)
            .url(url.toHttpUrl())
            .build()
    }

    private fun resolvePlayerPoToken(
        client: YouTubeClient,
        explicitPoToken: String?,
        videoId: String,
        authState: PlaybackAuthState,
    ): String? =
        authState.resolvePlayerPoToken(
            client = client,
            explicitPoToken = explicitPoToken,
            videoId = videoId,
        )

    fun hasLoginCookie(): Boolean = authState.hasLoginCookie

    fun hasPlaybackLoginContext(): Boolean = authState.hasPlaybackLoginContext

    internal fun resolveGvsPoToken(
        videoId: String? = null,
        authState: PlaybackAuthState = currentPlaybackAuthState(),
    ): String? = authState.resolveGvsPoToken(videoId = videoId)

    internal fun appendGvsPoToken(
        url: String,
        client: YouTubeClient? = null,
        videoId: String? = null,
        authState: PlaybackAuthState = currentPlaybackAuthState(),
    ): String {
        val token = authState.resolveGvsPoToken(client = client, videoId = videoId) ?: return url
        if (url.contains("pot=")) return url

        val separator = if (url.contains("?")) "&" else "?"
        return "$url${separator}pot=$token"
    }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> =
        runCatching {
            val response = innerTube.getSearchSuggestions(WEB_REMIX, query).body<GetSearchSuggestionsResponse>()
            SearchSuggestions(
                queries =
                    response.contents
                        ?.getOrNull(0)
                        ?.searchSuggestionsSectionRenderer
                        ?.contents
                        ?.mapNotNull { content ->
                            content.searchSuggestionRenderer
                                ?.suggestion
                                ?.runs
                                ?.joinToString(separator = "") { it.text }
                        }.orEmpty(),
                recommendedItems =
                    response.contents
                        ?.getOrNull(1)
                        ?.searchSuggestionsSectionRenderer
                        ?.contents
                        ?.mapNotNull {
                            it.musicResponsiveListItemRenderer?.let { renderer ->
                                SearchSuggestionPage.fromMusicResponsiveListItemRenderer(renderer)
                            }
                        }.orEmpty(),
            )
        }

    suspend fun searchSummary(query: String, useAccountContext: Boolean = false): Result<SearchSummaryPage> =
        runCatching {
            val response = innerTube.search(WEB_REMIX, query, useAccountContext = useAccountContext).body<SearchResponse>()
            val contents =
                response.contents
                    ?.tabbedSearchResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    .orEmpty()
            val allItems = mutableListOf<Pair<YTItem, String?>>()
            val shelfSummaries = mutableListOf<SearchSummary>()

            contents.forEach { content ->
                content.musicCardShelfRenderer?.let { renderer ->
                    val cardItem = SearchSummaryPage.fromMusicCardShelfRenderer(renderer)
                    if (cardItem != null) {
                        allItems.add(cardItem to "Top result")
                    }
                    renderer.contents
                        ?.mapNotNull { it.musicResponsiveListItemRenderer }
                        ?.forEach { relatedRenderer ->
                            val ytItem = SearchSummaryPage.fromMusicResponsiveListItemRenderer(relatedRenderer) ?: return@forEach
                            if (ytItem is SongItem && ytItem.artists.isEmpty() && cardItem is ArtistItem) {
                                allItems.add(
                                    ytItem.copy(
                                        artists = listOf(Artist(name = cardItem.title, id = cardItem.id)),
                                    ) to "Top result related",
                                )
                            } else {
                                allItems.add(ytItem to "Top result related")
                            }
                        }
                    return@forEach
                }

                content.itemSectionRenderer?.contents?.let { sectionContents ->
                    sectionContents.forEach { sectionContent ->
                        sectionContent.musicShelfRenderer?.toSearchSummary()?.let { summary ->
                            if (!summary.title.equals("Profiles", ignoreCase = true)) {
                                shelfSummaries.add(summary)
                            }
                            return@forEach
                        }
                        sectionContent.musicResponsiveListItemRenderer?.let { renderer ->
                            val typeLabel =
                                renderer.flexColumns
                                    .getOrNull(1)
                                    ?.musicResponsiveListItemFlexColumnRenderer
                                    ?.text
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text
                                    ?.trim()
                            val ytItem = SearchSummaryPage.fromMusicResponsiveListItemRenderer(renderer) ?: return@forEach
                            if (!typeLabel.equals("Profile", ignoreCase = true)) {
                                allItems.add(ytItem to typeLabel)
                            }
                        }
                    }
                    return@forEach
                }

                content.musicShelfRenderer?.toSearchSummary()?.let { summary ->
                    if (!summary.title.equals("Profiles", ignoreCase = true)) {
                        shelfSummaries.add(summary)
                    }
                }
            }

            SearchSummaryPage(
                summaries = SearchSummaryPage.buildOrderedSummaries(allItems, shelfSummaries),
            )
        }

    suspend fun search(
        query: String,
        filter: SearchFilter? = null,
        useAccountContext: Boolean = false,
    ): Result<SearchResult> =
        runCatching {
            val response =
                innerTube
                    .search(
                        client = WEB_REMIX,
                        query = query,
                        params = filter?.value,
                        useAccountContext = useAccountContext,
                    ).body<SearchResponse>()
            val contents =
                response.contents
                    ?.tabbedSearchResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    .orEmpty()
            val shelves =
                contents.flatMap { content ->
                    buildList {
                        content.musicShelfRenderer?.let { add(it) }
                        content.itemSectionRenderer
                            ?.contents
                            ?.mapNotNull { it.musicShelfRenderer }
                            ?.let { addAll(it) }
                    }
                }
            val inlineItems =
                contents.flatMap { content ->
                    content.itemSectionRenderer
                        ?.contents
                        ?.mapNotNull { it.musicResponsiveListItemRenderer }
                        .orEmpty()
                }
            SearchResult(
                items =
                    shelves
                        .flatMap { it.contents?.getItems().orEmpty() }
                        .plus(inlineItems)
                        .mapNotNull { SearchPage.toYTItem(it) }
                        .distinctBy { it.id },
                continuation =
                    shelves
                        .asSequence()
                        .mapNotNull { it.continuations?.getContinuation() ?: it.contents?.getContinuation() }
                        .firstOrNull(),
            )
        }

    suspend fun searchContinuation(
        continuation: String,
        useAccountContext: Boolean = false,
    ): Result<SearchResult> =
        runCatching {
            val response =
                innerTube
                    .search(
                        client = WEB_REMIX,
                        continuation = continuation,
                        useAccountContext = useAccountContext,
                    ).body<SearchResponse>()
            val continuationPage = response.continuationContents?.musicShelfContinuation
            val items =
                continuationPage
                    ?.contents
                    ?.mapNotNull {
                        it.musicResponsiveListItemRenderer?.let { renderer -> SearchPage.toYTItem(renderer) }
                    }
                    ?: emptyList()
            SearchResult(
                items = items,
                continuation =
                    if (items.isEmpty()) {
                        null
                    } else {
                        continuationPage?.continuations?.getContinuation()
                            ?: continuationPage
                                ?.contents
                                ?.firstOrNull { it.continuationItemRenderer != null }
                                ?.continuationItemRenderer
                                ?.continuationEndpoint
                                ?.continuationCommand
                                ?.token
                    },
            )
        }

    private fun MusicShelfRenderer.toSearchSummary(): SearchSummary? {
        val items =
            contents
                ?.getItems()
                ?.mapNotNull { SearchSummaryPage.fromMusicResponsiveListItemRenderer(it) }
                ?.distinctBy { it.id }
                .orEmpty()
        if (items.isEmpty()) return null

        val title =
            title
                ?.runs
                ?.joinToString(separator = "") { it.text }
                ?.takeIf { it.isNotBlank() }
                ?: "Other"

        return SearchSummary(title = title, items = items)
    }

    suspend fun album(
        browseId: String,
        withSongs: Boolean = true,
    ): Result<AlbumPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId).body<BrowseResponse>()
            val playlistId =
                AlbumPage.getPlaylistId(response)
                    ?: throw IllegalStateException("Missing album playlist id for $browseId")
            val albumTitle =
                AlbumPage.getTitle(response)
                    ?: throw IllegalStateException("Missing album title for $browseId")
            val albumArtists = AlbumPage.getArtists(response).takeIf { it.isNotEmpty() }
            val albumYear = AlbumPage.getYear(response)
            val albumThumbnail =
                AlbumPage.getThumbnailInfo(response)
                    ?: throw IllegalStateException("Missing album thumbnail url for $browseId")
            val albumItem =
                AlbumItem(
                    browseId = browseId,
                    playlistId = playlistId,
                    title = albumTitle,
                    artists = albumArtists,
                    year = albumYear,
                    thumbnail = albumThumbnail.normalizedUrl,
                    thumbnailWidth = albumThumbnail.width,
                    thumbnailHeight = albumThumbnail.height,
                    explicit = false, // TODO: Extract explicit badge for albums from YouTube response
                )
            val inlineSongs = if (withSongs) AlbumPage.getSongs(response, albumItem) else emptyList()
            val songs =
                if (withSongs) {
                    val fetchedSongs =
                        runCatching {
                            albumSongs(playlistId, albumItem).getOrThrow()
                        }.getOrElse { error ->
                            if (inlineSongs.isNotEmpty()) {
                                inlineSongs
                            } else {
                                throw error
                            }
                        }

                    if (fetchedSongs.isEmpty() && inlineSongs.isNotEmpty()) {
                        inlineSongs
                    } else {
                        fetchedSongs
                    }
                } else {
                    emptyList()
                }

            val albumDescription = AlbumPage.getDescription(response)
            AlbumPage(
                album = albumItem,
                songs = songs,
                otherVersions =
                    response.contents
                        ?.twoColumnBrowseResultsRenderer
                        ?.secondaryContents
                        ?.sectionListRenderer
                        ?.contents
                        ?.mapNotNull { it.musicCarouselShelfRenderer }
                        ?.flatMap { it.contents }
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                        ?.distinctBy { it.id }
                        .orEmpty(),
                description = albumDescription,
            )
        }

    suspend fun albumSongs(
        playlistId: String,
        album: AlbumItem? = null,
    ): Result<List<SongItem>> =
        runCatching {
            var response = innerTube.browse(WEB_REMIX, "VL$playlistId").body<BrowseResponse>()
            val songs = linkedMapOf<String, SongItem>()

            fun appendSongs(
                candidates: List<MusicResponsiveListItemRenderer>,
                parsedSongs: List<SongItem>,
                source: String,
            ): Boolean {
                if (candidates.isNotEmpty() && parsedSongs.isEmpty()) {
                    throw IllegalStateException("Unable to parse album songs from $source for playlist $playlistId")
                }

                val previousSize = songs.size
                parsedSongs.forEach { songs.putIfAbsent(it.id, it) }
                return songs.size > previousSize
            }

            appendSongs(
                candidates = AlbumPage.getSongRenderers(response),
                parsedSongs = AlbumPage.getSongs(response, album),
                source = "initial response",
            )

            var continuation = AlbumPage.getSongContinuation(response)
            val seenContinuations = mutableSetOf<String>()
            var requestCount = 0
            val maxRequests = 50 // Prevent excessive API calls

            var consecutiveEmptyResponses = 0
            while (continuation != null && requestCount < maxRequests) {
                if (continuation in seenContinuations) {
                    break
                }
                seenContinuations.add(continuation)
                requestCount++

                response =
                    innerTube
                        .browse(
                            client = WEB_REMIX,
                            continuation = continuation,
                        ).body<BrowseResponse>()

                val newSongCandidates = AlbumPage.getContinuationSongRenderers(response)
                val newSongs = AlbumPage.getContinuationSongs(response, album)
                val hasNewSongs =
                    if (newSongCandidates.isNotEmpty() || newSongs.isNotEmpty()) {
                        appendSongs(
                            candidates = newSongCandidates,
                            parsedSongs = newSongs,
                            source = "continuation response",
                        )
                    } else {
                        false
                    }

                if (!hasNewSongs) {
                    consecutiveEmptyResponses++
                    if (consecutiveEmptyResponses >= 2) break
                } else {
                    consecutiveEmptyResponses = 0
                }

                continuation = AlbumPage.getNextSongContinuation(response)
            }
            songs.values.toList()
        }

    suspend fun artist(browseId: String): Result<ArtistPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId).body<BrowseResponse>()
            val immersiveHeader = response.header?.musicImmersiveHeaderRenderer
            val subscribeButtonRenderer = immersiveHeader?.subscriptionButton?.subscribeButtonRenderer
            val artistThumbnail =
                immersiveHeader?.thumbnail?.musicThumbnailRenderer?.getBestThumbnail()
                    ?: response.header
                        ?.musicVisualHeaderRenderer
                        ?.foregroundThumbnail
                        ?.musicThumbnailRenderer
                        ?.getBestThumbnail()
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.getBestThumbnail()

            ArtistPage(
                artist =
                    ArtistItem(
                        id = browseId,
                        title =
                            immersiveHeader
                                ?.title
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?: response.header
                                    ?.musicVisualHeaderRenderer
                                    ?.title
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text
                                ?: response.header
                                    ?.musicHeaderRenderer
                                    ?.title
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text
                                ?: response.header
                                    ?.musicDetailHeaderRenderer
                                    ?.title
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text
                                ?: throw IllegalStateException("Missing artist title for $browseId"),
                        thumbnail = artistThumbnail?.normalizedUrl,
                        thumbnailWidth = artistThumbnail?.width,
                        thumbnailHeight = artistThumbnail?.height,
                        channelId = subscribeButtonRenderer?.channelId,
                        playEndpoint =
                            response.contents
                                ?.singleColumnBrowseResultsRenderer
                                ?.tabs
                                ?.firstOrNull()
                                ?.tabRenderer
                                ?.content
                                ?.sectionListRenderer
                                ?.contents
                                ?.firstOrNull()
                                ?.musicShelfRenderer
                                ?.contents
                                ?.firstOrNull()
                                ?.musicResponsiveListItemRenderer
                                ?.overlay
                                ?.musicItemThumbnailOverlayRenderer
                                ?.content
                                ?.musicPlayButtonRenderer
                                ?.playNavigationEndpoint
                                ?.watchEndpoint,
                        shuffleEndpoint =
                            immersiveHeader
                                ?.playButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.watchEndpoint
                                ?: response.contents
                                    ?.singleColumnBrowseResultsRenderer
                                    ?.tabs
                                    ?.firstOrNull()
                                    ?.tabRenderer
                                    ?.content
                                    ?.sectionListRenderer
                                    ?.contents
                                    ?.firstOrNull()
                                    ?.musicShelfRenderer
                                    ?.contents
                                    ?.firstOrNull()
                                    ?.musicResponsiveListItemRenderer
                                    ?.navigationEndpoint
                                    ?.watchPlaylistEndpoint,
                        radioEndpoint =
                            immersiveHeader
                                ?.startRadioButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.watchEndpoint,
                        subscriberCountText =
                            subscribeButtonRenderer
                                ?.subscriberCountText
                                ?.runs
                                ?.joinToString("") { it.text }?.trim()
                                ?: subscribeButtonRenderer
                                    ?.subscriberCountWithSubscribeText
                                    ?.runs
                                    ?.joinToString("") { it.text }?.trim(),
                        monthlyListenerCountText =
                            immersiveHeader
                                ?.monthlyListenerCount
                                ?.runs
                                ?.joinToString("") { it.text }?.trim(),
                    ),
                sections = run {
                    val sectionContents = mutableListOf<SectionListRenderer.Content>()
                    val singleTabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
                    val twoTabs = response.contents?.twoColumnBrowseResultsRenderer?.tabs

                    val targetSingleTab = singleTabs?.firstOrNull { it?.tabRenderer?.content?.sectionListRenderer?.contents?.isNotEmpty() == true }
                        ?: singleTabs?.firstOrNull()
                    targetSingleTab?.tabRenderer?.content?.sectionListRenderer?.contents?.let(sectionContents::addAll)

                    if (sectionContents.isEmpty()) {
                        val targetTwoTab = twoTabs?.firstOrNull { it?.tabRenderer?.content?.sectionListRenderer?.contents?.isNotEmpty() == true }
                            ?: twoTabs?.firstOrNull()
                        targetTwoTab?.tabRenderer?.content?.sectionListRenderer?.contents?.let(sectionContents::addAll)
                    }

                    if (sectionContents.isEmpty()) {
                        singleTabs?.forEach { tab ->
                            tab?.tabRenderer?.content?.sectionListRenderer?.contents?.let(sectionContents::addAll)
                        }
                        twoTabs?.forEach { tab ->
                            tab?.tabRenderer?.content?.sectionListRenderer?.contents?.let(sectionContents::addAll)
                        }
                    }

                    sectionContents.mapNotNull(ArtistPage::fromSectionListRendererContent)
                },
                description =
                    immersiveHeader
                        ?.description
                        ?.runs
                        ?.joinToString(separator = "") { run -> run.text }
                        ?.takeIf { description -> description.isNotBlank() },
            )
        }

    suspend fun artistItems(endpoint: BrowseEndpoint): Result<ArtistItemsPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>()
            val sectionContents = response.artistItemsSectionContents()
            val gridRenderer = sectionContents.firstNotNullOfOrNull { it.findGridRenderer() }
            if (gridRenderer != null) {
                ArtistItemsPage(
                    title =
                        gridRenderer.header
                            ?.gridHeaderRenderer
                            ?.title
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            .orEmpty(),
                    items =
                        gridRenderer.items.mapNotNull {
                            it.musicTwoRowItemRenderer?.let { renderer ->
                                ArtistItemsPage.fromMusicTwoRowItemRenderer(renderer)
                            }
                        },
                    continuation = gridRenderer.continuations?.getContinuation(),
                    layout = ArtistItemsPageLayout.GRID,
                )
            } else {
                val musicPlaylistShelfRenderer = sectionContents.firstNotNullOfOrNull { it.findMusicPlaylistShelfRenderer() }
                val musicShelfRenderer = sectionContents.firstNotNullOfOrNull { it.findMusicShelfRenderer() }
                val shelfContents = musicPlaylistShelfRenderer?.contents ?: musicShelfRenderer?.contents.orEmpty()
                ArtistItemsPage(
                    title =
                        response.header
                            ?.musicHeaderRenderer
                            ?.title
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            ?: musicShelfRenderer
                                ?.title
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                            ?: "",
                    items =
                        shelfContents.getItems().mapNotNull {
                            ArtistItemsPage.fromMusicResponsiveListItemRenderer(it)
                        },
                    continuation =
                        shelfContents.getContinuation()
                            ?: musicPlaylistShelfRenderer?.continuations?.getContinuation()
                            ?: musicShelfRenderer?.continuations?.getContinuation(),
                    layout = ArtistItemsPageLayout.LIST,
                )
            }
        }

    private fun BrowseResponse.artistItemsSectionContents(): List<SectionListRenderer.Content> =
        contents
            ?.singleColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
            .orEmpty()

    private fun SectionListRenderer.Content.findGridRenderer(): GridRenderer? =
        gridRenderer ?: itemSectionRenderer?.contents?.firstNotNullOfOrNull { it.gridRenderer }

    private fun SectionListRenderer.Content.findMusicPlaylistShelfRenderer(): MusicPlaylistShelfRenderer? = musicPlaylistShelfRenderer

    private fun SectionListRenderer.Content.findMusicShelfRenderer(): MusicShelfRenderer? =
        musicShelfRenderer ?: itemSectionRenderer?.contents?.firstNotNullOfOrNull { it.musicShelfRenderer }

    suspend fun artistItemsContinuation(continuation: String): Result<ArtistItemsContinuationPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, continuation = continuation).body<BrowseResponse>()

            when {
                response.continuationContents?.gridContinuation != null -> {
                    val gridContinuation = response.continuationContents.gridContinuation
                    val items =
                        gridContinuation.items.mapNotNull {
                            it.musicTwoRowItemRenderer?.let { renderer ->
                                ArtistItemsPage.fromMusicTwoRowItemRenderer(renderer)
                            }
                        }
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else gridContinuation.continuations?.getContinuation(),
                    )
                }

                response.continuationContents?.musicPlaylistShelfContinuation != null -> {
                    val musicPlaylistShelfContinuation = response.continuationContents.musicPlaylistShelfContinuation
                    val items =
                        musicPlaylistShelfContinuation.contents.getItems().mapNotNull {
                            ArtistItemsPage.fromMusicResponsiveListItemRenderer(it)
                        }
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else musicPlaylistShelfContinuation.continuations?.getContinuation(),
                    )
                }

                else -> {
                    val continuationItems =
                        response.onResponseReceivedActions
                            ?.firstOrNull()
                            ?.appendContinuationItemsAction
                            ?.continuationItems
                    val items =
                        continuationItems?.getItems()?.mapNotNull {
                            ArtistItemsPage.fromMusicResponsiveListItemRenderer(it)
                        } ?: emptyList()
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else continuationItems?.getContinuation(),
                    )
                }
            }
        }

    suspend fun podcast(podcastId: String): Result<com.musicplayer.lytrix.innertube.pages.PodcastPage> =
        podcastInternal(podcastId, depth = 0)

    private suspend fun podcastInternal(
        podcastId: String,
        depth: Int,
    ): Result<com.musicplayer.lytrix.innertube.pages.PodcastPage> =
        runCatching {
            val cleanMpsp = podcastId.removePrefix("MPSP")
            val candidateIds = if (podcastId.startsWith("UC")) {
                listOf(podcastId)
            } else {
                linkedSetOf(
                    podcastId,
                    if (podcastId.startsWith("MPSP")) "VL$cleanMpsp" else podcastId,
                    cleanMpsp,
                    if (podcastId.startsWith("VL")) podcastId.removePrefix("VL") else "VL$podcastId",
                ).filter { it.isNotBlank() }
            }
            val authModes = if (innerTube.cookie.isNullOrBlank()) listOf(false) else listOf(false, true)

            var bestPage: com.musicplayer.lytrix.innertube.pages.PodcastPage? = null
            var lastError: Throwable? = null

            for (forceAnonymous in authModes) {
                for (targetBrowseId in candidateIds) {
                    try {
                        val response =
                            innerTube
                                .browse(
                                    client = WEB_REMIX,
                                    browseId = targetBrowseId,
                                    setLogin = !forceAnonymous,
                                    forceAnonymous = forceAnonymous,
                                ).body<BrowseResponse>()

                        val twoColTabs = response.contents?.twoColumnBrowseResultsRenderer?.tabs.orEmpty().filterNotNull()
                        val singleColTabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs.orEmpty().filterNotNull()
                        val primaryTwoColumnSection = twoColTabs.flatMap { it.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty() }
                        val singleColumnSection = singleColTabs.flatMap { it.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty() }
                        val secondarySection = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents.orEmpty()
                        val generalSection = response.contents?.sectionListRenderer?.contents.orEmpty()
                        val allSections = secondarySection + primaryTwoColumnSection + singleColumnSection + generalSection

                        val responsiveHeader =
                            allSections.firstNotNullOfOrNull { it.musicResponsiveHeaderRenderer }
                                ?: response.header?.musicResponsiveHeaderRenderer
                        val altHeader = response.header?.musicHeaderRenderer
                        val visualHeader = response.header?.musicVisualHeaderRenderer
                        val detailHeader = response.header?.musicDetailHeaderRenderer

                        val podcastTitle = responsiveHeader?.title?.runs?.firstOrNull()?.text
                            ?: altHeader?.title?.runs?.firstOrNull()?.text
                            ?: visualHeader?.title?.runs?.firstOrNull()?.text
                            ?: detailHeader?.title?.runs?.firstOrNull()?.text
                            ?: ""
                        val straplineRun = responsiveHeader?.straplineTextOne?.runs?.firstOrNull()
                            ?: altHeader?.straplineTextOne?.runs?.firstOrNull()
                        val epCountText = responsiveHeader?.secondSubtitle?.runs?.firstOrNull()?.text
                            ?: altHeader?.secondSubtitle?.runs?.firstOrNull()?.text
                            ?: detailHeader?.secondSubtitle?.runs?.firstOrNull()?.text
                        val thumbUrl = responsiveHeader?.thumbnail?.musicThumbnailRenderer?.getBestThumbnail()?.normalizedUrl
                            ?: responsiveHeader?.thumbnail?.getThumbnailUrl()
                            ?: altHeader?.thumbnail?.thumbnails?.lastOrNull()?.normalizedUrl
                            ?: altHeader?.thumbnail?.musicThumbnailRenderer?.thumbnails?.lastOrNull()?.normalizedUrl
                            ?: visualHeader?.thumbnail?.getThumbnailUrl()
                            ?: visualHeader?.foregroundThumbnail?.getThumbnailUrl()
                            ?: detailHeader?.thumbnail?.getThumbnailUrl()
                        val headerPlayEp = responsiveHeader?.buttons
                            ?.firstNotNullOfOrNull { it.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint }

                        val fallbackAuthor = straplineRun?.let {
                            com.musicplayer.lytrix.innertube.models.Artist(
                                name = it.text,
                                id = it.navigationEndpoint?.browseEndpoint?.browseId,
                            )
                        } ?: if (podcastId.startsWith("UC") && podcastTitle.isNotBlank()) {
                            com.musicplayer.lytrix.innertube.models.Artist(name = podcastTitle, id = podcastId)
                        } else null

                        val podcastItem =
                            com.musicplayer.lytrix.innertube.models.PodcastItem(
                                id = podcastId,
                                title = podcastTitle,
                                author = fallbackAuthor,
                                episodeCountText = epCountText,
                                thumbnail = thumbUrl,
                                playEndpoint = headerPlayEp,
                                shuffleEndpoint = null,
                            )

                        val nestedPodcastIds = mutableListOf<String>()
                        val allShelfContents = buildList {
                            for (content in allSections) {
                                addAll(content.musicShelfRenderer?.contents.orEmpty())
                                addAll(content.musicPlaylistShelfRenderer?.contents.orEmpty())
                                content.musicCarouselShelfRenderer?.contents.orEmpty().forEach { carItem ->
                                    carItem.musicMultiRowListItemRenderer?.let { r ->
                                        add(MusicShelfRenderer.Content(musicMultiRowListItemRenderer = r))
                                    }
                                    carItem.musicResponsiveListItemRenderer?.let { r ->
                                        add(MusicShelfRenderer.Content(musicResponsiveListItemRenderer = r))
                                    }
                                    carItem.musicTwoRowItemRenderer?.let { twoRow ->
                                        val nestedBrowse = twoRow.navigationEndpoint.browseEndpoint?.browseId
                                        if (!nestedBrowse.isNullOrBlank() &&
                                            nestedBrowse != podcastId &&
                                            (twoRow.isPodcast || nestedBrowse.startsWith("MPSP") || nestedBrowse.startsWith("VLPL"))
                                        ) {
                                            nestedPodcastIds.add(nestedBrowse)
                                        }
                                    }
                                }
                                content.itemSectionRenderer?.contents.orEmpty().forEach { itemSec ->
                                    addAll(itemSec.musicShelfRenderer?.contents.orEmpty())
                                    itemSec.musicResponsiveListItemRenderer?.let { r ->
                                        add(MusicShelfRenderer.Content(musicResponsiveListItemRenderer = r))
                                    }
                                }
                            }
                        }

                        val multiRowItems = allShelfContents.mapNotNull { it.musicMultiRowListItemRenderer }
                        val responsiveItems = allShelfContents.mapNotNull { it.musicResponsiveListItemRenderer }

                        val episodes = buildList {
                            if (multiRowItems.isNotEmpty()) {
                                addAll(multiRowItems.mapNotNull { renderer ->
                                    com.musicplayer.lytrix.innertube.pages.PodcastPage.fromMusicMultiRowListItemRenderer(renderer, podcastItem)
                                })
                            }
                            if (isEmpty() && responsiveItems.isNotEmpty()) {
                                addAll(responsiveItems.mapNotNull { renderer ->
                                    com.musicplayer.lytrix.innertube.pages.PodcastPage.fromMusicResponsiveListItemRenderer(renderer, podcastItem)
                                })
                            }
                        }

                        if (episodes.isEmpty() && depth == 0 && nestedPodcastIds.isNotEmpty()) {
                            for (nestedId in nestedPodcastIds.distinct()) {
                                val nested = podcastInternal(nestedId, depth = 1).getOrNull()
                                if (nested != null && nested.episodes.isNotEmpty()) {
                                    return@runCatching nested
                                }
                            }
                        }

                        val page = com.musicplayer.lytrix.innertube.pages.PodcastPage(
                            podcast = podcastItem,
                            episodes = episodes,
                            continuation = null,
                        )

                        if (episodes.isNotEmpty()) {
                            return@runCatching page
                        } else if (bestPage == null || (bestPage.podcast.title.isBlank() && page.podcast.title.isNotBlank())) {
                            bestPage = page
                        }
                    } catch (e: Throwable) {
                        lastError = e
                    }
                }
            }

            bestPage ?: throw (lastError ?: IllegalStateException("Podcast not found"))
        }

    suspend fun playlist(playlistId: String): Result<PlaylistPage> =
        runCatching {
            val targetBrowseId = when {
                playlistId.startsWith("VL") -> playlistId
                playlistId.startsWith("MPSP") -> "VL" + playlistId.removePrefix("MPSP")
                else -> "VL$playlistId"
            }
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = targetBrowseId,
                        setLogin = true,
                    ).body<BrowseResponse>()
            val primarySection =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
            val allFirstColumnContents = primarySection?.contents.orEmpty()
            val base =
                allFirstColumnContents.firstOrNull {
                    it.musicResponsiveHeaderRenderer != null || it.musicEditablePlaylistDetailHeaderRenderer != null
                }
            val header =
                base?.musicResponsiveHeaderRenderer
                    ?: base?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
            if (header == null) throw IllegalStateException("PLAYLIST_PRIVATE")

            val title =
                header.title?.runs
                    ?.firstOrNull()
                    ?.text ?: throw IllegalStateException("PLAYLIST_PRIVATE")
            val thumbnail =
                header.thumbnail
                    ?.musicThumbnailRenderer
                    ?.getBestThumbnail()
                    ?: throw IllegalStateException("PLAYLIST_PRIVATE")

            val editable = base?.musicEditablePlaylistDetailHeaderRenderer != null

            val headerMenuItems =
                header.buttons
                    .firstOrNull { it.menuRenderer != null }
                    ?.menuRenderer
                    ?.items
                    .orEmpty()

            val description =
                header.description
                    ?.musicDescriptionShelfRenderer
                    ?.description
                    ?.runs
                    ?.joinToString("") { it.text }
                    ?.takeIf { it.isNotBlank() }
                    ?: base
                        ?.musicEditablePlaylistDetailHeaderRenderer
                        ?.header
                        ?.musicDetailHeaderRenderer
                        ?.description
                        ?.runs
                        ?.joinToString("") { it.text }
                        ?.takeIf { it.isNotBlank() }
                    ?: allFirstColumnContents.firstNotNullOfOrNull {
                        it.musicDescriptionShelfRenderer
                            ?.description
                            ?.runs
                            ?.joinToString("") { run -> run.text }
                            ?.takeIf { text -> text.isNotBlank() }
                    }
            val secondarySection =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.secondaryContents
                    ?.sectionListRenderer
            val secondaryContents = secondarySection?.contents.orEmpty()
            val songContents =
                buildList {
                    secondaryContents.forEach { content ->
                        addAll(content.playlistSongContents())
                    }
                    allFirstColumnContents.forEach { content ->
                        addAll(content.playlistSongContents())
                    }
                }
            val songsContinuation =
                secondaryContents.firstNotNullOfOrNull { content ->
                    content.playlistSongContinuation()
                } ?: allFirstColumnContents.firstNotNullOfOrNull { content ->
                    content.playlistSongContinuation()
                }

            PlaylistPage(
                playlist =
                    PlaylistItem(
                        id = playlistId,
                        title = title,
                        author =
                            header.straplineTextOne?.runs?.firstOrNull()?.let {
                                Artist(
                                    name = it.text,
                                    id = it.navigationEndpoint?.browseEndpoint?.browseId,
                                )
                            },
                        songCountText =
                            header.secondSubtitle
                                ?.runs
                                ?.firstOrNull()
                                ?.text,
                        thumbnail = thumbnail.normalizedUrl,
                        thumbnailWidth = thumbnail.width,
                        thumbnailHeight = thumbnail.height,
                        description = description,
                        playEndpoint =
                            header.buttons
                                .firstOrNull()
                                ?.musicPlayButtonRenderer
                                ?.playNavigationEndpoint
                                ?.anyWatchEndpoint,
                        shuffleEndpoint =
                            headerMenuItems
                                .firstOrNull()
                                ?.menuNavigationItemRenderer
                                ?.navigationEndpoint
                                ?.watchPlaylistEndpoint,
                        radioEndpoint =
                            headerMenuItems
                                .find {
                                    it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                                }?.menuNavigationItemRenderer
                                ?.navigationEndpoint
                                ?.watchPlaylistEndpoint,
                        isEditable = editable,
                    ),
                songs =
                    songContents.getItems().mapNotNull {
                        PlaylistPage.fromMusicResponsiveListItemRenderer(it, playlistId)
                    }.distinctByPlaylistEntry(),
                songsContinuation = songsContinuation,
                continuation =
                    secondarySection?.continuations?.getContinuation()
                        ?: primarySection?.continuations?.getContinuation(),
            )
        }

    suspend fun playlistContinuation(
        continuation: String,
        playlistId: String? = null,
    ): Result<PlaylistContinuationPage> =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        browseId = "",
                        setLogin = true,
                    ).body<BrowseResponse>()

            playlistContinuationPageFromResponse(response, playlistId)
        }

    suspend fun home(
        continuation: String? = null,
        params: String? = null,
    ): Result<HomePage> =
        runCatching {
            if (continuation != null) {
                return@runCatching homeContinuation(continuation).getOrThrow()
            }

            val response = innerTube.browse(WEB_REMIX, browseId = "FEmusic_home", params = params, setLogin = true).body<BrowseResponse>()
            val continuation =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.continuations
                    ?.getContinuation()
            val sectionListRender =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
            val sections =
                sectionListRender
                    ?.contents
                    .orEmpty()
                    .mapNotNull { content ->
                        content.musicCarouselShelfRenderer?.let { HomePage.Section.fromMusicCarouselShelfRenderer(it) }
                            ?: content.musicShelfRenderer?.let { HomePage.Section.fromMusicShelfRenderer(it) }
                    }.toMutableList()
            val chips =
                sectionListRender
                    ?.header
                    ?.chipCloudRenderer
                    ?.chips
                    ?.mapNotNull { HomePage.Chip.fromChipCloudChipRenderer(it) }
            HomePage(chips, sections, continuation)
        }

    private suspend fun homeContinuation(continuation: String): Result<HomePage> =
        runCatching {
            val response =
                innerTube.browse(WEB_REMIX, continuation = continuation, setLogin = true).body<BrowseResponse>()
            val sections =
                response.continuationContents
                    ?.sectionListContinuation
                    ?.contents
                    ?.mapNotNull { content ->
                        content.musicCarouselShelfRenderer?.let { HomePage.Section.fromMusicCarouselShelfRenderer(it) }
                            ?: content.musicShelfRenderer?.let { HomePage.Section.fromMusicShelfRenderer(it) }
                    }.orEmpty()
            val nextContinuation =
                if (sections.isEmpty()) {
                    null
                } else {
                    response.continuationContents
                        ?.sectionListContinuation
                        ?.continuations
                        ?.getContinuation()
                }
            HomePage(
                chips = null,
                sections = sections,
                continuation = nextContinuation,
            )
        }

    suspend fun explore(): Result<ExplorePage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId = BROWSE_ID_EXPLORE).body<BrowseResponse>()
            ExplorePage(
                newReleaseAlbums =
                    response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.find {
                            it.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.moreContentButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.browseEndpoint
                                ?.browseId ==
                                BROWSE_ID_NEW_RELEASE_ALBUMS
                        }?.musicCarouselShelfRenderer
                        ?.contents
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                        .orEmpty(),
                moodAndGenres =
                    response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.find {
                            it.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.moreContentButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.browseEndpoint
                                ?.browseId ==
                                BROWSE_ID_MOODS_AND_GENRES
                        }?.musicCarouselShelfRenderer
                        ?.contents
                        ?.mapNotNull { it.musicNavigationButtonRenderer }
                        ?.mapNotNull(MoodAndGenres.Companion::fromMusicNavigationButtonRenderer)
                        .orEmpty(),
            )
        }

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> =
        runCatching {
            try {
                val directAlbums = newReleaseAlbumsFromBrowsePage()
                if (directAlbums.isNotEmpty()) return@runCatching directAlbums
            } catch (throwable: Throwable) {
                if (!throwable.isBrowsePageUnavailable()) throw throwable
            }
            explore().getOrThrow().newReleaseAlbums
        }

    private suspend fun newReleaseAlbumsFromBrowsePage(): List<AlbumItem> {
        val response = innerTube.browse(WEB_REMIX, browseId = BROWSE_ID_NEW_RELEASE_ALBUMS).body<BrowseResponse>()
        return response.newReleaseAlbumItems()
    }

    private fun BrowseResponse.newReleaseAlbumItems(): List<AlbumItem> {
        val contents =
            this.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?: this.contents
                    ?.sectionListRenderer
                    ?.contents
                ?: continuationContents
                    ?.sectionListContinuation
                    ?.contents
                ?: emptyList()

        return contents
            .asSequence()
            .flatMap { content ->
                sequence {
                    content.gridRenderer
                        ?.items
                        ?.asSequence()
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.forEach { yield(it) }
                    content.musicCarouselShelfRenderer
                        ?.contents
                        ?.asSequence()
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.forEach { yield(it) }
                    content.itemSectionRenderer
                        ?.contents
                        ?.asSequence()
                        ?.mapNotNull { it.gridRenderer }
                        ?.flatMap { it.items.asSequence() }
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.forEach { yield(it) }
                }
            }.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
            .toList()
    }

    private fun Throwable.isBrowsePageUnavailable(): Boolean {
        val exception = this as? ClientRequestException ?: return false
        return exception.response.status == HttpStatusCode.NotFound ||
            exception.response.status == HttpStatusCode.BadRequest
    }

    private suspend fun <T> withPlaylistMutationAuthRecovery(
        block: suspend (effectiveAuthState: PlaybackAuthState) -> T,
    ): T {
        return playlistEditMutex.withLock {
            val elapsed = System.currentTimeMillis() - lastPlaylistEditAtMs
            if (elapsed in 0L until PLAYLIST_EDIT_THROTTLE_MS) {
                delay(PLAYLIST_EDIT_THROTTLE_MS - elapsed)
            }
            val initialAuthState = authState
            try {
                try {
                    block(initialAuthState)
                } catch (e: Throwable) {
                    if (!shouldRetryPlaylistMutationWithoutDelegatedContext(initialAuthState, e)) throw e
                    val fallbackAuthState = initialAuthState.copy(dataSyncId = null)
                    block(fallbackAuthState)
                }
            } finally {
                lastPlaylistEditAtMs = System.currentTimeMillis()
            }
        }
    }

    private fun shouldRetryPlaylistMutationWithoutDelegatedContext(
        initialAuthState: PlaybackAuthState,
        failure: Throwable,
    ): Boolean {
        val exception = failure as? ClientRequestException ?: return false
        if (exception.response.status != HttpStatusCode.Forbidden) return false
        return initialAuthState.hasPlaybackLoginContext
    }

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId = BROWSE_ID_MOODS_AND_GENRES).body<BrowseResponse>()
            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                .orEmpty()
                .mapNotNull(MoodAndGenres.Companion::fromSectionListRendererContent)
        }

    suspend fun browse(
        browseId: String,
        params: String?,
    ): Result<BrowseResult> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId = browseId, params = params).body<BrowseResponse>()
            val browseItems =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    ?.mapNotNull { content ->
                        when {
                            content.gridRenderer != null -> {
                                val twoRow = content.gridRenderer.items
                                    .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                                    .mapNotNull(RelatedPage.Companion::fromMusicTwoRowItemRenderer)
                                BrowseResult.Item(
                                    title =
                                        content.gridRenderer.header
                                            ?.gridHeaderRenderer
                                            ?.title
                                            ?.runs
                                            ?.firstOrNull()
                                            ?.text,
                                    items = twoRow,
                                )
                            }

                            content.musicCarouselShelfRenderer != null -> {
                                val twoRow = content.musicCarouselShelfRenderer.contents
                                    .mapNotNull { it.musicTwoRowItemRenderer }
                                    .mapNotNull(RelatedPage.Companion::fromMusicTwoRowItemRenderer)
                                val responsive = content.musicCarouselShelfRenderer.contents
                                    .mapNotNull { it.musicResponsiveListItemRenderer }
                                    .mapNotNull(SearchSummaryPage.Companion::fromMusicResponsiveListItemRenderer)
                                val allShelfItems = twoRow + responsive
                                if (allShelfItems.isNotEmpty()) {
                                    BrowseResult.Item(
                                        title =
                                            content.musicCarouselShelfRenderer.header
                                                ?.musicCarouselShelfBasicHeaderRenderer
                                                ?.title
                                                ?.runs
                                                ?.firstOrNull()
                                                ?.text,
                                        items = allShelfItems,
                                    )
                                } else null
                            }

                            content.musicShelfRenderer != null -> {
                                val shelfSongs = content.musicShelfRenderer.contents
                                    ?.mapNotNull { it.musicResponsiveListItemRenderer }
                                    ?.mapNotNull(SearchSummaryPage.Companion::fromMusicResponsiveListItemRenderer)
                                    .orEmpty()
                                if (shelfSongs.isNotEmpty()) {
                                    BrowseResult.Item(
                                        title = content.musicShelfRenderer.title?.runs?.firstOrNull()?.text,
                                        items = shelfSongs,
                                    )
                                } else null
                            }

                            else -> {
                                null
                            }
                        }
                    }.orEmpty()
            BrowseResult(
                title =
                    response.header
                        ?.musicHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text,
                thumbnail =
                    response.header
                        ?.musicImmersiveHeaderRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.getThumbnailUrl()
                        ?: response.header
                            ?.musicVisualHeaderRenderer
                            ?.foregroundThumbnail
                            ?.musicThumbnailRenderer
                            ?.getThumbnailUrl()
                        ?: response.header
                            ?.musicDetailHeaderRenderer
                            ?.thumbnail
                            ?.musicThumbnailRenderer
                            ?.getThumbnailUrl()
                        ?: response.header
                            ?.musicEditablePlaylistDetailHeaderRenderer
                            ?.header
                            ?.musicDetailHeaderRenderer
                            ?.thumbnail
                            ?.musicThumbnailRenderer
                            ?.getThumbnailUrl()
                        ?: response.header
                            ?.musicEditablePlaylistDetailHeaderRenderer
                            ?.header
                            ?.musicResponsiveHeaderRenderer
                            ?.thumbnail
                            ?.musicThumbnailRenderer
                            ?.getThumbnailUrl()
                        ?: response.header
                            ?.musicHeaderRenderer
                            ?.thumbnail
                            ?.thumbnails
                            ?.lastOrNull()
                            ?.normalizedUrl
                        ?: response.header
                            ?.musicHeaderRenderer
                            ?.straplineThumbnail
                            ?.thumbnails
                            ?.lastOrNull()
                            ?.normalizedUrl
                        ?: browseItems
                            .asSequence()
                            .flatMap { it.items.asSequence() }
                            .mapNotNull { it.thumbnail }
                            .firstOrNull(),
                items = browseItems,
            )
        }

    suspend fun library(
        browseId: String,
        tabIndex: Int = 0,
    ) = runCatching {
        val response =
            innerTube
                .browse(
                    client = WEB_REMIX,
                    browseId = browseId,
                    setLogin = true,
                ).body<BrowseResponse>()

        val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs

        val contents =
            if (tabs != null && tabIndex >= 0 && tabIndex < tabs.size) {
                tabs[tabIndex]
                    ?.tabRenderer?.content
                    ?.sectionListRenderer
                    ?.contents
                    .orEmpty()
            } else {
                emptyList()
            }
        LibraryPage(
            items = contents.flatMap { it.libraryItems() },
            continuation = contents.firstNotNullOfOrNull { it.libraryContinuation() },
        )
    }

    suspend fun libraryContinuation(continuation: String) =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        setLogin = true,
                    ).body<BrowseResponse>()

            val contents = response.continuationContents
            val sectionContents = contents?.sectionListContinuation?.contents.orEmpty()
            val sectionItems = sectionContents.flatMap { it.libraryItems() }
            val gridItems =
                contents
                    ?.gridContinuation
                    ?.items
                    .orEmpty()
                    .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                    .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) }
            val shelfItems =
                contents
                    ?.musicShelfContinuation
                    ?.contents
                    .orEmpty()
                    .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                    .mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) }
            val playlistShelfItems =
                contents
                    ?.musicPlaylistShelfContinuation
                    ?.contents
                    .orEmpty()
                    .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                    .mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) }
            val items = sectionItems + gridItems + shelfItems + playlistShelfItems
            LibraryContinuationPage(
                items = items,
                continuation =
                    if (items.isEmpty()) {
                        null
                    } else {
                        sectionContents.firstNotNullOfOrNull { it.libraryContinuation() }
                            ?: contents?.sectionListContinuation?.continuations?.getContinuation()
                            ?: contents?.gridContinuation?.continuations?.getContinuation()
                            ?: contents
                                ?.musicShelfContinuation
                                ?.contents
                                .orEmpty()
                                .getContinuation()
                            ?: contents?.musicShelfContinuation?.continuations?.getContinuation()
                            ?: contents
                                ?.musicPlaylistShelfContinuation
                                ?.contents
                                .orEmpty()
                                .getContinuation()
                            ?: contents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
                    },
            )
        }

    suspend fun libraryRecentActivity(): Result<LibraryPage> =
        runCatching {
            val continuation = LibraryFilter.FILTER_RECENT_ACTIVITY.value

            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        setLogin = true,
                    ).body<BrowseResponse>()

            val gridItems =
                response.continuationContents
                    ?.sectionListContinuation
                    ?.contents
                    ?.firstOrNull()
                    ?.gridRenderer
                    ?.items

            if (gridItems == null) {
                return@runCatching LibraryPage(
                    items = emptyList(),
                    continuation = null,
                )
            }

            val items =
                gridItems
                    .mapNotNull {
                        it.musicTwoRowItemRenderer?.let { renderer ->
                            LibraryPage.fromMusicTwoRowItemRenderer(renderer)
                        }
                    }.toMutableList()

        /*
         * We need to fetch the artist page when accessing the library because it allows to have
         * a proper playEndpoint, which is needed to correctly report the playing indicator in
         * the home page.
         *
         * Despite this, we need to use the old thumbnail because it's the proper format for a
         * square picture, which is what we need.
         */
            items.forEachIndexed { index, item ->
                if (item is ArtistItem) {
                    artist(item.id).getOrNull()?.artist?.let { fetchedArtist ->
                        items[index] =
                            fetchedArtist.copy(
                                thumbnail = item.thumbnail,
                                thumbnailWidth = item.thumbnailWidth,
                                thumbnailHeight = item.thumbnailHeight,
                            )
                    }
                }
            }

            LibraryPage(
                items = items,
                continuation = null,
            )
        }

    suspend fun getChartsPage(continuation: String? = null): Result<ChartsPage> =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = "FEmusic_charts",
                        params = "ggMGCgQIgAQ%3D",
                        continuation = continuation,
                    ).body<BrowseResponse>()

// 🔍 DEBUG: কী আসলে পাওয়া যাচ্ছে সেটা দেখা
            val rawTabContent = response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
            android.util.Log.e("EXPLORE_DEBUG", "Charts → tabs null? ${response.contents?.singleColumnBrowseResultsRenderer == null}, contents size: ${rawTabContent?.size}, types: ${rawTabContent?.map {
                when {
                    it.musicCarouselShelfRenderer != null -> "carousel"
                    it.gridRenderer != null -> "grid"
                    it.musicShelfRenderer != null -> "shelf"
                    else -> "OTHER"
                }
            }}, locale: ${YouTube.locale}")

            val sections = mutableListOf<ChartsPage.ChartSection>()

            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.forEach { content ->

                    content.musicCarouselShelfRenderer?.let { renderer ->
                        val title =
                            renderer.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.title
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?: return@forEach

                        val items =
                            renderer.contents
                                .mapNotNull { item ->
                                    when {
                                        item.musicResponsiveListItemRenderer != null -> {
                                            convertToChartItem(item.musicResponsiveListItemRenderer)
                                        }

                                        item.musicTwoRowItemRenderer != null -> {
                                            convertMusicTwoRowItem(item.musicTwoRowItemRenderer)
                                        }

                                        else -> {
                                            null
                                        }
                                    }
                                }.filterNotNull()

                        if (items.isNotEmpty()) {
                            sections.add(
                                ChartsPage.ChartSection(
                                    title = title,
                                    items = items,
                                    chartType = determineChartType(title),
                                ),
                            )
                        }
                    }

                    content.gridRenderer?.let { renderer ->
                        val title =
                            renderer.header
                                ?.gridHeaderRenderer
                                ?.title
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?: return@let

                        val items =
                            renderer.items
                                .mapNotNull { item ->
                                    item.musicTwoRowItemRenderer?.let { renderer ->
                                        convertMusicTwoRowItem(renderer)
                                    }
                                }.filterNotNull()

                        if (items.isNotEmpty()) {
                            sections.add(
                                ChartsPage.ChartSection(
                                    title = title,
                                    items = items,
                                    chartType = ChartsPage.ChartType.NEW_RELEASES,
                                ),
                            )
                        }
                    }
                }

            ChartsPage(
                sections = sections,
                continuation =
                    response.continuationContents
                        ?.sectionListContinuation
                        ?.continuations
                        ?.getContinuation(),
            )
        }

    private fun determineChartType(title: String): ChartsPage.ChartType =
        when {
            title.contains("Trending", ignoreCase = true) -> ChartsPage.ChartType.TRENDING
            title.contains("Top", ignoreCase = true) -> ChartsPage.ChartType.TOP
            else -> ChartsPage.ChartType.GENRE
        }

    private fun convertToChartItem(renderer: MusicResponsiveListItemRenderer): YTItem? {
        return try {
            when {
                renderer.flexColumns.size >= 3 && renderer.playlistItemData?.videoId != null -> {
                    val firstColumn =
                        renderer.flexColumns
                            .getOrNull(0)
                            ?.musicResponsiveListItemFlexColumnRenderer
                            ?.text ?: return null

                    val secondColumn =
                        renderer.flexColumns
                            .getOrNull(1)
                            ?.musicResponsiveListItemFlexColumnRenderer
                            ?.text ?: return null

                    val titleRun = firstColumn.runs?.firstOrNull() ?: return null
                    val title = titleRun.text.takeIf { it.isNotBlank() } ?: return null

                    val artists =
                        secondColumn.runs?.mapNotNull { run ->
                            run.text.takeIf { it.isNotBlank() }?.let { name ->
                                Artist(
                                    name = name,
                                    id = run.navigationEndpoint?.browseEndpoint?.browseId,
                                )
                            }
                        } ?: emptyList()

                    val thirdColumn =
                        renderer.flexColumns
                            .getOrNull(2)
                            ?.musicResponsiveListItemFlexColumnRenderer
                            ?.text

                    val thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getBestThumbnail() ?: return null
                    SongItem(
                        id = renderer.playlistItemData.videoId,
                        title = title,
                        artists = artists,
                        thumbnail = thumbnail.normalizedUrl,
                        thumbnailWidth = thumbnail.width,
                        thumbnailHeight = thumbnail.height,
                        explicit =
                            renderer.badges?.any {
                                it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                            } == true,
                        chartPosition =
                            thirdColumn
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?.toIntOrNull(),
                        chartChange = thirdColumn?.runs?.getOrNull(1)?.text,
                    )
                }

                else -> {
                    null
                }
            }
        } catch (e: Exception) {
            println("Error converting chart item: ${e.message}\n${Json.encodeToString(renderer)}")
            null
        }
    }

    private fun convertMusicTwoRowItem(renderer: MusicTwoRowItemRenderer): YTItem? {
        return try {
            when {
                renderer.isSong -> {
                    val subtitle = renderer.subtitle?.runs ?: return null
                    val thumbnail = renderer.thumbnailRenderer.musicThumbnailRenderer?.getBestThumbnail() ?: return null
                    SongItem(
                        id = renderer.navigationEndpoint.watchEndpoint?.videoId ?: return null,
                        title =
                            renderer.title.runs
                                ?.firstOrNull()
                                ?.text ?: return null,
                        artists =
                            subtitle.mapNotNull {
                                it.navigationEndpoint?.browseEndpoint?.browseId?.let { id ->
                                    Artist(name = it.text, id = id)
                                }
                            },
                        thumbnail = thumbnail.normalizedUrl,
                        thumbnailWidth = thumbnail.width,
                        thumbnailHeight = thumbnail.height,
                        explicit =
                            renderer.subtitleBadges?.any {
                                it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                            } == true,
                    )
                }

                renderer.isAlbum -> {
                    val thumbnail = renderer.thumbnailRenderer.musicThumbnailRenderer?.getBestThumbnail() ?: return null
                    AlbumItem(
                        browseId = renderer.navigationEndpoint.browseEndpoint?.browseId ?: return null,
                        playlistId =
                            renderer.thumbnailOverlay
                                ?.musicItemThumbnailOverlayRenderer
                                ?.content
                                ?.musicPlayButtonRenderer
                                ?.playNavigationEndpoint
                                ?.watchPlaylistEndpoint
                                ?.playlistId ?: return null,
                        title =
                            renderer.title.runs
                                ?.firstOrNull()
                                ?.text ?: return null,
                        artists =
                            renderer.subtitle?.runs?.oddElements()?.drop(1)?.mapNotNull {
                                it.navigationEndpoint?.browseEndpoint?.browseId?.let { id ->
                                    Artist(name = it.text, id = id)
                                }
                            },
                        year =
                            renderer.subtitle
                                ?.runs
                                ?.lastOrNull()
                                ?.text
                                ?.toIntOrNull(),
                        thumbnail = thumbnail.normalizedUrl,
                        thumbnailWidth = thumbnail.width,
                        thumbnailHeight = thumbnail.height,
                        explicit =
                            renderer.subtitleBadges?.any {
                                it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                            } == true,
                    )
                }

                else -> {
                    null
                }
            }
        } catch (e: Exception) {
            println("Error converting two row item: ${e.message}\n${Json.encodeToString(renderer)}")
            null
        }
    }

    suspend fun musicHistory() =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = "FEmusic_history",
                        setLogin = true,
                    ).body<BrowseResponse>()

            HistoryPage(
                sections =
                    response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.flatMap(HistoryPage::fromSectionListContent)
                        .orEmpty(),
            )
        }

    suspend fun likeVideo(
        videoId: String,
        like: Boolean,
    ) = runCatchingCancellable {
        if (like) {
            innerTube.likeVideo(WEB_REMIX, videoId)
        } else {
            innerTube.unlikeVideo(WEB_REMIX, videoId)
        }
        Unit
    }

    suspend fun likePlaylist(
        playlistId: String,
        like: Boolean,
    ) = runCatchingCancellable {
        if (like) {
            innerTube.likePlaylist(WEB_REMIX, playlistId)
        } else {
            innerTube.unlikePlaylist(WEB_REMIX, playlistId)
        }
        Unit
    }

    suspend fun subscribeChannel(
        channelId: String,
        subscribe: Boolean,
    ) = runCatchingCancellable {
        if (subscribe) {
            innerTube.subscribeChannel(WEB_REMIX, channelId)
        } else {
            innerTube.unsubscribeChannel(WEB_REMIX, channelId)
        }
        Unit
    }

    suspend fun feedback(
        feedbackTokens: List<String>,
    ): Result<Unit> = runCatchingCancellable {
        val validTokens = feedbackTokens.filter { it.isNotBlank() }
        if (validTokens.isEmpty() || !hasLoginCookie()) return@runCatchingCancellable
        innerTube.feedback(WEB_REMIX, validTokens)
    }

    suspend fun getChannelId(browseId: String): String {
        artist(browseId).onSuccess {
            return it.artist.channelId ?: ""
        }
        return ""
    }

    public suspend fun addToPlaylist(
        playlistId: String,
        videoId: String,
    ) = runCatchingCancellable {
        val response =
            withPlaylistMutationAuthRecovery { effectiveAuthState ->
                innerTube
                    .addToPlaylist(WEB_REMIX, playlistId, videoId, authState = effectiveAuthState)
                    .body<AddItemYouTubePlaylistResponse>()
            }.requireSuccessfulPlaylistEdit()
        val responseSetVideoId =
            response.playlistEditResults
                .asSequence()
                .mapNotNull(AddItemYouTubePlaylistResponse.PlaylistEditResult::playlistEditVideoAddedResultData)
                .firstOrNull { result -> result.videoId == videoId }
                ?.setVideoId
                ?.takeIf(String::isNotBlank)
        val setVideoId =
            responseSetVideoId
                ?: playlistEntrySetVideoIds(playlistId, videoId)
                    .getOrThrow()
                    .lastOrNull()
                    ?.takeIf(String::isNotBlank)
        requireNotNull(setVideoId) {
            "Playlist edit did not confirm added video $videoId"
        }
        setVideoId
    }

    public suspend fun addSongsToPlaylist(
        playlistId: String,
        videoIds: List<String>,
        batchSize: Int = DEFAULT_PLAYLIST_EDIT_BATCH_SIZE,
        onProgress: (completedSongs: Int, totalSongs: Int) -> Unit = { _, _ -> },
    ): Result<List<String?>> =
        runCatchingCancellable {
            require(batchSize > 0) { "batchSize must be positive" }
            if (videoIds.isEmpty()) return@runCatchingCancellable emptyList<String?>()

            val setVideoIds = ArrayList<String?>(videoIds.size)
            val totalSongs = videoIds.size
            var completedSongs = 0
            onProgress(completedSongs, totalSongs)

            videoIds.chunked(batchSize).forEach { batch ->
                val batchResponse =
                    runCatchingCancellable {
                        withPlaylistMutationAuthRecovery { effectiveAuthState ->
                            innerTube
                                .addSongsToPlaylist(WEB_REMIX, playlistId, batch, authState = effectiveAuthState)
                                .body<AddItemYouTubePlaylistResponse>()
                        }.requireSuccessfulPlaylistEdit()
                    }

                if (batchResponse.isSuccess) {
                    val resultByVideoId =
                        batchResponse
                            .getOrThrow()
                            .playlistEditResults
                            .asSequence()
                            .mapNotNull(AddItemYouTubePlaylistResponse.PlaylistEditResult::playlistEditVideoAddedResultData)
                            .mapNotNull { result ->
                                val resultVideoId = result.videoId?.takeIf(String::isNotBlank)
                                val resultSetVideoId = result.setVideoId?.takeIf(String::isNotBlank)
                                if (resultVideoId == null || resultSetVideoId == null) {
                                    null
                                } else {
                                    resultVideoId to resultSetVideoId
                                }
                            }.toMap()

                    batch.forEach { videoId ->
                        setVideoIds += resultByVideoId[videoId]
                        completedSongs += 1
                    }
                } else if (batch.size == 1) {
                    throw batchResponse.exceptionOrNull() ?: IllegalStateException("Playlist edit failed")
                } else {
                    batch.forEach { videoId ->
                        val setVideoId = addToPlaylist(playlistId, videoId).getOrThrow()
                        setVideoIds += setVideoId
                        completedSongs += 1
                    }
                }
                onProgress(completedSongs, totalSongs)
            }

            setVideoIds
        }

    private fun AddItemYouTubePlaylistResponse.requireSuccessfulPlaylistEdit(): AddItemYouTubePlaylistResponse {
        check(status == PLAYLIST_EDIT_STATUS_SUCCEEDED) {
            "Playlist edit failed with status $status"
        }
        return this
    }

    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Throwable) {
            Result.failure(failure)
        }

    suspend fun addPlaylistToPlaylist(
        playlistId: String,
        addPlaylistId: String,
    ) = runCatching {
        withPlaylistMutationAuthRecovery { effectiveAuthState ->
            innerTube.addPlaylistToPlaylist(WEB_REMIX, playlistId, addPlaylistId, authState = effectiveAuthState)
        }
    }

    suspend fun playlistEntrySetVideoIds(
        playlistId: String,
        videoId: String,
    ) = runCatching {
        val setVideoIds = mutableListOf<String>()

        fun collectSetVideoIds(songs: List<SongItem>) {
            setVideoIds +=
                songs
                    .asSequence()
                    .filter { song -> song.id == videoId }
                    .mapNotNull(SongItem::setVideoId)
                    .toList()
        }

        val playlistPage = playlist(playlistId).getOrThrow()
        collectSetVideoIds(playlistPage.songs)

        var continuation =
            playlistPage.songsContinuation?.takeUnless(String::isBlank)
                ?: playlistPage.continuation?.takeUnless(String::isBlank)
        while (continuation != null) {
            val continuationPage = playlistContinuation(continuation, playlistId).getOrThrow()
            collectSetVideoIds(continuationPage.songs)
            continuation = continuationPage.continuation?.takeUnless(String::isBlank)
        }

        setVideoIds.distinct()
    }

    suspend fun removeFromPlaylist(
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = runCatching {
        withPlaylistMutationAuthRecovery { effectiveAuthState ->
            innerTube.removeFromPlaylist(WEB_REMIX, playlistId, videoId, setVideoId, authState = effectiveAuthState)
        }
    }

    suspend fun moveSongPlaylist(
        playlistId: String,
        setVideoId: String,
        successorSetVideoId: String?,
    ) = runCatching {
        withPlaylistMutationAuthRecovery { effectiveAuthState ->
            innerTube.moveSongPlaylist(WEB_REMIX, playlistId, setVideoId, successorSetVideoId, authState = effectiveAuthState)
        }
    }

    suspend fun createPlaylist(
        title: String,
        videoIds: List<String> = emptyList(),
    ) = runCatching {
        withPlaylistMutationAuthRecovery { effectiveAuthState ->
            innerTube.createPlaylist(WEB_REMIX, title, videoIds, authState = effectiveAuthState).body<CreatePlaylistResponse>()
        }.playlistId
    }

    suspend fun renamePlaylist(
        playlistId: String,
        name: String,
    ) = runCatching {
        withPlaylistMutationAuthRecovery { effectiveAuthState ->
            innerTube.renamePlaylist(WEB_REMIX, playlistId, name, authState = effectiveAuthState)
        }
    }

    suspend fun uploadCustomPlaylistCover(
        playlistId: String,
        image: ByteArray,
    ): Result<String> =
        runCatching {
            require(playlistId.isNotBlank())
            require(image.isNotEmpty())

            withPlaylistMutationAuthRecovery { effectiveAuthState ->
                val uploadId =
                    innerTube
                        .startPlaylistCoverUpload(WEB_REMIX, image.size, authState = effectiveAuthState)
                        .headers["x-guploader-uploadid"]
                        ?.takeIf(String::isNotBlank)
                        ?: throw IllegalStateException("Playlist cover upload session was not created")
                val uploadResponse = innerTube.uploadPlaylistCover(WEB_REMIX, uploadId, image, authState = effectiveAuthState)
                val encryptedBlobId =
                    playlistCoverResponseJson
                        .decodeFromString<ImageUploadResponse>(uploadResponse.bodyAsText())
                        .encryptedBlobId
                        .takeIf(String::isNotBlank)
                        ?: throw IllegalStateException("Playlist cover upload returned an empty blob id")
                val editResponse =
                    innerTube
                        .setPlaylistCustomCover(WEB_REMIX, playlistId, encryptedBlobId, authState = effectiveAuthState)
                        .body<EditPlaylistResponse>()

                editResponse.playlistCoverUrl()
                    ?: throw IllegalStateException("Playlist cover update returned no thumbnail")
            }
        }

    suspend fun removeCustomPlaylistCover(playlistId: String): Result<String?> =
        runCatching {
            require(playlistId.isNotBlank())
            withPlaylistMutationAuthRecovery { effectiveAuthState ->
                innerTube
                    .removePlaylistCustomCover(WEB_REMIX, playlistId, authState = effectiveAuthState)
                    .body<EditPlaylistResponse>()
                    .playlistCoverUrl()
            }
        }

    suspend fun deletePlaylist(playlistId: String) =
        runCatching {
            withPlaylistMutationAuthRecovery { effectiveAuthState ->
                innerTube.deletePlaylist(WEB_REMIX, playlistId, authState = effectiveAuthState)
            }
        }

    private fun EditPlaylistResponse.playlistCoverUrl(): String? =
        newHeader
            ?.musicEditablePlaylistDetailHeaderRenderer
            ?.header
            ?.musicResponsiveHeaderRenderer
            ?.thumbnail
            ?.musicThumbnailRenderer
            ?.getThumbnailUrl()

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient,
        signatureTimestamp: Int? = null,
        poToken: String? = null,
        setLogin: Boolean = true,
        authState: PlaybackAuthState = currentPlaybackAuthState(),
    ): Result<PlayerResponse> =
        try {
            val resolvedPoToken = resolvePlayerPoToken(client, poToken, videoId, authState)
            Result.success(
                innerTube
                    .player(
                        client = client,
                        videoId = videoId,
                        playlistId = playlistId,
                        signatureTimestamp = signatureTimestamp,
                        poToken = resolvedPoToken,
                        setLogin = setLogin,
                        authState = authState,
                    ).body<PlayerResponse>(),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Throwable) {
            Result.failure(failure)
        }

    suspend fun registerPlayback(
        playlistId: String? = null,
        playbackTracking: String,
        authState: PlaybackAuthState = currentPlaybackAuthState(),
    ) = runCatching {
        val cpn =
            (1..16)
                .map {
                    "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"[
                        Random.Default.nextInt(
                            0,
                            64,
                        ),
                    ]
                }.joinToString("")

        innerTube.registerPlayback(
            url = playbackTracking,
            playlistId = playlistId,
            cpn = cpn,
            authState = authState,
        )
    }

    data class CounterpartWithAlbum(
        val counterpart: MusicVideoCounterpart?,
        val albumId: String?,
        val sourceMusicVideoType: String? = null,
    )

    suspend fun getCounterpartAndAlbum(
        videoId: String,
        params: String? = null,
    ): CounterpartWithAlbum =
        runCatching {
            val response =
                innerTube
                    .next(
                        WEB_REMIX,
                        videoId,
                        null,
                        null,
                        null,
                        params,
                    ).body<JsonObject>()
            val counterpart = parseMusicVideoCounterpart(response, videoId)
            val albumId = parseAlbumBrowseId(response, videoId)
            val sourceMusicVideoType = parseSourceMusicVideoType(response, videoId)
            CounterpartWithAlbum(counterpart, albumId, sourceMusicVideoType)
        }.getOrElse {
            timber.log.Timber.w(it, "Failed to fetch counterpart/album for $videoId")
            CounterpartWithAlbum(null, null, null)
        }

    suspend fun getAlbumVideoPage(albumId: String): List<SongItem> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, albumId, setLogin = true).body<BrowseResponse>()
            val fallbackAlbum = AlbumItem(
                browseId = albumId,
                playlistId = AlbumPage.getPlaylistId(response) ?: "",
                title = AlbumPage.getTitle(response) ?: "",
                artists = AlbumPage.getArtists(response),
                year = AlbumPage.getYear(response),
                thumbnail = AlbumPage.getThumbnailInfo(response)?.normalizedUrl ?: "",
                explicit = false
            )
            AlbumPage.getSongs(response, fallbackAlbum)
        }.getOrElse {
            timber.log.Timber.w(it, "Failed to get album video page for $albumId")
            emptyList()
        }

    suspend fun lookupAlbumVideo(
        songTitle: String,
        albumId: String,
        rawId: String,
    ): MusicVideoCounterpart? =
        runCatching {
            // MetroList method: Direct album browse returns official video releases (OMV) published on the album
            val directSongs = getAlbumVideoPage(albumId)
            val songs = if (directSongs.isNotEmpty()) directSongs else album(albumId).getOrNull()?.songs ?: emptyList()
            if (songs.isEmpty()) return@runCatching null

            val cleanTargetTitle = MusicVideoMatcher.cleanCoreTitle(songTitle)
            val normTargetTitle = MusicVideoMatcher.normalizeTitle(songTitle)

            // Look for matching track in album that is strictly an official video (OMV).
            // Never accept untyped/ATV tracks (unknownIsOk = false) and ALWAYS verify title match
            // even on 1-song singles so an unrelated single can never be returned!
            val match = songs.firstOrNull { albumSong ->
                if (albumSong.id == rawId) return@firstOrNull false
                val mvType = albumSong.endpoint?.watchEndpointMusicSupportedConfigs
                    ?.watchEndpointMusicConfig?.musicVideoType
                if (!MusicVideoMatcher.isAcceptableVideoType(mvType, unknownIsOk = false)) return@firstOrNull false

                val cleanAlbumTitle = MusicVideoMatcher.cleanCoreTitle(albumSong.title)
                val normAlbumTitle = MusicVideoMatcher.normalizeTitle(albumSong.title)
                cleanAlbumTitle == cleanTargetTitle ||
                        normAlbumTitle == normTargetTitle ||
                        albumSong.title.equals(songTitle, ignoreCase = true)
            }

            match?.let {
                val mvType = it.endpoint?.watchEndpointMusicSupportedConfigs
                    ?.watchEndpointMusicConfig?.musicVideoType ?: "MUSIC_VIDEO_TYPE_OMV"
                timber.log.Timber.tag("VIDEO_LOAD").d("💿 [ALBUM_RELEASE] Resolved official music video '${it.title}' (${it.id}) from album $albumId")
                MusicVideoCounterpart(
                    sourceVideoId = rawId,
                    targetVideoId = it.id,
                    targetMusicVideoType = mvType,
                    positionMap = null,
                    albumId = albumId
                )
            }
        }.onFailure {
            timber.log.Timber.w(it, "Failed to lookup album video for $albumId")
        }.getOrNull()

    suspend fun getMusicVideoCounterpart(
        videoId: String,
        params: String? = null,
    ): MusicVideoCounterpart? =
        runCatching {
            val response =
                innerTube
                    .next(
                        WEB_REMIX,
                        videoId,
                        null,
                        null,
                        null,
                        params,
                    ).body<JsonObject>()
            parseMusicVideoCounterpart(response, videoId)
        }.onFailure {
            timber.log.Timber.w(it, "Failed to fetch music video counterpart for $videoId")
        }.getOrNull()

    suspend fun next(
        endpoint: WatchEndpoint,
        continuation: String? = null,
        followAutomixPreview: Boolean = true,
    ): Result<NextResult> =
        runCatching {
            val response =
                innerTube
                    .next(
                        WEB_REMIX,
                        endpoint.videoId,
                        endpoint.playlistId,
                        endpoint.playlistSetVideoId,
                        endpoint.index,
                        endpoint.params,
                        continuation,
                    ).body<NextResponse>()
            val playlistPanelRenderer =
                response.continuationContents?.playlistPanelContinuation
                    ?: response.contents.singleColumnMusicWatchNextResultsRenderer
                        ?.tabbedRenderer
                        ?.watchNextTabbedResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.musicQueueRenderer
                        ?.content
                        ?.playlistPanelRenderer
                    ?: throw IllegalStateException("Missing playlistPanelRenderer in next() response")
            val title =
                response.contents.singleColumnMusicWatchNextResultsRenderer
                    ?.tabbedRenderer
                    ?.watchNextTabbedResultsRenderer
                    ?.tabs
                    ?.get(0)
                    ?.tabRenderer
                    ?.content
                    ?.musicQueueRenderer
                    ?.header
                    ?.musicQueueHeaderRenderer
                    ?.subtitle
                    ?.runs
                    ?.firstOrNull()
                    ?.text
            val items =
                playlistPanelRenderer.contents.mapNotNull { content ->
                    content.playlistPanelVideoRenderer
                        ?.let(NextPage::fromPlaylistPanelVideoRenderer)
                        ?.let { it to content.playlistPanelVideoRenderer.selected }
                }
            val songs = items.map { it.first }
            val currentIndex = items.indexOfFirst { it.second }.takeIf { it != -1 }

            val watchTabs = response.contents.singleColumnMusicWatchNextResultsRenderer
                ?.tabbedRenderer
                ?.watchNextTabbedResultsRenderer
                ?.tabs

            val resolvedLyricsEndpoint = watchTabs?.find {
                it.tabRenderer?.endpoint?.browseEndpoint?.browseId?.startsWith("MPLY") == true ||
                it.tabRenderer?.title.equals("lyrics", ignoreCase = true)
            }?.tabRenderer?.endpoint?.browseEndpoint ?: watchTabs?.getOrNull(1)?.tabRenderer?.endpoint?.browseEndpoint

            val resolvedRelatedEndpoint = watchTabs?.find {
                it.tabRenderer?.endpoint?.browseEndpoint?.browseId?.startsWith("MPTR") == true ||
                it.tabRenderer?.title.equals("related", ignoreCase = true)
            }?.tabRenderer?.endpoint?.browseEndpoint ?: watchTabs?.getOrNull(3)?.tabRenderer?.endpoint?.browseEndpoint ?: watchTabs?.getOrNull(2)?.tabRenderer?.endpoint?.browseEndpoint

            if (followAutomixPreview) {
                // Keep automix opt-in so ordered playlist queues can page through their own continuation first.
                playlistPanelRenderer.contents
                    .lastOrNull()
                    ?.automixPreviewVideoRenderer
                    ?.content
                    ?.automixPlaylistVideoRenderer
                    ?.navigationEndpoint
                    ?.watchPlaylistEndpoint
                    ?.let { watchPlaylistEndpoint ->
                        next(watchPlaylistEndpoint, followAutomixPreview = false).getOrNull()?.let { result ->
                            return@runCatching result.copy(
                                title = title,
                                items = songs + result.items,
                                lyricsEndpoint = resolvedLyricsEndpoint,
                                relatedEndpoint = resolvedRelatedEndpoint,
                                currentIndex = currentIndex,
                                endpoint = watchPlaylistEndpoint,
                            )
                        }
                    }
            }
            NextResult(
                title = title,
                items = songs,
                currentIndex = currentIndex,
                lyricsEndpoint = resolvedLyricsEndpoint,
                relatedEndpoint = resolvedRelatedEndpoint,
                continuation = playlistPanelRenderer.continuations?.getContinuation(),
                endpoint = endpoint,
            )
        }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>()
            response.contents
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull()
                ?.musicDescriptionShelfRenderer
                ?.description
                ?.runs
                ?.firstOrNull()
                ?.text
        }

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId).body<BrowseResponse>()
            val songs = mutableListOf<SongItem>()
            val albums = mutableListOf<AlbumItem>()
            val artists = mutableListOf<ArtistItem>()
            val playlists = mutableListOf<PlaylistItem>()
            response.contents?.sectionListRenderer?.contents?.forEach { sectionContent ->
                sectionContent.musicCarouselShelfRenderer?.contents?.forEach { content ->
                    when (
                        val item =
                            content.musicResponsiveListItemRenderer?.let(RelatedPage.Companion::fromMusicResponsiveListItemRenderer)
                                ?: content.musicTwoRowItemRenderer?.let(RelatedPage.Companion::fromMusicTwoRowItemRenderer)
                    ) {
                        is SongItem -> {
                            if (content.musicResponsiveListItemRenderer
                                    ?.overlay
                                    ?.musicItemThumbnailOverlayRenderer
                                    ?.content
                                    ?.musicPlayButtonRenderer
                                    ?.playNavigationEndpoint
                                    ?.watchEndpoint
                                    ?.watchEndpointMusicSupportedConfigs
                                    ?.watchEndpointMusicConfig
                                    ?.musicVideoType == MUSIC_VIDEO_TYPE_ATV
                            ) {
                                songs.add(item)
                            }
                        }

                        is AlbumItem -> {
                            albums.add(item)
                        }

                        is ArtistItem -> {
                            artists.add(item)
                        }

                        is PlaylistItem -> {
                            playlists.add(item)
                        }

                        else -> null
                    }
                }
            }
            RelatedPage(songs, albums, artists, playlists)
        }

    data class NowPlayingRelatedResult(
        val artist: ArtistItem?,
        val moreFromArtist: List<SongItem>,
        val similarSongs: List<SongItem>
    )

    suspend fun nowPlayingRelated(
        endpoint: BrowseEndpoint,
        targetArtistName: String?
    ): Result<NowPlayingRelatedResult> =
        runCatching {
            val response = innerTube.browse(
                client = WEB_REMIX,
                browseId = endpoint.browseId,
                params = endpoint.params,
                setLogin = true,
                useEnglishLocale = true,
            ).body<BrowseResponse>()
            var foundArtist: ArtistItem? = null
            val moreFromArtist = mutableListOf<SongItem>()
            val similarSongs = mutableListOf<SongItem>()

            response.contents?.sectionListRenderer?.contents?.forEach { sectionContent ->
                // Check if YouTube provided an "About the artist" card shelf
                sectionContent.musicCardShelfRenderer?.let { card ->
                    val cardTitle = card.title.runs?.joinToString("") { it.text }?.trim() ?: ""
                    val thumb = card.thumbnail.musicThumbnailRenderer?.getBestThumbnail()?.normalizedUrl
                    val browseId = card.onTap.browseEndpoint?.browseId
                    val cleanTarget = targetArtistName?.trim()?.lowercase() ?: ""
                    val isMatch = cleanTarget.isNotEmpty() && (
                        cardTitle.lowercase().contains(cleanTarget) || cleanTarget.contains(cardTitle.lowercase())
                    )
                    if (isMatch && foundArtist == null) {
                        foundArtist = ArtistItem(
                            id = browseId ?: "",
                            title = cardTitle,
                            thumbnail = thumb,
                            shuffleEndpoint = null,
                            radioEndpoint = null,
                            monthlyListenerCountText = card.subtitle.runs?.joinToString("") { it.text }?.trim()
                        )
                    }
                }

                val carouselShelf = sectionContent.musicCarouselShelfRenderer
                val listShelf = sectionContent.musicShelfRenderer
                val shelfTitle = carouselShelf?.header?.musicCarouselShelfBasicHeaderRenderer?.title?.runs
                    ?.joinToString("") { it.text }?.trim()
                    ?: listShelf?.title?.runs?.joinToString("") { it.text }?.trim()
                    ?: ""
                val cleanShelf = shelfTitle.lowercase()

                val parseItem: (com.musicplayer.lytrix.innertube.models.MusicResponsiveListItemRenderer?, com.musicplayer.lytrix.innertube.models.MusicTwoRowItemRenderer?) -> Unit = { respRenderer, twoRowRenderer ->
                    val item = respRenderer?.let(RelatedPage.Companion::fromMusicResponsiveListItemRenderer)
                        ?: twoRowRenderer?.let(RelatedPage.Companion::fromMusicTwoRowItemRenderer)
                        ?: twoRowRenderer?.let { twoRow ->
                            val watchEndpoint = twoRow.navigationEndpoint.watchEndpoint
                                ?: twoRow.thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint
                            val videoId = watchEndpoint?.videoId
                            val thumb = twoRow.thumbnailRenderer.musicThumbnailRenderer?.getBestThumbnail()?.normalizedUrl
                            if (videoId != null && thumb != null) {
                                SongItem(
                                    id = videoId,
                                    title = twoRow.title.runs?.firstOrNull()?.text ?: "",
                                    artists = twoRow.subtitle?.runs?.oddElements()?.map { Artist(name = it.text, id = it.navigationEndpoint?.browseEndpoint?.browseId) } ?: emptyList(),
                                    album = null,
                                    duration = null,
                                    thumbnail = thumb,
                                    explicit = false,
                                    endpoint = watchEndpoint
                                )
                            } else null
                        }

                    when (item) {
                        is ArtistItem -> {
                            val cleanTarget = targetArtistName?.trim()?.lowercase() ?: ""
                            val isSimilarShelf = cleanShelf.contains("similar") || cleanShelf.contains("fans also")
                            val isMatchingArtist = cleanTarget.isNotEmpty() && (
                                item.title.lowercase().contains(cleanTarget) ||
                                cleanTarget.contains(item.title.lowercase())
                            )
                            // Crucial fix: Never pick an artist from "Similar artists" shelf as the main artist!
                            if (!isSimilarShelf && isMatchingArtist) {
                                if (foundArtist == null) {
                                    foundArtist = item
                                }
                            }
                        }
                        is SongItem -> {
                            val cleanTarget = targetArtistName?.trim()?.lowercase() ?: ""
                            val isShelfMoreFrom = shelfTitle.contains("More from", ignoreCase = true) ||
                                    shelfTitle.contains("More by", ignoreCase = true) ||
                                    (cleanTarget.isNotEmpty() && shelfTitle.lowercase().contains(cleanTarget) && !shelfTitle.lowercase().contains("similar"))
                            val isSongByArtist = cleanTarget.isNotEmpty() && item.artists?.any { a ->
                                val cleanArtist = a.name.trim().lowercase()
                                cleanArtist.contains(cleanTarget) || cleanTarget.contains(cleanArtist)
                            } == true

                            if (isShelfMoreFrom) {
                                if (moreFromArtist.none { it.id == item.id }) {
                                    moreFromArtist.add(item)
                                }
                            } else {
                                if (similarSongs.none { it.id == item.id }) {
                                    similarSongs.add(item)
                                }
                                if (isSongByArtist && moreFromArtist.none { it.id == item.id }) {
                                    moreFromArtist.add(item)
                                }
                            }
                        }
                        else -> null
                    }
                }

                carouselShelf?.contents?.forEach { content ->
                    parseItem(content.musicResponsiveListItemRenderer, content.musicTwoRowItemRenderer)
                }
                listShelf?.contents?.forEach { content ->
                    parseItem(content.musicResponsiveListItemRenderer, null)
                }
            }

            if (foundArtist == null && !targetArtistName.isNullOrBlank()) {
                val artistId = moreFromArtist.firstOrNull()?.artists?.firstOrNull { it.id != null }?.id
                    ?: similarSongs.firstOrNull()?.artists?.firstOrNull { it.id != null && it.name.contains(targetArtistName, ignoreCase = true) }?.id
                foundArtist = ArtistItem(
                    id = artistId ?: "",
                    title = targetArtistName,
                    thumbnail = null,
                    shuffleEndpoint = null,
                    radioEndpoint = null,
                    monthlyListenerCountText = "Artist"
                )
            }

            NowPlayingRelatedResult(foundArtist, moreFromArtist, similarSongs)
        }

    suspend fun queue(
        videoIds: List<String>? = null,
        playlistId: String? = null,
    ): Result<List<SongItem>> =
        runCatching {
            if (videoIds != null) {
                assert(videoIds.size <= MAX_GET_QUEUE_SIZE) // Max video limit
            }
            innerTube
                .getQueue(WEB_REMIX, videoIds, playlistId)
                .body<GetQueueResponse>()
                .queueDatas
                .mapNotNull {
                    it.content.playlistPanelVideoRenderer?.let { renderer ->
                        NextPage.fromPlaylistPanelVideoRenderer(renderer)
                    }
                }
        }

    suspend fun transcript(videoId: String): Result<String> =
        runCatching {
            val currentAuthState = currentPlaybackAuthState()
            val response =
                innerTube
                    .getTranscript(
                        client = WEB_REMIX,
                        videoId = videoId,
                        authState = currentAuthState,
                        poToken = currentAuthState.resolveSubsPoToken(WEB_REMIX, videoId),
                    ).body<GetTranscriptResponse>()
            response.actions
                ?.firstOrNull()
                ?.updateEngagementPanelAction
                ?.content
                ?.transcriptRenderer
                ?.body
                ?.transcriptBodyRenderer
                ?.cueGroups
                ?.mapNotNull { group ->
                    val cueRenderer = group.transcriptCueGroupRenderer.cues.firstOrNull()?.transcriptCueRenderer
                        ?: return@mapNotNull null
                    val time = cueRenderer.startOffsetMs
                    val text = cueRenderer.cue.simpleText
                        .trim('♪')
                        .trim(' ')
                    String.format(
                        java.util.Locale.US,
                        "[%02d:%02d.%03d]%s",
                        time / 60000,
                        (time / 1000) % 60,
                        time % 1000,
                        text,
                    )
                }
                ?.joinToString(separator = "\n")
                .orEmpty()
        }

    suspend fun visitorData(): Result<String> =
        runCatching {
            val rawBody = innerTube.getSwJsData().bodyAsText()
            check(rawBody.length > 5) { "sw.js_data response too short (${rawBody.length})" }
            Json
                .parseToJsonElement(rawBody.substring(5))
                .jsonArray[0]
                .jsonArray[2]
                .jsonArray
                .first {
                    (it as? JsonPrimitive)?.contentOrNull?.let { candidate ->
                        VISITOR_DATA_REGEX.containsMatchIn(candidate)
                    } ?: false
                }.jsonPrimitive.content
        }

    suspend fun accountInfo(): Result<AccountInfo> =
        runCatching {
            val response = innerTube.accountMenu(WEB_REMIX).body<AccountMenuResponse>()
            val accountInfo =
                response.actions
                    .firstOrNull()
                    ?.openPopupAction
                    ?.popup
                    ?.multiPageMenuRenderer
                    ?.header
                    ?.activeAccountHeaderRenderer
                    ?.toAccountInfo()
            accountInfo ?: throw IllegalStateException("Failed to get account info - user may not be logged in")
        }

    suspend fun accountChannels(): Result<List<AccountChannel>> =
        runCatching {
            val response =
                Json.parseToJsonElement(
                    innerTube.accountChannels(accountSwitcherClient).bodyAsText(),
                )

            response
                .objectsNamed("accountItemRenderer")
                .mapNotNull(::parseAccountChannel)
                .sortedByDescending(AccountChannel::isSelected)
                .distinctBy(AccountChannel::dataSyncId)
                .toList()
        }

    suspend fun accountDataSyncId(): Result<String> =
        runCatching {
            val response =
                Json.parseToJsonElement(
                    innerTube.accountChannels(accountSwitcherClient).bodyAsText(),
                )

            response.findMainAppWebDataSyncId()
                ?: response
                    .objectsNamed("accountItemRenderer")
                    .mapNotNull { renderer ->
                        val isDisabled = renderer.booleanValue("isDisabled") ?: false
                        val hasChannel = renderer.booleanValue("hasChannel") ?: true
                        if (isDisabled || !hasChannel) return@mapNotNull null

                        renderer.parseAccountChannelDataSyncId()?.let { dataSyncId ->
                            dataSyncId to (renderer.booleanValue("isSelected") ?: false)
                        }
                    }.sortedByDescending { (_, isSelected) -> isSelected }
                    .firstOrNull()
                    ?.first
                ?: throw IllegalStateException("Failed to get YouTube DataSyncId")
        }

    private fun parseAccountChannel(renderer: JsonObject): AccountChannel? {
        val isDisabled = renderer.booleanValue("isDisabled") ?: false
        val hasChannel = renderer.booleanValue("hasChannel") ?: true
        if (isDisabled || !hasChannel) return null

        val dataSyncId = renderer.parseAccountChannelDataSyncId() ?: return null

        val name = renderer["accountName"].textValue() ?: return null
        val byline = renderer["accountByline"].textValue()
        val channelHandle = renderer["channelHandle"].textValue()
        val thumbnailUrl = renderer["accountPhoto"].thumbnailUrl()

        return AccountChannel(
            name = name,
            byline = byline,
            channelHandle = channelHandle,
            thumbnailUrl = thumbnailUrl,
            dataSyncId = dataSyncId,
            isSelected = renderer.booleanValue("isSelected") ?: false,
        )
    }

    private fun JsonObject.parseAccountChannelDataSyncId(): String? =
        this["serviceEndpoint"]
            ?.findDelegationValue()
            ?.normalizeAccountChannelDataSyncId()

    private fun JsonElement.findMainAppWebDataSyncId(): String? =
        (this as? JsonObject)
            ?.get("responseContext")
            ?.jsonObjectOrNull()
            ?.get("mainAppWebResponseContext")
            ?.jsonObjectOrNull()
            ?.get("dataSyncId")
            ?.jsonPrimitiveOrNull()
            ?.contentOrNull
            ?.normalizeAccountChannelDataSyncId()

    private fun JsonElement.objectsNamed(name: String): Sequence<JsonObject> =
        sequence {
            when (val element = this@objectsNamed) {
                is JsonObject -> {
                    element[name]?.jsonObjectOrNull()?.let { yield(it) }
                    element.values.forEach { yieldAll(it.objectsNamed(name)) }
                }

                is kotlinx.serialization.json.JsonArray -> {
                    element.forEach { yieldAll(it.objectsNamed(name)) }
                }

                else -> {}
            }
        }

    private fun JsonElement?.textValue(): String? {
        val obj = this as? JsonObject ?: return null
        obj["simpleText"]?.jsonPrimitiveOrNull()?.contentOrNull?.let { return it.trim().takeIf(String::isNotBlank) }
        return obj["runs"]
            ?.jsonArrayOrNull()
            ?.joinToString(separator = "") { run ->
                run
                    .jsonObjectOrNull()
                    ?.get("text")
                    ?.jsonPrimitiveOrNull()
                    ?.contentOrNull
                    .orEmpty()
            }?.trim()
            ?.takeIf(String::isNotBlank)
    }

    private fun JsonElement?.thumbnailUrl(): String? {
        val thumbnails =
            (this as? JsonObject)
                ?.get("thumbnails")
                ?.jsonArrayOrNull()
                ?: return null
        return thumbnails
            .asSequence()
            .mapNotNull { thumbnail ->
                thumbnail
                    .jsonObjectOrNull()
                    ?.get("url")
                    ?.jsonPrimitiveOrNull()
                    ?.contentOrNull
            }.lastOrNull()
            ?.let { url -> if (url.startsWith("//")) "https:$url" else url }
    }

    private fun JsonElement.findDelegationValue(): String? {
        val dataSyncKeys =
            setOf(
                "datasyncId",
                "dataSyncId",
                "datasyncIdToken",
            )
        val directKeys =
            setOf(
                "onBehalfOfUser",
                "obfuscatedSelectedGaiaId",
                "obfuscatedGaiaId",
                "accountId",
                "delegatedSessionId",
            )
        val fallbackKeys =
            setOf(
                "selectedSerializedDelegationContext",
                "serializedDelegationContext",
            )
        return findStringValue(dataSyncKeys) ?: findStringValue(directKeys) ?: findStringValue(fallbackKeys)
    }

    private fun JsonElement.findStringValue(keys: Set<String>): String? =
        when (this) {
            is JsonObject -> {
                keys.firstNotNullOfOrNull { key ->
                    this[key]
                        ?.jsonPrimitiveOrNull()
                        ?.contentOrNull
                        ?.trim()
                        ?.takeIf(String::isNotBlank)
                } ?: values.firstNotNullOfOrNull { it.findStringValue(keys) }
            }

            is kotlinx.serialization.json.JsonArray -> {
                firstNotNullOfOrNull { it.findStringValue(keys) }
            }

            else -> {
                null
            }
        }

    private fun JsonObject.booleanValue(key: String): Boolean? = this[key]?.jsonPrimitiveOrNull()?.contentOrNull?.toBooleanStrictOrNull()

    private fun JsonElement?.jsonObjectOrNull(): JsonObject? = this as? JsonObject

    private fun JsonElement?.jsonArrayOrNull(): kotlinx.serialization.json.JsonArray? = this as? kotlinx.serialization.json.JsonArray

    private fun JsonElement?.jsonPrimitiveOrNull(): JsonPrimitive? = this as? JsonPrimitive

    private fun String.normalizeAccountChannelDataSyncId(): String? {
        return PlaybackAuthState(dataSyncId = this).normalized().dataSyncId
    }

    suspend fun getMediaInfo(videoId: String): Result<MediaInfo> =
        runCatching {
            return innerTube.getMediaInfo(videoId)
        }

    suspend fun comments(videoId: String): Result<com.musicplayer.lytrix.innertube.models.response.YouTubeCommentsPage?> =
        runCatching {
            val musicNext = innerTube.next(WEB_REMIX, videoId, null, null, null, null, null).body<NextResponse>()
            val musicToken = com.musicplayer.lytrix.innertube.models.response.CommentsPageParser.commentsTabToken(musicNext)
            val (targetClient, token) = if (musicToken != null) {
                WEB_REMIX to musicToken
            } else {
                val webNext = innerTube.next(WEB, videoId, null, null, null, null, null).body<NextResponse>()
                val webToken = com.musicplayer.lytrix.innertube.models.response.CommentsPageParser.webCommentsTabToken(webNext)
                    ?: return@runCatching null
                WEB to webToken
            }
            val parsed = com.musicplayer.lytrix.innertube.models.response.CommentsPageParser.parse(
                innerTube.next(targetClient, null, null, null, null, null, token)
                    .body<com.musicplayer.lytrix.innertube.models.response.CommentsResponse>(),
                useWebClient = (targetClient == WEB),
            )
            parsed.takeIf { it.countText != null || it.comments.isNotEmpty() }
        }

    suspend fun commentsPage(
        token: String,
        useWebClient: Boolean = false,
    ): Result<com.musicplayer.lytrix.innertube.models.response.YouTubeCommentsPage> =
        runCatching {
            val client = if (useWebClient) WEB else WEB_REMIX
            com.musicplayer.lytrix.innertube.models.response.CommentsPageParser.parse(
                innerTube.next(client, null, null, null, null, null, token)
                    .body<com.musicplayer.lytrix.innertube.models.response.CommentsResponse>(),
                useWebClient = useWebClient,
            )
        }

    /**
     * Fetch raw library page for podcast shows and episodes (Meld implementation).
     * Browses FEmusic_library_non_music_audio_list with setLogin = true.
     */
    suspend fun libraryPodcastEpisodes(): Result<com.musicplayer.lytrix.innertube.pages.LibraryPage> =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = "FEmusic_library_non_music_audio_list",
                        setLogin = true,
                    ).body<com.musicplayer.lytrix.innertube.models.response.BrowseResponse>()

            val contents =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    .orEmpty()

            val items = contents.flatMap { it.libraryItems() }

            com.musicplayer.lytrix.innertube.pages.LibraryPage(
                items = items,
                continuation = contents.firstNotNullOfOrNull { it.libraryContinuation() },
            )
        }

    /**
     * Fetch user's saved/subscribed podcast shows from the official YouTube Music library.
     * Uses FEmusic_library_non_music_audio_list (both PodcastItems and playlist-format podcasts).
     * No buggy .completed() calls; handles both PodcastItem and PlaylistItem safely.
     * Requires login (cookie must be set).
     */
    suspend fun savedPodcastShows(): Result<List<com.musicplayer.lytrix.innertube.models.PodcastItem>> =
        runCatching {
            var rawItems = libraryPodcastEpisodes().getOrNull()?.items.orEmpty()
            if (rawItems.isEmpty()) {
                rawItems = library("FEmusic_library_non_music_audio_list").getOrNull()?.items.orEmpty()
            }
            if (rawItems.isEmpty()) {
                rawItems = library("FEmusic_library_non_music_audio_channels_list").getOrNull()?.items.orEmpty()
            }

            rawItems.mapNotNull { item ->
                when (item) {
                    is com.musicplayer.lytrix.innertube.models.PodcastItem -> item
                    is com.musicplayer.lytrix.innertube.models.PlaylistItem -> com.musicplayer.lytrix.innertube.models.PodcastItem(
                        id = item.id,
                        title = item.title,
                        author = item.author,
                        episodeCountText = item.songCountText,
                        thumbnail = item.thumbnail,
                        playEndpoint = item.playEndpoint,
                        shuffleEndpoint = item.shuffleEndpoint
                    )
                    is com.musicplayer.lytrix.innertube.models.ArtistItem -> com.musicplayer.lytrix.innertube.models.PodcastItem(
                        id = item.id,
                        title = item.title,
                        author = item.title.let { com.musicplayer.lytrix.innertube.models.Artist(name = it, id = item.id) },
                        episodeCountText = item.subscriberCountText,
                        thumbnail = item.thumbnail,
                        playEndpoint = item.playEndpoint,
                        shuffleEndpoint = item.shuffleEndpoint
                    )
                    else -> null
                }
            }
        }

    /**
     * Fetch "Episodes for Later" playlist (VLSE).
     * Returns manually saved episodes. Requires login.
     */
    suspend fun episodesForLater(): Result<List<SongItem>> =
        runCatching {
            val response = innerTube
                .browse(
                    client = WEB_REMIX,
                    browseId = "VLSE",
                    setLogin = true,
                ).body<com.musicplayer.lytrix.innertube.models.response.BrowseResponse>()

            // VLSE uses twoColumnBrowseResultsRenderer → secondaryContents
            val contents = response.contents
                ?.twoColumnBrowseResultsRenderer
                ?.secondaryContents
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull()

            val shelfContents =
                contents?.musicPlaylistShelfRenderer?.contents
                    ?: contents?.musicShelfRenderer?.contents

            shelfContents
                ?.mapNotNull { it.musicResponsiveListItemRenderer }
                ?.mapNotNull { renderer ->
                    val videoId = renderer.videoId ?: return@mapNotNull null
                    val title = renderer.flexColumns
                        .firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text?.runs?.firstOrNull()?.text
                        ?: return@mapNotNull null
                    val artists = renderer.flexColumns
                        .getOrNull(1)
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text?.runs
                        ?.mapNotNull { run ->
                            run.navigationEndpoint?.browseEndpoint?.browseId
                                ?.let { id -> Artist(name = run.text, id = id) }
                                ?: Artist(name = run.text, id = null)
                        }
                        .orEmpty()
                    val duration = renderer.flexColumns
                        .getOrNull(2)
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text?.runs?.firstOrNull()?.text
                        ?.let { durationText ->
                            durationText.split(":").let { parts ->
                                when (parts.size) {
                                    2 -> parts[0].toIntOrNull()?.times(60)?.plus(parts[1].toIntOrNull() ?: 0)
                                    3 -> parts[0].toIntOrNull()?.times(3600)
                                        ?.plus((parts[1].toIntOrNull() ?: 0) * 60)
                                        ?.plus(parts[2].toIntOrNull() ?: 0)
                                    else -> null
                                }
                            }
                        }
                    val thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                    SongItem(
                        id = videoId,
                        title = title,
                        artists = artists,
                        album = null,
                        duration = duration,
                        thumbnail = thumbnail ?: "",
                        explicit = false,
                        endpoint = WatchEndpoint(videoId = videoId, playlistId = "SE"),
                    )
                }
                .orEmpty()
        }

    @JvmInline
    value class SearchFilter(
        val value: String,
    ) {
        companion object {
            val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
            val FILTER_VIDEO = SearchFilter("EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ALBUM = SearchFilter("EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ARTIST = SearchFilter("EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_FEATURED_PLAYLIST = SearchFilter("EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ%3D")
            val FILTER_COMMUNITY_PLAYLIST = SearchFilter("EgeKAQQoAEABagoQAxAEEAoQCRAF")
            val FILTER_PODCAST = SearchFilter("EgWKAQJQAWoOEBEQEBADEAQQChAJEBU%3D")
            val FILTER_EPISODE = SearchFilter("EgWKAQJIAWoOEBEQEBADEAQQChAJEBU%3D")
            val FILTER_PROFILE = SearchFilter("EgWKAQJYAWoOEBEQEBADEAQQChAJEBU%3D")
        }
    }

    @JvmInline
    value class LibraryFilter(
        val value: String,
    ) {
        companion object {
            val FILTER_RECENT_ACTIVITY = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpYnJhcnlfbGFuZGluZxoQZ2dNR0tnUUlCaEFCb0FZQg%3D%3D")
            val FILTER_RECENTLY_PLAYED = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpYnJhcnlfbGFuZGluZxoQZ2dNR0tnUUlCUkFCb0FZQg%3D%3D")
            val FILTER_PLAYLISTS_ALPHABETICAL = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpa2VkX3BsYXlsaXN0cxoQZ2dNR0tnUUlBUkFBb0FZQg%3D%3D")
            val FILTER_PLAYLISTS_RECENTLY_SAVED = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpa2VkX3BsYXlsaXN0cxoQZ2dNR0tnUUlBQkFCb0FZQg%3D%3D")
        }
    }

    const val MAX_GET_QUEUE_SIZE = 1000
    private const val DEFAULT_PLAYLIST_EDIT_BATCH_SIZE = 50

    private val VISITOR_DATA_REGEX = Regex("^Cg[t|s]")
}

private fun SectionListRenderer.Content.libraryItems(): List<YTItem> =
    buildList {
        addAll(
            gridRenderer
                ?.items
                .orEmpty()
                .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) },
        )
        addAll(
            musicCarouselShelfRenderer
                ?.contents
                .orEmpty()
                .mapNotNull(MusicCarouselShelfRenderer.Content::musicTwoRowItemRenderer)
                .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) },
        )
        addAll(
            musicShelfRenderer
                ?.contents
                .orEmpty()
                .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                .mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) },
        )
        addAll(
            musicPlaylistShelfRenderer
                ?.contents
                .orEmpty()
                .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                .mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) },
        )
        itemSectionRenderer?.contents.orEmpty().forEach { content ->
            content.musicResponsiveListItemRenderer
                ?.let { LibraryPage.fromMusicResponsiveListItemRenderer(it) }
                ?.let(::add)
            addAll(
                content.musicShelfRenderer
                    ?.contents
                    .orEmpty()
                    .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                    .mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) },
            )
            addAll(
                content.gridRenderer
                    ?.items
                    .orEmpty()
                    .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                    .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) },
            )
        }
    }

private fun SectionListRenderer.Content.libraryContinuation(): String? =
    gridRenderer?.continuations?.getContinuation()
        ?: musicShelfRenderer?.contents.orEmpty().getContinuation()
        ?: musicShelfRenderer?.continuations?.getContinuation()
        ?: musicPlaylistShelfRenderer?.contents.orEmpty().getContinuation()
        ?: musicPlaylistShelfRenderer?.continuations?.getContinuation()
        ?: itemSectionRenderer?.contents.orEmpty().firstNotNullOfOrNull { content ->
            content.musicShelfRenderer
                ?.contents
                .orEmpty()
                .getContinuation()
                ?: content.musicShelfRenderer?.continuations?.getContinuation()
                ?: content.gridRenderer?.continuations?.getContinuation()
        }

private fun SectionListRenderer.Content.playlistSongContents(): List<MusicShelfRenderer.Content> =
    buildList {
        addAll(musicPlaylistShelfRenderer?.contents.orEmpty())
        addAll(musicShelfRenderer?.contents.orEmpty())
        itemSectionRenderer?.contents.orEmpty().forEach { content ->
            content.musicResponsiveListItemRenderer?.let { renderer ->
                add(
                    MusicShelfRenderer.Content(
                        musicResponsiveListItemRenderer = renderer,
                        continuationItemRenderer = null,
                    ),
                )
            }
            addAll(content.musicShelfRenderer?.contents.orEmpty())
        }
    }

private fun SectionListRenderer.Content.playlistSongContinuation(): String? =
    musicPlaylistShelfRenderer?.let { shelf ->
        shelf.contents.getContinuation() ?: shelf.continuations?.getContinuation()
    } ?: musicShelfRenderer?.let { shelf ->
        shelf.contents.orEmpty().getContinuation() ?: shelf.continuations?.getContinuation()
    } ?: itemSectionRenderer?.contents.orEmpty().firstNotNullOfOrNull { content ->
        content.musicShelfRenderer?.let { shelf ->
            shelf.contents.orEmpty().getContinuation() ?: shelf.continuations?.getContinuation()
        }
    }

internal fun playlistContinuationPageFromResponse(
    response: BrowseResponse,
    playlistId: String? = null,
): PlaylistContinuationPage {
    val appendedContents =
        response.onResponseReceivedActions
            ?.firstOrNull()
            ?.appendContinuationItemsAction
            ?.continuationItems
            .orEmpty()

    val candidates =
        listOf(
            PlaylistContinuationCandidate(
                contents =
                    buildList {
                        response.continuationContents
                            ?.sectionListContinuation
                            ?.contents
                            .orEmpty()
                            .forEach { sectionContent ->
                                addAll(sectionContent.playlistSongContents())
                            }
                        addAll(appendedContents)
                    },
                continuation =
                    response.continuationContents
                        ?.sectionListContinuation
                        ?.continuations
                        ?.getContinuation()
                        ?: appendedContents.getContinuation(),
            ),
            PlaylistContinuationCandidate(
                contents =
                    response.continuationContents
                        ?.musicPlaylistShelfContinuation
                        ?.contents
                        .orEmpty(),
                continuation =
                    response.continuationContents
                        ?.musicPlaylistShelfContinuation
                        ?.continuations
                        ?.getContinuation(),
            ),
            PlaylistContinuationCandidate(
                contents =
                    response.continuationContents
                        ?.musicShelfContinuation
                        ?.contents
                        .orEmpty(),
                continuation =
                    response.continuationContents
                        ?.musicShelfContinuation
                        ?.continuations
                        ?.getContinuation(),
            ),
            PlaylistContinuationCandidate(
                contents = appendedContents,
                continuation = appendedContents.getContinuation(),
            ),
        ).map { candidate ->
            candidate.copy(
                songs =
                    candidate.contents
                        .mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                        .mapNotNull { renderer ->
                            PlaylistPage.fromMusicResponsiveListItemRenderer(renderer, playlistId)
                        }.distinctByPlaylistEntry(),
            )
        }

    val selectedCandidate =
        candidates.firstOrNull { it.songs.isNotEmpty() }
            ?: candidates.firstOrNull { it.contents.isNotEmpty() }

    return PlaylistContinuationPage(
        songs = selectedCandidate?.songs.orEmpty(),
        continuation = selectedCandidate?.continuation?.takeUnless(String::isBlank),
    )
}

private data class PlaylistContinuationCandidate(
    val contents: List<MusicShelfRenderer.Content>,
    val continuation: String?,
    val songs: List<SongItem> = emptyList(),
)
