package com.example

import com.example.data.model.LogType
import com.example.data.model.TicketLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Histórico fictício e determinístico das últimas ~10 semanas, para testes e capturas de tela. */
object TestData {
    fun ts(date: LocalDate, time: LocalTime, zone: ZoneId = ZoneId.systemDefault()) =
        date.atTime(time).atZone(zone).toInstant().toEpochMilli()

    fun history(today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<TicketLog> {
        val logs = mutableListOf<TicketLog>()
        var id = 1
        fun add(type: String, amount: Int, date: LocalDate, time: LocalTime, notes: String = "", balanceAfter: Int = 0) {
            logs += TicketLog(id++, type, amount, balanceAfter, ts(date, time, zone), notes)
        }
        var d = today.minusDays(75)
        var i = 0
        while (!d.isAfter(today)) {
            if (d.dayOfMonth == 1 || d.dayOfMonth == 16) add(LogType.RECHARGE, 20, d, LocalTime.of(10, 5))
            val weekday = d.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
            if (weekday) {
                // Padrão variado: almoça quase sempre, janta às vezes
                if (i % 7 != 3) add(LogType.LUNCH, -1, d, LocalTime.of(12, 10 + i % 40), if (i % 5 == 0) "Pela notificação" else "")
                if (i % 3 == 0 && d != today) add(LogType.DINNER, -1, d, LocalTime.of(18, 20 + i % 30))
            }
            i++
            d = d.plusDays(1)
        }
        // Uma correção de saldo no meio do período
        add(LogType.MANUAL_ADJUST, 0, today.minusDays(20), LocalTime.of(9, 0), "Conferido no sistema", balanceAfter = 9)
        val chrono = logs.sortedWith(compareBy({ it.timestamp }, { it.id }))
        val changed = com.example.data.repository.TicketRepository.recomputeChain(chrono).associateBy { it.id }
        return chrono.map { changed[it.id] ?: it }.sortedWith(compareByDescending<TicketLog> { it.timestamp }.thenByDescending { it.id })
    }
}
