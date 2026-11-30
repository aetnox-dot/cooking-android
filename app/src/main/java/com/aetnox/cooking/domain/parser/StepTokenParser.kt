package com.aetnox.cooking.domain.parser

import com.aetnox.cooking.data.entity.IngredientEntity

data class TimerPhase(
    val durationSeconds: Int,
    val label: String
)

sealed class StepSegment {
    data class TextSegment(val text: String) : StepSegment()
    data class IngredientTokenSegment(
        val ingredientName: String,
        val rawToken: String,
        val refId: Int? = null,
        val resolvedIngredient: IngredientEntity? = null
    ) : StepSegment()
    data class TimerTokenSegment(
        val rawToken: String,
        val phases: List<TimerPhase>
    ) : StepSegment()
}

object StepTokenParser {

    private val COMBINED_REGEX = Regex("""@\[([^]]+)\]|@\{([^}]+)\}|#\[([^]]+)\]""")
    private val REF_ID_INNER_REGEX = Regex("""^#(\d+)(?:\|(.*))?$""")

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
     * Inserts a stable @[#refId] ingredient token into the text at the given cursor position.
     */
    fun insertRefToken(text: String, selectionStart: Int, refId: Int): Pair<String, Int> {
        val safeIndex = selectionStart.coerceIn(0, text.length)
        val tokenStr = "@[#$refId] "
        val newText = StringBuilder(text).insert(safeIndex, tokenStr).toString()
        val newSelection = safeIndex + tokenStr.length
        return Pair(newText, newSelection)
    }

    /**
     * Replaces all @[#refId] (and @[#refId|...]) tokens in stepText with plain text fallbackName.
     */
    fun replaceRefTokenWithName(stepText: String, refId: Int, fallbackName: String): String {
        if (!stepText.contains("@[#$refId")) return stepText
        val regex = Regex("""@\[#$refId(?:\|[^\]]*)?\]""")
        return stepText.replace(regex, fallbackName)
    }

    /**
     * Migrates legacy @[Name] / @[Name (Group)] / @{Name} tokens to @[#refId] using the provided ingredients list.
     */
    fun migrateStepTokensToRefIds(stepText: String, ingredients: List<IngredientEntity>): String {
        if (stepText.isBlank() || ingredients.isEmpty()) return stepText
        val sb = StringBuilder()
        var lastIndex = 0
        for (match in COMBINED_REGEX.findAll(stepText)) {
            val start = match.range.first
            val end = match.range.last + 1
            if (start > lastIndex) sb.append(stepText.substring(lastIndex, start))

            val ingContent = match.groupValues[1].ifEmpty { match.groupValues[2] }
            if (ingContent.isNotEmpty() && !REF_ID_INNER_REGEX.matches(ingContent.trim())) {
                val pipeParts = ingContent.split("|", limit = 2)
                val rawNamePart = pipeParts[0].trim()
                val cleanName = rawNamePart.substringBefore(" (").trim()
                val groupHint = if (rawNamePart.contains("(") && rawNamePart.endsWith(")")) {
                    rawNamePart.substringAfterLast("(").removeSuffix(")").trim()
                } else null

                val resolved = if (groupHint != null) {
                    ingredients.find { it.name.equals(cleanName, ignoreCase = true) && it.groupName.equals(groupHint, ignoreCase = true) }
                        ?: ingredients.find { it.name.equals(cleanName, ignoreCase = true) }
                } else {
                    ingredients.find { it.name.equals(cleanName, ignoreCase = true) }
                }

                if (resolved != null && resolved.refId > 0) {
                    val modifier = if (pipeParts.size > 1 && pipeParts[1].isNotBlank()) "|${pipeParts[1].trim()}" else ""
                    sb.append("@[#${resolved.refId}$modifier]")
                } else {
                    sb.append(match.value)
                }
            } else {
                sb.append(match.value)
            }
            lastIndex = end
        }
        if (lastIndex < stepText.length) sb.append(stepText.substring(lastIndex))
        return sb.toString()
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
     * Returns true if the step text contains at least one valid #[...] command timer.
     */
    fun hasCommandTimer(text: String): Boolean {
        if (!text.contains("#[")) return false
        return parseSegments(text).any { it is StepSegment.TimerTokenSegment && it.phases.isNotEmpty() }
    }

    /**
     * Extracts duration in seconds of the first phase of the first valid #[...] command timer in step text.
     */
    fun extractFirstCommandTimerSeconds(text: String): Int? {
        if (!text.contains("#[")) return null
        val segment = parseSegments(text)
            .filterIsInstance<StepSegment.TimerTokenSegment>()
            .firstOrNull { it.phases.isNotEmpty() }
            ?: return null
        return segment.phases.firstOrNull()?.durationSeconds
    }

    /**
     * Parses step text into segments: Text, Ingredient Tokens, and Timer Tokens.
     * Supports @[#refId] (resolved against [ingredients]) and legacy @[Name] / @{Name} formats.
     */
    fun parseSegments(text: String, ingredients: List<IngredientEntity> = emptyList()): List<StepSegment> {
        if (text.isEmpty()) return emptyList()

        val segments = mutableListOf<StepSegment>()
        var lastIndex = 0

        for (match in COMBINED_REGEX.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1

            if (start > lastIndex) {
                segments.add(StepSegment.TextSegment(text.substring(lastIndex, start)))
            }

            val ingContent = match.groupValues[1].ifEmpty { match.groupValues[2] }
            val timerContent = match.groupValues[3]

            if (ingContent.isNotEmpty()) {
                val refMatch = REF_ID_INNER_REGEX.matchEntire(ingContent.trim())
                if (refMatch != null) {
                    val refId = refMatch.groupValues[1].toIntOrNull()
                    val modifier = refMatch.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
                    val resolved = if (refId != null) ingredients.find { it.refId == refId } else null
                    val displayName = when {
                        resolved != null && modifier != null -> "${resolved.name}|$modifier"
                        resolved != null -> resolved.name
                        refId != null -> "#$refId"
                        else -> ingContent
                    }
                    segments.add(
                        StepSegment.IngredientTokenSegment(
                            ingredientName = displayName,
                            rawToken = match.value,
                            refId = refId,
                            resolvedIngredient = resolved
                        )
                    )
                } else {
                    val cleanName = ingContent.split("|", limit = 2)[0].substringBefore(" (").trim()
                    val resolved = ingredients.find { it.name.equals(cleanName, ignoreCase = true) }
                    segments.add(
                        StepSegment.IngredientTokenSegment(
                            ingredientName = ingContent,
                            rawToken = match.value,
                            refId = resolved?.refId,
                            resolvedIngredient = resolved
                        )
                    )
                }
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
    fun cleanText(text: String, ingredients: List<IngredientEntity> = emptyList()): String {
        return parseSegments(text, ingredients).joinToString("") { segment ->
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

    /**
     * Форматирует текст шага для красивого человекочитаемого экспорта и печати:
     * корректно разворачивает ингредиенты `@[...]`/`@{...}` и многофазные таймеры `#[...]`.
     */
    fun formatForPlainText(
        text: String,
        isEnglish: Boolean = false,
        ingredients: List<IngredientEntity> = emptyList()
    ): String {
        if (text.isBlank()) return ""
        return parseSegments(text, ingredients).joinToString("") { segment ->
            when (segment) {
                is StepSegment.TextSegment -> segment.text
                is StepSegment.IngredientTokenSegment -> {
                    val pipeParts = segment.ingredientName.split("|", limit = 2)
                    val base = pipeParts[0].substringBefore("(").trim()
                    if (pipeParts.size >= 2 && pipeParts[1].isNotBlank()) {
                        "$base (${pipeParts[1].trim()})"
                    } else {
                        base
                    }
                }
                is StepSegment.TimerTokenSegment -> {
                    if (segment.phases.isEmpty()) {
                        segment.rawToken
                            .removePrefix("#[")
                            .removeSuffix("]")
                            .replace("|", " — ")
                            .trim()
                    } else {
                        segment.phases.joinToString(" / ") { phase ->
                            val dur = formatDurationHuman(phase.durationSeconds, isEnglish)
                            if (phase.label.isNotEmpty()) "$dur (${phase.label})" else dur
                        }
                    }
                }
            }
        }.replace(Regex("""[ \t]+"""), " ").trim()
    }

    private fun formatDurationHuman(seconds: Int, isEnglish: Boolean): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        val parts = mutableListOf<String>()
        if (h > 0) parts.add(if (isEnglish) "${h}h" else "${h} ч")
        if (m > 0) parts.add(if (isEnglish) "${m} min" else "${m} мин")
        if (s > 0 || parts.isEmpty()) parts.add(if (isEnglish) "${s} sec" else "${s} сек")
        return parts.joinToString(" ")
    }
}
