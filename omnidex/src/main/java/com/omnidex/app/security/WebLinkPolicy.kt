package com.omnidex.app.security

import java.net.URI

/** The in-app viewer only follows HTTPS. */
object WebLinkPolicy {
    fun isAllowed(url: String): Boolean = runCatching {
        URI(url.trim()).scheme?.equals("https", ignoreCase = true) == true
    }.getOrDefault(false)
}
