package dev.joyfin.ui.features.player

import dev.joyfin.data.PlayerToolbarAction
import dev.joyfin.data.PlayerToolbarPreferences
import dev.joyfin.playback.PlayerUiState
import dev.joyfin.ui.features.player.components.*
import org.junit.Assert.*
import org.junit.Test

class PlayerNavigationTest {
    @Test fun unifiedMenuInitialFocusDoesNotDependOnToolbarConfiguration() {
        for (pinned in listOf(emptyList(), PlayerToolbarAction.entries.toList())) {
            val state = PlayerUiState(toolbar = PlayerToolbarPreferences(pinned))
            assertEquals("player:settings-quality", PlayerPanel.More.initialFocus(state))
            assertEquals("player:settings-quality", PlayerPanel.Settings.initialFocus(state))
        }
    }

    @Test fun bothMenuAliasesRestoreEachSubpanelLaunchingRow() {
        val targets = mapOf(PlayerPanel.Quality to "quality", PlayerPanel.Subtitle to "subtitle",
            PlayerPanel.Audio to "audio", PlayerPanel.Speed to "speed", PlayerPanel.VideoScale to "video-scale",
            PlayerPanel.Episodes to "episodes", PlayerPanel.Chapters to "chapters",
            PlayerPanel.AudioOutput to "audio-output", PlayerPanel.Skip to "skip",
            PlayerPanel.Versions to "versions", PlayerPanel.PlaybackMode to "playback-mode",
            PlayerPanel.Toolbar to "toolbar", PlayerPanel.Diagnostics to "diagnostics")
        targets.forEach { (panel, suffix) ->
            assertEquals("player:settings-$suffix", PlayerPanel.More.returnFocusFor(panel))
            assertEquals(PlayerPanel.More.returnFocusFor(panel), PlayerPanel.Settings.returnFocusFor(panel))
        }
    }

    @Test fun allShortcutIconsAreDistinctAndOrderRemainsUnchanged() {
        assertEquals(PlayerToolbarAction.entries.size, PlayerToolbarAction.entries.map { it.glyph }.distinct().size)
        assertEquals(listOf(PlayerToolbarAction.SUBTITLE, PlayerToolbarAction.SPEED, PlayerToolbarAction.EPISODES),
            PlayerToolbarPreferences().pinned)
    }

    @Test fun shortcutDetailsContainCurrentValuesInsteadOfInstructions() {
        val state = PlayerUiState(speed = 1.5f)
        assertEquals("1.5×", PlayerToolbarAction.SPEED.detail(state))
        assertEquals("关闭", PlayerToolbarAction.SUBTITLE.detail(state))
        assertEquals("原画", PlayerToolbarAction.QUALITY.detail(state))
    }
}
