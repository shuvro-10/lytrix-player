@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.listentogether.replyPreviewText

import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.data.preferences.dataStore

import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.imageLoader
import com.musicplayer.lytrix.data.SongScanner
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.service.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Deferred
import kotlin.random.Random

// 🔥 DataStore Imports
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import com.musicplayer.lytrix.LytrixSongItem
import com.musicplayer.lytrix.RetrofitInstance
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.ServiceList
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.MusicVideoCounterpart
import com.musicplayer.lytrix.innertube.CounterpartPositionMap
import com.musicplayer.lytrix.innertube.CounterpartSegment
import com.musicplayer.lytrix.utils.InnerTubeXPlayer
import com.musicplayer.lytrix.innertube.pages.HomePage
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.utils.completed
import org.schabi.newpipe.extractor.timeago.patterns.it
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.musicplayer.lytrix.shazam.Shazam
import com.musicplayer.lytrix.shazam.ShazamSignatureGenerator
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.musicplayer.lytrix.model.ListenRoom
import com.musicplayer.lytrix.model.RoomMember
import com.musicplayer.lytrix.model.SyncState
import com.musicplayer.lytrix.listentogether.metro.MetroManager
import com.musicplayer.lytrix.listentogether.metro.MetroRoomRole
import com.musicplayer.lytrix.listentogether.metro.PlaybackActions
import com.musicplayer.lytrix.listentogether.metro.TrackInfo
import kotlinx.coroutines.tasks.await


internal fun PlayerViewModel.createMetroTrackInfo(song: Song): TrackInfo {
    val isSaavn = song.filePath == "ONLINE" ||
            song.albumArtUriString?.contains("saavn", ignoreCase = true) == true ||
            song.uriString.contains("saavncdn.com", ignoreCase = true)

    val cleanId = (song.originalId ?: song.id.toString()).removePrefix("saavn:")
    val trackId = if (isSaavn) "saavn:$cleanId" else cleanId
    val directStream = if (song.uriString.isNotBlank()) song.uriString else (mediaController?.currentMediaItem?.localConfiguration?.uri?.toString() ?: "")
    val isDirectStream = !isSaavn && directStream.startsWith("http", ignoreCase = true) && !directStream.contains("youtube.com", ignoreCase = true) && !directStream.contains("youtu.be", ignoreCase = true)
    val isAb = song.mediaType == "AUDIOBOOK" || song.filePath?.contains("AUDIOBOOK", ignoreCase = true) == true || song.album?.contains("Audiobook", ignoreCase = true) == true
    val isYtPod = !isSaavn && !isDirectStream && (song.mediaType == "PODCAST" || song.filePath == "ONLINE_PODCAST" || song.album?.contains("Podcast", ignoreCase = true) == true || isYouTubePodcastTrack(song))
    val hostSpeed = currentPlaybackSpeed.value.takeIf { it in 0.25f..3.0f } ?: (mediaController?.playbackParameters?.speed ?: 1.0f)
    val spdTag = if (Math.abs(hostSpeed - 1.0f) > 0.05f) ":spd=$hostSpeed" else ""

    val trackAlbum = when {
        isSaavn && directStream.isNotBlank() -> "saavn_url:$directStream$spdTag"
        isDirectStream && isAb -> "direct_ab_url:$directStream$spdTag"
        isDirectStream -> "direct_url:$directStream$spdTag"
        isYtPod -> "yt_pod:$cleanId$spdTag:${song.album ?: "Podcast"}"
        spdTag.isNotEmpty() -> "${song.album ?: "Listen Together"}$spdTag"
        else -> (song.album ?: "")
    }

    return TrackInfo(
        id = trackId,
        title = song.title,
        artist = song.artist,
        album = trackAlbum,
        duration = song.duration,
        thumbnail = song.albumArtUriString ?: ""
    )
}

internal fun PlayerViewModel.createSongFromMetroTrack(info: TrackInfo): Song {
    var rawAlbum = info.album
    val speedMatch = Regex(":spd=([0-9.]+)").find(rawAlbum)
    if (speedMatch != null) {
        val spdVal = speedMatch.groupValues[1].toFloatOrNull() ?: 1.0f
        if (Math.abs(currentPlaybackSpeed.value - spdVal) > 0.05f) {
            setPlaybackSpeed(spdVal, immediate = true)
        }
        rawAlbum = rawAlbum.replace(speedMatch.value, "")
    }

    val isSaavn = info.id.startsWith("saavn:") || rawAlbum.startsWith("saavn_url:")
    val isDirectAb = rawAlbum.startsWith("direct_ab_url:")
    val isDirectPod = rawAlbum.startsWith("direct_url:")
    val isYtPod = rawAlbum.startsWith("yt_pod:") || rawAlbum.equals("Podcast", ignoreCase = true)

    val streamUri = when {
        isSaavn && rawAlbum.startsWith("saavn_url:") -> rawAlbum.removePrefix("saavn_url:")
        isDirectAb -> rawAlbum.removePrefix("direct_ab_url:")
        isDirectPod -> rawAlbum.removePrefix("direct_url:")
        isSaavn -> ""
        else -> "https://www.youtube.com/watch?v=${info.id}"
    }
    val filePath = when {
        isDirectAb -> "ONLINE_AUDIOBOOK"
        isDirectPod || isYtPod -> "ONLINE_PODCAST"
        isSaavn -> "ONLINE"
        else -> "ONLINE_LYTRIX"
    }
    val cleanId = if (isSaavn) info.id.removePrefix("saavn:") else info.id
    val targetCat = when {
        isDirectAb -> "AUDIOBOOK"
        isDirectPod || isYtPod -> "PODCAST"
        else -> "MUSIC"
    }
    if (targetCat in listOf("PODCAST", "AUDIOBOOK")) {
        _currentMediaCategory.value = targetCat
    }

    return Song(
        id = cleanId.hashCode().toLong(),
        title = info.title,
        artist = info.artist,
        album = when {
            isSaavn -> "JioSaavn"
            isDirectAb -> "Audiobook"
            isDirectPod || isYtPod -> "Podcast"
            else -> rawAlbum.ifEmpty { "Listen Together" }
        },
        duration = info.duration,
        uriString = streamUri,
        filePath = filePath,
        albumArtUriString = info.thumbnail,
        isVideo = false,
        hasLyrics = false,
        originalId = cleanId,
        mediaType = targetCat
    )
}

