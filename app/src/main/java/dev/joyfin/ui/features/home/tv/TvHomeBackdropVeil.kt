package dev.joyfin.ui.features.home.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/** Pure frosted artwork. No dark/white wash, atmospheric tint, or offscreen mask. */
@Composable
internal fun TvHomeBackdropVeil(fog: TvHomeBackdropFog?, collection: Boolean = false, detail: Boolean = false) {
    if (fog != null) {
        Image(when { detail -> fog.detailBitmap; collection -> fog.collectionBitmap; else -> fog.bitmap },
            contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}
