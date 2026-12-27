package com.musicplayer.lytrix.service

import androidx.media3.common.PlaybackException

/**
 * Pure retry/recovery policy for transient playback failures (network drops, timeouts, HTTP 408/429/5xx).
 */
enum class RecoveryAction {
    RETRY_WITH_BACKOFF,
    WAIT_FOR_NETWORK,
    GIVE_UP,
}

data class RecoveryDecision(
    val action: RecoveryAction,
    val delayMs: Long = 0L,
    val attempt: Int = 0,
)

object PlaybackRecoveryPolicy {
    const val MAX_TRANSIENT_RETRIES = 3
    private val BACKOFF_DELAYS_MS = longArrayOf(1_200L, 2_800L, 6_000L)

    fun isTransientErrorCode(
        errorCode: Int,
        httpResponseCode: Int? = null,
    ): Boolean {
        if (httpResponseCode != null) {
            return httpResponseCode == 408 || httpResponseCode == 429 || httpResponseCode in 500..599
        }
        return when (errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_TIMEOUT,
            -> true
            else -> false
        }
    }

    fun decide(
        errorCode: Int,
        httpResponseCode: Int?,
        isOnline: Boolean,
        previousAttempts: Int,
        isStreamableRemoteTrack: Boolean,
    ): RecoveryDecision {
        if (!isStreamableRemoteTrack) {
            return RecoveryDecision(RecoveryAction.GIVE_UP)
        }
        if (!isTransientErrorCode(errorCode, httpResponseCode)) {
            return RecoveryDecision(RecoveryAction.GIVE_UP)
        }
        if (!isOnline) {
            return RecoveryDecision(RecoveryAction.WAIT_FOR_NETWORK)
        }
        val nextAttempt = previousAttempts + 1
        if (nextAttempt > MAX_TRANSIENT_RETRIES) {
            return RecoveryDecision(RecoveryAction.GIVE_UP, attempt = previousAttempts)
        }
        val delay = BACKOFF_DELAYS_MS.getOrElse(nextAttempt - 1) { BACKOFF_DELAYS_MS.last() }
        return RecoveryDecision(
            action = RecoveryAction.RETRY_WITH_BACKOFF,
            delayMs = delay,
            attempt = nextAttempt,
        )
    }
}
