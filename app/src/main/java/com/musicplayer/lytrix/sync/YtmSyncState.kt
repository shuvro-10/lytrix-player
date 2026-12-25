package com.musicplayer.lytrix.sync

import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException

/**
 * Tracks YouTube Music sync failures, session expiry notices, and retry callbacks.
 * Modeled on Meld's YouTubeSyncState and YouTubeSessionState.
 */
object YtmSyncState {
    class Failure internal constructor(
        val operation: String,
        val retry: suspend () -> Unit,
    )

    private val _failures = MutableStateFlow<Map<String, Failure>>(emptyMap())
    val failures: StateFlow<Map<String, Failure>> = _failures.asStateFlow()

    private val _showExpiredSessionNotice = MutableStateFlow(false)
    val showExpiredSessionNotice: StateFlow<Boolean> = _showExpiredSessionNotice.asStateFlow()

    private val _lastSyncedAtMs = MutableStateFlow(0L)
    val lastSyncedAtMs: StateFlow<Long> = _lastSyncedAtMs.asStateFlow()

    fun failed(
        operation: String,
        retry: suspend () -> Unit,
    ) {
        _failures.update { current ->
            if (operation in current) current else current + (operation to Failure(operation, retry))
        }
    }

    fun succeeded(operation: String) {
        _failures.update { it - operation }
    }

    fun recordSyncedAt(timestampMs: Long) {
        _lastSyncedAtMs.value = timestampMs
    }

    fun notifySessionExpired() {
        _failures.value = emptyMap()
        _showExpiredSessionNotice.value = true
    }

    fun dismissExpiredSessionNotice() {
        _showExpiredSessionNotice.value = false
    }

    fun clear() {
        _failures.value = emptyMap()
        _lastSyncedAtMs.value = 0L
    }

    fun isSessionExpiredError(error: Throwable, hasLoginCookie: Boolean): Boolean {
        if (!hasLoginCookie) return false
        var current: Throwable? = error
        while (current != null) {
            if (current is ClientRequestException && current.response.status == HttpStatusCode.Unauthorized) {
                return true
            }
            current = current.cause
        }
        return false
    }

    fun isPermanentClientError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is ClientRequestException) {
                val status = current.response.status
                if (status == HttpStatusCode.BadRequest || status == HttpStatusCode.NotFound) {
                    return true
                }
            }
            current = current.cause
        }
        return false
    }

    fun isTransportError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is IOException || current is HttpRequestTimeoutException) return true
            if (current.message?.contains("Request timeout has expired", ignoreCase = true) == true) return true
            current = current.cause
        }
        return false
    }
}
