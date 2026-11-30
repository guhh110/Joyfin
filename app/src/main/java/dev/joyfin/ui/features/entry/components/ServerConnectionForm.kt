package dev.joyfin.ui.features.entry.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.focusTarget

@Composable
internal fun ColumnScope.ServerConnectionForm(
    address: TextFieldState,
    busy: Boolean,
    error: String?,
    onConnect: () -> Unit,
    onCancel: () -> Unit,
    onDiscover: (() -> Unit)? = null,
) {
    val tv = LocalDeviceLayout.current.television
    if (!tv) {
        EntryTitle("连接媒体库")
    }
    EntryTextField(
        "服务器地址",
        address,
        "https://media.example.com",
        Modifier.focusTarget("auth:input", tv || !busy),
        enabled = !busy,
        uri = true,
        error = error,
        showErrorText = false,
        onSubmit = onConnect,
    )
    if (!busy && error != null) EntryRequestFeedback(busy = false, error = error)
    EntryButton(
        if (busy) "取消连接" else "连接服务器",
        { if (busy) onCancel() else onConnect() },
        Modifier.focusTarget("auth:submit"),
        busy = busy,
        enabledWhileBusy = true,
    )
    if (onDiscover != null) EntryButton("查找局域网服务器", onDiscover,
        Modifier.focusTarget("auth:discover"), quiet = true, enabled = !busy)
}
