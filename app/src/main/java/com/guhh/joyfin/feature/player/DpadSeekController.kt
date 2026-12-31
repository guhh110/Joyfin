package com.guhh.joyfin.feature.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SeekFeedback(
    val direction: Int,
    val stepSeconds: Int,
    val targetMs: Long,
    val holding: Boolean,
)

/** Android supplies held-key repeats. No timer can continue seeking after a lost key-up. */
internal class DpadSeekController(
    private val seek: (Int) -> Long?,
    private val commit: () -> Unit,
) {
    private var direction = 0
    private var startedAt = 0L
    private var lastStepAt = 0L
    private var changed = false
    private val state = MutableStateFlow<SeekFeedback?>(null)
    val feedback = state.asStateFlow()
    val active
        get() = direction != 0

    fun down(value: Int, repeat: Int, timeMs: Long) {
        require(value == -1 || value == 1)
        if (repeat == 0) {
            finish()
            direction = value
            startedAt = timeMs
            lastStepAt = timeMs
            step(10)
        } else if (direction == value && timeMs - startedAt >= 400 && timeMs - lastStepAt >= 250) {
            lastStepAt = timeMs
            step(
                when {
                    timeMs - startedAt >= 5000 -> 60
                    timeMs - startedAt >= 2000 -> 30
                    else -> 10
                }
            )
        }
    }

    private fun step(seconds: Int) {
        val target = seek(seconds * direction) ?: return
        changed = true
        state.value = SeekFeedback(direction, seconds, target, holding = true)
    }

    fun up(value: Int) {
        if (value == direction) finish()
    }

    fun finish() {
        direction = 0
        if (changed) commit()
        changed = false
        state.value = state.value?.copy(holding = false)
    }

    fun cancel() {
        finish()
        state.value = null
    }

    fun clearFeedback() {
        if (!active) state.value = null
    }
}
