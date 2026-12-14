package com.example.ui.format

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val PtBr: Locale = Locale.forLanguageTag("pt-BR")

private val TIME = DateTimeFormatter.ofPattern("HH:mm")
private val SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM")
private val FULL_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun formatTime(t: LocalTime): String = t.format(TIME)
fun formatTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(TIME)

fun formatShortDate(d: LocalDate): String = d.format(SHORT_DATE)
fun formatFullDate(d: LocalDate): String = d.format(FULL_DATE)

fun String.capitalized(): String = replaceFirstChar { if (it.isLowerCase()) it.titlecase(PtBr) else it.toString() }

/** "Dezembro de 2026" */
fun formatMonthYear(m: YearMonth): String =
    "${m.month.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).capitalized()} de ${m.year}"

/** "dez." */
fun formatMonthShort(m: YearMonth): String = m.month.getDisplayName(TextStyle.SHORT, PtBr).lowercase(PtBr)

/** "Hoje", "Ontem" ou "Segunda, 14 de dezembro" */
fun formatDayHeader(d: LocalDate, today: LocalDate): String = when (d) {
    today -> "Hoje"
    today.minusDays(1) -> "Ontem"
    else -> {
        val dow = d.dayOfWeek.getDisplayName(TextStyle.FULL, PtBr).substringBefore("-").capitalized()
        val month = d.month.getDisplayName(TextStyle.FULL, PtBr)
        val year = if (d.year != today.year) " de ${d.year}" else ""
        "$dow, ${d.dayOfMonth} de $month$year"
    }
}

/** "hoje às 20:00", "amanhã às 14:00", "segunda às 14:00" */
fun formatNextReminder(at: LocalDateTime, today: LocalDate): String {
    val day = when (at.toLocalDate()) {
        today -> "hoje"
        today.plusDays(1) -> "amanhã"
        else -> at.dayOfWeek.getDisplayName(TextStyle.FULL, PtBr).substringBefore("-")
    }
    return "$day às ${formatTime(at.toLocalTime())}"
}

fun formatDecimal(v: Double, digits: Int = 1): String = String.format(PtBr, "%.${digits}f", v)

fun plural(n: Int, one: String, many: String) = if (n == 1 || n == -1) "$n $one" else "$n $many"
