package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Meal
import com.example.data.settings.ThemeMode
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.TimePickerDialog
import com.example.ui.components.mealVisual
import com.example.ui.format.formatNextReminder
import com.example.ui.format.formatTime
import com.example.ui.icons.rounded.BrightnessAuto
import com.example.ui.icons.rounded.DarkMode
import com.example.ui.icons.rounded.DeleteForever
import com.example.ui.icons.rounded.FileDownload
import com.example.ui.icons.rounded.FileUpload
import com.example.ui.icons.rounded.LightMode
import com.example.ui.icons.rounded.NotificationsActive
import com.example.ui.icons.rounded.Palette
import com.example.ui.icons.rounded.TableView
import com.example.ui.viewmodel.ReminderUiState
import com.example.ui.icons.rounded.QrCode2
import com.example.domain.LUNCH_START
import com.example.domain.LUNCH_END
import com.example.domain.DINNER_START
import com.example.domain.DINNER_END
import com.example.ui.icons.rounded.QrCodeScanner
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.style.TextAlign
import com.example.domain.WEEKDAYS
import com.example.ui.components.PauseDialog
import com.example.ui.format.formatShortDate
import com.example.ui.icons.rounded.EventBusy
import com.example.ui.icons.rounded.ConfirmationNumber
import com.example.data.settings.AppSettings
import com.example.ui.icons.rounded.Feedback
import com.example.domain.Closure
import com.example.ui.icons.rounded.CalendarMonth
import com.example.update.AvailableUpdate
import java.time.LocalDate

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    reminders: ReminderUiState,
    hasNotificationPermission: Boolean,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    versionName: String,
    today: LocalDate,
    onToggleReminders: (Boolean) -> Unit,
    onReminderTime: (Meal, java.time.LocalTime?) -> Unit,
    onRequestPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onClearAll: () -> Unit,
    update: AvailableUpdate?,
    checkingUpdate: Boolean,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onShareApp: () -> Unit,
    hasQr: Boolean,
    onShowQr: () -> Unit,
    autoOpenQr: Boolean,
    onAutoOpenQr: (Boolean) -> Unit,
    onReminderDays: (Set<DayOfWeek>) -> Unit,
    onPause: (LocalDate?, LocalDate?) -> Unit,
    lowBalanceAlert: Boolean,
    onLowBalanceAlert: (Boolean) -> Unit,
    onFeedback: () -> Unit,
    followCalendar: Boolean,
    officialClosures: List<Closure>,
    onFollowCalendar: (Boolean) -> Unit,
) {
    var editing by remember { mutableStateOf<Meal?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var editingPause by remember { mutableStateOf(false) }
    val pause = reminders.schedule.activePause(today)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        item { Header("Carteirinha") }
        item {
            Group {
                Row(
                    "QR code da carteirinha",
                    if (hasQr) "Salvo. Toque para mostrar, trocar ou remover." else "Ainda não adicionado. Toque para ler da câmera ou de uma foto.",
                    Icons.Rounded.QrCode2, onClick = onShowQr
                )
                Divider()
                Row(
                    title = "Abrir no QR code",
                    subtitle = "Ao abrir o app das ${formatTime(LUNCH_START)} às ${formatTime(LUNCH_END)} ou das " +
                        "${formatTime(DINNER_START)} às ${formatTime(DINNER_END)}, se a refeição ainda não foi registrada",
                    icon = Icons.Rounded.QrCodeScanner,
                    enabled = hasQr,
                    onClick = { onAutoOpenQr(!autoOpenQr) },
                    trailing = {
                        Switch(
                            checked = autoOpenQr && hasQr,
                            onCheckedChange = onAutoOpenQr,
                            enabled = hasQr,
                            modifier = Modifier.testTag("auto_open_qr")
                        )
                    }
                )
            }
        }

        item { Header("Lembretes") }
        item {
            Group {
                Row(
                    title = "Lembretes",
                    subtitle = when {
                        !reminders.enabled -> "Desativados"
                        !hasNotificationPermission -> "Sem permissão de notificação. Toque para permitir."
                        !reminders.lunchOn && !reminders.dinnerOn -> "Nenhuma refeição com lembrete"
                        reminders.schedule.days.isEmpty() -> "Nenhum dia escolhido"
                        reminders.next != null -> "Próximo: ${formatNextReminder(reminders.next, today)}"
                        else -> "Ativados"
                    },
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = if (reminders.enabled && !hasNotificationPermission) onRequestPermission else ({ onToggleReminders(!reminders.enabled) }),
                    trailing = {
                        Switch(
                            checked = reminders.enabled,
                            onCheckedChange = onToggleReminders,
                            modifier = Modifier.testTag("reminders_toggle")
                        )
                    }
                )
                Divider()
                DaysRow(reminders.schedule.days, enabled = reminders.enabled, onChange = onReminderDays)
                Divider()
                Meal.entries.forEach { meal ->
                    Row(
                        title = "Pergunta do ${meal.label.lowercase()}",
                        subtitle = if (reminders.isOn(meal)) formatTime(reminders.time(meal)) else "Sem lembrete",
                        icon = mealVisual(meal).icon,
                        enabled = reminders.enabled,
                        onClick = { editing = meal }
                    )
                    Divider()
                }
                val nextOfficial = officialClosures.firstOrNull { !it.end.isBefore(today) }
                Row(
                    title = "Calendário oficial do RU",
                    subtitle = when {
                        nextOfficial == null -> "Sem recessos ou feriados previstos no momento"
                        nextOfficial.start == nextOfficial.end -> "${nextOfficial.reason}: ${formatShortDate(nextOfficial.start)}"
                        else -> "${nextOfficial.reason}: ${formatShortDate(nextOfficial.start)} a ${formatShortDate(nextOfficial.end)}"
                    } + if (followCalendar) "" else " (ignorado)",
                    icon = Icons.Rounded.CalendarMonth,
                    enabled = reminders.enabled,
                    onClick = { onFollowCalendar(!followCalendar) },
                    trailing = {
                        Switch(
                            checked = followCalendar,
                            onCheckedChange = onFollowCalendar,
                            enabled = reminders.enabled,
                            modifier = Modifier.testTag("follow_calendar")
                        )
                    }
                )
                Divider()
                Row(
                    title = "Pausa sua (outros dias)",
                    subtitle = pause?.let { (a, b) ->
                        if (a == b) "Em ${formatShortDate(a)}. Toque para alterar." else "De ${formatShortDate(a)} a ${formatShortDate(b)}. Toque para alterar."
                    } ?: "Nenhuma. Toque para escolher as datas.",
                    icon = Icons.Rounded.EventBusy,
                    enabled = reminders.enabled,
                    onClick = { editingPause = true }
                )
                Divider()
                Row(
                    title = "Enviar notificação de teste",
                    subtitle = "Mostra agora a pergunta do almoço",
                    icon = Icons.Rounded.Notifications,
                    enabled = reminders.enabled && hasNotificationPermission,
                    onClick = onTestNotification
                )
            }
        }
        item {
            Text(
                "A pergunta só aparece nos dias escolhidos, fora das pausas e do calendário oficial, e não aparece quando a refeição já foi registrada no dia." +
                    if (!reminders.exactAlarms) " O Android pode atrasá-la alguns minutos para economizar bateria." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        item {
            Group {
                Row(
                    title = "Avisar saldo baixo",
                    subtitle = "Notifica quando restarem ${AppSettings.LOW_BALANCE} tickets ou menos",
                    icon = Icons.Rounded.ConfirmationNumber,
                    onClick = { onLowBalanceAlert(!lowBalanceAlert) },
                    trailing = {
                        Switch(checked = lowBalanceAlert, onCheckedChange = onLowBalanceAlert, modifier = Modifier.testTag("low_balance_toggle"))
                    }
                )
            }
        }

        item { Header("Aparência") }
        item {
            Group {
                Column(Modifier.padding(16.dp)) {
                    Text("Tema", style = MaterialTheme.typography.bodyLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        val modes = ThemeMode.entries
                        modes.forEachIndexed { i, m ->
                            SegmentedButton(
                                selected = themeMode == m,
                                onClick = { onThemeMode(m) },
                                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                                icon = {
                                    SegmentedButtonDefaults.Icon(themeMode == m) {
                                        Icon(
                                            when (m) {
                                                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                            }, null, Modifier.padding(0.dp)
                                        )
                                    }
                                }
                            ) { Text(m.label) }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Divider()
                    Row(
                        title = "Cores do sistema",
                        subtitle = "Usa as cores do seu papel de parede (Material You) em vez do azul padrão do app",
                        icon = Icons.Rounded.Palette,
                        onClick = { onDynamicColor(!dynamicColor) },
                        trailing = { Switch(checked = dynamicColor, onCheckedChange = onDynamicColor) }
                    )
                }
            }
        }

        item { Header("Dados") }
        item {
            Group {
                Row("Fazer backup", "Salva todos os registros num arquivo .json", Icons.Rounded.FileUpload, onClick = onExportBackup)
                Divider()
                Row("Restaurar backup", "Substitui os registros atuais pelos do arquivo", Icons.Rounded.FileDownload, onClick = onImportBackup)
                Divider()
                Row("Exportar planilha", "Arquivo .csv para Excel, LibreOffice ou Planilhas", Icons.Rounded.TableView, onClick = onExportCsv)
                Divider()
                Row(
                    "Apagar todos os registros", "Não pode ser desfeito. Faça um backup antes.",
                    Icons.Rounded.DeleteForever, onClick = { confirmClear = true },
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        item { Header("Sobre") }
        item {
            Group {
                Row(
                    "Saldo RU $versionName",
                    "Desenvolvido por Renan Carneiro. Projeto independente, sem vínculo oficial com a universidade.",
                    Icons.Rounded.Info, onClick = null
                )
                Divider()
                Row(
                    title = if (update != null) "Baixar a versão ${update.version}" else "Verificar atualizações",
                    subtitle = when {
                        checkingUpdate -> "Verificando…"
                        update != null -> "Depois de baixar, abra o arquivo para instalar"
                        else -> "Procura uma versão nova do app"
                    },
                    icon = if (update != null) Icons.Rounded.FileDownload else Icons.Rounded.Refresh,
                    enabled = !checkingUpdate,
                    onClick = if (update != null) onDownloadUpdate else onCheckUpdates,
                )
                Divider()
                Row("Compartilhar o app", "Envia o link de download para colegas", Icons.Rounded.Share, onClick = onShareApp)
                Divider()
                Row("Enviar sugestão ou erro", "Abre a página de sugestões do projeto no GitHub", Icons.Rounded.Feedback, onClick = onFeedback)
            }
        }
    }

    editing?.let { meal ->
        TimePickerDialog(
            title = "Horário da pergunta do ${meal.label.lowercase()}",
            initial = reminders.time(meal),
            onDismiss = { editing = null },
            onConfirm = { onReminderTime(meal, it); editing = null },
            onNone = { onReminderTime(meal, null); editing = null }
        )
    }
    if (editingPause) {
        PauseDialog(
            today = today,
            current = pause,
            onDismiss = { editingPause = false },
            onConfirm = { a, b -> editingPause = false; onPause(a, b) },
            onRemove = { editingPause = false; onPause(null, null) },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Apagar todos os registros?",
            text = "O histórico inteiro e o saldo serão apagados deste aparelho. Isso não pode ser desfeito.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { confirmClear = false; onClearAll() },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge
    ) { content() }
}

@Composable
private fun Divider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

@Composable
private fun Row(
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    enabled: Boolean = true,
    onClick: (() -> Unit)?,
    color: Color = Color.Unspecified,
    trailing: (@Composable () -> Unit)? = null,
) {
    val alpha = if (enabled) 1f else 0.38f
    val titleColor = (if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurface).copy(alpha = alpha)
    ListItem(
        modifier = if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = icon?.let {
            { Icon(it, null, tint = (if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = alpha)) }
        },
        headlineContent = { Text(title, color = titleColor) },
        supportingContent = subtitle?.let {
            { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)) }
        },
        trailingContent = trailing
    )
}

/** Dias da semana em que a pessoa vai ao RU (o RU não abre aos fins de semana). */
@Composable
fun DaysRow(days: Set<DayOfWeek>, enabled: Boolean, onChange: (Set<DayOfWeek>) -> Unit) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
        Text(
            "Dias em que você vai ao RU",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WEEKDAYS.sortedBy { it.value }.forEach { d ->
                val on = d in days
                FilterChip(
                    selected = on,
                    enabled = enabled,
                    onClick = { onChange(if (on) days - d else days + d) },
                    label = {
                        Text(
                            d.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")).removeSuffix(".").replaceFirstChar { it.uppercase() },
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("day_${d.value}")
                )
            }
        }
    }
}
