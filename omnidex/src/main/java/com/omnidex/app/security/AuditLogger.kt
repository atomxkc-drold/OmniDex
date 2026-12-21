package com.omnidex.app.security

import android.content.Context
import android.util.Base64
import com.omnidex.app.crypto.CryptoManager
import com.omnidex.app.crypto.KeyStoreManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.launch
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * Local-only, append-only audit log. Records unlock success/failure, copy,
 * key access, export/import, rotation and canary events. Never leaves the
 * device. Lines are sealed with the app's Keystore key so a copied file does
 * not reveal entry titles or usage history.
 */
object AuditLogger {

    const val EVENT_UNLOCK_SUCCESS = "unlock_success"
    const val EVENT_UNLOCK_FAILED = "unlock_failed"
    const val EVENT_COPY = "copy"
    const val EVENT_KEY_ACCESS = "key_access"
    const val EVENT_KEY_ADDED = "key_added"
    const val EVENT_KEY_DELETED = "key_deleted"
    const val EVENT_KEY_ROTATED = "key_rotated"
    const val EVENT_EXPORT = "export"
    const val EVENT_IMPORT = "import"
    const val EVENT_ROOT_DETECTED = "root_detected"
    const val EVENT_RESET = "reset"

    private const val FILE_NAME = "audit.log"
    private const val CLEAR_MARKER = "\u0000clear"
    private const val MAX_ENTRIES = 500
    private const val MAX_FILE_BYTES = 512L * 1024L
    private const val V2_PREFIX = "v2:"
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12

    private val buffer = ConcurrentLinkedQueue<String>()

    /**
     * Sealing a line opens a Keystore cipher and appends to disk, so it runs on
     * the IO dispatcher in append order instead of inside the UI action.
     */
    private val writeScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )
    private val writes = kotlinx.coroutines.channels.Channel<String>(
        kotlinx.coroutines.channels.Channel.UNLIMITED
    )
    @Volatile
    private var appContext: Context? = null

    init {
        writeScope.launch {
            for (line in writes) {
                val ctx = appContext ?: continue
                if (line == CLEAR_MARKER) {
                    runCatching { File(ctx.filesDir, FILE_NAME).delete() }
                } else {
                    appendToFile(ctx, line)
                }
            }
        }
    }

    @Volatile
    private var decryptedCache: List<String>? = null
    private val legacyKey: ByteArray? by lazy {
        runCatching {
            CryptoManager.deriveMasterKey("audit".toCharArray(), byteArrayOf(0x01, 0x02, 0x03, 0x04))
        }.getOrNull()
    }

    @Synchronized
    fun log(context: Context, event: String, detail: String = "") {
        appContext = context.applicationContext
        val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .format(Date())
        val line = "$ts | $event | $detail"
        // Keep the decrypted view warm instead of paying a full re-decrypt next time.
        decryptedCache = decryptedCache?.let { (it + line).takeLast(MAX_ENTRIES) }
        buffer.add(line)
        while (buffer.size > MAX_ENTRIES) buffer.poll()
        writes.trySend(line)
    }

    @Synchronized
    private fun appendToFile(context: Context, line: String) {
        try {
            val encrypted = seal(line) ?: return
            val file = File(context.filesDir, FILE_NAME)
            file.appendText(encrypted + "\n")
            if (file.length() > MAX_FILE_BYTES) {
                val tail = file.readLines().takeLast(MAX_ENTRIES)
                file.writeText(tail.joinToString("\n", postfix = "\n"))
            }
        } catch (_: Exception) {
            // best-effort; never crash the app over audit logging
        }
    }

    fun clearCache() {
        decryptedCache = null
    }

    @Synchronized
    fun clear(context: Context) {
        appContext = context.applicationContext
        decryptedCache = emptyList()
        buffer.clear()
        writes.trySend(CLEAR_MARKER)
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    @Synchronized
    fun readAll(context: Context): List<String> {
        decryptedCache?.let { return it }
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            decryptedCache = emptyList()
            return emptyList()
        }
        // One Keystore lookup for the whole file instead of one per line.
        val key = runCatching { KeyStoreManager.getOrCreateMasterKey() }.getOrNull()
        val result = file.readLines().mapNotNull { line ->
            if (line.startsWith(V2_PREFIX)) unseal(line.removePrefix(V2_PREFIX), key)
            else legacyDecrypt(line)
        }
        decryptedCache = result
        return result
    }

    private fun seal(line: String): String? = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, KeyStoreManager.getOrCreateMasterKey())
        val ciphertext = cipher.doFinal(line.toByteArray(Charsets.UTF_8))
        V2_PREFIX + Base64.encodeToString(cipher.iv + ciphertext, Base64.NO_WRAP)
    }.getOrNull()

    private fun unseal(blobB64: String, key: javax.crypto.SecretKey? = null): String? = runCatching {
        val blob = Base64.decode(blobB64, Base64.NO_WRAP)
        val iv = blob.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = blob.copyOfRange(GCM_IV_LENGTH, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            key ?: KeyStoreManager.getOrCreateMasterKey(),
            GCMParameterSpec(GCM_TAG_LENGTH, iv)
        )
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

    /** Reads logs written before the v2 Keystore format. */
    private fun legacyDecrypt(line: String): String? = runCatching {
        val key = legacyKey ?: return null
        CryptoManager.decrypt(line, key)
    }.getOrNull()
}
