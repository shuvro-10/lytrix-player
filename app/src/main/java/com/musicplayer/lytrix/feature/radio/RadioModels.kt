package com.musicplayer.lytrix.feature.radio

import com.musicplayer.lytrix.model.Song
import java.net.URI
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

internal const val LIVE_RADIO_SOURCE = "Live Radio"
internal const val LIVE_RADIO_FILE_PATH = "ONLINE_RADIO"
internal const val LIVE_RADIO_MEDIA_TYPE = "RADIO"

data class RadioStation(
    val uuid: String,
    val name: String,
    val streamUrl: String,
    val resolvedStreamUrl: String,
    val faviconUrl: String,
    val homepageUrl: String,
    val country: String,
    val countryCode: String,
    val language: String,
    val tags: List<String>,
    val codec: String,
    val bitrateKbps: Int,
    val votes: Int,
    val clickCount: Int,
    val lastCheckOk: Boolean,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = 0L
) {
    val isCustom: Boolean get() = uuid.startsWith("custom:")

    val preferredStreamUrl: String
        get() = resolvedStreamUrl.takeIf(RadioUrlPolicy::isAllowed)
            ?: streamUrl.takeIf(RadioUrlPolicy::isAllowed)
            .orEmpty()

    val alternateStreamUrl: String
        get() = streamUrl.takeIf {
            it != preferredStreamUrl && RadioUrlPolicy.isAllowed(it) &&
                (!isRadioPlaylistUrl(it) || isResolvableRadioPlaylistUrl(it))
        }.orEmpty()

    val safeFaviconUrl: String
        get() = faviconUrl.takeIf(RadioUrlPolicy::isAllowed).orEmpty()

    val qualityLabel: String
        get() = listOfNotNull(
            codec.trim().takeIf { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) },
            bitrateKbps.takeIf { it > 0 }?.let { "$it kbps" }
        ).joinToString(" · ")

    /**
     * Converts a [RadioStation] into a [Song] for PlaybackService with a collision-proof
     * negative ID so live radio items never collide with local MediaStore track IDs.
     */
    fun toLytrixSong(stream: String = preferredStreamUrl, artwork: String = safeFaviconUrl): Song {
        val id = radioStationSongId(uuid)
        val effectiveArt = artwork.ifBlank { safeFaviconUrl }.ifBlank { null }
        return Song(
            id = id,
            title = name,
            artist = country.ifBlank { language }.ifBlank { LIVE_RADIO_SOURCE },
            album = qualityLabel.ifBlank { LIVE_RADIO_SOURCE },
            duration = 0L,
            uriString = stream,
            filePath = LIVE_RADIO_FILE_PATH,
            albumArtUriString = effectiveArt,
            isVideo = false,
            hasLyrics = false,
            originalId = uuid,
            channelId = countryCode.ifBlank { null },
            mediaType = LIVE_RADIO_MEDIA_TYPE
        )
    }
}

/**
 * Produces a deterministic strictly-negative Song ID (`<= -1_000_000_001L`) from a station UUID,
 * eliminating ID collisions with positive MediaStore audio IDs and `-1..-999M` local video IDs.
 */
internal fun radioStationSongId(uuid: String): Long {
    val bytes = MessageDigest.getInstance("SHA-256").digest("live-radio:$uuid".toByteArray(Charsets.UTF_8))
    var acc = 0L
    for (i in 0 until 6) {
        acc = (acc shl 8) or (bytes[i].toLong() and 0xFFL)
    }
    return -((acc and 0x0000_FFFF_FFFF_FFFFL) + 1_000_000_001L)
}

data class RadioDirectoryEntry(
    val name: String,
    val code: String = "",
    val stationCount: Int
)

internal data class RadioFilter(
    val category: RadioCategory = RadioCategory.Popular,
    val countryCode: String? = null,
    val language: String? = null,
    val offset: Int = 0,
    val limit: Int = 32
)

