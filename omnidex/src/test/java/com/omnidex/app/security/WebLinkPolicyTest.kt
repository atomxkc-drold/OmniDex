package com.omnidex.app.security

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebLinkPolicyTest {
    @Test
    fun allowsHttpsOnly() {
        assertTrue(WebLinkPolicy.isAllowed("https://opencode.ai/docs"))
        assertTrue(WebLinkPolicy.isAllowed("HTTPS://example.com/path?q=1"))
        assertFalse(WebLinkPolicy.isAllowed("http://example.com"))
        assertFalse(WebLinkPolicy.isAllowed("file:///data/local.prop"))
        assertFalse(WebLinkPolicy.isAllowed("javascript:alert(1)"))
        assertFalse(WebLinkPolicy.isAllowed("not a url"))
    }
}
