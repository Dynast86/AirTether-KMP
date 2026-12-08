package com.dynast.airtether.ui.util

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pure Kotlin Multiplatform byte-budgeted LRU cache.
 * Keeps memory usage bounded during high-volume continuous shooting (hundreds/thousands of photos).
 */
class LruByteCache<K : Any, V : Any>(
    private val maxBytes: Long,
    private val sizeOf: (V) -> Long,
) {
    private val entries = LinkedHashMap<K, V>()
    private var currentBytes: Long = 0L

    val size: Int
        get() = entries.size

    val usedBytes: Long
        get() = currentBytes

    fun get(key: K): V? {
        val value = entries.remove(key) ?: return null
        // Re-insert at tail (most recently used)
        entries[key] = value
        return value
    }

    fun put(key: K, value: V) {
        val itemBytes = sizeOf(value).coerceAtLeast(1L)
        val previous = entries.remove(key)
        if (previous != null) {
            currentBytes -= sizeOf(previous).coerceAtLeast(1L)
        }
        if (itemBytes > maxBytes) {
            // Single entry exceeds entire budget; do not cache
            return
        }
        entries[key] = value
        currentBytes += itemBytes
        trimToBudget()
    }

    fun remove(key: K): V? {
        val removed = entries.remove(key) ?: return null
        currentBytes -= sizeOf(removed).coerceAtLeast(1L)
        return removed
    }

    fun removeIf(predicate: (K) -> Boolean) {
        val toRemove = entries.keys.filter(predicate)
        for (key in toRemove) {
            remove(key)
        }
    }

    fun clear() {
        entries.clear()
        currentBytes = 0L
    }

    private fun trimToBudget() {
        val iterator = entries.entries.iterator()
        while (currentBytes > maxBytes && iterator.hasNext()) {
            val eldest = iterator.next()
            currentBytes -= sizeOf(eldest.value).coerceAtLeast(1L)
            iterator.remove()
        }
    }
}

/**
 * Multi-tier in-memory [ImageBitmap] cache with request coalescing:
 * - Thumbnail tier (<= 512px): 24 MB budget (~200-400 thumbnails)
 * - Viewer preview tier (> 512px): 96 MB budget (~12-20 high-res previews)
 */
object ImageBitmapCache {
    const val THUMBNAIL_MAX_DIM_PX = 256
    const val VIEWER_MAX_DIM_PX = 2048

    private const val THUMBNAIL_BUDGET_BYTES = 24L * 1024L * 1024L
    private const val VIEWER_BUDGET_BYTES = 96L * 1024L * 1024L

    private data class CacheKey(val uri: String, val maxDimensionPx: Int)

    private val mutex = Mutex()
    private val thumbnailCache = LruByteCache<CacheKey, ImageBitmap>(
        maxBytes = THUMBNAIL_BUDGET_BYTES,
        sizeOf = ::estimateBitmapBytes,
    )
    private val viewerCache = LruByteCache<CacheKey, ImageBitmap>(
        maxBytes = VIEWER_BUDGET_BYTES,
        sizeOf = ::estimateBitmapBytes,
    )
    private val inFlight = mutableMapOf<CacheKey, CompletableDeferred<ImageBitmap?>>()

    suspend fun load(uri: String, maxDimensionPx: Int = VIEWER_MAX_DIM_PX): ImageBitmap? {
        val key = CacheKey(uri, maxDimensionPx)
        val tier = selectTier(maxDimensionPx)

        val (cached, existingDeferred, ownDeferred) = mutex.withLock {
            val hit = tier.get(key)
            if (hit != null) {
                Triple(hit, null, null)
            } else {
                val pending = inFlight[key]
                if (pending != null) {
                    Triple(null, pending, null)
                } else {
                    val created = CompletableDeferred<ImageBitmap?>()
                    inFlight[key] = created
                    Triple(null, null, created)
                }
            }
        }

        if (cached != null) return cached
        if (existingDeferred != null) return existingDeferred.await()

        val decoded = try {
            loadImageBitmapFromUri(uri = uri, maxDimensionPx = maxDimensionPx)
        } catch (_: Throwable) {
            null
        }

        mutex.withLock {
            if (decoded != null) {
                tier.put(key, decoded)
            }
            inFlight.remove(key)
        }
        ownDeferred?.complete(decoded)
        return decoded
    }

    suspend fun evict(uri: String) {
        mutex.withLock {
            thumbnailCache.removeIf { it.uri == uri }
            viewerCache.removeIf { it.uri == uri }
        }
    }

    suspend fun clear() {
        mutex.withLock {
            thumbnailCache.clear()
            viewerCache.clear()
        }
    }

    private fun selectTier(maxDimensionPx: Int): LruByteCache<CacheKey, ImageBitmap> {
        return if (maxDimensionPx in 1..512) thumbnailCache else viewerCache
    }

    private fun estimateBitmapBytes(bitmap: ImageBitmap): Long {
        return bitmap.width.toLong() * bitmap.height.toLong() * 4L
    }
}