internal data class RadioLocalePreference(
    val key: String,
    val primaryLanguage: String,
    val preferredCountries: List<String>
) {
    val primaryCountry: String get() = preferredCountries.first()
}

internal object RadioLocalePreferences {
    fun defaultForDevice(locale: Locale = Locale.getDefault()): RadioLocalePreference {
        val country = locale.country.uppercase(Locale.ROOT).takeIf { it.length == 2 }
        val lang = locale.language.lowercase(Locale.ROOT)
        return when {
            country == "BD" || lang == "bn" -> RadioLocalePreference("bn", "Bengali", listOf("BD", "IN"))
            country == "IN" || lang == "hi" -> RadioLocalePreference("hi", "Hindi", listOf("IN", "BD"))
            country != null -> {
                val displayLang = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { "English" }
                RadioLocalePreference(lang.ifBlank { "en" }, displayLang, listOf(country, "US", "GB"))
            }
            else -> RadioLocalePreference("en", "English", listOf("BD", "US", "GB"))
        }
    }
}

internal data class LiveRadioRetryPlan(val delayMs: Long, val streamUrl: String)

internal val LIVE_RADIO_RETRY_DELAYS_MS = longArrayOf(1_200L, 2_500L, 4_500L)
internal const val LIVE_RADIO_MAX_SIBLING_STREAMS = 3

internal fun liveRadioRetryPlan(
    station: RadioStation,
    failedStreamUrl: String,
    attempt: Int
): LiveRadioRetryPlan? {
    val delayMs = LIVE_RADIO_RETRY_DELAYS_MS.getOrNull(attempt - 1) ?: return null
    val streamUrl = when {
        attempt == 1 && station.alternateStreamUrl.isNotBlank() &&
            failedStreamUrl != station.alternateStreamUrl -> station.alternateStreamUrl
        else -> station.preferredStreamUrl
    }
    return streamUrl.takeIf(String::isNotBlank)?.let { LiveRadioRetryPlan(delayMs, it) }
}

internal fun liveRadioSiblingStreamUrls(station: RadioStation, candidates: List<RadioStation>): List<String> {
    val name = normalizeRadioName(station.name)
    val homepageHost = radioHomepageHost(station.homepageUrl)
    val ownStreams = setOf(station.preferredStreamUrl, station.alternateStreamUrl, station.streamUrl)
    return candidates.asSequence()
        .filter { it.uuid != station.uuid && normalizeRadioName(it.name) == name }
        .filter { candidate ->
            val sameCountry = station.countryCode.isNotBlank() && candidate.countryCode == station.countryCode
            val sameHomepage = homepageHost.isNotBlank() && radioHomepageHost(candidate.homepageUrl) == homepageHost
            sameCountry || sameHomepage
        }
        .filter { it.preferredStreamUrl.isNotBlank() && it.preferredStreamUrl !in ownStreams }
        .sortedWith(
            compareByDescending<RadioStation> { it.lastCheckOk }
                .thenBy { isAdInsertingRadioStream(it.preferredStreamUrl) }
                .thenByDescending(::radioStationScore)
        )
        .map { it.preferredStreamUrl }
        .distinct()
        .take(LIVE_RADIO_MAX_SIBLING_STREAMS)
        .toList()
}

internal fun liveRadioRecoveryStreamUrls(
    station: RadioStation,
    fresh: RadioStation?,
    namedCandidates: List<RadioStation>
): List<String> {
    val ownStreams = setOf(station.preferredStreamUrl, station.alternateStreamUrl, station.streamUrl)
    val refreshed = fresh?.takeIf { it.uuid == station.uuid }
        ?.let { listOf(it.preferredStreamUrl, it.alternateStreamUrl) }
        .orEmpty()
        .filter { it.isNotBlank() && it !in ownStreams }
    return (refreshed + liveRadioSiblingStreamUrls(station, namedCandidates))
        .distinct()
        .take(LIVE_RADIO_MAX_SIBLING_STREAMS + 2)
}

