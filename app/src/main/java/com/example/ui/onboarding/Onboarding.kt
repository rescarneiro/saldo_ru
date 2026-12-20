package com.example.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import com.example.ui.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Meal
import com.example.ui.components.TimePickerDialog
import com.example.ui.components.mealVisual
import com.example.ui.format.formatTime
import com.example.ui.icons.rounded.ConfirmationNumber
import com.example.ui.icons.rounded.NotificationsActive
import com.example.ui.icons.rounded.PhotoLibrary
import com.example.ui.icons.rounded.QrCode2
import com.example.ui.icons.rounded.QrCodeScanner
import com.example.ui.settings.DaysRow
import com.example.ui.viewmodel.ReminderUiState
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Boas-vindas em três passos para quem instala o app: saldo atual, QR code da carteirinha
 * e lembretes. Tudo pode ser mudado depois em Ajustes.
 */
@Composable
fun Onboarding(
    hasQr: Boolean,
    qrBusy: Boolean,
    reminders: ReminderUiState,
    onBalance: (Int) -> Unit,
    onScanQr: () -> Unit,
    onPickQr: () -> Unit,
    onRemindersEnabled: (Boolean) -> Unit,
    onReminderDays: (Set<DayOfWeek>) -> Unit,
    onReminderTime: (Meal, LocalTime?) -> Unit,
    onFinish: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var balanceText by rememberSaveable { mutableStateOf("") }

    Surface(Modifier.fillMaxSize().testTag("onboarding"), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            StepDots(step, Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp))
            val motion = MaterialTheme.motionScheme
            AnimatedContent(
                step,
                // Avançar desliza para a esquerda; voltar, para a direita (mola espacial + opacidade).
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(motion.defaultSpatialSpec()) { it / 4 * dir } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                        (slideOutHorizontally(motion.defaultSpatialSpec()) { -it / 4 * dir } + fadeOut(motion.fastEffectsSpec()))
                },
                label = "step",
                modifier = Modifier.weight(1f)
            ) { s ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (s) {
                        0 -> BalanceStep(balanceText) { balanceText = it }
                        1 -> QrStep(hasQr, qrBusy, onScanQr, onPickQr)
                        else -> ReminderStep(reminders, onRemindersEnabled, onReminderDays, onReminderTime)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) TextButton(onClick = { step-- }) { Text("Voltar") }
                Spacer(Modifier.weight(1f))
                val label = when {
                    step == 1 && !hasQr -> "Agora não"
                    step == 2 -> "Começar"
                    else -> "Continuar"
                }
                Button(
                    onClick = {
                        when (step) {
                            0 -> { onBalance(balanceText.toIntOrNull() ?: 0); step = 1 }
                            1 -> step = 2
                            else -> onFinish()
                        }
                    },
                    modifier = Modifier.height(48.dp).testTag("onboarding_next")
                ) { Text(label) }
            }
        }
    }
}

@Composable
private fun StepDots(step: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { i ->
            Box(
                Modifier.size(width = if (i == step) 24.dp else 8.dp, height = 8.dp).clip(CircleShape)
                    .background(if (i == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun StepHeader(icon: ImageVector, title: String, text: String) {
    Spacer(Modifier.height(24.dp))
    Box(
        Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(44.dp)) }
    Spacer(Modifier.height(20.dp))
    Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    Spacer(Modifier.height(28.dp))
}

@Composable
private fun BalanceStep(value: String, onValue: (String) -> Unit) {
    StepHeader(
        Icons.Rounded.ConfirmationNumber,
        "Bem-vindo ao Saldo RU",
        "Registre almoços, jantares e recargas e saiba quantos tickets ainda tem. Para começar: quantos tickets você tem agora?"
    )
    val n = value.toIntOrNull() ?: 0
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FilledTonalIconButton(onClick = { onValue((n - 1).coerceAtLeast(0).toString()) }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.Remove, "Menos um")
        }
        OutlinedTextField(
            value = value,
            onValueChange = { t -> onValue(t.filter { it.isDigit() }.take(3)) },
            placeholder = { Text("0", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.width(120.dp).testTag("onboarding_balance")
        )
        FilledTonalIconButton(onClick = { onValue((n + 1).coerceAtMost(999).toString()) }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.Add, "Mais um")
        }
    }
    Spacer(Modifier.height(12.dp))
    Text("tickets", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(32.dp))
    Text(
        "Projeto independente, feito por um estudante, sem vínculo oficial com a universidade. " +
            "O saldo é o que você registra aqui, não o do sistema do RU.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun QrStep(hasQr: Boolean, busy: Boolean, onScan: () -> Unit, onPick: () -> Unit) {
    StepHeader(
        Icons.Rounded.QrCode2,
        "QR code da carteirinha",
        "Guarde o QR code da carteirinha para mostrá-lo na entrada do RU com o brilho no máximo. " +
            "Vale a câmera ou uma foto ou print (inclusive da Google Carteira)."
    )
    when {
        busy -> LoadingIndicator(Modifier.size(64.dp))
        hasQr -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("QR code salvo", style = MaterialTheme.typography.titleMedium)
        }
        else -> {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Rounded.QrCodeScanner, null); Spacer(Modifier.width(8.dp)); Text("Ler com a câmera")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Rounded.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Escolher uma foto")
            }
        }
    }
}

@Composable
private fun ReminderStep(
    reminders: ReminderUiState,
    onEnabled: (Boolean) -> Unit,
    onDays: (Set<DayOfWeek>) -> Unit,
    onTime: (Meal, LocalTime?) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<Meal?>(null) }
    StepHeader(
        Icons.Rounded.NotificationsActive,
        "Lembretes",
        "O app pergunta se você usou o ticket, e um toque em \"Sim\" desconta do saldo. Escolha os dias e as refeições."
    )
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { onEnabled(!reminders.enabled) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Receber lembretes", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = reminders.enabled, onCheckedChange = onEnabled)
            }
            DaysRow(reminders.schedule.days, enabled = reminders.enabled, onChange = onDays)
            Meal.entries.forEach { meal ->
                val on = reminders.isOn(meal)
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = reminders.enabled && on) { editing = meal }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(mealVisual(meal).icon, null)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(meal.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (on) "Às ${formatTime(reminders.time(meal))} · toque para mudar" else "Sem lembrete",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = on,
                        enabled = reminders.enabled,
                        onCheckedChange = { onTime(meal, if (it) reminders.time(meal) else null) }
                    )
                }
            }
        }
    }
    editing?.let { meal ->
        TimePickerDialog(
            title = "Horário da pergunta do ${meal.label.lowercase()}",
            initial = reminders.time(meal),
            onDismiss = { editing = null },
            onConfirm = { onTime(meal, it); editing = null },
        )
    }
}
