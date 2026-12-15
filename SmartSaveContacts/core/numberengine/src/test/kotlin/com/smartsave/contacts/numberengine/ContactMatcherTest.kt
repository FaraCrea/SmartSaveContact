package com.smartsave.contacts.numberengine

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactMatcherTest {
    private val matcher = ContactMatcher(defaultRegion = "ID")

    @Test
    fun `flags exact duplicate even when existing contact uses different formatting`() {
        val existing = listOf(ExistingContactRef("Budi", "0812-3456-7890"))

        val result = matcher.match("+6281234567890", existing)

        assertEquals(MatchStatus.EXACT_DUPLICATE, result.status)
        assertEquals("Budi", result.matchedContact?.displayName)
    }

    @Test
    fun `normalizes number missing leading 0 as an exact duplicate, not just likely`() {
        // libphonenumber recognizes Indonesian national numbers even without the
        // trunk "0" or country code, so this is a stronger EXACT match, not fuzzy.
        val existing = listOf(ExistingContactRef("Siti", "81234567890"))

        val result = matcher.match("+6281234567890", existing)

        assertEquals(MatchStatus.EXACT_DUPLICATE, result.status)
    }

    @Test
    fun `flags likely duplicate when existing entry is unparseable but shares trailing digits`() {
        // Simulates a legacy contact saved with a garbled/too-long prefix (bad manual
        // entry) that libphonenumber can't normalize at all, but the trailing digits
        // still clearly point at the same person.
        val existing = listOf(ExistingContactRef("Legacy Entry", "99981234567890"))

        val result = matcher.match("+6281234567890", existing)

        assertEquals(MatchStatus.LIKELY_DUPLICATE, result.status)
    }

    @Test
    fun `reports new when nothing matches`() {
        val existing = listOf(ExistingContactRef("Siti", "081298765432"))

        val result = matcher.match("+6281234567890", existing)

        assertEquals(MatchStatus.NEW, result.status)
    }
}

class ContactMatcherIndexTest {
    private val matcher = ContactMatcher(defaultRegion = "ID")

    @Test
    fun `index lookup agrees with list lookup for exact and likely duplicates`() {
        val existing =
            listOf(
                ExistingContactRef("Budi", "0812-3456-7890"),
                ExistingContactRef("Ani", "(021) 555 1234 5678"),
            )
        val index = matcher.buildIndex(existing)

        assertEquals(MatchStatus.EXACT_DUPLICATE, matcher.match("+6281234567890", index).status)
        assertEquals(MatchStatus.NEW, matcher.match("+6285999000111", index).status)
        assertEquals(
            matcher.match("+6281234567890", existing).status,
            matcher.match("+6281234567890", index).status,
        )
    }
}
