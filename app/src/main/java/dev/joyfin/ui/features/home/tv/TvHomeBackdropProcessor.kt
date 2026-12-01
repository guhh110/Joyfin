package dev.joyfin.ui.features.home.tv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import coil.request.ImageRequest
import dev.joyfin.artwork.ArtworkCacheIdentity
import dev.joyfin.ui.model.ArtworkSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class TvHomeBackdropFog(
    val bitmap: ImageBitmap,
    val collectionBitmap: ImageBitmap,
    val detailBitmap: ImageBitmap,
)

internal data class TvHomeProcessedBackdrop(
    val image: ImageBitmap,
    val tint: Color,
    val fog: TvHomeBackdropFog?,
)

/** Screen-owned static glass processing. Never retains credentials or an Activity. */
internal class TvHomeBackdropProcessor {
    private val worker = Mutex()
    private val cache = TvHomeFogCache<String, TvHomeBackdropFog>(TV_HOME_FOG_CACHE_BYTES) {
        (it.bitmap.width * it.bitmap.height + it.collectionBitmap.width * it.collectionBitmap.height +
            it.detailBitmap.width * it.detailBitmap.height) * 4
    }
    @Volatile private var closed = false

    fun close() = synchronized(cache) { closed = true; cache.clear() }

    suspend fun process(request: ImageRequest, drawable: Drawable, width: Int, height: Int,
        landscape: Boolean = true): TvHomeProcessedBackdrop = withContext(Dispatchers.Default) {
        worker.withLock {
            ensureActive()
            // Coil decoded a software bitmap. Reuse it instead of decoding/fetching again.
            val original = drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
            val sample = Bitmap.createScaledBitmap(original, 24, 24, true)
            val tintPixels = IntArray(24 * 24)
            sample.getPixels(tintPixels, 0, 24, 0, 0, 24, 24)
            if (sample !== original) sample.recycle()
            val tint = tvHomeAtmosphereColor(tintPixels)
            if (!landscape) return@withLock TvHomeProcessedBackdrop(original.asImageBitmap(), tint, null)
            val (fogWidth, fogHeight) = tvHomeFogSize(width, height)
            val key = "glass-v2:${request.memoryCacheKey ?: ArtworkCacheIdentity.key("", request.data.toString())}:$fogWidth:$fogHeight"
            val fog = cache[key] ?: try {
                // Crop BEFORE blurring: both layers use CenterEnd Crop, even on portrait screens.
                val scale = maxOf(fogWidth.toFloat() / original.width, fogHeight.toFloat() / original.height)
                val cropWidth = (fogWidth / scale).roundToInt().coerceIn(1, original.width)
                val cropHeight = (fogHeight / scale).roundToInt().coerceIn(1, original.height)
                val top = (original.height - cropHeight) / 2
                val source = Rect(original.width - cropWidth, top, original.width, top + cropHeight)
                val small = Bitmap.createBitmap(fogWidth, fogHeight, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(fogWidth * fogHeight)
                try {
                    Canvas(small).drawBitmap(original, source, Rect(0, 0, fogWidth, fogHeight), Paint(Paint.FILTER_BITMAP_FLAG))
                    small.getPixels(pixels, 0, fogWidth, 0, 0, fogWidth, fogHeight)
                } finally { small.recycle() }
                val blurred = tvHomeBlurPixels(pixels, fogWidth, fogHeight)
                ensureActive()
                suspend fun overlay(collection: Boolean, detail: Boolean = false): ImageBitmap = Bitmap.createBitmap(
                    tvHomeFogOverlayPixels(blurred, fogWidth, fogHeight, collection, detail),
                    fogWidth, fogHeight, Bitmap.Config.ARGB_8888).asImageBitmap()
                TvHomeBackdropFog(overlay(false), overlay(true), overlay(false, detail = true)).also {
                    synchronized(cache) { if (!closed) cache.put(key, it) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                // The clear image still works if a drawable cannot be processed.
                null
            }
            ensureActive()
            TvHomeProcessedBackdrop(original.asImageBitmap(), tint, fog)
        }
    }
}

@Composable
internal fun rememberTvHomeBackdropProcessor(images: ArtworkSource): TvHomeBackdropProcessor {
    val processor = remember(images.cacheNamespace, images.authorization) { TvHomeBackdropProcessor() }
    DisposableEffect(processor) { onDispose { processor.close() } }
    return processor
}
