@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.musicplayer.lytrix.appicon.AppIconManager
import com.musicplayer.lytrix.db.ThemePreferencesManager
import com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onMediaPermissionGranted: () -> Unit,
    onComplete: (OnboardingDestination) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeManager = remember(context) { ThemePreferencesManager(context) }
    val currentThemeMode by themeManager.appThemeMode.collectAsState(initial = "Dark")
    val appearanceState by themeManager.appearanceSettings.collectAsState(
        initial = com.musicplayer.lytrix.ui.theme.AppearanceSettingsState(
            defaultStartTab = ThemePreferencesManager.getCachedDefaultStartTab(context)
        )
    )

    val pages = remember {
        listOf(
            OnboardingPage.WELCOME,
            OnboardingPage.MEDIA_ACCESS,
            OnboardingPage.NOTIFICATIONS,
            OnboardingPage.QUICK_SETUP,
            OnboardingPage.FINISH,
        )
    }

    var currentPageName by rememberSaveable { mutableStateOf(OnboardingPage.WELCOME.name) }
    var previousPageName by rememberSaveable { mutableStateOf(OnboardingPage.WELCOME.name) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }

    val mediaGranted = remember(permissionRefreshTick) {
        OnboardingPreferences.hasAllMediaPermissions(context)
    }
    val notificationsGranted = remember(permissionRefreshTick) {
        OnboardingPreferences.hasNotificationPermission(context)
    }
    var batteryUnrestricted by remember(permissionRefreshTick) {
        mutableStateOf(OnboardingPreferences.isIgnoringBatteryOptimizations(context))
    }

    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            permissionRefreshTick++
            batteryUnrestricted = OnboardingPreferences.isIgnoringBatteryOptimizations(context)
        }
    }

    fun moveToPage(target: OnboardingPage) {
        error = null
        previousPageName = currentPageName
        currentPageName = target.name
    }

    fun nextPage() {
        val currentIndex = pages.indexOfFirst { it.name == currentPageName }.coerceAtLeast(0)
        if (currentIndex < pages.lastIndex) {
            moveToPage(pages[currentIndex + 1])
        } else {
            onComplete(OnboardingDestination.HOME)
        }
    }

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionRefreshTick++
        if (results.values.any { it }) {
            onMediaPermissionGranted()
            nextPage()
        } else {
            error = "Media access is needed to scan offline songs and videos. You can grant it later in Android Settings or tap Skip for online-only listening."
        }
    }

    val notificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTick++
        if (granted) {
            nextPage()
        } else {
            error = "Notifications are disabled. You can enable them later in Android app settings, or choose Skip to continue."
        }
    }

    val safePageIndex = pages.indexOfFirst { it.name == currentPageName }.coerceAtLeast(0)
    BackHandler(enabled = safePageIndex > 0) {
        moveToPage(pages[safePageIndex - 1])
    }

    fun pageContentFor(index: Int): OnboardingPageContent {
        val page = pages[index]
        val pageError = error.takeIf { index == safePageIndex }
        return OnboardingPageContent(
            page = page,
            title = when (page) {
                OnboardingPage.WELCOME -> "Welcome to Lytrix Player"
                OnboardingPage.MEDIA_ACCESS -> "Allow media access"
                OnboardingPage.NOTIFICATIONS -> "Allow notifications"
                OnboardingPage.QUICK_SETUP -> "Quick setup"
                OnboardingPage.FINISH -> "You're all set"
            },
            description = when (page) {
                OnboardingPage.WELCOME -> "Set up your music library permissions and preferences before your first listen."
                OnboardingPage.MEDIA_ACCESS -> "Let Lytrix scan audio, videos, and embedded cover art stored on your device."
                OnboardingPage.NOTIFICATIONS -> "Enable controls for background playback, download progress, and wake-up alarms."
                OnboardingPage.QUICK_SETUP -> "Choose your look and keep playback & alarms reliable in the background."
                OnboardingPage.FINISH -> "Setup is complete. Start listening right away, or sign in and restore your backup first."
            },
            icon = when (page) {
                OnboardingPage.WELCOME -> Icons.Outlined.MusicNote
                OnboardingPage.MEDIA_ACCESS -> Icons.Outlined.LibraryMusic
                OnboardingPage.NOTIFICATIONS -> Icons.Outlined.NotificationsNone
                OnboardingPage.QUICK_SETUP -> Icons.Outlined.Tune
                OnboardingPage.FINISH -> Icons.Filled.Check
            },
            step = index + 1,
            stepCount = pages.size,
            primaryLabel = when (page) {
                OnboardingPage.WELCOME -> "Begin setup"
                OnboardingPage.MEDIA_ACCESS -> if (mediaGranted) "Continue" else "Allow"
                OnboardingPage.NOTIFICATIONS -> if (notificationsGranted) "Continue" else "Yes"
                OnboardingPage.QUICK_SETUP -> "Continue"
                OnboardingPage.FINISH -> "Finish"
            },
            secondaryLabel = when (page) {
                OnboardingPage.MEDIA_ACCESS -> if (mediaGranted) null else "Skip"
                OnboardingPage.NOTIFICATIONS -> if (notificationsGranted) null else "No"
                else -> null
            },
            isWorking = false,
            error = pageError,
            backLabel = "Back",
            onPrimary = {
                when (page) {
                    OnboardingPage.WELCOME -> nextPage()
                    OnboardingPage.MEDIA_ACCESS -> {
                        if (mediaGranted) {
                            onMediaPermissionGranted()
                            nextPage()
                        } else {
                            mediaLauncher.launch(OnboardingPreferences.mediaPermissionsForSdk())
                        }
                    }
                    OnboardingPage.NOTIFICATIONS -> {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificationsGranted) {
                            nextPage()
                        } else {
                            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    OnboardingPage.QUICK_SETUP -> nextPage()
                    OnboardingPage.FINISH -> onComplete(OnboardingDestination.HOME)
                }
            },
            onSecondary = when (page) {
                OnboardingPage.MEDIA_ACCESS -> if (mediaGranted) null else ({ nextPage() })
                OnboardingPage.NOTIFICATIONS -> if (notificationsGranted) null else ({ nextPage() })
                else -> null
            },
            onBack = if (index > 0) ({ moveToPage(pages[index - 1]) }) else null,
        )
    }

    val content = pageContentFor(safePageIndex)
    val prevIndex = pages.indexOfFirst { it.name == previousPageName }
    val forwardTransition = safePageIndex >= prevIndex
    var paused by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        val history = remember { mutableMapOf<OnboardingPage, OnboardingPageContent>() }
        SideEffect { history[content.page] = content }

        AnimatedContent(
            targetState = content.page,
            transitionSpec = {
                val direction = if (forwardTransition) 1 else -1
                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 * direction } +
                    fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 4 * direction } +
                        fadeOut(tween(180))) using SizeTransform(clip = false)
            },
            label = "OnboardingPageTransition",
        ) { targetPage ->
            val pageState = if (targetPage == content.page) content else history[targetPage] ?: content
            OnboardingPageLayout(
                content = pageState,
                paused = paused,
                onPausedChange = { paused = it },
                onShowPrivacy = { showPrivacyDialog = true },
                featureContent = { activePage ->
                    when (activePage) {
                        OnboardingPage.MEDIA_ACCESS -> {
                            GroupedDetailsCard(
                                items = listOf(
                                    Triple(
                                        Icons.Outlined.Folder,
                                        "Find device songs & videos",
                                        if (mediaGranted) "Permission granted" else "Audio, video & folder discovery"
                                    ),
                                    Triple(
                                        Icons.Outlined.Album,
                                        "Read embedded album artwork",
                                        "Show sharp covers and metadata cleanly"
                                    ),
                                )
                            )
                        }

                        OnboardingPage.NOTIFICATIONS -> {
                            GroupedDetailsCard(
                                items = listOf(
                                    Triple(
                                        Icons.Outlined.PlayArrow,
                                        "Reliable background playback",
                                        if (notificationsGranted) "Permission granted" else "Media controls on lock screen"
                                    ),
                                    Triple(
                                        Icons.Outlined.Download,
                                        "Download progress",
                                        "Live status for offline saves"
                                    ),
                                    Triple(
                                        Icons.Outlined.Alarm,
                                        "Music alarms & release alerts",
                                        "Wake up reliably on schedule"
                                    ),
                                )
                            )
                        }

                        OnboardingPage.QUICK_SETUP -> {
                            QuickSetupSection(
                                currentThemeMode = currentThemeMode,
                                onSelectThemeMode = { mode ->
                                    scope.launch { themeManager.saveAppThemeMode(mode) }
                                },
                                defaultStartTab = appearanceState.defaultStartTab,
                                onSelectDefaultStartTab = { tab ->
                                    scope.launch { themeManager.saveDefaultStartTab(tab.key) }
                                },
                                batteryUnrestricted = batteryUnrestricted,
                                onRequestBatteryOptimization = {
                                    val requestIntent = Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(requestIntent) }
                                        .onFailure {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                                )
                                            }
                                        }
                                },
                            )
                        }

                        OnboardingPage.FINISH -> {
                            FinishBackupActions(
                                onSignIn = { onComplete(OnboardingDestination.BACKUP_RESTORE) },
                                onRestore = { onComplete(OnboardingDestination.BACKUP_RESTORE) },
                            )
                        }

                        OnboardingPage.WELCOME -> Unit
                    }
                },
            )
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Permissions", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Offline Media: Audio, video, and images permissions are used strictly on-device to list your local library and covers.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Text(
                        "• Cloud Backup (Optional): Only syncs online playlists, likes, alarms, and preferences if you choose to sign in.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Text(
                        "• Crash & Playback Diagnostics (Optional): When enabled, redacted crash reports (never cookies, tokens, or account secrets) are sent to Firebase Crashlytics to fix bugs faster. You can turn this off anytime in Privacy Settings.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun OnboardingPageLayout(
    content: OnboardingPageContent,
    paused: Boolean,
    onPausedChange: (Boolean) -> Unit,
    onShowPrivacy: () -> Unit,
    featureContent: @Composable (OnboardingPage) -> Unit,
) {
    val context = LocalContext.current
    val welcome = content.page == OnboardingPage.WELCOME
    val stepDescription = "Step ${content.step} of ${content.stepCount}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .semantics {
                paneTitle = content.title
                stateDescription = stepDescription
            },
    ) {
        AnimatedVisibility(
            visible = welcome,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(320)),
        ) {
            WelcomeBackdrop(paused = paused, onFinished = { onPausedChange(true) })
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val wide = maxWidth >= 840.dp && maxWidth > maxHeight
            val gutter = if (wide) 56.dp else 24.dp
            val stageWidth = minOf(maxWidth, 600.dp)
            val availableHeight = maxHeight

            Column(
                modifier = Modifier
                    .width(stageWidth)
                    .fillMaxHeight()
                    .align(Alignment.Center),
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (welcome) Color.Transparent else MaterialTheme.colorScheme.surface),
                    ) {
                        if (welcome) {
                            val selectedIcon = remember { AppIconManager.getCurrentIcon(context) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = gutter, end = (gutter - 12.dp).coerceAtLeast(12.dp), top = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Image(
                                    painter = painterResource(selectedIcon.previewDrawableRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape),
                                )
                                Text("Lytrix Player", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { onPausedChange(!paused) },
                                    shapes = IconButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = if (paused) "Play backdrop" else "Pause backdrop",
                                    )
                                }
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val viewportHeight = maxHeight
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(scrollState)
                                    .heightIn(min = viewportHeight)
                                    .padding(
                                        horizontal = gutter,
                                        vertical = if (availableHeight < 500.dp) 16.dp else 32.dp,
                                    ),
                                verticalArrangement = if (welcome) Arrangement.Bottom else Arrangement.Top,
                            ) {
                                if (!welcome) {
                                    Icon(
                                        imageVector = content.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(Modifier.height(24.dp))
                                }

                                Text(
                                    text = stepDescription,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                                Text(
                                    text = content.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 32.sp,
                                    lineHeight = 40.sp,
                                    modifier = Modifier
                                        .widthIn(max = 540.dp)
                                        .semantics { heading() },
                                )
                                Text(
                                    text = content.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(top = 16.dp)
                                        .widthIn(max = 540.dp),
                                )

                                if (welcome) {
                                    Spacer(Modifier.height(16.dp))
                                    TextButton(
                                        onClick = onShowPrivacy,
                                        shapes = ButtonDefaults.shapes(),
                                    ) {
                                        Text("Privacy & permissions info")
                                    }
                                }

                                featureContent(content.page)

                                content.error?.let { errText ->
                                    Text(
                                        text = errText,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier
                                            .padding(top = 16.dp)
                                            .semantics { liveRegion = LiveRegionMode.Polite },
                                    )
                                }
                            }
                        }
                    }
                }

                OnboardingBottomActions(
                    content = content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = availableHeight * 0.45f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = gutter, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun GroupedDetailsCard(
    items: List<Triple<ImageVector, String, String?>>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEachIndexed { index, (icon, label, subtitle) ->
            val shape = segmentedGroupShape(
                isFirst = index == 0,
                isLast = index == items.lastIndex,
                outer = 20.dp,
                inner = 5.dp,
            )
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSetupSection(
    currentThemeMode: String,
    onSelectThemeMode: (String) -> Unit,
    defaultStartTab: com.musicplayer.lytrix.ui.theme.DefaultStartTab,
    onSelectDefaultStartTab: (com.musicplayer.lytrix.ui.theme.DefaultStartTab) -> Unit,
    batteryUnrestricted: Boolean,
    onRequestBatteryOptimization: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Preview dark, light, or system theme live",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("System", "Dark", "Light").forEach { mode ->
                        val selected = currentThemeMode.equals(mode, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectThemeMode(mode) },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Start page", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Choose where Lytrix opens — Offline or Online streaming",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.musicplayer.lytrix.ui.theme.DefaultStartTab.entries.forEach { tab ->
                        val selected = defaultStartTab == tab
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectDefaultStartTab(tab) },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = !batteryUnrestricted) { onRequestBatteryOptimization() },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = if (batteryUnrestricted) Icons.Filled.Check else Icons.Outlined.BatterySaver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Unrestricted background usage", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (batteryUnrestricted) {
                            "Enabled — music & wake-up alarms stay protected"
                        } else {
                            "Recommended so playback & alarms are not killed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!batteryUnrestricted) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = Color.Transparent,
                        modifier = Modifier.size(1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishBackupActions(
    onSignIn: () -> Unit,
    onRestore: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalButton(
            onClick = onSignIn,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
            Text("Sign in & Cloud Sync", modifier = Modifier.padding(start = 10.dp))
        }
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(Icons.Outlined.SettingsBackupRestore, contentDescription = null)
            Text("Restore from backup", modifier = Modifier.padding(start = 10.dp))
        }
        Text(
            text = "You can adjust all preferences and backups anytime in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun OnboardingBottomActions(
    content: OnboardingPageContent,
    modifier: Modifier = Modifier,
) {
    val secondaryWeight by animateFloatAsState(
        targetValue = if (content.secondaryLabel == null) 0f else 1f,
        animationSpec = tween(320),
        label = "OnboardingSecondaryWeight",
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content.onBack?.let { back ->
            IconButton(
                onClick = back,
                enabled = !content.isWorking,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = content.backLabel)
            }
        }
        if (content.page != OnboardingPage.WELCOME) {
            content.secondaryLabel?.let { secondary ->
                TextButton(
                    onClick = content.onSecondary ?: {},
                    enabled = !content.isWorking,
                    modifier = Modifier
                        .weight(secondaryWeight.coerceAtLeast(0.001f))
                        .heightIn(min = 56.dp),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(secondary)
                }
            } ?: run {
                if (secondaryWeight > 0f) Spacer(Modifier.weight(secondaryWeight))
            }
        }
        Button(
            onClick = content.onPrimary,
            enabled = !content.isWorking,
            modifier = Modifier
                .weight(if (content.page == OnboardingPage.WELCOME) 1f else 3f - secondaryWeight)
                .heightIn(min = if (content.page == OnboardingPage.WELCOME) 64.dp else 56.dp),
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(content.primaryLabel)
            if (content.page == OnboardingPage.WELCOME) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun WelcomeBackdrop(
    paused: Boolean,
    onFinished: () -> Unit,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val motionEnabled = !paused && lifecycleState == Lifecycle.State.RESUMED
    val motion = remember { Animatable(0f) }
    val morph = remember { Morph(MaterialShapes.Cookie7Sided, MaterialShapes.Cookie9Sided) }
    val path = remember { Path() }
    val outline = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface

    LaunchedEffect(motionEnabled, paused) {
        if (motionEnabled) {
            motion.animateTo(0f, tween((9000 * motion.value).toInt(), easing = FastOutSlowInEasing))
            motion.animateTo(1f, repeatable(2, tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse))
            onFinished()
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val progress = motion.value
        val diameter = minOf(size.width * 1.15f, size.height * 0.9f)
        rotate(-24f + progress * 8f, pivot = Offset(size.width * 0.2f, size.height * 0.85f)) {
            drawOval(
                color = outline,
                topLeft = Offset(-size.width * 0.7f, size.height * (0.43f + progress * 0.04f)),
                size = Size(size.width * 2.3f, size.height * 1.3f),
                style = Stroke(1.5.dp.toPx()),
            )
        }
        morph.toPath(progress, path)
        withTransform({
            translate(size.width * 0.8f - diameter / 2, -diameter * (0.48f - progress * 0.12f))
            scale(diameter, diameter, pivot = Offset.Zero)
            rotate(progress * 45f, pivot = Offset(0.5f, 0.5f))
        }) {
            drawPath(path, surface)
            drawPath(path, accent.copy(alpha = 0.06f))
            drawPath(path, outline, style = Stroke(1.5.dp.toPx() / diameter))
        }
    }
}
