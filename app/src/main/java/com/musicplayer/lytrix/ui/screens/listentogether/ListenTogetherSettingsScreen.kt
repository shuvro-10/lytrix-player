@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package com.musicplayer.lytrix.ui.screens.listentogether

import com.musicplayer.lytrix.ui.PlayerViewModel

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.musicplayer.lytrix.listentogether.metro.MetroLogEntry
import com.musicplayer.lytrix.listentogether.metro.MetroRoomRole
import com.musicplayer.lytrix.listentogether.metro.MetroServerEntry
import com.musicplayer.lytrix.listentogether.metro.isAllowedMetroServerUrl
import com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MeldButtonRadius = RoundedCornerShape(100.dp)
private val MeldGroupShape = RoundedCornerShape(20.dp)

private enum class MetroSettingsPage {
    SETTINGS,
    SERVER,
    BLOCKED_USERS,
    LOGS,
}

@Composable
fun MetroSettingsScreen(
    viewModel: PlayerViewModel,
    accentColor: Color,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val metro = viewModel.metroManager
    val clipboardManager = LocalClipboardManager.current

    var page by remember { mutableStateOf(MetroSettingsPage.SETTINGS) }

    val handleBack = {
        if (page == MetroSettingsPage.SETTINGS) {
            onNavigateBack()
        } else {
            page = MetroSettingsPage.SETTINGS
        }
    }

    BackHandler(enabled = true) { handleBack() }

    when (page) {
        MetroSettingsPage.SETTINGS -> {
            MetroSettingsMainPage(
                metro = metro,
                onNavigateBack = handleBack,
                onNavigateToServer = { page = MetroSettingsPage.SERVER },
                onNavigateToBlockedUsers = { page = MetroSettingsPage.BLOCKED_USERS },
                onNavigateToLogs = { page = MetroSettingsPage.LOGS },
                onShowMessage = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
            )
        }

        MetroSettingsPage.SERVER -> {
            MetroServerSubPage(
                metro = metro,
                onNavigateBack = handleBack,
            )
        }

        MetroSettingsPage.BLOCKED_USERS -> {
            MetroBlockedUsersSubPage(
                metro = metro,
                onNavigateBack = handleBack,
            )
        }

        MetroSettingsPage.LOGS -> {
            MetroLogsSubPage(
                metro = metro,
                onNavigateBack = handleBack,
                onCopyText = { text ->
                    clipboardManager.setText(AnnotatedString(text))
                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                },
                onShareText = { logText ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, logText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share logs"))
                    }
                },
            )
        }
    }
}

