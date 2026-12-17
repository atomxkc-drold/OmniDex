package com.omnidex.app.data

import java.io.ByteArrayInputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SafeFileCopyTest {
    @Test
    fun copiesWithinLimit() {
        val target = File.createTempFile("omnidex-copy", ".bin")
        try {
            assertTrue(SafeFileCopy.copy(ByteArrayInputStream("hello".toByteArray()), target, 10))
            assertEquals("hello", target.readText())
        } finally {
            target.delete()
        }
    }

    @Test
    fun rejectsOversizeAndRemovesPartialFile() {
        val target = File.createTempFile("omnidex-copy", ".bin")
        try {
            assertFalse(SafeFileCopy.copy(ByteArrayInputStream(ByteArray(64)), target, 8))
            assertFalse(target.exists() && target.length() > 0)
        } finally {
            target.delete()
        }
    }

    @Test
    fun rejectsOversizeText() {
        assertNull(SafeFileCopy.readText(ByteArrayInputStream(ByteArray(32)), 8))
    }
}
