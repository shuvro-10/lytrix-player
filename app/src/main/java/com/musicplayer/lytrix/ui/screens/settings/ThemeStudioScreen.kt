@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.musicplayer.lytrix.ui.AdManager
import com.musicplayer.lytrix.ui.FloatingWidgetMockup
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.SettingsViewModel
import com.musicplayer.lytrix.ui.theme.ThemeDownloadState
import com.musicplayer.lytrix.ui.theme.VideoSceneAsset
import com.musicplayer.lytrix.ui.theme.VideoThemeAssetManager
import com.musicplayer.lytrix.utils.AnalyticsManager
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Loads a remote preview image from GitHub CDN with automatic fallback across candidate URLs.
 * Calls [onAllFailed] if all remote URLs fail so the caller can render its clean built-in fallback.
 */
@Composable
private fun RemoteGitHubPreviewImage(
    relativePath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onLoaded: () -> Unit = {},
    onAllFailed: () -> Unit = {},
) {
    val context = LocalContext.current
    val remoteBase by VideoThemeAssetManager.remoteBaseUrl.collectAsState()
    val urls = remember(relativePath, remoteBase) {
        VideoThemeAssetManager.previewUrlsFor(relativePath)
    }
    var urlIndex by remember(urls) { mutableIntStateOf(0) }
    var exhausted by remember(urls) { mutableStateOf(false) }

    if (urls.isEmpty() || exhausted) {
        LaunchedEffect(urls, exhausted) {
            onAllFailed()
        }
        return
    }

    val currentUrl = urls[urlIndex]
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(currentUrl)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        onSuccess = { onLoaded() },
        onError = {
            if (urlIndex + 1 < urls.size) {
                urlIndex += 1
            } else {
                exhausted = true
                onAllFailed()
            }
        },
        modifier = modifier,
    )
}

/**
 * Upgraded Borderless Material 3 Expressive Picker Studio for Video Scenes & Floating Player.
 * - Previews load from GitHub (`shuvro-10/lytrix-premium-themes`) via jsDelivr CDN with disk caching
 *   and seamless offline fallbacks.
 * - Video themes download on-demand to `filesDir/video_themes/` with live progress & delete management,
 *   keeping the APK ~17.4 MB smaller.
 */
