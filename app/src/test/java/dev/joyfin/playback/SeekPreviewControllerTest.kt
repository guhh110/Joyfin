package dev.joyfin.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SeekPreviewControllerTest {
    private class Fixture(scope: TestScope) {
        var env = SeekEnvironment(120_000, 3_600_000, true)
        val seeks = mutableListOf<Long>()
        var published: SeekPreviewState? = null
        val controller = SeekPreviewController(scope, { env }, { published = it }, {
            seeks += it
            env = env.copy(positionMs = it)
        })
    }

    @Test fun shortPressWaitsFromReleaseAndCommitsOnce() = runTest {
        val f = Fixture(this)
        f.controller.remoteDown(1)
        advanceTimeBy(299)
        assertTrue(f.seeks.isEmpty())
        f.controller.remoteUp(1)
        advanceTimeBy(599)
        assertTrue(f.seeks.isEmpty())
        advanceTimeBy(1); runCurrent()
        assertEquals(listOf(130_000L), f.seeks)
        assertFalse(f.published!!.active)
        advanceUntilIdle()
        assertNull(f.published)
    }

    @Test fun repeatedTapsAccumulateAndRestartDeadline() = runTest {
        val f = Fixture(this)
        repeat(3) {
            f.controller.remoteDown(1); f.controller.remoteUp(1)
            advanceTimeBy(200)
        }
        assertEquals(150_000L, f.published!!.targetMs)
        assertEquals(120_000L, f.published!!.baseMs)
        assertTrue(f.seeks.isEmpty())
        advanceUntilIdle()
        assertEquals(listOf(150_000L), f.seeks)
    }

    @Test fun holdAcceleratesButOnlySeeksAfterRelease() = runTest {
        val f = Fixture(this)
        f.controller.remoteDown(1)
        advanceTimeBy(299); runCurrent()
        assertEquals(130_000L, f.published!!.targetMs)
        advanceTimeBy(1); runCurrent()
        assertEquals(140_000L, f.published!!.targetMs)
        advanceTimeBy(599); runCurrent()
        assertEquals(170_000L, f.published!!.targetMs)
        assertEquals(10_000L, f.published!!.remoteStepMs)
        advanceTimeBy(1); runCurrent()
        assertEquals(30_000L, f.published!!.remoteStepMs)
        assertEquals(200_000L, f.published!!.targetMs)
        advanceTimeBy(899); runCurrent()
        assertEquals(30_000L, f.published!!.remoteStepMs)
        advanceTimeBy(1); runCurrent()
        assertEquals(60_000L, f.published!!.remoteStepMs)
        assertEquals(410_000L, f.published!!.targetMs)
        assertTrue(f.seeks.isEmpty())
        val target = f.published!!.targetMs
        f.controller.remoteUp(1)
        advanceUntilIdle()
        assertEquals(listOf(target), f.seeks)
    }

    @Test fun nativeRepeatsDoNotDuplicateAndLateKeyUpCannotStopReversal() = runTest {
        val f = Fixture(this)
        repeat(8) { f.controller.remoteDown(1) }
        assertEquals(130_000L, f.published!!.targetMs)
        f.controller.remoteDown(-1)
        f.controller.remoteUp(1)
        advanceTimeBy(300); runCurrent()
        assertEquals(110_000L, f.published!!.targetMs)
        f.controller.remoteUp(-1)
        advanceUntilIdle()
        assertEquals(listOf(110_000L), f.seeks)
    }

    @Test fun fastHoldMovesOverTwelveMinutesInThreeSecondsAndReversalResetsSpeed() = runTest {
        val f = Fixture(this)
        f.controller.remoteDown(1)
        advanceTimeBy(3000); runCurrent()
        assertEquals(770_000L, f.published!!.deltaMs)
        assertEquals(60_000L, f.published!!.remoteStepMs)
        val target = f.published!!.targetMs
        f.controller.remoteDown(-1)
        assertEquals(target - 10_000, f.published!!.targetMs)
        assertEquals(10_000L, f.published!!.remoteStepMs)
        f.controller.remoteUp(1)
        advanceTimeBy(299); runCurrent()
        assertEquals(target - 10_000, f.published!!.targetMs)
        advanceTimeBy(1); runCurrent()
        assertEquals(target - 20_000, f.published!!.targetMs)
        f.controller.remoteUp(-1)
        advanceTimeBy(599); runCurrent()
        assertTrue(f.seeks.isEmpty())
        advanceTimeBy(1); runCurrent()
        assertEquals(listOf(target - 20_000), f.seeks)
        advanceUntilIdle()
    }

    @Test fun cancelStopsHeldRepeatAndPendingCommit() = runTest {
        val f = Fixture(this)
        f.controller.remoteDown(1)
        advanceTimeBy(750)
        f.controller.cancel()
        f.controller.remoteUp(1)
        advanceUntilIdle()
        assertTrue(f.seeks.isEmpty())
        assertNull(f.published)
    }

    @Test fun explicitCommitDoesNotRunAgainAtTimeoutOrKeyUp() = runTest {
        val f = Fixture(this)
        f.controller.remoteDown(1); f.controller.remoteUp(1)
        f.controller.commit(); f.controller.commit(); f.controller.remoteUp(1)
        advanceUntilIdle()
        assertEquals(listOf(130_000L), f.seeks)
    }

    @Test fun touchSkipsAreImmediateAndFeedbackAccumulatesWithoutStaleClear() = runTest {
        val f = Fixture(this)
        f.controller.skipBy(10_000)
        assertEquals(listOf(130_000L), f.seeks)
        advanceTimeBy(700)
        f.controller.skipBy(10_000)
        assertEquals(listOf(130_000L, 140_000L), f.seeks)
        assertEquals(20_000L, f.published!!.deltaMs)
        advanceTimeBy(200)
        assertNotNull(f.published)
        f.controller.skipBy(-10_000)
        assertEquals(10_000L, f.published!!.deltaMs)
        advanceUntilIdle()
        assertNull(f.published)
    }

    @Test fun swipeAndTimelineNeverSeekUntilCommitAndCancelRestores() = runTest {
        val f = Fixture(this)
        f.controller.actions.beginSwipe()
        f.controller.swipeOffset(35_000)
        assertEquals(155_000L, f.published!!.targetMs)
        assertTrue(f.seeks.isEmpty())
        f.controller.cancel()
        assertEquals(120_000L, f.env.positionMs)
        f.controller.absolute(750_000)
        f.controller.absolute(500_000)
        assertTrue(f.seeks.isEmpty())
        f.controller.commit()
        advanceUntilIdle()
        assertEquals(listOf(500_000L), f.seeks)
    }

    @Test fun boundsAreClampedIncludingOverflowAndUnknownDurationCancels() = runTest {
        val f = Fixture(this)
        f.controller.skipBy(Long.MAX_VALUE)
        assertEquals(f.env.durationMs, f.seeks.last())
        f.controller.skipBy(Long.MIN_VALUE)
        assertEquals(0L, f.seeks.last())
        f.controller.remoteDown(-1); f.controller.remoteUp(-1)
        f.env = f.env.copy(durationMs = 0)
        advanceUntilIdle()
        assertEquals(2, f.seeks.size)
        assertNull(f.published)
    }

    @Test fun unavailablePlaybackCancelsAndNeverCommitsOldTarget() = runTest {
        val f = Fixture(this)
        f.controller.adjust(10_000)
        f.env = f.env.copy(allowed = false)
        advanceUntilIdle()
        f.controller.skipBy(10_000)
        assertNull(f.published)
        assertTrue(f.seeks.isEmpty())
    }
}
