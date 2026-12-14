package com.example.domain

import com.example.data.model.Meal
import com.example.data.model.LogType
import com.example.data.model.TicketLog
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor

fun TicketLog.localDate(zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

fun LocalDate.isWeekday(): Boolean = dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY

/** O que aconteceu num dia, para o calendário. */
data class DayActivity(
    val lunches: Int = 0,
    val dinners: Int = 0,
    val recharged: Int = 0,
    val adjusted: Boolean = false
) {
    val hasLunch get() = lunches > 0
    val hasDinner get() = dinners > 0
}

fun activityByDay(logs: List<TicketLog>, zone: ZoneId): Map<LocalDate, DayActivity> {
    val map = HashMap<LocalDate, DayActivity>()
    for (log in logs) {
        val d = log.localDate(zone)
        val cur = map[d] ?: DayActivity()
        map[d] = when (log.type) {
            LogType.LUNCH -> cur.copy(lunches = cur.lunches + 1)
            LogType.DINNER -> cur.copy(dinners = cur.dinners + 1)
            LogType.RECHARGE -> cur.copy(recharged = cur.recharged + log.amount)
            LogType.MANUAL_ADJUST -> cur.copy(adjusted = true)
            else -> cur
        }
    }
    return map
}

/**
 * Estatísticas de um mês. Ajustes manuais ficam à parte: não são contados como
 * refeições nem como recargas, para não distorcer os totais.
 */
data class MonthlyStats(
    val month: YearMonth,
    val lunches: Int,
    val dinners: Int,
    val recharged: Int,
    val adjustmentNet: Int,
    val adjustmentCount: Int,
    val daysWithMeal: Int,
    val daysWithBoth: Int,
    /** Refeições por semana, considerando só os dias já decorridos do mês; null se houver menos de 7 dias. */
    val perWeek: Double?
) {
    val meals get() = lunches + dinners
}

fun monthlyStats(logs: List<TicketLog>, today: LocalDate, zone: ZoneId): List<MonthlyStats> {
    if (logs.isEmpty()) return emptyList()
    val firstDay = logs.minOf { it.timestamp }.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    return logs.groupBy { YearMonth.from(it.localDate(zone)) }
        .toSortedMap(compareByDescending { it })
        .map { (month, monthLogs) ->
            val days = activityByDay(monthLogs, zone).values
            val adjustments = monthLogs.filter { it.type == LogType.MANUAL_ADJUST }
            val lunches = monthLogs.count { it.type == LogType.LUNCH }
            val dinners = monthLogs.count { it.type == LogType.DINNER }
            val start = maxOf(month.atDay(1), firstDay)
            val end = minOf(month.atEndOfMonth(), today)
            val elapsed = ChronoUnit.DAYS.between(start, end) + 1
            MonthlyStats(
                month = month,
                lunches = lunches,
                dinners = dinners,
                recharged = monthLogs.filter { it.type == LogType.RECHARGE }.sumOf { it.amount },
                adjustmentNet = adjustments.sumOf { it.amount },
                adjustmentCount = adjustments.size,
                daysWithMeal = days.count { it.hasLunch || it.hasDinner },
                daysWithBoth = days.count { it.hasLunch && it.hasDinner },
                perWeek = if (elapsed >= 7) (lunches + dinners) / (elapsed / 7.0) else null
            )
        }
}

/**
 * Ritmo de consumo: refeições por dia útil nas últimas [windowDays] (ou desde o primeiro
 * registro, se for mais recente). Null quando há dados insuficientes para estimar.
 */
fun mealsPerWeekday(logs: List<TicketLog>, today: LocalDate, zone: ZoneId, windowDays: Long = 28): Double? {
    if (logs.isEmpty()) return null
    val first = logs.minOf { it.timestamp }.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    val start = maxOf(today.minusDays(windowDays - 1), first)
    var weekdays = 0
    var d = start
    while (!d.isAfter(today)) {
        if (d.isWeekday()) weekdays++
        d = d.plusDays(1)
    }
    if (weekdays < 5) return null
    val meals = logs.count {
        (it.type == LogType.LUNCH || it.type == LogType.DINNER) && !it.localDate(zone).isBefore(start)
    }
    if (meals == 0) return null
    return meals.toDouble() / weekdays
}

/** Quantos dias úteis o saldo cobre no ritmo informado. */
fun weekdaysCovered(balance: Int, rate: Double?): Int? =
    if (rate == null || rate <= 0.0 || balance <= 0) null else floor(balance / rate).toInt()

/** Próximo horário de lembrete (somente segunda a sexta) estritamente depois de [now]. */
fun nextReminder(now: LocalDateTime, times: List<LocalTime>, schedule: RuSchedule = RuSchedule()): LocalDateTime? {
    if (times.isEmpty() || schedule.days.isEmpty()) return null
    var day = now.toLocalDate()
    repeat(400) { // cobre pausas longas (recesso)
        if (schedule.isRuDay(day)) {
            times.sorted().map { day.atTime(it) }.firstOrNull { it.isAfter(now) }?.let { return it }
        }
        day = day.plusDays(1)
    }
    return null
}

/**
 * Dias em que a pessoa vai ao RU e uma pausa opcional (recesso, feriado, greve), com as duas
 * datas incluídas. Vale para os lembretes e para a abertura automática no QR code.
 */
data class RuSchedule(
    val days: Set<DayOfWeek> = WEEKDAYS,
    val pauseStart: LocalDate? = null,
    val pauseEnd: LocalDate? = null,
    /** Pausas do calendário oficial do RU (vazio se a pessoa desligou o calendário). */
    val closures: List<Closure> = emptyList(),
) {
    fun isPaused(date: LocalDate): Boolean =
        pauseStart != null && pauseEnd != null && !date.isBefore(pauseStart) && !date.isAfter(pauseEnd)

    fun isRuDay(date: LocalDate): Boolean = date.dayOfWeek in days && !isPaused(date) && closureOn(date) == null

    /** Pausa oficial que inclui [date], se houver. */
    fun closureOn(date: LocalDate): Closure? = closures.firstOrNull { it.contains(date) }

    /** Primeiro dia útil depois de [date] em que o RU abre (pula fins de semana e pausas oficiais). */
    fun nextOpenAfter(date: LocalDate): LocalDate {
        var d = nextWeekdayAfter(date)
        repeat(400) { if (closureOn(d) == null) return d; d = nextWeekdayAfter(d) }
        return d
    }

    /** Motivo de o RU não abrir em [date] num dia útil: pausa oficial ou pausa da pessoa. */
    fun closedReason(date: LocalDate): String? = when {
        !date.isWeekday() -> null
        closureOn(date) != null -> closureOn(date)!!.reason
        isPaused(date) -> "Pausa sua"
        else -> null
    }

    /** Primeira pausa oficial que começa depois de [today] e até [withinDays] dias. */
    fun upcomingClosure(today: LocalDate, withinDays: Long = 7): Closure? =
        closures.filter { it.start.isAfter(today) && !it.start.isAfter(today.plusDays(withinDays)) }.minByOrNull { it.start }

    /** Pausa ainda relevante (não terminou antes de [today]). */
    fun activePause(today: LocalDate): Pair<LocalDate, LocalDate>? =
        if (pauseStart != null && pauseEnd != null && !pauseEnd.isBefore(today)) pauseStart to pauseEnd else null
}

/** Período em que o RU não funciona (datas incluídas), vindo do calendário oficial. */
data class Closure(val start: LocalDate, val end: LocalDate, val reason: String) {
    fun contains(date: LocalDate) = !date.isBefore(start) && !date.isAfter(end)
}

/** Primeiro dia útil depois de [date] (o RU não abre aos fins de semana). */
fun nextWeekdayAfter(date: LocalDate): LocalDate {
    var d = date.plusDays(1)
    while (!d.isWeekday()) d = d.plusDays(1)
    return d
}

/** Segunda a sexta (o RU não abre aos fins de semana). */
val WEEKDAYS: Set<DayOfWeek> = setOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
)

/** Refeição cujo horário de funcionamento do RU inclui [time], ou null fora dos dois horários. */
fun mealWindowAt(time: LocalTime): Meal? = when {
    !time.isBefore(LUNCH_START) && time.isBefore(LUNCH_END) -> Meal.LUNCH
    !time.isBefore(DINNER_START) && time.isBefore(DINNER_END) -> Meal.DINNER
    else -> null
}

// Horário de funcionamento do RU.
val LUNCH_START: LocalTime = LocalTime.of(11, 0)
val LUNCH_END: LocalTime = LocalTime.of(14, 0)
val DINNER_START: LocalTime = LocalTime.of(17, 30)
val DINNER_END: LocalTime = LocalTime.of(20, 0)

/** Próximo disparo de um horário diário (qualquer dia), estritamente depois de [now]. */
fun nextDailyOccurrence(now: LocalDateTime, time: LocalTime): LocalDateTime {
    val today = now.toLocalDate().atTime(time)
    return if (today.isAfter(now)) today else today.plusDays(1)
}
