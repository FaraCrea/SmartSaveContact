package com.smartsave.contacts.numberengine

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil

enum class MatchStatus { NEW, LIKELY_DUPLICATE, EXACT_DUPLICATE }

data class ExistingContactRef(
    val displayName: String,
    val rawNumber: String,
)

data class MatchResult(
    val status: MatchStatus,
    val matchedContact: ExistingContactRef? = null,
)

/**
 * Decides whether a freshly-extracted number is genuinely new, or already
 * exists in the user's contacts under a different formatting. See
 * desain-arsitektur-teknikal.md section 3.2.
 */
class ContactMatcher(
    private val defaultRegion: String = "ID",
) {
    private val phoneUtil = PhoneNumberUtil.getInstance()

    /**
     * Pre-normalized lookup over the device's contacts. Build once per batch with
     * [buildIndex] and reuse for every candidate — parsing every contact again per
     * candidate made bulk matching O(candidates x contacts) libphonenumber parses.
     */
    class ContactIndex internal constructor(
        internal val byE164: Map<String, ExistingContactRef>,
        internal val bySuffix: Map<String, ExistingContactRef>,
    )

    fun buildIndex(existingContacts: List<ExistingContactRef>): ContactIndex {
        val byE164 = HashMap<String, ExistingContactRef>(existingContacts.size)
        val bySuffix = HashMap<String, ExistingContactRef>(existingContacts.size)
        for (existing in existingContacts) {
            normalizeOrNull(existing.rawNumber)?.let { byE164.putIfAbsent(it, existing) }
            val digits = existing.rawNumber.filter { it.isDigit() }
            if (digits.length >= SUFFIX_LENGTH) bySuffix.putIfAbsent(digits.takeLast(SUFFIX_LENGTH), existing)
        }
        return ContactIndex(byE164, bySuffix)
    }

    fun match(
        candidateE164: String,
        index: ContactIndex,
    ): MatchResult {
        index.byE164[candidateE164]?.let { return MatchResult(MatchStatus.EXACT_DUPLICATE, it) }
        index.bySuffix[candidateE164.takeLast(SUFFIX_LENGTH)]?.let {
            return MatchResult(MatchStatus.LIKELY_DUPLICATE, it)
        }
        return MatchResult(MatchStatus.NEW)
    }

    fun match(
        candidateE164: String,
        existingContacts: List<ExistingContactRef>,
    ): MatchResult = match(candidateE164, buildIndex(existingContacts))

    private fun normalizeOrNull(raw: String): String? =
        try {
            val parsed = phoneUtil.parse(raw, defaultRegion)
            phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
        } catch (e: NumberParseException) {
            null
        }

    private companion object {
        const val SUFFIX_LENGTH = 8
    }
}
