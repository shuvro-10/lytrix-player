@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import com.musicplayer.lytrix.ui.loadArchiveToonData
import com.musicplayer.lytrix.ui.loadExploreMoods
import com.musicplayer.lytrix.ui.setStickyVideoModePref
import com.musicplayer.lytrix.ui.setVideoPreloadEnabled

import com.musicplayer.lytrix.ui.isUserPremium
import com.musicplayer.lytrix.ui.MetrolistSegmentedSettingsRow
import com.musicplayer.lytrix.ui.MetrolistSettingsEntry
import com.musicplayer.lytrix.ui.MetrolistSettingsSearchBar
import com.musicplayer.lytrix.ui.MetrolistSettingsSection
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.PremiumActivationDialog

import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.car.AndroidAutoSettings
import com.musicplayer.lytrix.car.AutomotivePinnedPlaylist
import com.musicplayer.lytrix.car.AutomotivePlaylistSource
import com.musicplayer.lytrix.innertube.utils.parseCookieString
import com.musicplayer.lytrix.service.SponsorBlockManager
import com.musicplayer.lytrix.spotify.SpotifyPreferencesManager
import com.musicplayer.lytrix.ui.screens.settings.ExpressiveSwitch
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreen
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenGroup
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenItem
import com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.ArrowUp
import compose.icons.tablericons.ArrowDown
import compose.icons.tablericons.Ban
import compose.icons.tablericons.Bell
import compose.icons.tablericons.Bolt
import compose.icons.tablericons.BrandSpotify
import compose.icons.tablericons.BrandYoutube
import compose.icons.tablericons.Car
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.CloudUpload
import compose.icons.tablericons.Copy
import compose.icons.tablericons.Cut
import compose.icons.tablericons.Download
import compose.icons.tablericons.Home
import compose.icons.tablericons.Key
import compose.icons.tablericons.Language
import compose.icons.tablericons.List
import compose.icons.tablericons.Login
import compose.icons.tablericons.Music
import compose.icons.tablericons.Palette
import compose.icons.tablericons.PlayerSkipForward
import compose.icons.tablericons.Playlist
import compose.icons.tablericons.Refresh
import compose.icons.tablericons.Search
import compose.icons.tablericons.Settings
import compose.icons.tablericons.Shield
import compose.icons.tablericons.User
import compose.icons.tablericons.Users
import compose.icons.tablericons.Video
import kotlinx.coroutines.launch

enum class OnlineSettingsSubPage {
    YOUTUBE,
    SPOTIFY,
    STREAMING,
    RELEASES_DOWNLOADS,
    CUSTOMIZE_HOME,
}

