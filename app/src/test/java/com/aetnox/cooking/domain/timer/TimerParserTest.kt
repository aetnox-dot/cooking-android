package com.aetnox.cooking.domain.timer

import com.aetnox.cooking.ui.viewmodel.StepTimerParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerParserTest {

    @Test
    fun migrateOldTextTimer_appendsCommandTimerToEndPreservingProse() {
        assertEquals(
            "Варите бульон 15 минут.",
            "Варите бульон 15 минут."
        )
        assertEquals(
            "Варите бульон 15 минут. #[15min]",
            TimerParser.migrateOldTextTimer("Варите бульон 15 минут.")
        )
        assertEquals(
            "Выпекайте 1 час 20 минут при 180°C #[1h20min]",
            TimerParser.migrateOldTextTimer("Выпекайте 1 час 20 минут при 180°C")
        )
        assertEquals(
            "Тушите под крышкой 1,5 ч #[1h30min]",
            TimerParser.migrateOldTextTimer("Тушите под крышкой 1,5 ч")
        )
        assertEquals(
            "Взбейте венчиком 45 секунд #[45sec]",
            TimerParser.migrateOldTextTimer("Взбейте венчиком 45 секунд")
        )
        assertEquals(
            "Запекайте 10-15 минут #[15min]",
            TimerParser.migrateOldTextTimer("Запекайте 10-15 минут")
        )
    }

    @Test
    fun migrateOldTextTimer_combinesMultipleStepsIntoMultiPhaseCommand() {
        assertEquals(
            "Обжарьте лук 5 минут, затем тушите 20 минут. #[5min/20min]",
            TimerParser.migrateOldTextTimer("Обжарьте лук 5 минут, затем тушите 20 минут.")
        )
    }

    @Test
    fun migrateOldTextTimer_skipsAlreadyMigratedAndFalsePositives() {
        val already = "Варите 15 минут #[15min]"
        assertEquals(already, TimerParser.migrateOldTextTimer(already))

        val teaspoons = "Добавьте 2 ч. л. сахара, 1 ч.л. соли и 500 мл минеральной воды."
        assertNull(TimerParser.detectLegacyTimer(teaspoons))
        assertEquals(teaspoons, TimerParser.migrateOldTextTimer(teaspoons))

        val ingredientToken = "Добавьте @[Соус 5 мин] в сковороду."
        assertNull(TimerParser.detectLegacyTimer(ingredientToken))
    }

    @Test
    fun parseTimers_supportsEnglishAndRussianCommandTokens() {
        val timers = TimerParser.parseTimers("Шаг #[15 мин|Соус / 1h 30min|Духовка]")
        assertEquals(1, timers.size)
        assertEquals(2, timers[0].phases.size)
        assertEquals(15, timers[0].phases[0].timeMinutes)
        assertEquals("Соус", timers[0].phases[0].name)
        assertEquals(90, timers[0].phases[1].timeMinutes)
        assertEquals("Духовка", timers[0].phases[1].name)
    }

    @Test
    fun stepTimerParser_strictCommandModeDisablesLegacyWordGuessing() {
        // Explicit command timers always work regardless of strict mode
        assertEquals(900, StepTimerParser.parseDurationInSeconds("Готовьте #[15min]", strictCommandOnly = true))
        assertEquals(5400, StepTimerParser.parseDurationInSeconds("Готовьте #[1h30min|Духовка]", strictCommandOnly = true))
        assertEquals(45, StepTimerParser.parseDurationInSeconds("Взбейте #[45sec]", strictCommandOnly = true))

        // Legacy free-text works only when strictCommandOnly == false
        assertEquals(900, StepTimerParser.parseDurationInSeconds("Варите 15 минут", strictCommandOnly = false))
        assertNull(StepTimerParser.parseDurationInSeconds("Варите 15 минут", strictCommandOnly = true))

        // Teaspoons & mineral water must never parse as hours/minutes
        assertNull(StepTimerParser.parseDurationInSeconds("2 ч. л. сахара и 500 мл минеральной воды", strictCommandOnly = false))
    }
}
