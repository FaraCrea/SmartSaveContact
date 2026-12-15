package com.smartsave.contacts.domain.tagging

/**
 * Rule-based (keyword) classifier for v1 — deliberately NOT wired to Gemini
 * Nano/ML Kit GenAI yet. Those on-device GenAI APIs are still beta and, more
 * importantly, require AICore hardware support we can't verify on an emulator
 * or most current devices. Shipping a real, testable heuristic now beats
 * wiring an unverifiable "AI" call — the interface below is intentionally
 * the seam to swap in a GenAI-backed implementation later without touching
 * callers. See fitur-diferensiasi-riset-lanjutan.md section A.
 */
class CandidateTagger {
    fun classify(surroundingText: String): CandidateTag {
        val lower = surroundingText.lowercase()

        val leadScore = LEAD_KEYWORDS.count { lower.contains(it) }
        val customerScore = CUSTOMER_KEYWORDS.count { lower.contains(it) }
        val personalScore = PERSONAL_KEYWORDS.count { lower.contains(it) }

        val maxScore = maxOf(leadScore, customerScore, personalScore)
        if (maxScore == 0) return CandidateTag.UNKNOWN

        return when (maxScore) {
            leadScore -> CandidateTag.LEAD
            customerScore -> CandidateTag.CUSTOMER
            else -> CandidateTag.PERSONAL
        }
    }

    private companion object {
        val LEAD_KEYWORDS =
            listOf(
                "harga", "berapa", "minat", "mau beli", "order", "pesan", "pesen",
                "tersedia", "stok", "ready", "cod", "diskon", "promo", "nego",
            )
        val CUSTOMER_KEYWORDS =
            listOf(
                "terima kasih", "makasih", "thanks", "sudah sampai", "puas",
                "komplain", "retur", "garansi", "recommended", "rekomendasi",
                "sudah bayar", "sudah transfer",
            )
        val PERSONAL_KEYWORDS =
            listOf(
                "kangen", "apa kabar", "lagi apa", "santai", "liburan", "keluarga",
                "kumpul", "nongkrong",
            )
    }
}