@Composable
private fun MetroSettingsMainPage(
    metro: com.musicplayer.lytrix.listentogether.metro.MetroManager,
    onNavigateBack: () -> Unit,
    onNavigateToServer: () -> Unit,
    onNavigateToBlockedUsers: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val enabled by metro.enabled.collectAsState()
    val username by metro.username.collectAsState()
    val serverUrl by metro.serverUrl.collectAsState()
    val servers by metro.servers.collectAsState()
    val blockedUsers by metro.blockedUsers.collectAsState()
    val autoApproveJoins by metro.autoApproveJoins.collectAsState()
    val autoApproveSuggestions by metro.autoApproveSuggestions.collectAsState()
    val syncHostVolume by metro.syncHostVolume.collectAsState()
    val role by metro.roomRole.collectAsState()
    val inRoom = role != MetroRoomRole.NONE
    val connectionSettingsEnabled = enabled && !inRoom
    val safeRoomSettingsEnabled = enabled

    var showUsernameDialog by remember { mutableStateOf(false) }
    var showServerChoiceDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val selectedServer = servers.firstOrNull { it.url.equals(serverUrl, ignoreCase = true) }

    MeldLtSettingsSubScreen(
        title = "Listen Together",
        onNavigateBack = onNavigateBack,
    ) {
        // Master switch card (matches Meld mainSwitch group)
        MeldLtSettingsGroup(
            items = listOf(
                MeldLtSettingsItem(
                    title = "Listen Together",
                    description = "Listen to music together with friends in real time.",
                    trailingContent = {
                        Switch(
                            checked = enabled,
                            onCheckedChange = { metro.setEnabled(it) },
                        )
                    },
                    onClick = { metro.setEnabled(!enabled) },
                ),
            ),
        )

        // Account group (Username & Server stay locked while in an active room)
        MeldLtSettingsGroup(
            title = "Account",
            enabled = enabled,
            items = listOf(
                MeldLtSettingsItem(
                    title = "Username",
                    description = if (inRoom) "${username.ifBlank { "Not set" }} · Leave room to edit" else username.ifBlank { "Not set" },
                    onClick = {
                        if (inRoom) {
                            onShowMessage("Cannot edit username while in a room")
                        } else {
                            showUsernameDialog = true
                        }
                    },
                ),
                MeldLtSettingsItem(
                    title = "Server",
                    description = if (inRoom) {
                        "${selectedServer?.name ?: serverUrl} · Leave room to change"
                    } else {
                        selectedServer?.let { "${it.name} · ${it.location}" } ?: serverUrl
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {
                        if (inRoom) {
                            onShowMessage("Cannot change server while in a room")
                        } else {
                            showServerChoiceDialog = true
                        }
                    },
                ),
            ),
        )

        // Settings group (safe to configure even while inside an active room)
        MeldLtSettingsGroup(
            title = "Settings",
            enabled = safeRoomSettingsEnabled,
            items = listOf(
                MeldLtSettingsItem(
                    title = "Auto-approve join requests",
                    trailingContent = {
                        Switch(
                            checked = autoApproveJoins,
                            enabled = safeRoomSettingsEnabled,
                            onCheckedChange = { metro.setAutoApproveJoins(it) },
                        )
                    },
                    onClick = { metro.setAutoApproveJoins(!autoApproveJoins) },
                ),
                MeldLtSettingsItem(
                    title = "Auto-approve song suggestions",
                    description = "Automatically add tracks suggested by friends to the queue.",
                    trailingContent = {
                        Switch(
                            checked = autoApproveSuggestions,
                            enabled = safeRoomSettingsEnabled,
                            onCheckedChange = { metro.setAutoApproveSuggestions(it) },
                        )
                    },
                    onClick = { metro.setAutoApproveSuggestions(!autoApproveSuggestions) },
                ),
                MeldLtSettingsItem(
                    title = "Sync host volume",
                    description = "Match your playback volume to the room host.",
                    trailingContent = {
                        Switch(
                            checked = syncHostVolume,
                            enabled = safeRoomSettingsEnabled,
                            onCheckedChange = { metro.setSyncHostVolume(it) },
                        )
                    },
                    onClick = { metro.setSyncHostVolume(!syncHostVolume) },
                ),
                MeldLtSettingsItem(
                    title = "Blocked users",
                    description = if (blockedUsers.isNotEmpty()) {
                        "Manage blocked users · ${blockedUsers.size} blocked"
                    } else {
                        "Manage blocked users"
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = onNavigateToBlockedUsers,
                ),
                MeldLtSettingsItem(
                    title = "How it works",
                    description = "Learn how host and guest playback sync works.",
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = { showHelpDialog = true },
                ),
            ),
        )

        // Advanced group (Server URL locked mid-room; Logs always safe to inspect)
        MeldLtSettingsGroup(
            title = "Advanced",
            enabled = enabled,
            items = listOf(
                MeldLtSettingsItem(
                    title = "Server URL",
                    description = if (inRoom) {
                        "Leave room to edit · $serverUrl"
                    } else {
                        "Manage and add custom servers · $serverUrl"
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {
                        if (connectionSettingsEnabled) {
                            onNavigateToServer()
                        } else if (inRoom) {
                            onShowMessage("Cannot change server while in a room")
                        }
                    },
                ),
                MeldLtSettingsItem(
                    title = "Server logs",
                    description = "View connection and sync logs.",
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = onNavigateToLogs,
                ),
            ),
        )
    }

    if (showUsernameDialog) {
        MeldListenTogetherTextDialog(
            title = "Username",
            label = "Username",
            value = username,
            confirmText = "Save",
            onDismiss = { showUsernameDialog = false },
            onConfirm = {
                metro.setUsername(it)
                showUsernameDialog = false
            },
        )
    }

    if (showServerChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showServerChoiceDialog = false },
            title = { Text("Server") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    servers.forEach { server ->
                        val isSelected = server.url.equals(serverUrl, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    metro.setServerUrl(server.url)
                                    showServerChoiceDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    metro.setServerUrl(server.url)
                                    showServerChoiceDialog = false
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${server.name} (${server.location})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = server.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerChoiceDialog = false }, shapes = ButtonDefaults.shapes()) {
                    Text("Close")
                }
            },
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("How it works") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Start a room to share live playback with friends over a synchronized WebSocket session.")
                    Text(
                        "• Share the 8-character room code or invite link.\n" +
                            "• Host controls play, pause, seek, and queue changes for everyone.\n" +
                            "• Guests can suggest tracks to add to the queue.\n" +
                            "• Both devices stay locked to the same timestamp automatically."
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }, shapes = ButtonDefaults.shapes()) {
                    Text("OK")
                }
            },
        )
    }
}

