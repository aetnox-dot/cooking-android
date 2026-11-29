package com.aetnox.cooking.domain.parser

data class TimerPhase(
    val durationSeconds: Int,
    val label: String
)

sealed class StepSegment {
    data class TextSegment(val text: String) : StepSegment()
    data class IngredientTokenSegment(
        val ingredientName: String,
        val rawToken: String
    ) : StepSegment()
    data class TimerTokenSegment(
        val rawToken: String,
        val phases: List<TimerPhase>
    ) : StepSegment()
}

object StepTokenParser {

    private val COMBINED_REGEX = Regex("""@\[([^]]+)\]|@\{([^}]+)\}|#\[([^]]+)\]""")

    /**
     * Inserts an ingredient token into the text at the given cursor position.
     */
    fun insertToken(text: String, selectionStart: Int, ingredientName: String): Pair<String, Int> {
        val safeIndex = selectionStart.coerceIn(0, text.length)
        val tokenStr = "@[$ingredientName] "
        val newText = StringBuilder(text).insert(safeIndex, tokenStr).toString()
        val newSelection = safeIndex + tokenStr.length
        return Pair(newText, newSelection)
    }

    /**
     * Inserts a timer token into the text at the given cursor position.
     */
    fun insertTimerToken(text: String, selectionStart: Int, timerToken: String): Pair<String, Int> {
        val safeIndex = selectionStart.coerceIn(0, text.length)
        val tokenStr = if (timerToken.startsWith("#[")) "$timerToken " else "#[$timerToken] "
        val newText = StringBuilder(text).insert(safeIndex, tokenStr).toString()
        val newSelection = safeIndex + tokenStr.length
        return Pair(newText, newSelection)
    }

    /**
     * Extracts all ingredient names referenced in tokens in the step text.
     */
    fun extractIngredientNames(text: String): List<String> {
        return COMBINED_REGEX.findAll(text).mapNotNull { match ->
            val ing = match.groupValues[1].ifEmpty { match.groupValues[2] }
            if (ing.isNotEmpty()) ing else null
        }.toList()
    }

    /**
     * Parses step text into segments: Text, Ingredient Tokens, and Timer Tokens.
     */
    fun parseSegments(text: String): List<StepSegment> {
        if (text.isEmpty()) return emptyList()

        val segments = mutableListOf<StepSegment>()
        var lastIndex = 0

        for (match in COMBINED_REGEX.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1

            if (start > lastIndex) {
                segments.add(StepSegment.TextSegment(text.substring(lastIndex, start)))
            }

            val ingName = match.groupValues[1].ifEmpty { match.groupValues[2] }
            val timerContent = match.groupValues[3]

            if (ingName.isNotEmpty()) {
                segments.add(StepSegment.IngredientTokenSegment(ingredientName = ingName, rawToken = match.value))
            } else if (timerContent.isNotEmpty()) {
                val phases = parseTimerPhases(timerContent)
                segments.add(StepSegment.TimerTokenSegment(rawToken = match.value, phases = phases))
            }

            lastIndex = end
        }

        if (lastIndex < text.length) {
            segments.add(StepSegment.TextSegment(text.substring(lastIndex)))
        }

        return segments
    }

    fun parseTimerPhases(content: String): List<TimerPhase> {
        val phaseStrings = content.split("/")
        return phaseStrings.mapNotNull { phaseStr ->
            val trimmed = phaseStr.trim()
            if (trimmed.isEmpty()) return@mapNotNull null

            val parts = trimmed.split("|", limit = 2)
            val durationStr = parts[0].trim()
            val label = if (parts.size > 1 && parts[1].trim().isNotEmpty()) {
                parts[1].trim()
            } else {
                ""
            }

            val durationSeconds = parseDurationSeconds(durationStr)
            if (durationSeconds > 0) {
                TimerPhase(durationSeconds = durationSeconds, label = label)
            } else {
                null
            }
        }
    }

    fun parseDurationSeconds(durationStr: String): Int {
        val lower = durationStr.lowercase().trim()
        var totalSeconds = 0
        var matched = false

        // Match hours
        val hoursMatch = Regex("""(\d+)\s*(?:h|hr|hour|hours|ч|час|часа|часов)""").find(lower)
        if (hoursMatch != null) {
            val h = hoursMatch.groupValues[1].toIntOrNull() ?: 0
            totalSeconds += h * 3600
            matched = true
        }

        // Match minutes
        val minsMatch = Regex("""(\d+)\s*(?:m|min|mins|minute|minutes|мин|минут|минуты)""").find(lower)
        if (minsMatch != null) {
            val m = minsMatch.groupValues[1].toIntOrNull() ?: 0
            totalSeconds += m * 60
            matched = true
        }

        // Match seconds
        val secsMatch = Regex("""(\d+)\s*(?:s|sec|secs|second|seconds|с|сек|секунд|секунды)""").find(lower)
        if (secsMatch != null) {
            val s = secsMatch.groupValues[1].toIntOrNull() ?: 0
            totalSeconds += s
            matched = true
        }

        if (!matched) {
            // Just digits: assume minutes
            val plainNum = Regex("""^(\d+)$""").find(lower)
            if (plainNum != null) {
                totalSeconds = (plainNum.groupValues[1].toIntOrNull() ?: 0) * 60
            }
        }

        return totalSeconds
    }

    /**
     * Cleans text from parsing tokens and returns human-readable text.
     */
    fun cleanText(text: String): String {
        return parseSegments(text).joinToString("") { segment ->
            when (segment) {
                is StepSegment.TextSegment -> segment.text
                is StepSegment.IngredientTokenSegment -> {
                    // Extract name from "Name (Group)" or just name
                    val name = segment.ingredientName.substringBefore("(").trim()
                    name
                }
                is StepSegment.TimerTokenSegment -> {
                    segment.phases.firstOrNull()?.let { p ->
                        if (p.label.isNotEmpty()) "${p.durationSeconds / 60} min (${p.label})" else "${p.durationSeconds / 60} min"
                    } ?: ""
                }
            }
        }.replace(Regex("""\s+"""), " ").trim()
    }
}
