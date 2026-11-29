package com.ysfclc.mosaic.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSessionSelectionPolicyTest {
    @Test
    fun preferredAvailableSourceWinsEvenWhenItIsPaused() {
        assertEquals(
            "com.spotify.music",
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = listOf("com.google.android.youtube", "com.spotify.music"),
                playingPackageNames = setOf("com.google.android.youtube"),
                preferredPackageName = "com.spotify.music",
            ),
        )
    }

    @Test
    fun missingPreferredSourceFallsBackToCurrentlyPlayingSession() {
        assertEquals(
            "com.google.android.youtube",
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = listOf("com.google.android.youtube", "com.facebook.katana"),
                playingPackageNames = setOf("com.google.android.youtube"),
                preferredPackageName = "com.spotify.music",
            ),
        )
    }

    @Test
    fun automaticSelectionPrefersTheFirstPlayingSession() {
        assertEquals(
            "com.spotify.music",
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = listOf("com.google.android.youtube", "com.spotify.music"),
                playingPackageNames = setOf("com.spotify.music"),
                preferredPackageName = null,
            ),
        )
    }

    @Test
    fun whenAllSessionsArePausedAutomaticSelectionUsesFirstExposedSession() {
        assertEquals(
            "com.google.android.youtube",
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = listOf("com.google.android.youtube", "com.spotify.music"),
                playingPackageNames = emptySet(),
                preferredPackageName = null,
            ),
        )
    }

    @Test
    fun blankPreferenceIsIgnored() {
        assertEquals(
            "com.spotify.music",
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = listOf("com.google.android.youtube", "com.spotify.music"),
                playingPackageNames = setOf("com.spotify.music"),
                preferredPackageName = "  ",
            ),
        )
    }

    @Test
    fun emptySessionListReturnsNull() {
        assertNull(
            ExternalSessionSelectionPolicy.selectPackageName(
                sessionPackageNames = emptyList(),
                playingPackageNames = emptySet(),
                preferredPackageName = "com.spotify.music",
            ),
        )
    }
    @Test
    fun pausedUnpinnedExternalSessionDoesNotMaskPausedNativeItem() {
        assertFalse(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = "com.spotify.music",
                preferredPackageName = null,
                externalIsPlaying = false,
                hasNativeItem = true,
                nativeIsPlaying = false,
            ),
        )
    }

    @Test
    fun pausedPinnedExternalSessionRemainsInFocusWhenNativeIsPaused() {
        assertTrue(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = "com.spotify.music",
                preferredPackageName = "com.spotify.music",
                externalIsPlaying = false,
                hasNativeItem = true,
                nativeIsPlaying = false,
            ),
        )
    }

    @Test
    fun playingExternalSessionTakesFocusWhenNativeIsPaused() {
        assertTrue(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = "com.spotify.music",
                preferredPackageName = null,
                externalIsPlaying = true,
                hasNativeItem = true,
                nativeIsPlaying = false,
            ),
        )
    }

    @Test
    fun playingNativeItemKeepsFocusEvenWhenExternalAppIsPinned() {
        assertFalse(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = "com.spotify.music",
                preferredPackageName = "com.spotify.music",
                externalIsPlaying = true,
                hasNativeItem = true,
                nativeIsPlaying = true,
            ),
        )
    }

    @Test
    fun externalSessionIsShownWhenThereIsNoNativeItem() {
        assertTrue(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = "com.spotify.music",
                preferredPackageName = null,
                externalIsPlaying = false,
                hasNativeItem = false,
                nativeIsPlaying = false,
            ),
        )
    }

    @Test
    fun missingFocusedSessionNeverTakesPlayerFocus() {
        assertFalse(
            ExternalSessionSelectionPolicy.shouldPreferExternalSession(
                focusedPackageName = null,
                preferredPackageName = "com.spotify.music",
                externalIsPlaying = true,
                hasNativeItem = false,
                nativeIsPlaying = false,
            ),
        )
    }

}
