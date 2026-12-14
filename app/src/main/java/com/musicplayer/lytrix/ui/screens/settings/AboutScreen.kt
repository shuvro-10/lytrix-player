@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.BuildConfig
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.crash.CrashHandler
import com.musicplayer.lytrix.ui.stats.toPolygonShape
import kotlinx.coroutines.launch

private const val REPO_URL = "https://github.com/shuvro-10/lytrix-player"
private const val RELEASES_URL = "https://github.com/shuvro-10/lytrix-player/releases"
private const val ISSUES_URL = "https://github.com/shuvro-10/lytrix-player/issues"
private const val LICENSE_URL = "https://github.com/shuvro-10/lytrix-player/blob/main/LICENSE"
private const val CREATOR_GITHUB = "https://github.com/shuvro-10"
private const val CREATOR_AVATAR = "https://github.com/shuvro-10.png"
private const val TELEGRAM_SUPPORT_URL = "https://t.me/lytrixsupport"

private data class AboutCreditEntry(
    val name: String,
    val description: String,
    val url: String,
    val shapeIndex: Int,
)

private val aboutCredits = listOf(
    AboutCreditEntry(
        name = "Metrolist",
        description = "Material 3 Expressive UI, Wrapped & InnerTube concepts",
        url = "https://github.com/MetrolistGroup/Metrolist",
        shapeIndex = 0,
    ),
    AboutCreditEntry(
        name = "NewPipeExtractor",
        description = "YouTube stream extraction & audio parsing",
        url = "https://github.com/TeamNewPipe/NewPipeExtractor",
        shapeIndex = 1,
    ),
    AboutCreditEntry(
        name = "SimpMusic & InnerTube",
        description = "Synchronized lyrics providers & API inspiration",
        url = "https://github.com/maxrave-dev/SimpMusic",
        shapeIndex = 2,
    ),
    AboutCreditEntry(
        name = "AndroidX Media3",
        description = "Audio & media playback pipeline",
        url = "https://github.com/androidx/media",
        shapeIndex = 3,
    ),
    AboutCreditEntry(
        name = "MaterialKolor",
        description = "Dynamic Material 3 tonal color palettes",
        url = "https://github.com/jordond/MaterialKolor",
        shapeIndex = 4,
    ),
)

/**
 * Metrolist-inspired About screen for Lytrix Player showing app build info,
 * quick project links, creator profile sheet, open-source credits, and legal terms.
 */
