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


internal fun PlayerViewModel.voicesRef(): com.google.firebase.database.DatabaseReference? {
    val code = roomDbRef?.key ?: return null
    return com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
        .getReference("ListenTogetherVoices").child(code)
}

@Suppress("DEPRECATION")
internal fun PlayerViewModel.newRecorder(context: Context): android.media.MediaRecorder {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        android.media.MediaRecorder(context)
    } else {
        android.media.MediaRecorder()
    }
}

fun PlayerViewModel.startVoiceRecording(context: Context) {
    if (_voiceState.value != "idle") return
    val status = _myRoomStatus.value
    if (roomDbRef == null || status == "pending" || status == "disconnected") {
        Toast.makeText(context, "Join a room first!", Toast.LENGTH_SHORT).show()
        return
    }

    if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
        Toast.makeText(context, "Microphone permission required!", Toast.LENGTH_SHORT).show()
        return
    }

    stopVoicePlayback() // কথা বলার সময় অন্য ভয়েস বন্ধ
    // 💎 ফ্রি: ১৫ সেকেন্ড, প্রিমিয়াম: ৩০ সেকেন্ড
    voiceIsPremium = isUserPremium(context)
    maxVoiceSeconds = if (voiceIsPremium) 30 else 15
    _voiceMaxSeconds.value = maxVoiceSeconds
    // 🎵 গানের ভলিউম কমিয়ে দিই, যাতে মাইকে গান না ধরে
    duckMusic(recordingMusicVolume)
    val file = java.io.File(context.cacheDir, "voice_rec_${System.currentTimeMillis()}.m4a")
    var started = false
    // প্রথমে ১৬ kbps (≈১২০KB/মিনিট), কোনো ফোন না নিলে ৩২ kbps
    for (bitRate in listOf(16000, 32000)) {
        val recorder = newRecorder(context)
        try {
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioChannels(1)
            recorder.setAudioSamplingRate(16000)
            recorder.setAudioEncodingBitRate(bitRate)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            voiceRecorder = recorder
            started = true
            break
        } catch (e: Exception) {
            e.printStackTrace()
            try { recorder.release() } catch (x: Exception) {}
        }
    }

    if (!started) {
        restoreMusicVolume()
        file.delete()
        Toast.makeText(context, "Could not start recording", Toast.LENGTH_SHORT).show()
        return
    }

    voiceFile = file
    voiceStartTime = System.currentTimeMillis()
    voiceFinalSeconds = 0
    _voiceSeconds.value = 0
    _voiceState.value = "recording"
    voiceTimerJob?.cancel()
    voiceTimerJob = viewModelScope.launch {
        while (isActive) {
            delay(200)
            val elapsedMs = System.currentTimeMillis() - voiceStartTime
            _voiceSeconds.value = (elapsedMs / 1000).toInt().coerceAtMost(maxVoiceSeconds)
            if (elapsedMs >= maxVoiceSeconds * 1000L) {
                // সীমা পূর্ণ: রেকর্ডিং বন্ধ, সেন্ডের জন্য রেডি
                if (!finishRecording()) {
                    cancelVoiceRecording()
                } else if (!voiceIsPremium) {
                    appContext?.let {
                        Toast.makeText(it, "Free limit reached (${maxVoiceSeconds}s). Premium users can send 30s!", Toast.LENGTH_LONG).show()
                    }
                }

                break
            }
        }
    }
}

internal fun PlayerViewModel.finishRecording(): Boolean {
    voiceTimerJob?.cancel()
    voiceTimerJob = null
    restoreMusicVolume() // 🎵 রেকর্ডিং শেষ: গান আবার আগের ভলিউমে
    val recorder = voiceRecorder
    voiceRecorder = null
    var ok = false
    if (recorder != null) {
        try {
            recorder.stop()
            ok = true
        } catch (e: Exception) {
            e.printStackTrace() // খুব ছোট রেকর্ডিংয়ে stop() ফেল করে
        }

        try { recorder.release() } catch (e: Exception) {}
    }

    val elapsedMs = System.currentTimeMillis() - voiceStartTime
    voiceFinalSeconds = ((elapsedMs + 500) / 1000).toInt().coerceIn(0, maxVoiceSeconds)
    _voiceSeconds.value = voiceFinalSeconds
    if (ok) _voiceState.value = "ready"
    return ok
}

