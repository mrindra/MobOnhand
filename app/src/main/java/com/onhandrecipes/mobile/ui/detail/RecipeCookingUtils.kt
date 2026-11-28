package com.onhandrecipes.mobile.ui.detail

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure helper functions for cooking mode: ingredient quantity scaling and
 * extracting suggested kitchen timer durations from step instructions.
 */
object RecipeCookingUtils {

    data class StepTimerSuggestion(
        val durationSeconds: Int,
        val displayLabel: String,
        val matchedText: String,
    )

    private val MIXED_FRACTION_REGEX = Regex("^(\\d+)\\s+(\\d+)/(\\d+)(.*)$")
    private val FRACTION_REGEX = Regex("^(\\d+)/(\\d+)(.*)$")
    private val RANGE_REGEX = Regex("^(\\d+(?:\\.\\d+)?)\\s*[-–]\\s*(\\d+(?:\\.\\d+)?)(.*)$")
    private val NUMBER_REGEX = Regex("^(\\d+(?:\\.\\d+)?)(.*)$")

    private val COMPOUND_DURATION_REGEX = Regex(
        "(\\d+(?:\\.\\d+)?)\\s*(?:hours?|hrs?|hr|h)\\s*(?:and\\s*)?(\\d+(?:\\.\\d+)?)\\s*(?:minutes?|mins?|min|m)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val DURATION_REGEX = Regex(
        "(\\d+(?:\\.\\d+)?)(?:\\s*[-–to]+\\s*(\\d+(?:\\.\\d+)?))?\\s*" +
            "(hours?|hrs?|hr|minutes?|mins?|min|seconds?|secs?|sec)\\b",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Scales leading quantities (integers, decimals, fractions like "1/2 cup",
     * mixed fractions like "1 1/2 tsp", and ranges like "2-3 cloves") by [multiplier].
     */
    fun scaleMeasure(measure: String, multiplier: Double): String {
        val trimmed = measure.trim()
        if (trimmed.isEmpty() || abs(multiplier - 1.0) < 0.001) return trimmed

        MIXED_FRACTION_REGEX.matchEntire(trimmed)?.let { m ->
            val whole = m.groupValues[1].toDoubleOrNull() ?: return trimmed
            val num = m.groupValues[2].toDoubleOrNull() ?: return trimmed
            val den = m.groupValues[3].toDoubleOrNull()?.takeIf { it != 0.0 } ?: return trimmed
            val rest = m.groupValues[4]
            return formatQuantity((whole + num / den) * multiplier) + rest
        }

        FRACTION_REGEX.matchEntire(trimmed)?.let { m ->
            val num = m.groupValues[1].toDoubleOrNull() ?: return trimmed
            val den = m.groupValues[2].toDoubleOrNull()?.takeIf { it != 0.0 } ?: return trimmed
            val rest = m.groupValues[3]
            return formatQuantity((num / den) * multiplier) + rest
        }

        RANGE_REGEX.matchEntire(trimmed)?.let { m ->
            val low = m.groupValues[1].toDoubleOrNull() ?: return trimmed
            val high = m.groupValues[2].toDoubleOrNull() ?: return trimmed
            val rest = m.groupValues[3]
            return "${formatQuantity(low * multiplier)}–${formatQuantity(high * multiplier)}$rest"
        }

        NUMBER_REGEX.matchEntire(trimmed)?.let { m ->
            val value = m.groupValues[1].toDoubleOrNull() ?: return trimmed
            val rest = m.groupValues[2]
            return formatQuantity(value * multiplier) + rest
        }

        return trimmed
    }

    private fun formatQuantity(value: Double): String {
        val rounded = (value * 100.0).roundToInt() / 100.0
        val whole = rounded.toInt()
        val frac = rounded - whole
        val commonFrac = when {
            abs(frac - 0.25) < 0.03 -> "1/4"
            abs(frac - 0.33) < 0.04 -> "1/3"
            abs(frac - 0.50) < 0.03 -> "1/2"
            abs(frac - 0.67) < 0.04 -> "2/3"
            abs(frac - 0.75) < 0.03 -> "3/4"
            else -> null
        }
        if (commonFrac != null) {
            return if (whole == 0) commonFrac else "$whole $commonFrac"
        }
        return if (abs(rounded - whole) < 0.01) {
            whole.toString()
        } else {
            val oneDecimal = (rounded * 10.0).roundToInt() / 10.0
            if (abs(oneDecimal - oneDecimal.toInt()) < 0.01) {
                oneDecimal.toInt().toString()
            } else {
                oneDecimal.toString()
            }
        }
    }

    /** Extracts the first cooking timer duration in seconds from a step instruction, if any. */
    fun extractDurationSeconds(stepText: String): Int? =
        extractStepTimers(stepText).firstOrNull()?.durationSeconds

    /**
     * Extracts all cooking timer durations mentioned in a step instruction,
     * supporting compound durations (e.g. "1 hour 30 minutes"), ranges (e.g. "25-30 mins"),
     * and multiple sequential timers within the same step.
     */
    fun extractStepTimers(stepText: String): List<StepTimerSuggestion> {
        if (stepText.isBlank()) return emptyList()

        val consumedRanges = mutableListOf<IntRange>()
        val results = mutableListOf<Pair<Int, StepTimerSuggestion>>()

        // 1. Compound durations like "1 hour 30 minutes"
        COMPOUND_DURATION_REGEX.findAll(stepText).forEach { match ->
            val hours = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            val mins = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            val seconds = ((hours * 3600) + (mins * 60)).roundToInt()
            if (seconds in 5..43200) {
                consumedRanges += match.range
                results += match.range.first to StepTimerSuggestion(
                    durationSeconds = seconds,
                    displayLabel = formatDurationLabel(seconds),
                    matchedText = match.value.trim(),
                )
            }
        }

        // 2. Standard single or range durations like "15 minutes", "25-30 mins", "45 seconds"
        DURATION_REGEX.findAll(stepText).forEach { match ->
            val overlapsCompound = consumedRanges.any { r ->
                match.range.first <= r.last && match.range.last >= r.first
            }
            if (overlapsCompound) return@forEach

            val amount = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            val unit = match.groupValues[3].lowercase()
            val seconds = toSeconds(amount, unit)
            if (seconds in 5..43200) {
                results += match.range.first to StepTimerSuggestion(
                    durationSeconds = seconds,
                    displayLabel = formatDurationLabel(seconds),
                    matchedText = match.value.trim(),
                )
            }
        }

        return results
            .sortedBy { it.first }
            .map { it.second }
            .distinctBy { it.durationSeconds }
    }

    private fun toSeconds(amount: Double, unitLower: String): Int = when {
        unitLower.startsWith("h") -> (amount * 3600).roundToInt()
        unitLower.startsWith("m") -> (amount * 60).roundToInt()
        else -> amount.roundToInt()
    }

    fun formatDurationLabel(seconds: Int): String = when {
        seconds >= 3600 -> {
            val h = seconds / 3600
            val m = (seconds % 3600) / 60
            if (m == 0) "${h}h" else "${h}h ${m}m"
        }
        seconds >= 60 -> {
            val m = seconds / 60
            val s = seconds % 60
            if (s == 0) "${m}m" else "${m}m ${s}s"
        }
        else -> "${seconds}s"
    }

    fun formatCountdown(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%02d:%02d".format(m, s)
        }
    }
}
