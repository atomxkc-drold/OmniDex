package com.omnidex.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class VaultSortTest {
    @Test
    fun recentUsesLastCopiedThenUpdated() {
        val neverCopied = VaultEntry(id = 1, updatedAt = 300, lastCopiedAt = null)
        val copiedOld = VaultEntry(id = 2, updatedAt = 100, lastCopiedAt = 200)
        val copiedNew = VaultEntry(id = 3, updatedAt = 50, lastCopiedAt = 500)
        assertEquals(listOf(3L, 1L, 2L), VaultSort.recent(listOf(neverCopied, copiedOld, copiedNew)).map { it.id })
    }

    @Test
    fun pinnedKeepsFavouritesFirst() {
        val recent = VaultEntry(id = 1, updatedAt = 900, favorite = false)
        val olderFavourite = VaultEntry(id = 2, updatedAt = 100, favorite = true)
        assertEquals(listOf(2L, 1L), VaultSort.pinned(listOf(recent, olderFavourite)).map { it.id })
    }
}
