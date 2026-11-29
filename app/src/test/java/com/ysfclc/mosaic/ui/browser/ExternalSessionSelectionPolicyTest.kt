package com.ysfclc.mosaic.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
                playingPackageNames = setOf("com.spotify.music", "com.google.android.youtube"),
                preferredPackageName = null,
            ),
        )
    }

    @Test
    fun whenAllSessionsArePausedAutomaticSelectionUsesStableProviderOrder() {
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
}
