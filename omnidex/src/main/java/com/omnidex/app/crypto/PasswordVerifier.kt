package com.omnidex.app.crypto

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Lets the master password unlock path prove it derived the right key without
 * storing the key itself. The verifier is an HMAC of a fixed label keyed by the
 * derived master key, so it cannot be replayed to reconstruct the key.
 */
object PasswordVerifier {
    private const val LABEL = "omnidex-verifier-v1"
    private const val LEGACY_LABEL = "ipafetch-verifier-v1"

    fun create(masterKey: ByteArray): String = hmac(masterKey, LABEL)

    fun matches(masterKey: ByteArray, stored: String?): Boolean {
        if (stored.isNullOrBlank()) return false
        // Vaults created before the rebrand used a different label. Accept
        // both so an upgrade never locks anyone out.
        return constantTimeEquals(create(masterKey), stored) ||
            constantTimeEquals(hmac(masterKey, LEGACY_LABEL), stored)
    }

    private fun hmac(masterKey: ByteArray, label: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(masterKey, "HmacSHA256"))
        return KeyStoreManager.toB64(mac.doFinal(label.toByteArray(Charsets.UTF_8)))
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}
