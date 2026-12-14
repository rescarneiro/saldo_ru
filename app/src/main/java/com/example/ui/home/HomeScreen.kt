package com.example.ui.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import com.example.ui.components.LogRow
import com.example.ui.components.SectionTitle
import com.example.ui.components.mealVisual
import com.example.ui.format.formatDecimal
import com.example.ui.format.formatTime
import com.example.ui.format.plural
import com.example.ui.icons.rounded.ConfirmationNumber
import com.example.ui.icons.rounded.EditCalendar
import com.example.ui.icons.rounded.NotificationsOff
import com.example.ui.icons.rounded.Tune
import com.example.ui.icons.rounded.FileDownload
import com.example.ui.theme.BrandBlue
import com.example.ui.icons.rounded.QrCode2
import com.example.domain.RuNotice
import com.example.ui.icons.rounded.EventBusy
import com.example.update.AvailableUpdate
import com.example.ui.theme.BrandBlueBright
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.meal
import com.example.ui.viewmodel.TicketUiState

@Composable
fun HomeScreen(
    state: TicketUiState,
    contentPadding: PaddingValues,
    showPermissionBanner: Boolean,
    onRequestPermission: () -> Unit,
    onShowQr: () -> Unit,
    ruNotice: RuNotice? = null,
    update: AvailableUpdate?,
    onDownloadUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onMeal: (Meal) -> Unit,
    onRecharge: () -> Unit,
    onPastMeal: () -> Unit,
    onAdjust: () -> Unit,
    onOpenLog: (TicketLog) -> Unit,
    onSeeAll: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { BalanceCard(state, onShowQr = onShowQr) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MealButton(Meal.LUNCH, state.todayLunch, Modifier.weight(1f)) { onMeal(Meal.LUNCH) }
                MealButton(Meal.DINNER, state.todayDinner, Modifier.weight(1f)) { onMeal(Meal.DINNER) }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                QuickAction(Icons.Rounded.Add, "Recarregar", "dashboard_recharge_button", onRecharge)
                QuickAction(Icons.Rounded.EditCalendar, "Esqueci", "past_meal_button", onPastMeal)
                QuickAction(Icons.Rounded.Tune, "Corrigir", "dashboard_adjust_button", onAdjust)
            }
        }

        if (ruNotice != null) {
            item { NoticeCard(ruNotice) }
        }

        if (update != null) {
            item { UpdateBanner(update, onDownloadUpdate, onDismissUpdate) }
        }

        if (showPermissionBanner) {
            item { PermissionBanner(onRequestPermission) }
        }

        item {
            SectionTitle("Atividade recente") {
                if (state.logs.isNotEmpty()) TextButton(onClick = onSeeAll) { Text("Ver tudo") }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large
            ) {
                if (state.logs.isEmpty()) {
                    Text(
                        "Nenhum registro ainda. Comece lançando sua última recarga em \"Recarregar\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    val recent = state.logs.take(5)
                    recent.forEachIndexed { i, log ->
                        LogRow(
                            log,
                            modifier = Modifier.clickable { onOpenLog(log) },
                            dateLabel = recentLabel(log, state)
                        )
                        if (i < recent.lastIndex) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

private fun recentLabel(log: TicketLog, state: TicketUiState): String {
    val zone = java.time.ZoneId.systemDefault()
    val d = java.time.Instant.ofEpochMilli(log.timestamp).atZone(zone).toLocalDate()
    val day = when (d) {
        state.today -> "Hoje"
        state.today.minusDays(1) -> "Ontem"
        else -> com.example.ui.format.formatShortDate(d)
    }
    return "$day, ${formatTime(log.timestamp)}"
}

/** Cartão do saldo, no formato de um cartão de carteira digital (proporção de cartão bancário). */
@Composable
fun BalanceCard(state: TicketUiState, modifier: Modifier = Modifier, onShowQr: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(BrandBlueBright, BrandBlue, BrandBlueDeep), start = Offset.Zero, end = Offset.Infinite))
            .then(
                if (onShowQr != null) Modifier.clickable(onClickLabel = "Mostrar QR code", onClick = onShowQr) else Modifier
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "Saldo: ${state.balance} tickets"
            }
            .testTag("balance_card")
    ) {
        // Decoração: arcos translúcidos, como a textura de um cartão
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.06f), radius = size.height * 0.95f, center = Offset(size.width * 1.02f, size.height * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.05f), radius = size.height * 0.6f, center = Offset(size.width * 0.95f, size.height * 1.1f))
        }
        Column(Modifier.fillMaxSize().padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ConfirmationNumber, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Restaurante Universitário",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onShowQr != null) {
                    Surface(
                        onClick = onShowQr,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                        modifier = Modifier.testTag("qr_button")
                    ) {
                        Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("QR code", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    Text("RU", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("Saldo", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (state.balance < 0) "−${-state.balance}" else state.balance.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    modifier = Modifier.testTag("balance_display")
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.balance == 1 || state.balance == -1) "ticket" else "tickets",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    estimateText(state),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f),
                    maxLines = 2
                )
                StatusChip(state)
            }
        }
    }
}

