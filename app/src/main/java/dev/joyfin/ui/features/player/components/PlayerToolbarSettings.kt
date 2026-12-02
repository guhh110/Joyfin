package dev.joyfin.ui.features.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.data.PlayerToolbarAction
import dev.joyfin.data.PlayerToolbarPreferences
import dev.joyfin.playback.PlayerActions
import dev.joyfin.playback.PlayerUiState
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.LocalScreenFocus
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.theme.Palette

@Composable
internal fun PlayerMoreContent(
    ui: PlayerUiState,
    actions: PlayerActions,
    onPanel: (PlayerPanel) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerSettingsContent(ui, actions, onPanel, onDismiss)
}

@Composable
internal fun PlayerToolbarSettings(ui: PlayerUiState, actions: PlayerActions) {
    val value = ui.toolbar
    val pinned = value.pinned
    val television = LocalDeviceLayout.current.television
    val focus = LocalScreenFocus.current
    var focusRequest by remember { mutableStateOf<ToolbarToggleFocus?>(null) }
    fun toggle(action: PlayerToolbarAction) {
        val next = value.toggle(action)
        if (next == value) return
        if (television && focus?.target?.invoke() == action.toggleFocusKey) {
            val removing = action in pinned
            val previousGroup = if (removing) pinned else value.moreActions()
            val remainingGroup = if (removing) next.pinned else next.moreActions()
            val index = previousGroup.indexOf(action)
            // Stay in the edited section: next item, previous item, then a nearby fallback.
            val neighbor = remainingGroup.getOrNull(index) ?: remainingGroup.lastOrNull()
                ?: if (removing) next.moreActions().firstOrNull() else null
            focusRequest = ToolbarToggleFocus(next.pinned, action.toggleFocusKey,
                neighbor?.toggleFocusKey ?: "player:toolbar-reset")
        }
        actions.setToolbarPreferences(next)
    }
    LaunchedEffect(pinned, focusRequest) {
        val request = focusRequest ?: return@LaunchedEffect
        if (pinned != request.pinned) return@LaunchedEffect
        withFrameNanos {}
        // Do not overwrite navigation entered while the preference update was pending.
        if (focus?.target?.invoke() == request.from) {
            focus.requesters[request.to]?.let { requester ->
                focus.rememberTarget(request.to)
                requester.requestFocus()
            }
        }
        focusRequest = null
    }
    ToolbarPreview(pinned)
    val ordered = (pinned + PlayerToolbarAction.entries).distinct()
    if (pinned.isEmpty()) {
        ToolbarSectionTitle("已固定")
    }
    // Keep row identities stable while their section or order changes.
    ordered.forEachIndexed { position, action -> key(action) {
        val index = pinned.indexOf(action)
        if (position == 0 && index >= 0) ToolbarSectionTitle("已固定")
        if (position == pinned.size) ToolbarSectionTitle("未固定")
        val shape = RoundedCornerShape(12.dp)
        Row(
            Modifier.fillMaxWidth()
                .background(Palette.Surface, shape)
                .border(.5.dp, Palette.Line, shape)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FocusSurface(
                { toggle(action) },
                Modifier.weight(1f).heightIn(min = 48.dp).focusTarget(action.toggleFocusKey)
                    .semantics { contentDescription = "${action.label}，${if (index >= 0) "第 ${index + 1} 项，点击移入更多" else "点击固定到控制栏"}" },
                selected = index >= 0,
                transparent = true,
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(32.dp).background(Palette.Text.copy(alpha = .06f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center) {
                        AppIcon(action.glyph, Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(action.label, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (index >= 0) {
                ToolbarOrderButton(action, before = true, enabled = index > 0) {
                    actions.setToolbarPreferences(value.move(action, -1))
                }
                ToolbarOrderButton(action, before = false, enabled = index < pinned.lastIndex) {
                    actions.setToolbarPreferences(value.move(action, 1))
                }
            }
        }
    } }
    ActionButton("恢复默认控制栏", { actions.setToolbarPreferences(PlayerToolbarPreferences()) },
        Modifier.fillMaxWidth().focusTarget("player:toolbar-reset"), icon = Glyph.Refresh,
        quiet = true)
}

private data class ToolbarToggleFocus(
    val pinned: List<PlayerToolbarAction>,
    val from: String,
    val to: String,
)

@Composable
private fun ToolbarSectionTitle(title: String) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ToolbarOrderButton(action: PlayerToolbarAction, before: Boolean, enabled: Boolean, onClick: () -> Unit) {
    FocusSurface(onClick,
        Modifier.size(48.dp)
            .focusTarget("player:toolbar:${action.name}:${if (before) "before" else "after"}")
            .semantics { contentDescription = "${action.label}${if (before) "前移" else "后移"}" },
        enabled = enabled, transparent = true,
    ) { AppIcon(if (before) Glyph.Back else Glyph.Next, Modifier.size(16.dp),
        color = Palette.Text.copy(alpha = if (enabled) .9f else .2f)) }
}

@Composable
private fun ToolbarPreview(pinned: List<PlayerToolbarAction>) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().background(Palette.Text.copy(alpha = .04f), shape)
        .border(.5.dp, Palette.Line, shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caption("控制栏预览", color = Palette.Text)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            pinned.forEach { action -> key(action) {
                Box(Modifier.size(48.dp).semantics { contentDescription = action.label }, contentAlignment = Alignment.Center) {
                    AppIcon(action.glyph, Modifier.size(20.dp))
                }
            } }
            Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppIcon(Glyph.More, Modifier.size(20.dp), color = Palette.Muted)
            }
        }
    }
}
