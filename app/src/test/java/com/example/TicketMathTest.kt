package com.example

import com.example.data.model.LogType
import com.example.data.model.TicketLog
import com.example.data.model.Meal
import com.example.domain.mealWindowAt
import com.example.domain.mealsPerWeekday
import com.example.domain.monthlyStats
import com.example.domain.nextReminder
import com.example.domain.weekdaysCovered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class TicketMathTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun log(type: String, amount: Int, date: LocalDate, notes: String = "") =
        TicketLog(0, type, amount, 0, TestData.ts(date, LocalTime.NOON, zone), notes)

    @Test fun `ajustes manuais nao contam como refeicao nem recarga`() {
        val d = LocalDate.of(2026, 11, 10)
        val logs = listOf(
            log(LogType.RECHARGE, 10, d),
            log(LogType.LUNCH, -1, d),
            log(LogType.DINNER, -1, d),
            log(LogType.MANUAL_ADJUST, 3, d.plusDays(1)),
            log(LogType.MANUAL_ADJUST, -2, d.plusDays(2)),
        )
        val s = monthlyStats(logs, LocalDate.of(2026, 12, 14), zone).single()
        assertEquals(YearMonth.of(2026, 11), s.month)
        assertEquals(1, s.lunches)
        assertEquals(1, s.dinners)
        assertEquals(10, s.recharged)
        assertEquals(1, s.adjustmentNet)
        assertEquals(2, s.adjustmentCount)
        assertEquals(1, s.daysWithBoth)
    }

    @Test fun `media semanal usa so os dias decorridos e exige uma semana`() {
        val today = LocalDate.of(2026, 12, 4)
        val logs = (1..4).map { log(LogType.LUNCH, -1, LocalDate.of(2026, 12, it)) }
        assertNull(monthlyStats(logs, today, zone).single().perWeek)
        val later = LocalDate.of(2026, 12, 14)
        // 4 refeições em 14 dias = 2 por semana
        val withHistory = logs + log(LogType.RECHARGE, 10, LocalDate.of(2026, 11, 1))
        val dec = monthlyStats(withHistory, later, zone).first()
        assertEquals(2.0, dec.perWeek!!, 0.001)
    }

    @Test fun `ritmo considera dias uteis e dados minimos`() {
        val today = LocalDate.of(2026, 12, 11) // sexta
        val monday = LocalDate.of(2026, 12, 7)
        val logs = (0..4).flatMap { i ->
            val d = monday.plusDays(i.toLong())
            listOf(log(LogType.LUNCH, -1, d), log(LogType.DINNER, -1, d))
        }
        assertEquals(2.0, mealsPerWeekday(logs, today, zone)!!, 0.001)
        assertNull(mealsPerWeekday(logs.take(2), monday, zone)) // um dia só: dados insuficientes
        assertEquals(5, weekdaysCovered(10, 2.0))
        assertNull(weekdaysCovered(0, 2.0))
    }

    @Test fun `proximo lembrete pula o fim de semana`() {
        val times = listOf(LocalTime.of(14, 0), LocalTime.of(20, 0))
        val fridayNight = LocalDateTime.of(2026, 12, 11, 20, 30)
        assertEquals(LocalDateTime.of(2026, 12, 14, 14, 0), nextReminder(fridayNight, times))
        val mondayAfternoon = LocalDateTime.of(2026, 12, 14, 15, 0)
        assertEquals(LocalDateTime.of(2026, 12, 14, 20, 0), nextReminder(mondayAfternoon, times))
    }

    @Test fun `so almoco com lembrete`() {
        val onlyLunch = listOf(LocalTime.of(14, 0))
        // Segunda depois das 14h: o próximo é o almoço de terça, não um jantar.
        assertEquals(LocalDateTime.of(2026, 12, 15, 14, 0), nextReminder(LocalDateTime.of(2026, 12, 14, 15, 0), onlyLunch))
        assertNull(nextReminder(LocalDateTime.of(2026, 12, 14, 15, 0), emptyList()))
    }

    @Test fun `horario das refeicoes`() {
        assertNull(mealWindowAt(LocalTime.of(10, 59)))
        assertEquals(Meal.LUNCH, mealWindowAt(LocalTime.of(11, 0)))
        assertEquals(Meal.LUNCH, mealWindowAt(LocalTime.of(13, 59)))
        assertNull(mealWindowAt(LocalTime.of(14, 0)))
        assertNull(mealWindowAt(LocalTime.of(17, 29)))
        assertEquals(Meal.DINNER, mealWindowAt(LocalTime.of(17, 30)))
        assertEquals(Meal.DINNER, mealWindowAt(LocalTime.of(19, 59)))
        assertNull(mealWindowAt(LocalTime.of(20, 0)))
    }
}
