package com.smartsave.contacts.domain.naming

/** How to differentiate multiple contacts saved under the same custom prefix. */
enum class NameSuffixStyle {
    /** e.g. "Lead-7890" — last 4 digits of the number (original default). */
    LAST_DIGITS,

    /** e.g. "Client-001", "Client-002", ... */
    NUMBER,

    /** e.g. "Client-A", "Client-B", ... "Client-Z", "Client-AA", ... */
    LETTER,
}
