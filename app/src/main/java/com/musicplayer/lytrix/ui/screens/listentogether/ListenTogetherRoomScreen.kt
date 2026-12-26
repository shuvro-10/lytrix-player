@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.listentogether

import com.musicplayer.lytrix.ui.leaveRoom

import com.musicplayer.lytrix.ui.PlayerViewModel

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.listentogether.metro.JoinRequestPayload
import com.musicplayer.lytrix.listentogether.metro.MetroConnectionState
import com.musicplayer.lytrix.listentogether.metro.MetroRoomRole
import com.musicplayer.lytrix.listentogether.metro.RoomState
import com.musicplayer.lytrix.listentogether.metro.SuggestionReceivedPayload
import com.musicplayer.lytrix.listentogether.metro.TrackInfo
import com.musicplayer.lytrix.listentogether.metro.UserInfo
import com.musicplayer.lytrix.ui.stats.toPolygonShape

private val LtScreenPadding = 16.dp
private const val LT_ROOM_CODE_LENGTH = 8
private val LtCompactWidth = 360.dp
private val LtPendingOuterRadius = 24.dp
private val LtPendingInnerRadius = 4.dp

@Composable
fun MetroRoomScreen(
    viewModel: PlayerViewModel,
    accentColor: Color,
    onNavigateBack: () -> Unit,
    onExitRoom: () -> Unit = onNavigateBack,
    onNavigateToSettings: () -> Unit,
) {
    val context = LocalContext.current
    val metro = viewModel.metroManager
    val clipboardManager = LocalClipboardManager.current

    val enabled by metro.enabled.collectAsState()
    val connectionState by metro.connectionState.collectAsState()
    val roomRole by metro.roomRole.collectAsState()
    val roomState by metro.roomState.collectAsState()
    val selfUserId by metro.selfUserId.collectAsState()
    val pendingJoinCode by metro.pendingJoinCode.collectAsState()
    val pendingRequests by metro.pendingJoinRequests.collectAsState()
    val suggestions by metro.suggestions.collectAsState()
    val waitingForNames by metro.waitingForNames.collectAsState()
    val savedUsername by metro.username.collectAsState()

    var roomCode by remember { mutableStateOf("") }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var roomCodeError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        metro.toastEvents.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // Convenience: prefill 8-char alphanumeric room code from clipboard
    LaunchedEffect(Unit) {
        val clip = clipboardManager.getText()?.text?.trim()
        if (!clip.isNullOrBlank() && clip.length == LT_ROOM_CODE_LENGTH && clip.all { it.isLetterOrDigit() }) {
            roomCode = clip.uppercase()
        }
    }

    BackHandler(enabled = true) { onNavigateBack() }

    val inRoom = roomRole != MetroRoomRole.NONE && roomState != null

    if (inRoom) {
        MeldListenTogetherInRoomContent(
            roomState = roomState!!,
            role = roomRole,
            selfUserId = selfUserId,
            connectionState = connectionState,
            pendingJoinRequests = pendingRequests,
            pendingSuggestions = suggestions,
            waitingForNames = waitingForNames,
            onNavigateBack = onNavigateBack,
            onNavigateToSettings = onNavigateToSettings,
            onCopyCode = { code ->
                clipboardManager.setText(AnnotatedString(code))
                Toast.makeText(context, "Room code copied", Toast.LENGTH_SHORT).show()
            },
            onShareRoom = { code ->
                val url = "https://lytrixteam.blogspot.com/?code=$code&type=metro"
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Join my Listen Together room on Lytrix: $url (Code: $code)")
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share room link")) }
            },
            onTransferHost = metro::transferHost,
            onKick = metro::kickUser,
            onBlock = { user ->
                if (roomRole == MetroRoomRole.HOST) {
                    metro.blockAndKick(user.userId, user.username)
                } else {
                    metro.blockUser(user.username)
                    Toast.makeText(context, "Blocked ${user.username}", Toast.LENGTH_SHORT).show()
                }
            },
            onApproveJoin = metro::approveJoin,
            onRejectJoin = metro::rejectJoin,
            onApproveSuggestion = metro::approveSuggestion,
            onRejectSuggestion = metro::rejectSuggestion,
            onRetryConnection = metro::forceReconnect,
            onLeaveRoom = {
                metro.leaveRoom()
                onExitRoom()
            },
        )
    } else {
        MeldListenTogetherCreateJoinContent(
            enabledMaster = enabled,
            username = savedUsername,
            roomCode = roomCode,
            initialJoinMode = false,
            connectionState = connectionState,
            joinRequestPending = pendingJoinCode != null,
            onCancelJoin = metro::cancelJoin,
            usernameError = usernameError,
            roomCodeError = roomCodeError,
            onUsernameChange = {
                usernameError = null
                metro.setUsername(it)
            },
            onRoomCodeChange = {
                roomCodeError = null
                roomCode = it.filter { c -> c.isLetterOrDigit() }.take(LT_ROOM_CODE_LENGTH).uppercase()
            },
            onCreateRoom = {
                if (!enabled) {
                    Toast.makeText(context, "Enable Listen Together in Settings first", Toast.LENGTH_SHORT).show()
                } else if (savedUsername.isBlank()) {
                    usernameError = "Username is required"
                } else {
                    metro.createRoom(savedUsername)
                }
            },
            onJoinRoom = {
                if (!enabled) {
                    Toast.makeText(context, "Enable Listen Together in Settings first", Toast.LENGTH_SHORT).show()
                } else if (savedUsername.isBlank()) {
                    usernameError = "Username is required"
                } else if (roomCode.length == LT_ROOM_CODE_LENGTH) {
                    metro.joinRoom(roomCode, savedUsername)
                } else {
                    roomCodeError = "Enter a valid 8-character room code"
                }
            },
            onNavigateBack = onNavigateBack,
            onNavigateToSettings = onNavigateToSettings,
        )
    }
}