internal fun PlayerViewModel.setupMetroCallbacks(manager: MetroManager) {
    manager.onHostNeedsToAnnouncePlayback = {
        val controller = mediaController
        val song = _currentSong.value
        if (controller != null && song != null) {
            val trackInfo = createMetroTrackInfo(song)
            val currentQueue = _currentQueueList.value
            val upcomingQueue = if (currentQueue.isNotEmpty()) {
                val currentIndex = currentQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                currentQueue.drop(currentIndex + 1).take(15).map { createMetroTrackInfo(it) }
            } else emptyList()
            manager.publishSnapshot(
                track = trackInfo,
                isPlaying = controller.playWhenReady,
                position = controller.currentPosition,
                volume = controller.volume,
                queue = upcomingQueue
            )
        }
    }

    manager.onRemotePlaybackAction = { action, trackId, position, trackInfo ->
        val controller = mediaController
        if (controller != null) {
            val effectiveTrack = trackInfo ?: manager.roomState.value?.currentTrack
            val currentlyPlayingId = (_currentSong.value?.originalId ?: _currentSong.value?.id.toString()).removePrefix("saavn:")
            val incomingTrackId = (effectiveTrack?.id ?: trackId).removePrefix("saavn:")

            val needsLoadTrack = (incomingTrackId.isNotEmpty() && currentlyPlayingId != incomingTrackId) || controller.currentMediaItem == null

            if (action == PlaybackActions.CHANGE_TRACK || needsLoadTrack) {
                val info = effectiveTrack ?: TrackInfo(
                    id = incomingTrackId.ifBlank { trackId },
                    title = "Track $trackId",
                    artist = "Unknown",
                    duration = 0L
                )
                markRemoteApply(3000L)
                pendingMetroSeekPosition = if (position > 0) position else null
                val syncSong = createSongFromMetroTrack(info)
                playSong(syncSong, listOf(syncSong), initialPositionMs = if (position > 0) position else null)
                if (action == PlaybackActions.PAUSE) {
                    controller.pause()
                } else {
                    controller.play()
                }
            } else if (action == PlaybackActions.PLAY) {
                val drift = Math.abs(controller.currentPosition - position)
                markRemoteApply()
                if (!controller.playWhenReady) {
                    if (drift > 200L) {
                        controller.seekTo(position)
                    }
                    controller.play()
                } else if (drift > 1500L) {
                    controller.seekTo(position)
                }
            } else if (action == PlaybackActions.PAUSE) {
                val drift = Math.abs(controller.currentPosition - position)
                markRemoteApply()
                if (controller.playWhenReady) {
                    controller.pause()
                }
                if (drift > 500L) {
                    controller.seekTo(position)
                }
            } else if (action == PlaybackActions.SEEK) {
                val drift = Math.abs(controller.currentPosition - position)
                if (drift > 500L) {
                    markRemoteApply()
                    controller.seekTo(position)
                }
            }
        }
    }

    manager.onRemoteVolumeChange = { volume ->
        try {
            val ctx = appContext ?: com.musicplayer.lytrix.LytrixApplication.instance
            val audioManager = ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (audioManager != null) {
                val max = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                val target = (volume * max).toInt().coerceIn(0, max)
                audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, target, 0)
            }
            mediaController?.volume = 1f
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    manager.onSuggestionApprovedPlay = { track ->
        val song = createSongFromMetroTrack(track)
        playSong(song, listOf(song))
    }
}

fun PlayerViewModel.forceSyncToMetro(action: String? = null) {
    if (metroManager.roomRole.value == MetroRoomRole.HOST) {
        val controller = mediaController ?: return
        val song = _currentSong.value ?: return
        val trackInfo = createMetroTrackInfo(song)
        val currentQueue = _currentQueueList.value
        val upcomingQueue = if (currentQueue.isNotEmpty()) {
            val currentIndex = currentQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
            currentQueue.drop(currentIndex + 1).take(15).map { createMetroTrackInfo(it) }
        } else emptyList()

        if (action == PlaybackActions.CHANGE_TRACK) {
            metroManager.sendTrackChange(trackInfo, controller.playWhenReady, controller.currentPosition, upcomingQueue)
        } else {
            val currentAction = action ?: if (controller.playWhenReady) PlaybackActions.PLAY else PlaybackActions.PAUSE
            // Deliberately empty trackId: server rejects play/pause/seek if trackId differs from held track ("stale_track");
            // sending empty trackId makes the server use its held current track, matching SimpMusic/Lytrix protocol.
            metroManager.sendPlaybackAction(
                action = currentAction,
                trackId = "",
                position = controller.currentPosition,
                trackInfo = null,
                volume = controller.volume,
                queue = upcomingQueue
            )
        }
    }
}

fun PlayerViewModel.setFbAutoApproveJoins(enabled: Boolean) {
    _fbAutoApproveJoins.value = enabled
    if (enabled && (_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host")) {
        val currentMembers = _currentListenRoom.value?.members ?: return
        currentMembers.forEach { (key, member) ->
            if (member.status == "pending") {
                roomDbRef?.child("members")?.child(key)?.child("status")?.setValue("approved")
            }
        }
    }
}

fun PlayerViewModel.setFbAutoApproveSuggestions(enabled: Boolean) {
    _fbAutoApproveSuggestions.value = enabled
    if (enabled && (_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host")) {
        _fbSuggestions.value.firstOrNull()?.let { autoSugg ->
            approveFirebaseSuggestion(autoSugg)
        }
    }
}

fun PlayerViewModel.rateCurrentSong(rating: Int) {
    val ref = roomDbRef ?: return
    val status = _myRoomStatus.value
    if (status != "approved" && status != "host" && status != "co_host") return   // পেন্ডিং পারবে না
    val devId = myDeviceId.ifEmpty { appContext?.let { getDeviceId(it) } ?: "" }
    if (devId.isEmpty()) return
    if (_currentRatings.value.containsKey(devId)) return                          // আগেই রেট করেছে
    val clamped = rating.coerceIn(1, 5)
    _currentRatings.value = _currentRatings.value + (devId to clamped)            // সাথে সাথে লক
    ref.child("currentRatings").child(devId).setValue(clamped)
}

internal fun PlayerViewModel.markRemoteApply(durationMs: Long = 2000L) { ignoreLocalSyncUntil = System.currentTimeMillis() + durationMs }

internal fun PlayerViewModel.isRemoteApplyActive(): Boolean = System.currentTimeMillis() < ignoreLocalSyncUntil

fun PlayerViewModel.shouldBlockGuestPlayback(): Boolean {
    if (isRemoteApplyActive()) return false
    // 🔥 Firebase Listen Together রুমে গেস্ট হলে প্লেব্যাক ও কন্ট্রোল লক
    if (_myRoomStatus.value == "approved" || _myRoomStatus.value == "pending") return true
    return metroManager.roomRole.value == com.musicplayer.lytrix.listentogether.metro.MetroRoomRole.GUEST
}

fun PlayerViewModel.getDeviceId(context: Context): String {
    if (myDeviceId.isEmpty()) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        myDeviceId = prefs.getString("device_id", "") ?: ""
        if (myDeviceId.isEmpty()) {
            myDeviceId = java.util.UUID.randomUUID().toString()
            prefs.edit().putString("device_id", myDeviceId).apply()
        }
    }

    return myDeviceId
}

internal fun PlayerViewModel.handleHostPresenceLost(context: Context) {
    val rRef = roomDbRef ?: return
    val code = _currentListenRoom.value?.roomCode
    val myId = myDeviceId.ifEmpty { getDeviceId(context) }
    val formerHostId = _currentListenRoom.value?.hostId ?: ""

    withServerOffset { offset ->
        rRef.child("hostHeartbeat").get().addOnSuccessListener { beatSnap ->
            val lastBeat = beatSnap.getValue(Long::class.java)
            val serverNow = System.currentTimeMillis() + offset
            if (lastBeat == null || serverNow - lastBeat <= hostDeadTimeoutMs) {
                return@addOnSuccessListener
            }

            // 🔍 হোস্ট ৫ মিনিট অনুপস্থিত! মেম্বার চেক করে অটো-হোস্ট মাইগ্রেশন
            rRef.child("members").get().addOnSuccessListener { memSnap ->
                data class OnlineCandidate(val id: String, val name: String, val isCoHost: Boolean)
                val onlineCandidates = mutableListOf<OnlineCandidate>()

                for (child in memSnap.children) {
                    val mId = child.key ?: continue
                    if (mId == formerHostId) continue
                    val status = child.child("status").getValue(String::class.java) ?: continue
                    val isOnline = child.child("online").getValue(Boolean::class.java) ?: false
                    val name = child.child("name").getValue(String::class.java) ?: "Member"

                    if (isOnline && (status == "co_host" || status == "approved")) {
                        onlineCandidates.add(OnlineCandidate(mId, name, status == "co_host"))
                    }
                }

                if (onlineCandidates.isNotEmpty()) {
                    // কো-হোস্ট অগ্রাধিকার পাবে, টাইব্রেকারে id দিয়ে নিরপেক্ষ নির্বাচন
                    val bestCandidate = onlineCandidates.sortedWith(
                        compareByDescending<OnlineCandidate> { it.isCoHost }.thenBy { it.id }
                    ).first()

                    if (myId == bestCandidate.id) {
                        // 👑 আমি নতুন হোস্ট হিসেবে দায়িত্ব গ্রহণ করলাম
                        val updates = hashMapOf<String, Any>(
                            "hostId" to myId,
                            "members/$myId/status" to "host",
                            "members/$myId/online" to true,
                            "members/$formerHostId/status" to "approved",
                            "hostHeartbeat" to com.google.firebase.database.ServerValue.TIMESTAMP
                        )
                        rRef.updateChildren(updates).addOnSuccessListener {
                            _myRoomStatus.value = "host"
                            context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                                .putBoolean("is_host", true).apply()
                            startHostSyncing()
                            forceSyncToFirebase(isAutoPeriodic = false)
                            sendSystemMessage("👑 Host was away for 5m. $myUserName is now the Host!")
                            Toast.makeText(context, "You are now the Room Host 👑", Toast.LENGTH_LONG).show()
                            startPresence(context, rRef, myId)
                        }
                    } else {
                        // অন্য মেম্বার হোস্ট হচ্ছে, আমি রুমেই থাকছি
                        Toast.makeText(context, "Host was away for 5m. Transferring room to ${bestCandidate.name}...", Toast.LENGTH_SHORT).show()
                        lastHostBeatSeenAt = android.os.SystemClock.elapsedRealtime()
                        startPresence(context, rRef, myId)
                    }
                } else {
                    // ❌ রুমে আর কেউ অনলাইন নেই (সবাই Away / পরিত্যক্ত রুম) → রুম ডিলিট (Auto Closed)
                    rRef.removeValue()
                    code?.let {
                        com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
                            .getReference("ListenTogetherVoices").child(it).removeValue()
                    }
                    leaveRoom(context)
                    Toast.makeText(context, "Host and all members were away for 5+ minutes. Room closed.", Toast.LENGTH_LONG).show()
                }
            }.addOnFailureListener {
                leaveRoom(context)
            }
        }.addOnFailureListener {
            leaveRoom(context)
        }
    }
}

internal fun PlayerViewModel.monitorNetworkConnection() {
    // পুরোনো লিসেনার থাকলে আগে রিমুভ করো
    networkListener?.let { com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl).getReference(".info/connected").removeEventListener(it) }
    val connectedRef = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl).getReference(".info/connected")
    networkListener = object : com.google.firebase.database.ValueEventListener {

        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _isNetworkConnected.value = snapshot.getValue(Boolean::class.java) ?: false
        }

        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }

    connectedRef.addValueEventListener(networkListener!!)
}

