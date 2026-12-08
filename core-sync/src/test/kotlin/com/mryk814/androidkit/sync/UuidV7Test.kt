package com.mryk814.androidkit.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidV7Test {

    @Test
    fun generatesValidRfc9562UuidV7Format() {
        val now = 1_796_700_000_123L
        val uuid = UuidV7.generate(now)
        val regex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        assertTrue("Unexpected UUIDv7 format: $uuid", regex.matches(uuid))
        assertEquals(now, UuidV7.timestampMillis(uuid))
    }

    @Test
    fun preservesLexicographicalOrderAcrossTimestamps() {
        val earlier = UuidV7.generate(1_796_700_000_000L)
        val later = UuidV7.generate(1_796_700_000_500L)
        assertTrue(earlier < later)
    }

    @Test
    fun returnsNullForNonV7OrMalformedUuid() {
        assertNull(UuidV7.timestampMillis("not-a-uuid"))
        assertNull(UuidV7.timestampMillis("550e8400-e29b-41d4-a716-446655440000")) // v4
    }
}
