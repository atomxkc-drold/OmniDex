package com.omnidex.app.data

import com.omnidex.app.ui.theme.AccentPalette
import kotlinx.serialization.Serializable

/**
 * Every knob from the Settings screen. Values persist as plain (non-secret)
 * preferences; nothing here touches the vault.
 */
@Serializable
data class AppSettings(
    val themeMode: String = "system",
    val pureBlack: Boolean = false,
    val accent: String = AccentPalette.BLUE.key,
    val surfaceTransparency: Float = 0.22f,
    val navTransparency: Float = 0.28f,
    val wallpaper: String = "default",
    val wallpaperDim: Float = 0.18f,
    val wallpaperRevision: Long = 0L,
    val progressiveBlur: Boolean = true,
    val reduceEffects: Boolean = false,
    val font: String = "system",
    val uiScale: Float = 0.9f,
    val cornerScale: Float = 1.5f,
    val animationScale: Float = 1f,
    val confirmExit: Boolean = true,
    val tactile: Boolean = true,
    val rightSwipe: String = SwipeAction.COPY.key,
    val leftSwipe: String = SwipeAction.DELETE.key,
    val biometric: Boolean = true,
    val autoLockSeconds: Int = 60,
    val clipboardClear: Boolean = true,
    val allowScreenshots: Boolean = false,
    val knownTags: List<String> = emptyList(),
    val compactRows: Boolean = false,
    // Show the Android app icon selected in "Used by" beside the trust badge.
    val showUsedByIcon: Boolean = true,
    // Context-Aware Vault Projection (CAVP)
    val contextProjectionEnabled: Boolean = false,
    val contextProjectionMaxCount: Int = 5,
    // Ephemeral Session Tokens (EST)
    val sessionInjectionEnabled: Boolean = false,
    val sessionMaxTtlMinutes: Int = 1440,
    val sessionMaxEntries: Int = 10,
    val sessionMaxConcurrent: Int = 3,
    // Zero-Trust Credential Linting (ZTCL)
    val credentialLintEnabled: Boolean = true,
    val credentialLintDeepScanProviders: Set<String> = emptySet(),
    val dismissedLintFlags: Set<String> = emptySet(),
    val lastLintRunAt: Long = 0L,
    // Credential Mesh is always available; no global gate is needed.
    // Policy-Gated Access
    val policyEngineEnabled: Boolean = true,
    val policyDefaultDenyForProduction: Boolean = false,
    // Credential Time-Machine
    val timeMachineEnabled: Boolean = true,
    val timeMachineMaxHistory: Int = 50,
    // Synthetic Composer
    val composerEnabled: Boolean = true,
    // Canary Network
    val canaryEnabled: Boolean = true,
    val canaryShowCount: Boolean = false,
    // Explicit, user-initiated provider checks only; never automatic.
    val allowOnlineChecks: Boolean = true,
    // Keeps cookies/local storage from the in-app console viewer.
    val saveWebData: Boolean = false
) {
    val isDarkPreferred: Boolean get() = themeMode == "dark"
}

enum class SwipeAction(val key: String, val label: String) {
    COPY("copy", "Copy value"),
    REVEAL("reveal", "Reveal value"),
    OPEN("open", "Open console"),
    DELETE("delete", "Delete entry"),
    EDIT("edit", "Edit entry"),
    NONE("none", "Nothing");

    companion object {
        fun from(key: String?): SwipeAction = entries.firstOrNull { it.key == key } ?: NONE
        val selectable = listOf(COPY, REVEAL, OPEN, EDIT, DELETE, NONE)
    }
}

/** Auto-lock choices shown as a dropdown in Settings → Security. */
val autoLockOptions = listOf(0 to "Immediately", 30 to "30 seconds", 60 to "1 minute", 300 to "5 minutes", 900 to "15 minutes")
