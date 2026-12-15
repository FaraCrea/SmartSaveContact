package com.smartsave.contacts.data.repository

import com.smartsave.contacts.data.local.ContactCandidateDao
import com.smartsave.contacts.data.local.toDomain
import com.smartsave.contacts.data.local.toEntity
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ContactCandidateRepositoryImpl
    @Inject
    constructor(
        private val dao: ContactCandidateDao,
    ) : ContactCandidateRepository {
        override fun observeByStatus(status: CandidateStatus): Flow<List<ContactCandidate>> =
            dao.observeByStatus(status.name).map { entities -> entities.map { it.toDomain() } }

        override suspend fun upsertAll(candidates: List<ContactCandidate>) {
            dao.upsertAll(candidates.map { it.toEntity() })
        }

        override suspend fun updateStatus(
            id: String,
            status: CandidateStatus,
        ) {
            dao.updateStatus(id, status.name)
        }

        override suspend fun updateName(
            id: String,
            name: String?,
        ) {
            dao.updateName(id, name)
        }

        override suspend fun updateStatuses(
            ids: Collection<String>,
            status: CandidateStatus,
        ) {
            ids.chunked(500).forEach { dao.updateStatuses(it, status.name) }
        }

        override suspend fun delete(id: String) {
            dao.delete(id)
        }

        override fun observeAll(): Flow<List<ContactCandidate>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

        override suspend fun getAllKnownE164s(): List<String> = dao.getAllKnownE164s()

        override suspend fun deleteAll() {
            dao.deleteAll()
        }
    }
