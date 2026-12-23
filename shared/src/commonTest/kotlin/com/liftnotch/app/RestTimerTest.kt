package com.liftnotch.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerTest {

    /** Follows the test's virtual time, plus any time spent suspended in the background. */
    private class FakeClock(private val testScope: TestScope) : Clock {
        var timeInBackground: Duration = Duration.ZERO

        override fun now(): Instant =
            Instant.fromEpochMilliseconds(testScope.currentTime) + timeInBackground
    }

    private fun TestScope.wait(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun showsTheFullTimeRightAway() = runTest {
        val timer = RestTimer(FakeClock(this), backgroundScope)

        timer.start(seconds = 90)

        assertEquals(90, timer.remainingSeconds.value)
    }

    @Test
    fun countsDownEverySecond() = runTest {
        val timer = RestTimer(FakeClock(this), backgroundScope)
        timer.start(seconds = 90)

        wait(1.seconds)
        assertEquals(89, timer.remainingSeconds.value)

        wait(1.seconds)
        assertEquals(88, timer.remainingSeconds.value)
    }

    @Test
    fun stopsAtZero() = runTest {
        val timer = RestTimer(FakeClock(this), backgroundScope)
        timer.start(seconds = 3)

        wait(10.seconds)

        assertEquals(0, timer.remainingSeconds.value)
    }

    @Test
    fun catchesUpAfterTheBackground() = runTest {
        val clock = FakeClock(this)
        val timer = RestTimer(clock, backgroundScope)
        timer.start(seconds = 90)
        wait(10.seconds)

        clock.timeInBackground = 60.seconds
        wait(1.seconds)

        assertEquals(19, timer.remainingSeconds.value)
    }

    @Test
    fun isFinishedIfTimeRanOutInTheBackground() = runTest {
        val clock = FakeClock(this)
        val timer = RestTimer(clock, backgroundScope)
        timer.start(seconds = 90)
        runCurrent()

        clock.timeInBackground = 300.seconds
        wait(1.seconds)

        assertEquals(0, timer.remainingSeconds.value)
    }

    @Test
    fun ticksOnWholeSecondsAfterTheBackground() = runTest {
        val clock = FakeClock(this)
        val timer = RestTimer(clock, backgroundScope)
        timer.start(seconds = 90)
        runCurrent()
        clock.timeInBackground = 500.milliseconds

        wait(1.seconds) // 88.5 s left
        assertEquals(89, timer.remainingSeconds.value)

        wait(500.milliseconds) // 88 s left
        assertEquals(88, timer.remainingSeconds.value)
    }

    @Test
    fun startingAgainReplacesTheOldCountdown() = runTest {
        val timer = RestTimer(FakeClock(this), backgroundScope)
        timer.start(seconds = 90)
        wait(10.seconds)

        timer.start(seconds = 30)
        wait(1.seconds)

        assertEquals(29, timer.remainingSeconds.value)
    }

    @Test
    fun stopEndsTheCountdown() = runTest {
        val timer = RestTimer(FakeClock(this), backgroundScope)
        timer.start(seconds = 90)
        wait(10.seconds)

        timer.stop()
        assertEquals(0, timer.remainingSeconds.value)

        wait(5.seconds)
        assertEquals(0, timer.remainingSeconds.value)
    }
}
