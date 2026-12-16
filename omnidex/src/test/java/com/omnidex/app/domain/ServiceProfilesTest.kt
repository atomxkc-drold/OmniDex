package com.omnidex.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServiceProfilesTest {
    @Test
    fun githubDoesNotOfferUnrelatedTypes() {
        val types = ServiceProfiles.typesFor("github", EntryCategories.DEV, "Fine-grained")
        assertTrue(EntryType.TOKEN in types)
        assertFalse(EntryType.SSH in types)
        assertFalse(EntryType.COLOR in types)
    }

    @Test
    fun webhookVariantBecomesALink() {
        val types = ServiceProfiles.typesFor("slack", EntryCategories.COMMS, "Incoming webhook")
        assertEquals(listOf(EntryType.LINK), types)
        val discord = ServiceProfiles.typesFor("discord", EntryCategories.COMMS, "Webhook URL")
        assertEquals(listOf(EntryType.LINK), discord)
    }

    @Test
    fun vertexServiceAccountIsJson() {
        assertEquals(
            listOf(EntryType.JSON),
            ServiceProfiles.typesFor("gemini", EntryCategories.AI, "Vertex service account")
        )
    }

    @Test
    fun opencodeIssuesApiKeys() {
        assertEquals(listOf(EntryType.API), ServiceProfiles.typesFor("opencode", EntryCategories.AI, ""))
    }

    @Test
    fun apiOnlyProvidersHideTokenAndSecretTypes() {
        assertEquals(listOf(EntryType.API), ServiceProfiles.typesFor("deepseek", EntryCategories.AI, ""))
        assertEquals(listOf(EntryType.API), ServiceProfiles.typesFor("groq", EntryCategories.AI, ""))
    }

    @Test
    fun blankProviderUsesCommonSet() {
        val types = ServiceProfiles.typesFor("", EntryCategories.OTHER, "")
        assertEquals(ServiceProfiles.commonTypes, types)
        assertTrue(EntryType.TOKEN in types)
        assertFalse(EntryType.COLOR in types)
    }
}
