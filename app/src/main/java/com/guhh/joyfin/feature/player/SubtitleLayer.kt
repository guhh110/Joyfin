package com.guhh.joyfin.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import com.guhh.joyfin.playback.SubtitlePlaybackRuntime

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun SubtitleLayer(runtime: SubtitlePlaybackRuntime, cues: List<Cue>, modifier: Modifier) {
    AndroidView(
        factory = { runtime.createSubtitleView(it) },
        modifier =
            modifier.testTag("subtitle-layer").semantics {
                text = AnnotatedString(cues.mapNotNull { it.text }.joinToString("\n"))
            },
        update = { (it.getChildAt(0) as SubtitleView).setCues(cues) },
    )
}
