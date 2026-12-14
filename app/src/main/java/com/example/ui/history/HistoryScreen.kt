package com.example.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.TicketLog
import com.example.domain.DayActivity
import com.example.domain.localDate
import com.example.ui.components.LogRow
import com.example.ui.components.MealLegend
import com.example.ui.components.MealRing
import com.example.ui.components.mealVisual
import com.example.ui.format.formatDayHeader
import com.example.ui.format.formatMonthYear
import com.example.ui.format.plural
import com.example.ui.icons.rounded.ChevronLeft
import com.example.ui.icons.rounded.ChevronRight
import com.example.ui.theme.meal
import com.example.ui.viewmodel.TicketUiState
import com.example.data.model.Meal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun HistoryScreen(
    state: TicketUiState,
    contentPadding: PaddingValues,
    onOpenLog: (TicketLog) -> Unit,
    initialMonth: YearMonth = YearMonth.from(state.today),
    initialSelected: LocalDate? = null,
    /** Motivo de o RU não abrir no dia (feriado, recesso, pausa), ou null. */
    closedReason: (LocalDate) -> String? = { null },
) {
    val zone = remember { ZoneId.systemDefault() }
    var month by remember { mutableStateOf(initialMonth) }
    var selected by remember { mutableStateOf(initialSelected) }

    val monthLogs = remember(state.logs, month) {
        state.logs.filter { YearMonth.from(it.localDate(zone)) == month }
    }
    val visible = remember(monthLogs, selected) {
        if (selected == null) monthLogs else monthLogs.filter { it.localDate(zone) == selected }
    }
    val groups = remember(visible) { visible.groupBy { it.localDate(zone) }.toList() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MealCalendar(
                month = month,
                today = state.today,
                activity = state.activity,
                selected = selected,
                closedReason = closedReason,
                onSelect = { selected = if (selected == it) null else it },
                onMonthChange = { month = it; selected = null }
            )
        }
        item { MonthSummary(month, state.activity) }

        if (selected != null) {
            item {
                InputChip(
                    selected = true,
                    onClick = { selected = null },
                    label = { Text("Mostrando ${formatDayHeader(selected!!, state.today).lowercase()}") },
                    trailingIcon = { Icon(Icons.Rounded.Close, "Limpar filtro", Modifier.size(18.dp)) }
                )
            }
            closedReason(selected!!)?.let { reason ->
                item {
                    Text(
                        "Sem RU neste dia: $reason.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        if (groups.isEmpty()) {
            item {
                Text(
                    if (selected != null) "Nenhum registro neste dia." else "Nenhum registro em ${formatMonthYear(month).lowercase()}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            }
        }

        items(groups, key = { it.first.toEpochDay() }) { (day, logs) ->
            Column {
                Text(
                    formatDayHeader(day, state.today),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
                )
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large
                ) {
                    logs.forEachIndexed { i, log ->
                        LogRow(log, modifier = Modifier.clickable { onOpenLog(log) })
                        if (i < logs.lastIndex) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

private val WEEK_LABELS = listOf("D", "S", "T", "Q", "Q", "S", "S")

@Composable
fun MealCalendar(
    month: YearMonth,
    today: LocalDate,
    activity: Map<LocalDate, DayActivity>,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
    closedReason: (LocalDate) -> String? = { null },
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                    Icon(Icons.Rounded.ChevronLeft, "Mês anterior")
                }
                Text(
                    formatMonthYear(month),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onMonthChange(month.plusMonths(1)) },
                    // Meses futuros: só para ver feriados e recessos (até 12 meses à frente).
                    enabled = month < YearMonth.from(today).plusMonths(12)
                ) {
                    Icon(Icons.Rounded.ChevronRight, "Próximo mês")
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth()) {
                WEEK_LABELS.forEachIndexed { i, l ->
                    Text(
                        l,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (i == 0 || i == 6) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            // Semana começando no domingo, como nos calendários brasileiros
            val leading = month.atDay(1).dayOfWeek.value % 7
            val cells = List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        val day = week.getOrNull(i)
                        Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                            if (day != null) {
                                DayCell(day, today, activity[day], day == selected, closedReason(day) != null) { onSelect(day) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            MealLegend()
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, today: LocalDate, act: DayActivity?, isSelected: Boolean, closed: Boolean, onClick: () -> Unit) {
    val isToday = day == today
    val future = day.isAfter(today)
    val weekend = day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY
    val lunch = act?.hasLunch == true
    val dinner = act?.hasDinner == true
    val description = buildString {
        append(day.dayOfMonth)
        when {
            lunch && dinner -> append(", almoço e jantar")
            lunch -> append(", almoço")
            dinner -> append(", jantar")
        }
        if ((act?.recharged ?: 0) > 0) append(", recarga")
        if (closed) append(", sem RU")
    }
    Box(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxSize()
            .clip(CircleShape)
            .then(
                when {
                    isSelected -> Modifier.background(MaterialTheme.colorScheme.primary)
                    isToday -> Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                    else -> Modifier
                }
            )
            .clickable(enabled = !future || closed, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        MealRing(lunch, dinner, Modifier.fillMaxSize().padding(3.dp))
        if (closed) {
            // Dia útil sem RU (feriado, recesso, pausa): riscado em vermelho.
            val red = MaterialTheme.colorScheme.error
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(9.dp)) {
                drawLine(
                    red, start = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    end = androidx.compose.ui.geometry.Offset(0f, size.height),
                    strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
        Text(
            day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || lunch || dinner) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                future -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                weekend -> MaterialTheme.colorScheme.outline
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
        if ((act?.recharged ?: 0) > 0) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp)
                    .size(6.dp).background(MaterialTheme.meal.positive, CircleShape)
            )
        }
    }
}

@Composable
private fun MonthSummary(month: YearMonth, activity: Map<LocalDate, DayActivity>) {
    val days = activity.filterKeys { YearMonth.from(it) == month }.values
    val lunches = days.sumOf { it.lunches }
    val dinners = days.sumOf { it.dinners }
    val both = days.count { it.hasLunch && it.hasDinner }
    val lv = mealVisual(Meal.LUNCH)
    val dv = mealVisual(Meal.DINNER)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryTile(lunches.toString(), if (lunches == 1) "almoço" else "almoços", lv.container, lv.content, Modifier.weight(1f)) {
            Icon(lv.icon, null, Modifier.size(20.dp), tint = lv.content)
        }
        SummaryTile(dinners.toString(), if (dinners == 1) "jantar" else "jantares", dv.container, dv.content, Modifier.weight(1f)) {
            Icon(dv.icon, null, Modifier.size(20.dp), tint = dv.content)
        }
        SummaryTile(
            both.toString(), "c/ os dois",
            MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)
        ) { MealRing(lunch = true, dinner = true, modifier = Modifier.size(20.dp), strokeWidth = 3.dp) }
    }
}

@Composable
private fun SummaryTile(
    value: String,
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier.clip(MaterialTheme.shapes.large).background(container).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.size(10.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleLarge, color = content)
            Text(label, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
        }
    }
}
