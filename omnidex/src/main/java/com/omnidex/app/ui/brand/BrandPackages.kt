package com.omnidex.app.ui.brand

import android.content.Context

/**
 * Known launcher packages for consumer services. When one is installed on the
 * phone, the vault uses its real icon instead of a bundled glyph or monogram.
 */
object BrandPackages {
    private val packages: Map<String, String> = mapOf(
        "openai" to "com.openai.chatgpt",
        "gemini" to "com.google.android.apps.bard",
        "github" to "com.github.android",
        "gitlab" to "com.gitlab.android",
        "spotify" to "com.spotify.music",
        "slack" to "com.Slack",
        "discord" to "com.discord",
        "telegram" to "org.telegram.messenger",
        "whatsapp" to "com.whatsapp",
        "zoom" to "us.zoom.videomeetings",
        "notion" to "notion.id",
        "figma" to "com.figma.mirror",
        "dropbox" to "com.dropbox.android",
        "gdrive" to "com.google.android.apps.docs",
        "gsheets" to "com.google.android.apps.sheets",
        "paypal" to "com.paypal.android.p2pmobile",
        "coinbase" to "com.coinbase.android",
        "soundcloud" to "com.soundcloud.android",
        "deezer" to "deezer.android.app",
        "tidal" to "com.aspiro.tidal",
        "ytmusic" to "com.google.android.apps.youtube.music",
        "applemusic" to "com.apple.android.music",
        "jira" to "com.atlassian.android.jira.core",
        "trello" to "com.trello",
        "asana" to "com.asana.app",
        "linear" to "com.linear",
        "sentry" to "io.sentry.mobile",
        "shopify" to "com.shopify.arrive"
    )

    fun installedPackage(context: Context, brandId: String): String? {
        val pkg = packages[brandId] ?: return null
        return runCatching { context.packageManager.getApplicationInfo(pkg, 0) }
            .getOrNull()
            ?.let { pkg }
    }
}
