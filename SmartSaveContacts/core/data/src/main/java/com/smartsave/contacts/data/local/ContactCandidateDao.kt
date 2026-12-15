package com.smartsave.contacts.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactCandidateDao {
    @Query("SELECT * FROM contact_candidates WHERE status = :status ORDER BY capturedAt DESC")
    fun observeByStatus(status: String): Flow<List<ContactCandidateEntity>>

    // IGNORE (not REPLACE): every candidate gets a fresh random id, so REPLACE
    // never actually collided on id — the unique index on e164 is what makes
    // this reject a second row for a number already staged, atomically, even
    // if two capture sources race to insert it at the same time.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun upsertAll(entities: List<ContactCandidateEntity>)

    @Query("SELECT * FROM contact_candidates ORDER BY capturedAt DESC")
    fun observeAll(): Flow<List<ContactCandidateEntity>>

    @Query("UPDATE contact_candidates SET status = :status WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: String,
    )

    @Query("UPDATE contact_candidates SET suggestedName = :name WHERE id = :id")
    suspend fun updateName(
        id: String,
        name: String?,
    )

    @Query("UPDATE contact_candidates SET status = :status WHERE id IN (:ids)")
    suspend fun updateStatuses(
        ids: List<String>,
        status: String,
    )

    @Query("DELETE FROM contact_candidates WHERE id = :id")
    suspend fun delete(id: String)

    /** Every number already known locally, regardless of status — used to skip
     * re-capturing a number the scanner has already seen (e.g. scrolling back
     * and forth over the same WhatsApp chats). */
    @Query("SELECT DISTINCT e164 FROM contact_candidates")
    suspend fun getAllKnownE164s(): List<String>

    @Query("DELETE FROM contact_candidates")
    suspend fun deleteAll()
}