@Composable
fun OnlineSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToPrivacySettings: () -> Unit = {},
    onNavigateToSpotifyLogin: () -> Unit = {},
    onNavigateToArtworkSettings: () -> Unit = {},
    onNavigateToMainSettings: (() -> Unit)? = null,
    onSwitchChannel: () -> Unit = {},
    initialSubPage: OnlineSettingsSubPage? = null,
    playerViewModel: PlayerViewModel? = null,
) {
    var activeSubPage by rememberSaveable(initialSubPage) { mutableStateOf(initialSubPage) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val handleSubPageBack: () -> Unit = {
        if (initialSubPage != null || activeSubPage == null) {
            onNavigateBack()
        } else {
            activeSubPage = null
        }
    }

    BackHandler {
        handleSubPageBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onlineAppPrefs = remember { context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE) }
    val downloadPrefs = remember { context.getSharedPreferences("download_settings", Context.MODE_PRIVATE) }

    var showPremiumDialog by remember { mutableStateOf(false) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showSpotifyLogoutDialog by remember { mutableStateOf(false) }
    var showSponsorBlockCategoriesDialog by remember { mutableStateOf(false) }
    var showNewReleasesDialog by remember { mutableStateOf(false) }
    val playbackLocaleCfg by com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.observe(context).collectAsState()
    var showContentLanguageDialog by remember { mutableStateOf(false) }
    var showContentCountryDialog by remember { mutableStateOf(false) }

    var autoExportToStorage by remember {
        mutableStateOf(downloadPrefs.getBoolean("auto_export_to_storage", false))
    }
    var preloadNextStream by remember {
        mutableStateOf(onlineAppPrefs.getBoolean("preload_next_stream", true))
    }
    var videoBackgroundPreload by remember {
        mutableStateOf(onlineAppPrefs.getBoolean("video_background_preload", true))
    }
    var stickyVideoMode by remember {
        mutableStateOf(onlineAppPrefs.getBoolean("sticky_video_mode", true))
    }
    var sponsorBlockEnabled by remember {
        mutableStateOf(onlineAppPrefs.getBoolean("sponsorblock_enabled", false))
    }
    var sponsorBlockShowToast by remember {
        mutableStateOf(onlineAppPrefs.getBoolean("sponsorblock_show_toast", false))
    }
    var sponsorBlockCategoriesRaw by remember {
        mutableStateOf(
            onlineAppPrefs.getString("sponsorblock_categories", SponsorBlockManager.DEFAULT_CATEGORIES)
                ?: SponsorBlockManager.DEFAULT_CATEGORIES
        )
    }
    var newReleaseAlertsEnabled by remember {
        mutableStateOf(com.musicplayer.lytrix.sync.NewReleaseChecker.isEnabled(context))
    }

    val prefManager = remember { YoutubePreferencesManager(context) }
    val spotifyPrefManager = remember { SpotifyPreferencesManager.getInstance(context) }

    val isSpotifyLoggedIn by spotifyPrefManager.isLoggedIn.collectAsState(initial = false)
    val spotifyUseEnabled by spotifyPrefManager.useSpotify.collectAsState(initial = true)
    val spotifyAccountName by spotifyPrefManager.accountName.collectAsState(initial = "")
    val spotifyAvatarUrl by spotifyPrefManager.accountAvatarUrl.collectAsState(initial = "")
    val spotifyLyricsEnabled by spotifyPrefManager.lyricsEnabled.collectAsState(initial = false)
    val spotifyPlaylistsEnabled by spotifyPrefManager.playlistsEnabled.collectAsState(initial = true)
    val spotifyHomeEnabled by spotifyPrefManager.homeEnabled.collectAsState(initial = true)
    val spotifyLikesPushEnabled by spotifyPrefManager.likesPushEnabled.collectAsState(initial = false)
    val spotifyLikesPullEnabled by spotifyPrefManager.likesPullEnabled.collectAsState(initial = false)
    val spotifyLikesToYtEnabled by spotifyPrefManager.likesToYtEnabled.collectAsState(initial = true)
    val spotifyLastLikesSyncAt by spotifyPrefManager.lastLikesSyncAt.collectAsState(initial = 0L)
    val spotifyRowOrder by spotifyPrefManager.exploreRowOrder.collectAsState(initial = emptyList())
    val spotifyHiddenRows by spotifyPrefManager.exploreHiddenRows.collectAsState(initial = emptySet())

    val cookieState by prefManager.cookie.collectAsState(initial = "")
    val visitorDataState by prefManager.visitorData.collectAsState(initial = "")
    val dataSyncIdState by prefManager.dataSyncId.collectAsState(initial = "")
    val authUserState by prefManager.authUser.collectAsState(initial = "")
    val accountNameState by prefManager.accountName.collectAsState(initial = "")
    val useLoginForBrowseState by prefManager.useLoginForBrowse.collectAsState(initial = true)
    val ytmSyncState by prefManager.ytmSync.collectAsState(initial = true)
    val accountEmailState by prefManager.accountEmail.collectAsState(initial = "")
    val accountChannelHandleState by prefManager.accountChannelHandle.collectAsState(initial = "")
    val accountAvatarUrlState by prefManager.accountAvatarUrl.collectAsState(initial = "")
    val isLoggedIn = remember(cookieState) {
        cookieState.isNotBlank() && "SAPISID" in parseCookieString(cookieState)
    }

    LaunchedEffect(isLoggedIn, activeSubPage) {
        if (isLoggedIn && (accountAvatarUrlState.isBlank() || accountNameState.isBlank())) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val info = com.musicplayer.lytrix.innertube.YouTube.accountInfo().getOrNull()
                    val channel = if (info == null) {
                        com.musicplayer.lytrix.innertube.YouTube.accountChannels().getOrNull()
                            ?.firstOrNull { it.isSelected }
                    } else null
                    prefManager.updateAccountProfile(
                        accountName = info?.name?.takeIf { it.isNotBlank() } ?: channel?.name,
                        accountEmail = info?.email,
                        accountChannelHandle = info?.channelHandle ?: channel?.channelHandle,
                        accountAvatarUrl = info?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: channel?.thumbnailUrl,
                    )
                }
            }
        }
    }

    LaunchedEffect(isSpotifyLoggedIn, spotifyUseEnabled, activeSubPage) {
        if (isSpotifyLoggedIn && spotifyUseEnabled && (spotifyAccountName.isBlank() || spotifyAvatarUrl.isBlank())) {
            runCatching { com.musicplayer.lytrix.spotify.SpotifyRepository.fetchAndSaveUserProfile(context) }
        }
    }

    val isPureBlack = com.musicplayer.lytrix.ui.theme.LocalIsPureBlack.current
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val bgColor = if (isPureBlack && isDark) Color.Black else MaterialTheme.colorScheme.background
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current

    val isPrem = isUserPremium(context)

    when (activeSubPage) {
        OnlineSettingsSubPage.YOUTUBE -> {
            YouTubeAccountSubPage(
                isLoggedIn = isLoggedIn,
                accountName = accountNameState,
                accountSubtitle = accountEmailState.ifBlank { accountChannelHandleState },
                avatarUrl = accountAvatarUrlState,
                useLoginForBrowse = useLoginForBrowseState,
                ytmSync = ytmSyncState,
                onBack = handleSubPageBack,
                onLogin = onNavigateToLogin,
                onSwitchChannel = onSwitchChannel,
                onEditToken = { showTokenDialog = true },
                onLogout = { showLogoutDialog = true },
                onUseLoginForBrowseChange = { scope.launch { prefManager.setUseLoginForBrowse(it) } },
                onYtmSyncChange = { scope.launch { prefManager.setYtmSync(it) } },
            )
        }

        OnlineSettingsSubPage.SPOTIFY -> {
            SpotifySubPage(
                isLoggedIn = isSpotifyLoggedIn,
                useSpotify = spotifyUseEnabled,
                accountName = spotifyAccountName,
                avatarUrl = spotifyAvatarUrl,
                lyricsEnabled = spotifyLyricsEnabled,
                playlistsEnabled = spotifyPlaylistsEnabled,
                homeEnabled = spotifyHomeEnabled,
                likesPushEnabled = spotifyLikesPushEnabled,
                likesPullEnabled = spotifyLikesPullEnabled,
                likesToYtEnabled = spotifyLikesToYtEnabled,
                lastLikesSyncAt = spotifyLastLikesSyncAt,
                rowOrder = spotifyRowOrder,
                hiddenRows = spotifyHiddenRows,
                onBack = handleSubPageBack,
                onLogin = onNavigateToSpotifyLogin,
                onDisconnect = { showSpotifyLogoutDialog = true },
                onUseSpotifyChange = { scope.launch { spotifyPrefManager.setUseSpotify(it) } },
                onLyricsChange = { scope.launch { spotifyPrefManager.setLyricsEnabled(it) } },
                onPlaylistsChange = { scope.launch { spotifyPrefManager.setPlaylistsEnabled(it) } },
                onHomeChange = { scope.launch { spotifyPrefManager.setHomeEnabled(it) } },
                onLikesPushChange = { scope.launch { spotifyPrefManager.setLikesPushEnabled(it) } },
                onLikesPullChange = { enabled ->
                    scope.launch {
                        spotifyPrefManager.setLikesPullEnabled(enabled)
                        if (enabled) com.musicplayer.lytrix.spotify.SpotifyRepository.syncLikesTwoWay(context)
                    }
                },
                onLikesToYtChange = { enabled ->
                    scope.launch {
                        spotifyPrefManager.setLikesToYtEnabled(enabled)
                        if (enabled) com.musicplayer.lytrix.spotify.SpotifyRepository.syncLikesTwoWay(context)
                    }
                },
                onRowPrefsChange = { order, hidden ->
                    scope.launch { spotifyPrefManager.setExploreRowPrefs(order, hidden) }
                },
            )
        }

        OnlineSettingsSubPage.STREAMING -> {
            StreamingSponsorBlockSubPage(
                preloadNextStream = preloadNextStream,
                videoBackgroundPreload = videoBackgroundPreload,
                stickyVideoMode = stickyVideoMode,
                sponsorBlockEnabled = sponsorBlockEnabled,
                sponsorBlockShowToast = sponsorBlockShowToast,
                selectedCategoryCount = SponsorBlockManager.parseCategories(sponsorBlockCategoriesRaw).size,
                onBack = handleSubPageBack,
                onPreloadNextChange = {
                    preloadNextStream = it
                    onlineAppPrefs.edit().putBoolean("preload_next_stream", it).apply()
                },
                onVideoPreloadChange = {
                    videoBackgroundPreload = it
                    onlineAppPrefs.edit().putBoolean("video_background_preload", it).apply()
                    PlayerViewModel.activeInstance?.setVideoPreloadEnabled(context, it)
                },
                onStickyVideoModeChange = {
                    stickyVideoMode = it
                    onlineAppPrefs.edit().putBoolean("sticky_video_mode", it).apply()
                    PlayerViewModel.activeInstance?.setStickyVideoModePref(it)
                },
                onSponsorBlockChange = {
                    sponsorBlockEnabled = it
                    onlineAppPrefs.edit().putBoolean("sponsorblock_enabled", it).apply()
                },
                onSponsorToastChange = {
                    sponsorBlockShowToast = it
                    onlineAppPrefs.edit().putBoolean("sponsorblock_show_toast", it).apply()
                },
                onOpenCategories = { showSponsorBlockCategoriesDialog = true },
            )
        }

        OnlineSettingsSubPage.CUSTOMIZE_HOME -> {
            CustomizeHomeExploreSubPage(
                playerViewModel = playerViewModel,
                onBack = handleSubPageBack,
            )
        }

        OnlineSettingsSubPage.RELEASES_DOWNLOADS -> {
            ReleasesDownloadsSubPage(
                newReleaseAlertsEnabled = newReleaseAlertsEnabled,
                autoExportToStorage = autoExportToStorage,
                onBack = handleSubPageBack,
                onReleaseAlertsChange = {
                    newReleaseAlertsEnabled = it
                    com.musicplayer.lytrix.sync.NewReleaseChecker.setEnabled(context, it)
                    if (it) {
                        scope.launch {
                            com.musicplayer.lytrix.sync.NewReleaseChecker.checkForNewReleases(context, pushNotification = false)
                        }
                    }
                },
                onOpenReleasesFeed = { showNewReleasesDialog = true },
                onAutoExportChange = {
                    autoExportToStorage = it
                    downloadPrefs.edit().putBoolean("auto_export_to_storage", it).apply()
                },
            )
        }

        null -> {
            val streamingSummary = buildList {
                if (preloadNextStream) add("Preloader On")
                if (videoBackgroundPreload) add("Video Buffer")
                if (sponsorBlockEnabled) add("SponsorBlock")
            }.joinToString(" • ").ifEmpty { "Preloading & SponsorBlock" }

            val alertsDownloadsSummary = buildList {
                add(if (newReleaseAlertsEnabled) "Release alerts on" else "Release alerts off")
                if (autoExportToStorage) add("Auto export MP3")
            }.joinToString(" • ")

            val sectionConfig by com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences.observe(context).collectAsState()
            val customizeSummary = if (sectionConfig.hiddenCount() == 0) {
                "All Home & Explore sections visible"
            } else {
                "${sectionConfig.hiddenCount()} section(s) hidden"
            }

            val sections = remember(
                isLoggedIn,
                accountNameState,
                isSpotifyLoggedIn,
                spotifyAccountName,
                streamingSummary,
                alertsDownloadsSummary,
                customizeSummary,
                isPrem,
                onNavigateToArtworkSettings,
                onNavigateToAiSettings,
                onNavigateToPrivacySettings,
                onNavigateToMainSettings,
            ) {
                buildList {
                    add(
                        MetrolistSettingsSection(
                            title = "Accounts & Integrations",
                            items = listOf(
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.BrandYoutube,
                                    title = "YouTube Account",
                                    subtitle = if (isLoggedIn) {
                                        "${accountNameState.ifBlank { "Signed in" }} • Sync & token"
                                    } else {
                                        "Login, paste cookie token & library sync"
                                    },
                                    keywords = "youtube account login token cookie sapisid logout sync more content",
                                    tint = Color(0xFFFF4E45),
                                    onClick = { activeSubPage = OnlineSettingsSubPage.YOUTUBE },
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.BrandSpotify,
                                    title = "Spotify Integration",
                                    subtitle = if (isSpotifyLoggedIn) {
                                        "${spotifyAccountName.ifBlank { "Connected" }} • Lyrics & playlists"
                                    } else {
                                        "Connect for Spotify Lyrics, Canvas & Playlists"
                                    },
                                    keywords = "spotify login sp_dc lyrics canvas playlists connect",
                                    tint = Color(0xFF1DB954),
                                    onClick = { activeSubPage = OnlineSettingsSubPage.SPOTIFY },
                                ),
                            ),
                        )
                    )
                    add(
                        MetrolistSettingsSection(
                            title = "Streaming & Playback",
                            items = listOf(
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Bolt,
                                    title = "Streaming & SponsorBlock",
                                    subtitle = streamingSummary,
                                    keywords = "next stream preloader video buffer preload sponsorblock auto skip intro outro toast categories",
                                    onClick = { activeSubPage = OnlineSettingsSubPage.STREAMING },
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Language,
                                    title = "Content language",
                                    subtitle = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.languageLabel(playbackLocaleCfg.contentLanguage),
                                    keywords = "content language locale hl youtube music home explore charts",
                                    onClick = { showContentLanguageDialog = true },
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Home,
                                    title = "Content country",
                                    subtitle = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.countryLabel(playbackLocaleCfg.contentCountry),
                                    keywords = "content country region locale gl youtube music home explore charts",
                                    onClick = { showContentCountryDialog = true },
                                ),
                            ),
                        )
                    )
                    add(
                        MetrolistSettingsSection(
                            title = "Content, Visuals & AI",
                            items = listOf(
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Palette,
                                    title = "Artwork & Canvas",
                                    subtitle = "Animated covers, Spotify Canvas & artist visuals",
                                    keywords = "artwork canvas animated cover itunes spotify apple video",
                                    onClick = onNavigateToArtworkSettings,
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Language,
                                    title = "Lyrics & Translation",
                                    subtitle = "Display, romanization, providers & AI translation",
                                    keywords = "ai lyrics translation gemini language romanize font align blur",
                                    onClick = onNavigateToAiSettings,
                                ),
                            ),
                        )
                    )
                    add(
                        MetrolistSettingsSection(
                            title = "Releases, Export & Privacy",
                            items = listOf(
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Bell,
                                    title = "Releases & Auto-Export",
                                    subtitle = alertsDownloadsSummary,
                                    keywords = "release alerts subscribed artists feed download auto export mp3 id3",
                                    onClick = { activeSubPage = OnlineSettingsSubPage.RELEASES_DOWNLOADS },
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Home,
                                    title = "Customize Home & Explore",
                                    subtitle = customizeSummary,
                                    keywords = "customize home explore sections hide show speed dial atmosphere mixes community",
                                    onClick = { activeSubPage = OnlineSettingsSubPage.CUSTOMIZE_HOME },
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Shield,
                                    title = "Privacy",
                                    subtitle = "Online & local history, not interested & diagnostics",
                                    keywords = "privacy pause clear search listen video history online local",
                                    onClick = onNavigateToPrivacySettings,
                                ),
                            ),
                        )
                    )
                    if (onNavigateToMainSettings != null) {
                        add(
                            MetrolistSettingsSection(
                                title = "General App Settings",
                                items = listOf(
                                    MetrolistSettingsEntry(
                                        icon = TablerIcons.Settings,
                                        title = "App & Player Settings",
                                        subtitle = "Themes, Now Playing, Statistics, Backup & Preferences",
                                        keywords = "main settings theme now playing statistics playtime backup equalizer about",
                                        onClick = onNavigateToMainSettings,
                                    ),
                                ),
                            )
                        )
                    }
                }
            }

            val deepIndex = remember(onNavigateToSpotifyLogin, onNavigateToLogin, onNavigateToArtworkSettings, onNavigateToAiSettings, onNavigateToPrivacySettings) {
                listOf(
                    MetrolistSettingsEntry(TablerIcons.Login, "YouTube Login & Cookie Token", "YouTube Account • Sign in or edit SAPISID token", "youtube login cookie sapisid token", onClick = { activeSubPage = OnlineSettingsSubPage.YOUTUBE }),
                    MetrolistSettingsEntry(TablerIcons.Refresh, "More content & Auto-sync", "YouTube Account • Personalized browse & library sync", "more content auto sync youtube", onClick = { activeSubPage = OnlineSettingsSubPage.YOUTUBE }),
                    MetrolistSettingsEntry(TablerIcons.Music, "Enable Spotify Lyrics & Playlists", "Spotify Integration • Synced lyrics & Discover playlists", "spotify lyrics playlists discover sp_dc", onClick = { activeSubPage = OnlineSettingsSubPage.SPOTIFY }),
                    MetrolistSettingsEntry(TablerIcons.PlayerSkipForward, "Next Stream Preloader", "Streaming & SponsorBlock • Instant gapless skips", "preloader next stream gapless youtube", onClick = { activeSubPage = OnlineSettingsSubPage.STREAMING }),
                    MetrolistSettingsEntry(TablerIcons.Video, "Smart Video Pre-loading", "Streaming & SponsorBlock • Background video stream buffer", "smart video preload buffer zero lag", onClick = { activeSubPage = OnlineSettingsSubPage.STREAMING }),
                    MetrolistSettingsEntry(TablerIcons.Cut, "SponsorBlock Auto-Skip & Categories", "Streaming & SponsorBlock • Skip sponsors, intros & outros", "sponsorblock skip toast intro outro categories", onClick = { activeSubPage = OnlineSettingsSubPage.STREAMING }),
                    MetrolistSettingsEntry(TablerIcons.Bell, "Artist New Release Alerts & Feed", "Releases & Auto-Export • Notify when artists drop music", "artist new release alerts feed notify", onClick = { activeSubPage = OnlineSettingsSubPage.RELEASES_DOWNLOADS }),
                    MetrolistSettingsEntry(TablerIcons.Download, "Auto Export to Music/Lytrix", "Releases & Auto-Export • Save ID3-tagged MP3 automatically", "auto export storage mp3 id3 download", onClick = { activeSubPage = OnlineSettingsSubPage.RELEASES_DOWNLOADS }),
                    MetrolistSettingsEntry(TablerIcons.Home, "Customize Home & Explore", "Show/hide sections & reorder Speed dial", "customize home explore sections hide show speed dial reorder atmosphere mixes community", onClick = { activeSubPage = OnlineSettingsSubPage.CUSTOMIZE_HOME }),
                    MetrolistSettingsEntry(TablerIcons.Language, "Content language", "Preferred language for YouTube Music results", "content language locale hl youtube music", onClick = { showContentLanguageDialog = true }),
                    MetrolistSettingsEntry(TablerIcons.Home, "Content country", "Region for Home, Explore & Charts", "content country region locale gl youtube charts", onClick = { showContentCountryDialog = true }),
                    MetrolistSettingsEntry(TablerIcons.Home, "Reorder pinned Speed dial", "Customize Home & Explore • Move pinned tiles up or down", "speed dial reorder pin order arrange explore", onClick = { activeSubPage = OnlineSettingsSubPage.CUSTOMIZE_HOME }),
                )
            }

            val filteredSections = remember(sections, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) sections
                else sections.mapNotNull { sec ->
                    val matched = sec.items.filter { item ->
                        item.title.lowercase().contains(q) ||
                            item.subtitle.lowercase().contains(q) ||
                            item.keywords.lowercase().contains(q)
                    }
                    if (matched.isEmpty()) null else sec.copy(items = matched)
                }
            }

            val matchedDeep = remember(deepIndex, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) emptyList()
                else deepIndex.filter { item ->
                    item.title.lowercase().contains(q) ||
                        item.subtitle.lowercase().contains(q) ||
                        item.keywords.lowercase().contains(q)
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Online Settings",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) {
                                Icon(
                                    imageVector = TablerIcons.ArrowLeft,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = bgColor,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    )
                },
                containerColor = bgColor,
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
                ) {
                    item(key = "online_search_bar") {
                        MetrolistSettingsSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    if (searchQuery.isNotBlank()) {
                        if (filteredSections.isEmpty() && matchedDeep.isEmpty()) {
                            item(key = "online_search_empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Text(
                                        text = "No matching online settings",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Try \"Spotify\", \"SponsorBlock\", \"Preloader\", or \"Export\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            if (matchedDeep.isNotEmpty()) {
                                item(key = "online_deep_header") {
                                    Text(
                                        text = "In-page controls",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 16.dp, end = 32.dp, top = 10.dp, bottom = 10.dp),
                                    )
                                }
                                items(
                                    count = matchedDeep.size,
                                    key = { idx -> "online_deep_${matchedDeep[idx].title}_$idx" },
                                ) { index ->
                                    val entry = matchedDeep[index]
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = if (index == matchedDeep.lastIndex) 0.dp else 4.dp),
                                    ) {
                                        MetrolistSegmentedSettingsRow(
                                            item = entry,
                                            isFirst = index == 0,
                                            isLast = index == matchedDeep.lastIndex,
                                            highlightQuery = searchQuery,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    filteredSections.forEach { section ->
                        item(key = "online_hdr_${section.title}") {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, end = 32.dp, top = 18.dp, bottom = 10.dp),
                            )
                        }
                        items(
                            count = section.items.size,
                            key = { idx -> "online_item_${section.title}_${section.items[idx].title}" },
                        ) { index ->
                            val entry = section.items[index]
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = if (index == section.items.lastIndex) 0.dp else 4.dp),
                            ) {
                                MetrolistSegmentedSettingsRow(
                                    item = entry,
                                    isFirst = index == 0,
                                    isLast = index == section.items.lastIndex,
                                    highlightQuery = searchQuery,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout?") },
            text = { Text("Are you sure you want to logout from your YouTube account?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val oldAccountKey = prefManager.currentAccountKey()
                            com.musicplayer.lytrix.sync.YoutubeSyncManager.clearYtmSyncData(
                                context = context,
                                clearQueuesForAccount = oldAccountKey,
                            )
                            prefManager.clearAuthData()
                            com.musicplayer.lytrix.innertube.YouTube.authState =
                                com.musicplayer.lytrix.innertube.PlaybackAuthState.EMPTY
                            runCatching {
                                val cm = android.webkit.CookieManager.getInstance()
                                listOf(
                                    "https://www.youtube.com",
                                    "https://music.youtube.com",
                                    "https://accounts.google.com",
                                    "https://google.com",
                                ).forEach { origin ->
                                    cm.getCookie(origin)?.split(";")?.forEach { rawCookie ->
                                        val name = rawCookie.substringBefore("=").trim()
                                        if (name.isNotBlank()) {
                                            val domain = if (origin.contains("youtube.com")) ".youtube.com" else ".google.com"
                                            cm.setCookie(origin, "$name=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Domain=$domain")
                                            cm.setCookie(origin, "$name=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/")
                                        }
                                    }
                                }
                                cm.flush()
                            }
                            com.musicplayer.lytrix.ui.PlayerViewModel.activeInstance?.refreshExploreYtMusic()
                            showLogoutDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Logout") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showSpotifyLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showSpotifyLogoutDialog = false },
            title = { Text("Disconnect Spotify?") },
            text = { Text("Are you sure you want to disconnect your Spotify account?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            spotifyPrefManager.clearAuthData()
                            showSpotifyLogoutDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Disconnect") }
            },
            dismissButton = {
                TextButton(onClick = { showSpotifyLogoutDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showTokenDialog) {
        var tokenText by remember { mutableStateOf("") }
        LaunchedEffect(cookieState) {
            tokenText = buildString {
                appendLine("***INNERTUBE COOKIE*** =$cookieState")
                appendLine("***VISITOR DATA*** =$visitorDataState")
                appendLine("***DATASYNC ID*** =$dataSyncIdState")
                appendLine("***AUTH USER*** =$authUserState")
                appendLine("***ACCOUNT NAME*** =$accountNameState")
                appendLine("***ACCOUNT EMAIL*** =$accountEmailState")
                append("***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandleState")
            }
        }
        val cookieLine = tokenText.lines().find { it.startsWith("***INNERTUBE COOKIE*** =") }
        val cookieValue = cookieLine?.substringAfter("***INNERTUBE COOKIE*** =")?.trim() ?: ""
        val isValid = cookieValue.isNotEmpty() && "SAPISID" in parseCookieString(cookieValue)
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text("Login with Token") },
            text = {
                Column {
                    Text(
                        "Fill in the fields with your YouTube session data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tokenText,
                        onValueChange = { tokenText = it },
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        maxLines = 20,
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                    )
                    if (!isValid && cookieValue.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("⚠️ Cookie must contain SAPISID", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        var cookie = ""
                        var visitorDataValue = ""
                        var dataSyncIdValue = ""
                        var authUserValue = "0"
                        var accountNameValue = ""
                        var accountEmailValue = ""
                        var accountChannelHandleValue = ""
                        tokenText.lines().forEach { rawLine ->
                            val line = rawLine.trim()
                            when {
                                line.startsWith("***INNERTUBE COOKIE*** =") -> cookie = line.substringAfter("***INNERTUBE COOKIE*** =").trim()
                                line.startsWith("***VISITOR DATA*** =") -> visitorDataValue = line.substringAfter("***VISITOR DATA*** =").trim()
                                line.startsWith("***DATASYNC ID*** =") -> dataSyncIdValue = line.substringAfter("***DATASYNC ID*** =").trim()
                                line.startsWith("***AUTH USER*** =") -> authUserValue = line.substringAfter("***AUTH USER*** =").trim().ifBlank { "0" }
                                line.startsWith("***ACCOUNT NAME*** =") -> accountNameValue = line.substringAfter("***ACCOUNT NAME*** =").trim()
                                line.startsWith("***ACCOUNT EMAIL*** =") -> accountEmailValue = line.substringAfter("***ACCOUNT EMAIL*** =").trim()
                                line.startsWith("***ACCOUNT CHANNEL HANDLE*** =") -> accountChannelHandleValue = line.substringAfter("***ACCOUNT CHANNEL HANDLE*** =").trim()
                            }
                        }
                        scope.launch {
                            prefManager.saveAuthData(
                                cookie = cookie,
                                visitorData = visitorDataValue,
                                dataSyncId = dataSyncIdValue,
                                authUser = authUserValue,
                                accountName = accountNameValue,
                                accountEmail = accountEmailValue,
                                accountChannelHandle = accountChannelHandleValue,
                            )
                            com.musicplayer.lytrix.innertube.YouTube.authState =
                                com.musicplayer.lytrix.innertube.PlaybackAuthState(
                                    cookie = cookie,
                                    visitorData = visitorDataValue,
                                    dataSyncId = dataSyncIdValue,
                                    authUser = authUserValue,
                                )
                            showTokenDialog = false
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching {
                                    val info = com.musicplayer.lytrix.innertube.YouTube.accountInfo().getOrNull()
                                    val channel = if (info == null) {
                                        com.musicplayer.lytrix.innertube.YouTube.accountChannels().getOrNull()
                                            ?.firstOrNull { it.isSelected }
                                    } else null
                                    prefManager.updateAccountProfile(
                                        accountName = info?.name?.takeIf { it.isNotBlank() } ?: channel?.name,
                                        accountEmail = info?.email,
                                        accountChannelHandle = info?.channelHandle ?: channel?.channelHandle,
                                        accountAvatarUrl = info?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: channel?.thumbnailUrl,
                                    )
                                }
                            }
                            com.musicplayer.lytrix.ui.PlayerViewModel.activeInstance?.refreshExploreYtMusic()
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showContentLanguageDialog) {
        SearchableLocalePickerDialog(
            title = "Content language",
            choices = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.contentLanguageChoices,
            selectedCode = playbackLocaleCfg.contentLanguage,
            onSelect = { code ->
                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setContentLanguage(context, code)
                playerViewModel?.let { vm ->
                    vm.loadArchiveToonData()
                    vm.loadExploreMoods()
                }
                showContentLanguageDialog = false
                Toast.makeText(context, "Content language updated — refreshing YouTube Music", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showContentLanguageDialog = false },
        )
    }

    if (showContentCountryDialog) {
        SearchableLocalePickerDialog(
            title = "Content country",
            choices = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.contentCountryChoices,
            selectedCode = playbackLocaleCfg.contentCountry,
            onSelect = { code ->
                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setContentCountry(context, code)
                playerViewModel?.let { vm ->
                    vm.loadArchiveToonData()
                    vm.loadExploreMoods()
                }
                showContentCountryDialog = false
                Toast.makeText(context, "Content country updated — refreshing YouTube Music", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showContentCountryDialog = false },
        )
    }

    if (showSponsorBlockCategoriesDialog) {
        val selectedSet = SponsorBlockManager.parseCategories(sponsorBlockCategoriesRaw)
        AlertDialog(
            onDismissRequest = { showSponsorBlockCategoriesDialog = false },
            title = { Text("SponsorBlock Categories", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    SponsorBlockManager.ALL_CATEGORIES.forEach { category ->
                        val checked = category in selectedSet
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = if (checked) selectedSet - category else selectedSet + category
                                    val encoded = updated.joinToString(",")
                                    sponsorBlockCategoriesRaw = encoded
                                    onlineAppPrefs.edit().putString("sponsorblock_categories", encoded).apply()
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    val updated = if (checked) selectedSet - category else selectedSet + category
                                    val encoded = updated.joinToString(",")
                                    sponsorBlockCategoriesRaw = encoded
                                    onlineAppPrefs.edit().putString("sponsorblock_categories", encoded).apply()
                                },
                            )
                            Text(
                                text = SponsorBlockManager.categoryDisplayName(category),
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSponsorBlockCategoriesDialog = false }) { Text("Done") }
            },
        )
    }

    if (showPremiumDialog) {
        PremiumActivationDialog(
            accentColor = accentColor,
            onDismiss = { showPremiumDialog = false },
            onSuccess = { showPremiumDialog = false },
        )
    }

    if (showNewReleasesDialog) {
        com.musicplayer.lytrix.ui.component.NewReleasesDialog(
            accentColor = accentColor,
            onDismiss = { showNewReleasesDialog = false },
        )
    }
}

@Composable
private fun YouTubeAccountSubPage(
    isLoggedIn: Boolean,
    accountName: String,
    accountSubtitle: String,
    avatarUrl: String,
    useLoginForBrowse: Boolean,
    ytmSync: Boolean,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSwitchChannel: () -> Unit,
    onEditToken: () -> Unit,
    onLogout: () -> Unit,
    onUseLoginForBrowseChange: (Boolean) -> Unit,
    onYtmSyncChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSyncing by com.musicplayer.lytrix.sync.YoutubeSyncManager.isSyncing.collectAsState()
    val syncVersion by com.musicplayer.lytrix.sync.YoutubeSyncManager.syncVersion.collectAsState()
    val lastSyncedAtMs by com.musicplayer.lytrix.sync.YtmSyncState.lastSyncedAtMs.collectAsState()
    val preLoginSummary = remember(syncVersion, isLoggedIn) {
        if (isLoggedIn) com.musicplayer.lytrix.sync.YtmPreLoginMigration.summarize(context)
        else com.musicplayer.lytrix.sync.PreLoginUnsyncedSummary()
    }
    var showPreLoginDialog by remember { mutableStateOf(false) }
    var isMigratingPreLogin by remember { mutableStateOf(false) }
    var migrationProgress by remember { mutableStateOf(0 to 0) }

    val syncStatusLabel = remember(isSyncing, lastSyncedAtMs) {
        when {
            isSyncing -> "Syncing your YouTube Music library..."
            lastSyncedAtMs > 0L -> {
                val minsAgo = ((System.currentTimeMillis() - lastSyncedAtMs) / 60_000L).coerceAtLeast(0L)
                when {
                    minsAgo < 1L -> "Last synced just now"
                    minsAgo < 60L -> "Last synced ${minsAgo}m ago"
                    else -> "Last synced ${minsAgo / 60L}h ago"
                }
            }
            else -> "Tap to refresh liked songs, playlists & artists"
        }
    }

    if (showPreLoginDialog) {
        AlertDialog(
            onDismissRequest = { if (!isMigratingPreLogin) showPreLoginDialog = false },
            title = { Text("Sync pre-login saves", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Upload items saved before signing in (${preLoginSummary.describe()}) to your connected YouTube Music account?\n\n" +
                            "Important: Once uploaded, these items belong to your YouTube Music account and will no longer be saved in Lytrix Cloud/JSON Backup. If you log out of YouTube later, they stay on YouTube and won't stay cached on this device.\n\n" +
                            (if (!ytmSync) "Uploading will also turn Auto-sync back on.\n\n" else "") +
                            "Custom mixed playlists and JioSaavn items stay untouched on this device and in Cloud Backup.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (isMigratingPreLogin) {
                        val (done, total) = migrationProgress
                        if (total > 0) {
                            LinearProgressIndicator(
                                progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                "Uploaded $done of $total...",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isMigratingPreLogin && preLoginSummary.totalCount > 0,
                    onClick = {
                        isMigratingPreLogin = true
                        migrationProgress = 0 to preLoginSummary.totalCount
                        scope.launch {
                            val result = com.musicplayer.lytrix.sync.YtmPreLoginMigration.pushPreLoginItemsToYouTube(
                                context = context,
                                onProgress = { done, total -> migrationProgress = done to total },
                            )
                            isMigratingPreLogin = false
                            showPreLoginDialog = false
                            val msg = when {
                                result.abortedBySessionExpiry -> "Session expired after syncing ${result.syncedTotal} items"
                                result.abortedByTransportError -> "Network interrupted after syncing ${result.syncedTotal} items"
                                result.failedCount > 0 -> "Synced ${result.syncedTotal} items (${result.failedCount} skipped)"
                                else -> "Synced ${result.syncedTotal} pre-login items to YouTube Music"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(if (isMigratingPreLogin) "Syncing..." else "Upload Now")
                }
            },
            dismissButton = {
                TextButton(enabled = !isMigratingPreLogin, onClick = { showPreLoginDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp),
        )
    }

    SettingsSubScreen(title = "YouTube Account", onNavigateBack = onBack) {
        if (isLoggedIn) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(TablerIcons.User, contentDescription = null, tint = cs.onPrimaryContainer)
                        if (avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = accountName.ifBlank { "YouTube Avatar" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountName.ifBlank { "Logged In" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = accountSubtitle.ifBlank { "YouTube Music Account" },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(onClick = onLogout) {
                        Text("Logout", color = cs.error)
                    }
                }
            }
            val sessionItems = buildList {
                add(
                    SettingsSubScreenItem(
                        title = "Switch YouTube channel",
                        description = "Switch between linked YouTube & brand channels",
                        icon = TablerIcons.Users,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onSwitchChannel,
                    ),
                )
                add(
                    SettingsSubScreenItem(
                        title = "View / Edit Token",
                        description = "Inspect or manually update InnerTube session cookies",
                        icon = TablerIcons.Key,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onEditToken,
                    ),
                )
                add(
                    SettingsSubScreenItem(
                        title = "More content",
                        description = "Use your signed-in account when browsing feeds",
                        icon = TablerIcons.Refresh,
                        checked = useLoginForBrowse,
                        trailingContent = {
                            ExpressiveSwitch(checked = useLoginForBrowse, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onUseLoginForBrowseChange(!useLoginForBrowse) },
                    ),
                )
                add(
                    SettingsSubScreenItem(
                        title = "Auto-sync with account",
                        description = "Pause to stop syncing without removing items already in your library",
                        icon = TablerIcons.Refresh,
                        checked = ytmSync,
                        trailingContent = {
                            ExpressiveSwitch(checked = ytmSync, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onYtmSyncChange(!ytmSync) },
                    ),
                )
                add(
                    SettingsSubScreenItem(
                        title = "Sync now",
                        description = if (!ytmSync) "Auto-sync is paused — turn it on above to sync" else syncStatusLabel,
                        icon = TablerIcons.CloudUpload,
                        trailingContent = {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            if (!ytmSync) {
                                Toast.makeText(context, "Turn on Auto-sync first to sync with YouTube Music", Toast.LENGTH_SHORT).show()
                            } else if (!isSyncing) {
                                scope.launch {
                                    val ok = com.musicplayer.lytrix.sync.YoutubeSyncManager.syncAll(context, force = true)
                                    Toast.makeText(
                                        context,
                                        if (ok) "YouTube Music synced" else "Sync could not complete",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    ),
                )
                if (preLoginSummary.totalCount > 0) {
                    add(
                        SettingsSubScreenItem(
                            title = "Upload pre-login saves to YouTube",
                            description = "${preLoginSummary.describe()} waiting to sync",
                            icon = TablerIcons.ArrowUp,
                            trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showPreLoginDialog = true },
                        ),
                    )
                }
            }
            SettingsSubScreenGroup(
                title = "Session & sync",
                items = sessionItems,
            )
        } else {
            SettingsSubScreenGroup(
                title = "Connect YouTube Music",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "Login",
                        description = "Sign in with Google via in-app browser",
                        icon = TablerIcons.Login,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onLogin,
                    ),
                    SettingsSubScreenItem(
                        title = "Login With Token",
                        description = "Paste InnerTube cookie & visitor data manually",
                        icon = TablerIcons.Key,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onEditToken,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun SpotifySubPage(
    isLoggedIn: Boolean,
    useSpotify: Boolean,
    accountName: String,
    avatarUrl: String,
    lyricsEnabled: Boolean,
    playlistsEnabled: Boolean,
    homeEnabled: Boolean,
    likesPushEnabled: Boolean,
    likesPullEnabled: Boolean,
    likesToYtEnabled: Boolean,
    lastLikesSyncAt: Long,
    rowOrder: List<String>,
    hiddenRows: Set<String>,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDisconnect: () -> Unit,
    onUseSpotifyChange: (Boolean) -> Unit,
    onLyricsChange: (Boolean) -> Unit,
    onPlaylistsChange: (Boolean) -> Unit,
    onHomeChange: (Boolean) -> Unit,
    onLikesPushChange: (Boolean) -> Unit,
    onLikesPullChange: (Boolean) -> Unit,
    onLikesToYtChange: (Boolean) -> Unit,
    onRowPrefsChange: (List<String>, Set<String>) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val spotifyGreen = Color(0xFF1DB954)
    val syncScope = rememberCoroutineScope()
    var isSyncingNow by remember { mutableStateOf(false) }
    var showAutoOrderDialog by remember { mutableStateOf(false) }
    var showRowsOrderDialog by remember { mutableStateOf(false) }
    val lastSyncFormatted = remember(lastLikesSyncAt) {
        if (lastLikesSyncAt > 0L) {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(lastLikesSyncAt))
        } else {
            "Never synced"
        }
    }

    SettingsSubScreen(title = "Spotify Integration", onNavigateBack = onBack) {
        if (isLoggedIn) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Spotify Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(spotifyGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_spotify),
                                contentDescription = null,
                                tint = spotifyGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountName.ifBlank { "Spotify User" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (useSpotify) "Connected" else "Paused",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (useSpotify) spotifyGreen else cs.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = onDisconnect) {
                        Text("Disconnect", color = cs.error)
                    }
                }
            }
            SettingsSubScreenGroup(
                title = "Status",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "Use Spotify in Lytrix",
                        description = "Switch off to hide Spotify and stop all Spotify requests without signing out",
                        icon = TablerIcons.BrandSpotify,
                        iconTint = if (useSpotify) spotifyGreen else cs.onSurfaceVariant,
                        checked = useSpotify,
                        trailingContent = {
                            ExpressiveSwitch(checked = useSpotify, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onUseSpotifyChange(!useSpotify) },
                    ),
                ),
            )
            if (useSpotify) {
            SettingsSubScreenGroup(
                title = "Features",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "Enable Spotify Lyrics",
                        description = "Fetch synced lyrics from Spotify when available",
                        icon = TablerIcons.Music,
                        checked = lyricsEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = lyricsEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onLyricsChange(!lyricsEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = "Show Spotify in Library",
                        description = "Display Spotify playlists, albums, artists & liked songs in Discover",
                        icon = TablerIcons.Playlist,
                        checked = playlistsEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = playlistsEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onPlaylistsChange(!playlistsEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = "Show Spotify on Explore",
                        description = "Display personalized Spotify shelves inside the Explore Spotify tab",
                        icon = TablerIcons.Home,
                        checked = homeEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = homeEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onHomeChange(!homeEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = "Order of the Spotify rows",
                        description = "Reorder Explore Spotify rows and hide rows you do not want",
                        icon = TablerIcons.List,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showRowsOrderDialog = true },
                    ),
                    SettingsSubScreenItem(
                        title = "Order of Spotify in Android Auto",
                        description = "Pin & reorder Spotify playlists inside the car media browser",
                        icon = TablerIcons.Car,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showAutoOrderDialog = true },
                    ),
                ),
            )
            SettingsSubScreenGroup(
                title = "Liked songs",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "Like on Spotify too",
                        description = "A song you like or un-like in Lytrix is saved to or removed from Spotify Liked Songs",
                        icon = com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.FavoriteBorder,
                        checked = likesPushEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = likesPushEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onLikesPushChange(!likesPushEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = "Bring in Spotify likes",
                        description = "Import songs from your Spotify Liked Songs into Lytrix favorites",
                        icon = TablerIcons.Download,
                        checked = likesPullEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = likesPullEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onLikesPullChange(!likesPullEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = "Send likes to YouTube Music",
                        description = "Mirror Spotify likes to your signed-in YouTube Music account (requires YT sign-in)",
                        icon = TablerIcons.BrandYoutube,
                        checked = likesToYtEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = likesToYtEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onLikesToYtChange(!likesToYtEnabled) },
                    ),
                    SettingsSubScreenItem(
                        title = if (isSyncingNow) "Syncing Spotify..." else "Sync now",
                        description = "Last sync $lastSyncFormatted",
                        icon = TablerIcons.Refresh,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            if (!isSyncingNow) {
                                isSyncingNow = true
                                syncScope.launch {
                                    com.musicplayer.lytrix.spotify.SpotifyRepository.syncAll(context)
                                    val imported = com.musicplayer.lytrix.spotify.SpotifyRepository.syncLikesTwoWay(context)
                                    val likedCount = com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedLikedSongs(context).size
                                    isSyncingNow = false
                                    val ytNotice = if (likesToYtEnabled && com.musicplayer.lytrix.innertube.YouTube.cookie == null) {
                                        " • Sign in to YT Music to mirror likes"
                                    } else {
                                        ""
                                    }
                                    Toast.makeText(
                                        context,
                                        if (imported > 0) "Synced $likedCount liked (+$imported imported)$ytNotice" else "Synced Spotify ($likedCount liked tracks)$ytNotice",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    ),
                    SettingsSubScreenItem(
                        title = "Copy a report of the liked songs order",
                        description = "For diagnostics on liked songs order & sync status (no song titles)",
                        icon = TablerIcons.Copy,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            val report = com.musicplayer.lytrix.spotify.SpotifyRepository.buildLikedOrderDiagnosticReport(
                                context,
                                com.musicplayer.lytrix.BuildConfig.VERSION_NAME,
                            )
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Spotify Order Report", report))
                            Toast.makeText(context, "Order report copied", Toast.LENGTH_SHORT).show()
                        },
                    ),
                ),
            )
            }
        } else {
            SettingsSubScreenGroup(
                title = "Connect Spotify",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "Log in to Spotify",
                        description = "Sign in with email/password or paste sp_dc cookie",
                        icon = TablerIcons.BrandSpotify,
                        iconTint = spotifyGreen,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onLogin,
                    ),
                ),
            )
        }
    }

    if (showRowsOrderDialog) {
        val knownRows = remember { com.musicplayer.lytrix.spotify.SpotifyRepository.getKnownExploreRowNames(context) }
        var draftOrder by remember(knownRows, rowOrder) {
            val baseIds = knownRows.map { it.first }
            val merged = rowOrder.filter { it in baseIds } + baseIds.filterNot { it in rowOrder }
            mutableStateOf(merged)
        }
        var draftHidden by remember(hiddenRows) { mutableStateOf(hiddenRows) }
        val titleById = remember(knownRows) { knownRows.associate { it.first to it.second } }

        AlertDialog(
            onDismissRequest = { showRowsOrderDialog = false },
            title = { Text("Order of the Spotify rows", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Move Spotify rows into the order you want, and turn off the ones you do not want to see.",
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                    )
                    if (knownRows.isEmpty()) {
                        Text(
                            text = "Open Discover → Explore → Spotify once to load your Spotify rows.",
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(280.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(draftOrder.size, key = { idx -> draftOrder[idx] }) { idx ->
                                val rowId = draftOrder[idx]
                                val rowTitle = titleById[rowId] ?: rowId
                                val isVisible = rowId !in draftHidden && rowTitle !in draftHidden
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = rowTitle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 14.sp,
                                    )
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { checked ->
                                            draftHidden = if (checked) {
                                                draftHidden - rowId - rowTitle
                                            } else {
                                                draftHidden + rowId
                                            }
                                        },
                                    )
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val list = draftOrder.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                            draftOrder = list
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(TablerIcons.ArrowUp, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        enabled = idx < draftOrder.lastIndex,
                                        onClick = {
                                            val list = draftOrder.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx + 1, item)
                                            draftOrder = list
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(TablerIcons.ArrowDown, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onRowPrefsChange(emptyList(), emptySet())
                        showRowsOrderDialog = false
                    },
                ) { Text("Reset") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRowPrefsChange(draftOrder, draftHidden)
                        showRowsOrderDialog = false
                    },
                ) { Text("Done") }
            },
        )
    }

    if (showAutoOrderDialog) {
        val autoConfig by AndroidAutoSettings.configFlow.collectAsState()
        val plMeta = remember { context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE) }
        val srcPrefs = remember { context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE) }
        val spotifyPlaylists = remember {
            plMeta.getStringSet("names", emptySet()).orEmpty()
                .filter { srcPrefs.getString(it, "")?.equals("Spotify", ignoreCase = true) == true }
                .sortedBy { it.lowercase() }
        }
        val pinnedSpotify = remember(autoConfig) {
            autoConfig.pinnedPlaylists.filter { it.source == AutomotivePlaylistSource.ONLINE_SAVED }
        }
        AlertDialog(
            onDismissRequest = { showAutoOrderDialog = false },
            title = { Text("Spotify Order in Android Auto", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pin and reorder Spotify playlists shown in your car's Pinned Playlists folder.",
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                    )
                    if (spotifyPlaylists.isEmpty()) {
                        Text("Sync Spotify playlists in Discover Library first.", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    } else {
                        val orderedNames = remember(spotifyPlaylists, pinnedSpotify) {
                            val pinnedIds = pinnedSpotify.map { it.id }
                            pinnedIds.filter { it in spotifyPlaylists } + spotifyPlaylists.filterNot { it in pinnedIds }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            orderedNames.take(12).forEach { plName ->
                                val isPinned = pinnedSpotify.any { it.id == plName }
                                val pinIdx = pinnedSpotify.indexOfFirst { it.id == plName }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isPinned,
                                        onCheckedChange = {
                                            AndroidAutoSettings.togglePinnedPlaylist(
                                                context,
                                                AutomotivePinnedPlaylist(AutomotivePlaylistSource.ONLINE_SAVED, plName),
                                            )
                                        },
                                    )
                                    Text(
                                        text = plName,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 13.5.sp,
                                    )
                                    if (isPinned) {
                                        IconButton(
                                            enabled = pinIdx > 0,
                                            onClick = {
                                                val allPins = autoConfig.pinnedPlaylists.toMutableList()
                                                val globalIdx = allPins.indexOfFirst {
                                                    it.source == AutomotivePlaylistSource.ONLINE_SAVED && it.id == plName
                                                }
                                                if (globalIdx > 0) {
                                                    val item = allPins.removeAt(globalIdx)
                                                    allPins.add(globalIdx - 1, item)
                                                    AndroidAutoSettings.setPinnedPlaylists(context, allPins)
                                                }
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(TablerIcons.ArrowUp, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            enabled = pinIdx >= 0 && pinIdx < pinnedSpotify.lastIndex,
                                            onClick = {
                                                val allPins = autoConfig.pinnedPlaylists.toMutableList()
                                                val globalIdx = allPins.indexOfFirst {
                                                    it.source == AutomotivePlaylistSource.ONLINE_SAVED && it.id == plName
                                                }
                                                if (globalIdx >= 0 && globalIdx < allPins.lastIndex) {
                                                    val item = allPins.removeAt(globalIdx)
                                                    allPins.add(globalIdx + 1, item)
                                                    AndroidAutoSettings.setPinnedPlaylists(context, allPins)
                                                }
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(TablerIcons.ArrowDown, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoOrderDialog = false }) { Text("Done") }
            },
        )
    }
}

@Composable
private fun StreamingSponsorBlockSubPage(
    preloadNextStream: Boolean,
    videoBackgroundPreload: Boolean,
    stickyVideoMode: Boolean,
    sponsorBlockEnabled: Boolean,
    sponsorBlockShowToast: Boolean,
    selectedCategoryCount: Int,
    onBack: () -> Unit,
    onPreloadNextChange: (Boolean) -> Unit,
    onVideoPreloadChange: (Boolean) -> Unit,
    onStickyVideoModeChange: (Boolean) -> Unit,
    onSponsorBlockChange: (Boolean) -> Unit,
    onSponsorToastChange: (Boolean) -> Unit,
    onOpenCategories: () -> Unit,
) {
    SettingsSubScreen(title = "Streaming & SponsorBlock", onNavigateBack = onBack) {
        SettingsSubScreenGroup(
            title = "Stream preloading",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Next Stream Preloader",
                    description = "Pre-resolve upcoming YouTube tracks for instant gapless skips",
                    icon = TablerIcons.PlayerSkipForward,
                    checked = preloadNextStream,
                    trailingContent = {
                        ExpressiveSwitch(checked = preloadNextStream, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onPreloadNextChange(!preloadNextStream) },
                ),
                SettingsSubScreenItem(
                    title = "Smart Video Pre-loading",
                    description = "Pre-buffer video streams in background for zero-lag playback",
                    icon = TablerIcons.Video,
                    checked = videoBackgroundPreload,
                    trailingContent = {
                        ExpressiveSwitch(checked = videoBackgroundPreload, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onVideoPreloadChange(!videoBackgroundPreload) },
                ),
                SettingsSubScreenItem(
                    title = "Keep Video Mode Across Tracks",
                    description = "Continue playing in video mode when skipping or advancing to the next song",
                    icon = TablerIcons.BrandYoutube,
                    checked = stickyVideoMode,
                    trailingContent = {
                        ExpressiveSwitch(checked = stickyVideoMode, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onStickyVideoModeChange(!stickyVideoMode) },
                ),
            ),
        )

        val sbItems = buildList {
            add(
                SettingsSubScreenItem(
                    title = "SponsorBlock Auto-Skip",
                    description = "Auto-skip sponsors, intros, outros & non-music video segments",
                    icon = TablerIcons.Cut,
                    checked = sponsorBlockEnabled,
                    trailingContent = {
                        ExpressiveSwitch(checked = sponsorBlockEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onSponsorBlockChange(!sponsorBlockEnabled) },
                )
            )
            if (sponsorBlockEnabled) {
                add(
                    SettingsSubScreenItem(
                        title = "Show Skip Toast",
                        description = "Notify when a SponsorBlock segment is skipped",
                        icon = TablerIcons.Bell,
                        checked = sponsorBlockShowToast,
                        trailingContent = {
                            ExpressiveSwitch(checked = sponsorBlockShowToast, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onSponsorToastChange(!sponsorBlockShowToast) },
                    )
                )
                add(
                    SettingsSubScreenItem(
                        title = "Segment Categories",
                        description = "$selectedCategoryCount categories selected",
                        icon = TablerIcons.List,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onOpenCategories,
                    )
                )
            }
        }
        SettingsSubScreenGroup(title = "SponsorBlock", items = sbItems)
    }
}

@Composable
private fun ReleasesDownloadsSubPage(
    newReleaseAlertsEnabled: Boolean,
    autoExportToStorage: Boolean,
    onBack: () -> Unit,
    onReleaseAlertsChange: (Boolean) -> Unit,
    onOpenReleasesFeed: () -> Unit,
    onAutoExportChange: (Boolean) -> Unit,
) {
    SettingsSubScreen(title = "Releases & Auto-Export", onNavigateBack = onBack) {
        SettingsSubScreenGroup(
            title = "New releases",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Artist New Release Alerts",
                    description = "Notify when subscribed artists drop new tracks or albums",
                    icon = TablerIcons.Bell,
                    checked = newReleaseAlertsEnabled,
                    trailingContent = {
                        ExpressiveSwitch(checked = newReleaseAlertsEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onReleaseAlertsChange(!newReleaseAlertsEnabled) },
                ),
                SettingsSubScreenItem(
                    title = "Artist New Releases Feed",
                    description = "Browse latest drops from your subscribed artists",
                    icon = TablerIcons.Music,
                    trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                    onClick = onOpenReleasesFeed,
                ),
            ),
        )
        SettingsSubScreenGroup(
            title = "Auto-Export to Music",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Auto Export to Storage",
                    description = "Save ID3-tagged MP3 to Music/Lytrix automatically",
                    icon = TablerIcons.Download,
                    checked = autoExportToStorage,
                    trailingContent = {
                        ExpressiveSwitch(checked = autoExportToStorage, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    },
                    onClick = { onAutoExportChange(!autoExportToStorage) },
                ),
            ),
        )
    }
}

@Composable
fun OnlineSettingsCardGroup(bgColor: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.elevatedCardElevation(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun OnlinePremiumSettingsItem(
    icon: ImageVector,
    title: String,
    value: String? = null,
    iconBg: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrEmpty()) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = iconTint
            )
        }
    }
}

@Composable
fun SpotifySettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    iconBg: Color,
    iconTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = textColor.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF1DB954)
            )
        )
    }
}

@Composable
private fun CustomizeHomeExploreSubPage(
    playerViewModel: PlayerViewModel? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cfg by com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences.observe(context).collectAsState()
    val prefs = com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences
    val pinnedIds by (playerViewModel?.pinnedIds?.collectAsState() ?: remember { mutableStateOf(emptySet<String>()) })
    var showReorderDialog by remember { mutableStateOf(false) }

    if (showReorderDialog && playerViewModel != null) {
        com.musicplayer.lytrix.ui.SpeedDialReorderDialog(
            viewModel = playerViewModel,
            onDismiss = { showReorderDialog = false },
        )
    }

    SettingsSubScreen(
        title = "Customize Home & Explore",
        onNavigateBack = onBack,
    ) {
        SettingsSubScreenGroup(
            title = "Home Tab",
            items = listOf(
                switchSettingsItem("Mood Filter Chips", "Workout, Relax, Energize chips at top", cfg.showHomeMoodChips, {
                    prefs.setFlag(context, prefs.KEY_HOME_MOOD_CHIPS, it)
                }),
                switchSettingsItem("Atmosphere Mood Card", "Interactive weather & time-of-day hero card", cfg.showHomeAtmosphereCard, {
                    prefs.setFlag(context, prefs.KEY_HOME_ATMOSPHERE_CARD, it)
                }),
                switchSettingsItem("Mood Tracks", "Recommended tracks for active mood", cfg.showHomeMoodTracks, {
                    prefs.setFlag(context, prefs.KEY_HOME_MOOD_TRACKS, it)
                }),
                switchSettingsItem("Mood Playlists", "Playlists curated for active mood", cfg.showHomeMoodPlaylists, {
                    prefs.setFlag(context, prefs.KEY_HOME_MOOD_PLAYLISTS, it)
                }),
                switchSettingsItem("Mood Podcasts", "Podcast episodes matching current mood", cfg.showHomeMoodPodcasts, {
                    prefs.setFlag(context, prefs.KEY_HOME_MOOD_PODCASTS, it)
                }),
                switchSettingsItem("Mood Audiobooks", "Audiobooks matching current mood", cfg.showHomeMoodAudiobooks, {
                    prefs.setFlag(context, prefs.KEY_HOME_MOOD_AUDIOBOOKS, it)
                }),
                switchSettingsItem("JioSaavn Shelves", "Regional & trending JioSaavn rows on Home", cfg.showHomeJioSaavn, {
                    prefs.setFlag(context, prefs.KEY_HOME_JIOSAAVN, it)
                }),
            ),
        )
        val exploreItems = buildList {
            add(switchSettingsItem("Speed Dial", "Quick-access pinned & recent tracks grid", cfg.showExploreSpeedDial, {
                prefs.setFlag(context, prefs.KEY_EXPLORE_SPEED_DIAL, it)
            }))
            if (playerViewModel != null) {
                add(
                    SettingsSubScreenItem(
                        title = "Reorder pinned Speed dial",
                        description = if (pinnedIds.size > 1) {
                            "${pinnedIds.size} pinned items — tap to arrange order"
                        } else {
                            "Pin 2 or more items to reorder"
                        },
                        onClick = {
                            if (pinnedIds.size > 1) {
                                showReorderDialog = true
                            } else {
                                Toast.makeText(context, "Pin at least 2 tracks to reorder", Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                )
            }
            add(switchSettingsItem("Trending Community Playlists", "Preview cards with inline song lists", cfg.showExploreCommunityPlaylists, {
                prefs.setFlag(context, prefs.KEY_EXPLORE_COMMUNITY, it)
            }))
            add(switchSettingsItem("Mixes (Your Liked Music)", "Account mixes carousel", cfg.showExploreMixes, {
                prefs.setFlag(context, prefs.KEY_EXPLORE_MIXES, it)
            }))
            add(switchSettingsItem("YouTube Music Shelves", "Daily discover, Keep listening, Charts & more", cfg.showExploreYtSections, {
                prefs.setFlag(context, prefs.KEY_EXPLORE_YT_SECTIONS, it)
            }))
        }
        SettingsSubScreenGroup(
            title = "Explore Tab (YouTube Music)",
            items = exploreItems,
        )
        val liveYtSections by (playerViewModel?.exploreYtMusicSections?.collectAsState()
            ?: remember { mutableStateOf(emptyList()) })
        val allYtSectionTitles = remember(liveYtSections, cfg.discoveredYtSections) {
            (liveYtSections.map { it.title } + cfg.discoveredYtSections)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { prefs.normalizeYtSectionKey(it) }
        }
        if (cfg.showExploreYtSections && allYtSectionTitles.isNotEmpty()) {
            SettingsSubScreenGroup(
                title = "Individual YouTube Music Shelves",
                items = allYtSectionTitles.map { sectionTitle ->
                    val visible = cfg.isYtSectionVisible(sectionTitle)
                    switchSettingsItem(
                        title = sectionTitle,
                        description = if (visible) "Shown on Explore → YouTube Music" else "Hidden from Explore",
                        checked = visible,
                        onCheckedChange = { next ->
                            prefs.setYtSectionVisible(context, sectionTitle, next)
                        },
                    )
                },
            )
        }
        SettingsSubScreenGroup(
            title = "Reset",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Reset all sections to visible",
                    description = "Restore default Home & Explore layout",
                    onClick = {
                        prefs.resetAll(context)
                        Toast.makeText(context, "All Home & Explore sections restored", Toast.LENGTH_SHORT).show()
                    },
                ),
            ),
        )
    }
}

@Composable
internal fun SearchableLocalePickerDialog(
    title: String,
    choices: List<com.musicplayer.lytrix.data.preferences.LocaleChoice>,
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, choices) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) choices else choices.filter {
            it.label.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                ) {
                    items(filtered.size, key = { idx -> filtered[idx].code }) { idx ->
                        val choice = filtered[idx]
                        val selected = choice.code.equals(selectedCode, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(choice.code) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = selected,
                                onClick = { onSelect(choice.code) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = choice.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
