package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.numberengine.PhoneNumberType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {
    private val sample =
        ContactCandidate(
            id = "a1",
            rawText = "0812-3456-7890",
            e164 = "+6281234567890",
            numberType = PhoneNumberType.MOBILE,
            suggestedName = "Budi \"Bos\"",
            source = CaptureSource.ACCESSIBILITY,
            confidence = 90,
            matchStatus = MatchStatus.LIKELY_DUPLICATE,
            capturedAt = 1_700_000_000_000L,
            status = CandidateStatus.SAVED,
            tag = CandidateTag.CUSTOMER,
        )

    @Test
    fun `round trip keeps every field`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(listOf(sample, sample.copy(id = "a2", suggestedName = null))))!!

        assertEquals(sample, decoded[0])
        assertNull(decoded[1].suggestedName)
    }

    @Test
    fun `unknown enum values fall back instead of failing`() {
        val json = BackupCodec.encode(listOf(sample)).replace("ACCESSIBILITY", "FUTURE_SOURCE")

        assertEquals(CaptureSource.MANUAL_PASTE, BackupCodec.decode(json)!!.single().source)
    }

    @Test
    fun `rejects files that are not a backup`() {
        assertNull(BackupCodec.decode("not json"))
        assertNull(BackupCodec.decode("{\"format\":\"other\",\"items\":[]}"))
    }
}
