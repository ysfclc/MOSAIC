package com.ysfclc.mosaic.ui.browser

/**
 * Chooses which source-owned Android media session MOSAIC keeps in its Player focus.
 * This policy only selects a control surface; it never sends transport commands.
 */
internal object ExternalSessionSelectionPolicy {
    fun selectPackageName(
        sessionPackageNames: List<String>,
        playingPackageNames: Set<String>,
        preferredPackageName: String?,
    ): String? {
        val preferred = preferredPackageName?.takeIf { it.isNotBlank() }
        if (preferred != null && preferred in sessionPackageNames) return preferred
        return sessionPackageNames.firstOrNull { it in playingPackageNames }
            ?: sessionPackageNames.firstOrNull()
    }

    /**
     * Keeps a paused, unpinned external session from hiding the user's paused native item.
     * An explicit pin may keep a paused external session in focus; a playing external
     * session may take focus when MOSAIC's native player is not playing.
     */
    fun shouldPreferExternalSession(
        focusedPackageName: String?,
        preferredPackageName: String?,
        externalIsPlaying: Boolean,
        hasNativeItem: Boolean,
        nativeIsPlaying: Boolean,
    ): Boolean {
        if (focusedPackageName.isNullOrBlank()) return false
        if (!hasNativeItem) return true
        return !nativeIsPlaying && (externalIsPlaying || preferredPackageName == focusedPackageName)
    }
}
