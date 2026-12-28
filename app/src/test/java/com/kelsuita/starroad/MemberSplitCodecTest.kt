package com.kelsuita.starroad

import com.kelsuita.starroad.domain.MemberSplitCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberSplitCodecTest {
    @Test
    fun parsesJsonAndLegacyForms() {
        assertEquals(
            listOf(1L to 1234L),
            MemberSplitCodec.parseCents("""{"data":[{"memberId":1,"amount":12.34}]}"""),
        )
        assertEquals(
            listOf(3L to 500L, 12L to 250L),
            MemberSplitCodec.parseCents("""[{"memberId":3,"amount":5},{"memberId":12,"amount":2.5}]"""),
        )
        assertEquals(listOf(7L to 880L), MemberSplitCodec.parseCents("7:8.80"))
        assertTrue(MemberSplitCodec.containsMember("7:8.80", 7L))
        assertFalse(MemberSplitCodec.containsMember("""{"data":[{"memberId":12,"amount":1}]}""", 1L))
    }

    @Test
    fun remapsExactIdsAndDropsUnmappedMembers() {
        val raw = """{"data":[{"memberId":1,"amount":10.00},{"memberId":12,"amount":5.00}]}"""
        val remapped = MemberSplitCodec.remap(raw, mapOf(12L to 99L)) { cents -> cents * 2 }
        assertEquals(listOf(99L to 1000L), MemberSplitCodec.parseCents(remapped))
        assertNull(MemberSplitCodec.remap(raw, emptyMap()))
        assertEquals("8:12.50", MemberSplitCodec.remap("5:12.50", mapOf(5L to 8L)))
    }

    @Test
    fun encodesMultiAndSingle() {
        val multi = MemberSplitCodec.encodeMulti(listOf(2L to 333L, 4L to 667L))
        assertEquals(listOf(2L to 333L, 4L to 667L), MemberSplitCodec.parseCents(multi))
        val single = MemberSplitCodec.encodeSingle(5L, 1234L)
        assertEquals(listOf(5L to 1234L), MemberSplitCodec.parseCents(single))
    }
}
