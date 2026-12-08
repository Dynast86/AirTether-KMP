package com.dynast.airtether.ui.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageBitmapCacheTest {

    @Test
    fun evictsLeastRecentlyUsedEntriesWhenByteBudgetExceeded() {
        val cache = LruByteCache<String, ByteArray>(
            maxBytes = 100L,
            sizeOf = { it.size.toLong() },
        )

        cache.put("a", ByteArray(40))
        cache.put("b", ByteArray(40))
        assertEquals(80L, cache.usedBytes)

        // Touch "a" so "b" becomes least recently used
        cache.get("a")

        // Adding 40 bytes pushes total to 120 > 100 -> "b" must be evicted, "a" & "c" remain
        cache.put("c", ByteArray(40))
        assertNull(cache.get("b"))
        assertEquals(40, cache.get("a")?.size)
        assertEquals(40, cache.get("c")?.size)
        assertEquals(80L, cache.usedBytes)
    }

    @Test
    fun skipsOversizedEntryAndSupportsRemoveIf() {
        val cache = LruByteCache<String, ByteArray>(
            maxBytes = 50L,
            sizeOf = { it.size.toLong() },
        )

        cache.put("huge", ByteArray(100))
        assertEquals(0, cache.size)
        assertEquals(0L, cache.usedBytes)

        cache.put("photo1:256", ByteArray(20))
        cache.put("photo1:2048", ByteArray(20))
        cache.put("photo2:256", ByteArray(10))
        assertEquals(50L, cache.usedBytes)

        cache.removeIf { it.startsWith("photo1:") }
        assertEquals(1, cache.size)
        assertEquals(10L, cache.usedBytes)
        assertNull(cache.get("photo1:256"))
    }
}
