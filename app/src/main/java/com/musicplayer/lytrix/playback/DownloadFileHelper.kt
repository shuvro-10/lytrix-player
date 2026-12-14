package com.musicplayer.lytrix.playback

import android.content.Context
import android.os.Environment
import java.io.File
import java.security.MessageDigest

/**
 * Central helper for download audio, cover, and exported filenames.
 *
 * Appends a sanitized songId suffix so non-ASCII titles (e.g. Bengali/Hindi/Arabic)
 * never collapse to identical "_____.mp3" files, while keeping legacy fallback lookup
 * for tracks downloaded prior to ID-suffixed storage.
 */
object DownloadFileHelper {
    private val UNSAFE_ASCII_REGEX = Regex("[^a-zA-Z0-9 ]")
    private val UNSAFE_ID_REGEX = Regex("[^a-zA-Z0-9_-]")
    private val PUBLIC_FORBIDDEN_REGEX = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    fun legacySafeName(title: String): String =
        title.replace(UNSAFE_ASCII_REGEX, "_").take(50).trim()

    fun sanitizeIdTag(songId: String): String {
        val raw = songId.trim()
        if (raw.isEmpty()) return ""
        val clean = raw.replace(UNSAFE_ID_REGEX, "_")
        return if (clean == raw && raw.length <= 32) {
            raw
        } else {
            val prefix = clean.take(18).trimEnd('_').ifBlank { "id" }
            "${prefix}_${shortSha256(raw)}"
        }
    }

    fun canonicalBaseName(songId: String?, title: String): String {
        val cleanTitle = title.replace(UNSAFE_ASCII_REGEX, "_").take(36).trim().ifBlank { "track" }
        val idTag = sanitizeIdTag(songId.orEmpty())
        return if (idTag.isNotEmpty()) "${cleanTitle}_$idTag" else legacySafeName(title).ifBlank { "track" }
    }

    fun musicDir(context: Context): File? =
        context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)

    fun canonicalAudioFile(context: Context, songId: String?, title: String): File? =
        musicDir(context)?.let { File(it, "${canonicalBaseName(songId, title)}.mp3") }

    fun canonicalCoverFile(context: Context, songId: String?, title: String): File? =
        musicDir(context)?.let { File(it, "${canonicalBaseName(songId, title)}_cover.jpg") }

    fun legacyAudioFile(context: Context, title: String): File? =
        musicDir(context)?.let { File(it, "${legacySafeName(title)}.mp3") }

    fun legacyCoverFile(context: Context, title: String): File? =
        musicDir(context)?.let { File(it, "${legacySafeName(title)}_cover.jpg") }

    fun resolveAudioFile(context: Context, songId: String?, title: String): File? {
        val id = songId?.trim().orEmpty()
        if (id.isNotEmpty()) {
            val canonical = canonicalAudioFile(context, id, title)
            if (canonical != null && canonical.exists() && canonical.length() > 0L) {
                return canonical
            }
        }
        val legacy = legacyAudioFile(context, title) ?: return null
        if (!legacy.exists() || legacy.length() <= 0L) return null
        return if (isLegacyMatchAllowed(context, id, title)) legacy else null
    }

    fun resolveCoverFile(context: Context, songId: String?, title: String): File? {
        val id = songId?.trim().orEmpty()
        if (id.isNotEmpty()) {
            val canonical = canonicalCoverFile(context, id, title)
            if (canonical != null && canonical.exists() && canonical.length() > 0L) {
                return canonical
            }
        }
        val legacy = legacyCoverFile(context, title) ?: return null
        if (!legacy.exists() || legacy.length() <= 0L) return null
        return if (isLegacyMatchAllowed(context, id, title)) legacy else null
    }

    fun isSongDownloaded(context: Context, songId: String?, title: String): Boolean =
        resolveAudioFile(context, songId, title) != null

    fun deleteSongFiles(context: Context, songId: String?, title: String): Boolean {
        var deleted = false
        val id = songId?.trim().orEmpty()
        if (id.isNotEmpty()) {
            canonicalAudioFile(context, id, title)?.let { if (it.exists() && it.delete()) deleted = true }
            canonicalCoverFile(context, id, title)?.let { if (it.exists() && it.delete()) deleted = true }
        }
        if (id.isEmpty() || isLegacyMatchAllowed(context, id, title)) {
            legacyAudioFile(context, title)?.let { if (it.exists() && it.delete()) deleted = true }
            legacyCoverFile(context, title)?.let { if (it.exists() && it.delete()) deleted = true }
        }
        return deleted
    }

    fun publicExportBaseName(songId: String?, title: String): String {
        val unicodeTitle = title.replace(PUBLIC_FORBIDDEN_REGEX, "_").trim().take(60).trimEnd('.')
        return if (unicodeTitle.isNotBlank()) {
            unicodeTitle
        } else {
            val idTag = sanitizeIdTag(songId.orEmpty()).ifBlank { "song" }
            "Lytrix_$idTag"
        }
    }

    private fun isLegacyMatchAllowed(context: Context, songId: String, title: String): Boolean {
        if (songId.isEmpty()) return true
        val legacy = legacySafeName(title)
        val hasAsciiAlnum = legacy.any { it.isLetterOrDigit() }
        val meta = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
        if (meta.contains("song_$songId")) return true
        if (!hasAsciiAlnum) return false
        val allMeta = meta.all
        if (allMeta.isEmpty()) return true
        return allMeta.none { (k, v) ->
            if (!k.startsWith("song_") || v !is String) return@none false
            val otherId = k.removePrefix("song_")
            otherId != songId && legacySafeName(extractTitleFromMeta(v)) == legacy
        }
    }

    private fun extractTitleFromMeta(rawJson: String): String {
        return try {
            val obj = org.json.JSONObject(rawJson)
            obj.optString("name", obj.optString("title", ""))
        } catch (_: Exception) {
            ""
        }
    }

    private fun shortSha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(8) {
            for (i in 0 until 4) {
                append(((digest[i].toInt() and 0xFF) or 0x100).toString(16).substring(1))
            }
        }
    }
}
