package com.makerazoooz.autoclicker.timer

import com.makerazoooz.autoclicker.data.model.TimerConfig
import com.makerazoooz.autoclicker.data.model.TimerMode
import com.makerazoooz.autoclicker.data.model.TimerState
import com.makerazoooz.autoclicker.data.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Low-overhead precision timer engine using monotonic clock (`timeProvider`) to avoid drift.
 * Cancels its coroutine completely when paused, idle, or finished to save battery & CPU.
 */
class PrecisionTimerEngine(
    private val scope: CoroutineScope,
    private val timeProvider: () -> Long = { System.nanoTime() / 1_000_000L },
    private val onCycleFinished: () -> Unit = {},
) {
    private var config: TimerConfig = TimerConfig()
    private var tickJob: Job? = null
    private var runStartAnchorMs: Long = 0L
    private var accumulatedElapsedMs: Long = 0L
    private var powerSavingMode: Boolean = true

    private val _state = MutableStateFlow(
        TimerState(
            status = TimerStatus.IDLE,
            displayMillis = config.totalMillis,
            targetMillis = config.totalMillis,
            mode = config.mode,
        ),
    )
    val state: StateFlow<TimerState> = _state.asStateFlow()

    fun updateConfig(newConfig: TimerConfig, powerSaving: Boolean = powerSavingMode) {
        config = newConfig
        powerSavingMode = powerSaving
        if (_state.value.status == TimerStatus.IDLE || _state.value.status == TimerStatus.FINISHED) {
            accumulatedElapsedMs = 0L
            val initialDisplay = if (config.mode == TimerMode.COUNTDOWN) config.totalMillis else 0L
            _state.value = TimerState(
                status = TimerStatus.IDLE,
                displayMillis = initialDisplay,
                targetMillis = config.totalMillis,
                mode = config.mode,
                cyclesCompleted = 0,
            )
        } else {
            _state.value = _state.value.copy(
                targetMillis = config.totalMillis,
                mode = config.mode,
            )
        }
    }

    fun setPowerSaving(enabled: Boolean) {
        powerSavingMode = enabled
    }

    fun start() {
        val current = _state.value
        if (current.status == TimerStatus.RUNNING) return

        if (config.mode == TimerMode.COUNTDOWN && config.totalMillis <= 0L) {
            _state.value = current.copy(
                status = TimerStatus.FINISHED,
                displayMillis = 0L,
            )
            onCycleFinished()
            return
        }

        if (current.status == TimerStatus.FINISHED) {
            accumulatedElapsedMs = 0L
        }

        runStartAnchorMs = timeProvider()
        _state.value = current.copy(
            status = TimerStatus.RUNNING,
            targetMillis = config.totalMillis,
            mode = config.mode,
        )

        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val now = timeProvider()
                val elapsed = accumulatedElapsedMs + (now - runStartAnchorMs).coerceAtLeast(0L)
                val target = config.totalMillis

                when (config.mode) {
                    TimerMode.COUNTDOWN -> {
                        val remaining = (target - elapsed).coerceAtLeast(0L)
                        if (remaining <= 0L) {
                            val cycles = _state.value.cyclesCompleted + 1
                            onCycleFinished()
                            if (config.repeatEnabled && target > 0L) {
                                accumulatedElapsedMs = 0L
                                runStartAnchorMs = now
                                _state.value = _state.value.copy(
                                    displayMillis = target,
                                    cyclesCompleted = cycles,
                                )
                            } else {
                                accumulatedElapsedMs = target
                                _state.value = _state.value.copy(
                                    status = TimerStatus.FINISHED,
                                    displayMillis = 0L,
                                    cyclesCompleted = cycles,
                                )
                                break
                            }
                        } else {
                            _state.value = _state.value.copy(displayMillis = remaining)
                        }
                    }

                    TimerMode.STOPWATCH -> {
                        if (target > 0L && elapsed >= target) {
                            val cycles = _state.value.cyclesCompleted + 1
                            onCycleFinished()
                            if (config.repeatEnabled) {
                                accumulatedElapsedMs = 0L
                                runStartAnchorMs = now
                                _state.value = _state.value.copy(
                                    displayMillis = 0L,
                                    cyclesCompleted = cycles,
                                )
                            } else {
                                accumulatedElapsedMs = target
                                _state.value = _state.value.copy(
                                    status = TimerStatus.FINISHED,
                                    displayMillis = target,
                                    cyclesCompleted = cycles,
                                )
                                break
                            }
                        } else {
                            _state.value = _state.value.copy(displayMillis = elapsed)
                        }
                    }
                }

                // Throttle UI refresh responsibly to avoid unnecessary CPU wakeups
                val intervalMs = when {
                    !config.showMilliseconds -> 250L
                    powerSavingMode -> 55L
                    else -> 25L
                }
                delay(intervalMs)
            }
        }
    }

    fun pause() {
        if (_state.value.status != TimerStatus.RUNNING) return
        accumulatedElapsedMs += (timeProvider() - runStartAnchorMs).coerceAtLeast(0L)
        tickJob?.cancel()
        tickJob = null
        val display = if (config.mode == TimerMode.COUNTDOWN) {
            (config.totalMillis - accumulatedElapsedMs).coerceAtLeast(0L)
        } else {
            accumulatedElapsedMs
        }
        _state.value = _state.value.copy(
            status = TimerStatus.PAUSED,
            displayMillis = display,
        )
    }

    fun toggleStartPause() {
        if (_state.value.status == TimerStatus.RUNNING) pause() else start()
    }

    fun reset() {
        tickJob?.cancel()
        tickJob = null
        accumulatedElapsedMs = 0L
        val initialDisplay = if (config.mode == TimerMode.COUNTDOWN) config.totalMillis else 0L
        _state.value = TimerState(
            status = TimerStatus.IDLE,
            displayMillis = initialDisplay,
            targetMillis = config.totalMillis,
            mode = config.mode,
            cyclesCompleted = 0,
        )
    }

    fun release() {
        tickJob?.cancel()
        tickJob = null
    }
}
