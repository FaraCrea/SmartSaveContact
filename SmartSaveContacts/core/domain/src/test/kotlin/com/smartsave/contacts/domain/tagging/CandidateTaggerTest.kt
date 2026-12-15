package com.smartsave.contacts.domain.tagging

import org.junit.Assert.assertEquals
import org.junit.Test

class CandidateTaggerTest {
    private val tagger = CandidateTagger()

    @Test
    fun `classifies as LEAD when price and order keywords present`() {
        val tag = tagger.classify("Halo kak, harga produk ini berapa ya? Kalau ready mau order")
        assertEquals(CandidateTag.LEAD, tag)
    }

    @Test
    fun `classifies as CUSTOMER when thank you and delivery keywords present`() {
        val tag = tagger.classify("Makasih kak barangnya sudah sampai, puas banget")
        assertEquals(CandidateTag.CUSTOMER, tag)
    }

    @Test
    fun `classifies as PERSONAL for casual chat`() {
        val tag = tagger.classify("Woy apa kabar, kangen nih udah lama gak kumpul")
        assertEquals(CandidateTag.PERSONAL, tag)
    }

    @Test
    fun `classifies as UNKNOWN when no keyword matches`() {
        val tag = tagger.classify("081234567890")
        assertEquals(CandidateTag.UNKNOWN, tag)
    }
}
