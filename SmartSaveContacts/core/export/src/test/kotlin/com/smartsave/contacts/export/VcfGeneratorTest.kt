package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.numberengine.PhoneNumberType
import org.junit.Assert.assertTrue
import org.junit.Test

class VcfGeneratorTest {
    private fun sampleCandidate(suggestedName: String? = null) =
        ContactCandidate(
            id = "1",
            rawText = "081234567890",
            e164 = "+6281234567890",
            numberType = PhoneNumberType.MOBILE,
            suggestedName = suggestedName,
            source = CaptureSource.MANUAL_PASTE,
            confidence = 80,
            matchStatus = MatchStatus.NEW,
            capturedAt = 0L,
            status = CandidateStatus.PENDING,
        )

    @Test
    fun `generates valid vcard block with phone number`() {
        val vcf = VcfGenerator.generate(listOf(sampleCandidate()))

        assertTrue(vcf.contains("BEGIN:VCARD"))
        assertTrue(vcf.contains("VERSION:3.0"))
        assertTrue(vcf.contains("TEL;TYPE=CELL:+6281234567890"))
        assertTrue(vcf.contains("END:VCARD"))
    }

    @Test
    fun `uses suggested name when available`() {
        val vcf = VcfGenerator.generate(listOf(sampleCandidate(suggestedName = "Budi Marketing")))

        assertTrue(vcf.contains("FN:Budi Marketing"))
    }

    @Test
    fun `falls back to prefix plus last 4 digits when no name`() {
        val vcf = VcfGenerator.generate(listOf(sampleCandidate()), namePrefix = "Lead-")

        assertTrue(vcf.contains("FN:Lead-7890"))
    }
}