fun PlayerViewModel.cancelVoiceRecording() {
    val state = _voiceState.value
    if (state != "recording" && state != "ready") return
    voiceTimerJob?.cancel()
    voiceTimerJob = null
    restoreMusicVolume() // 🎵 গান আবার আগের ভলিউমে
    voiceRecorder?.let {
        try { it.stop() } catch (e: Exception) {}
        try { it.release() } catch (e: Exception) {}
    }

    voiceRecorder = null
    voiceFile?.delete()
    voiceFile = null
    _voiceSeconds.value = 0
    _voiceState.value = "idle"
}

fun PlayerViewModel.sendVoiceMessage(context: Context, replyTo: com.musicplayer.lytrix.model.ChatMessage? = null) {
    val state = _voiceState.value
    if (state != "recording" && state != "ready") return
    val status = _myRoomStatus.value
    val roomRef = roomDbRef
    val voicesNode = voicesRef()
    if (roomRef == null || voicesNode == null || status == "pending" || status == "disconnected") {
        cancelVoiceRecording()
        Toast.makeText(context, "You cannot send voice messages now!", Toast.LENGTH_SHORT).show()
        return
    }

    if (state == "recording" && !finishRecording()) {
        cancelVoiceRecording()
        Toast.makeText(context, "Recording too short!", Toast.LENGTH_SHORT).show()
        return
    }

    val file = voiceFile
    val seconds = voiceFinalSeconds
    if (file == null || !file.exists() || seconds < 1) {
        cancelVoiceRecording()
        Toast.makeText(context, "Recording too short!", Toast.LENGTH_SHORT).show()
        return
    }

    val voiceId = voicesNode.push().key
    val msgId = roomRef.child("messages").push().key
    if (voiceId == null || msgId == null) {
        cancelVoiceRecording()
        return
    }

    val deviceId = getDeviceId(context)
    val senderName = myUserName.ifEmpty { getSavedUserName(context) }
    val senderRole = status
    val appCtx = context.applicationContext
    _voiceState.value = "sending"
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val bytes = file.readBytes()
            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            if (base64.length > 390_000) throw IllegalStateException("Voice too large")
            // ১. আগে ভয়েস ডেটা আপলোড
            kotlinx.coroutines.withTimeout(20_000) { voicesNode.child(voiceId).setValue(base64).await() }
            // নিজের ফোনে ক্যাশ রাখি, যাতে নিজের ভয়েস প্লে করতে আবার ডাউনলোড না লাগে
            try { file.copyTo(java.io.File(appCtx.cacheDir, "voice_play_$voiceId.m4a"), overwrite = true) } catch (e: Exception) {}
            // ২. তারপর চ্যাটে মেসেজ
            val chatMessage = com.musicplayer.lytrix.model.ChatMessage(
                senderId = deviceId, senderName = senderName, message = "🎤 Voice message",
                timestamp = System.currentTimeMillis(), role = senderRole,
                type = "voice", voiceId = voiceId, audioDuration = seconds,
                replyToId = replyTo?.let { "${it.senderId}_${it.timestamp}" } ?: "",
                replyToName = replyTo?.senderName ?: "",
                replyToText = replyTo?.let { replyPreviewText(it) } ?: ""
            )
            kotlinx.coroutines.withTimeout(20_000) { roomRef.child("messages").child(msgId).setValue(chatMessage).await() }
            withContext(Dispatchers.Main) { pruneOldMessages() }
        } catch (e: Exception) {
            e.printStackTrace()
            try { voicesNode.child(voiceId).removeValue() } catch (x: Exception) {} // আধা-আপলোড মুছে ফেলি
            withContext(Dispatchers.Main) {
                Toast.makeText(appCtx, "Failed to send voice message", Toast.LENGTH_SHORT).show()
            }

        } finally {
            file.delete()
            withContext(Dispatchers.Main) {
                voiceFile = null
                _voiceSeconds.value = 0
                _voiceState.value = "idle"
            }
        }
    }
}