internal fun PlayerViewModel.startRoomTimeout(context: Context, attemptId: Int, onTimeout: () -> Unit) {
    roomTimeoutJob?.cancel()
    roomTimeoutJob = viewModelScope.launch {
        delay(12_000)
        if (attemptId == roomAttemptId && _isRoomLoading.value) {
            roomAttemptId++ // পুরোনো কলব্যাকগুলো অকেজো হয়ে যাবে
            com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl).purgeOutstandingWrites()
            onTimeout()
            _isRoomLoading.value = false
            Toast.makeText(context, "Connection is slow or offline. Please try again.", Toast.LENGTH_LONG).show()
        }
    }
}

fun PlayerViewModel.createListenRoom(context: Context, userName: String) {
    if (_isRoomLoading.value) return
    if (!checkNetworkStatus(context)) {
        Toast.makeText(context, "No internet connection!", Toast.LENGTH_SHORT).show()
        return
    }

    _isRoomLoading.value = true
    val attemptId = ++roomAttemptId
    saveUserName(context, userName)
    val fbInstance = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
    fbInstance.purgeOutstandingWrites()
    fbInstance.goOffline()
    fbInstance.goOnline()
    val deviceId = getDeviceId(context)
    myUserName = userName
    val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    val roomCode = (1..8).map { chars.random() }.joinToString("")
    val dbRef = fbInstance.getReference("ListenTogetherRooms").child(roomCode)
    // 🔒 ১০ মিনিটের সেশন: ডিসকানেক্টে রুম ডিলিট হবে না
    startRoomTimeout(context, attemptId) {
        dbRef.removeValue() // অর্ধেক তৈরি হয়ে থাকলে পরিষ্কার করে দেবে
    }

    val initialRoom = com.musicplayer.lytrix.model.ListenRoom(
        hostId = deviceId, roomCode = roomCode,
        members = hashMapOf(deviceId to com.musicplayer.lytrix.model.RoomMember(name = userName, status = "host", online = true))
    )
    dbRef.setValue(initialRoom).addOnCompleteListener { task ->
        if (attemptId != roomAttemptId) return@addOnCompleteListener
        roomTimeoutJob?.cancel()
        if (task.isSuccessful) {
            context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                .putString("current_room_code", roomCode)
                .putBoolean("is_host", true)
                .putString("device_id", deviceId)
                .apply()
            roomDbRef = dbRef
            _myRoomStatus.value = "host"
            listenToRoomUpdates(context, roomCode)
            startHostSyncing()
            forceSyncToFirebase(isAutoPeriodic = false)
            monitorNetworkConnection()
            sendSystemMessage("👑 $userName created the room")
            _isRoomLoading.value = false
        } else {
            dbRef.onDisconnect().cancel()
            _isRoomLoading.value = false
            Toast.makeText(context, "Failed to create room: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

fun PlayerViewModel.requestToJoinRoom(context: Context, roomCode: String, userName: String) {
    if (_isRoomLoading.value) return
    if (!checkNetworkStatus(context)) {
        Toast.makeText(context, "No internet connection!", Toast.LENGTH_SHORT).show()
        return
    }

    _isRoomLoading.value = true
    val attemptId = ++roomAttemptId
    saveUserName(context, userName)
    val fbInstance = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
    fbInstance.purgeOutstandingWrites()
    fbInstance.goOffline()
    fbInstance.goOnline()
    val deviceId = getDeviceId(context)
    myUserName = userName
    val dbRef = fbInstance.getReference("ListenTogetherRooms").child(roomCode.uppercase())
    startRoomTimeout(context, attemptId) {
        dbRef.child("members").child(deviceId).removeValue()
    }

    dbRef.child("hostId").get().addOnCompleteListener { task ->
        if (attemptId != roomAttemptId) return@addOnCompleteListener
        if (!task.isSuccessful) {
            roomTimeoutJob?.cancel()
            _isRoomLoading.value = false
            Toast.makeText(context, "Connection problem. Please try again.", Toast.LENGTH_SHORT).show()
            return@addOnCompleteListener
        }

        if (!task.result.exists()) {
            roomTimeoutJob?.cancel()
            _isRoomLoading.value = false
            Toast.makeText(context, "Room not found or closed!", Toast.LENGTH_SHORT).show()
            return@addOnCompleteListener
        }

        // 🔒 isLocked আলাদা করে পড়তে হবে (আগে hostId-এর ভেতরে খোঁজা হচ্ছিল, তাই সবসময় false আসত)
        dbRef.child("isLocked").get().addOnCompleteListener { lockTask ->
            if (attemptId != roomAttemptId) return@addOnCompleteListener
            if (!lockTask.isSuccessful) {
                roomTimeoutJob?.cancel()
                _isRoomLoading.value = false
                Toast.makeText(context, "Connection problem. Please try again.", Toast.LENGTH_SHORT).show()
                return@addOnCompleteListener
            }

            val isLocked = lockTask.result.getValue(Boolean::class.java) ?: false
            if (isLocked) {
                roomTimeoutJob?.cancel()
                _isRoomLoading.value = false
                Toast.makeText(context, "This room is locked by the host!", Toast.LENGTH_SHORT).show()
                return@addOnCompleteListener
            }

            val memberData = com.musicplayer.lytrix.model.RoomMember(name = userName, status = "pending")
            dbRef.child("members").child(deviceId).setValue(memberData).addOnCompleteListener { writeTask ->
                if (attemptId != roomAttemptId) return@addOnCompleteListener
                roomTimeoutJob?.cancel()
                if (writeTask.isSuccessful) {
                    context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                        .putString("current_room_code", roomCode.uppercase())
                        .putBoolean("is_host", false)
                        .putString("device_id", deviceId)
                        .apply()
                    dbRef.child("members").child(deviceId).onDisconnect().removeValue()
                    roomDbRef = dbRef
                    _myRoomStatus.value = "pending"
                    listenToRoomUpdates(context, roomCode.uppercase())
                    monitorNetworkConnection()
                    _isRoomLoading.value = false
                } else {
                    _isRoomLoading.value = false
                    Toast.makeText(context, "Failed to send request", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

fun PlayerViewModel.reconnectToRoom(context: Context) {
    val code = _currentListenRoom.value?.roomCode ?: return
    requestToJoinRoom(context, code, myUserName)
}

fun PlayerViewModel.setRoomPresence(isOnline: Boolean) {
    val rRef = roomDbRef ?: return
    if (_myRoomStatus.value == "disconnected" || _myRoomStatus.value == "pending") return
    val deviceId = myDeviceId.ifEmpty { appContext?.let { getDeviceId(it) } ?: return }
    val memberRef = rRef.child("members").child(deviceId)
    if (isOnline) {
        memberRef.child("online").onDisconnect().setValue(false)
        memberRef.child("online").setValue(true)
    } else {
        memberRef.child("online").setValue(false)
    }
}

fun PlayerViewModel.restoreFirebaseSessionIfValid(context: Context, onRestored: (String) -> Unit) {
    // ডাবল-কল গার্ড: অলরেডি রুমে কানেক্টেড থাকলে বা লোডিং চললে আবার রিস্টোর চালাবে না
    if (_myRoomStatus.value != "disconnected" || _isRoomLoading.value) return

    val appCtx = context.applicationContext
    val sessionPrefs = appCtx.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE)
    val savedCode = sessionPrefs.getString("current_room_code", null) ?: return
    val wasHost = sessionPrefs.getBoolean("is_host", false)
    val deviceId = sessionPrefs.getString("device_id", null) ?: getDeviceId(appCtx)

    val fbInstance = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
    val rRef = fbInstance.getReference("ListenTogetherRooms").child(savedCode.uppercase())

    withServerOffset { offset ->
        rRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                sessionPrefs.edit().clear().apply()
                return@addOnSuccessListener
            }

            val serverNow = System.currentTimeMillis() + offset
            val lastBeat = snapshot.child("hostHeartbeat").getValue(Long::class.java)
            val targetRole: String

            if (wasHost) {
                val realHostId = snapshot.child("hostId").getValue(String::class.java)
                if (realHostId != deviceId) {
                    // হোস্ট অনুপস্থিত থাকায় রুম অন্য কারো কাছে অটো-ট্রান্সফার হয়েছে!
                    val memberSnap = snapshot.child("members").child(deviceId)
                    if (memberSnap.exists()) {
                        val status = memberSnap.child("status").getValue(String::class.java)
                        if (status == "approved" || status == "co_host") {
                            targetRole = status
                            sessionPrefs.edit().putBoolean("is_host", false).apply()
                        } else {
                            sessionPrefs.edit().clear().apply()
                            return@addOnSuccessListener
                        }
                    } else {
                        sessionPrefs.edit().clear().apply()
                        return@addOnSuccessListener
                    }
                } else {
                    if (lastBeat != null && serverNow - lastBeat > hostDeadTimeoutMs) {
                        var anyOnline = false
                        for (child in snapshot.child("members").children) {
                            if (child.key != deviceId && child.child("online").getValue(Boolean::class.java) == true) {
                                anyOnline = true
                                break
                            }
                        }
                        if (!anyOnline) {
                            rRef.removeValue()
                            fbInstance.getReference("ListenTogetherVoices").child(savedCode.uppercase()).removeValue()
                            sessionPrefs.edit().clear().apply()
                            return@addOnSuccessListener
                        }
                    }
                    targetRole = "host"
                }
            } else {
                val memberSnap = snapshot.child("members").child(deviceId)
                if (!memberSnap.exists()) {
                    sessionPrefs.edit().clear().apply()
                    return@addOnSuccessListener
                }
                val status = memberSnap.child("status").getValue(String::class.java)
                if (status != "approved" && status != "co_host" && status != "host") {
                    sessionPrefs.edit().clear().apply()
                    return@addOnSuccessListener
                }
                if (status == "host") {
                    sessionPrefs.edit().putBoolean("is_host", true).apply()
                }
                targetRole = status
            }

            val oldPlaybackUpdatedAt = snapshot.child("playbackState")
                .child("updatedAt").getValue(Long::class.java) ?: 0L

            viewModelScope.launch {
                isServiceConnected.first { it }
                if (_myRoomStatus.value != "disconnected") return@launch

                myUserName = getSavedUserName(appCtx)
                roomDbRef = rRef
                if (targetRole == "host") {
                    lastSyncedUpdatedAt = oldPlaybackUpdatedAt
                    _myRoomStatus.value = "host"
                } else {
                    // গেস্ট ও কো-হোস্ট প্রথমে গেস্ট হিসেবে ঢুকবে এবং রুমের বর্তমান গানে সিঙ্ক হবে
                    _myRoomStatus.value = "approved"
                }
                listenToRoomUpdates(appCtx, savedCode)
                if (targetRole == "host") {
                    startHostSyncing()
                    rRef.child("hostHeartbeat").setValue(com.google.firebase.database.ServerValue.TIMESTAMP)
                    forceSyncToFirebase(isAutoPeriodic = false)
                }
                monitorNetworkConnection()
                onRestored(savedCode)
            }
        }.addOnFailureListener {
            // নেট না থাকলে সেশন মুছবে না
        }
    }
}

internal fun PlayerViewModel.isNameChar(c: Char): Boolean =
    c.isLetterOrDigit() ||
            c == '_' ||
            c.category == CharCategory.NON_SPACING_MARK ||
            c.category == CharCategory.COMBINING_SPACING_MARK

internal fun PlayerViewModel.isMentioned(message: String, myName: String, allNames: Collection<String>): Boolean {
    if (myName.isBlank()) return false
    var searchFrom = 0
    while (true) {
        val at = message.indexOf('@', searchFrom)
        if (at == -1) return false
        searchFrom = at + 1
        // ইমেইলের মতো "abc@rafi" ধরবে না
        if (at > 0 && isNameChar(message[at - 1])) continue
        var best: String? = null
        for (name in allNames) {
            if (name.isBlank()) continue
            val end = at + 1 + name.length
            if (end > message.length) continue
            if (!message.regionMatches(at + 1, name, 0, name.length, ignoreCase = true)) continue
            if (end < message.length && isNameChar(message[end])) continue
            if (best == null || name.length > best.length) best = name
        }

        if (best != null && best.equals(myName, ignoreCase = true)) return true
    }
}

internal fun PlayerViewModel.detachRoomListeners() {
    stopPresence()
    presenceListener?.let {
        try {
            com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
                .getReference(".info/connected").removeEventListener(it)
        } catch (_: Exception) {}
    }
    presenceListener = null
    roomMetaListener?.let { roomDbRef?.child("hostId")?.removeEventListener(it) }
    roomMetaListener = null
    membersListener?.let { roomDbRef?.child("members")?.removeEventListener(it) }
    membersListener = null
    playbackListener?.let { roomDbRef?.child("playbackState")?.removeEventListener(it) }
    playbackListener = null
    val mq = messagesQuery
    val ml = messagesListener
    if (mq != null && ml != null) {
        mq.removeEventListener(ml)
    }
    messagesListener = null
    messagesQuery = null
    suggestionsListener?.let { roomDbRef?.child("suggestions")?.removeEventListener(it) }
    suggestionsListener = null
    _fbSuggestions.value = emptyList()
    titleListener?.let { roomDbRef?.child("roomTitle")?.removeEventListener(it) }
    titleListener = null
    vibeListener?.let { roomDbRef?.child("roomVibe")?.removeEventListener(it) }
    vibeListener = null
    pinnedNoticeListener?.let { roomDbRef?.child("pinnedNotice")?.removeEventListener(it) }
    pinnedNoticeListener = null
    lockListener?.let { roomDbRef?.child("isLocked")?.removeEventListener(it) }
    lockListener = null
    pollListener?.let { roomDbRef?.child("activePoll")?.removeEventListener(it) }
    pollListener = null
    ratingsListener?.let { roomDbRef?.child("currentRatings")?.removeEventListener(it) }
    ratingsListener = null
    _roomTitle.value = ""
    _roomVibe.value = "Chill 🎧"
    _pinnedNotice.value = ""
    _isRoomLocked.value = false
    _activePoll.value = null
    _currentRatings.value = emptyMap()
    firebaseSyncDebounceJob?.cancel()
    firebaseSyncDebounceJob = null
}

internal fun PlayerViewModel.listenToRoomUpdates(context: Context, roomCode: String) {
    val deviceId = getDeviceId(context)
    // পুরোনো লিসেনার থাকলে আগে সরাও
    detachRoomListeners()
    val ref = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl).getReference("ListenTogetherRooms").child(roomCode)
    roomDbRef = ref

    // ১. রুম অস্তিত্ব / হোস্ট ট্র্যাকিং (রুম বন্ধ হলে তৎক্ষণাৎ শনাক্ত)
    roomMetaListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            try {
                if (!snapshot.exists()) {
                    if (_myRoomStatus.value != "disconnected") {
                        leaveRoom(context, skipRemoteCleanup = true)
                        Toast.makeText(context, "Room closed by host", Toast.LENGTH_SHORT).show()
                    }
                    return
                }
                val hostId = snapshot.getValue(String::class.java) ?: ""
                val cur = _currentListenRoom.value ?: com.musicplayer.lytrix.model.ListenRoom(roomCode = roomCode)
                _currentListenRoom.value = cur.copy(hostId = hostId, roomCode = roomCode)
            } catch (e: Throwable) { e.printStackTrace() }
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("hostId").addValueEventListener(roomMetaListener!!)

    // 🟢 প্রেজেন্স লিসেনার: অনলাইনে থাকলে true, ডিসকানেক্ট হলে server-side এ online = false (Away 💤)
    val connectedRef = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl).getReference(".info/connected")
    presenceListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            val connected = snapshot.getValue(Boolean::class.java) ?: false
            if (connected && roomDbRef != null && _myRoomStatus.value != "disconnected" && _myRoomStatus.value != "pending") {
                val memberRef = roomDbRef?.child("members")?.child(deviceId)
                memberRef?.child("online")?.onDisconnect()?.setValue(false)
                memberRef?.child("online")?.setValue(true)
            }
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    connectedRef.addValueEventListener(presenceListener!!)

    // ২. মেম্বার লিসেনার (শুধু মেম্বারদের জয়েন/লিভ/অনুমোদনে কল হবে, গান চলা বা মেসেজে নয়)
    membersListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            try {
                if (!snapshot.exists()) return
                val membersMap = HashMap<String, com.musicplayer.lytrix.model.RoomMember>()
                for (child in snapshot.children) {
                    val member = child.getValue(com.musicplayer.lytrix.model.RoomMember::class.java)
                    val key = child.key
                    if (member != null && key != null) {
                        membersMap[key] = member
                        // 🔥 অটো-অ্যাপ্রুভ অন থাকলে হোস্ট স্বয়ংক্রিয়ভাবে পেন্ডিং মেম্বারকে অ্যাপ্রুভ করবে
                        if ((_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") && _fbAutoApproveJoins.value && member.status == "pending") {
                            ref.child("members").child(key).child("status").setValue("approved")
                        }
                    }
                }
                val myMemberData = membersMap[deviceId]
                if (myMemberData != null) {
                    if (_myRoomStatus.value != myMemberData.status) {
                        val previousStatus = _myRoomStatus.value
                        val newStatus = myMemberData.status
                        _myRoomStatus.value = newStatus
                        val wasController = previousStatus == "host" || previousStatus == "co_host"
                        val isController = newStatus == "host" || newStatus == "co_host"
                        // 🔥 হোস্ট বা কো-হোস্ট হলে সিঙ্ক চালু, গেস্ট হলে বন্ধ
                        if (isController && !wasController) {
                            startHostSyncing()
                        } else if (wasController && !isController) {
                            syncJob?.cancel()
                            playerListener?.let { mediaController?.removeListener(it) }
                            playerListener = null
                        }

                        // 🔥 নতুন হোস্ট হলে: ডিসকানেক্টে রুম মোছার নির্দেশ বাদ ও প্রেজেন্স স্টার্ট
                        if (newStatus == "host" && previousStatus != "host") {
                            context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                                .putBoolean("is_host", true).apply()
                            cancelLeaveMessage()
                            roomDbRef?.child("members")?.child(deviceId)?.onDisconnect()?.cancel()
                            roomDbRef?.let { startPresence(context, it, deviceId) }
                        }

                        // 🔥 হোস্ট থেকে গেস্ট হলে: রুম মোছার নির্দেশ বাতিল
                        if (previousStatus == "host" && newStatus != "host") {
                            context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                                .putBoolean("is_host", false).apply()
                            roomDbRef?.onDisconnect()?.cancel()
                            voicesRef()?.onDisconnect()?.cancel()
                        }

                        // 🔥 জয়েন অ্যাপ্রুভ হলে: পেন্ডিং ডিসকানেক্ট বাতিল, প্রেজেন্স সেট এবং হোস্টের গানে সিঙ্ক
                        if (previousStatus == "pending" && (newStatus == "approved" || newStatus == "co_host")) {
                            roomDbRef?.child("members")?.child(deviceId)?.onDisconnect()?.cancel()
                            val memberRef = roomDbRef?.child("members")?.child(deviceId)
                            memberRef?.child("online")?.onDisconnect()?.setValue(false)
                            memberRef?.child("online")?.setValue(true)
                            Toast.makeText(context, "Joined successfully!", Toast.LENGTH_SHORT).show()
                            sendSystemMessage("👋 $myUserName joined the room")
                            _currentListenRoom.value?.playbackState?.let { currentPlayback ->
                                if (currentPlayback.songId.isNotEmpty()) {
                                    syncPlayerWithHost(context, currentPlayback)
                                }
                            }
                        }
                    }
                } else if (_myRoomStatus.value != "disconnected" && _myRoomStatus.value != "pending") {
                    leaveRoom(context, skipRemoteCleanup = true)
                    Toast.makeText(context, "You were removed from the room", Toast.LENGTH_SHORT).show()
                    return
                }

                val cur = _currentListenRoom.value ?: com.musicplayer.lytrix.model.ListenRoom(roomCode = roomCode)
                _currentListenRoom.value = cur.copy(members = membersMap, roomCode = roomCode)
            } catch (e: Throwable) { e.printStackTrace() }
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("members").addValueEventListener(membersListener!!)

    // ৩. প্লেব্যাক স্টেট লিসেনার (প্লে/পজ/সিক/গান বদলানোর সময় শুধু এই নোডে ডাউনলোড হবে)
    playbackListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            try {
                val playbackState = snapshot.getValue(com.musicplayer.lytrix.model.SyncState::class.java) ?: return
                val cur = _currentListenRoom.value ?: com.musicplayer.lytrix.model.ListenRoom(roomCode = roomCode)
                _currentListenRoom.value = cur.copy(playbackState = playbackState, roomCode = roomCode)

                val status = _myRoomStatus.value
                if (status == "approved" || status == "co_host" || status == "host") {
                    syncPlayerWithHost(context, playbackState)
                }
            } catch (e: Throwable) { e.printStackTrace() }
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("playbackState").addValueEventListener(playbackListener!!)

    // ৪. মেসেজ লিসেনার (চাইল্ড লিসেনার + limitToLast(50) — ব্যান্ডউইথ সাশ্রয়ী)
    val mQuery = ref.child("messages").limitToLast(50)
    messagesQuery = mQuery
    var initialMessagesLoaded = false

    messagesListener = object : com.google.firebase.database.ChildEventListener {
        override fun onChildAdded(snapshot: com.google.firebase.database.DataSnapshot, previousChildName: String?) {
            try {
                val msg = snapshot.getValue(com.musicplayer.lytrix.model.ChatMessage::class.java) ?: return
                val msgKey = snapshot.key ?: return
                val cur = _currentListenRoom.value ?: com.musicplayer.lytrix.model.ListenRoom(roomCode = roomCode)
                val updatedMessages = HashMap(cur.messages)
                updatedMessages[msgKey] = msg
                _currentListenRoom.value = cur.copy(messages = updatedMessages, roomCode = roomCode)

                // শুধুমাত্র ইনিশিয়াল হিস্টোরি লোডের পরের নতুন লাইভ মেসেজে মেনশন নোটিফিকেশন দেবে
                if (initialMessagesLoaded && msg.senderId != deviceId) {
                    val currentUserName = myUserName.ifEmpty { getSavedUserName(context) }
                    val memberNames = cur.members.values.map { it.name } + currentUserName
                    if (isMentioned(msg.message, currentUserName, memberNames)) {
                        Toast.makeText(context, "💬 ${msg.senderName} mentioned you!", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Throwable) { e.printStackTrace() }
        }

        override fun onChildChanged(snapshot: com.google.firebase.database.DataSnapshot, previousChildName: String?) {
            try {
                val msg = snapshot.getValue(com.musicplayer.lytrix.model.ChatMessage::class.java) ?: return
                val msgKey = snapshot.key ?: return
                val cur = _currentListenRoom.value ?: return
                val updatedMessages = HashMap(cur.messages)
                updatedMessages[msgKey] = msg
                _currentListenRoom.value = cur.copy(messages = updatedMessages)
            } catch (e: Throwable) { e.printStackTrace() }
        }

        override fun onChildRemoved(snapshot: com.google.firebase.database.DataSnapshot) {
            try {
                val msgKey = snapshot.key ?: return
                val cur = _currentListenRoom.value ?: return
                val updatedMessages = HashMap(cur.messages)
                updatedMessages.remove(msgKey)
                _currentListenRoom.value = cur.copy(messages = updatedMessages)
            } catch (e: Throwable) { e.printStackTrace() }
        }

        override fun onChildMoved(snapshot: com.google.firebase.database.DataSnapshot, previousChildName: String?) {}
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
            Toast.makeText(context, "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
        }
    }

    mQuery.addChildEventListener(messagesListener!!)
    mQuery.addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            initialMessagesLoaded = true
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
            initialMessagesLoaded = true
        }
    })

    // ৫. সং সাজেশন লিসেনার (মেম্বারদের গানের রিকোয়েস্ট)
    suggestionsListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            try {
                val list = mutableListOf<com.musicplayer.lytrix.model.FirebaseSongSuggestion>()
                for (child in snapshot.children) {
                    val sugg = child.getValue(com.musicplayer.lytrix.model.FirebaseSongSuggestion::class.java)
                    if (sugg != null) {
                        list.add(sugg)
                    }
                }
                _fbSuggestions.value = list.sortedBy { it.timestamp }

                // 🔥 অটো-অ্যাপ্রুভ অন থাকলে হোস্ট সাথে সাথে গান প্লে করবে
                if ((_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") && _fbAutoApproveSuggestions.value) {
                    list.firstOrNull()?.let { autoSugg ->
                        approveFirebaseSuggestion(autoSugg)
                    }
                }
            } catch (e: Throwable) { e.printStackTrace() }
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("suggestions").addValueEventListener(suggestionsListener!!)

    // ৬. রুম টাইটেল লিসেনার
    titleListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _roomTitle.value = snapshot.getValue(String::class.java) ?: ""
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("roomTitle").addValueEventListener(titleListener!!)

    // ৭. রুম ভাইব লিসেনার
    vibeListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _roomVibe.value = snapshot.getValue(String::class.java) ?: "Chill 🎧"
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("roomVibe").addValueEventListener(vibeListener!!)

    // ৮. পিন করা নোটিশ লিসেনার
    pinnedNoticeListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _pinnedNotice.value = snapshot.getValue(String::class.java) ?: ""
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("pinnedNotice").addValueEventListener(pinnedNoticeListener!!)

    // ৯. লক লিসেনার
    lockListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _isRoomLocked.value = snapshot.getValue(Boolean::class.java) ?: false
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("isLocked").addValueEventListener(lockListener!!)

    // ১০. লাইভ পোল লিসেনার
    pollListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            _activePoll.value = snapshot.getValue(com.musicplayer.lytrix.model.RoomPoll::class.java)
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("activePoll").addValueEventListener(pollListener!!)

    // ১১. স্টার রেটিং লিসেনার
    ratingsListener = object : com.google.firebase.database.ValueEventListener {
        override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            val map = mutableMapOf<String, Int>()
            for (child in snapshot.children) {
                val r = child.getValue(Int::class.java)
                if (r != null && child.key != null) {
                    map[child.key!!] = r
                }
            }
            _currentRatings.value = map
        }
        override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
    }
    ref.child("currentRatings").addValueEventListener(ratingsListener!!)
    startPresence(context, ref, deviceId)
}

internal fun PlayerViewModel.startHostSyncing() {
    syncJob?.cancel()
    val controller = mediaController ?: return
    playerListener?.let { controller.removeListener(it) }
    playerListener = object : androidx.media3.common.Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            // 🔥 অন্যের কমান্ড বসানোর প্রতিধ্বনি হলে ফায়ারবেসে ফেরত লিখবে না
            if (isRemoteApplyActive()) return
            if (_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") {
                val dbState = _currentListenRoom.value?.playbackState
                // শুধু বাফারিংয়ের কারণে isPlaying বদলালে কিছু লিখবে না
                if (dbState != null && dbState.isPlaying == controller.playWhenReady) return
                forceSyncToFirebase(isAutoPeriodic = false)
            }
        }

        override fun onPositionDiscontinuity(oldPosition: androidx.media3.common.Player.PositionInfo, newPosition: androidx.media3.common.Player.PositionInfo, reason: Int) {
            if (isRemoteApplyActive()) return
            if ((_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") &&
                reason == androidx.media3.common.Player.DISCONTINUITY_REASON_SEEK) {
                forceSyncToFirebase(isAutoPeriodic = false)
            }
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            if (_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") {
                val currentId = mediaItem?.mediaId ?: ""
                if (currentId != lastBroadcastedSongId && currentId.isNotEmpty()) {
                    lastBroadcastedSongId = currentId
                    sendSystemMessage("🎵 Song changed to: ${_currentSong.value?.title}")
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val status = _myRoomStatus.value
            if ((status == "host" || status == "co_host") && playbackState == androidx.media3.common.Player.STATE_READY) {
                val dbState = _currentListenRoom.value?.playbackState
                val currentlyPlayingId = _currentSong.value?.originalId ?: _currentSong.value?.id.toString()
                // Echo Blocker: অন্য কেউ গান চেঞ্জ করলে ফায়ারবেসে ওভাররাইট করবে না
                if (dbState != null && dbState.songId == currentlyPlayingId) return
                forceSyncToFirebase(isAutoPeriodic = false)
            } else if (status == "approved" && playbackState == androidx.media3.common.Player.STATE_READY) {
                val roomState = _currentListenRoom.value?.playbackState
                if (roomState != null) {
                    val timeDiff = System.currentTimeMillis() - roomState.updatedAt
                    val expectedPosition = roomState.currentPosition + if (roomState.isPlaying) timeDiff else 0L
                    if (Math.abs(controller.currentPosition - expectedPosition) > 2500) {
                        controller.seekTo(expectedPosition)
                    }

                    if (roomState.isPlaying && !controller.playWhenReady) controller.play()
                    else if (!roomState.isPlaying && controller.playWhenReady) controller.pause()
                }
            }
        }
    }

    controller.addListener(playerListener!!)
}

fun PlayerViewModel.forceSyncToFirebase(isAutoPeriodic: Boolean = false) {
    if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
    firebaseSyncDebounceJob?.cancel()
    firebaseSyncDebounceJob = viewModelScope.launch(Dispatchers.Main) {
        // ১৫০ms debounce যাতে দ্রুত পর পর ঘটা কলব্যাক একাধিক বার নেটওয়ার্কে না লেখে
        if (!isAutoPeriodic) {
            delay(150)
        }
        val controller = mediaController ?: return@launch
        val song = _currentSong.value ?: return@launch
        val newSongId = song.originalId ?: song.id.toString()
        if (lastBroadcastedSongId != newSongId) {
            lastBroadcastedSongId = newSongId
            roomDbRef?.child("currentRatings")?.removeValue()
        }
        val timestamp = System.currentTimeMillis()
        val syncTimestamp = if (isAutoPeriodic) lastSyncedUpdatedAt else timestamp
        val directStream = if (song.uriString.isNotBlank()) song.uriString else (controller.currentMediaItem?.localConfiguration?.uri?.toString() ?: "")
        val activeParams = controller.playbackParameters
        val hostSpeed = currentPlaybackSpeed.value.takeIf { it in 0.25f..3.0f } ?: activeParams.speed
        val currentCategory = _currentMediaCategory.value.ifBlank {
            if (song.filePath?.contains("PODCAST", ignoreCase = true) == true) "PODCAST"
            else if (song.filePath?.contains("AUDIOBOOK", ignoreCase = true) == true) "AUDIOBOOK"
            else "MUSIC"
        }
        val syncData = com.musicplayer.lytrix.model.SyncState(
            songId = song.originalId ?: song.id.toString(), title = song.title, artist = song.artist,
            // 🔥 isPlaying নয়, playWhenReady: বাফারিংয়ের সময়ও "চলছে" ধরা হবে
            imageUrl = song.albumArtUriString ?: "", streamUrl = directStream, isPlaying = controller.playWhenReady,
            currentPosition = controller.currentPosition, updatedAt = syncTimestamp,
            playbackSpeed = hostSpeed,
            mediaCategory = currentCategory
        )
        if (!isAutoPeriodic) lastSyncedUpdatedAt = syncTimestamp
        roomDbRef?.child("playbackState")?.setValue(syncData)
    }
}

internal fun PlayerViewModel.syncPlayerWithHost(context: Context, hostState: com.musicplayer.lytrix.model.SyncState) {
    val controller = mediaController ?: return
    if (hostState.songId.isEmpty() || hostState.updatedAt <= lastSyncedUpdatedAt) return
    lastSyncedUpdatedAt = hostState.updatedAt

    // 🔥 প্লেব্যাক স্পিড সিঙ্ক (পডকাস্ট বা অডিওবুকের ক্ষেত্রে নিখুঁত টাইম সিঙ্ক বজায় রাখে)
    val hostSpeed = hostState.playbackSpeed.takeIf { it in 0.25f..3.0f } ?: 1.0f
    if (Math.abs(currentPlaybackSpeed.value - hostSpeed) > 0.05f) {
        setPlaybackSpeed(hostSpeed, immediate = true)
    }

    val currentlyPlayingId = _currentSong.value?.originalId ?: _currentSong.value?.id.toString()
    if (currentlyPlayingId != hostState.songId) {
        _currentRatings.value = emptyMap()
        // 🔥 গান বদল অন্যের কাছ থেকে এসেছে: প্রতিধ্বনি বন্ধ, আর "Song changed" মেসেজ আমি লিখব না
        markRemoteApply()
        lastBroadcastedSongId = hostState.songId.hashCode().toLong().toString()
        val timeDiff = System.currentTimeMillis() - hostState.updatedAt
        val expectedPosition = hostState.currentPosition + if (hostState.isPlaying) timeDiff else 0L
        val isJioSaavn = hostState.imageUrl.contains("saavn", ignoreCase = true) || hostState.streamUrl.contains("saavn", ignoreCase = true)
        val isYouTubeUrl = hostState.streamUrl.contains("youtube.com", ignoreCase = true) || hostState.streamUrl.contains("youtu.be", ignoreCase = true)
        val isDirectHttpUrl = hostState.streamUrl.startsWith("http", ignoreCase = true) && !isYouTubeUrl
        val isShowCategory = hostState.mediaCategory.equals("PODCAST", ignoreCase = true) || hostState.mediaCategory.equals("AUDIOBOOK", ignoreCase = true)
        if (isShowCategory) {
            _currentMediaCategory.value = hostState.mediaCategory.uppercase()
        } else if (!isDirectHttpUrl) {
            _currentMediaCategory.value = "MUSIC"
        }
        val songToSync = if (isJioSaavn && hostState.streamUrl.isNotEmpty()) {
            Song(
                id = hostState.songId.hashCode().toLong(), title = hostState.title, artist = hostState.artist,
                album = "Listen Together", duration = 0L, uriString = hostState.streamUrl, filePath = "ONLINE",
                albumArtUriString = hostState.imageUrl, isVideo = false, hasLyrics = false, originalId = hostState.songId
            )
        } else if (isDirectHttpUrl) {
            val isAb = hostState.title.contains("audiobook", ignoreCase = true) ||
                       hostState.artist.contains("audiobook", ignoreCase = true) ||
                       hostState.streamUrl.contains("librivox", ignoreCase = true) ||
                       hostState.mediaCategory.equals("AUDIOBOOK", ignoreCase = true)
            val targetCategory = if (isAb) "AUDIOBOOK" else "PODCAST"
            _currentMediaCategory.value = targetCategory
            Song(
                id = hostState.songId.hashCode().toLong(), title = hostState.title, artist = hostState.artist,
                album = if (isAb) "Audiobook" else "Podcast", duration = 0L, uriString = hostState.streamUrl,
                filePath = if (isAb) "ONLINE_AUDIOBOOK" else "ONLINE_PODCAST",
                albumArtUriString = hostState.imageUrl, isVideo = false, hasLyrics = false, originalId = hostState.songId,
                mediaType = targetCategory
            )
        } else {
            val realId = hostState.songId
            val isPod = hostState.mediaCategory.equals("PODCAST", ignoreCase = true)
            Song(
                id = realId.hashCode().toLong(), title = hostState.title, artist = hostState.artist,
                album = if (isPod) "Podcast" else "Listen Together", duration = 0L,
                uriString = "https://www.youtube.com/watch?v=$realId",
                filePath = if (isPod) "ONLINE_PODCAST" else "ONLINE_LYTRIX", albumArtUriString = hostState.imageUrl,
                isVideo = false, hasLyrics = false, originalId = realId,
                mediaType = if (isPod) "PODCAST" else "MUSIC"
            )
        }
        playSong(songToSync, listOf(songToSync), initialPositionMs = expectedPosition)
        if (!hostState.isPlaying) {
            controller.pause()
        }
        return
    }

    // একই গান বাজলে নরমাল সিঙ্ক
    val timeDiff = System.currentTimeMillis() - hostState.updatedAt
    val expectedPosition = hostState.currentPosition + if (hostState.isPlaying) timeDiff else 0L
    // পজ অবস্থায় পজিশন হুবহু মেলানো হবে (৫০০ms), চলার সময় ২.৫ সেকেন্ডের ফারাক সহ্য করা হবে
    val needSeek = Math.abs(controller.currentPosition - expectedPosition) > (if (hostState.isPlaying) 2500 else 500)
    val needPlay = hostState.isPlaying && !controller.playWhenReady
    val needPause = !hostState.isPlaying && controller.playWhenReady
    if (needSeek || needPlay || needPause) markRemoteApply()
    if (needSeek) controller.seekTo(expectedPosition)
    if (needPlay) controller.play()
    else if (needPause) controller.pause()
}

fun PlayerViewModel.sendChatMessage(context: Context, text: String, replyTo: com.musicplayer.lytrix.model.ChatMessage? = null) {
    if (text.isBlank() || roomDbRef == null) return
    if (_myRoomStatus.value == "pending" || _myRoomStatus.value == "disconnected") {
        Toast.makeText(context, "You cannot chat yet!", Toast.LENGTH_SHORT).show()
        return
    }

    val deviceId = getDeviceId(context)
    val pushId = roomDbRef?.child("messages")?.push()?.key ?: return
    val chatMessage = com.musicplayer.lytrix.model.ChatMessage(
        senderId = deviceId, senderName = myUserName, message = text.trim(),
        timestamp = System.currentTimeMillis(), role = _myRoomStatus.value,
        replyToId = replyTo?.let { "${it.senderId}_${it.timestamp}" } ?: "",
        replyToName = replyTo?.senderName ?: "",
        replyToText = replyTo?.let { replyPreviewText(it) } ?: ""
    )
    roomDbRef?.child("messages")?.child(pushId)?.setValue(chatMessage)?.addOnSuccessListener {
        pruneOldMessages()
    }
}

fun PlayerViewModel.approveMember(memberId: String) {
    if (_myRoomStatus.value == "host" || _myRoomStatus.value == "co_host") {
        roomDbRef?.child("members")?.child(memberId)?.child("status")?.setValue("approved")
    }
}

fun PlayerViewModel.suggestTrackToFirebase(
    title: String,
    artist: String,
    imageUrl: String,
    streamUrl: String,
    songId: String
) {
    val ref = roomDbRef ?: return
    val myName = myUserName.ifEmpty { appContext?.let { getSavedUserName(it) } ?: "Guest" }
    val suggestionId = ref.child("suggestions").push().key ?: System.currentTimeMillis().toString()
    val suggestion = com.musicplayer.lytrix.model.FirebaseSongSuggestion(
        suggestionId = suggestionId,
        senderId = myDeviceId,
        senderName = myName,
        songId = songId,
        title = title,
        artist = artist,
        imageUrl = imageUrl,
        streamUrl = streamUrl,
        timestamp = System.currentTimeMillis()
    )
    ref.child("suggestions").child(suggestionId).setValue(suggestion)
}

fun PlayerViewModel.approveFirebaseSuggestion(suggestion: com.musicplayer.lytrix.model.FirebaseSongSuggestion) {
    if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
    roomDbRef?.child("suggestions")?.child(suggestion.suggestionId)?.removeValue()

    val isJioSaavn = suggestion.imageUrl.contains("saavn", ignoreCase = true) || suggestion.streamUrl.contains("saavn", ignoreCase = true)
    val isYouTubeUrl = suggestion.streamUrl.contains("youtube.com", ignoreCase = true) || suggestion.streamUrl.contains("youtu.be", ignoreCase = true)
    val isDirectHttpUrl = suggestion.streamUrl.startsWith("http", ignoreCase = true) && !isYouTubeUrl

    val songToPlay = when {
        isJioSaavn && suggestion.streamUrl.isNotEmpty() -> Song(
            id = suggestion.songId.hashCode().toLong(), title = suggestion.title, artist = suggestion.artist,
            album = "Listen Together", duration = 0L, uriString = suggestion.streamUrl, filePath = "ONLINE",
            albumArtUriString = suggestion.imageUrl, isVideo = false, hasLyrics = false, originalId = suggestion.songId
        )
        isDirectHttpUrl -> Song(
            id = suggestion.songId.hashCode().toLong(), title = suggestion.title, artist = suggestion.artist,
            album = "Listen Together", duration = 0L, uriString = suggestion.streamUrl, filePath = "ONLINE",
            albumArtUriString = suggestion.imageUrl, isVideo = false, hasLyrics = false, originalId = suggestion.songId
        )
        else -> {
            val realId = suggestion.songId.removePrefix("saavn:")
            Song(
                id = realId.hashCode().toLong(), title = suggestion.title, artist = suggestion.artist,
                album = "Listen Together", duration = 0L,
                uriString = "https://www.youtube.com/watch?v=$realId",
                filePath = "ONLINE_LYTRIX", albumArtUriString = suggestion.imageUrl,
                isVideo = false, hasLyrics = false, originalId = realId
            )
        }
    }

    playSong(songToPlay, listOf(songToPlay))
    forceSyncToFirebase(isAutoPeriodic = false)
    sendSystemMessage("💡 Playing suggested song: ${suggestion.title} (from ${suggestion.senderName})")
}

fun PlayerViewModel.rejectFirebaseSuggestion(suggestionId: String) {
    if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
    roomDbRef?.child("suggestions")?.child(suggestionId)?.removeValue()
}

fun PlayerViewModel.suggestTrackToActiveRoom(
    id: String,
    title: String,
    artist: String,
    album: String,
    thumbnail: String,
    streamUrl: String = "",
    context: Context
) {
    if (metroManager.roomRole.value == com.musicplayer.lytrix.listentogether.metro.MetroRoomRole.GUEST) {
        val track = com.musicplayer.lytrix.listentogether.metro.TrackInfo(
            id = id,
            title = title,
            artist = artist,
            album = album,
            duration = 0L,
            thumbnail = thumbnail
        )
        metroManager.suggestTrack(track)
        Toast.makeText(context, "Track suggested to Metro Host!", Toast.LENGTH_SHORT).show()
    } else if (_myRoomStatus.value == "approved" || _myRoomStatus.value == "co_host") {
        suggestTrackToFirebase(
            title = title,
            artist = artist,
            imageUrl = thumbnail,
            streamUrl = streamUrl,
            songId = id
        )
        Toast.makeText(context, "Track suggested to VIP Host!", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "You are not a guest in any room!", Toast.LENGTH_SHORT).show()
    }
}

fun PlayerViewModel.kickMember(memberId: String) {
    val myStatus = _myRoomStatus.value
    if (myStatus != "host" && myStatus != "co_host") return
    val ref = roomDbRef ?: return
    val target = _currentListenRoom.value?.members?.get(memberId)
    val kickerName = myUserName.ifEmpty { appContext?.let { getSavedUserName(it) } ?: "" }
    // Pending রিকোয়েস্ট রিজেক্ট করলে কিক মেসেজ দেবে না
    if (target != null && target.status != "pending") {
        sendSystemMessage("🚫 $kickerName kicked ${target.name}")
    }

    ref.child("members").child(memberId).removeValue()
    ref.child("coHosts").child(memberId).removeValue()
}

fun PlayerViewModel.makeCoHost(memberId: String) {
    if (_myRoomStatus.value == "host") {
        roomDbRef?.child("members")?.child(memberId)?.child("status")?.setValue("co_host")
        roomDbRef?.child("coHosts")?.child(memberId)?.setValue(true)
    }
}

fun PlayerViewModel.demoteToGuest(memberId: String) {
    if (_myRoomStatus.value == "host") {
        roomDbRef?.child("members")?.child(memberId)?.child("status")?.setValue("approved")
        roomDbRef?.child("coHosts")?.child(memberId)?.removeValue()
    }
}

fun PlayerViewModel.transferHost(newHostId: String) {
    if (_myRoomStatus.value == "host") {
        val appCtx = appContext ?: return
        val myId = myDeviceId.ifEmpty { getDeviceId(appCtx) }
        val targetName = _currentListenRoom.value?.members?.get(newHostId)?.name ?: "Member"
        val updates = hashMapOf<String, Any>(
            "hostId" to newHostId,
            "members/$newHostId/status" to "host",
            "members/$myId/status" to "approved"
        )
        roomDbRef?.updateChildren(updates)?.addOnSuccessListener {
            _myRoomStatus.value = "approved"
            appCtx.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit()
                .putBoolean("is_host", false).apply()
            syncJob?.cancel()
            playerListener?.let { mediaController?.removeListener(it) }
            playerListener = null
            roomDbRef?.let { startPresence(appCtx, it, myId) }
            sendSystemMessage("👑 Host transferred to $targetName")
            Toast.makeText(appCtx, "Host transferred to $targetName", Toast.LENGTH_SHORT).show()
        }
    }
}

fun PlayerViewModel.leaveRoom(context: Context, skipRemoteCleanup: Boolean = false) {
    val deviceId = getDeviceId(context)
    cancelLeaveMessage()
    syncJob?.cancel()
    // 🎤 ভয়েস রেকর্ডিং/প্লেব্যাক বন্ধ ও ক্যাশ পরিষ্কার
    cancelVoiceRecording()
    stopVoicePlayback()
    clearVoiceCache(context)
    // আগে লিসেনারগুলো সরাও, যাতে নিজের লেখার কারণে কোনো কলব্যাক না আসে
    detachRoomListeners()
    playerListener?.let { mediaController?.removeListener(it) }
    playerListener = null
    networkListener?.let {
        com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
            .getReference(".info/connected").removeEventListener(it)
    }

    val ref = roomDbRef
    val status = _myRoomStatus.value
    // রুম আগেই ডিলিট হয়ে গেলে (বা কিক হলে) Firebase-এ কিছুই লিখবে না
    if (ref != null && !skipRemoteCleanup) {
        if (status == "host") {
            ref.onDisconnect().cancel()
            voicesRef()?.onDisconnect()?.cancel()
            voicesRef()?.removeValue()   // 🎤 ভয়েসগুলোও মুছবে
            ref.removeValue()
            Toast.makeText(context, "Room closed", Toast.LENGTH_SHORT).show()
        } else {
            if (status == "approved" || status == "co_host") {
                sendSystemMessage("🚶‍♂️ $myUserName left the room")
            }

            ref.child("members").child(deviceId).onDisconnect().cancel()
            ref.child("members").child(deviceId).removeValue().addOnCompleteListener {
                ref.child("members").get().addOnSuccessListener { memSnap ->
                    var hasOnline = false
                    for (c in memSnap.children) {
                        if (c.child("online").getValue(Boolean::class.java) == true) {
                            hasOnline = true
                            break
                        }
                    }
                    if (!hasOnline) {
                        ref.removeValue()
                        voicesRef()?.removeValue()
                    }
                }
            }
        }
    }

    context.getSharedPreferences("listen_together_session", Context.MODE_PRIVATE).edit().clear().apply()
    roomDbRef = null
    _currentListenRoom.value = null
    _myRoomStatus.value = "disconnected"
    clearPendingRoomCode()
    lastBroadcastedSongId = ""
    lastSyncedUpdatedAt = 0L
    _fbAutoApproveJoins.value = false
    _fbAutoApproveSuggestions.value = false
}
