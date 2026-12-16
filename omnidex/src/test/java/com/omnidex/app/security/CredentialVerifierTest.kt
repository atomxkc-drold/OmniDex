package com.omnidex.app.security

import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.domain.VaultEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class CredentialVerifierTest {
    private class StubTransport(
        private val code: Int? = 200,
        private val fail: Boolean = false
    ) : VerifyTransport {
        var calls = 0
        override suspend fun execute(request: VerifyRequest): VerifyResponse {
            calls++
            if (fail) error("network down")
            return VerifyResponse(code ?: 200)
        }
    }

    private fun entry(
        brand: String = "openai",
        secret: String = "sk-proj-Ab3xK9mQ2pL7vR4tN8wZ1c",
        type: EntryType = EntryType.API,
        extras: Map<String, String> = emptyMap()
    ) = VaultEntry(
        id = 1,
        title = "Test key",
        brandId = brand,
        type = type.key,
        secret = secret,
        updatedAt = System.currentTimeMillis()
    ) to extras

    @Test
    fun acceptedProviderGivesVerified() = runBlocking {
        val (candidate, extras) = entry()
        val transport = StubTransport(200)
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, true, transport)
        assertEquals(VerificationStatus.VERIFIED, report.status)
        assertTrue(report.liveAttempted)
        assertEquals(1, transport.calls)
    }

    @Test
    fun rejectedCredentialGivesFailed() = runBlocking {
        val (candidate, extras) = entry()
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, true, StubTransport(401))
        assertEquals(VerificationStatus.FAILED, report.status)
        assertTrue(report.failedChecks.isNotEmpty())
    }

    @Test
    fun localFailureSkipsNetwork() = runBlocking {
        val (candidate, extras) = entry(secret = "definitely-not-an-openai-key")
        val transport = StubTransport(200)
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, true, transport)
        assertEquals(VerificationStatus.FAILED, report.status)
        assertFalse(report.liveAttempted)
        assertEquals(0, transport.calls)
    }

    @Test
    fun networkFailureIsPartialNotGreen() = runBlocking {
        val (candidate, extras) = entry()
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, true, StubTransport(fail = true))
        assertEquals(VerificationStatus.PARTIAL, report.status)
    }

    @Test
    fun disabledOnlineChecksArePartialForSupportedProvider() = runBlocking {
        val (candidate, extras) = entry()
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, false, StubTransport(200))
        assertEquals(VerificationStatus.PARTIAL, report.status)
        assertFalse(report.liveAttempted)
    }

    @Test
    fun unsupportedProviderIsVerifiedLocally() = runBlocking {
        val (candidate, extras) = entry(brand = "custom-service", secret = "abc123", type = EntryType.TEXT)
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, true, StubTransport(200))
        assertEquals(VerificationStatus.VERIFIED, report.status)
        assertFalse(report.liveSupported)
    }

    @Test
    fun noSecretByChoiceIsVerifiedLocally() = runBlocking {
        val candidate = VaultEntry(
            id = 2,
            title = "Console only",
            brandId = "openai",
            type = EntryType.API.key,
            secret = "",
            secretOptional = true,
            updatedAt = System.currentTimeMillis()
        )
        val report = CredentialVerifier.verify(candidate, "", emptyMap(), true, StubTransport(200))
        assertEquals(VerificationStatus.VERIFIED, report.status)
        assertFalse(report.liveAttempted)
    }

    @Test
    fun placeholderSecretFails() = runBlocking {
        val (candidate, extras) = entry(secret = "your_key_here")
        val report = CredentialVerifier.verify(candidate, candidate.secret, extras, false, StubTransport(200))
        assertEquals(VerificationStatus.FAILED, report.status)
    }
}
