@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import compose.icons.tablericons.Ban
import compose.icons.tablericons.Bell
import compose.icons.tablericons.Bolt
import compose.icons.tablericons.BrandSpotify
import compose.icons.tablericons.BrandYoutube
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.Cut
import compose.icons.tablericons.Download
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
import compose.icons.tablericons.Video
import kotlinx.coroutines.launch

enum class OnlineSettingsSubPage {
    YOUTUBE,
    SPOTIFY,
    STREAMING,
    RELEASES_DOWNLOADS,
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
    initialSubPage: OnlineSettingsSubPage? = null,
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
    var showAdFreeDialog by remember { mutableStateOf(false) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showSpotifyLogoutDialog by remember { mutableStateOf(false) }
    var showSponsorBlockCategoriesDialog by remember { mutableStateOf(false) }
    var showNewReleasesDialog by remember { mutableStateOf(false) }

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
    val spotifyAccountName by spotifyPrefManager.accountName.collectAsState(initial = "")
    val spotifyAvatarUrl by spotifyPrefManager.accountAvatarUrl.collectAsState(initial = "")
    val spotifyLyricsEnabled by spotifyPrefManager.lyricsEnabled.collectAsState(initial = false)
    val spotifyPlaylistsEnabled by spotifyPrefManager.playlistsEnabled.collectAsState(initial = true)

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

    LaunchedEffect(isSpotifyLoggedIn, activeSubPage) {
        if (isSpotifyLoggedIn && (spotifyAccountName.isBlank() || spotifyAvatarUrl.isBlank())) {
            runCatching { com.musicplayer.lytrix.spotify.SpotifyRepository.fetchAndSaveUserProfile(context) }
        }
    }

    val isPureBlack = com.musicplayer.lytrix.ui.theme.LocalIsPureBlack.current
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val bgColor = if (isPureBlack && isDark) Color.Black else MaterialTheme.colorScheme.background
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current

    val isPrem = isUserPremium(context)
    val isAdFree = AdManager.isAdFree(context)
    val adFreeText = when {
        isPrem -> "Included 👑"
        isAdFree -> AdManager.getRemainingAdFreeTime(context).ifEmpty { "Active" }
        else -> "Get Pass"
    }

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
                onEditToken = { showTokenDialog = true },
                onLogout = { showLogoutDialog = true },
                onUseLoginForBrowseChange = { scope.launch { prefManager.setUseLoginForBrowse(it) } },
                onYtmSyncChange = { scope.launch { prefManager.setYtmSync(it) } },
            )
        }

        OnlineSettingsSubPage.SPOTIFY -> {
            SpotifySubPage(
                isLoggedIn = isSpotifyLoggedIn,
                accountName = spotifyAccountName,
                avatarUrl = spotifyAvatarUrl,
                lyricsEnabled = spotifyLyricsEnabled,
                playlistsEnabled = spotifyPlaylistsEnabled,
                onBack = handleSubPageBack,
                onLogin = onNavigateToSpotifyLogin,
                onDisconnect = { showSpotifyLogoutDialog = true },
                onLyricsChange = { scope.launch { spotifyPrefManager.setLyricsEnabled(it) } },
                onPlaylistsChange = { scope.launch { spotifyPrefManager.setPlaylistsEnabled(it) } },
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

            val sections = remember(
                isLoggedIn,
                accountNameState,
                isSpotifyLoggedIn,
                spotifyAccountName,
                streamingSummary,
                alertsDownloadsSummary,
                adFreeText,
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
                                    title = "AI Lyrics Translation",
                                    subtitle = "Translate lyrics & Gemini assistant settings",
                                    keywords = "ai lyrics translation gemini language",
                                    onClick = onNavigateToAiSettings,
                                ),
                                MetrolistSettingsEntry(
                                    icon = TablerIcons.Ban,
                                    title = "Ad-free Pass",
                                    subtitle = adFreeText,
                                    keywords = "ad free pass premium ads",
                                    tint = Color(0xFFFFB74D),
                                    onClick = {
                                        if (isPrem) {
                                            Toast.makeText(context, "👑 You have Premium! Ad-free music is fully included.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            showAdFreeDialog = true
                                        }
                                    },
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
        com.musicplayer.lytrix.ui.components.NewReleasesDialog(
            accentColor = accentColor,
            onDismiss = { showNewReleasesDialog = false },
        )
    }

    if (showAdFreeDialog) {
        LytrixAdFreeSheet(
            onDismiss = { showAdFreeDialog = false },
            onNavigateToPremium = {
                showAdFreeDialog = false
                showPremiumDialog = true
            },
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
    onEditToken: () -> Unit,
    onLogout: () -> Unit,
    onUseLoginForBrowseChange: (Boolean) -> Unit,
    onYtmSyncChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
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
            SettingsSubScreenGroup(
                title = "Session & sync",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "View / Edit Token",
                        description = "Inspect or manually update InnerTube session cookies",
                        icon = TablerIcons.Key,
                        trailingContent = { Icon(TablerIcons.ChevronRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = onEditToken,
                    ),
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
                    SettingsSubScreenItem(
                        title = "Auto-sync with account",
                        description = "Keep liked songs and playlists synced with YouTube Music",
                        icon = TablerIcons.Refresh,
                        checked = ytmSync,
                        trailingContent = {
                            ExpressiveSwitch(checked = ytmSync, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onYtmSyncChange(!ytmSync) },
                    ),
                ),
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
    accountName: String,
    avatarUrl: String,
    lyricsEnabled: Boolean,
    playlistsEnabled: Boolean,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDisconnect: () -> Unit,
    onLyricsChange: (Boolean) -> Unit,
    onPlaylistsChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val spotifyGreen = Color(0xFF1DB954)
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
                        Text("Connected", style = MaterialTheme.typography.bodySmall, color = spotifyGreen)
                    }
                    OutlinedButton(onClick = onDisconnect) {
                        Text("Disconnect", color = cs.error)
                    }
                }
            }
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
                        description = "Display Spotify playlists & liked songs in Discover tab",
                        icon = TablerIcons.Playlist,
                        checked = playlistsEnabled,
                        trailingContent = {
                            ExpressiveSwitch(checked = playlistsEnabled, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                        },
                        onClick = { onPlaylistsChange(!playlistsEnabled) },
                    ),
                ),
            )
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
