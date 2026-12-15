package com.smartsave.contacts.domain.model

/** Aggregated numbers for the Statistics screen. */
data class CaptureStats(
    val total: Int,
    val byStatus: Map<CandidateStatus, Int>,
    val bySource: Map<CaptureSource, Int>,
    /** Captures per day for the last 7 days, oldest first. */
    val last7Days: List<DayCount>,
) {
    data class DayCount(
        val dayStartMillis: Long,
        val count: Int,
    )

    val saved: Int get() = byStatus[CandidateStatus.SAVED] ?: 0
    val pending: Int get() = byStatus[CandidateStatus.PENDING] ?: 0

    companion object {
        fun from(
            all: List<ContactCandidate>,
            todayStartMillis: Long,
            dayMillis: Long = 86_400_000L,
        ): CaptureStats {
            val days =
                (6 downTo 0).map { back ->
                    val start = todayStartMillis - back * dayMillis
                    DayCount(start, all.count { it.capturedAt >= start && it.capturedAt < start + dayMillis })
                }
            return CaptureStats(
                total = all.size,
                byStatus = all.groupingBy { it.status }.eachCount(),
                bySource = all.groupingBy { it.source }.eachCount(),
                last7Days = days,
            )
        }
    }
}
