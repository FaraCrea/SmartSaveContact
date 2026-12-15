package com.smartsave.contacts.numberengine

/**
 * Result of running [PhoneNumberExtractor] over a piece of text.
 */
data class ExtractedCandidate(
    val rawText: String,
    val e164: String,
    val nationalNumber: String,
    val countryCode: Int,
    val numberType: PhoneNumberType,
    val confidence: Int,
    val isValid: Boolean,
)

enum class PhoneNumberType {
    MOBILE,
    FIXED_LINE,
    FIXED_LINE_OR_MOBILE,
    TOLL_FREE,
    PREMIUM_RATE,
    SHARED_COST,
    VOIP,
    PERSONAL_NUMBER,
    PAGER,
    UAN,
    VOICEMAIL,
    UNKNOWN,
}

/**
 * Where the raw text being scanned came from. Feeds into confidence scoring —
 * e.g. WhatsApp puts the raw phone number as the notification title only when
 * the sender is NOT already saved, which is a strong "this is what we want" signal.
 */
enum class CandidateSourceHint {
    PLAIN_TEXT,
    NOTIFICATION_TITLE,
    OCR_IMAGE,
    CALL_LOG,
    ACCESSIBILITY_SCREEN,
}
