package com.omnidex.app.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import java.util.Locale
import java.util.TimeZone

class DatesTest {

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun formatsTheRequestedInstantInTheRequestedZone() {
        // 2026-12-28T09:05:00Z
        val epoch = 1_798_448_700_000L
        assertEquals("2026-12-28 09:05", Dates.format("yyyy-MM-dd HH:mm", epoch, Locale.US, utc))
        assertEquals(
            "2026-12-28 04:05",
            Dates.format("yyyy-MM-dd HH:mm", epoch, Locale.US, TimeZone.getTimeZone("America/New_York")),
        )
    }

    @Test
    fun repeatedCallsAreStableAcrossPatternsAndZones() {
        val epoch = 1_798_448_700_000L
        val first = Dates.format("d MMM yyyy", epoch, Locale.US, utc)
        val second = Dates.format("d MMM yyyy", epoch, Locale.US, utc)
        assertEquals(first, second)
        assertEquals("28 Dec 2026", first)

        // A different pattern must not reuse the previous formatter.
        assertEquals("2026-12-28", Dates.format("yyyy-MM-dd", epoch, Locale.US, utc))
        // ...and switching back still gives the original shape.
        assertEquals("28 Dec 2026", Dates.format("d MMM yyyy", epoch, Locale.US, utc))
    }
}
