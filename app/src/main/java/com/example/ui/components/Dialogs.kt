package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import com.example.ui.format.formatShortDate
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LogType
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import com.example.data.model.detail
import com.example.data.model.title
import com.example.domain.DayActivity
import com.example.ui.format.formatDayHeader
import com.example.ui.format.formatFullDate
import com.example.ui.format.formatTime
import com.example.ui.viewmodel.MealPrompt
import com.example.ui.viewmodel.PendingImport
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun RechargeDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    val amount = text.toIntOrNull()
    val valid = amount != null && amount in 1..999
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recarregar tickets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 20).forEach { v ->
                        FilterChip(
                            selected = amount == v,
                            onClick = { text = v.toString() },
                            label = { Text("+$v") }
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { s -> text = s.filter(Char::isDigit).take(3) },
                    label = { Text("Quantidade") },
                    suffix = { Text("tickets") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("recharge_input")
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(amount!!) }, enabled = valid, modifier = Modifier.testTag("recharge_confirm")) {
                Text("Adicionar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdjustBalanceDialog(current: Int, onDismiss: () -> Unit, onConfirm: (Int, String) -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    var reason by remember { mutableStateOf("") }
    // Aceita um "-" inicial para o caso (raro) de saldo real negativo
    val value = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Corrigir saldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Informe o saldo real, conferido no sistema do RU. Use quando o app e o saldo real divergirem.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Para uma refeição que você esqueceu de registrar, prefira \"Esqueci\": assim ela entra no dia certo do calendário.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { s ->
                        text = (if (s.startsWith("-")) "-" else "") + s.filter(Char::isDigit).take(3)
                    },
                    label = { Text("Saldo exato") },
                    suffix = { Text("tickets") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("adjust_balance_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(80) },
                    label = { Text("Motivo (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(value!!, reason) }, enabled = value != null, modifier = Modifier.testTag("adjust_confirm")) {
                Text("Salvar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastMealDialog(
    today: LocalDate,
    activity: Map<LocalDate, DayActivity>,
    onDismiss: () -> Unit,
    onConfirm: (Meal, LocalDate) -> Unit,
) {
    val todayUtc = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = today.minusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtc
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    )
    var meal by remember { mutableStateOf(Meal.LUNCH) }
    val selected = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
    val existing = selected?.let { activity[it] }
    val duplicate = existing != null && (if (meal == Meal.LUNCH) existing.hasLunch else existing.hasDinner)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(meal, selected!!) }, enabled = selected != null) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) {
        DatePicker(
            state = state,
            showModeToggle = false,
            title = {
                Text(
                    "Refeição esquecida",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            headline = {
                // O cabeçalho reúne a escolha da refeição e o resumo do que será feito
                Column(Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp)) {
                    Text(
                        selected?.let { formatDayHeader(it, today) } ?: "Escolha o dia",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        Meal.entries.forEachIndexed { i, m ->
                            SegmentedButton(
                                selected = meal == m,
                                onClick = { meal = m },
                                shape = SegmentedButtonDefaults.itemShape(i, Meal.entries.size),
                                icon = { Icon(mealVisual(m).icon, null, Modifier.size(18.dp)) }
                            ) { Text(m.label) }
                        }
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (duplicate) "Já há ${meal.label.lowercase()} neste dia; outro registro desconta mais 1 ticket."
                            else "Desconta 1 ticket e marca o dia no calendário.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (duplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
        )
    }
}

@Composable
fun MealPromptDialog(prompt: MealPrompt, today: LocalDate, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val (title, body) = when (prompt) {
        is MealPrompt.AlreadyRegistered -> {
            val day = if (prompt.date == today) "hoje" else "em ${formatFullDate(prompt.date)}"
            "${prompt.meal.label} já registrado" to
                "Há um registro de ${prompt.meal.label.lowercase()} $day às ${formatTime(prompt.existing.timestamp)}. " +
                "Registrar outro desconta mais 1 ticket (ex.: refeição de um convidado)."
        }
        is MealPrompt.WouldGoNegative ->
            "Saldo insuficiente no app" to
                "O saldo registrado é ${prompt.balance}. Registrar deixa o saldo negativo, o que costuma indicar uma recarga não lançada. " +
                "Você pode registrar agora e lançar a recarga depois."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Warning, null) },
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Registrar mesmo assim") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) else ButtonDefaults.buttonColors()
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun ImportDialog(p: PendingImport, onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = "Restaurar backup?",
    text = "O backup tem ${p.logs.size} registros e saldo final de ${p.fileBalance} tickets. " +
        "Os registros atuais serão substituídos.",
    confirmLabel = "Restaurar",
    destructive = true,
    onConfirm = onConfirm,
    onDismiss = onDismiss
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    title: String,
    initial: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
    /** Se informado, mostra o botão "Sem lembrete". */
    onNone: (() -> Unit)? = null,
) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
        dismissButton = {
            Row {
                if (onNone != null) TextButton(onClick = onNone, modifier = Modifier.testTag("time_none")) { Text("Sem lembrete") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}

/** Escolha do período de pausa dos lembretes (recesso, feriado, greve), com as duas datas incluídas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseDialog(
    today: LocalDate,
    current: Pair<LocalDate, LocalDate>?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onRemove: () -> Unit,
) {
    fun LocalDate.utc() = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    fun Long.date() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
    val todayUtc = today.utc()
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = current?.first?.utc(),
        initialSelectedEndDateMillis = current?.second?.utc(),
        initialDisplayedMonthMillis = (current?.first ?: today).utc(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtc
            override fun isSelectableYear(year: Int) = year >= today.year
        }
    )
    val start = state.selectedStartDateMillis?.date()
    val end = state.selectedEndDateMillis?.date() ?: start
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(start!!, end!!) }, enabled = start != null) { Text("Pausar") }
        },
        dismissButton = {
            Row {
                if (current != null) TextButton(onClick = onRemove) { Text("Remover pausa") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    ) {
        DateRangePicker(
            state = state,
            showModeToggle = false,
            modifier = Modifier.weight(1f),
            title = {
                Text(
                    "Pausar lembretes (recesso, feriado)",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            headline = {
                Column(Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp)) {
                    Text(
                        when {
                            start == null -> "Escolha o primeiro dia"
                            end == null || end == start -> formatShortDate(start)
                            else -> "${formatShortDate(start)} a ${formatShortDate(end)}"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        "Sem lembretes nem abertura no QR code nesses dias. Para um dia só, toque nele uma vez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

/** Detalhes de um lançamento, com opção de excluir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogDetailsSheet(log: TicketLog, today: LocalDate, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val date = Instant.ofEpochMilli(log.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(logVisual(log), size = 56.dp, iconSize = 28.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(log.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${formatDayHeader(date, today)} · ${formatTime(log.timestamp)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            DetailRow("Variação", when {
                log.amount > 0 -> "+${log.amount}"
                log.amount < 0 -> "−${-log.amount}"
                else -> "0"
            })
            DetailRow("Saldo depois", log.balanceAfter.toString())
            log.detail?.let { DetailRow("Observação", it) }
            if (log.type == LogType.MANUAL_ADJUST) {
                Text(
                    "Uma correção fixa o saldo naquele momento. Excluir lançamentos anteriores a ela não muda o saldo posterior.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Excluir registro")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
