package com.smartsave.contacts.domain.repository

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.ContactCandidate
import kotlinx.coroutines.flow.Flow

interface ContactCandidateRepository {
    fun observeByStatus(status: CandidateStatus): Flow<List<ContactCandidate>>

    suspend fun upsertAll(candidates: List<ContactCandidate>)

    suspend fun updateStatus(
        id: String,
        status: CandidateStatus,
    )

    suspend fun updateName(
        id: String,
        name: String?,
    )

    suspend fun updateStatuses(
        ids: Collection<String>,
        status: CandidateStatus,
    )

    suspend fun delete(id: String)

    fun observeAll(): Flow<List<ContactCandidate>>

    suspend fun getAllKnownE164s(): List<String>

    suspend fun deleteAll()
}

/** Read-only access to the device's existing contacts, used for dedup matching. */
interface DeviceContactsProvider {
    suspend fun getAllPhoneNumbers(): List<DeviceContact>
}

data class DeviceContact(
    val displayName: String,
    val rawNumber: String,
)
