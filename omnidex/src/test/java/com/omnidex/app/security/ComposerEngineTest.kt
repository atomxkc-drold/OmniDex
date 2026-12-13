package com.omnidex.app.security

import com.omnidex.app.domain.VaultEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposerEngineTest {

    private val entries = mapOf(
        1L to "server-secret",
        2L to "deploy-secret"
    )

    private val resolver: (Long, String) -> String? = { id, field ->
        when (field) {
            "secret" -> entries[id]
            "title" -> "Entry $id"
            else -> null
        }
    }

    @Test
    fun `renders entry id placeholders`() {
        val result = ComposerEngine.render(
            "HOST={{entry:1:secret}}\nTOKEN={{entry:2:secret}}",
            emptyMap(),
            resolver
        )
        assertEquals("HOST=server-secret\nTOKEN=deploy-secret", result.output)
        assertTrue(result.missing.isEmpty())
    }

    @Test
    fun `renders binding placeholders`() {
        val result = ComposerEngine.render(
            "{{server.title}}/{{deploy.secret}}",
            mapOf("server" to "1", "deploy" to "2"),
            resolver
        )
        assertEquals("Entry 1/deploy-secret", result.output)
        assertTrue(result.missing.isEmpty())
    }

    @Test
    fun `reports missing placeholders instead of silently blanking them`() {
        val result = ComposerEngine.render(
            "{{entry:9:secret}} {{missing.secret}}",
            emptyMap(),
            resolver
        )
        assertEquals("{{entry:9:secret}} {{missing.secret}}", result.output)
        assertEquals(2, result.missing.size)
    }

    @Test
    fun `validate accepts connected bindings`() {
        val entry = VaultEntry(
            compositeTemplate = "{{server.secret}}",
            compositeBindings = mapOf("server" to "1")
        )
        assertEquals(null, ComposerEngine.validate(entry, setOf(1L)))
    }

    @Test
    fun `validate rejects missing bindings`() {
        val entry = VaultEntry(
            compositeTemplate = "{{server.secret}}",
            compositeBindings = mapOf("server" to "99")
        )
        assertEquals("Binding \"server\" is not connected", ComposerEngine.validate(entry, setOf(1L)))
    }
}
