package com.omnidex.app.data

import com.omnidex.app.domain.HistoryPoint
import com.omnidex.app.domain.VaultEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VaultTransferTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val localKeyEntry = VaultEntry(
        id = 7,
        title = "Production key",
        type = "token",
        secret = "blob-encrypted-with-local-master-key",
        extrasBlob = "extras-encrypted-with-local-master-key",
        tags = listOf("prod"),
        history = listOf(
            HistoryPoint(
                timestamp = 1_700_000_000_000L,
                secretBlob = "old-secret-bound-to-local-key",
                extrasBlob = "old-extras-bound-to-local-key",
                label = "rotation"
            )
        )
    )

    @Test
    fun portableExportReEncryptsOnImport() {
        val payload = VaultTransfer.encode(
            entries = listOf(localKeyEntry),
            secret = { "plain-secret-value" },
            extras = { mapOf("host" to "db.internal") },
            historySecret = { "plain-old-secret" },
            historyExtras = { mapOf("host" to "old.internal") }
        )
        assertTrue(VaultTransfer.isPortable(payload))

        val restored = VaultTransfer.decode(
            payload = payload,
            encryptSecret = { "new-key:$it" },
            encryptExtras = { "new-extras:$it" }
        )
        assertNotNull(restored)
        assertEquals(1, restored.size)
        assertEquals("new-key:plain-secret-value", restored[0].secret)
        assertTrue(restored[0].extrasBlob.startsWith("new-extras:"))
        assertTrue(restored[0].extrasBlob.contains("db.internal"))
        // History must be re-encrypted too, or rollback after a restore breaks.
        assertEquals("new-key:plain-old-secret", restored[0].history[0].secretBlob)
        assertTrue(restored[0].history[0].extrasBlob.contains("old.internal"))
        assertEquals("rotation", restored[0].history[0].label)
        // Metadata must survive unchanged.
        assertEquals("Production key", restored[0].title)
        assertEquals(listOf("prod"), restored[0].tags)
        assertEquals(7L, restored[0].id)
    }

    @Test
    fun legacyBackupStillImports() {
        val payload = json.encodeToString(listOf(localKeyEntry))
        assertFalse(VaultTransfer.isPortable(payload))
        val restored = VaultTransfer.decode(
            payload = payload,
            encryptSecret = { "should-not-be-used" },
            encryptExtras = { "should-not-be-used" }
        )
        assertNotNull(restored)
        assertEquals(localKeyEntry.secret, restored[0].secret)
        assertEquals(localKeyEntry.extrasBlob, restored[0].extrasBlob)
    }

    @Test
    fun garbageIsRejected() {
        assertEquals(
            null,
            VaultTransfer.decode(
                payload = "not json at all",
                encryptSecret = { it },
                encryptExtras = { it }
            )
        )
    }
}
