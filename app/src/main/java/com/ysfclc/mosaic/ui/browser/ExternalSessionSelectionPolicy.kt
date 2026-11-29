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
}
