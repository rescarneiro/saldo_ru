package com.example.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Meal
import com.example.domain.MonthlyStats
import com.example.ui.components.mealVisual
import com.example.ui.format.formatDecimal
import com.example.ui.format.formatMonthShort
import com.example.ui.format.formatMonthYear
import com.example.ui.format.plural
import com.example.ui.icons.rounded.Insights
import com.example.ui.theme.meal
import java.time.YearMonth

@Composable
fun StatsScreen(stats: List<MonthlyStats>, currentMonth: YearMonth, contentPadding: PaddingValues) {
    if (stats.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(contentPadding).padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Insights, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Sem dados ainda", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "As estatísticas aparecem depois dos primeiros registros de refeição.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SixMonthChart(stats, currentMonth) }
        items(stats, key = { it.month.toString() }) { MonthCard(it, it.month == currentMonth) }
    }
}

@Composable
private fun SixMonthChart(stats: List<MonthlyStats>, current: YearMonth) {
    val months = (5 downTo 0).map { current.minusMonths(it.toLong()) }
    val byMonth = stats.associateBy { it.month }
    val max = months.maxOf { byMonth[it]?.meals ?: 0 }.coerceAtLeast(1)
    val lunchColor = MaterialTheme.meal.lunch
    val dinnerColor = MaterialTheme.meal.dinner
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Refeições nos últimos 6 meses", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(160.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                months.forEach { m ->
                    val s = byMonth[m]
                    val lunches = s?.lunches ?: 0
                    val dinners = s?.dinners ?: 0
                    Column(
                        Modifier.weight(1f).fillMaxHeight().semantics {
                            contentDescription = "${formatMonthYear(m)}: $lunches almoços e $dinners jantares"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (lunches + dinners > 0) "${lunches + dinners}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Canvas(Modifier.weight(1f).fillMaxWidth()) {
                            val r = 8.dp.toPx()
                            val total = lunches + dinners
                            if (total == 0) {
                                val h = 4.dp.toPx()
                                drawRoundRect(empty, Offset(0f, size.height - h), Size(size.width, h), CornerRadius(h / 2))
                                return@Canvas
                            }
                            val fullH = (size.height * total / max).coerceAtLeast(4.dp.toPx())
                            val top = size.height - fullH
                            val lunchH = fullH * lunches / total
                            // Uma única barra com topo arredondado; almoço embaixo, jantar em cima
                            val bar = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        Rect(0f, top, size.width, size.height),
                                        topLeft = CornerRadius(r), topRight = CornerRadius(r),
                                        bottomLeft = CornerRadius(r / 3), bottomRight = CornerRadius(r / 3)
                                    )
                                )
                            }
                            clipPath(bar) {
                                drawRect(dinnerColor, Offset(0f, top), Size(size.width, fullH))
                                drawRect(lunchColor, Offset(0f, size.height - lunchH), Size(size.width, lunchH))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            formatMonthShort(m),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (m == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Dot(lunchColor, "Almoço")
                Dot(dinnerColor, "Jantar")
            }
        }
    }
}

@Composable
private fun Dot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthCard(s: MonthlyStats, isCurrent: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatMonthYear(s.month), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (isCurrent) Text("parcial", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealMetric(Meal.LUNCH, s.lunches, Modifier.weight(1f))
                MealMetric(Meal.DINNER, s.dinners, Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Row {
                Metric("Gastos", s.meals.toString(), Modifier.weight(1f))
                Metric("Recarregados", if (s.recharged > 0) "+${s.recharged}" else "0", Modifier.weight(1f), MaterialTheme.meal.positive)
                Metric("Por semana", s.perWeek?.let { formatDecimal(it) } ?: "–", Modifier.weight(1f))
            }
            if (s.meals > 0) {
                Spacer(Modifier.height(16.dp))
                ProportionBar(s.lunches, s.dinners)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                buildString {
                    append(plural(s.daysWithMeal, "dia", "dias")).append(" no RU")
                    if (s.daysWithBoth > 0) append(" · ").append(plural(s.daysWithBoth, "com almoço e jantar", "com almoço e jantar"))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (s.adjustmentCount > 0) {
                val net = if (s.adjustmentNet > 0) "+${s.adjustmentNet}" else if (s.adjustmentNet < 0) "−${-s.adjustmentNet}" else "0"
                Text(
                    "${plural(s.adjustmentCount, "correção", "correções")} de saldo ($net), fora dos totais",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MealMetric(meal: Meal, count: Int, modifier: Modifier) {
    val v = mealVisual(meal)
    Row(
        modifier.clip(MaterialTheme.shapes.large).background(v.container).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(v.icon, null, tint = v.content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(count.toString(), style = MaterialTheme.typography.headlineSmall, color = v.content)
            Text(if (meal == Meal.LUNCH) "almoços" else "jantares", style = MaterialTheme.typography.labelMedium, color = v.content)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProportionBar(lunches: Int, dinners: Int) {
    val total = (lunches + dinners).coerceAtLeast(1)
    Column {
        Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (lunches > 0) Box(Modifier.weight(lunches.toFloat()).fillMaxHeight().background(MaterialTheme.meal.lunch))
            if (dinners > 0) Box(Modifier.weight(dinners.toFloat()).fillMaxHeight().background(MaterialTheme.meal.dinner))
        }
        Spacer(Modifier.height(6.dp))
        Row {
            Text("Almoço ${lunches * 100 / total}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Jantar ${100 - lunches * 100 / total}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
