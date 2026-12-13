package com.omnidex.app.security

import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VaultEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialLinterTest {

    @Test
    fun `placeholder values are critical`() {
        val flags = CredentialLinter.lint(
            VaultEntry(type = EntryType.API.key, title = "x"),
            "changeme-please"
        )
        assertTrue(flags.any { it.ruleId == "placeholder_value" && it.severity == Severity.CRITICAL })
    }

    @Test
    fun `short secrets warn`() {
        val flags = CredentialLinter.lint(
            VaultEntry(type = EntryType.TOKEN.key, title = "x"),
            "abc123"
        )
        assertTrue(flags.any { it.ruleId == "short_secret" })
    }

    @Test
    fun `old secrets become critical regardless of value`() {
        val old = System.currentTimeMillis() - 200L * 24 * 60 * 60 * 1000
        val flags = CredentialLinter.lint(
            VaultEntry(type = EntryType.SECRET.key, title = "x", updatedAt = old),
            "A".repeat(64)
        )
        assertTrue(flags.any { it.ruleId == "rotation_old_critical" })
    }

    @Test
    fun `expired entries are flagged`() {
        val flags = CredentialLinter.lint(
            VaultEntry(
                type = EntryType.API.key,
                title = "x",
                expiresAt = System.currentTimeMillis() - 1000
            ),
            "A".repeat(48)
        )
        assertTrue(flags.any { it.ruleId == "expired" && it.severity == Severity.CRITICAL })
    }

    @Test
    fun `links are not linted as secrets`() {
        val flags = CredentialLinter.lint(
            VaultEntry(type = EntryType.LINK.key, title = "docs"),
            "https://example.com"
        )
        assertEquals(emptyList<com.omnidex.app.domain.LintFlag>(), flags.filter { it.ruleId == "entropy_low" })
    }

    @Test
    fun `deep scan adds low alphabet warning`() {
        val flags = CredentialLinter.lint(
            VaultEntry(type = EntryType.SECRET.key, title = "x"),
            "abababababababababababab",
            deepScan = true
        )
        assertTrue(flags.any { it.ruleId == "low_alphabet" })
    }
}