@Composable
private fun MetroServerSubPage(
    metro: com.musicplayer.lytrix.listentogether.metro.MetroManager,
    onNavigateBack: () -> Unit,
) {
    val servers by metro.servers.collectAsState()
    val selectedServerUrl by metro.serverUrl.collectAsState()

    var showCustomServerDialog by remember { mutableStateOf(false) }
    var pendingUnencryptedServer by remember { mutableStateOf<String?>(null) }
    var editingServer by remember { mutableStateOf<MetroServerEntry?>(null) }

    MeldLtSettingsSubScreen(
        title = "Server",
        onNavigateBack = onNavigateBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCustomServerDialog = true },
                shape = MeldButtonRadius,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add custom server") },
            )
        },
    ) {
        MeldLtSettingsGroupHeader(title = "Servers")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            servers.forEach { server ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MeldGroupShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    MeldServerRow(
                        server = server,
                        selected = server.url.equals(selectedServerUrl, ignoreCase = true),
                        onClick = {
                            if (server.url.startsWith("ws://", ignoreCase = true)) {
                                pendingUnencryptedServer = server.url
                            } else {
                                metro.setServerUrl(server.url)
                            }
                        },
                        onEdit = if (server.isCustom) ({ editingServer = server }) else null,
                        onRemove = if (server.isCustom) ({ metro.removeCustomServer(server.url) }) else null,
                    )
                }
            }
        }
    }

    if (showCustomServerDialog) {
        MeldListenTogetherTextDialog(
            title = "Add custom server",
            label = "Server URL",
            value = "",
            confirmText = "Save",
            isValid = ::isAllowedMetroServerUrl,
            errorMessage = "Enter a valid ws:// or wss:// server URL",
            onDismiss = { showCustomServerDialog = false },
            onConfirm = { url ->
                if (url.startsWith("ws://", ignoreCase = true)) {
                    pendingUnencryptedServer = url
                } else {
                    metro.addCustomServer(url)
                    showCustomServerDialog = false
                }
            },
        )
    }

    pendingUnencryptedServer?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingUnencryptedServer = null },
            title = { Text("Unencrypted server") },
            text = { Text("This server uses ws:// without encryption. Only connect to servers you trust.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (showCustomServerDialog) {
                            metro.addCustomServer(url)
                        } else {
                            metro.setServerUrl(url)
                        }
                        pendingUnencryptedServer = null
                        showCustomServerDialog = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(if (showCustomServerDialog) "Save" else "Connect") }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnencryptedServer = null }, shapes = ButtonDefaults.shapes()) {
                    Text("Cancel")
                }
            },
        )
    }

    editingServer?.let { server ->
        var nameText by remember(server.url) { mutableStateOf(server.name) }
        var operatorText by remember(server.url) { mutableStateOf(server.operator) }
        AlertDialog(
            onDismissRequest = { editingServer = null },
            title = { Text("Edit server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("Server name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = operatorText,
                        onValueChange = { operatorText = it },
                        label = { Text("Maintainer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameText.isNotBlank() && operatorText.isNotBlank(),
                    onClick = {
                        if (metro.updateCustomServerMetadata(server.url, nameText, operatorText)) {
                            editingServer = null
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingServer = null }, shapes = ButtonDefaults.shapes()) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun MeldServerRow(
    server: MetroServerEntry,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.weight(1f)) {
            Text(server.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${server.location} - ${server.operator}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                server.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        onEdit?.let {
            IconButton(onClick = it, shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.Default.Edit, contentDescription = "Edit server")
            }
        }
        onRemove?.let {
            IconButton(onClick = it, shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.Default.Delete, contentDescription = "Remove server")
            }
        }
    }
}

@Composable
private fun MetroBlockedUsersSubPage(
    metro: com.musicplayer.lytrix.listentogether.metro.MetroManager,
    onNavigateBack: () -> Unit,
) {
    val blockedUsers by metro.blockedUsers.collectAsState()
    var showBlockDialog by remember { mutableStateOf(false) }

    MeldLtSettingsSubScreen(
        title = "Blocked users",
        onNavigateBack = onNavigateBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showBlockDialog = true },
                shape = MeldButtonRadius,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Block") },
            )
        },
    ) {
        if (blockedUsers.isEmpty()) {
            Text(
                text = "No blocked users.",
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            MeldLtSettingsGroup(
                title = "Users",
                items = blockedUsers.sorted().map { blockedName ->
                    MeldLtSettingsItem(
                        title = blockedName,
                        trailingContent = {
                            IconButton(
                                onClick = { metro.unblockUser(blockedName) },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Unblock")
                            }
                        },
                    )
                },
            )
        }
    }

    if (showBlockDialog) {
        MeldListenTogetherTextDialog(
            title = "Block",
            label = "Username to block",
            value = "",
            confirmText = "Block",
            onDismiss = { showBlockDialog = false },
            onConfirm = {
                metro.blockUser(it)
                showBlockDialog = false
            },
        )
    }
}

@Composable
private fun MetroLogsSubPage(
    metro: com.musicplayer.lytrix.listentogether.metro.MetroManager,
    onNavigateBack: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
) {
    val logs by metro.logs.collectAsState()
    val logText = remember(logs) { logs.toMeldShareText() }
    val logScrollState = rememberScrollState()

    MeldLtSettingsSubScreen(
        title = "Logs",
        onNavigateBack = onNavigateBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { metro.clearLogs() },
                shape = MeldButtonRadius,
                icon = { Icon(Icons.Filled.Close, contentDescription = null) },
                text = { Text("Clear") },
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { onShareText(logText) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share logs")
            }
            IconButton(
                onClick = { onCopyText(logText) },
                modifier = Modifier.size(48.dp),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy logs")
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 560.dp),
            shape = MeldGroupShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = logText.ifBlank { "No logs yet." },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(logScrollState),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun List<MetroLogEntry>.toMeldShareText(): String {
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return joinToString("\n") { entry ->
        "[${fmt.format(Date(entry.timestamp))}] [${entry.level}] ${entry.message}"
    }
}

// =====================================================================
// Shared Meld Listen Together Segmented Settings & Dialog Components
// =====================================================================

@Composable
internal fun MeldLtSettingsSubScreen(
    title: String,
    onNavigateBack: (() -> Unit)?,
    bottomInset: Dp = 0.dp,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            Box(Modifier.padding(bottom = bottomInset).navigationBarsPadding()) {
                floatingActionButton()
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .focusGroup()
                .padding(top = 16.dp, bottom = 96.dp + bottomInset)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
internal fun MeldLtSettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 32.dp, top = 24.dp, bottom = 4.dp),
    )
}

@Composable
internal fun MeldLtSettingsGroup(
    title: String? = null,
    enabled: Boolean = true,
    items: List<MeldLtSettingsItem>,
    horizontalPadding: Dp = 16.dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup()
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp + if (horizontalPadding == 0.dp) 0.dp else 0.dp, end = 32.dp, top = 8.dp, bottom = 12.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { index, item ->
                MeldLtSettingsItemRow(
                    item = item,
                    enabled = enabled,
                    isFirst = index == 0,
                    isLast = index == items.lastIndex,
                    horizontalPadding = horizontalPadding,
                )
            }
        }
    }
}

@Composable
private fun MeldLtSettingsItemRow(
    item: MeldLtSettingsItem,
    enabled: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    horizontalPadding: Dp = 16.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = segmentedGroupShape(isFirst, isLast, isPressed)
    val backgroundColor by animateColorAsState(
        targetValue = if (isPressed || isFocused) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "meld_lt_row_bg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .clip(shape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                enabled = enabled && item.onClick != null,
                onClick = { item.onClick?.invoke() },
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item.leadingContent?.let {
            it()
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            item.description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item.trailingContent?.let {
            Spacer(Modifier.width(8.dp))
            it()
        }
    }
}

internal data class MeldLtSettingsItem(
    val title: String,
    val description: String? = null,
    val leadingContent: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
)

@Composable
internal fun MeldListenTogetherTextDialog(
    title: String,
    label: String,
    value: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    isValid: (String) -> Boolean = String::isNotBlank,
    errorMessage: String = "Required",
) {
    var text by remember(value) { mutableStateOf(value) }
    var rejectedText by remember(value) { mutableStateOf<String?>(null) }
    val error = if (rejectedText != null) errorMessage else null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        if (it != rejectedText) rejectedText = null
                    },
                    label = { Text(label) },
                    isError = error != null,
                    supportingText = error?.let {
                        {
                            Text(
                                text = it,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") }
                    Button(
                        onClick = {
                            val trimmed = text.trim()
                            if (!isValid(trimmed)) {
                                rejectedText = text
                            } else {
                                onConfirm(trimmed)
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text(confirmText) }
                }
            }
        }
    }
}
