package dev.joyfin.ui.features.home.tv

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dev.joyfin.ui.model.ArtworkSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal data class TvHomeProcessedBackdrop(val image: ImageBitmap, val tint: Color)

/** Reuses Coil's clear artwork; only samples the existing poster-fallback atmosphere. */
internal class TvHomeBackdropProcessor {
    suspend fun process(drawable: Drawable): TvHomeProcessedBackdrop = withContext(Dispatchers.Default) {
        ensureActive()
        val original = drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
        val sample = Bitmap.createScaledBitmap(original, 24, 24, true)
        val pixels = IntArray(24 * 24)
        try { sample.getPixels(pixels, 0, 24, 0, 0, 24, 24) }
        finally { if (sample !== original) sample.recycle() }
        ensureActive()
        TvHomeProcessedBackdrop(original.asImageBitmap(), tvHomeAtmosphereColor(pixels))
    }
}

@Composable
internal fun rememberTvHomeBackdropProcessor(images: ArtworkSource): TvHomeBackdropProcessor =
    remember(images.cacheNamespace, images.authorization) { TvHomeBackdropProcessor() }
