package com.omnidex.app.domain

import java.util.UUID

/** In-memory description of a time-limited clipboard hand-off. */
data class SessionToken(
    val id: String = UUID.randomUUID().toString(),
    val scopeLabel: String,
    val targetPackage: String? = null,
    val entryIds: List<Long>,
    val expiresAt: Long,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isExpired(): Boolean = System.currentTimeMillis() >= expiresAt
}
