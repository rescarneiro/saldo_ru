package com.example.domain

import java.time.LocalDate

/** Aviso da tela inicial sobre dias sem RU. */
data class RuNotice(val title: String, val text: String)

private val SHORT = java.time.format.DateTimeFormatter.ofPattern("dd/MM")

/**
 * Durante uma pausa (oficial ou da própria pessoa): "RU fechado". Até 7 dias antes de uma
 * pausa oficial: "RU fecha". Fora disso, nada.
 */
fun ruNotice(schedule: RuSchedule, today: LocalDate): RuNotice? {
    schedule.closureOn(today)?.let { c ->
        return RuNotice(
            "RU fechado até ${c.end.format(SHORT)}",
            "${c.reason}. Volta em ${schedule.nextOpenAfter(c.end).format(SHORT)}; os lembretes ficam pausados até lá."
        )
    }
    if (schedule.isPaused(today)) {
        val end = schedule.pauseEnd!!
        return RuNotice(
            "Lembretes pausados até ${end.format(SHORT)}",
            "Pausa que você marcou em Ajustes. Eles voltam em ${nextWeekdayAfter(end).format(SHORT)}."
        )
    }
    schedule.upcomingClosure(today)?.let { c ->
        val period = if (c.start == c.end) "em ${c.start.format(SHORT)}" else "de ${c.start.format(SHORT)} a ${c.end.format(SHORT)}"
        return RuNotice("RU fecha $period", "${c.reason}. Volta em ${schedule.nextOpenAfter(c.end).format(SHORT)}.")
    }
    return null
}
