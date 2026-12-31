package com.guhh.joyfin.playback

import android.content.Context
import android.os.Handler
import android.view.View
import android.widget.FrameLayout
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.SubtitleView
import io.github.peerless2012.ass.media.AssHandler
import io.github.peerless2012.ass.media.AssHandlerConfig
import io.github.peerless2012.ass.media.kt.withAssMkvSupport
import io.github.peerless2012.ass.media.parser.AssSubtitleParserFactory
import io.github.peerless2012.ass.media.type.AssRenderType
import io.github.peerless2012.ass.media.widget.AssSubtitleView

/** One media item owns native tracks/fonts. Replacing the item releases the entire runtime. */
@androidx.annotation.OptIn(UnstableApi::class)
class SubtitlePlaybackRuntime(context: Context) {
    val ass =
        AssHandler(
            AssRenderType.OVERLAY_OPEN_GL,
            AssHandlerConfig(cacheSize = 32, maxRenderPixels = 1920 * 1080),
        )
    private val parser = AssSubtitleParserFactory(ass)
    val player =
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                        DefaultDataSource.Factory(context),
                        DefaultExtractorsFactory().withAssMkvSupport(parser, ass),
                    )
                    .setSubtitleParserFactory(parser)
            )
            .setRenderersFactory(DefaultRenderersFactory(context))
            .setSeekBackIncrementMs(10000)
            .setSeekForwardIncrementMs(10000)
            .build()
    private var released = false
    private val clock = Handler(player.applicationLooper)
    private val drawFrame =
        object : Runnable {
            override fun run() {
                if (released) return
                ass.videoTimeCallback?.invoke(player.currentPosition.coerceAtLeast(0) * 1000)
                if (player.isPlaying && ass.render != null) clock.postDelayed(this, 33)
            }
        }

    init {
        ass.init(player)
        // Use the public playback clock, including paused seeks. The upstream NoSampleRenderer
        // assumes a fixed internal Media3 stream offset and only refreshes every third frame.
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    clock.removeCallbacks(drawFrame)
                    clock.post(drawFrame)
                }
            }
        )
    }

    fun createSubtitleView(context: Context): FrameLayout =
        FrameLayout(context).apply {
            isFocusable = false
            descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(SubtitleView(context), FrameLayout.LayoutParams(-1, -1))
            addView(AssSubtitleView(context, ass), FrameLayout.LayoutParams(-1, -1))
            post {
                if (!released) {
                    clock.removeCallbacks(drawFrame)
                    clock.post(drawFrame)
                }
            }
        }

    fun close() {
        if (released) return
        released = true
        clock.removeCallbacksAndMessages(null)
        // Stop extraction/render callbacks before freeing libass; its native calls share a lock.
        player.release()
        player.removeListener(ass)
        ass.release()
    }
}
