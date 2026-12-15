package com.smartsave.contacts.numberengine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberExtractorTest {
    private val extractor = PhoneNumberExtractor(defaultRegion = "ID")

    @Test
    fun `detects Indonesian mobile number in local 08xx format`() {
        val result = extractor.extract("Halo kak, WA saya 081234567890 ya")

        assertEquals(1, result.size)
        assertEquals("+6281234567890", result[0].e164)
        assertEquals(PhoneNumberType.MOBILE, result[0].numberType)
    }

    @Test
    fun `detects Indonesian mobile number with plus prefix and dashes`() {
        val result = extractor.extract("Contact: +62 812-3456-7890")

        assertEquals(1, result.size)
        assertEquals("+6281234567890", result[0].e164)
    }

    @Test
    fun `detects Indonesian mobile number written with leading 62 no plus`() {
        val result = extractor.extract("62812-3456-7890 nomor baru")

        assertEquals(1, result.size)
        assertEquals("+6281234567890", result[0].e164)
    }

    @Test
    fun `detects foreign number when country code is explicit`() {
        val result = extractor.extract("Reach us at +91 74002 12304")

        assertEquals(1, result.size)
        assertEquals("+917400212304", result[0].e164)
    }

    @Test
    fun `ignores a date that looks numeric`() {
        val result = extractor.extract("Meeting tanggal 21-07-2026 ya")

        assertTrue(result.isEmpty())
    }

    @Test
    fun `ignores blank text`() {
        assertTrue(extractor.extract("").isEmpty())
        assertTrue(extractor.extract("   ").isEmpty())
    }

    @Test
    fun `deduplicates same number mentioned twice in the same text`() {
        val result = extractor.extract("Nomor gw 081234567890, sekali lagi 081234567890 ya biar jelas")

        assertEquals(1, result.size)
    }

    @Test
    fun `extracts multiple distinct numbers from one block of text`() {
        val result =
            extractor.extract(
                "Sales: 081234567890, Support: 081298765432",
            )

        assertEquals(2, result.size)
        val e164s = result.map { it.e164 }.toSet()
        assertTrue("+6281234567890" in e164s)
        assertTrue("+6281298765432" in e164s)
    }

    @Test
    fun `notification title source hint boosts confidence`() {
        val fromPlainText = extractor.extract("081234567890", CandidateSourceHint.PLAIN_TEXT).first()
        val fromNotificationTitle =
            extractor.extract("081234567890", CandidateSourceHint.NOTIFICATION_TITLE).first()

        assertTrue(fromNotificationTitle.confidence > fromPlainText.confidence)
    }
}