@Composable
private fun MeldListenTogetherCreateJoinContent(
    enabledMaster: Boolean,
    username: String,
    roomCode: String,
    initialJoinMode: Boolean,
    connectionState: MetroConnectionState,
    joinRequestPending: Boolean,
    onCancelJoin: () -> Unit,
    usernameError: String?,
    roomCodeError: String?,
    onUsernameChange: (String) -> Unit,
    onRoomCodeChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val isConnecting = connectionState == MetroConnectionState.CONNECTING
    val formEnabled = enabledMaster && !isConnecting && !joinRequestPending
    var joinMode by remember(initialJoinMode) { mutableStateOf(initialJoinMode) }
    var showUsernameDialog by remember { mutableStateOf(false) }

    if (showUsernameDialog) {
        MeldListenTogetherTextDialog(
            title = "Username",
            label = "Username",
            value = username,
            confirmText = "Save",
            onDismiss = { showUsernameDialog = false },
            onConfirm = {
                onUsernameChange(it)
                showUsernameDialog = false
            },
        )
    }

    MeldListenTogetherScaffold(
        onNavigateBack = onNavigateBack,
        title = "",
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            val compact = maxWidth < LtCompactWidth
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = LtScreenPadding,
                    end = LtScreenPadding,
                    top = 8.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    MeldHeroHeader(compact = compact)
                }
                item {
                    MeldHostJoinTabs(
                        joinSelected = joinMode,
                        onSelectHost = { joinMode = false },
                        onSelectJoin = { joinMode = true },
                    )
                }
                if (joinMode) {
                    item {
                        MeldTabHeading(
                            title = "Join a room",
                            hint = "Enter the 8-character room code shared by your host.",
                        )
                    }
                    item {
                        MeldUsernameRow(
                            username = username,
                            error = usernameError,
                            onEdit = { showUsernameDialog = true },
                        )
                    }
                    item {
                        MeldRoomCodeInput(
                            value = roomCode,
                            onValueChange = onRoomCodeChange,
                            error = roomCodeError,
                            large = true,
                        )
                    }
                    item {
                        MeldExpressiveButton(
                            onClick = onJoinRoom,
                            enabled = formEnabled && roomCode.length == LT_ROOM_CODE_LENGTH,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Join room")
                        }
                    }
                } else {
                    item {
                        MeldTabHeading(
                            title = "Start a room",
                            hint = "Create a room and invite your friends to listen together.",
                        )
                    }
                    item {
                        MeldUsernameRow(
                            username = username,
                            error = usernameError,
                            onEdit = { showUsernameDialog = true },
                        )
                    }
                    item {
                        MeldExpressiveButton(
                            onClick = onCreateRoom,
                            enabled = formEnabled,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Create room")
                        }
                    }
                }
                if (!enabledMaster || isConnecting || joinRequestPending) {
                    item {
                        MeldJoinStatusText(
                            enabledMaster = enabledMaster,
                            connectionState = connectionState,
                            joinRequestPending = joinRequestPending,
                        )
                    }
                }
                if (joinRequestPending) {
                    item {
                        TextButton(
                            onClick = onCancelJoin,
                            modifier = Modifier.fillMaxWidth(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("Cancel")
                        }
                    }
                }
                item {
                    MeldSettingsNavigationCard(onClick = onNavigateToSettings)
                }
            }
        }
    }
}

