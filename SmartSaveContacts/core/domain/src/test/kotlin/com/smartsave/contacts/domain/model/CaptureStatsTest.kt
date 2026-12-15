package com.smartsave.contacts.domain.model

import com.smartsave.contacts.numberengine.PhoneNumberType
import org.junit.Assert.assertEquals
import org.junit.Test

class CaptureStatsTest {
    private val day = 86_400_000L
    private val today = 10 * day

    private fun candidate(
        capturedAt: Long,
        status: CandidateStatus,
        source: CaptureSource = CaptureSource.MANUAL_PASTE,
    ) = ContactCandidate(
        id = capturedAt.toString() + status.name,
        rawText = "x",
        e164 = "+628100$capturedAt",
        numberType = PhoneNumberType.MOBILE,
        suggestedName = null,
        source = source,
        confidence = 90,
        matchStatus = MatchStatus.NEW,
        capturedAt = capturedAt,
        status = status,
    )

    @Test
    fun `buckets captures into the last 7 days oldest first`() {
        val all =
            listOf(
                candidate(today + 1, CandidateStatus.PENDING),
                candidate(today + 2, CandidateStatus.SAVED),
                candidate(today - day + 5, CandidateStatus.SAVED, CaptureSource.ACCESSIBILITY),
                candidate(today - 30 * day, CandidateStatus.DISMISSED),
            )

        val stats = CaptureStats.from(all, today, day)

        assertEquals(4, stats.total)
        assertEquals(7, stats.last7Days.size)
        assertEquals(2, stats.last7Days.last().count)
        assertEquals(1, stats.last7Days[5].count)
        assertEquals(2, stats.saved)
        assertEquals(1, stats.pending)
        assertEquals(1, stats.bySource[CaptureSource.ACCESSIBILITY])
    }
}
