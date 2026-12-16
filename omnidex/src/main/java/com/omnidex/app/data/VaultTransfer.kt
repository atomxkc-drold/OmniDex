package com.omnidex.app.data

import com.omnidex.app.domain.HistoryAction
import com.omnidex.app.domain.HistoryPoint
import com.omnidex.app.domain.VaultEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Portable representation of a vault, used inside the passphrase envelope.
 *
 * Secrets and extras are exported *decrypted* from the local master key and
 * re-encrypted with the receiving vault's master key on import. Without this,
 * a backup only opened on the device that produced it, because the stored
 * secret blobs are bound to the local master key.
 */
@Serializable
data class PortableHistoryPoint(
    val timestamp: Long,
    val secretPlain: String = "",
    val extrasPlain: Map<String, String> = emptyMap(),
    val label: String? = null,
    val action: HistoryAction = HistoryAction.UPDATE
)

@Serializable
data class PortableEntry(
    val entry: VaultEntry,
    val secretPlain: String = "",
    val extrasPlain: Map<String, String> = emptyMap(),
    val history: List<PortableHistoryPoint> = emptyList()
)

@Serializable
data class PortableVault(
    val v: Int = 1,
    val entries: List<PortableEntry> = emptyList()
)

object VaultTransfer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Builds the portable JSON. The callbacks decrypt; nothing is persisted here. */
    fun encode(
        entries: List<VaultEntry>,
        secret: (VaultEntry) -> String,
        extras: (VaultEntry) -> Map<String, String>,
        historySecret: (HistoryPoint) -> String = { "" },
        historyExtras: (HistoryPoint) -> Map<String, String> = { emptyMap() }
    ): String = json.encodeToString(
        PortableVault(
            entries = entries.map { entry ->
                PortableEntry(
                    entry = entry,
                    secretPlain = secret(entry),
                    extrasPlain = extras(entry),
                    history = entry.history.map { point ->
                        PortableHistoryPoint(
                            timestamp = point.timestamp,
                            secretPlain = if (point.secretBlob.isBlank()) "" else historySecret(point),
                            extrasPlain = if (point.extrasBlob.isBlank()) emptyMap() else historyExtras(point),
                            label = point.label,
                            action = point.action
                        )
                    }
                )
            }
        )
    )

    /**
     * Rebuilds entries for the local vault. Accepts both the portable format and
     * the legacy list-of-entries format (same-device backups made before 1.2).
     */
    fun decode(
        payload: String,
        encryptSecret: (String) -> String,
        encryptExtras: (String) -> String
    ): List<VaultEntry>? {
        val bundle = runCatching { json.decodeFromString<PortableVault>(payload) }.getOrNull()
        if (bundle != null) {
            return bundle.entries.map { portable ->
                val entry = portable.entry
                entry.copy(
                    secret = if (portable.secretPlain.isEmpty()) {
                        // Nothing decrypted at export time: keep whatever the
                        // portable entry already carries.
                        entry.secret
                    } else {
                        encryptSecret(portable.secretPlain)
                    },
                    extrasBlob = if (portable.extrasPlain.isEmpty()) {
                        entry.extrasBlob
                    } else {
                        encryptExtras(json.encodeToString(portable.extrasPlain))
                    },
                    history = portable.history.map { point ->
                        HistoryPoint(
                            timestamp = point.timestamp,
                            secretBlob = if (point.secretPlain.isEmpty()) "" else encryptSecret(point.secretPlain),
                            extrasBlob = if (point.extrasPlain.isEmpty()) "" else encryptExtras(json.encodeToString(point.extrasPlain)),
                            label = point.label,
                            action = point.action
                        )
                    }
                )
            }
        }
        return runCatching { json.decodeFromString<List<VaultEntry>>(payload) }.getOrNull()
    }

    /** True when this payload uses the portable (cross-device) format. */
    fun isPortable(payload: String): Boolean =
        runCatching { json.decodeFromString<PortableVault>(payload) }.isSuccess
}
