package com.omnidex.app.security

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage

/** Clears cookies and site storage created by the in-app console viewer. */
object WebDataCleaner {
    fun clear(context: Context) {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        runCatching { WebStorage.getInstance().deleteAllData() }
    }

    fun flush() {
        runCatching { CookieManager.getInstance().flush() }
    }
}