private fun estimateText(state: TicketUiState): String {
    val rate = state.mealsPerWeekday
    return when {
        !state.loaded -> ""
        state.isNegative -> "Há tickets usados sem recarga lançada."
        state.logs.isEmpty() -> "Lance sua última recarga para começar."
        state.balance == 0 -> "Sem tickets no app."
        state.weekdaysCovered != null && rate != null ->
            "≈ ${plural(state.weekdaysCovered, "dia útil", "dias úteis")} no seu ritmo (${formatDecimal(rate)} refeição/dia)"
        else -> "Dá para ${plural(state.balance, "refeição", "refeições")}."
    }
}

@Composable
private fun StatusChip(state: TicketUiState) {
    val (label, bg, fg) = when {
        state.isNegative -> Triple("Negativo", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        state.isLow && state.loaded && state.logs.isNotEmpty() -> Triple("Saldo baixo", MaterialTheme.meal.lunchContainer, MaterialTheme.meal.onLunchContainer)
        else -> return
    }
    Surface(color = bg, contentColor = fg, shape = CircleShape) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun MealButton(meal: Meal, registered: TicketLog?, modifier: Modifier, onClick: () -> Unit) {
    val v = mealVisual(meal)
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 112.dp).testTag(if (meal == Meal.LUNCH) "consume_lunch_button" else "consume_dinner_button"),
        shape = MaterialTheme.shapes.extraLarge,
        color = v.container,
        contentColor = v.content
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(v.icon, null, Modifier.size(28.dp))
                Spacer(Modifier.weight(1f))
                if (registered != null) Icon(Icons.Rounded.CheckCircle, "Registrado hoje", Modifier.size(22.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(meal.label, style = MaterialTheme.typography.titleLarge)
            Text(
                if (registered != null) "Registrado às ${formatTime(registered.timestamp)}" else "Usei · −1 ticket",
                style = MaterialTheme.typography.bodyMedium,
                color = v.content.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(56.dp).testTag(tag),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Icon(icon, contentDescription = label)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun NoticeCard(notice: RuNotice) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.testTag("ru_notice")
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EventBusy, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(notice.title, style = MaterialTheme.typography.titleSmall)
                Text(notice.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UpdateBanner(update: AvailableUpdate, onDownload: () -> Unit, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.testTag("update_banner")
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
                Icon(Icons.Rounded.FileDownload, null)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Versão ${update.version} disponível", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Baixe o arquivo e abra-o para atualizar. Seus registros são mantidos.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Agora não") }
                TextButton(onClick = onDownload) { Text("Baixar") }
            }
        }
    }
}

@Composable
private fun PermissionBanner(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsOff, null)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Lembretes sem permissão", style = MaterialTheme.typography.titleSmall)
                Text("Toque para permitir notificações.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
