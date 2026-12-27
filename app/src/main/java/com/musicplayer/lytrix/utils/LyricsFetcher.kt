package com.musicplayer.lytrix.utils

import android.content.Context
import android.util.Log // 🔥 লগ দেখার জন্য ইমপোর্ট করা হলো
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.lyrics.betterlyrics.BetterLyrics
import com.musicplayer.lytrix.lyrics.kugou.KuGou
import com.musicplayer.lytrix.lyrics.lrclib.LrcLib
import com.musicplayer.lytrix.lyrics.lrcred.LrcredLyrics
import com.musicplayer.lytrix.lyrics.paxsenix.PaxsenixLyrics
import com.musicplayer.lytrix.lyrics.simpmusic.SimpMusicLyrics
import com.musicplayer.lytrix.lyrics.unison.Unison
import com.musicplayer.lytrix.lyrics.youlyplus.YouLyPlus
import com.musicplayer.lytrix.lyrics.youtube.YouTubeLyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
object LyricsFetcher {

    private val lrcCache = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    fun clearLrcCache() {
        lrcCache.clear()
    }

    // SongScanner-এর জন্য সুপার-ফাস্ট ক্যাশড লিরিক্স চেকার (ব্যাজ ১০০% কাজ করবে)
    fun hasLyricsFast(song: Song): Boolean {
        try {
            val path = song.filePath
            if (path != null && !path.startsWith("ONLINE") && !path.startsWith("http")) {
                val lastSlash = path.lastIndexOf('/')
                if (lastSlash != -1) {
                    val parent = path.substring(0, lastSlash)
                    val fileName = path.substring(lastSlash + 1)
                    val dot = fileName.lastIndexOf('.')
                    val nameWithoutExt = if (dot != -1) fileName.substring(0, dot) else fileName
                    val expectedLrc = (nameWithoutExt + ".lrc").lowercase()

                    val set = lrcCache.getOrPut(parent) {
                        try {
                            val dir = File(parent)
                            dir.list { _, name -> name.endsWith(".lrc", ignoreCase = true) }
                                ?.map { it.lowercase() }
                                ?.toSet() ?: emptySet()
                        } catch (e: Exception) {
                            emptySet()
                        }
                    }
                    return set.contains(expectedLrc)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }
    suspend fun readLocalLrcFile(song: Song): String? {
        return withContext(Dispatchers.IO) {
            try {
                val path = song.filePath
                if (path != null && !path.startsWith("ONLINE") && !path.startsWith("OFFLINE") && !path.startsWith("http")) {
                    val file = File(path)
                    val lrcFile = File(file.parent, file.nameWithoutExtension + ".lrc")
                    if (lrcFile.exists()) {
                        return@withContext lrcFile.readText()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            null
        }
    }
    val PROVIDER_NAMES = listOf(
        "YouLyPlus",
        "BetterLyrics",
        "lrc.red",
        "Unison",
        "SimpMusic",
        "Paxsenix",
        "YouTube Music",
        "KuGou",
        "LrcLib"
    )

    private fun String.isValidYouTubeVideoId(): Boolean =
        length == 11 && all { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }

    private fun extractYouTubeVideoId(uriString: String): String {
        val raw = uriString.trim()
        if (!raw.contains("youtube.com", ignoreCase = true) && !raw.contains("youtu.be", ignoreCase = true)) {
            return ""
        }
        val candidate = when {
            raw.contains("v=") -> raw.substringAfter("v=").substringBefore("&").substringBefore("#")
            raw.contains("youtu.be/") -> raw.substringAfter("youtu.be/").substringBefore("?").substringBefore("#")
            else -> ""
        }.trim()
        return candidate.takeIf { it.isValidYouTubeVideoId() }.orEmpty()
    }

    fun getProviderNames(context: Context): List<String> {
        val list = mutableListOf<String>()
        if (com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.isLoggedIn(context) &&
            com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.isLyricsEnabled(context)) {
            list.add("Spotify")
        }
        val prefs = com.musicplayer.lytrix.data.preferences.LyricsPreferences.read(context)
        list.addAll(
            com.musicplayer.lytrix.data.preferences.LyricsProviderOrderMath.activeProviders(
                order = prefs.providerOrder,
                disabled = prefs.disabledProviders,
            )
        )
        return list
    }

    data class LyricsResult(
        val lyrics: String,
        val providerName: String,
        val providerIndex: Int
    )

    // Dynamic API Engine (Spotify + YouLyPlus + BetterLyrics + lrc.red + Unison + SimpMusic + Paxsenix + YT + KuGou + LrcLib)
    suspend fun fetchLyricsWithResult(context: Context, song: Song, providerIndex: Int = -1): LyricsResult? {
        return withContext(Dispatchers.IO) {
            val title = song.title.trim()
            val artist = song.artist.trim()
            val album = song.album.trim().takeIf { it.isNotBlank() }
            val durationSec = (song.duration / 1000).toInt()
            val videoId = song.originalId
                ?.takeIf { !it.startsWith("saavn:", ignoreCase = true) && it.isValidYouTubeVideoId() }
                ?: extractYouTubeVideoId(song.uriString)

            if (title.isBlank()) return@withContext null

            val providers = getProviderNames(context)

            suspend fun fetchFromIndex(index: Int): String? {
                return try {
                    val providerName = providers.getOrNull(index) ?: return null
                    val result = when (providerName) {
                        "Spotify" -> com.musicplayer.lytrix.spotify.lyrics.SpotifyLyrics.getLyrics(context, song)
                        "YouLyPlus" -> YouLyPlus.getLyrics(title = title, artist = artist, album = album, durationSeconds = durationSec).getOrNull()
                        "BetterLyrics" -> BetterLyrics.getLyrics(title = title, artist = artist, album = album, durationSeconds = durationSec).getOrNull()
                        "lrc.red" -> LrcredLyrics.getLyrics(title = title, artist = artist, durationSeconds = durationSec, album = album).getOrNull()
                        "Unison" -> Unison.getLyrics(videoId = videoId.ifBlank { null }, title = title, artist = artist, album = album, durationSeconds = durationSec).getOrNull()
                        "SimpMusic" -> if (videoId.isNotBlank()) SimpMusicLyrics.getLyrics(videoId, durationSec).getOrNull() else null
                        "Paxsenix" -> PaxsenixLyrics.getLyrics(title = title, artist = artist, durationSeconds = durationSec, album = album).getOrNull()
                        "YouTube Music" -> if (videoId.isNotBlank()) YouTubeLyrics.getLyrics(videoId).getOrNull() else null
                        "KuGou" -> KuGou.getLyrics(title = title, artist = artist, duration = durationSec).getOrNull()
                        "LrcLib" -> LrcLib.getLyrics(title = title, artist = artist, duration = if (durationSec > 0) durationSec else -1).getOrNull()
                        else -> null
                    }
                    if (!result.isNullOrBlank()) {
                        result.chunked(800).forEachIndexed { i, chunk ->
                            Log.d("LYRICS_DEBUG", "[$index-$i] $chunk")
                        }
                    }
                    result
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("LyricsFetcher", "Provider index=$index failed: ${e.message}")
                    null
                }
            }

            // যদি ViewModel থেকে স্পেসিফিক ইনডেক্স দেয় (Change বাটনে ক্লিক করলে)
            if (providerIndex in 0 until providers.size) {
                val r = fetchFromIndex(providerIndex)
                return@withContext if (!r.isNullOrBlank()) {
                    LyricsResult(r, providers[providerIndex], providerIndex)
                } else null
            } else {
                // Priority-aware parallel execution with fast fallback window
                coroutineScope {
                    val channel = Channel<Pair<Int, String?>>(providers.size)
                    val jobs = providers.indices.map { i ->
                        launch {
                            val res = withTimeoutOrNull(8_000L) { fetchFromIndex(i) }
                            channel.trySend(i to res)
                        }
                    }

                    val completed = BooleanArray(providers.size)
                    val results = arrayOfNulls<String>(providers.size)
                    var bestIdx = -1
                    var remaining = providers.size
                    val graceChannel = Channel<Unit>(1)
                    var graceLaunched = false

                    try {
                        while (remaining > 0) {
                            val shouldBreak = kotlinx.coroutines.selects.select<Boolean> {
                                channel.onReceive { (idx, res) ->
                                    completed[idx] = true
                                    results[idx] = res?.takeIf { it.isNotBlank() }
                                    remaining--
                                    bestIdx = results.indexOfFirst { it != null }
                                    if (bestIdx != -1) {
                                        val allHigherDone = (0 until bestIdx).all { completed[it] }
                                        if (allHigherDone) return@onReceive true
                                        if (!graceLaunched) {
                                            graceLaunched = true
                                            launch {
                                                kotlinx.coroutines.delay(1_500L)
                                                graceChannel.trySend(Unit)
                                            }
                                        }
                                    }
                                    false
                                }
                                if (graceLaunched) {
                                    graceChannel.onReceive { true }
                                }
                            }
                            if (shouldBreak) break
                        }
                    } finally {
                        jobs.forEach { it.cancel() }
                    }

                    if (bestIdx != -1) {
                        LyricsResult(results[bestIdx]!!, providers[bestIdx], bestIdx)
                    } else null
                }
            }
        }
    }

    suspend fun fetchLyrics(context: Context, song: Song, providerIndex: Int = -1): String? {
        return fetchLyricsWithResult(context, song, providerIndex)?.lyrics
    }
}