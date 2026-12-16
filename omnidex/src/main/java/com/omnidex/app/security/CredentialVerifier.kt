package com.omnidex.app.security

import com.omnidex.app.domain.CheckStatus
import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VerificationCheck
import com.omnidex.app.domain.VerificationReport
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.domain.VaultEntry
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class VerifyRequest(
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null
)

data class VerifyResponse(val code: Int, val body: String? = null)

/** Seam for tests: live checks never need the real network in unit tests. */
interface VerifyTransport {
    suspend fun execute(request: VerifyRequest): VerifyResponse
}

object HttpVerifyTransport : VerifyTransport {
    override suspend fun execute(request: VerifyRequest): VerifyResponse = withContext(Dispatchers.IO) {
        require(request.url.startsWith("https://")) { "Only HTTPS provider checks are allowed" }
        val connection = (URL(request.url).openConnection() as HttpURLConnection).apply {
            requestMethod = request.method
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = false
            useCaches = false
            request.headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (request.body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
        }
        try {
            if (request.body != null) {
                connection.outputStream.use { it.write(request.body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val body = if (code in 200..299) {
                runCatching {
                    connection.inputStream?.bufferedReader()?.use { reader ->
                        val buffer = CharArray(2048)
                        val read = reader.read(buffer)
                        if (read > 0) String(buffer, 0, read) else ""
                    }
                }.getOrNull()
            } else null
            VerifyResponse(code, body)
        } finally {
            runCatching { connection.inputStream?.close() }
            runCatching { connection.errorStream?.close() }
            connection.disconnect()
        }
    }
}

/**
 * Pre-save checks. Everything is local unless the user explicitly asks for a
 * live check: then only the credential's own provider host is contacted over
 * HTTPS, with an 8 second timeout, no redirects and no response body stored.
 */
object CredentialVerifier {
    private val json = Json { ignoreUnknownKeys = true }

    fun liveSupported(entry: VaultEntry, extras: Map<String, String> = emptyMap()): Boolean = liveSpec(entry, "x", extras) != null

    suspend fun verify(
        entry: VaultEntry,
        plaintext: String,
        extras: Map<String, String>,
        allowLive: Boolean,
        transport: VerifyTransport = HttpVerifyTransport
    ): VerificationReport {
        val checks = mutableListOf<VerificationCheck>()
        val type = EntryType.from(entry.type)

        checks += metadataChecks(entry, type)
        checks += contentCheck(entry, plaintext, type)
        formatCheck(entry, plaintext)?.let { checks += it }
        jwtCheck(plaintext)?.let { checks += it }
        hygieneCheck(entry, plaintext)?.let { checks += it }
        checks += typeFitCheck(entry)

        val spec = liveSpec(entry, plaintext, extras)
        val localFailed = checks.any { it.status == CheckStatus.FAIL }
        var liveAttempted = false
        var livePassed = false
        when {
            localFailed -> checks += VerificationCheck(
                "live",
                "Provider connection",
                CheckStatus.SKIPPED,
                "Skipped because a local check already failed."
            )
            spec == null -> checks += VerificationCheck(
                "live",
                "Provider connection",
                CheckStatus.SKIPPED,
                "No live test is available for this provider yet."
            )
            !allowLive -> checks += VerificationCheck(
                "live",
                "Provider connection",
                CheckStatus.SKIPPED,
                "Online checks are off in Settings."
            )
            else -> {
                liveAttempted = true
                val result = runCatching { transport.execute(spec) }
                val code = result.getOrNull()?.code
                when {
                    result.isFailure -> checks += VerificationCheck(
                        "live",
                        "Provider connection",
                        CheckStatus.SKIPPED,
                        "Could not reach ${hostOf(spec.url)}. Check the connection and retry."
                    )
                    code != null && code in 200..299 && slackRejected(entry, code, result.getOrNull()?.body) -> {
                        checks += VerificationCheck(
                            "live", "Provider connection", CheckStatus.FAIL,
                            "Slack answered but rejected the token."
                        )
                    }
                    code != null && code in 200..299 -> {
                        livePassed = true
                        checks += VerificationCheck("live", "Provider connection", CheckStatus.PASS, "Accepted by ${hostOf(spec.url)} ($code).")
                    }
                    code == 401 -> checks += VerificationCheck(
                        "live", "Provider connection", CheckStatus.FAIL,
                        "The provider rejected this credential (401)."
                    )
                    code == 403 -> checks += VerificationCheck(
                        "live", "Provider connection", CheckStatus.SKIPPED,
                        "The provider recognized the credential but refused this scope (403)."
                    )
                    code == 429 -> {
                        livePassed = true
                        checks += VerificationCheck("live", "Provider connection", CheckStatus.PASS, "Provider reachable; rate-limited (429).")
                    }
                    code != null && code in 500..599 -> checks += VerificationCheck(
                        "live", "Provider connection", CheckStatus.SKIPPED,
                        "The provider returned a server error ($code). Try again later."
                    )
                    code != null -> checks += VerificationCheck(
                        "live", "Provider connection", CheckStatus.FAIL,
                        "Unexpected answer from the provider ($code)."
                    )
                }
            }
        }

        val failed = checks.filter { it.status == CheckStatus.FAIL }
        val status = when {
            failed.isNotEmpty() -> VerificationStatus.FAILED
            liveAttempted && livePassed -> VerificationStatus.VERIFIED
            liveAttempted -> VerificationStatus.PARTIAL
            spec != null && !allowLive -> VerificationStatus.PARTIAL
            else -> VerificationStatus.VERIFIED
        }
        val summary = when (status) {
            VerificationStatus.VERIFIED -> if (liveAttempted) "Format and provider check passed" else "Format and metadata checks passed"
            VerificationStatus.PARTIAL -> "Local checks passed; the connection could not be confirmed"
            VerificationStatus.FAILED -> failed.firstOrNull()?.detail ?: "A check failed"
            else -> ""
        }
        return VerificationReport(
            status = status,
            checks = checks,
            liveSupported = spec != null,
            liveAttempted = liveAttempted,
            summary = summary
        )
    }

    private fun metadataChecks(entry: VaultEntry, type: EntryType): List<VerificationCheck> {
        val checks = mutableListOf<VerificationCheck>()
        checks += if (entry.title.isBlank()) {
            VerificationCheck("title", "Title", CheckStatus.FAIL, "Give the entry a title.")
        } else {
            VerificationCheck("title", "Title", CheckStatus.PASS, entry.title)
        }
        checks += if (entry.brandId.isBlank()) {
            VerificationCheck("provider", "Provider", CheckStatus.INFO, "Custom provider — only format checks apply.")
        } else {
            VerificationCheck("provider", "Provider", CheckStatus.PASS, entry.brandId)
        }
        checks += if (entry.isExpired()) {
            VerificationCheck("expiry", "Expiry", CheckStatus.FAIL, "This credential has already expired.")
        } else {
            VerificationCheck("expiry", "Expiry", CheckStatus.PASS, if (entry.expiresAt == null) "No expiry set" else "Not expired")
        }
        checks += if (entry.typeValue == type) {
            VerificationCheck("type", "Entry type", CheckStatus.PASS, type.label)
        } else {
            VerificationCheck("type", "Entry type", CheckStatus.INFO, type.label)
        }
        return checks
    }

    private fun contentCheck(entry: VaultEntry, plaintext: String, type: EntryType): VerificationCheck {
        val value = plaintext.trim()
        if (entry.secretOptional && value.isBlank()) {
            return VerificationCheck("content", "Value", CheckStatus.PASS, "No key/token by choice")
        }
        return when {
            type == EntryType.LINK || type == EntryType.MODULE -> {
                val ok = runCatching { URL(value) }.isSuccess && value.startsWith("http")
                VerificationCheck("content", "Value", if (ok) CheckStatus.PASS else CheckStatus.FAIL,
                    if (ok) "Valid link" else "Enter a full http(s) link.")
            }
            type == EntryType.JSON -> {
                val ok = runCatching { json.parseToJsonElement(value) }.isSuccess
                VerificationCheck("content", "JSON", if (ok) CheckStatus.PASS else CheckStatus.FAIL,
                    if (ok) "Valid JSON" else "The value is not valid JSON.")
            }
            type == EntryType.COMPOSITE -> VerificationCheck(
                "content", "Template",
                if (entry.compositeTemplate.isBlank()) CheckStatus.FAIL else CheckStatus.PASS,
                if (entry.compositeTemplate.isBlank()) "Add a composite template." else "Template present"
            )
            type.isSecret -> VerificationCheck(
                "content", "Value",
                if (value.isBlank()) CheckStatus.FAIL else CheckStatus.PASS,
                if (value.isBlank()) "The secret is empty." else "Secret present"
            )
            else -> VerificationCheck(
                "content", "Value",
                if (value.isBlank()) CheckStatus.FAIL else CheckStatus.PASS,
                if (value.isBlank()) "The value is empty." else "Value present"
            )
        }
    }

    /** Cheap provider-specific shape checks; only flags a clear mismatch. */
    private fun formatCheck(entry: VaultEntry, value: String): VerificationCheck? {
        if (entry.secretOptional) return null
        val v = value.trim()
        if (v.isBlank()) return null
        val (ok, hint) = when (entry.brandId) {
            "openai" -> (v.startsWith("sk-") || v.startsWith("sess-")) to "OpenAI keys start with sk-."
            "anthropic" -> v.startsWith("sk-ant-") to "Anthropic keys start with sk-ant-."
            "github" -> (v.startsWith("ghp_") || v.startsWith("gho_") || v.startsWith("ghu_") ||
                v.startsWith("ghs_") || v.startsWith("ghr_") || v.startsWith("github_pat_")) to
                "GitHub tokens start with ghp_, github_pat_ and similar."
            "slack" -> (v.startsWith("xoxb-") || v.startsWith("xoxp-") || v.startsWith("xapp-") ||
                v.startsWith("xoxa-") || v.startsWith("xoxr-") || v.startsWith("https://hooks.slack.com/")) to
                "Slack tokens start with xoxb-/xoxp-/xapp-, or use a webhook URL."
            "stripe" -> (v.startsWith("sk_") || v.startsWith("rk_") || v.startsWith("pk_")) to
                "Stripe keys start with sk_, rk_ or pk_."
            "gemini" -> v.startsWith("AIza") to "Google API keys start with AIza."
            "discord" -> (v.count { it == '.' } >= 2 || v.startsWith("https://discord.com/api/webhooks/")) to
                "Discord bot tokens have three dot-separated parts; webhooks are URLs."
            "aws" -> (v.startsWith("AKIA") || v.startsWith("ASIA") ||
                (v.length == 40 && v.all { it.isLetterOrDigit() || it in "/+=" })) to
                "Use an access key ID (AKIA/ASIA) or the 40-character secret key."
            "supabase" -> (v.startsWith("sbp_") || v.count { it == '.' } == 2) to
                "Supabase personal tokens start with sbp_; anon/service keys are JWTs."
            "firebase" -> (v.contains("private_key") || v.startsWith("AIza")) to
                "Use a service-account JSON or a web API key."
            "cloudflare" -> (v.length >= 37) to "Cloudflare tokens are at least 37 characters."
            "vercel" -> (v.length >= 20) to "Vercel tokens are at least 20 characters."
            "twilio" -> (v.startsWith("AC") || v.length == 32) to "Twilio SIDs start with AC; auth tokens are 32 characters."
            "lastfm" -> (v.length == 32) to "Last.fm keys are 32 characters."
            "spotify" -> (v.length == 32) to "Spotify client IDs/secrets are 32 characters."
            else -> return null
        }
        if (ok) return VerificationCheck("format", "Provider format", CheckStatus.PASS, "Matches ${entry.brandId} format")
        return VerificationCheck("format", "Provider format", CheckStatus.FAIL, hint)
    }

    private fun jwtCheck(value: String): VerificationCheck? {
        val parts = value.split('.')
        if (parts.size != 3) return null
        return runCatching {
            val payload = String(Base64.getUrlDecoder().decode(parts[1].padEnd((parts[1].length + 3) / 4 * 4, '=')))
            val obj = json.parseToJsonElement(payload).jsonObject
            val exp = obj["exp"]?.jsonPrimitive?.content?.toLongOrNull()
            if (exp != null && exp * 1000L < System.currentTimeMillis()) {
                VerificationCheck("jwt", "JWT expiry", CheckStatus.FAIL, "The token's exp claim is in the past.")
            } else {
                VerificationCheck("jwt", "JWT expiry", CheckStatus.PASS, if (exp == null) "JWT parses; no exp claim" else "JWT not expired")
            }
        }.getOrNull()
    }

    private fun hygieneCheck(entry: VaultEntry, value: String): VerificationCheck? {
        if (entry.secretOptional || !EntryType.from(entry.type).isSecret) return null
        val flags = CredentialLinter.lint(entry, value)
        val critical = flags.filter { it.severity == Severity.CRITICAL }
        if (critical.isNotEmpty()) {
            return VerificationCheck("hygiene", "Hygiene", CheckStatus.FAIL, critical.first().message)
        }
        val warning = flags.firstOrNull { it.severity == Severity.WARNING }
        return if (warning != null) {
            VerificationCheck("hygiene", "Hygiene", CheckStatus.INFO, warning.message)
        } else {
            VerificationCheck("hygiene", "Hygiene", CheckStatus.PASS, "No obvious weak patterns")
        }
    }

    private fun typeFitCheck(entry: VaultEntry): VerificationCheck {
        if (entry.brandId.isBlank()) {
            return VerificationCheck("typefit", "Provider type", CheckStatus.INFO, "Custom provider")
        }
        val allowed = com.omnidex.app.domain.ServiceProfiles.typesFor(entry.brandId, entry.category, entry.variant)
        val type = EntryType.from(entry.type)
        return if (type in allowed) {
            VerificationCheck("typefit", "Provider type", CheckStatus.PASS, "${type.label} is used by this provider")
        } else {
            VerificationCheck(
                "typefit", "Provider type", CheckStatus.INFO,
                "${type.label} is unusual for this provider (${allowed.joinToString { it.label }})."
            )
        }
    }

    private fun liveSpec(entry: VaultEntry, secret: String, extras: Map<String, String>): VerifyRequest? {
        if (entry.isCanary || entry.secretOptional) return null
        if (secret.isBlank() || secret.trimStart().startsWith("{")) return null
        // Client secrets, publishable keys and webhook URLs are not bearer tokens.
        if (entry.variant.contains("OAuth", ignoreCase = true)) return null
        if (secret.startsWith("pk_")) return null
        if (secret.startsWith("https://hooks.slack.com/") || secret.startsWith("https://discord.com/api/webhooks/")) return null
        if (entry.brandId == "firebase" || entry.brandId == "twilio" || entry.brandId == "aws") return null
        val brandId = entry.brandId
        val bearer = mapOf("Authorization" to "Bearer $secret", "Accept" to "application/json")
        return when (brandId) {
            "openai" -> VerifyRequest("https://api.openai.com/v1/models", headers = bearer)
            "anthropic" -> VerifyRequest(
                "https://api.anthropic.com/v1/models",
                headers = mapOf("x-api-key" to secret, "anthropic-version" to "2023-06-01")
            )
            "github" -> VerifyRequest(
                "https://api.github.com/user",
                headers = mapOf("Authorization" to "Bearer $secret", "Accept" to "application/vnd.github+json", "User-Agent" to "OmniDex")
            )
            "stripe" -> VerifyRequest("https://api.stripe.com/v1/balance", headers = bearer)
            "discord" -> VerifyRequest("https://discord.com/api/v10/users/@me", headers = mapOf("Authorization" to "Bot $secret"))
            "cloudflare" -> VerifyRequest("https://api.cloudflare.com/client/v4/user/tokens/verify", headers = bearer)
            "vercel" -> VerifyRequest("https://api.vercel.com/v2/user", headers = bearer)
            "gemini" -> VerifyRequest("https://generativelanguage.googleapis.com/v1beta/models", headers = mapOf("x-goog-api-key" to secret))
            "groq" -> VerifyRequest("https://api.groq.com/openai/v1/models", headers = bearer)
            "deepseek" -> VerifyRequest("https://api.deepseek.com/models", headers = bearer)
            "openrouter" -> VerifyRequest("https://openrouter.ai/api/v1/key", headers = bearer)
            "mistral" -> VerifyRequest("https://api.mistral.ai/v1/models", headers = bearer)
            "cohere" -> VerifyRequest("https://api.cohere.ai/v1/models", headers = bearer)
            "huggingface" -> VerifyRequest("https://huggingface.co/api/whoami-v2", headers = bearer)
            "slack" -> VerifyRequest(
                "https://slack.com/api/auth.test", method = "POST",
                headers = mapOf("Authorization" to "Bearer $secret"),
                body = ""
            )
            "supabase" -> {
                val base = extras["projectUrl"].orEmpty().trimEnd('/')
                val host = runCatching { URL(base).host }.getOrNull().orEmpty()
                if (base.startsWith("https://") && host.endsWith(".supabase.co")) {
                    VerifyRequest("$base/rest/v1/", headers = mapOf("apikey" to secret, "Authorization" to "Bearer $secret"))
                } else null
            }
            else -> null
        }
    }

    private fun slackRejected(entry: VaultEntry, code: Int, body: String?): Boolean =
        entry.brandId == "slack" && code in 200..299 && body?.replace(" ", "")?.contains("\"ok\":false") == true

    private fun hostOf(url: String): String = runCatching { URL(url).host }.getOrDefault("provider")
}