private val adInsertingRadioStreamDomains = setOf("zeno.fm", "surfernetwork.com", "streamtheworld.com", "adswizz.com")

internal fun isAdInsertingRadioStream(value: String): Boolean {
    val host = runCatching { URI(value.trim()).host }.getOrNull().orEmpty().lowercase(Locale.ROOT)
    return adInsertingRadioStreamDomains.any { host == it || host.endsWith(".$it") }
}

private fun radioHomepageHost(value: String): String =
    runCatching { URI(value.trim()).host }.getOrNull().orEmpty().lowercase(Locale.ROOT).removePrefix("www.")

private val radioNameSeparatorPattern = Regex("[^\\p{L}\\p{N}]+")
private val radioCombiningMarkPattern = Regex("\\p{Mn}+")
private val radioApostrophePattern = Regex("['’ʼ`´]")
private val genericRadioSearchTokens = setOf("fm", "am", "radio", "the")

internal fun normalizeRadioName(value: String): String =
    Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(radioCombiningMarkPattern, "")
        .replace(radioApostrophePattern, "")
        .replace(radioNameSeparatorPattern, " ")
        .trim()

internal fun radioSearchTokens(value: String): List<String> =
    normalizeRadioName(value)
        .split(' ')
        .map(String::trim)
        .filter { it.length >= 2 }
        .distinct()
        .take(8)

internal fun radioSearchRequestTokens(value: String): List<String> =
    radioSearchTokens(value)
        .filterNot(genericRadioSearchTokens::contains)
        .sortedByDescending(String::length)

internal fun radioStationMatchesSearch(station: RadioStation, query: String): Boolean {
    val allTokens = radioSearchTokens(query)
    val tokens = allTokens.filterNot(genericRadioSearchTokens::contains).ifEmpty { allTokens }
    if (tokens.isEmpty()) return false
    val searchable = normalizeRadioName(
        listOf(
            station.name,
            station.country,
            station.countryCode,
            station.language,
            station.tags.joinToString(" ")
        ).joinToString(" ")
    )
    return tokens.all { token -> searchable.contains(token) }
}

internal fun radioStationScore(station: RadioStation): Long {
    val codecScore = when (station.codec.uppercase(Locale.ROOT)) {
        "AAC", "AAC+", "MP3", "OGG", "OPUS", "FLAC" -> 4_000L
        else -> 0L
    }
    val bitrateScore = when (station.bitrateKbps) {
        in 48..320 -> 3_000L
        in 24..512 -> 1_000L
        else -> 0L
    }
    val httpsScore = if (station.preferredStreamUrl.startsWith("https://", true)) 2_000L else 0L
    return station.votes.toLong().coerceAtMost(200_000L) * 12L +
        station.clickCount.toLong().coerceAtMost(1_000_000L) + codecScore + bitrateScore + httpsScore
}

internal fun filterAndRankRadioStations(stations: List<RadioStation>): List<RadioStation> =
    distinctRadioStations(
        stations.asSequence()
            .filter { it.lastCheckOk }
            .filter { it.uuid.isNotBlank() && it.name.trim().length in 2..160 }
            .filter { it.preferredStreamUrl.isNotBlank() }
            .sortedByDescending(::radioStationScore)
            .toList()
    )

internal fun filterAndRankRadioSearchResults(
    stations: List<RadioStation>,
    query: String,
    requireLocalMatch: Boolean = true
): List<RadioStation> {
    val normalizedQuery = normalizeRadioName(query)
    val tokens = radioSearchTokens(query)
    return distinctRadioStations(
        stations.asSequence()
            .filter { it.uuid.isNotBlank() && it.name.isNotBlank() }
            .filter { it.preferredStreamUrl.isNotBlank() }
            .filter { !requireLocalMatch || radioStationMatchesSearch(it, query) }
            .map { it to radioSearchScore(it, normalizedQuery, tokens) }
            .sortedByDescending { it.second }
            .map { it.first }
            .toList()
    )
}

