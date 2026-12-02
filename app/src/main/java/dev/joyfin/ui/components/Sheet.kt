package dev.joyfin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.RememberSelectionFocus
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.layout.mobile.MobileSheetLayout
import dev.joyfin.ui.layout.tv.TvSheetLayout
import dev.joyfin.ui.theme.Palette

@Composable
fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    side: Boolean = LocalDeviceLayout.current.television,
    bottom: Boolean = false,
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    scrollContent: Boolean = true,
    preferredWidth: androidx.compose.ui.unit.Dp? = null,
    header: (@Composable RowScope.() -> Unit)? = null,
    initialFocus: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val layout: @Composable () -> Unit = {
            if (LocalDeviceLayout.current.television)
                TvSheetLayout(title, onDismiss, side && !bottom, bottom, modifier, actions, scrollContent, preferredWidth, header, content)
            else MobileSheetLayout(title, onDismiss, side, modifier, actions, scrollContent, header, content)
        }
        // Request focus from the dialog window, and keep its close button in the same focus scope.
        if (initialFocus != null) RememberSelectionFocus(initialFocus, layout) else layout()
    }
}

@Composable
fun ChoiceRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    selected: Boolean = false,
    enabled: Boolean = true,
    chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    selectionFeedback: Boolean = true,
    onClick: () -> Unit,
) {
    FocusSurface(
        onClick,
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        selected = selected,
        selectionFeedback = selectionFeedback,
        enabled = enabled,
        transparent = true,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArtworkText(
                    title,
                    color = if (enabled) Palette.Text else Palette.Muted,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    shadowEnabled = enabled,
                )
                if (subtitle.isNotBlank()) Caption(subtitle)
            }
            if (chevron) AppIcon(Glyph.Next, Modifier.size(18.dp), color = Palette.Muted)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmInitiallyFocused: Boolean = false,
) {
    RememberSelectionFocus(if (confirmInitiallyFocused) "confirm:confirm" else "confirm:cancel") {
        Sheet(title, onDismiss, side = false, actions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("取消", onDismiss, Modifier.weight(1f).focusTarget("confirm:cancel"))
                ActionButton("确认", onConfirm, Modifier.weight(1f).focusTarget("confirm:confirm"), primary = true)
            }
        }) {}
    }
}
