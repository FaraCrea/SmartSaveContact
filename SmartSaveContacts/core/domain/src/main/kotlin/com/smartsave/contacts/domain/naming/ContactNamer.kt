package com.smartsave.contacts.domain.naming

/**
 * Builds a display name for a saved contact — whether saving 1 or hundreds at
 * once. If the candidate already has a real suggested name, that wins; only
 * numbers with no name get `prefix + suffix`, where suffix distinguishes each
 * one within the same save/export batch.
 */
object ContactNamer {
    fun buildName(
        prefix: String,
        style: NameSuffixStyle,
        indexInBatch: Int,
        totalInBatch: Int,
        e164: String,
        suggestedName: String?,
    ): String {
        if (!suggestedName.isNullOrBlank()) return suggestedName

        val suffix =
            when (style) {
                NameSuffixStyle.LAST_DIGITS -> e164.takeLast(LAST_DIGITS_COUNT)
                NameSuffixStyle.NUMBER -> numberSuffix(indexInBatch, totalInBatch)
                NameSuffixStyle.LETTER -> letterSuffix(indexInBatch)
            }
        return "$prefix$suffix"
    }

    private fun numberSuffix(
        indexInBatch: Int,
        totalInBatch: Int,
    ): String {
        val width = maxOf(MIN_NUMBER_WIDTH, totalInBatch.toString().length)
        return (indexInBatch + 1).toString().padStart(width, '0')
    }

    /** 0->A, 1->B, ..., 25->Z, 26->AA, 27->AB, ... (spreadsheet-column style). */
    private fun letterSuffix(indexInBatch: Int): String {
        var n = indexInBatch
        val sb = StringBuilder()
        do {
            sb.insert(0, 'A' + (n % LETTER_COUNT))
            n = n / LETTER_COUNT - 1
        } while (n >= 0)
        return sb.toString()
    }

    private const val LAST_DIGITS_COUNT = 4
    private const val MIN_NUMBER_WIDTH = 2
    private const val LETTER_COUNT = 26
}
