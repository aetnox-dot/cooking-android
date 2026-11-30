package com.aetnox.cooking.domain.timer

import com.aetnox.cooking.domain.parser.StepTokenParser
import kotlin.math.roundToInt

data class TimerPhase(
    val timeMinutes: Int,
    val name: String?
)

data class RecipeTimer(
    val phases: List<TimerPhase>
) {
    val totalTimeMinutes: Int get() = phases.sumOf { it.timeMinutes }
}

data class LegacyTimerMatch(
    val token: String,
    val phasesCount: Int,
    val totalSeconds: Int
)

object TimerParser {
    // Matches #[time|name/time|name]
    private val timerRegex = Regex("""#\[(.*?)\]""")
    private val ingredientTokenMaskRegex = Regex("""@\[[^\]]+\]|@\{[^}]+\}""")
    private val legacyDurationMentionRegex = Regex(
        """(?<![\p{L}\p{N}])(\d+(?:[.,]\d+)?)(?:\s*[-–—]\s*(\d+(?:[.,]\d+)?))?\s*(час(?:а|ов)?|ч\.?(?![\s.]*(?:л(?![\p{L}])|ложк))|hours?|hrs?|hr|h|мин(?:ут[ауы]?|уты)?|minutes?|mins?|min|m|сек(?:унд[ауы]?|унды)?|seconds?|secs?|sec)(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    private const val UNIT_RANK_HOUR = 0
    private const val UNIT_RANK_MINUTE = 1
    private const val UNIT_RANK_SECOND = 2
    private const val MAX_PHASES = 5

    fun parseTimers(stepText: String): List<RecipeTimer> {
        val matches = timerRegex.findAll(stepText)
        val timers = mutableListOf<RecipeTimer>()

        for (match in matches) {
            val content = match.groupValues[1]
            val phasesStr = content.split("/")
            val phases = phasesStr.mapNotNull { phaseStr ->
                val parts = phaseStr.split("|", limit = 2)
                val timeStr = parts[0].trim()
                val minutes = parseTimeStr(timeStr) ?: return@mapNotNull null
                val name = if (parts.size > 1) parts[1].trim().takeIf { it.isNotEmpty() } else null
                TimerPhase(minutes, name)
            }
            if (phases.isNotEmpty()) {
                timers.add(RecipeTimer(phases))
            }
        }
        return timers
    }

    private fun parseTimeStr(timeStr: String): Int? {
        val seconds = StepTokenParser.parseDurationSeconds(timeStr)
        if (seconds <= 0) return null
        return ((seconds + 59) / 60).coerceAtLeast(1)
    }

    fun formatTimer(timer: RecipeTimer): String {
        val phasesStr = timer.phases.joinToString("/") { phase ->
            val h = phase.timeMinutes / 60
            val m = phase.timeMinutes % 60
            val timePart = buildString {
                if (h > 0) append("${h}h")
                if (m > 0 || h == 0) append("${m}min")
            }
            if (phase.name != null) "$timePart|${phase.name}" else timePart
        }
        return "#[$phasesStr]"
    }

    fun formatDurationToken(durationSeconds: Int): String {
        val clamped = durationSeconds.coerceAtLeast(1)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return buildString {
            if (h > 0) append("${h}h")
            if (m > 0) append("${m}min")
            if (s > 0 || (h == 0 && m == 0)) append("${s}sec")
        }
    }

    /**
     * Detects free-text duration mentions in legacy step prose and builds an explicit `#[...]` command timer.
     * Returns null if the step already has a `#[...]` command timer or no valid time expression was found.
     */
    fun detectLegacyTimer(text: String): LegacyTimerMatch? {
        if (text.isBlank()) return null
        if (StepTokenParser.hasCommandTimer(text) || text.contains("#[")) return null

        val masked = ingredientTokenMaskRegex.replace(text) { m -> " ".repeat(m.value.length) }
        val phases = mutableListOf<Int>()
        var lastEnd = -1
        var lastUnitRank = -1

        for (match in legacyDurationMentionRegex.findAll(masked)) {
            val firstNum = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: continue
            val secondNum = match.groupValues[2].takeIf { it.isNotBlank() }?.replace(',', '.')?.toDoubleOrNull()
            val value = if (secondNum != null) maxOf(firstNum, secondNum) else firstNum
            if (!value.isFinite() || value <= 0.0) continue

            val unitRaw = match.groupValues[3].lowercase()
            val unitRank: Int
            val seconds: Int
            when {
                unitRaw.startsWith("ч") || unitRaw.startsWith("h") -> {
                    unitRank = UNIT_RANK_HOUR
                    seconds = (value * 3600.0).roundToInt()
                }
                unitRaw.startsWith("сек") || unitRaw.startsWith("s") -> {
                    unitRank = UNIT_RANK_SECOND
                    seconds = value.roundToInt()
                }
                else -> {
                    unitRank = UNIT_RANK_MINUTE
                    seconds = (value * 60.0).roundToInt()
                }
            }
            if (seconds <= 0) continue

            val canMergeWithPrev = if (phases.isNotEmpty() && lastEnd in 0..match.range.first) {
                val gap = masked.substring(lastEnd, match.range.first).trim().lowercase()
                (gap.isEmpty() || gap == "и" || gap == "and" || gap == "+") && unitRank > lastUnitRank
            } else {
                false
            }

            if (canMergeWithPrev) {
                phases[phases.lastIndex] = phases.last() + seconds
            } else {
                if (phases.size >= MAX_PHASES) break
                phases.add(seconds)
            }

            lastEnd = match.range.last + 1
            lastUnitRank = unitRank
        }

        if (phases.isEmpty()) return null
        val tokenBody = phases.joinToString("/") { formatDurationToken(it) }
        return LegacyTimerMatch(
            token = "#[$tokenBody]",
            phasesCount = phases.size,
            totalSeconds = phases.sum()
        )
    }

    /**
     * Appends detected `#[...]` command timer to the end of step text while keeping original prose intact.
     */
    fun migrateOldTextTimer(text: String): String {
        val detected = detectLegacyTimer(text) ?: return text
        val trimmed = text.trimEnd()
        return if (trimmed.isEmpty()) detected.token else "$trimmed ${detected.token}"
    }

    /**
     * Legacy fallback duration parser (in seconds) for unmigrated free-text steps and AI timer tool arguments.
     */
    fun parseLegacyFreeTextDurationInSeconds(text: String): Int? {
        val regex = Regex(
            """(?<![\p{L}\p{N}])(\d+(?:[.,]\d+)?)\s*(мин(?:ут[ауы]?|уты)?|сек(?:унд[ауы]?|унды)?|час(?:а|ов)?|ч\.?(?![\s.]*(?:л(?![\p{L}])|ложк))|hours?|hrs?|hr|h|minutes?|mins?|min|m|seconds?|secs?|sec)(?![\p{L}])""",
            RegexOption.IGNORE_CASE
        )
        val match = regex.find(text) ?: return null
        val numberStr = match.groupValues[1].replace(',', '.')
        val number = numberStr.toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].lowercase()

        return when {
            unit.startsWith("сек") || unit.startsWith("sec") -> number.toInt().coerceAtLeast(1)
            unit.startsWith("ч") || unit.startsWith("h") -> (number * 3600).toInt().coerceAtLeast(1)
            else -> (number * 60).toInt().coerceAtLeast(1)
        }
    }
}
