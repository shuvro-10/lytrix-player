package com.musicplayer.lytrix.ui.screens.settings

import com.musicplayer.lytrix.ui.clearLocalListenHistory
import com.musicplayer.lytrix.ui.clearOnlineListenHistory
import com.musicplayer.lytrix.ui.clearSearchHistory

import com.musicplayer.lytrix.ui.PlayerViewModel

import com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.ui.screens.settings.ExpressiveSwitch
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreen
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenGroup
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenItem
import compose.icons.TablerIcons
import compose.icons.tablericons.Bug
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.EyeOff
import compose.icons.tablericons.History
import compose.icons.tablericons.PlayerPause
import compose.icons.tablericons.Search
import compose.icons.tablericons.Trash
import compose.icons.tablericons.Video
import kotlinx.coroutines.launch

@Composable
fun PrivacySettingsScreen(
    viewModel: PlayerViewModel? = null,
    onNavigateBack: () -> Unit,
    onNavigateToNotInterested: () -> Unit = {},
    onNavigateToBlockedArtists: () -> Unit = {},
) {
    BackHandler { onNavigateBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val privacyManager = remember { PrivacyPreferencesManager(context) }
    val appPrefs = remember { context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE) }

    val pauseOnlineListenHistory by privacyManager.pauseListenHistory.collectAsState(
        initial = PrivacyPreferencesManager.isPauseListenHistory(context),
    )
    val pauseLocalListenHistory by privacyManager.pauseLocalListenHistory.collectAsState(
        initial = PrivacyPreferencesManager.isPauseLocalListenHistory(context),
    )
    val pauseSearchHistory by privacyManager.pauseSearchHistory.collectAsState(
        initial = PrivacyPreferencesManager.isPauseSearchHistory(context),
    )
    val disableScreenshot by privacyManager.disableScreenshot.collectAsState(
        initial = PrivacyPreferencesManager.isDisableScreenshot(context),
    )
    val crashReportingEnabled by privacyManager.crashReportingEnabled.collectAsState(
        initial = PrivacyPreferencesManager.isCrashReportingEnabled(context),
    )
    val queueYtmHistoryOffline by privacyManager.queueYouTubeHistoryWhenOffline.collectAsState(
        initial = PrivacyPreferencesManager.isQueueYtmHistoryOffline(context),
    )
    var showLocalVideoHistory by remember {
        mutableStateOf(appPrefs.getBoolean("show_video_history", true))
    }

    var showClearOnlineListenDialog by remember { mutableStateOf(false) }
    var showClearLocalListenDialog by remember { mutableStateOf(false) }
    var showClearSearchDialog by remember { mutableStateOf(false) }

    val hiddenCount = viewModel?.notInterestedSongs?.collectAsState()?.value?.size ?: 0
    val playbackLocaleCfg by com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.observe(context).collectAsState()
    val blockedArtistsCount = playbackLocaleCfg.blockedArtists.size

    @Composable
    fun privacySwitchItem(
        title: String,
        description: String? = null,
        icon: ImageVector,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
    ): SettingsSubScreenItem = SettingsSubScreenItem(
        title = title,
        description = description,
        icon = icon,
        checked = checked,
        trailingContent = {
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics { },
            )
        },
        onClick = { onCheckedChange(!checked) },
    )

    @Composable
    fun privacyActionItem(
        title: String,
        description: String? = null,
        icon: ImageVector,
        trailingIcon: ImageVector? = null,
        onClick: () -> Unit,
    ): SettingsSubScreenItem = SettingsSubScreenItem(
        title = title,
        description = description,
        icon = icon,
        trailingContent = trailingIcon?.let { tIcon ->
            {
                Icon(
                    imageVector = tIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        onClick = onClick,
    )

    if (showClearOnlineListenDialog) {
        AlertDialog(
            onDismissRequest = { showClearOnlineListenDialog = false },
            title = { Text("Clear online listen history", fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.clear_online_listen_history_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel?.clearOnlineListenHistory(context)
                        Toast.makeText(context, "Online listen history cleared", Toast.LENGTH_SHORT).show()
                        showClearOnlineListenDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearOnlineListenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (showClearLocalListenDialog) {
        AlertDialog(
            onDismissRequest = { showClearLocalListenDialog = false },
            title = { Text("Clear local listen history", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Are you sure you want to clear listening history for local songs? This will reset Recently Played and Most Played for all local tracks.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel?.clearLocalListenHistory(context)
                        Toast.makeText(context, "Local listen history cleared", Toast.LENGTH_SHORT).show()
                        showClearLocalListenDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLocalListenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (showClearSearchDialog) {
        AlertDialog(
            onDismissRequest = { showClearSearchDialog = false },
            title = { Text("Clear online search history", fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.clear_search_history_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel?.clearSearchHistory(context)
                        Toast.makeText(context, "Online search history cleared", Toast.LENGTH_SHORT).show()
                        showClearSearchDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearSearchDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            shape = RoundedCornerShape(20.dp),
        )
    }

    SettingsSubScreen(
        title = stringResource(R.string.privacy),
        onNavigateBack = onNavigateBack,
    ) {
        SettingsSubScreenGroup(
            title = "Online history",
            description = "Controls for YouTube, JioSaavn, podcasts & online search",
            items = listOf(
                privacySwitchItem(
                    title = "Pause online listen history",
                    description = "Pause tracking history for online tracks & streams",
                    icon = TablerIcons.PlayerPause,
                    checked = pauseOnlineListenHistory,
                    onCheckedChange = { checked ->
                        scope.launch { privacyManager.setPauseListenHistory(checked) }
                    },
                ),
                privacySwitchItem(
                    title = "Queue YouTube history when offline",
                    description = "Save YouTube Music plays while offline and sync them when reconnected",
                    icon = TablerIcons.History,
                    checked = queueYtmHistoryOffline,
                    onCheckedChange = { checked ->
                        scope.launch { privacyManager.setQueueYouTubeHistoryWhenOffline(checked) }
                    },
                ),
                SettingsSubScreenItem(
                    title = "History duration",
                    description = "Minimum seconds played before counting in history (${playbackLocaleCfg.historyDurationSeconds}s)",
                    icon = TablerIcons.History,
                    trailingContent = {
                        Text(
                            text = "${playbackLocaleCfg.historyDurationSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    bottomContent = {
                        Slider(
                            value = playbackLocaleCfg.historyDurationSeconds.toFloat(),
                            onValueChange = { raw ->
                                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences
                                    .setHistoryDurationSeconds(context, raw.toInt())
                            },
                            valueRange = 5f..60f,
                            steps = 10,
                            enabled = !pauseLocalListenHistory,
                        )
                    },
                    onClick = {
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setHistoryDurationSeconds(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.DEFAULT_HISTORY_DURATION_SECONDS,
                        )
                    },
                ),
                privacyActionItem(
                    title = "Clear online listen history",
                    description = "Clear recently played online tracks",
                    icon = TablerIcons.Trash,
                    onClick = { showClearOnlineListenDialog = true },
                ),
                privacySwitchItem(
                    title = "Pause online search history",
                    description = "Pause saving online search queries",
                    icon = TablerIcons.Search,
                    checked = pauseSearchHistory,
                    onCheckedChange = { checked ->
                        scope.launch { privacyManager.setPauseSearchHistory(checked) }
                    },
                ),
                privacySwitchItem(
                    title = "Hide recent searches",
                    description = "Hide recent search queries & cards without deleting history",
                    icon = TablerIcons.EyeOff,
                    checked = playbackLocaleCfg.hideRecentSearches,
                    onCheckedChange = { checked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_HIDE_RECENT_SEARCHES,
                            checked,
                        )
                    },
                ),
                privacyActionItem(
                    title = "Clear online search history",
                    description = "Delete saved online search suggestions",
                    icon = TablerIcons.Trash,
                    onClick = { showClearSearchDialog = true },
                ),
                privacyActionItem(
                    title = "Not interested songs",
                    description = if (hiddenCount > 0) "$hiddenCount songs hidden" else "No songs hidden",
                    icon = TablerIcons.EyeOff,
                    trailingIcon = TablerIcons.ChevronRight,
                    onClick = onNavigateToNotInterested,
                ),
                privacyActionItem(
                    title = "Blocked artists",
                    description = if (blockedArtistsCount > 0) "$blockedArtistsCount artists blocked" else "No artists blocked",
                    icon = TablerIcons.EyeOff,
                    trailingIcon = TablerIcons.ChevronRight,
                    onClick = onNavigateToBlockedArtists,
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = "Local playback history",
            description = "Separate controls for audio & video files stored on this device",
            items = listOf(
                privacySwitchItem(
                    title = "Pause local listen history",
                    description = "Pause tracking Recently & Most Played for local audio files",
                    icon = TablerIcons.History,
                    checked = pauseLocalListenHistory,
                    onCheckedChange = { checked ->
                        scope.launch { privacyManager.setPauseLocalListenHistory(checked) }
                    },
                ),
                privacyActionItem(
                    title = "Clear local listen history",
                    description = "Reset Recently Played and Most Played for local songs",
                    icon = TablerIcons.Trash,
                    onClick = { showClearLocalListenDialog = true },
                ),
                privacySwitchItem(
                    title = "Local video playback history",
                    description = "Keep track of recently watched device videos on the Videos tab",
                    icon = TablerIcons.Video,
                    checked = showLocalVideoHistory,
                    onCheckedChange = { checked ->
                        showLocalVideoHistory = checked
                        appPrefs.edit().putBoolean("show_video_history", checked).apply()
                    },
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = stringResource(R.string.misc),
            items = listOf(
                privacySwitchItem(
                    title = stringResource(R.string.disable_screenshot),
                    description = stringResource(R.string.disable_screenshot_desc),
                    icon = Icons.Rounded.NoPhotography,
                    checked = disableScreenshot,
                    onCheckedChange = { checked ->
                        scope.launch {
                            privacyManager.setDisableScreenshot(checked)
                            val act = context as? Activity
                            if (checked) {
                                act?.window?.setFlags(
                                    WindowManager.LayoutParams.FLAG_SECURE,
                                    WindowManager.LayoutParams.FLAG_SECURE,
                                )
                            } else {
                                act?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        }
                    },
                ),
                privacySwitchItem(
                    title = stringResource(R.string.crash_reporting),
                    description = stringResource(R.string.crash_reporting_desc),
                    icon = TablerIcons.Bug,
                    checked = crashReportingEnabled,
                    onCheckedChange = { checked ->
                        scope.launch { privacyManager.setCrashReportingEnabled(checked) }
                    },
                ),
            ),
        )
    }
}
