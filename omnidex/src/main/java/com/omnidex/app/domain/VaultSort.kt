package com.omnidex.app.domain

/** Pure vault ordering shared by the UI and unit tests. */
object VaultSort {
    fun recent(entries: List<VaultEntry>): List<VaultEntry> =
        entries.sortedByDescending { it.lastCopiedAt ?: it.updatedAt }

    fun pinned(entries: List<VaultEntry>): List<VaultEntry> =
        entries.sortedWith(
            compareByDescending<VaultEntry> { it.favorite }.thenByDescending { it.updatedAt }
        )
}
