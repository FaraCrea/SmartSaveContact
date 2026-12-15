package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.numberengine.PhoneNumberType
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvGeneratorTest {
    private fun candidate(name: String?) =
        ContactCandidate(
            id = "1",
            rawText = "x",
            e164 = "+6281234567890",
            numberType = PhoneNumberType.MOBILE,
            suggestedName = name,
            source = CaptureSource.MANUAL_PASTE,
            confidence = 90,
            matchStatus = MatchStatus.NEW,
            capturedAt = 0L,
            status = CandidateStatus.PENDING,
        )

    @Test
    fun `neutralizes spreadsheet formula in names`() {
        val csv = CsvGenerator.generate(listOf(candidate("=HYPERLINK(\"x\")")))
        assertTrue(csv.contains("\"'=HYPERLINK(\"\"x\"\")\""))
    }

    @Test
    fun `quotes names containing newlines`() {
        val csv = CsvGenerator.generate(listOf(candidate("A\nB")))
        assertTrue(csv.contains("\"A\nB\""))
    }
}
