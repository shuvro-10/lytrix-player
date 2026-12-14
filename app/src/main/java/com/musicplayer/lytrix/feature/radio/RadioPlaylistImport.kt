package com.musicplayer.lytrix.feature.radio

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal data class RadioPlaylistEntry(val name: String, val streamUrl: String, val imageUrl: String)

data class RadioImportResult(val added: Int, val skipped: Int)

internal fun parseRadioPlaylist(text: String): List<RadioPlaylistEntry> {
    val lines = text.removePrefix("\uFEFF").lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    if (lines.any { it.startsWith("#EXT-X-", ignoreCase = true) }) return emptyList()
    val entries = mutableListOf<RadioPlaylistEntry>()
    var pendingName = ""
    var pendingImage = ""
    val plsTitles = mutableMapOf<String, String>()
    val plsFiles = mutableMapOf<String, String>()

    // Support both M3U and PLS formats
    val isPls = lines.any { it.equals("[playlist]", ignoreCase = true) }
    if (isPls) {
        for (line in lines) {
            val match = plsKeyValue.matchEntire(line) ?: continue
            val key = match.groupValues[1].lowercase()
            val idx = match.groupValues[2]
            val value = match.groupValues[3].trim()
            when (key) {
                "file" -> plsFiles[idx] = value
                "title" -> plsTitles[idx] = value
            }
        }
        for ((idx, rawUrl) in plsFiles) {
            val stream = canonicalRadioUrl(rawUrl) ?: continue
            entries += RadioPlaylistEntry(radioEntryName(plsTitles[idx].orEmpty(), stream), stream, "")
        }
        return entries
    }

    for (line in lines) {
        if (line.startsWith("#EXTINF", ignoreCase = true)) {
            pendingName = line.substringAfter(',', "").trim()
            pendingImage = TvgLogoAttribute.find(line.substringBefore(','))?.groupValues?.get(1)?.trim().orEmpty()
            continue
        }
        if (line.startsWith("#")) continue
        val stream = canonicalRadioUrl(line)
        if (stream != null) {
            val image = pendingImage.takeIf(String::isNotBlank)?.let(::canonicalRadioUrl).orEmpty()
            entries += RadioPlaylistEntry(radioEntryName(pendingName, stream), stream, image)
        }
        pendingName = ""
        pendingImage = ""
    }
    return entries
}

private val plsKeyValue = Regex("""^(File|Title)(\d+)\s*=\s*(.+)$""", RegexOption.IGNORE_CASE)
private val TvgLogoAttribute = Regex("""tvg-logo\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)

private fun radioEntryName(name: String, stream: String): String {
    val clean = name.filterNot(Char::isISOControl).trim().take(160)
    return clean.ifBlank { stream.toHttpUrlOrNull()?.host.orEmpty().ifBlank { stream.take(160) } }
}
