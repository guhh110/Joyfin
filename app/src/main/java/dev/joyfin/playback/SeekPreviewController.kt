package dev.joyfin.playback

import kotlinx.coroutines.*

/** Timeline preview only: never pauses playback and never reports unconfirmed progress. */
enum class SeekInput {
    REMOTE,
    SWIPE,
    TIMELINE,
    TAP,
}

data class SeekPreviewState(
    val baseMs: Long,
    val targetMs: Long,
    val input: SeekInput,
    val active: Boolean = true,
    val remoteStepMs: Long? = null,
) {
    val deltaMs: Long
        get() = targetMs - baseMs
}

data class SeekEnvironment(val positionMs: Long, val durationMs: Long, val allowed: Boolean)

data class SeekPreviewActions(
    val adjust: (Long) -> Unit,
    val beginSwipe: () -> Unit,
    val swipeOffset: (Long) -> Unit,
    val absolute: (Long) -> Unit,
    val commit: () -> Unit,
    val cancel: () -> Unit,
    val remoteDown: (Int) -> Unit = { adjust(it * 10_000L) },
    val remoteUp: (Int) -> Unit = {},
    val skipBy: (Long) -> Unit = { adjust(it); commit() },
)

class SeekPreviewController(
    private val scope: CoroutineScope,
    private val environment: () -> SeekEnvironment,
    private val publish: (SeekPreviewState?) -> Unit,
    private val seek: (Long) -> Unit,
) {
    var state: SeekPreviewState? = null
        private set

    private var timer: Job? = null
    private var remoteDirection = 0
    val actions =
        SeekPreviewActions(
            ::adjust,
            { begin(SeekInput.SWIPE) },
            ::swipeOffset,
            ::absolute,
            ::commit,
            ::cancel,
            ::remoteDown,
            ::remoteUp,
            ::skipBy,
        )

    private fun show(value: SeekPreviewState?) {
        state = value
        publish(value)
    }

    private fun begin(input: SeekInput): Boolean {
        val env = environment()
        if (!env.allowed || env.durationMs <= 0) {
            cancel()
            return false
        }
        timer?.cancel()
        remoteDirection = 0
        val position = env.positionMs.coerceIn(0, env.durationMs)
        show(SeekPreviewState(position, position, input))
        return true
    }

    fun adjust(deltaMs: Long) {
        if (!allowed()) {
            cancel()
            return
        }
        if (state?.active != true || state?.input != SeekInput.REMOTE)
            if (!begin(SeekInput.REMOTE)) return
        timer?.cancel()
        remoteDirection = 0
        val value = requireNotNull(state)
        show(
            value.copy(targetMs = shifted(value.targetMs, deltaMs), remoteStepMs = null),
        )
        scheduleCommit()
    }

    private fun allowed(): Boolean = environment().let { it.allowed && it.durationMs > 0 }

    private fun shifted(baseMs: Long, deltaMs: Long): Long {
        val duration = environment().durationMs.coerceAtLeast(0)
        val base = baseMs.coerceIn(0, duration)
        return base + deltaMs.coerceIn(-base, duration - base)
    }

    /** Touch buttons/double taps execute immediately; only the feedback is accumulated. */
    fun skipBy(deltaMs: Long) {
        if (!allowed()) { cancel(); return }
        timer?.cancel()
        remoteDirection = 0
        val previous = state?.takeIf { !it.active && it.input == SeekInput.TAP }
        val position = previous?.targetMs ?: environment().positionMs.coerceIn(0, environment().durationMs)
        val target = shifted(position, deltaMs)
        show(SeekPreviewState(previous?.baseMs ?: position, target, SeekInput.TAP, active = false))
        if (target != position) seek(target)
        clearFeedbackAfter(800)
    }

    /** Own the repeat clock so different remotes' native repeat rates behave identically. */
    fun remoteDown(direction: Int) {
        if (direction != -1 && direction != 1) return
        val env = environment()
        if (!env.allowed || env.durationMs <= 0) {
            cancel()
            return
        }
        if (remoteDirection == direction) return
        if (state?.active != true || state?.input != SeekInput.REMOTE)
            if (!begin(SeekInput.REMOTE)) return
        timer?.cancel()
        remoteDirection = direction
        fun step(stepMs: Long) {
            val value = requireNotNull(state)
            show(value.copy(
                targetMs = shifted(value.targetMs, direction * stepMs),
                remoteStepMs = stepMs,
            ))
        }
        step(10_000)
        timer = scope.launch {
            var heldMs = 300L
            delay(heldMs)
            while (isActive && remoteDirection == direction) {
                val current = environment()
                if (!current.allowed || current.durationMs <= 0) {
                    this@SeekPreviewController.cancel()
                    return@launch
                }
                step(when {
                    heldMs >= 1800 -> 60_000
                    heldMs >= 900 -> 30_000
                    else -> 10_000
                })
                delay(150)
                heldMs += 150
            }
        }
    }

    fun remoteUp(direction: Int) {
        // A late key-up from the previous direction must not stop a reversed hold.
        if (remoteDirection != direction || direction == 0) return
        timer?.cancel()
        remoteDirection = 0
        val value = state?.takeIf { it.active && it.input == SeekInput.REMOTE } ?: return
        show(value.copy(remoteStepMs = null))
        scheduleCommit()
    }

    private fun scheduleCommit() {
        timer = scope.launch {
            delay(600)
            commit()
        }
    }

    fun swipeOffset(offsetMs: Long) {
        val value = state?.takeIf { it.active && it.input == SeekInput.SWIPE } ?: return
        if (!allowed()) {
            cancel()
            return
        }
        show(value.copy(targetMs = shifted(value.baseMs, offsetMs)))
    }

    fun absolute(targetMs: Long) {
        if (state?.active != true || state?.input != SeekInput.TIMELINE)
            if (!begin(SeekInput.TIMELINE)) return
        if (!allowed()) {
            cancel()
            return
        }
        timer?.cancel()
        remoteDirection = 0
        show(requireNotNull(state).copy(targetMs = targetMs.coerceIn(0, environment().durationMs)))
    }

    fun commit() {
        val value = state?.takeIf { it.active } ?: return
        timer?.cancel()
        if (!allowed()) {
            cancel()
            return
        }
        val target = value.targetMs.coerceIn(0, environment().durationMs)
        remoteDirection = 0
        show(value.copy(targetMs = target, active = false, remoteStepMs = null))
        seek(target)
        clearFeedbackAfter(600)
    }

    private fun clearFeedbackAfter(durationMs: Long) {
        timer = scope.launch {
            delay(durationMs)
            show(null)
        }
    }

    fun cancel() {
        timer?.cancel()
        timer = null
        remoteDirection = 0
        show(null)
    }
}
