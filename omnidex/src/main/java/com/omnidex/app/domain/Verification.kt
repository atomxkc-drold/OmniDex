package com.omnidex.app.domain

/** Persisted verification state for an entry. */
enum class VerificationStatus(val key: String, val label: String) {
    UNVERIFIED("unverified", "Not verified"),
    VERIFIED("verified", "Verified"),
    PARTIAL("partial", "Partially checked"),
    OVERRIDDEN("overridden", "Manually approved"),
    FAILED("failed", "Check failed");

    companion object {
        fun from(key: String?): VerificationStatus =
            entries.firstOrNull { it.key == key } ?: UNVERIFIED
    }
}

enum class CheckStatus { PASS, FAIL, INFO, SKIPPED }

data class VerificationCheck(
    val id: String,
    val label: String,
    val status: CheckStatus,
    val detail: String = ""
)

data class VerificationReport(
    val status: VerificationStatus,
    val checks: List<VerificationCheck>,
    val liveSupported: Boolean,
    val liveAttempted: Boolean,
    val summary: String = ""
) {
    val failedChecks: List<VerificationCheck> get() = checks.filter { it.status == CheckStatus.FAIL }
    val passed: Boolean get() = status == VerificationStatus.VERIFIED
}
