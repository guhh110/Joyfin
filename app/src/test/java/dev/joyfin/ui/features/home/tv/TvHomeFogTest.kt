package dev.joyfin.ui.features.home.tv

import dev.joyfin.artwork.ArtworkCacheIdentity
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class TvHomeFogTest {
    @Test fun masksAreLocalContinuousAndIndependentOfArtwork() {
        assertEquals(1f, tvHomeFogOpacity(.15f, .42f, false), .001f)
        assertEquals(0f, tvHomeFogOpacity(.85f, .42f, false), .001f)
        assertEquals(1f, tvHomeFogOpacity(.15f, .08f, false), .001f)
        assertEquals(1f, tvHomeFogOpacity(.85f, .24f, true), .001f)
        assertEquals(0f, tvHomeFogOpacity(.15f, .50f, true), .001f)
        assertEquals(1f, tvHomeFogOpacity(.85f, .96f, true), .001f)
        for (step in 1..1000) {
            val previous = tvHomeFogOpacity((step - 1) / 1000f, .42f, false)
            val current = tvHomeFogOpacity(step / 1000f, .42f, false)
            assertTrue(kotlin.math.abs(previous - current) < .006f)
        }
    }

    @Test fun bakedOverlayKeepsSourceRgbAndOnlyChangesFeatheredAlpha() = runTest {
        val overlay = tvHomeFogOverlayPixels(IntArray(100 * 100) { 0xFFCC6633.toInt() }, 100, 100, false)
        assertEquals(255, overlay[42 * 100 + 15] ushr 24)
        assertTrue(overlay.all { it and 0x00FFFFFF == 0x00CC6633 })
        assertEquals(0, overlay[42 * 100 + 85] ushr 24)
        assertEquals(255, overlay[8 * 100 + 15] ushr 24)
    }

    @Test fun processingSizeIsBoundedAndPreservesAspectRatio() {
        assertEquals(480 to 270, tvHomeFogSize(1920, 1080))
        assertEquals(270 to 480, tvHomeFogSize(1080, 1920))
        assertEquals(160 to 90, tvHomeFogSize(160, 90))
        assertEquals(1 to 1, tvHomeFogSize(0, 0))
    }

    @Test fun blurPreservesUniformColorIncludingEdgesAndDoesNotMutateInput() = runTest {
        val source = IntArray(64 * 36) { 0xFFCC6633.toInt() }
        assertArrayEquals(source, tvHomeBlurPixels(source, 64, 36))
        assertArrayEquals(intArrayOf(0xFF668844.toInt()), tvHomeBlurPixels(intArrayOf(0xFF668844.toInt()), 1, 1))
    }

    @Test fun blurRemovesFineDetailWithoutDarkHalos() = runTest {
        val source = IntArray(80 * 48) { index -> if ((index % 80 / 2) % 2 == 0) -1 else 0xFF000000.toInt() }
        val before = source.copyOf()
        val result = tvHomeBlurPixels(source, 80, 48)
        assertArrayEquals(before, source)
        val center = (24 * 80 + 20 until 24 * 80 + 60).map { result[it] and 255 }
        assertTrue(center.max() - center.min() < 10)
        assertTrue(center.average() in 115.0..140.0)
        assertTrue(result.all { it ushr 24 == 255 })
    }

    @Test fun cancelledWorkDoesNotFinishOrPublish() = runTest {
        var published = false
        val task = launch(start = CoroutineStart.LAZY) {
            tvHomeBlurPixels(IntArray(480 * 270), 480, 270)
            published = true
        }
        task.cancelAndJoin()
        assertFalse(published)
        val cancelled = Job().also { it.cancel() }
        try {
            withContext(cancelled) { tvHomeBlurPixels(IntArray(64), 8, 8) }
            fail("Cancelled processing must throw")
        } catch (_: CancellationException) { }
    }

    @Test fun detailGlassCoversLowerIntroductionWithoutCoveringRightSubject() {
        assertEquals(1f, tvHomeFogOpacity(.15f, .72f, false, detail = true), .001f)
        assertEquals(0f, tvHomeFogOpacity(.85f, .42f, false, detail = true), .001f)
    }

    @Test fun cacheEvictsByBytesInAccessOrderAndCanBeCleared() {
        val cache = TvHomeFogCache<String, ByteArray>(8) { it.size }
        val a = ByteArray(4); val b = ByteArray(4); val c = ByteArray(4)
        cache.put("a", a); cache.put("b", b)
        assertSame(a, cache["a"])
        cache.put("c", c)
        assertNull(cache["b"])
        assertSame(a, cache["a"])
        assertEquals(8, cache.bytes)
        cache.put("a", ByteArray(2))
        assertEquals(6, cache.bytes)
        cache.put("oversized", ByteArray(9))
        assertNull(cache["oversized"])
        cache.clear()
        assertNull(cache["c"])
        assertEquals(0, cache.bytes)
    }

    @Test fun artworkIdentityIsIsolatedByAccountAndImageTag() {
        val url = "https://server/Items/1/Images/Backdrop?tag=first"
        assertNotEquals(ArtworkCacheIdentity.key("account-a", url), ArtworkCacheIdentity.key("account-b", url))
        assertNotEquals(ArtworkCacheIdentity.key("account-a", url), ArtworkCacheIdentity.key("account-a", "$url-new"))
    }
}
