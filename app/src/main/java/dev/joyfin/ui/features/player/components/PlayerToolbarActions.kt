package dev.joyfin.ui.features.player.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.joyfin.data.PlaybackQuality
import dev.joyfin.data.PlayerToolbarAction
import dev.joyfin.playback.PlayerActions
import dev.joyfin.playback.PlayerUiState
import dev.joyfin.ui.components.Glyph
import dev.joyfin.ui.components.timeLabel
import dev.joyfin.ui.interaction.focusTarget
import java.util.Locale

internal val PlayerToolbarAction.focusKey get() = "player:${name.lowercase(Locale.ROOT).replace('_', '-')}"
internal val PlayerToolbarAction.toggleFocusKey get() = "player:toolbar:$name:toggle"

/** A nested menu restores its launching row instead of requesting focus during ordinary redraws. */
internal fun PlayerPanel.returnFocusFor(destination: PlayerPanel): String? = when (this) {
    PlayerPanel.More, PlayerPanel.Settings -> when (destination) {
        PlayerPanel.Episodes -> "player:settings-episodes"
        PlayerPanel.Quality -> "player:settings-quality"
        PlayerPanel.Subtitle -> "player:settings-subtitle"
        PlayerPanel.VideoScale -> "player:settings-video-scale"
        PlayerPanel.Audio -> "player:settings-audio"
        PlayerPanel.AudioOutput -> "player:settings-audio-output"
        PlayerPanel.Speed -> "player:settings-speed"
        PlayerPanel.Chapters -> "player:settings-chapters"
        PlayerPanel.Skip -> "player:settings-skip"
        PlayerPanel.Versions -> "player:settings-versions"
        PlayerPanel.PlaybackMode -> "player:settings-playback-mode"
        PlayerPanel.Toolbar -> "player:settings-toolbar"
        PlayerPanel.Diagnostics -> "player:settings-diagnostics"
        else -> null
    }
    PlayerPanel.Subtitle -> when (destination) {
        PlayerPanel.SubtitleStyle -> "player:subtitle-style"
        PlayerPanel.SubtitleOffset -> "player:local-subtitle"
        else -> null
    }
    PlayerPanel.Episodes -> if (destination == PlayerPanel.Seasons) "player:episode-season" else null
    else -> null
}

internal val PlayerToolbarAction.panel: PlayerPanel? get() = when (this) {
    PlayerToolbarAction.SUBTITLE -> PlayerPanel.Subtitle
    PlayerToolbarAction.SPEED -> PlayerPanel.Speed
    PlayerToolbarAction.EPISODES -> PlayerPanel.Episodes
    PlayerToolbarAction.QUALITY -> PlayerPanel.Quality
    PlayerToolbarAction.AUDIO -> PlayerPanel.Audio
    PlayerToolbarAction.CHAPTERS -> PlayerPanel.Chapters
    PlayerToolbarAction.VERSIONS -> PlayerPanel.Versions
    PlayerToolbarAction.VIDEO_SCALE -> PlayerPanel.VideoScale
    else -> null
}

internal val PlayerToolbarAction.glyph: Glyph get() = when (this) {
    PlayerToolbarAction.SUBTITLE -> Glyph.Subtitle
    PlayerToolbarAction.SPEED -> Glyph.Speed
    PlayerToolbarAction.MARK_INTRO -> Glyph.MarkIntro
    PlayerToolbarAction.MARK_OUTRO -> Glyph.MarkOutro
    PlayerToolbarAction.EPISODES -> Glyph.Episodes
    PlayerToolbarAction.CHAPTERS -> Glyph.Chapters
    PlayerToolbarAction.QUALITY -> Glyph.Quality
    PlayerToolbarAction.VIDEO_SCALE -> Glyph.VideoScale
    PlayerToolbarAction.AUDIO -> Glyph.Audio
    PlayerToolbarAction.NEXT -> Glyph.Next
    PlayerToolbarAction.VERSIONS -> Glyph.Library
    PlayerToolbarAction.UNDO_MARK -> Glyph.Back
}