@Composable
private fun MeldListenTogetherInRoomContent(
    roomState: RoomState,
    role: MetroRoomRole,
    selfUserId: String,
    connectionState: MetroConnectionState,
    pendingJoinRequests: List<JoinRequestPayload>,
    pendingSuggestions: List<SuggestionReceivedPayload>,
    waitingForNames: List<String>,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareRoom: (String) -> Unit,
    onTransferHost: (String) -> Unit,
    onKick: (String) -> Unit,
    onBlock: (UserInfo) -> Unit,
    onApproveJoin: (String) -> Unit,
    onRejectJoin: (String) -> Unit,
    onApproveSuggestion: (String) -> Unit,
    onRejectSuggestion: (String) -> Unit,
    onRetryConnection: () -> Unit,
    onLeaveRoom: () -> Unit,
) {
    val isHost = role == MetroRoomRole.HOST
    val users = roomState.users.ifEmpty { listOf(UserInfo(roomState.hostId, "Host", isHost = true, isConnected = true)) }
    val statusText = when (connectionState) {
        MetroConnectionState.CONNECTING -> "Connecting…"
        MetroConnectionState.DISCONNECTED -> "Disconnected"
        MetroConnectionState.CONNECTED -> "Connected"
    }

    MeldListenTogetherScaffold(
        onNavigateBack = onNavigateBack,
        title = "Listen Together Room",
        actions = {
            IconButton(
                onClick = { onShareRoom(roomState.roomCode) },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Share room link")
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = LtScreenPadding,
                end = LtScreenPadding,
                top = 8.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                MeldRoomCodeCard(
                    roomCode = roomState.roomCode,
                    onCopyCode = { onCopyCode(roomState.roomCode) },
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MeldSectionTitle("Participants")
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    MeldConnectedUsersCard(
                        users = users,
                        hostId = roomState.hostId,
                        isHost = isHost,
                        currentUserId = selfUserId,
                        onTransferHost = if (isHost && connectionState == MetroConnectionState.CONNECTED) onTransferHost else null,
                        onKick = onKick,
                        onBlock = onBlock,
                    )
                }
            }
            if (isHost && pendingJoinRequests.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MeldSectionTitle("Pending requests")
                        Spacer(modifier = Modifier.height(2.dp))
                        pendingJoinRequests.forEach { request ->
                            key(request.userId) {
                                MeldPendingActionRow(
                                    enabled = connectionState == MetroConnectionState.CONNECTED,
                                    leading = { MeldAvatarLetter(request.username) },
                                    title = request.username,
                                    subtitle = null,
                                    onApprove = { onApproveJoin(request.userId) },
                                    onReject = { onRejectJoin(request.userId) },
                                )
                            }
                        }
                    }
                }
            }
            if (isHost && pendingSuggestions.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MeldSectionTitle("Pending suggestions")
                        Spacer(modifier = Modifier.height(2.dp))
                        pendingSuggestions.forEach { suggestion ->
                            key(suggestion.suggestionId) {
                                val track = suggestion.trackInfo ?: TrackInfo(title = "Track")
                                MeldPendingActionRow(
                                    enabled = connectionState == MetroConnectionState.CONNECTED,
                                    leading = { MeldTrackThumb(track) },
                                    title = track.title,
                                    subtitle = track.artist.ifBlank { suggestion.fromUsername },
                                    onApprove = { onApproveSuggestion(suggestion.suggestionId) },
                                    onReject = { onRejectSuggestion(suggestion.suggestionId) },
                                )
                            }
                        }
                    }
                }
            }
            if (waitingForNames.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LoadingIndicator(modifier = Modifier.size(20.dp))
                            Text(
                                text = "Waiting for ${waitingForNames.joinToString(", ")} to buffer…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
            if (connectionState == MetroConnectionState.DISCONNECTED) {
                item {
                    Column {
                        if (!isHost) {
                            Text(
                                text = "Connection lost. Trying to resync with host.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = onRetryConnection, shapes = ButtonDefaults.shapes()) {
                            Text("Retry")
                        }
                    }
                }
            }
            roomState.currentTrack?.let { track ->
                item {
                    MeldNowPlayingCard(track = track, positionMs = roomState.position)
                }
            }
            item {
                MeldLeaveRoomButton(
                    isHost = isHost,
                    onClick = onLeaveRoom,
                )
            }
            item {
                MeldSettingsNavigationCard(onClick = onNavigateToSettings)
            }
        }
    }
}

