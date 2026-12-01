package dev.joyfin.ui.interaction

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalWindowInfo
import dev.joyfin.ui.device.LocalDeviceLayout

class ScreenFocus(val target: () -> String, val rememberTarget: (String) -> Unit) {
    internal val requesters = mutableMapOf<String, FocusRequester>()
    internal var contentEntry: (() -> Unit)? = null

    fun restore() {
        requesters[target()]?.requestFocus()
    }
}

val LocalScreenFocus = staticCompositionLocalOf<ScreenFocus?> { null }

@Composable
fun RememberScreenFocus(initial: String, reuseParent: Boolean = false, content: @Composable () -> Unit) {
    if (reuseParent && LocalScreenFocus.current != null) {
        content()
        return
    }
    var target by rememberSaveable { mutableStateOf(initial) }
    val memory = remember { ScreenFocus({ target }) { target = it } }
    val window = LocalWindowInfo.current
    val tv = LocalDeviceLayout.current.television
    LaunchedEffect(window.isWindowFocused) {
        if (tv && window.isWindowFocused) {
            withFrameNanos { }
            memory.restore()
        }
    }
    CompositionLocalProvider(LocalScreenFocus provides memory, content = content)
}

/** A selector opens on its current value, even if the dialog first focuses its close button. */
@Composable
fun RememberSelectionFocus(initial: String, content: @Composable () -> Unit) {
    key(initial) {
        RememberScreenFocus(initial) {
            val memory = LocalScreenFocus.current
            val television = LocalDeviceLayout.current.television
            LaunchedEffect(television) {
                if (television) {
                    withFrameNanos {}
                    memory?.requesters?.get(initial)?.requestFocus()
                }
            }
            content()
        }
    }
}

/** Restore the last target when a page re-enters composition, never on ordinary recomposition. */
@Composable
fun Modifier.focusTarget(key: String, enabled: Boolean = true): Modifier {
    if (!LocalDeviceLayout.current.television) return this.testTag(key)
    val memory = LocalScreenFocus.current
    val requester = remember { FocusRequester() }
    val television = LocalDeviceLayout.current.television
    DisposableEffect(memory, key, requester) {
        memory?.requesters?.put(key, requester)
        onDispose { if (memory?.requesters?.get(key) === requester) memory.requesters.remove(key) }
    }
    LaunchedEffect(enabled) {
        // Only the remembered target needs a frame callback. New off-target cards must not
        // enqueue restoration work while an entire row is entering composition.
        if (television && enabled && memory?.target?.invoke() == key) {
            withFrameNanos {}
            // Re-check after attachment: the user may have moved focus while this target was
            // disabled.
            if (memory.target() == key) requester.requestFocus()
        }
    }
    return this.testTag(key).focusRequester(requester).onFocusChanged {
        if (it.isFocused) memory?.rememberTarget?.invoke(key)
    }
}
