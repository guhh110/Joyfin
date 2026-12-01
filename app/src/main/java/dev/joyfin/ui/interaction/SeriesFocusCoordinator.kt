package dev.joyfin.ui.interaction

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.testTag
import dev.joyfin.ui.device.LocalDeviceLayout

/** Only explicit navigation events request focus. Resource updates never create an event. */
@Stable
class DetailFocusCoordinator(
    private val remembered: () -> String,
    private val save: (String) -> Unit,
) {
    val attached = mutableStateMapOf<String, FocusRequester>()
    // TV pages mount their destination before the route restores a card or dialog return target.
    var reveal by mutableStateOf<(suspend (String) -> Unit)?>(null)
    var pending by mutableStateOf<String?>(remembered().takeIf { it.isNotBlank() })
        private set

    val target: String
        get() = remembered()

    fun move(key: String) {
        pending = key
    }

    fun focused(key: String) {
        save(key)
        pending = null
    }
}

// Keep existing series call sites compatible while movie and series share the pager.
typealias SeriesFocusCoordinator = DetailFocusCoordinator
val LocalDetailFocusEnabled = staticCompositionLocalOf { true }
val LocalSeriesFocusEnabled = LocalDetailFocusEnabled

@Composable
fun Modifier.seriesFocus(
    key: String,
    coordinator: SeriesFocusCoordinator,
    onFocused: () -> Unit = {},
): Modifier = detailFocus(key, coordinator, onFocused)

@Composable
fun Modifier.detailFocus(
    key: String,
    coordinator: DetailFocusCoordinator,
    onFocused: () -> Unit = {},
): Modifier {
    if (!LocalDeviceLayout.current.television) return testTag(key)
    val requester = remember { FocusRequester() }
    val screen = LocalScreenFocus.current
    val enabled = LocalDetailFocusEnabled.current
    val latest by rememberUpdatedState(onFocused)
    DisposableEffect(coordinator, screen, key) {
        coordinator.attached[key] = requester
        // The overlaid app header lives outside the series subtree; share its explicit entry targets.
        screen?.requesters?.put(key, requester)
        onDispose {
            if (coordinator.attached[key] === requester) coordinator.attached.remove(key)
            if (screen?.requesters?.get(key) === requester) screen.requesters.remove(key)
        }
    }
    return testTag(key).focusProperties { canFocus = enabled }.focusRequester(requester).onFocusChanged {
        if (it.isFocused) {
            coordinator.focused(key)
            screen?.rememberTarget?.invoke(key)
            latest()
        }
    }
}

fun seriesPersonFocusKey(person: dev.joyfin.data.Person): String =
    "series:person:${person.id}:${person.name}:${person.role}"
