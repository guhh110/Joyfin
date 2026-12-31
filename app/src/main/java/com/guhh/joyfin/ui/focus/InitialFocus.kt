package com.guhh.joyfin.ui.focus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned

/** Requests focus once the target actually participates in layout, without frame delays. */
@Composable fun Modifier.initialFocus(): Modifier = restoreFocus(true)

@Composable
fun Modifier.restoreFocus(shouldRestore: Boolean): Modifier {
    val requester = remember { FocusRequester() }
    var requested by remember(shouldRestore) { mutableStateOf(false) }
    return this.focusRequester(requester).onGloballyPositioned {
        if (shouldRestore && !requested) {
            requested = requester.requestFocus()
        }
    }
}