@Composable
fun AboutScreen(
    title: String = "About Lytrix Player",
    onNavigateBack: () -> Unit,
    onNavigateToUpdates: (() -> Unit)? = null,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showTermsDialog by remember { mutableStateOf(false) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var logoTapCount by rememberSaveable { mutableIntStateOf(0) }

    val arch = remember {
        Build.SUPPORTED_ABIS.firstOrNull()?.uppercase() ?: "ARM64"
    }
    val openUrl: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppHeaderCard(
                version = "v${BuildConfig.VERSION_NAME}",
                architecture = arch,
                isDebug = BuildConfig.DEBUG,
                onLogoClick = {
                    if (++logoTapCount >= 3) {
                        logoTapCount = 0
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                "Lytrix Player v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • $arch"
                            )
                        }
                    }
                },
            )

            AboutCommunityRow(
                onOpenTelegram = { openUrl(TELEGRAM_SUPPORT_URL) },
                onOpenRepo = { openUrl(REPO_URL) },
                onOpenReleases = { openUrl(RELEASES_URL) },
                onOpenIssues = { openUrl(ISSUES_URL) },
            )

            AboutSectionHeader("Creator & Developer")
            CreatorCard(onClick = { showCreatorSheet = true })

            AboutSectionHeader("App & Legal")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AboutSegmentedRow(
                    title = "Check for Updates",
                    subtitle = "Current version v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    icon = Icons.Outlined.SystemUpdate,
                    isFirst = true,
                    isLast = false,
                    onClick = {
                        if (onNavigateToUpdates != null) {
                            onNavigateToUpdates()
                        } else {
                            openUrl(RELEASES_URL)
                        }
                    },
                )
                AboutSegmentedRow(
                    title = "Crash & Playback Logs",
                    subtitle = "Inspect, copy, or send diagnostic logs to support",
                    icon = Icons.Outlined.History,
                    isFirst = false,
                    isLast = false,
                    onClick = { CrashHandler.openLogs(context) },
                )
                AboutSegmentedRow(
                    title = "Telegram Support",
                    subtitle = "@lytrixsupport • Help, feedback & bug reports",
                    icon = Icons.AutoMirrored.Outlined.Send,
                    isFirst = false,
                    isLast = false,
                    onClick = { openUrl(TELEGRAM_SUPPORT_URL) },
                )
                AboutSegmentedRow(
                    title = "Terms and Conditions",
                    subtitle = "Privacy, cloud sync, APIs & third-party disclaimer",
                    icon = Icons.Outlined.Description,
                    isFirst = false,
                    isLast = false,
                    onClick = { showTermsDialog = true },
                )
                AboutSegmentedRow(
                    title = "Open Source License",
                    subtitle = "GNU General Public License v3.0 (GPL-3.0)",
                    icon = Icons.Outlined.Gavel,
                    isFirst = false,
                    isLast = true,
                    onClick = { openUrl(LICENSE_URL) },
                )
            }

            AboutSectionHeader("Credits & Open Source")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                aboutCredits.forEachIndexed { index, credit ->
                    CreditSegmentedRow(
                        credit = credit,
                        isFirst = index == 0,
                        isLast = index == aboutCredits.lastIndex,
                        onClick = { openUrl(credit.url) },
                    )
                }
            }

            Text(
                text = "Copyright © 2026 Shuvro (shuvro-10) • Licensed under GPL-3.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { openUrl(LICENSE_URL) }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
            )
        }
    }

    if (showCreatorSheet) {
        CreatorInfoSheet(
            onDismiss = { showCreatorSheet = false },
            onOpenUrl = openUrl,
        )
    }

    if (showTermsDialog) {
        TermsConditionsSheet(onDismiss = { showTermsDialog = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppHeaderCard(
    version: String,
    architecture: String,
    isDebug: Boolean,
    onLogoClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val watermark = rememberVectorPainter(Icons.Rounded.MusicNote)

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .diagonalLogoStripes(watermark, colorScheme.primary.copy(alpha = 0.08f))
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Surface(
                onClick = onLogoClick,
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surfaceContainerHighest,
                tonalElevation = 4.dp,
                modifier = Modifier.size(112.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = "Lytrix Player",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Lytrix Player",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Material 3 Music & Cinema Player",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AboutInfoBadge(
                    label = version,
                    containerColor = colorScheme.surfaceContainerHighest,
                    contentColor = colorScheme.onSurfaceVariant,
                )
                AboutInfoBadge(
                    label = architecture,
                    containerColor = colorScheme.surfaceContainerHighest,
                    contentColor = colorScheme.onSurfaceVariant,
                )
                AboutInfoBadge(
                    label = if (isDebug) "Debug" else "Stable",
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

private fun Modifier.diagonalLogoStripes(
    painter: Painter,
    tint: Color,
): Modifier = drawWithCache {
    val iconSize = 20.dp.toPx()
    val columnSpacing = 38.dp.toPx()
    val rowSpacing = 54.dp.toPx()
    val colorFilter = ColorFilter.tint(tint, BlendMode.SrcIn)
    val reach = size.width + size.height
    onDrawBehind {
        clipRect {
            rotate(-45f) {
                var row = 0
                var y = center.y - reach
                while (y < center.y + reach) {
                    var x = center.x - reach + if (row % 2 == 0) 0f else columnSpacing / 2
                    while (x < center.x + reach) {
                        translate(x, y) {
                            with(painter) {
                                draw(Size(iconSize, iconSize), colorFilter = colorFilter)
                            }
                        }
                        x += columnSpacing
                    }
                    y += rowSpacing
                    row++
                }
            }
        }
    }
}

@Composable
private fun AboutInfoBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutCommunityRow(
    onOpenTelegram: () -> Unit,
    onOpenRepo: () -> Unit,
    onOpenReleases: () -> Unit,
    onOpenIssues: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 2,
    ) {
        CommunityActionPill(
            label = "Telegram",
            icon = Icons.AutoMirrored.Outlined.Send,
            onClick = onOpenTelegram,
            modifier = Modifier.weight(1f),
        )
        CommunityActionPill(
            label = "GitHub",
            icon = Icons.Outlined.Code,
            onClick = onOpenRepo,
            modifier = Modifier.weight(1f),
        )
        CommunityActionPill(
            label = "Releases",
            icon = Icons.Outlined.NewReleases,
            onClick = onOpenReleases,
            modifier = Modifier.weight(1f),
        )
        CommunityActionPill(
            label = "Issues",
            icon = Icons.Outlined.BugReport,
            onClick = onOpenIssues,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CommunityActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun CreatorCard(onClick: () -> Unit) {
    val avatarShape = remember { MaterialShapes.Cookie9Sided.toPolygonShape() }
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CreatorAvatar(
                shape = avatarShape,
                size = 60.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shuvro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "Creator & Lead Developer • @shuvro-10",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CreatorAvatar(
    shape: Shape,
    size: androidx.compose.ui.unit.Dp,
) {
    Surface(
        modifier = Modifier.size(size),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 4.dp,
    ) {
        AsyncImage(
            model = CREATOR_AVATAR,
            contentDescription = "Shuvro",
            placeholder = painterResource(id = R.drawable.app_icon),
            error = painterResource(id = R.drawable.app_icon),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
        )
    }
}

@Composable
private fun AboutSegmentedRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val shape = segmentedGroupShape(isFirst = isFirst, isLast = isLast)
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        shape = shape,
        color = colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CreditSegmentedRow(
    credit: AboutCreditEntry,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val shape = segmentedGroupShape(isFirst = isFirst, isLast = isLast)
    val badgeShape = remember(credit.shapeIndex) {
        when (credit.shapeIndex % 4) {
            0 -> MaterialShapes.Cookie4Sided
            1 -> MaterialShapes.Cookie6Sided
            2 -> MaterialShapes.Sunny
            else -> MaterialShapes.Cookie9Sided
        }.toPolygonShape()
    }
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        shape = shape,
        color = colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = badgeShape,
                color = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = credit.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = credit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = credit.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun CreatorInfoSheet(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val avatarShape = remember { MaterialShapes.Cookie9Sided.toPolygonShape() }
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CreatorAvatar(shape = avatarShape, size = 88.dp)

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Shuvro",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
            )

            Text(
                text = "Creator & Lead Developer • @shuvro-10",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.primary,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Built Lytrix Player for seamless offline + online music playback, synced lyrics, and Material 3 Expressive visuals.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AboutSegmentedRow(
                    title = "GitHub Profile",
                    subtitle = CREATOR_GITHUB,
                    icon = Icons.Outlined.Person,
                    isFirst = true,
                    isLast = false,
                    onClick = {
                        onDismiss()
                        onOpenUrl(CREATOR_GITHUB)
                    },
                )
                AboutSegmentedRow(
                    title = "Telegram Support",
                    subtitle = "@lytrixsupport",
                    icon = Icons.AutoMirrored.Outlined.Send,
                    isFirst = false,
                    isLast = false,
                    onClick = {
                        onDismiss()
                        onOpenUrl(TELEGRAM_SUPPORT_URL)
                    },
                )
                AboutSegmentedRow(
                    title = "Lytrix Player Repository",
                    subtitle = REPO_URL,
                    icon = Icons.Outlined.Code,
                    isFirst = false,
                    isLast = true,
                    onClick = {
                        onDismiss()
                        onOpenUrl(REPO_URL)
                    },
                )
            }
        }
    }
}

@Composable
private fun TermsConditionsSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val clauses = remember {
        listOf(
            "1. Acceptance of Terms" to
                "By using Lytrix Player, you agree to these terms. The app is provided free and open-source under the GNU General Public License v3.0 (GPL-3.0).",
            "2. Local Data & Cloud Backup" to
                "Your local library, listening history, playlists, and settings remain stored on your device. If you sign in with Firebase, cloud backup & Listen Together room state sync securely to your Firebase account.",
            "3. Account Cookies & Credentials" to
                "Optional YouTube Music and Spotify session cookies (such as sp_dc or InnerTube cookies) are stored privately in on-device storage solely to fetch your library, canvas, and lyrics—never uploaded to third-party servers.",
            "4. Third-Party Services & Media" to
                "Online audio/video streams, lyrics, artwork, SponsorBlock segments, and AI lyrics translations come from external APIs (YouTube/InnerTube, JioSaavn, Spotify, LRCLIB, Gemini). Lytrix does not own or host any media.",
            "5. App Updates & Diagnostic Logs" to
                "Optional in-app updates download official APKs from GitHub Releases. Crash and playback diagnostic logs automatically strip cookies and tokens before you share them.",
            "6. Disclaimer" to
                "Lytrix Player is provided \"as is\" without warranties of any kind. Please respect copyright laws and third-party terms when streaming online content.",
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Terms & Privacy Policy",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            Text(
                text = "Updated for v${BuildConfig.VERSION_NAME} • Local, Cloud & Third-Party APIs",
                style = MaterialTheme.typography.bodySmall,
                color = cs.primary,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                clauses.forEachIndexed { index, (heading, body) ->
                    Surface(
                        shape = segmentedGroupShape(index == 0, index == clauses.lastIndex),
                        color = cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("I Agree & Close")
            }
        }
    }
}
