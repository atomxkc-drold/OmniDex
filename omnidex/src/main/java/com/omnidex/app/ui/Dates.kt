package com.omnidex.app.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Cached date formatters.
 *
 * `SimpleDateFormat` is expensive to build and not thread-safe, and these screens format
 * dates during composition — the edit screen did it again on every keystroke. One formatter
 * per thread, pattern and locale, built once.
 */
object Dates {

    private val formats = ThreadLocal.withInitial { HashMap<String, SimpleDateFormat>() }

    fun format(
        pattern: String,
        millis: Long,
        locale: Locale = Locale.getDefault(),
        zone: TimeZone = TimeZone.getDefault(),
    ): String {
        val key = pattern + "|" + locale.toLanguageTag() + "|" + zone.id
        val cache = formats.get() ?: HashMap<String, SimpleDateFormat>().also { formats.set(it) }
        val formatter = cache.getOrPut(key) {
            SimpleDateFormat(pattern, locale).apply { timeZone = zone }
        }
        return formatter.format(Date(millis))
    }
}
