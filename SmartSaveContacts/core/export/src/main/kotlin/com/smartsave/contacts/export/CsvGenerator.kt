package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.naming.ContactNamer
import com.smartsave.contacts.domain.naming.NameSuffixStyle

object CsvGenerator {
    private const val HEADER = "Name,Phone,Source,Confidence,CapturedAt"

    fun generate(
        candidates: List<ContactCandidate>,
        namePrefix: String = "Lead-",
        suffixStyle: NameSuffixStyle = NameSuffixStyle.LAST_DIGITS,
    ): String {
        val rows =
            candidates
                .mapIndexed { index, candidate ->
                    val name =
                        ContactNamer.buildName(
                            prefix = namePrefix,
                            style = suffixStyle,
                            indexInBatch = index,
                            totalInBatch = candidates.size,
                            e164 = candidate.e164,
                            suggestedName = candidate.suggestedName,
                        )
                    listOf(
                        escape(name),
                        candidate.e164,
                        candidate.source.name,
                        candidate.confidence.toString(),
                        candidate.capturedAt.toString(),
                    ).joinToString(",")
                }.joinToString(separator = "\r\n")
        return "$HEADER\r\n$rows"
    }

    // Names can now be typed by the user, so guard against spreadsheet formula
    // injection: a cell starting with = + - @ would be executed when the CSV is
    // opened in Excel/Sheets.
    private fun escape(value: String): String {
        val safe = if (value.firstOrNull() in FORMULA_PREFIXES) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + safe.replace("\"", "\"\"") + "\""
        } else {
            safe
        }
    }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@')
}
