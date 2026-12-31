package com.guhh.joyfin

import com.guhh.joyfin.feature.player.DpadSeekController
import org.junit.Assert.*
import org.junit.Test

class DpadSeekControllerTest {
    @Test
    fun tapIsSingleStepAndSingleCommit() {
        var position = 100000L
        var reports = 0
        val control =
            DpadSeekController(
                {
                    position += it * 1000L
                    position
                },
                { reports++ },
            )
        control.down(1, 0, 0)
        control.down(1, 1, 100)
        control.up(1)
        control.up(1)
        assertEquals(110000L, position)
        assertEquals(1, reports)
        assertFalse(control.feedback.value!!.holding)
    }

    @Test
    fun holdAcceleratesThrottlesRepeatsAndStopsOnRelease() {
        val steps = mutableListOf<Int>()
        var reports = 0
        val control =
            DpadSeekController(
                {
                    steps += it
                    0L
                },
                { reports++ },
            )
        control.down(-1, 0, 0)
        control.down(-1, 1, 500)
        control.down(-1, 2, 550)
        control.down(-1, 3, 2000)
        control.down(-1, 4, 5000)
        control.up(-1)
        control.down(-1, 5, 5500)
        assertEquals(listOf(-10, -10, -30, -60), steps)
        assertEquals(1, reports)
        assertFalse(control.active)
    }

    @Test
    fun reversalCancellationAndUnavailableMediaDoNotLeakActions() {
        val steps = mutableListOf<Int>()
        var reports = 0
        val control =
            DpadSeekController(
                {
                    steps += it
                    0L
                },
                { reports++ },
            )
        control.down(1, 0, 0)
        control.down(-1, 0, 200)
        control.up(1)
        assertTrue(control.active)
        control.cancel()
        control.down(-1, 8, 6000)
        assertEquals(listOf(10, -10), steps)
        assertEquals(2, reports)
        assertNull(control.feedback.value)
        val unavailable = DpadSeekController({ null }, { error("No seek to report") })
        unavailable.down(1, 0, 0)
        unavailable.up(1)
        assertNull(unavailable.feedback.value)
    }
}