internal fun PlayerViewModel.pruneOldMessages() {
    val msgs = _currentListenRoom.value?.messages ?: return
    if (msgs.size > 50) {
        val oldest = msgs.entries.minByOrNull { it.value.timestamp } ?: return
        roomDbRef?.child("messages")?.child(oldest.key)?.removeValue()
        if (oldest.value.type == "voice" && oldest.value.voiceId.isNotBlank()) {
            voicesRef()?.child(oldest.value.voiceId)?.removeValue()
        }
    }
}

fun PlayerViewModel.toggleVoicePlayback(context: Context, voiceId: String) {
    if (voiceId.isBlank()) return
    if (_voiceState.value == "recording") return // রেকর্ডিং চলার সময় অন্য ভয়েস প্লে হবে না (গানের ভলিউম ঠিক রাখতে)
    if (_playingVoiceId.value == voiceId) {
        stopVoicePlayback()
        return
    }

    if (_loadingVoiceId.value == voiceId) return
    stopVoicePlayback()
    _loadingVoiceId.value = voiceId
    val appCtx = context.applicationContext
    val node = voicesRef()?.child(voiceId)
    voiceLoadJob = viewModelScope.launch(Dispatchers.IO) {
        try {
            val cacheFile = java.io.File(appCtx.cacheDir, "voice_play_$voiceId.m4a")
            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                val snap = kotlinx.coroutines.withTimeout(20_000) { node?.get()?.await() }
                val b64 = snap?.getValue(String::class.java)
                if (b64.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        _loadingVoiceId.value = null
                        Toast.makeText(appCtx, "Voice message not available", Toast.LENGTH_SHORT).show()
                    }

                    return@launch
                }

                cacheFile.writeBytes(android.util.Base64.decode(b64, android.util.Base64.NO_WRAP))
            }

            withContext(Dispatchers.Main) { startVoicePlayer(appCtx, voiceId, cacheFile) }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) {
                _loadingVoiceId.value = null
                Toast.makeText(appCtx, "Could not load voice message", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

internal fun PlayerViewModel.startVoicePlayer(context: Context, voiceId: String, file: java.io.File) {
    try {
        val player = android.media.MediaPlayer()
        voicePlayer = player
        player.setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .build()
        )
        player.setDataSource(file.absolutePath)
        player.setOnCompletionListener { stopVoicePlayback() }
        player.setOnErrorListener { _, _, _ -> stopVoicePlayback(); true }
        player.setVolume(1f, 1f)
        player.prepare()
        // 🔊 ভয়েস জোরালো করা
        try {
            voiceEnhancer?.release()
            voiceEnhancer = android.media.audiofx.LoudnessEnhancer(player.audioSessionId).apply {
                setTargetGain(voiceBoostMb)
                enabled = true
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        duckMusic() // 🎵 গান ১০%
        player.start()
        _loadingVoiceId.value = null
        _playingVoiceId.value = voiceId
    } catch (e: Exception) {
        e.printStackTrace()
        stopVoicePlayback()
        Toast.makeText(context, "Could not play voice message", Toast.LENGTH_SHORT).show()
    }
}

fun PlayerViewModel.stopVoicePlayback() {
    voiceLoadJob?.cancel()
    voiceLoadJob = null
    try { voiceEnhancer?.release() } catch (e: Exception) {}
    voiceEnhancer = null
    voicePlayer?.let {
        try { it.stop() } catch (e: Exception) {}
        try { it.release() } catch (e: Exception) {}
    }

    voicePlayer = null
    _playingVoiceId.value = null
    _loadingVoiceId.value = null
    restoreMusicVolume() // 🎵 গান আবার আগের ভলিউমে
}

internal fun PlayerViewModel.duckMusic(level: Float = 0.1f) {
    val c = mediaController ?: return
    if (duckedPrevVolume == null) duckedPrevVolume = c.volume
    c.volume = level
}

internal fun PlayerViewModel.restoreMusicVolume() {
    val prev = duckedPrevVolume
    duckedPrevVolume = null
    val c = mediaController
    if (c != null && prev != null) c.volume = if (prev < 0.05f) 1f else prev
}

internal fun PlayerViewModel.clearVoiceCache(context: Context) {
    try {
        context.cacheDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("voice_play_") || f.name.startsWith("voice_rec_")) f.delete()
        }

    } catch (e: Exception) {}
}
