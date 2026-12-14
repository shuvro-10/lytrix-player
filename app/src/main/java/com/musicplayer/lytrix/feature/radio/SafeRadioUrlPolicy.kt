package com.musicplayer.lytrix.feature.radio

import java.net.InetAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.Locale
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal object SafeRadioUrlPolicy {
    fun sanitizeHttps(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return ""
        val httpUrl = rawUrl.trim().toHttpUrlOrNull() ?: return ""
        if (httpUrl.scheme != "https" || httpUrl.port != 443) return ""
        if (httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) return ""
        val host = httpUrl.host.trim().lowercase(Locale.ROOT)
        if (!isValidPublicHostName(host)) return ""
        return httpUrl.toString()
    }

    fun isValidPublicHostName(host: String): Boolean {
        val clean = host.trim().lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
        if (clean.isEmpty() ||
            clean == "localhost" ||
            clean.endsWith(".localhost") ||
            clean.endsWith(".local") ||
            clean.endsWith(".internal") ||
            clean.endsWith(".onion") ||
            clean.endsWith(".invalid") ||
            clean.endsWith(".test")
        ) {
            return false
        }
        return isPublicLiteralHost(clean)
    }

    fun isPublicLiteralHost(host: String): Boolean {
        val cleanHost = host.removePrefix("[").removeSuffix("]")
        val literalAddress = runCatching {
            if (isIpLiteral(cleanHost)) InetAddress.getByName(cleanHost) else null
        }.getOrNull()
        return if (literalAddress != null) isPublicAddress(literalAddress) else true
    }

    private fun isIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true
        val parts = host.split('.')
        return parts.size == 4 && parts.all { it.isNotEmpty() && it.all(Char::isDigit) }
    }

    fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }
        val raw = address.address
        if (raw.size == 4) {
            val b0 = raw[0].toInt() and 0xFF
            val b1 = raw[1].toInt() and 0xFF
            val b2 = raw[2].toInt() and 0xFF
            if (b0 == 0 || b0 == 10 || b0 == 127 || b0 >= 224) return false
            if (b0 == 100 && b1 in 64..127) return false
            if (b0 == 169 && b1 == 254) return false
            if (b0 == 172 && b1 in 16..31) return false
            if (b0 == 192 && b1 == 0 && (b2 == 0 || b2 == 2)) return false
            if (b0 == 192 && b1 == 168) return false
            if (b0 == 198 && (b1 in 18..19 || (b1 == 51 && b2 == 100))) return false
            if (b0 == 203 && b1 == 0 && b2 == 113) return false
        } else if (raw.size == 16) {
            val b0 = raw[0].toInt() and 0xFF
            val b1 = raw[1].toInt() and 0xFF
            if ((b0 and 0xFE) == 0xFC) return false
            if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false
            if (b0 == 0xFF) return false
            if (isIpv4MappedIpv6(raw)) {
                val mappedIpv4 = InetAddress.getByAddress(raw.copyOfRange(12, 16))
                return isPublicAddress(mappedIpv4)
            }
        }
        return true
    }

    private fun isIpv4MappedIpv6(raw: ByteArray): Boolean {
        if (raw.size != 16) return false
        for (i in 0..9) {
            if (raw[i] != 0.toByte()) return false
        }
        return raw[10] == 0xFF.toByte() && raw[11] == 0xFF.toByte()
    }
}

internal object RadioUrlPolicy {
    private val privateIpv4Ranges = listOf(
        Regex("^10\\."),
        Regex("^127\\."),
        Regex("^169\\.254\\."),
        Regex("^192\\.168\\."),
        Regex("^172\\.(1[6-9]|2[0-9]|3[01])\\.")
    )

    val publicDns: Dns = publicDns { host ->
        InetAddress.getAllByName(host).toList()
    }

    internal fun publicDns(dnsLookup: (String) -> List<InetAddress>): Dns = Dns { hostname ->
        val addresses = try {
            dnsLookup(hostname)
        } catch (e: Exception) {
            if (e is UnknownHostException) throw e
            throw UnknownHostException("Failed to resolve radio host: $hostname").apply { initCause(e) }
        }
        if (addresses.isEmpty() || addresses.any { !SafeRadioUrlPolicy.isPublicAddress(it) }) {
            throw UnknownHostException("Blocked non-public radio host: $hostname")
        }
        addresses
    }

    fun isAllowed(value: String): Boolean {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return false
        if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https")) return false
        if (!uri.userInfo.isNullOrBlank() || uri.host.isNullOrBlank()) return false
        if (uri.port != -1 && uri.port !in 1..65535) return false
        val host = uri.host.lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
        if (host.all(Char::isDigit)) return false
        if (host == "localhost" || host.endsWith(".localhost") || host == "0.0.0.0" || host == "::1") return false
        if (privateIpv4Ranges.any { it.containsMatchIn(host) }) return false
        if (host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".localhost")) return false
        return SafeRadioUrlPolicy.isPublicLiteralHost(host)
    }
}
