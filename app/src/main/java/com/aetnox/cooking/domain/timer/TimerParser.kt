package com.aetnox.cooking.domain.timer

import java.util.regex.Pattern

data class TimerPhase(
    val timeMinutes: Int,
    val name: String?
)

data class RecipeTimer(
    val phases: List<TimerPhase>
) {
    val totalTimeMinutes: Int get() = phases.sumOf { it.timeMinutes }
}

object TimerParser {
    // Matches #[time|name/time|name]
    private val timerRegex = Regex("""#\[(.*?)\]""")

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
        var totalMinutes = 0

        val hMatch = Regex("""(\d+)\s*h""").find(timeStr)
        if (hMatch != null) {
            totalMinutes += (hMatch.groupValues[1].toIntOrNull() ?: 0) * 60
        }

        val mMatch = Regex("""(\d+)\s*min""").find(timeStr)
        if (mMatch != null) {
            totalMinutes += mMatch.groupValues[1].toIntOrNull() ?: 0
        }

        if (totalMinutes > 0) return totalMinutes

        // simple number fallback
        val numMatch = Regex("""^(\d+)$""").find(timeStr)
        return numMatch?.groupValues?.get(1)?.toIntOrNull()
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

    /** Migrates old free-text timers to the new #[...] format. (Best effort) */
    fun migrateOldTextTimer(text: String): String {
        if (text.contains("#[")) return text // already migrated or new

        // Try to match "через 15 минут", "15 минут", "2 часа", etc.
        val oldRegex = Regex("""(\d+)\s*(минут[ауы]?|мин|часа?|ч)\b""", RegexOption.IGNORE_CASE)
        val match = oldRegex.find(text)

        return if (match != null) {
            val num = match.groupValues[1].toIntOrNull() ?: return text
            val unit = match.groupValues[2].lowercase()
            val isHour = unit.startsWith("ч")
            val minutes = if (isHour) num * 60 else num

            // Just append at the end if we found a timer, or replace.
            // For safety, let's just append #[Xmin] to the end of the step if it doesn't have a timer.
            "$text #[${minutes}min]"
        } else {
            text
        }
    }
}
