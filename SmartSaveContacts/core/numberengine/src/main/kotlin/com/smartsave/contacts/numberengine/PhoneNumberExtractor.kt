package com.smartsave.contacts.numberengine

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil

/**
 * Detects, validates and normalizes phone numbers found in free-form text.
 *
 * Deliberately casts a wide net with [ROUGH_CANDIDATE_REGEX] first, then leans on
 * libphonenumber (Google's own per-country metadata) to decide what's real. A naive
 * regex-only approach — what most competing "autosave contacts" apps appear to use —
 * either misses valid numbers in unusual formats or wrongly flags dates/prices/order
 * IDs as phone numbers. See desain-arsitektur-teknikal.md section 3.1.
 */
class PhoneNumberExtractor(
    private val defaultRegion: String = "ID",
) {
    private val phoneUtil = PhoneNumberUtil.getInstance()

    fun extract(
        text: String,
        sourceHint: CandidateSourceHint = CandidateSourceHint.PLAIN_TEXT,
        onDiagnostic: ((String) -> Unit)? = null,
    ): List<ExtractedCandidate> {
        if (text.isBlank()) return emptyList()

        val seenE164 = LinkedHashSet<String>()
        val results = mutableListOf<ExtractedCandidate>()
        var roughMatches = 0
        var tooFewDigits = 0
        var parseFailures = 0
        var rejectedImpossible = 0
        var rejectedLowConfidence = 0
        var duplicatesInBatch = 0

        for (match in ROUGH_CANDIDATE_REGEX.findAll(text)) {
            roughMatches++
            when (
                val outcome =
                    tryParse(match.value, sourceHint) {
                        when (it) {
                            RejectReason.TOO_FEW_DIGITS -> tooFewDigits++
                            RejectReason.PARSE_FAILURE -> parseFailures++
                            RejectReason.IMPOSSIBLE -> rejectedImpossible++
                            RejectReason.LOW_CONFIDENCE -> rejectedLowConfidence++
                        }
                    }
            ) {
                null -> continue
                else -> {
                    if (seenE164.add(outcome.e164)) {
                        results += outcome
                    } else {
                        duplicatesInBatch++
                    }
                }
            }
        }

        onDiagnostic?.invoke(
            "extract: roughMatches=$roughMatches tooFewDigits=$tooFewDigits parseFailures=$parseFailures " +
                "impossible=$rejectedImpossible lowConfidence=$rejectedLowConfidence " +
                "dupInBatch=$duplicatesInBatch accepted=${results.size}",
        )
        return results
    }

    private enum class RejectReason { TOO_FEW_DIGITS, PARSE_FAILURE, IMPOSSIBLE, LOW_CONFIDENCE }

    private fun tryParse(
        raw: String,
        sourceHint: CandidateSourceHint,
        onReject: (RejectReason) -> Unit = {},
    ): ExtractedCandidate? {
        val digitCount = raw.count { it.isDigit() }
        if (digitCount < MIN_SIGNIFICANT_DIGITS) {
            onReject(RejectReason.TOO_FEW_DIGITS)
            return null
        }

        val parsed =
            try {
                phoneUtil.parse(raw, defaultRegion)
            } catch (e: NumberParseException) {
                onReject(RejectReason.PARSE_FAILURE)
                return null
            }

        val isValid = phoneUtil.isValidNumber(parsed)
        val isPossible = phoneUtil.isPossibleNumber(parsed)
        if (!isValid && !isPossible) {
            onReject(RejectReason.IMPOSSIBLE)
            return null
        }

        val type = mapType(phoneUtil.getNumberType(parsed))
        val confidence = scoreConfidence(isValid, isPossible, type, sourceHint)
        if (confidence < MIN_CONFIDENCE_THRESHOLD) {
            onReject(RejectReason.LOW_CONFIDENCE)
            return null
        }

        return ExtractedCandidate(
            rawText = raw.trim(),
            e164 = phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164),
            nationalNumber = parsed.nationalNumber.toString(),
            countryCode = parsed.countryCode,
            numberType = type,
            confidence = confidence,
            isValid = isValid,
        )
    }

    private fun scoreConfidence(
        isValid: Boolean,
        isPossible: Boolean,
        type: PhoneNumberType,
        sourceHint: CandidateSourceHint,
    ): Int {
        var score = 0
        score += if (isValid) SCORE_VALID else if (isPossible) SCORE_POSSIBLE_ONLY else 0
        if (type == PhoneNumberType.MOBILE || type == PhoneNumberType.FIXED_LINE_OR_MOBILE) {
            score += SCORE_MOBILE_TYPE
        }
        if (sourceHint == CandidateSourceHint.NOTIFICATION_TITLE || sourceHint == CandidateSourceHint.ACCESSIBILITY_SCREEN) {
            // WhatsApp shows the raw number as the chat title / notification title
            // precisely when the sender isn't already saved — a strong "unsaved" signal.
            score += SCORE_NOTIFICATION_TITLE_HINT
        }
        return score.coerceIn(0, 100)
    }

    private fun mapType(libType: PhoneNumberUtil.PhoneNumberType): PhoneNumberType =
        when (libType) {
            PhoneNumberUtil.PhoneNumberType.MOBILE -> PhoneNumberType.MOBILE
            PhoneNumberUtil.PhoneNumberType.FIXED_LINE -> PhoneNumberType.FIXED_LINE
            PhoneNumberUtil.PhoneNumberType.FIXED_LINE_OR_MOBILE -> PhoneNumberType.FIXED_LINE_OR_MOBILE
            PhoneNumberUtil.PhoneNumberType.TOLL_FREE -> PhoneNumberType.TOLL_FREE
            PhoneNumberUtil.PhoneNumberType.PREMIUM_RATE -> PhoneNumberType.PREMIUM_RATE
            PhoneNumberUtil.PhoneNumberType.SHARED_COST -> PhoneNumberType.SHARED_COST
            PhoneNumberUtil.PhoneNumberType.VOIP -> PhoneNumberType.VOIP
            PhoneNumberUtil.PhoneNumberType.PERSONAL_NUMBER -> PhoneNumberType.PERSONAL_NUMBER
            PhoneNumberUtil.PhoneNumberType.PAGER -> PhoneNumberType.PAGER
            PhoneNumberUtil.PhoneNumberType.UAN -> PhoneNumberType.UAN
            PhoneNumberUtil.PhoneNumberType.VOICEMAIL -> PhoneNumberType.VOICEMAIL
            else -> PhoneNumberType.UNKNOWN
        }

    private companion object {
        // Note: the internal whitespace here is a literal space, NOT \s — \s also
        // matches newlines, and callers join separate on-screen text fragments
        // with "\n" (see WhatsAppAccessibilityService). Using \s let the regex
        // bridge two unrelated fragments (e.g. a number's tail + the next row's
        // timestamp) into one corrupted, unparseable "candidate", which silently
        // dropped most real numbers on-screen.
        val ROUGH_CANDIDATE_REGEX = Regex("""[+]?[\d][\d\- ().]{6,17}[\d]""")
        const val MIN_SIGNIFICANT_DIGITS = 7
        const val MIN_CONFIDENCE_THRESHOLD = 50
        const val SCORE_VALID = 60
        const val SCORE_POSSIBLE_ONLY = 25
        const val SCORE_MOBILE_TYPE = 20
        const val SCORE_NOTIFICATION_TITLE_HINT = 20
    }
}
