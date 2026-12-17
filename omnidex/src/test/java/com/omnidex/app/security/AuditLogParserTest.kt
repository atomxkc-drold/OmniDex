package com.omnidex.app.security

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuditLogParserTest {
    @Test
    fun parsesWellFormedLinesAndSkipsGarbage() {
        val events = AuditLogParser.parse(
            listOf(
                "2026-12-17T09:45:00.000Z | entry_created | GitHub token",
                "not a log line",
                "2026-12-17T09:46:00.000Z | copy"
            )
        )
        assertEquals(2, events.size)
        assertEquals("entry_created", events[0].action)
        assertEquals("GitHub token", events[0].detail)
        assertEquals("copy", events[1].action)
        assertEquals("", events[1].detail)
    }

    @Test
    fun filtersSecurityAndVerificationActions() {
        val security = AuditEvent("", "verification_override", "")
        val verification = AuditEvent("", "verification_verified", "")
        val change = AuditEvent("", "entry_deleted", "")
        assertTrue(AuditLogParser.matches(security, "Security"))
        assertTrue(AuditLogParser.matches(verification, "Verification"))
        assertFalse(AuditLogParser.matches(change, "Verification"))
        assertTrue(AuditLogParser.matches(change, "Changes"))
        assertTrue(AuditLogParser.matches(change, "All"))
    }
}
