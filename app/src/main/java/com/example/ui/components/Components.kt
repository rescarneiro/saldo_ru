package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.LogType
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import com.example.data.model.detail
import com.example.data.model.title
import com.example.ui.format.formatTime
import com.example.ui.icons.rounded.Bedtime
import com.example.ui.icons.rounded.Payments
import com.example.ui.icons.rounded.Tune
import com.example.ui.icons.rounded.WbSunny
import com.example.ui.theme.meal

/** Ícone e cores de cada tipo de lançamento (sol = almoço, lua = jantar). */
data class LogVisual(val icon: ImageVector, val container: Color, val content: Color)

@Composable
fun mealVisual(meal: Meal): LogVisual {
    val c = MaterialTheme.meal
    return when (meal) {
        Meal.LUNCH -> LogVisual(Icons.Rounded.WbSunny, c.lunchContainer, c.onLunchContainer)
        Meal.DINNER -> LogVisual(Icons.Rounded.Bedtime, c.dinnerContainer, c.onDinnerContainer)
    }
}

@Composable
fun logVisual(log: TicketLog): LogVisual {
    val c = MaterialTheme.meal
    return when (log.type) {
        LogType.LUNCH -> mealVisual(Meal.LUNCH)
        LogType.DINNER -> mealVisual(Meal.DINNER)
        LogType.RECHARGE -> LogVisual(Icons.Rounded.Payments, c.positiveContainer, c.onPositiveContainer)
        else -> LogVisual(
            Icons.Rounded.Tune,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
fun IconBadge(visual: LogVisual, size: Dp = 40.dp, iconSize: Dp = 20.dp) {
    Box(
        modifier = Modifier.size(size).background(visual.container, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(visual.icon, contentDescription = null, tint = visual.content, modifier = Modifier.size(iconSize))
    }
}

/** Uma linha do histórico, no estilo das listas de transações. */
@Composable
fun LogRow(log: TicketLog, modifier: Modifier = Modifier, showTimeOnly: Boolean = true, dateLabel: String? = null) {
    val positive = log.amount > 0
    val amountColor = when {
        log.type == LogType.MANUAL_ADJUST -> MaterialTheme.colorScheme.onSurfaceVariant
        positive -> MaterialTheme.meal.positive
        else -> MaterialTheme.colorScheme.onSurface
    }
    val supporting = listOfNotNull(
        dateLabel ?: if (showTimeOnly) formatTime(log.timestamp) else null,
        log.detail
    ).joinToString(" · ")
    ListItem(
        modifier = modifier,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { IconBadge(logVisual(log)) },
        headlineContent = { Text(log.title, fontWeight = FontWeight.Medium) },
        supportingContent = { if (supporting.isNotEmpty()) Text(supporting) },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = when {
                        log.amount > 0 -> "+${log.amount}"
                        log.amount < 0 -> "−${-log.amount}"
                        else -> "0"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = amountColor
                )
                Text(
                    "saldo ${log.balanceAfter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

/**
 * Anel do calendário: metade esquerda = almoço (âmbar), metade direita = jantar (anil).
 * A posição também codifica a refeição, não só a cor.
 */
@Composable
fun MealRing(
    lunch: Boolean,
    dinner: Boolean,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 3.5.dp,
    showTrack: Boolean = true,
) {
    val lunchColor = MaterialTheme.meal.lunch
    val dinnerColor = MaterialTheme.meal.dinner
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Canvas(modifier) {
        val sw = strokeWidth.toPx()
        val d = size.minDimension - sw
        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        val arcSize = Size(d, d)
        val gap = 14f // graus entre as metades
        if (showTrack && (lunch || dinner)) {
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
        }
        // Esquerda: de 90° (baixo) a 270° (topo), passando pela esquerda
        if (lunch) drawArc(lunchColor, 90f + gap / 2, 180f - gap, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        // Direita: de 270° (topo) a 90° (baixo), passando pela direita
        if (dinner) drawArc(dinnerColor, 270f + gap / 2, 180f - gap, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun MealLegend(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LegendItem("Almoço") { MealRing(lunch = true, dinner = false, modifier = Modifier.size(16.dp), strokeWidth = 2.5.dp) }
        LegendItem("Jantar") { MealRing(lunch = false, dinner = true, modifier = Modifier.size(16.dp), strokeWidth = 2.5.dp) }
        LegendItem("Os dois") { MealRing(lunch = true, dinner = true, modifier = Modifier.size(16.dp), strokeWidth = 2.5.dp) }
        LegendItem("Recarga") {
            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(6.dp).background(MaterialTheme.meal.positive, CircleShape))
            }
        }
    }
}


@Composable
private fun LegendItem(label: String, icon: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

/**
 * Escolha única com botões conectados do Material 3 Expressive (substitui o SegmentedButton):
 * o botão escolhido vira pílula e os vizinhos se ajustam, com molas.
 */
@Composable
fun <T> ConnectedChoice(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    icon: (@Composable (T) -> androidx.compose.ui.graphics.vector.ImageVector)? = null,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, o ->
            androidx.compose.material3.ToggleButton(
                checked = o == selected,
                onCheckedChange = { onSelect(o) },
                shapes = when (i) {
                    0 -> androidx.compose.material3.ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> androidx.compose.material3.ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> androidx.compose.material3.ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(1f).semantics { this.role = androidx.compose.ui.semantics.Role.RadioButton }
            ) {
                if (icon != null) {
                    Icon(icon(o), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label(o), maxLines = 1)
            }
        }
    }
}
