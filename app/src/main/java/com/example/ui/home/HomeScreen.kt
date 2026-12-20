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
import com.example.ui.icons.rounded.QrCode2
import com.example.domain.RuNotice
import com.example.ui.icons.rounded.EventBusy
import com.example.update.AvailableUpdate
import com.example.ui.theme.meal
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.viewmodel.BalanceLevel
import com.example.ui.theme.BalanceGradients
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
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
        item { BalanceCard(state, onShowQr = onShowQr, onRecharge = onRecharge) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MealButton(Meal.LUNCH, state.todayLunch, Modifier.weight(1f)) { onMeal(Meal.LUNCH) }
                MealButton(Meal.DINNER, state.todayDinner, Modifier.weight(1f)) { onMeal(Meal.DINNER) }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                QuickAction(Icons.Rounded.Add, "Recarregar", "dashboard_recharge_button", primary = true, onClick = onRecharge)
                QuickAction(Icons.Rounded.EditCalendar, "Esqueci", "past_meal_button", onClick = onPastMeal)
                QuickAction(Icons.Rounded.Tune, "Corrigir", "dashboard_adjust_button", onClick = onAdjust)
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

/**
 * Cartão do saldo, no formato de um cartão de carteira digital (proporção de cartão bancário).
 * A cor diz a situação: azul (normal), âmbar (1 ou 2 tickets), vermelho (zero ou negativo).
 * A cor muda com mola sem quique (effects); o número desliza com mola espacial.
 */
@Composable
fun BalanceCard(
    state: TicketUiState,
    modifier: Modifier = Modifier,
    onShowQr: (() -> Unit)? = null,
    onRecharge: (() -> Unit)? = null,
) {
    val motion = MaterialTheme.motionScheme
    val level = state.level
    val target = when (level) {
        BalanceLevel.OK -> BalanceGradients.ok
        BalanceLevel.LOW -> BalanceGradients.low
        BalanceLevel.EMPTY, BalanceLevel.NEGATIVE -> BalanceGradients.empty
    }
    val c0 by animateColorAsState(target[0], motion.slowEffectsSpec(), label = "c0")
    val c1 by animateColorAsState(target[1], motion.slowEffectsSpec(), label = "c1")
    val c2 by animateColorAsState(target[2], motion.slowEffectsSpec(), label = "c2")

    // Ao entrar num estado de alerta, o cartão dá um pequeno "pulo" para chamar a atenção.
    val scale = remember { Animatable(1f) }
    var lastLevel by remember { mutableStateOf(level) }
    LaunchedEffect(level) {
        if (level != lastLevel && level != BalanceLevel.OK) {
            scale.animateTo(1.03f, motion.fastSpatialSpec())
            scale.animateTo(1f, motion.defaultSpatialSpec())
        }
        lastLevel = level
    }

    val status = when (level) {
        BalanceLevel.OK -> null
        BalanceLevel.LOW -> "Saldo baixo"
        BalanceLevel.EMPTY -> "Sem tickets"
        BalanceLevel.NEGATIVE -> "Saldo negativo"
    }
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(shape)
            .background(Brush.linearGradient(listOf(c0, c1, c2), start = Offset.Zero, end = Offset.Infinite))
            .then(
                if (onShowQr != null) Modifier.clickable(onClickLabel = "Mostrar QR code", onClick = onShowQr) else Modifier
            )
            .semantics(mergeDescendants = true) {
                contentDescription = (status?.let { "$it. " } ?: "") + "Saldo: ${state.balance} tickets"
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (status != null) {
                    Icon(Icons.Rounded.Warning, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    status ?: "Saldo",
                    style = if (status != null) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.labelLarge,
                    color = if (status != null) Color.White else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.testTag("balance_status")
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedContent(
                    targetState = state.balance,
                    transitionSpec = {
                        // Gastou: o número novo entra por cima; recarregou: por baixo.
                        val dir = if (targetState < initialState) -1 else 1
                        (slideInVertically(motion.defaultSpatialSpec()) { h -> h * dir } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                            (slideOutVertically(motion.defaultSpatialSpec()) { h -> -h * dir } + fadeOut(motion.fastEffectsSpec())) using
                            SizeTransform(clip = true)
                    },
                    label = "balance"
                ) { b ->
                    Text(
                        text = if (b < 0) "−${-b}" else b.toString(),
                        style = MaterialTheme.typography.displayLargeEmphasized,
                        color = Color.White,
                        modifier = Modifier.testTag("balance_display")
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.balance == 1 || state.balance == -1) "ticket" else "tickets",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    cardMessage(state, level),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (level == BalanceLevel.OK) Color.White.copy(alpha = 0.88f) else Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (level != BalanceLevel.OK && onRecharge != null) {
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onRecharge,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = c1),
                        contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                        modifier = Modifier.height(40.dp).testTag("card_recharge")
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Recarregar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun cardMessage(state: TicketUiState, level: BalanceLevel): String {
    val rate = state.mealsPerWeekday
    return when {
        !state.loaded -> ""
        state.logs.isEmpty() -> "Lance sua última recarga para começar."
        level == BalanceLevel.NEGATIVE -> "Há refeições sem recarga lançada."
        level == BalanceLevel.EMPTY -> "Recarregue antes da próxima refeição."
        level == BalanceLevel.LOW -> "Dá para mais ${plural(state.balance, "refeição", "refeições")}."
        state.weekdaysCovered != null && rate != null ->
            "≈ ${plural(state.weekdaysCovered, "dia útil", "dias úteis")} no seu ritmo (${formatDecimal(rate)} refeição/dia)"
        else -> "Dá para ${plural(state.balance, "refeição", "refeições")}."
    }
}

@Composable
private fun MealButton(meal: Meal, registered: TicketLog?, modifier: Modifier, onClick: () -> Unit) {
    val v = mealVisual(meal)
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Ao tocar, os cantos se fecham um pouco e o botão encolhe (molas rápidas, como nos botões Expressive).
    val corner by animateDpAsState(if (pressed) 20.dp else 32.dp, motion.fastSpatialSpec(), label = "corner")
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, motion.fastSpatialSpec(), label = "scale")
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .heightIn(min = 112.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .testTag(if (meal == Meal.LUNCH) "consume_lunch_button" else "consume_dinner_button"),
        shape = RoundedCornerShape(corner),
        color = v.container,
        contentColor = v.content
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(v.icon, null, Modifier.size(28.dp))
                Spacer(Modifier.weight(1f))
                // O check entra com mola espacial (cresce) e opacidade sem quique.
                AnimatedVisibility(
                    visible = registered != null,
                    enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                    exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                ) {
                    Icon(Icons.Rounded.CheckCircle, "Registrado hoje", Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(meal.label, style = MaterialTheme.typography.titleLargeEmphasized)
            Text(
                if (registered != null) "Registrado às ${formatTime(registered.timestamp)}" else "Usei · −1 ticket",
                style = MaterialTheme.typography.bodyMedium,
                color = v.content.copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * Atalho com ícone num contêiner de forma própria. "Recarregar" é o principal e usa a forma
 * de biscoito (Cookie9Sided) em primary; os outros, círculos em secondaryContainer.
 */
@Composable
private fun QuickAction(icon: ImageVector, label: String, tag: String, primary: Boolean = false, onClick: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, motion.fastSpatialSpec(), label = "press")
    val rotation by animateFloatAsState(if (pressed && primary) 30f else 0f, motion.fastSpatialSpec(), label = "spin")
    val shape = if (primary) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    val container = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val content = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(vertical = 4.dp)
    ) {
        Box(
            Modifier
                .size(60.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = rotation }
                .background(container, shape),
            contentAlignment = Alignment.Center
        ) {
            // O ícone gira em sentido contrário para continuar reto enquanto a forma gira.
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.graphicsLayer { rotationZ = -rotation })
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
