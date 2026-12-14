package com.musicplayer.lytrix.feature.radio

import java.util.UUID
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class CustomRadioError(val message: String) {
    Name("Enter a valid station name (1–160 characters)."),
    StreamUrl("Enter a valid http:// or https:// stream URL."),
    ImageUrl("Artwork URL must be a valid public http:// or https:// link."),
    Duplicate("A custom station with this stream URL already exists."),
    Storage("Could not save custom station to device storage."),
    Limit("Limit reached."),
    Playlist("Could not parse .m3u or .pls playlist entries from the selected file.")
}

class CustomRadioException(val reason: CustomRadioError) : IllegalArgumentException(reason.name)

internal fun customRadioStation(
    name: String,
    url: String,
    image: String,
    existing: RadioStation? = null
): RadioStation {
    val cleanName = name.trim()
    if (cleanName.length !in 1..160 || cleanName.any(Char::isISOControl)) {
        throw CustomRadioException(CustomRadioError.Name)
    }
    val stream = canonicalRadioUrl(url) ?: throw CustomRadioException(CustomRadioError.StreamUrl)
    val artwork = if (image.isBlank()) "" else canonicalRadioUrl(image)
        ?: throw CustomRadioException(CustomRadioError.ImageUrl)
    require(existing == null || existing.isCustom)
    return RadioStation(
        uuid = existing?.uuid ?: "custom:${UUID.randomUUID()}",
        name = cleanName,
        streamUrl = stream,
        resolvedStreamUrl = "",
        faviconUrl = artwork,
        homepageUrl = "",
        country = "",
        countryCode = "",
        language = "",
        tags = listOf("Custom"),
        codec = "",
        bitrateKbps = 0,
        votes = 0,
        clickCount = 0,
        lastCheckOk = true,
        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
        addedAt = existing?.addedAt ?: System.currentTimeMillis()
    )
}

internal fun canonicalRadioUrl(value: String): String? {
    val clean = value.trim()
    if (clean.length > 4096 || clean.any(Char::isISOControl) || !RadioUrlPolicy.isAllowed(clean)) return null
    return clean.toHttpUrlOrNull()?.newBuilder()?.fragment(null)?.build()?.toString()
}