@Composable
fun ScenesAndFloatingScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    initialTab: Int = 0,
) {
    val context = LocalContext.current
    val accentColorHex by viewModel.accentColor.collectAsStateWithLifecycle()
    val currentPremiumTheme by playerViewModel.playerTheme.collectAsStateWithLifecycle()
    val downloadStates by VideoThemeAssetManager.downloadStates.collectAsState()

    val accentColor = remember(accentColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentColorHex.replace("0xFF", "#"))) }
            .getOrDefault(Color(0xFF3182CE))
    }

    val widgetPrefs = remember(context) { context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE) }
    var selectedFloatingTheme by remember {
        mutableStateOf(widgetPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon")
    }
    var isPremiumUser by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    LaunchedEffect(Unit) {
        VideoThemeAssetManager.ensureInitialized(context)
        isPremiumUser = AdManager.hasPremiumFeatures(context)
    }

    val scenes = VideoThemeAssetManager.scenes
    val floatingThemes = VideoThemeAssetManager.floatingThemes
    val activeScene = remember(currentPremiumTheme) {
        VideoThemeAssetManager.sceneByName(currentPremiumTheme) ?: scenes.first()
    }
    val stageTop by animateColorAsState(activeScene.topColor, tween(380), label = "stageTop")
    val stageMid by animateColorAsState(activeScene.midColor, tween(380), label = "stageMid")
    val stageBottom by animateColorAsState(activeScene.bottomColor, tween(380), label = "stageBottom")
    val stageAccent by animateColorAsState(activeScene.accentDot, tween(380), label = "stageAccent")
    val stageSecondary by animateColorAsState(activeScene.secondaryGlow, tween(380), label = "stageSecondary")

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) "Video Scenes" else "Floating Player",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = TablerIcons.ArrowLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ==========================================================
            // 1. LIVE INTERACTIVE STAGE PREVIEW (Real GitHub Scene Preview + Pill)
            // ==========================================================
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = stageBottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(stageTop, stageMid, stageBottom))),
                    ) {
                        // Fallback ambient orbs (shown on Solid Default or while image loads)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(stageAccent.copy(alpha = 0.45f), Color.Transparent),
                                    center = Offset(size.width * 0.80f, size.height * 0.25f),
                                    radius = size.minDimension * 0.72f,
                                ),
                                center = Offset(size.width * 0.80f, size.height * 0.25f),
                                radius = size.minDimension * 0.72f,
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(stageSecondary.copy(alpha = 0.28f), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.72f),
                                    radius = size.minDimension * 0.62f,
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.72f),
                                radius = size.minDimension * 0.62f,
                            )
                        }

                        // Real remote preview image for active scene
                        if (activeScene.previewRelPath != null) {
                            RemoteGitHubPreviewImage(
                                relativePath = activeScene.previewRelPath,
                                contentDescription = activeScene.name,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Subtle vignette scrim for crystal-clear pills
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.28f),
                                            Color.Black.copy(alpha = 0.10f),
                                            Color.Black.copy(alpha = 0.62f),
                                        )
                                    )
                                ),
                        )

                        // Top-left live status chips
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.46f),
                            ) {
                                Text(
                                    text = "Scene: ${activeScene.name}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.46f),
                            ) {
                                Text(
                                    text = "Pill: $selectedFloatingTheme",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Floating Player live preview hovering cleanly over the scene
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            FloatingWidgetMockup(
                                themeName = selectedFloatingTheme,
                                accentColor = accentColor,
                            )
                        }
                    }
                }
            }

            // ==========================================================
            // 2. M3 EXPRESSIVE 2-TAB SEGMENTED SWITCHER
            // ==========================================================
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            Triple(0, "Video Scenes (${scenes.size})", Icons.Rounded.Layers),
                            Triple(1, "Floating Player (${floatingThemes.size})", Icons.Rounded.PictureInPictureAlt),
                        ).forEach { (tabIdx, label, icon) ->
                            val selected = selectedTab == tabIdx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTab = tabIdx },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================================
            // 3. TAB CONTENT
            // ==========================================================
            if (selectedTab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        scenes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { preset ->
                                    val dlState = downloadStates[preset.name] ?: if (preset.requiresDownload) {
                                        ThemeDownloadState.NotDownloaded
                                    } else {
                                        ThemeDownloadState.Downloaded
                                    }
                                    val isSelected = currentPremiumTheme == preset.name
                                    val isLocked = preset.requiresDownload && !isPremiumUser
                                    VideoSceneCard(
                                        preset = preset,
                                        downloadState = dlState,
                                        isSelected = isSelected,
                                        isLocked = isLocked,
                                        onClick = {
                                            when {
                                                isLocked -> {
                                                    Toast.makeText(
                                                        context,
                                                        "Please activate Premium to unlock this theme!",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                                !preset.requiresDownload || dlState is ThemeDownloadState.Downloaded -> {
                                                    playerViewModel.setPlayerTheme(preset.name)
                                                    AnalyticsManager.logThemeChanged(preset.name)
                                                }
                                                dlState is ThemeDownloadState.Downloading -> {
                                                    Toast.makeText(
                                                        context,
                                                        "Downloading ${preset.name}...",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                                else -> {
                                                    if (!AdManager.isNetworkAvailable(context)) {
                                                        Toast.makeText(
                                                            context,
                                                            "Internet required to download ${preset.name}",
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    } else {
                                                        VideoThemeAssetManager.downloadTheme(context, preset.name) { ok ->
                                                            if (ok) {
                                                                playerViewModel.setPlayerTheme(preset.name)
                                                                AnalyticsManager.logThemeChanged(preset.name)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onDelete = {
                                            VideoThemeAssetManager.deleteDownloadedTheme(context, preset.name)
                                            if (currentPremiumTheme == preset.name) {
                                                playerViewModel.setPlayerTheme("Solid Default")
                                            }
                                            Toast.makeText(
                                                context,
                                                "Removed ${preset.name} from storage",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Full-width zero-overlap Floating Player showcase cards (Remote GitHub image + built-in fallback)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        floatingThemes.forEach { floating ->
                            val isSelected = selectedFloatingTheme == floating.name
                            var remotePreviewLoaded by remember(floating.id) { mutableStateOf(false) }
                            var remotePreviewFailed by remember(floating.id) { mutableStateOf(false) }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        selectedFloatingTheme = floating.name
                                        widgetPrefs.edit().putString("selected_theme", floating.name).apply()
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFF10131A)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!remotePreviewLoaded || remotePreviewFailed) {
                                            FloatingWidgetMockup(
                                                themeName = floating.name,
                                                accentColor = accentColor,
                                            )
                                        }
                                        if (!remotePreviewFailed) {
                                            RemoteGitHubPreviewImage(
                                                relativePath = floating.previewRelPath,
                                                contentDescription = floating.name,
                                                contentScale = ContentScale.Crop,
                                                onLoaded = { remotePreviewLoaded = true },
                                                onAllFailed = { remotePreviewFailed = true },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = floating.name,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                ) {
                                                    Text(
                                                        text = floating.badge,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = floating.description,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSceneCard(
    preset: VideoSceneAsset,
    downloadState: ThemeDownloadState,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDownloading = downloadState is ThemeDownloadState.Downloading
    val isDownloaded = !preset.requiresDownload || downloadState is ThemeDownloadState.Downloaded
    val dlProgress = (downloadState as? ThemeDownloadState.Downloading)?.progress ?: 0f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(preset.topColor, preset.midColor, preset.bottomColor)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(preset.accentDot.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(size.width * 0.76f, size.height * 0.28f),
                            radius = size.minDimension * 0.58f,
                        ),
                        center = Offset(size.width * 0.76f, size.height * 0.28f),
                        radius = size.minDimension * 0.58f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(preset.secondaryGlow.copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(size.width * 0.22f, size.height * 0.76f),
                            radius = size.minDimension * 0.45f,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.76f),
                        radius = size.minDimension * 0.45f,
                    )
                }

                // Real remote preview thumbnail from GitHub
                if (preset.previewRelPath != null) {
                    RemoteGitHubPreviewImage(
                        relativePath = preset.previewRelPath,
                        contentDescription = preset.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top-right status badge
                when {
                    isLocked -> {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    isDownloading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                CircularProgressIndicator(
                                    progress = { dlProgress.coerceIn(0.05f, 1f) },
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    strokeWidth = 2.6.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = "${(dlProgress * 100).toInt()}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    isSelected -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    !isDownloaded -> {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = "Download",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f MB", preset.approxSizeMb),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Bottom thin download bar while downloading
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { dlProgress.coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            downloadState is ThemeDownloadState.Error -> "Tap to retry"
                            isDownloading -> "Downloading..."
                            preset.requiresDownload && !isDownloaded -> "Tap to download"
                            else -> preset.subtitle
                        },
                        fontSize = 11.sp,
                        color = when {
                            downloadState is ThemeDownloadState.Error -> MaterialTheme.colorScheme.error
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (preset.requiresDownload && isDownloaded && !isDownloading) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete downloaded theme",
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
