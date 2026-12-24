package com.liftnotch.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long to rest after each set. */
const val REST_SECONDS = 90

/**
 * Counts down the rest between sets. Call it from the main thread.
 *
 * It remembers when the rest ends instead of counting ticks, so it is still right after
 * the app has been suspended in the background.
 */
class RestTimer internal constructor(private val clock: Clock, private val scope: CoroutineScope) {
    /** Runs for as long as the app does. */
    constructor() : this(Clock.System, MainScope())

    private val _remainingSeconds = MutableStateFlow(0)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private var countdown: Job? = null

    /** Replaces the countdown that is already running, if any. */
    fun start(seconds: Int) {
        countdown?.cancel()
        val endsAt = clock.now() + seconds.seconds
        _remainingSeconds.value = seconds

        countdown = scope.launch {
            while (true) {
                val timeLeft = endsAt - clock.now()
                val secondsLeft = timeLeft.roundedUpToSeconds()
                _remainingSeconds.value = secondsLeft
                if (secondsLeft == 0) break
                // Wake up exactly when the displayed second changes
                delay(timeLeft - (secondsLeft - 1).seconds)
            }
        }
    }

    fun stop() {
        countdown?.cancel()
        _remainingSeconds.value = 0
    }
}

private fun Duration.roundedUpToSeconds(): Int =
    ((inWholeMilliseconds + 999) / 1000).toInt().coerceAtLeast(0)
