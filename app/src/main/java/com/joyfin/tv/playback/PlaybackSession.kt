package com.joyfin.tv.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.joyfin.tv.data.repository.*
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class SessionState(
    val plan: PlaybackPlan? = null,
    val position: Long = 0,
    val duration: Long = 0,
    val paused: Boolean = false,
    val buffering: Boolean = true,
    val error: String? = null,
    val speed: Float = 1f,
    val audio: Int = 0,
    val subtitle: Int = -1,
    val buffered: Long = 0,
    val rendered: Boolean = false,
    val cues: List<androidx.media3.common.text.Cue> = emptyList(),
    val aspectRatio: Float = 16f / 9f,
)

/** Foreground destination owns this runtime. Engine callbacks are the playback truth. */
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackSession(
    context: Context,
    private val repository: PlaybackRepository,
    private val scope: CoroutineScope,
) {
    val player =
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(10000)
            .setSeekForwardIncrementMs(10000)
            .build()
    private val state = MutableStateFlow(SessionState())
    val uiState = state.asStateFlow()
    private var load: Job? = null
    private var report: Job? = null
    private var automaticNext = true
    private var original = true
    private var closed = false
    private var originalSubtitles = emptyList<MediaItem.SubtitleConfiguration>()
    private var requestedId: String? = null
    private var foreground = true

    fun foreground(active: Boolean) {
        foreground = active
        if (!active) pause()
    }

    init {
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    update()
                }

                override fun onRenderedFirstFrame() {
                    state.update { it.copy(rendered = true) }
                }

                override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                    state.update { it.copy(cues = cueGroup.cues) }
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.height > 0)
                        state.update {
                            it.copy(
                                aspectRatio =
                                    videoSize.width * videoSize.pixelWidthHeightRatio /
                                        videoSize.height
                            )
                        }
                }

                override fun onPlayerError(error: PlaybackException) {
                    state.update {
                        it.copy(error = "播放失败：" + error.errorCodeName, buffering = false)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && automaticNext) step(1)
                }
            }
        )
        scope.launch {
            while (isActive) {
                delay(500)
                update()
            }
        }
    }

    fun preferences(value: PlaybackPreferences) {
        automaticNext = value.automaticNext
        original = value.originalQuality
    }

    fun open(id: String) {
        requestedId = id
        load?.cancel()
        load = scope.launch {
            stopReport()
            player.stop()
            state.value = SessionState()
            try {
                val plan = repository.resolve(id, original)
                state.value = SessionState(plan = plan, duration = plan.episode.durationMs)
                originalSubtitles =
                    plan.tracks
                        .filter { it.url != null }
                        .map { t ->
                            MediaItem.SubtitleConfiguration.Builder(Uri.parse(t.url))
                                .setId(t.id)
                                .setLabel(t.title)
                                .setMimeType(
                                    if (t.codec in listOf("ass", "ssa")) MimeTypes.TEXT_SSA
                                    else MimeTypes.APPLICATION_SUBRIP
                                )
                                .build()
                        }
                val item =
                    MediaItem.Builder()
                        .setMediaId(id)
                        .setUri(plan.uri)
                        .setSubtitleConfigurations(originalSubtitles)
                        .build()
                player.setMediaItem(item, plan.episode.positionMs)
                player.prepare()
                player.playWhenReady = foreground
                try {
                    repository.report(plan, plan.episode.positionMs, false, "start")
                } catch (c: CancellationException) {
                    throw c
                } catch (_: Exception) {}
                report = scope.launch {
                    while (isActive) {
                        delay(10000)
                        reportProgress()
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                state.update { it.copy(error = "无法打开媒体，请重试", buffering = false) }
            }
        }
    }

    fun retry() {
        requestedId?.let(::open)
    }

    private fun update() {
        if (closed) return
        val audio =
            player.currentTracks.groups
                .filter { it.type == C.TRACK_TYPE_AUDIO }
                .flatMap { g -> (0 until g.length).map { g to it } }
                .indexOfFirst { (g, i) -> g.isTrackSelected(i) }
        val text =
            player.currentTracks.groups
                .filter { it.type == C.TRACK_TYPE_TEXT }
                .flatMap { g -> (0 until g.length).map { g to it } }
                .indexOfFirst { (g, i) -> g.isTrackSelected(i) }
        state.update {
            it.copy(
                position = player.currentPosition.coerceAtLeast(0),
                duration = player.duration.takeIf { d -> d > 0 } ?: it.duration,
                paused = !player.playWhenReady,
                buffering = player.playbackState == Player.STATE_BUFFERING,
                speed = player.playbackParameters.speed,
                audio = audio,
                subtitle = text,
                buffered = (player.bufferedPosition - player.currentPosition).coerceAtLeast(0),
            )
        }
    }

    fun toggle() {
        player.playWhenReady = !player.playWhenReady
        scope.launch { reportProgress() }
    }

    fun pause() {
        player.pause()
        scope.launch { reportProgress() }
    }

    fun seek(seconds: Int) {
        player.seekTo(
            (player.currentPosition + seconds * 1000L).coerceIn(
                0,
                player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE,
            )
        )
        scope.launch { reportProgress() }
    }

    fun step(direction: Int) {
        val plan = state.value.plan ?: return
        val index = plan.queue.indexOfFirst { it.id == plan.itemId }
        plan.queue.getOrNull(index + direction)?.let { open(it.id) }
    }

    fun speed(value: Float) {
        player.setPlaybackSpeed(value)
    }

    fun select(type: Int, index: Int) {
        val builder =
            player.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(type)
                .setTrackTypeDisabled(type, index < 0)
        val all =
            player.currentTracks.groups
                .filter { it.type == type }
                .flatMap { g -> (0 until g.length).map { g to it } }
        all.getOrNull(index)?.let { (g, i) ->
            builder.setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, listOf(i)))
        }
        player.trackSelectionParameters = builder.build()
    }

    fun trackLabels(type: Int): List<String> =
        player.currentTracks.groups
            .filter { it.type == type }
            .flatMap { g ->
                (0 until g.length).map { i ->
                    val f = g.getTrackFormat(i)
                    f.label ?: f.language ?: f.codecs ?: "轨道 ${i+1}"
                }
            }

    private suspend fun reportProgress() {
        val plan = state.value.plan ?: return
        try {
            repository.report(plan, player.currentPosition, !player.playWhenReady, "progress")
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {}
    }

    private suspend fun stopReport() {
        report?.cancel()
        val plan = state.value.plan ?: return
        try {
            repository.report(plan, player.currentPosition, !player.playWhenReady, "stop")
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {}
    }

    fun close() {
        if (closed) return
        closed = true
        load?.cancel()
        report?.cancel()
        val plan = state.value.plan
        val position = player.currentPosition
        val paused = !player.playWhenReady
        player.release()
        if (plan != null)
            scope.launch(NonCancellable + Dispatchers.IO) {
                try {
                    repository.report(plan, position, paused, "stop")
                } catch (_: Exception) {}
            }
    }
}

class PlaybackSessionFactory
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val repository: PlaybackRepository,
) {
    fun create(scope: CoroutineScope) = PlaybackSession(context, repository, scope)
}