private fun radioSearchScore(station: RadioStation, normalizedQuery: String, tokens: List<String>): Long {
    val name = normalizeRadioName(station.name)
    val health = if (station.lastCheckOk) 1_000_000L else 0L
    val relevance = when {
        name == normalizedQuery -> 30_000_000L
        name.startsWith(normalizedQuery) -> 20_000_000L
        tokens.all(name::contains) -> 10_000_000L
        else -> 0L
    }
    return health + relevance + radioStationScore(station)
}

private fun distinctRadioStations(ranked: List<RadioStation>): List<RadioStation> {
    val seenUuids = hashSetOf<String>()
    val seenStreams = hashSetOf<String>()
    val seenNames = hashSetOf<String>()
    return ranked.filter { station ->
        val streamUri = runCatching { URI(station.preferredStreamUrl) }.getOrNull()
        val stream = streamUri?.let {
            "${it.host.orEmpty().lowercase(Locale.ROOT)}:${it.port}${it.path.orEmpty().trimEnd('/', ';')}?${it.query.orEmpty()}"
        } ?: station.preferredStreamUrl
        val normName = normalizeRadioName(station.name)
        val nameKey = if (normName.isNotBlank()) "$normName|${station.countryCode.trim().lowercase(Locale.ROOT)}" else ""
        val uniqueUuid = seenUuids.add(station.uuid.lowercase(Locale.ROOT))
        val uniqueStream = seenStreams.add(stream)
        val uniqueName = nameKey.isEmpty() || seenNames.add(nameKey)
        uniqueUuid && uniqueStream && uniqueName
    }
}

private val radioPlaylistExtensions = listOf(".pls", ".m3u", ".asx", ".xspf", ".ram", ".wax")

internal fun isRadioPlaylistUrl(value: String): Boolean {
    val path = runCatching { URI(value.trim()).path }.getOrNull().orEmpty().lowercase(Locale.ROOT)
    return radioPlaylistExtensions.any(path::endsWith)
}

data class LiveRadioStreamMetadata(
    val title: String = "",
    val advertisement: Boolean = false
)

private val liveRadioAdvertisementMarker = Regex(
    """(?:^|[;\s])(?:adw_ad\s*=\s*'true'|insertionType\s*=\s*'(?:preroll|midroll|postroll)')""",
    RegexOption.IGNORE_CASE
)
private const val LIVE_RADIO_RECORD_MIN_FIELDS = 5
private val liveRadioTitleSeparator = Regex("""\s+(?:-|–|—|\|{1,2})\s+""")
private val liveRadioDiscardableSegment = Regex(
    """(?i)^(?:https?://\S+|www\.\S+|[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|[0-9a-f]{16,})$"""
)

internal fun liveRadioStreamMetadata(title: String?, rawMetadata: String): LiveRadioStreamMetadata {
    val advertisement = liveRadioAdvertisementMarker.containsMatchIn(rawMetadata)
    return LiveRadioStreamMetadata(
        title = if (advertisement) "" else sanitizeLiveRadioTitle(title.orEmpty()),
        advertisement = advertisement
    )
}

internal fun sanitizeLiveRadioTitle(value: String): String {
    val record = value.trim().split('~')
    if (record.size >= LIVE_RADIO_RECORD_MIN_FIELDS) {
        return record.take(2).map(String::trim).filter(String::isNotEmpty).joinToString(" - ").take(240)
    }
    val segments = value.trim().split(liveRadioTitleSeparator)
    val kept = segments.map(String::trim).filterNot { it.isEmpty() || liveRadioDiscardableSegment.matches(it) }
    val title = if (kept.size == segments.size) value.trim() else kept.joinToString(" - ")
    return title.take(240)
}

internal fun liveRadioNowPlaying(
    metadata: LiveRadioStreamMetadata,
    stationName: String,
    advertisementLabel: String = "Advertisement"
): String = when {
    metadata.advertisement -> advertisementLabel
    normalizeRadioName(metadata.title) == normalizeRadioName(stationName) -> ""
    else -> metadata.title
}