internal fun PlayerToolbarAction.enabled(ui: PlayerUiState): Boolean {
    val playbackAvailable = !ui.loading && ui.error == null && !ui.subtitleApplying &&
        !ui.subtitleSearchOpen && ui.nextSeconds == 0
    return when (this) {
        PlayerToolbarAction.EPISODES -> ui.episodes.isNotEmpty() || ui.seasons.isNotEmpty() ||
            ui.episodesLoading || ui.seasonsLoading || ui.episodeError != null || ui.seasonsError != null
        PlayerToolbarAction.AUDIO -> ui.audio.isNotEmpty()
        PlayerToolbarAction.NEXT -> playbackAvailable && ui.nextItem != null
        PlayerToolbarAction.CHAPTERS -> playbackAvailable && ui.canSeek && ui.navigation.timelineAvailable &&
            ui.navigation.chapters.isNotEmpty()
        PlayerToolbarAction.VERSIONS -> ui.versions.isNotEmpty()
        PlayerToolbarAction.MARK_INTRO, PlayerToolbarAction.MARK_OUTRO -> playbackAvailable &&
            ui.navigation.canConfigure && ui.canSeek && ui.seekPreview?.active != true && ui.durationMs > 0
        PlayerToolbarAction.UNDO_MARK -> playbackAvailable && ui.navigation.canUndoMark
        else -> true
    }
}

internal fun PlayerToolbarAction.detail(ui: PlayerUiState): String = when (this) {
    PlayerToolbarAction.SUBTITLE -> ui.localSubtitle?.label
        ?: ui.subtitles.firstOrNull { it.index == ui.subtitleIndex }?.title ?: "关闭"
    PlayerToolbarAction.SPEED -> "${ui.speed.toString().removeSuffix(".0")}×"
    PlayerToolbarAction.EPISODES -> if (enabled(ui)) "选集" else "无剧集"
    PlayerToolbarAction.QUALITY -> if (ui.bitrate == PlaybackQuality.ORIGINAL) "原画"
        else "${ui.bitrate / 1_000_000f} Mbps"
    PlayerToolbarAction.AUDIO -> ui.audio.firstOrNull { it.index == ui.audioIndex }?.title ?: "没有可选音轨"
    PlayerToolbarAction.NEXT -> ui.nextItem?.label ?: "暂无下一集"
    PlayerToolbarAction.CHAPTERS -> "${ui.navigation.chapters.size} 个章节"
    PlayerToolbarAction.VERSIONS -> ui.versions.firstOrNull { it.id == ui.sourceId }?.title ?: "当前媒体版本"
    PlayerToolbarAction.VIDEO_SCALE -> ui.videoScaleMode.label
    PlayerToolbarAction.MARK_INTRO, PlayerToolbarAction.MARK_OUTRO -> timeLabel(ui.positionMs)
    PlayerToolbarAction.UNDO_MARK -> if (ui.navigation.canUndoMark) "可撤销" else "无标记"
}

internal fun PlayerToolbarAction.perform(
    actions: PlayerActions,
    onPanel: (PlayerPanel) -> Unit,
    onDirectAction: () -> Unit,
) {
    val destination = panel
    if (destination != null) onPanel(destination)
    else {
        when (this) {
            PlayerToolbarAction.NEXT -> actions.nextNow()
            PlayerToolbarAction.MARK_INTRO -> actions.markIntroEnd()
            PlayerToolbarAction.MARK_OUTRO -> actions.markOutroStart()
            PlayerToolbarAction.UNDO_MARK -> actions.undoMark()
            else -> return
        }
        onDirectAction()
    }
}

@Composable
internal fun PlayerToolbarButton(
    action: PlayerToolbarAction,
    ui: PlayerUiState,
    actions: PlayerActions,
    onPanel: (PlayerPanel) -> Unit,
    onInteraction: () -> Unit,
) {
    val selected = when (action) {
        PlayerToolbarAction.MARK_INTRO -> ui.navigation.preferences.introEndMs != null
        PlayerToolbarAction.MARK_OUTRO -> ui.navigation.preferences.outroDurationMs != null
        else -> false
    }
    PlayerChromeButton(
        "${action.label}：${action.detail(ui)}",
        action.glyph,
        {
            onInteraction()
            action.perform(actions, onPanel, {})
        },
        Modifier.focusTarget(action.focusKey),
        hint = action.label,
        enabled = action.enabled(ui),
        selected = selected,
        toolbar = true,
    )
}
