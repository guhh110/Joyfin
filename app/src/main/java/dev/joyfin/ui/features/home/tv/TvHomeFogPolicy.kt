package dev.joyfin.ui.features.home.tv

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

internal const val TV_HOME_FOG_MAX_EDGE = 480
internal const val TV_HOME_FOG_CACHE_BYTES = 8 * 1024 * 1024

private val featuredHorizontal = arrayOf(0f to 1f, .30f to 1f, .42f to .90f, .52f to .45f, .64f to 0f, 1f to 0f)
private val featuredVertical = arrayOf(0f to 0f, .12f to 0f, .22f to 1f, .60f to 1f, .73f to 0f, 1f to 0f)
private val collectionVertical = arrayOf(0f to 0f, .13f to 0f, .19f to 1f, .29f to 1f, .40f to 0f, 1f to 0f)
private val footerVertical = arrayOf(0f to 0f, .70f to 0f, .84f to .60f, .93f to 1f, 1f to 1f)
private val detailVertical = arrayOf(0f to 0f, .12f to 0f, .22f to 1f, .76f to 1f, .92f to 0f, 1f to 0f)
private val headerVertical = arrayOf(0f to 1f, .09f to 1f, .18f to 0f, 1f to 0f)

private fun fogRamp(position: Float, stops: Array<Pair<Float, Float>>): Float {
    for (index in 1 until stops.size) {
        val (end, value) = stops[index]
        if (position <= end) {
            val (start, previous) = stops[index - 1]
            return previous + (value - previous) * ((position - start) / (end - start)).coerceIn(0f, 1f)
        }
    }
    return stops.last().second
}

internal fun tvHomeFogOpacity(x: Float, y: Float, collection: Boolean, detail: Boolean = false): Float {
    val band = if (collection) fogRamp(y, collectionVertical)
        else fogRamp(x, featuredHorizontal) * fogRamp(y, if (detail) detailVertical else featuredVertical)
    val footer = fogRamp(y, footerVertical)
    val header = fogRamp(y, headerVertical)
    return 1f - (1f - band) * (1f - footer) * (1f - header)
}

/** Bake only feathered alpha. RGB stays exactly as blurred: no black tint or color wash. */
internal suspend fun tvHomeFogOverlayPixels(blurred: IntArray, width: Int, height: Int,
    collection: Boolean, detail: Boolean = false): IntArray {
    val context = currentCoroutineContext()
    return IntArray(blurred.size) { index ->
        if (index % (width * 16) == 0) context.ensureActive()
        val x = (index % width + .5f) / width
        val y = (index / width + .5f) / height
        val pixel = blurred[index]
        val alpha = (tvHomeFogOpacity(x, y, collection, detail) * (pixel ushr 24)).roundToInt()
        (alpha shl 24) or (pixel and 0x00FFFFFF)
    }
}

internal fun tvHomeFogSize(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(1f, TV_HOME_FOG_MAX_EDGE.toFloat() / maxOf(width, height).coerceAtLeast(1))
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}

/** Three separable box passes. Extended edges avoid dark halos; no Android API is required. */
internal suspend fun tvHomeBlurPixels(source: IntArray, width: Int, height: Int, radius: Int = 8): IntArray {
    require(width > 0 && height > 0 && source.size == width * height && radius >= 0)
    var input = source.copyOf()
    var output = IntArray(source.size)
    val context = currentCoroutineContext()
    val diameter = radius * 2 + 1
    repeat(3) {
        repeat(2) { axis ->
            val lines = if (axis == 0) height else width
            val length = if (axis == 0) width else height
            val stride = if (axis == 0) 1 else width
            repeat(lines) { line ->
                if (line % 16 == 0) context.ensureActive()
                val base = if (axis == 0) line * width else line
                var alpha = 0; var red = 0; var green = 0; var blue = 0
                fun add(pixel: Int, sign: Int) {
                    alpha += (pixel ushr 24) * sign
                    red += (pixel ushr 16 and 255) * sign
                    green += (pixel ushr 8 and 255) * sign
                    blue += (pixel and 255) * sign
                }
                for (offset in -radius..radius) add(input[base + offset.coerceIn(0, length - 1) * stride], 1)
                repeat(length) { position ->
                    output[base + position * stride] = ((alpha / diameter) shl 24) or
                        ((red / diameter) shl 16) or ((green / diameter) shl 8) or (blue / diameter)
                    add(input[base + (position - radius).coerceIn(0, length - 1) * stride], -1)
                    add(input[base + (position + radius + 1).coerceIn(0, length - 1) * stride], 1)
                }
            }
            val swap = input; input = output; output = swap
        }
    }
    context.ensureActive()
    return input
}

/** Byte-bounded, access-ordered cache. Eviction never recycles bitmaps still used by a transition. */
internal class TvHomeFogCache<K, V>(private val maxBytes: Int, private val sizeOf: (V) -> Int) {
    private val entries = LinkedHashMap<K, V>(8, .75f, true)
    var bytes: Int = 0
        private set

    @Synchronized operator fun get(key: K): V? = entries[key]
    @Synchronized fun put(key: K, value: V) {
        entries.remove(key)?.let { bytes -= sizeOf(it) }
        val size = sizeOf(value)
        if (size <= maxBytes) {
            entries[key] = value
            bytes += size
        }
        val iterator = entries.iterator()
        while (bytes > maxBytes && iterator.hasNext()) {
            bytes -= sizeOf(iterator.next().value)
            iterator.remove()
        }
    }
    @Synchronized fun clear() { entries.clear(); bytes = 0 }
}
