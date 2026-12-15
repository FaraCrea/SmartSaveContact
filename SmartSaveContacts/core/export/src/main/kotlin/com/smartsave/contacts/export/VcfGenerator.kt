package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.naming.ContactNamer
import com.smartsave.contacts.domain.naming.NameSuffixStyle

/**
 * Generates vCard 3.0 text — the same format both Android and iOS Contacts
 * apps import natively. See desain-arsitektur-teknikal.md section 3.6.
 */
object VcfGenerator {
    fun generate(
        candidates: List<ContactCandidate>,
        namePrefix: String = "Lead-",
        suffixStyle: NameSuffixStyle = NameSuffixStyle.LAST_DIGITS,
        label: String? = null,
    ): String =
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
                buildVCard(candidate, name, label)
            }.joinToString(separator = "\r\n")

    private fun buildVCard(
        candidate: ContactCandidate,
        name: String,
        label: String?,
    ): String =
        buildString {
            append("BEGIN:VCARD\r\n")
            append("VERSION:3.0\r\n")
            append("N:;").append(escape(name)).append(";;;\r\n")
            append("FN:").append(escape(name)).append("\r\n")
            append("TEL;TYPE=CELL:").append(candidate.e164).append("\r\n")
            if (!label.isNullOrBlank()) append("CATEGORIES:").append(escape(label)).append("\r\n")
            append("END:VCARD\r\n")
        }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace(",", "\\,")
            .replace(";", "\\;")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
}
