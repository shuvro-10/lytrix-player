package com.musicplayer.lytrix.ui.screens.trash

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet
import com.musicplayer.lytrix.ui.screens.downloads.m3GroupedCardShape
import com.musicplayer.lytrix.utils.TrashManager
import com.musicplayer.lytrix.utils.TrashedItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class TrashedItemUiState(
    val item: TrashedItem,
    val nameToDisplay: String,
    val subtitle: String,
    val daysText: String
)

@Composable
fun TrashedThumbnail(item: TrashedItem) {
    val context = LocalContext.current
    var artwork by remember(item.originalPath, item.trashedPath, item.isVideo) {
        mutableStateOf<Any?>(null)
    }

    LaunchedEffect(item.originalPath, item.trashedPath, item.isVideo) {
        if (item.isVideo) {
            artwork = Uri.parse(item.originalPath)
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val mmr = android.media.MediaMetadataRetriever()
                    if (item.originalPath.startsWith("content://")) {
                        mmr.setDataSource(context, Uri.parse(item.originalPath))
                    } else {
                        mmr.setDataSource(item.trashedPath)
                    }
                    val art = mmr.embeddedPicture
                    mmr.release()
                    artwork = art
                } catch (_: Exception) {
                    artwork = null
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        )
        if (artwork != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artwork)
                    .videoFrameMillis(1000)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    accentColor: Color
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 -> Audio, 1 -> Video
    var trashedItems by remember { mutableStateOf<List<TrashedItemUiState>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()
    val onAccentColor = if (accentColor.luminance() > 0.55f) Color.Black else Color.White

    fun reloadItems() {
        coroutineScope.launch(Dispatchers.IO) {
            val items = TrashManager.getTrashedItems(context, selectedTab == 1).sortedByDescending { it.timestamp }
            val uiStateList = items.map { item ->
                val file = File(item.originalPath)
                val nameToDisplayStr = item.title ?: file.name
                val nameToDisplay = nameToDisplayStr.substringBeforeLast(".")
                val subtitle = if (item.isVideo) "Video file" else (item.artist ?: "Unknown Artist")

                val expireTime = item.dateExpires ?: (item.timestamp + 30L * 24 * 60 * 60 * 1000L)
                val remainingMillis = expireTime - System.currentTimeMillis()
                val remainingDays = TimeUnit.MILLISECONDS.toDays(remainingMillis)
                val daysText = when {
                    remainingDays <= 0 -> "Today"
                    remainingDays == 1L -> "1 day left"
                    else -> "$remainingDays days left"
                }

                TrashedItemUiState(item, nameToDisplay, subtitle, daysText)
            }
            withContext(Dispatchers.Main) {
                trashedItems = uiStateList
            }
        }
    }

    LaunchedEffect(selectedTab) {
        reloadItems()
    }

    var selectedItemForAction by remember { mutableStateOf<TrashedItem?>(null) }
    var pendingSystemActionWasRestore by remember { mutableStateOf(false) }
    var pendingPermanentDeleteItem by remember { mutableStateOf<TrashedItem?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            reloadItems()
            if (pendingSystemActionWasRestore) {
                TrashManager.notifyMediaRestored()
                PlayerViewModel.activeInstance?.refreshLocalSongs(context)
                Toast.makeText(context, "Restored to library", Toast.LENGTH_SHORT).show()
            } else {
                pendingPermanentDeleteItem?.let { TrashManager.clearCustomTitleForTrashedItem(context, it) }
                Toast.makeText(context, "Deleted permanently", Toast.LENGTH_SHORT).show()
            }
        }
        pendingSystemActionWasRestore = false
        pendingPermanentDeleteItem = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Recently Deleted",
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // M3 Expressive Borderless Segmented Full-Pill Tabs (Audio | Video)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Audio", "Video").forEachIndexed { idx, label ->
                        val isSelected = selectedTab == idx
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) accentColor else Color.Transparent,
                            animationSpec = tween(220),
                            label = "trash_tab_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "trash_tab_fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(bg)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                        }
                    }
                }
            }

            if (trashedItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No recently deleted ${if (selectedTab == 0) "audio" else "videos"}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Deleted items stay here for 30 days",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp)
                ) {
                    itemsIndexed(trashedItems, key = { _, it -> it.item.originalPath }) { index, uiState ->
                        val item = uiState.item
                        val shape = m3GroupedCardShape(index, trashedItems.size)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable { selectedItemForAction = item }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                TrashedThumbnail(item)
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = uiState.nameToDisplay,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "${uiState.subtitle} • ${uiState.daysText}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (index < trashedItems.lastIndex) {
                            Spacer(Modifier.height(2.5.dp))
                        }
                    }
                }
            }
        }
    }

    if (selectedItemForAction != null) {
        val targetItem = selectedItemForAction!!
        LytrixFluidBottomSheet(
            onDismissRequest = { selectedItemForAction = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = (targetItem.title ?: File(targetItem.originalPath).name).substringBeforeLast("."),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )

                // Restore Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedItemForAction = null
                            coroutineScope.launch(Dispatchers.IO) {
                                val contentUriStr = targetItem.originalPath.takeIf { it.startsWith("content://") }
                                    ?: targetItem.trashedPath.takeIf { it.startsWith("content://") }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && contentUriStr != null) {
                                    try {
                                        val uri = Uri.parse(contentUriStr)
                                        val pi = MediaStore.createTrashRequest(context.contentResolver, listOf(uri), false)
                                        withContext(Dispatchers.Main) {
                                            pendingSystemActionWasRestore = true
                                            launcher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        val restored = TrashManager.restoreItem(context, targetItem)
                                        withContext(Dispatchers.Main) {
                                            reloadItems()
                                            if (restored) {
                                                TrashManager.notifyMediaRestored()
                                                PlayerViewModel.activeInstance?.refreshLocalSongs(context)
                                                Toast.makeText(context, "Restored to library", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                } else {
                                    val restored = TrashManager.restoreItem(context, targetItem)
                                    withContext(Dispatchers.Main) {
                                        reloadItems()
                                        if (restored) {
                                            TrashManager.notifyMediaRestored()
                                            PlayerViewModel.activeInstance?.refreshLocalSongs(context)
                                            Toast.makeText(context, "Restored to library", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("Restore to library", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }

                // Delete permanently Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedItemForAction = null
                            coroutineScope.launch(Dispatchers.IO) {
                                val contentUriStr = targetItem.originalPath.takeIf { it.startsWith("content://") }
                                    ?: targetItem.trashedPath.takeIf { it.startsWith("content://") }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && contentUriStr != null) {
                                    try {
                                        val uri = Uri.parse(contentUriStr)
                                        val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                                        withContext(Dispatchers.Main) {
                                            pendingSystemActionWasRestore = false
                                            pendingPermanentDeleteItem = targetItem
                                            launcher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        if (TrashManager.deletePermanently(context, targetItem)) {
                                            TrashManager.clearCustomTitleForTrashedItem(context, targetItem)
                                        }
                                        withContext(Dispatchers.Main) { reloadItems() }
                                    }
                                } else {
                                    if (TrashManager.deletePermanently(context, targetItem)) {
                                        TrashManager.clearCustomTitleForTrashedItem(context, targetItem)
                                    }
                                    withContext(Dispatchers.Main) { reloadItems() }
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "Delete permanently",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
