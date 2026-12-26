package com.musicplayer.lytrix.backup

import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject

data class CloudMergeConflict(
    val uid: String,
    val cloudJson: JSONObject,
    val localSongCount: Int,
    val cloudSongCount: Int,
    val localPlaylistCount: Int,
    val cloudPlaylistCount: Int
)

object BackupSyncState {
    @Volatile var isSyncing = false
    @Volatile var isRestoring = false
    @Volatile var lastSyncTime = 0L
    val pendingCloudConflict = MutableStateFlow<CloudMergeConflict?>(null)
}