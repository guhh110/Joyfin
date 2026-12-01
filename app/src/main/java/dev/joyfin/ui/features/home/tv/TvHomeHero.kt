package dev.joyfin.ui.features.home.tv

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.imageLoader
import coil.request.SuccessResult
import dev.joyfin.data.Media
import dev.joyfin.ui.components.*
import dev.joyfin.ui.model.ArtworkSource
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.rememberMotionSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

@Composable
internal fun TvHomeBackdrop(item: Media?, images: ArtworkSource, collection: Boolean = false,
    processor: TvHomeBackdropProcessor = rememberTvHomeBackdropProcessor(images), active: Boolean = true,
    detail: Boolean = false,
    content: (@Composable () -> Unit)? = null) {
    val request = rememberArtworkRequest(item?.let(images.backdrop), images)
    val loader = LocalContext.current.imageLoader
    val window = LocalWindowInfo.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val running = active && window.isWindowFocused && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val size = window.containerSize
    var frame by remember(processor) { mutableStateOf<TvHomeProcessedBackdrop?>(null) }
    LaunchedEffect(running, item?.id, request, size, processor, content != null) {
        if (item == null) { frame = null; return@LaunchedEffect }
        if (!running || content != null) return@LaunchedEffect
        delay(180)
        val sized = request.newBuilder().size(size.width.coerceIn(1, 1920), size.height.coerceIn(1, 1080))
            .allowHardware(false).build()
        val loaded = if (request.data.toString().isBlank()) null else loader.execute(sized) as? SuccessResult
        val processed = loaded?.let { processor.process(sized, it.drawable, size.width, size.height) }
        ensureActive()
        frame = processed
    }
    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        if (content != null) {
            content()
            TvHomeBackdropVeil(null, collection, detail)
        } else key(processor) {
            Crossfade(frame, animationSpec = rememberMotionSpec(180), label = "homeSectionBackdrop") { current ->
                Box(Modifier.fillMaxSize()) {
                    current?.let {
                        Image(it.image, contentDescription = null, Modifier.fillMaxSize()
                            .then(if (detail) Modifier.testTag("detail:backdrop:ready") else Modifier),
                            contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
                    }
                    TvHomeBackdropVeil(current?.fog, collection, detail)
                }
            }
        }
    }
}
