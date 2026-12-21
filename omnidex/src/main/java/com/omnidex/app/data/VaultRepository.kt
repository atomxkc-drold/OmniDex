package com.omnidex.app.data

import android.content.Context
import com.omnidex.app.crypto.CryptoManager
import com.omnidex.app.domain.LegacyKeyEntry
import com.omnidex.app.domain.VaultEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Single source of truth for vault entries.
 *
 * Storage: one JSON list, encrypted by EncryptedSharedPreferences, written back
 * on every mutation. Each entry's secret is additionally AES-256-GCM encrypted
 * with the session master key, so the blob is double-wrapped.
 */
class VaultRepository(
    private val context: Context,
    private val masterKey: ByteArray
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val _entries = MutableStateFlow<List<VaultEntry>>(emptyList())
    val entries: StateFlow<List<VaultEntry>> = _entries.asStateFlow()

    /**
     * Writes are serialised on the IO dispatcher and conflated, so a burst of
     * usage-counter updates collapses into one encrypt-and-store pass instead
     * of blocking the frame that produced them.
     */
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writes = Channel<List<VaultEntry>>(Channel.CONFLATED)

    @Volatile
    private var discarded = false
    private val writer = writeScope.launch {
        for (snapshot in writes) {
            if (discarded) continue
            runCatching { SecurePrefs.saveVault(context, json.encodeToString(snapshot)) }
        }
    }

    init {
        reload()
    }

    /** Stops the background writer once the session is locked or replaced. */
    fun close() {
        writes.close()
        writeScope.launch {
            writer.join()
            writeScope.cancel()
        }
    }

    /** Drops any queued write without flushing (used when the vault is reset). */
    fun discard() {
        discarded = true
        writes.close()
        writeScope.cancel()
    }

    /** Re-read the encrypted blob (also migrates a pre-rebuild vault). */
    fun reload() {
        val blob = SecurePrefs.loadVault(context)
        if (blob.isNullOrBlank()) {
            _entries.value = emptyList()
            return
        }
        val updated = runCatching { json.decodeFromString<List<VaultEntry>>(blob) }.getOrNull()
        if (updated != null) {
            _entries.value = updated.sortedByDescending { it.updatedAt }
            return
        }
        val legacy = runCatching { json.decodeFromString<List<LegacyKeyEntry>>(blob) }.getOrNull()
        val migrated = legacy?.map { it.toEntry() }.orEmpty()
        _entries.value = migrated
        if (migrated.isNotEmpty()) persist(migrated)
    }

    fun getById(id: Long): VaultEntry? = _entries.value.firstOrNull { it.id == id }

    val all: List<VaultEntry> get() = _entries.value

    fun encryptValue(plaintext: String): String =
        if (plaintext.isEmpty()) "" else CryptoManager.encrypt(plaintext, masterKey)

    fun decryptValue(blobB64: String): String {
        if (blobB64.isEmpty()) return ""
        return runCatching { CryptoManager.decrypt(blobB64, masterKey) }.getOrDefault("")
    }

    /** Alias kept for readability at call sites. */
    fun encrypt(plaintext: String): String = encryptValue(plaintext)

    fun decrypt(blob: String): String = decryptValue(blob)

    fun upsert(entry: VaultEntry): VaultEntry {
        val now = System.currentTimeMillis()
        val current = _entries.value
        val existing = current.firstOrNull { it.id == entry.id }
        val toSave = when {
            existing != null -> entry.copy(createdAt = existing.createdAt, updatedAt = now)
            entry.id != 0L -> entry.copy(updatedAt = now)
            else -> entry.copy(id = nextId(current), createdAt = now, updatedAt = now)
        }
        val next = current.filterNot { it.id == toSave.id } + toSave
        persist(next)
        return toSave
    }

    fun delete(id: Long) {
        persist(_entries.value.filterNot { it.id == id })
    }

    fun setFavorite(id: Long, favorite: Boolean) {
        val entry = getById(id) ?: return
        upsert(entry.copy(favorite = favorite, updatedAt = System.currentTimeMillis()))
    }

    fun recordCopy(id: Long) {
        val entry = getById(id) ?: return
        persist(
            _entries.value.map {
                if (it.id == id) it.copy(lastCopiedAt = System.currentTimeMillis(), copyCount = it.copyCount + 1)
                else it
            }
        )
    }

    fun consumeOnce(id: Long): VaultEntry? {
        val entry = getById(id) ?: return null
        if (!entry.burnAfterRead || entry.isConsumed) return entry
        val tombstone = encryptValue("__OMNIDEX_BURNED__")
        val consumed = entry.copy(
            secret = tombstone,
            consumedAt = System.currentTimeMillis(),
            consumedByAction = "reveal_or_copy",
            updatedAt = System.currentTimeMillis()
        )
        persist(_entries.value.map { if (it.id == id) consumed else it })
        return consumed
    }


    /** Persists a derived usage counter without bumping the entry's updatedAt. */
    fun mutateQuiet(id: Long, transform: (VaultEntry) -> VaultEntry): VaultEntry? {
        val current = getById(id) ?: return null
        val next = transform(current)
        if (next == current) return current
        persist(_entries.value.map { if (it.id == id) next else it })
        return next
    }

    /** Stores lint results for several entries in a single write. */
    fun applyLintResults(results: Map<Long, List<com.omnidex.app.domain.LintFlag>>) {
        if (results.isEmpty()) return
        val updated = _entries.value.map { entry ->
            val flags = results[entry.id] ?: return@map entry
            if (flags == entry.lintFlags) entry else entry.copy(lintFlags = flags)
        }
        if (updated != _entries.value) persist(updated)
    }

    fun setLintFlags(id: Long, flags: List<com.omnidex.app.domain.LintFlag>): VaultEntry? =
        mutateQuiet(id) { it.copy(lintFlags = flags) }

    fun replaceAll(entries: List<VaultEntry>) {
        persist(entries)
    }

    private fun nextId(current: List<VaultEntry>): Long =
        (current.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun persist(entries: List<VaultEntry>) {
        val ordered = entries.sortedWith(
            compareByDescending<VaultEntry> { it.favorite }.thenByDescending { it.updatedAt }
        )
        _entries.value = ordered
        writes.trySend(ordered)
    }

    fun exportJson(): String = json.encodeToString(_entries.value)
}
