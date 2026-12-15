package com.smartsave.contacts.domain.model

import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.numberengine.PhoneNumberType

enum class CaptureSource {
    MANUAL_PASTE,
    SHARE_INTENT,
    OCR_IMAGE,
    CALL_LOG,
    NOTIFICATION,
    ACCESSIBILITY,
    CHROME_EXTENSION,
}

enum class CandidateStatus {
    PENDING,
    SAVED,
    DISMISSED,
    EXPORTED,
}

enum class MatchStatus {
    NEW,
    LIKELY_DUPLICATE,
    EXACT_DUPLICATE,
}

/**
 * The central aggregate of the app: a phone number the engine found somewhere,
 * enriched with everything needed to show it in a review list and act on it.
 */
data class ContactCandidate(
    val id: String,
    val rawText: String,
    val e164: String,
    val numberType: PhoneNumberType,
    val suggestedName: String?,
    val source: CaptureSource,
    val confidence: Int,
    val matchStatus: MatchStatus,
    val capturedAt: Long,
    val status: CandidateStatus,
    val tag: CandidateTag = CandidateTag.UNKNOWN,
)
