package com.smartsave.contacts.domain.naming

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactNamerTest {
    @Test
    fun `uses suggested name when present regardless of style`() {
        val name =
            ContactNamer.buildName(
                prefix = "Client-",
                style = NameSuffixStyle.NUMBER,
                indexInBatch = 0,
                totalInBatch = 5,
                e164 = "+6281234567890",
                suggestedName = "Budi Toko Jaya",
            )
        assertEquals("Budi Toko Jaya", name)
    }

    @Test
    fun `LAST_DIGITS style matches original default behavior`() {
        val name =
            ContactNamer.buildName("Lead-", NameSuffixStyle.LAST_DIGITS, 0, 1, "+6281234567890", null)
        assertEquals("Lead-7890", name)
    }

    @Test
    fun `NUMBER style pads based on batch size`() {
        val first = ContactNamer.buildName("Client-", NameSuffixStyle.NUMBER, 0, 150, "+6281111111111", null)
        val last = ContactNamer.buildName("Client-", NameSuffixStyle.NUMBER, 149, 150, "+6282222222222", null)
        assertEquals("Client-001", first)
        assertEquals("Client-150", last)
    }

    @Test
    fun `NUMBER style uses minimum 2-digit width for small batches`() {
        val name = ContactNamer.buildName("Client-", NameSuffixStyle.NUMBER, 2, 3, "+6281111111111", null)
        assertEquals("Client-03", name)
    }

    @Test
    fun `LETTER style cycles A to Z then AA onward`() {
        assertEquals("Client-A", ContactNamer.buildName("Client-", NameSuffixStyle.LETTER, 0, 30, "+62811", null))
        assertEquals("Client-Z", ContactNamer.buildName("Client-", NameSuffixStyle.LETTER, 25, 30, "+62811", null))
        assertEquals("Client-AA", ContactNamer.buildName("Client-", NameSuffixStyle.LETTER, 26, 30, "+62811", null))
        assertEquals("Client-AB", ContactNamer.buildName("Client-", NameSuffixStyle.LETTER, 27, 30, "+62811", null))
    }
}
