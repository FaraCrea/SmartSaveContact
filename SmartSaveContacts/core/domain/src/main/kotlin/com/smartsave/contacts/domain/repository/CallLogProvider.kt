package com.smartsave.contacts.domain.repository

/**
 * Reads recent call log entries. Opt-in, user-triggered only (Phase 1) — see
 * desain-arsitektur-teknikal.md section 1. Never polled in the background.
 */
interface CallLogProvider {
    suspend fun getRecentCalls(limit: Int = 100): List<CallLogEntry>
}

data class CallLogEntry(
    val rawNumber: String,
    val cachedDisplayName: String?,
    val timestamp: Long,
)
