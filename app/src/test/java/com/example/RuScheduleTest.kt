package com.example

import com.example.domain.RuSchedule
import com.example.domain.nextReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RuScheduleTest {
    private val lunch = listOf(LocalTime.of(14, 0))

    @Test fun `so de terca a quinta`() {
        val s = RuSchedule(days = setOf(TUESDAY, WEDNESDAY, THURSDAY))
        // Quinta, 17/12/2026, 15h: o próximo é terça, 22/12 (sexta e segunda ficam de fora).
        assertEquals(LocalDateTime.of(2026, 12, 22, 14, 0), nextReminder(LocalDateTime.of(2026, 12, 17, 15, 0), lunch, s))
        assertFalse(s.isRuDay(LocalDate.of(2026, 12, 18)))
    }

    @Test fun `recesso do RU`() {
        // RU funciona até 17/12 e volta em 07/01/2027: pausa de 18/12 a 06/01.
        val s = RuSchedule(pauseStart = LocalDate.of(2026, 12, 18), pauseEnd = LocalDate.of(2027, 1, 6))
        assertTrue(s.isRuDay(LocalDate.of(2026, 12, 17)))
        assertFalse(s.isRuDay(LocalDate.of(2026, 12, 18)))
        assertFalse(s.isRuDay(LocalDate.of(2027, 1, 6)))
        assertTrue(s.isRuDay(LocalDate.of(2027, 1, 7)))
        assertEquals(LocalDateTime.of(2027, 1, 7, 14, 0), nextReminder(LocalDateTime.of(2026, 12, 17, 15, 0), lunch, s))
    }

    @Test fun `pausa terminada nao aparece`() {
        val s = RuSchedule(pauseStart = LocalDate.of(2026, 12, 1), pauseEnd = LocalDate.of(2026, 12, 2))
        assertNull(s.activePause(LocalDate.of(2026, 12, 3)))
        assertEquals(LocalDate.of(2026, 12, 1) to LocalDate.of(2026, 12, 2), s.activePause(LocalDate.of(2026, 12, 2)))
    }

    @Test fun `nenhum dia escolhido`() {
        assertNull(nextReminder(LocalDateTime.of(2026, 12, 14, 9, 0), lunch, RuSchedule(days = emptySet())))
    }
}