@Composable
private fun MeldListenTogetherScaffold(
    onNavigateBack: (() -> Unit)?,
    title: String,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (onNavigateBack != null || title.isNotBlank() || actions != null) {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        if (onNavigateBack != null) {
                            IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = actions ?: {},
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        content = content,
    )
}

@Composable
private fun MeldHeroHeader(compact: Boolean) {
    val cookieShape = remember { MaterialShapes.Cookie9Sided.toPolygonShape() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Listen\nTogether",
                style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = if (compact) 30.sp else 36.sp,
            )
            Text(
                text = "Listen to music together with friends in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(if (compact) 64.dp else 80.dp)
                .clip(cookieShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (compact) 32.dp else 40.dp),
            )
        }
    }
}

@Composable
private fun MeldHostJoinTabs(
    joinSelected: Boolean,
    onSelectHost: () -> Unit,
    onSelectJoin: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MeldExpressiveTab(
            text = "Host",
            selected = !joinSelected,
            onClick = onSelectHost,
            modifier = Modifier.weight(1f),
        )
        MeldExpressiveTab(
            text = "Join",
            selected = joinSelected,
            onClick = onSelectJoin,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MeldExpressiveTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = ToggleButtonShapes(
            shape = ToggleButtonDefaults.shape,
            pressedShape = ToggleButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight).pressedShape,
            checkedShape = ToggleButtonDefaults.shape,
        ),
        colors = ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = modifier
            .heightIn(min = ButtonDefaults.MediumContainerHeight)
            .clip(ToggleButtonDefaults.shape),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun MeldTabHeading(
    title: String,
    hint: String,
) {
    Column(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MeldUsernameRow(
    username: String,
    error: String?,
    onEdit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = username.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = username.ifBlank { "Not set" },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Username",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = ButtonDefaults.MinHeight),
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = "Edit", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun MeldRoomCodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    large: Boolean = false,
    length: Int = LT_ROOM_CODE_LENGTH,
) {
    var focused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, imeBottom) {
        if (focused) bringIntoViewRequester.bringIntoView()
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compact = maxWidth < 320.dp
        val cellSpacing = if (compact) 4.dp else if (large) 8.dp else 6.dp
        val cellHeight = if (compact) 48.dp else if (large) 60.dp else 52.dp
        val cellStyle = if (large && !compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium

        Column(
            modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = { proposed ->
                    onValueChange(proposed.filter { it.isLetterOrDigit() }.take(length).uppercase())
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                cursorBrush = SolidColor(Color.Transparent),
                textStyle = TextStyle(color = Color.Transparent, fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = "Room code" },
                decorationBox = { innerTextField ->
                    Box {
                        Box(modifier = Modifier.size(1.dp).alpha(0f)) { innerTextField() }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cellSpacing),
                        ) {
                            repeat(length) { index ->
                                val isActive = focused && index == value.length.coerceAtMost(length - 1)
                                val borderColor = when {
                                    error != null -> MaterialTheme.colorScheme.error
                                    isActive || index < value.length -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(cellHeight)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                                        .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = value.getOrNull(index)?.toString().orEmpty(),
                                        style = cellStyle,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                },
            )
            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun MeldJoinStatusText(
    enabledMaster: Boolean,
    connectionState: MetroConnectionState,
    joinRequestPending: Boolean,
) {
    val statusText = when {
        !enabledMaster -> "Listen Together is turned off in Settings."
        connectionState == MetroConnectionState.CONNECTING -> "Connecting…"
        joinRequestPending -> "Waiting for host approval…"
        else -> null
    }
    statusText?.let {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (joinRequestPending) {
                LoadingIndicator(modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun MeldExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = colors,
        contentPadding = ButtonDefaults.MediumContentPadding,
    ) {
        ProvideTextStyle(MaterialTheme.typography.titleMedium) { content() }
    }
}

@Composable
private fun MeldExpressiveOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
    }
}

@Composable
private fun MeldSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun MeldRoomCodeCard(
    roomCode: String,
    onCopyCode: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Room code",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = roomCode.chunked(4).joinToString(" "),
                style = MaterialTheme.typography.headlineLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
            )
            MeldExpressiveOutlinedButton(onClick = onCopyCode) {
                Text("Copy code")
            }
        }
    }
}

@Composable
private fun MeldConnectedUsersCard(
    users: List<UserInfo>,
    hostId: String,
    isHost: Boolean,
    currentUserId: String,
    onTransferHost: ((String) -> Unit)?,
    onKick: (String) -> Unit,
    onBlock: (UserInfo) -> Unit,
) {
    val scrollState = rememberScrollState()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            users.forEach { user ->
                key(user.userId) {
                    val isSelf = user.userId == currentUserId
                    MeldConnectedUserAvatar(
                        user = user,
                        isHost = user.userId == hostId || user.isHost,
                        showKick = isHost && !isSelf,
                        showBlock = !isSelf,
                        onTransferHost = onTransferHost?.takeIf { !isSelf && user.isConnected },
                        onKick = { onKick(user.userId) },
                        onBlock = { onBlock(user) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MeldConnectedUserAvatar(
    user: UserInfo,
    isHost: Boolean,
    showKick: Boolean,
    showBlock: Boolean,
    onTransferHost: ((String) -> Unit)?,
    onKick: () -> Unit,
    onBlock: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val hasMenu = showKick || showBlock
    val containerColor = if (user.isConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (user.isConnected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Box {
        Column(
            modifier = Modifier
                .widthIn(min = 64.dp, max = 80.dp)
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    enabled = hasMenu,
                    onLongClick = { menuExpanded = true },
                    onClick = { menuExpanded = true },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(modifier = Modifier.size(64.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user.username.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = contentColor,
                    )
                }
                if (isHost) {
                    MeldHostCrownBadge(modifier = Modifier.align(Alignment.BottomEnd))
                }
            }
            Text(
                text = user.username,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            when {
                isHost && user.isConnected -> {
                    Text(
                        text = "Host",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                !user.isConnected -> {
                    Text(
                        text = "Disconnected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = user.username,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            if (onTransferHost != null) {
                DropdownMenuItem(
                    text = { Text("Transfer host") },
                    leadingIcon = { MeldHostCrownBadge() },
                    onClick = {
                        menuExpanded = false
                        onTransferHost(user.userId)
                    },
                )
            }
            if (showKick) {
                DropdownMenuItem(
                    text = { Text("Kick user") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onKick()
                    },
                )
            }
            if (showBlock) {
                DropdownMenuItem(
                    text = { Text("Block") },
                    leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onBlock()
                    },
                )
            }
        }
    }
}

@Composable
private fun MeldHostCrownBadge(modifier: Modifier = Modifier) {
    val ringColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val chipColor = MaterialTheme.colorScheme.primaryContainer
    val crownColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(ringColor)
            .padding(2.dp)
            .clip(CircleShape)
            .background(chipColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(11.dp)) {
            val w = size.width
            val h = size.height
            val crown = Path().apply {
                moveTo(0f, h * 0.9f)
                lineTo(0f, h * 0.2f)
                lineTo(w * 0.28f, h * 0.5f)
                lineTo(w * 0.5f, 0f)
                lineTo(w * 0.72f, h * 0.5f)
                lineTo(w, h * 0.2f)
                lineTo(w, h * 0.9f)
                close()
            }
            drawPath(crown, crownColor)
        }
    }
}

@Composable
private fun MeldPendingActionRow(
    enabled: Boolean,
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(
                topStart = LtPendingOuterRadius,
                bottomStart = LtPendingOuterRadius,
                topEnd = LtPendingInnerRadius,
                bottomEnd = LtPendingInnerRadius,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                leading()
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    subtitle?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        MeldPendingActionButton(
            enabled = enabled,
            onClick = onApprove,
            icon = Icons.Filled.Check,
            contentDescription = "Approve",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(LtPendingInnerRadius),
        )
        MeldPendingActionButton(
            enabled = enabled,
            onClick = onReject,
            icon = Icons.Filled.Close,
            contentDescription = "Reject",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = RoundedCornerShape(
                topStart = LtPendingInnerRadius,
                bottomStart = LtPendingInnerRadius,
                topEnd = LtPendingOuterRadius,
                bottomEnd = LtPendingOuterRadius,
            ),
        )
    }
}

@Composable
private fun MeldPendingActionButton(
    enabled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .width(56.dp)
            .fillMaxHeight(),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun MeldAvatarLetter(text: String) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun MeldTrackThumb(trackInfo: TrackInfo) {
    if (trackInfo.thumbnail.isNotBlank()) {
        AsyncImage(
            model = trackInfo.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = trackInfo.title.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MeldNowPlayingCard(
    track: TrackInfo,
    positionMs: Long,
) {
    val progress = if (track.duration > 0) (positionMs.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Now playing",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun MeldLeaveRoomButton(
    isHost: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        MeldExpressiveButton(
            onClick = onClick,
            modifier = Modifier.widthIn(min = 200.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = if (isHost) "End session" else "Leave room",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MeldSettingsNavigationCard(onClick: () -> Unit) {
    MeldLtSettingsGroup(
        items = listOf(
            MeldLtSettingsItem(
                title = "Settings",
                description = "Username, server, and room preferences",
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = onClick,
            ),
        ),
        horizontalPadding = 0.dp,
    )
}
