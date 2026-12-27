package com.musicplayer.lytrix.service

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackRecoveryPolicyTest {

    @Test
    fun retriesTransientNetworkErrorsWithExponentialBackoff() {
        val d1 = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            httpResponseCode = null,
            isOnline = true,
            previousAttempts = 0,
            isStreamableRemoteTrack = true,
        )
        assertEquals(RecoveryAction.RETRY_WITH_BACKOFF, d1.action)
        assertEquals(1_200L, d1.delayMs)
        assertEquals(1, d1.attempt)

        val d2 = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            httpResponseCode = null,
            isOnline = true,
            previousAttempts = 1,
            isStreamableRemoteTrack = true,
        )
        assertEquals(2_800L, d2.delayMs)
        assertEquals(2, d2.attempt)

        val d3 = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            httpResponseCode = 503,
            isOnline = true,
            previousAttempts = 2,
            isStreamableRemoteTrack = true,
        )
        assertEquals(6_000L, d3.delayMs)
        assertEquals(3, d3.attempt)

        val d4 = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            httpResponseCode = 503,
            isOnline = true,
            previousAttempts = 3,
            isStreamableRemoteTrack = true,
        )
        assertEquals(RecoveryAction.GIVE_UP, d4.action)
    }

    @Test
    fun waitsForNetworkWhenOfflineOnTransientError() {
        val decision = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            httpResponseCode = null,
            isOnline = false,
            previousAttempts = 0,
            isStreamableRemoteTrack = true,
        )
        assertEquals(RecoveryAction.WAIT_FOR_NETWORK, decision.action)
    }

    @Test
    fun givesUpOnPermanentOrLocalErrors() {
        val badFormat = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            httpResponseCode = null,
            isOnline = true,
            previousAttempts = 0,
            isStreamableRemoteTrack = true,
        )
        assertEquals(RecoveryAction.GIVE_UP, badFormat.action)

        val http404 = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            httpResponseCode = 404,
            isOnline = true,
            previousAttempts = 0,
            isStreamableRemoteTrack = true,
        )
        assertEquals(RecoveryAction.GIVE_UP, http404.action)

        val localTrack = PlaybackRecoveryPolicy.decide(
            errorCode = PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            httpResponseCode = null,
            isOnline = true,
            previousAttempts = 0,
            isStreamableRemoteTrack = false,
        )
        assertEquals(RecoveryAction.GIVE_UP, localTrack.action)
    }

    @Test
    fun treats408And429And5xxAsTransient() {
        assertEquals(true, PlaybackRecoveryPolicy.isTransientErrorCode(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 408))
        assertEquals(true, PlaybackRecoveryPolicy.isTransientErrorCode(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 429))
        assertEquals(true, PlaybackRecoveryPolicy.isTransientErrorCode(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 502))
        assertEquals(false, PlaybackRecoveryPolicy.isTransientErrorCode(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 400))
        assertEquals(false, PlaybackRecoveryPolicy.isTransientErrorCode(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 403))
    }
}
