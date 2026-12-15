package com.smartsave.contacts.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Unique index on e164 makes dedup atomic at the database engine level — the
// app-level "already known?" pre-check in ExtractAndStageCandidatesUseCase is
// only an optimization now, not the actual safety net. It's still needed: the
// NotificationListener and the Accessibility live-scan run as two independent
// services and can both observe the same brand-new number at nearly the same
// moment, racing each other; without a DB-level constraint both would pass the
// app-level check before either had committed its insert, producing two rows
// for one number.
@Entity(tableName = "contact_candidates", indices = [Index(value = ["e164"], unique = true)])
data class ContactCandidateEntity(
    @PrimaryKey val id: String,
    val rawText: String,
    val e164: String,
    val numberType: String,
    val suggestedName: String?,
    val source: String,
    val confidence: Int,
    val matchStatus: String,
    val capturedAt: Long,
    val status: String,
    val tag: String = "UNKNOWN",
)
