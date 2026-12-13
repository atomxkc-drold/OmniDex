package com.omnidex.app.security

import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.LintFlag
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VaultEntry
import java.util.concurrent.TimeUnit
import kotlin.math.ln

/**
 * Local, offline credential hygiene checks. Never logs or transmits a secret:
 * only rule ids and human-readable remediation text are stored.
 */
object CredentialLinter {
    private const val ENTROPY_WARNING = 3.5
    private const val ROTATION_WARNING_DAYS = 90L
    private const val ROTATION_CRITICAL_DAYS = 180L
    private const val SHORT_SECRET = 16

    private val placeholderMarkers = listOf(
        "changeme", "change_me", "replace_me", "replaceme", "example",
        "your_key", "your-key", "yourkey", "todo", "dummy", "placeholder",
        "xxxxxxxx", "1234567890"
    )

    fun lint(entry: VaultEntry, decryptedSecret: String, deepScan: Boolean = false): List<LintFlag> {
        val flags = mutableListOf<LintFlag>()
        val type = EntryType.from(entry.type)

        if (entry.isExpired()) {
            flags.add(
                LintFlag(
                    ruleId = "expired",
                    severity = Severity.CRITICAL,
                    message = "This credential has expired.",
                    remediation = "Rotate it and update the expiry date."
                )
            )
        } else if (entry.expiresSoon()) {
            flags.add(
                LintFlag(
                    ruleId = "expiring_soon",
                    severity = Severity.INFO,
                    message = "This credential expires within 7 days.",
                    remediation = "Plan a rotation before the expiry date."
                )
            )
        }

        if (!type.isSecret) return flags

        if (decryptedSecret.isNotBlank()) {
            val lower = decryptedSecret.lowercase()
            if (placeholderMarkers.any { lower.contains(it) }) {
                flags.add(
                    LintFlag(
                        ruleId = "placeholder_value",
                        severity = Severity.CRITICAL,
                        message = "The value looks like a placeholder, not a real credential.",
                        remediation = "Replace it with the value issued by the provider."
                    )
                )
            }

            if (decryptedSecret.length < SHORT_SECRET) {
                flags.add(
                    LintFlag(
                        ruleId = "short_secret",
                        severity = Severity.WARNING,
                        message = "Secret is shorter than $SHORT_SECRET characters.",
                        remediation = "Use a longer, randomly generated credential."
                    )
                )
            }

            val entropy = shannonEntropy(decryptedSecret)
            if (entropy < ENTROPY_WARNING && decryptedSecret.length >= SHORT_SECRET) {
                flags.add(
                    LintFlag(
                        ruleId = "entropy_low",
                        severity = Severity.WARNING,
                        message = "Low entropy detected. Consider generating a stronger secret.",
                        remediation = "Rotate this credential with a cryptographically random generator."
                    )
                )
            }

            if (decryptedSecret == decryptedSecret.lowercase() &&
                decryptedSecret.all { it.isLetterOrDigit() } &&
                decryptedSecret.length < 32
            ) {
                flags.add(
                    LintFlag(
                        ruleId = "weak_pattern",
                        severity = Severity.WARNING,
                        message = "Potentially weak credential pattern detected.",
                        remediation = "Use a stronger, randomly generated credential."
                    )
                )
            }

            if (deepScan && decryptedSecret.length > 8 && decryptedSecret.toSet().size < 6) {
                flags.add(
                    LintFlag(
                        ruleId = "low_alphabet",
                        severity = Severity.WARNING,
                        message = "The value uses a very small alphabet.",
                        remediation = "Generate a new value with mixed characters."
                    )
                )
            }
        }

        val now = System.currentTimeMillis()
        val ageDays = if (entry.updatedAt > 0) {
            TimeUnit.MILLISECONDS.toDays(now - entry.updatedAt)
        } else 0L
        if (ageDays > ROTATION_CRITICAL_DAYS) {
            flags.add(
                LintFlag(
                    ruleId = "rotation_old_critical",
                    severity = Severity.CRITICAL,
                    message = "Credential not rotated in $ageDays days.",
                    remediation = "Rotate this credential immediately."
                )
            )
        } else if (ageDays > ROTATION_WARNING_DAYS) {
            flags.add(
                LintFlag(
                    ruleId = "rotation_old_warning",
                    severity = Severity.WARNING,
                    message = "Credential not rotated in $ageDays days.",
                    remediation = "Consider rotating this credential soon."
                )
            )
        }

        if (decryptedSecret.count { it == '.' } == 2 && decryptedSecret.length > 40) {
            flags.add(
                LintFlag(
                    ruleId = "jwt_format",
                    severity = Severity.INFO,
                    message = "JWT detected. Ensure proper expiration and rotation.",
                    remediation = "Use short-lived tokens where possible."
                )
            )
        }

        return flags.distinctBy { it.ruleId }
    }

    private fun shannonEntropy(s: String): Double {
        if (s.isEmpty()) return 0.0
        val freq = mutableMapOf<Char, Int>()
        for (c in s) freq[c] = (freq[c] ?: 0) + 1
        var entropy = 0.0
        val len = s.length.toDouble()
        for (count in freq.values) {
            val p = count / len
            entropy -= p * ln(p) / ln(2.0)
        }
        return entropy
    }
}
