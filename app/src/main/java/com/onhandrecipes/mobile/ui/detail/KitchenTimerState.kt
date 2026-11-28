package com.onhandrecipes.mobile.ui.detail

/**
 * Immutable model and pure state transitions for the built-in multi-timer
 * kitchen countdown engine inside the recipe detail view.
 */
data class KitchenTimer(
    val id: String,
    val label: String,
    val stepNumber: String? = null,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean = true,
) {
    val isFinished: Boolean
        get() = remainingSeconds <= 0

    val progress: Float
        get() = if (totalSeconds <= 0) 1f else (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

object KitchenTimerEngine {

    /**
     * Starts a new timer or restarts an existing timer with the same [id] (e.g. for the same step).
     * Returns the updated list and the ID of the started timer.
     */
    fun startOrRestart(
        timers: List<KitchenTimer>,
        label: String,
        stepNumber: String?,
        durationSeconds: Int,
        id: String = defaultId(label, stepNumber, durationSeconds, timers.size),
    ): Pair<List<KitchenTimer>, String> {
        val clamped = durationSeconds.coerceIn(1, 43200)
        val newTimer = KitchenTimer(
            id = id,
            label = label,
            stepNumber = stepNumber,
            totalSeconds = clamped,
            remainingSeconds = clamped,
            isRunning = true,
        )
        val updated = if (timers.any { it.id == id }) {
            timers.map { if (it.id == id) newTimer else it }
        } else {
            listOf(newTimer) + timers
        }
        return updated to id
    }

    /**
     * Advances all running timers by 1 second.
     * Returns the updated list along with any timers that transitioned to `0` on this tick.
     */
    fun tick(timers: List<KitchenTimer>): Pair<List<KitchenTimer>, List<KitchenTimer>> {
        if (timers.none { it.isRunning && it.remainingSeconds > 0 }) {
            return timers to emptyList()
        }
        val newlyFinished = mutableListOf<KitchenTimer>()
        val updated = timers.map { timer ->
            if (!timer.isRunning || timer.remainingSeconds <= 0) {
                timer
            } else {
                val nextRemaining = (timer.remainingSeconds - 1).coerceAtLeast(0)
                val nextTimer = timer.copy(
                    remainingSeconds = nextRemaining,
                    isRunning = nextRemaining > 0,
                )
                if (nextRemaining == 0) {
                    newlyFinished += nextTimer
                }
                nextTimer
            }
        }
        return updated to newlyFinished
    }

    fun togglePlayPause(timers: List<KitchenTimer>, id: String): List<KitchenTimer> =
        timers.map { timer ->
            if (timer.id != id) {
                timer
            } else if (timer.remainingSeconds <= 0) {
                timer.copy(remainingSeconds = timer.totalSeconds, isRunning = true)
            } else {
                timer.copy(isRunning = !timer.isRunning)
            }
        }

    fun adjustSeconds(timers: List<KitchenTimer>, id: String, deltaSeconds: Int): List<KitchenTimer> =
        timers.map { timer ->
            if (timer.id != id) {
                timer
            } else {
                val nextRemaining = (timer.remainingSeconds + deltaSeconds).coerceIn(1, 43200)
                val nextTotal = maxOf(timer.totalSeconds, nextRemaining)
                timer.copy(
                    totalSeconds = nextTotal,
                    remainingSeconds = nextRemaining,
                )
            }
        }

    fun reset(timers: List<KitchenTimer>, id: String): List<KitchenTimer> =
        timers.map { timer ->
            if (timer.id != id) timer else timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false)
        }

    fun dismiss(timers: List<KitchenTimer>, id: String): List<KitchenTimer> =
        timers.filterNot { it.id == id }

    fun stepTimerId(stepNumber: String, durationSeconds: Int): String =
        "step_${stepNumber}_$durationSeconds"

    private fun defaultId(label: String, stepNumber: String?, durationSeconds: Int, indexHint: Int): String =
        if (!stepNumber.isNullOrBlank()) {
            stepTimerId(stepNumber, durationSeconds)
        } else {
            "custom_${label.hashCode()}_${durationSeconds}_$indexHint"
        }
}
