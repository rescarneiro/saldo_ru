package com.example.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarInfo
import com.example.domain.DINNER_END
import com.example.domain.DINNER_START
import com.example.domain.LUNCH_END
import com.example.domain.LUNCH_START
import com.example.ui.format.formatShortDate
import com.example.ui.format.formatTime
import com.example.ui.icons.rounded.CalendarMonth
import com.example.ui.icons.rounded.ConfirmationNumber
import com.example.ui.icons.rounded.EventBusy
import com.example.ui.icons.rounded.NotificationsActive
import com.example.ui.icons.rounded.QrCode2
import com.example.ui.icons.rounded.Tune

/** "Como funciona": explicações sobre o app e de onde vêm as informações. */
@Composable
fun HelpScreen(
    contentPadding: PaddingValues,
    calendarInfo: CalendarInfo?,
    onOpenCalendarFile: () -> Unit,
    onFeedback: () -> Unit,
) {
    val calendarSource = buildString {
        append(calendarInfo?.source?.takeIf { it.isNotBlank() } ?: "Calendário mantido pelo autor do app.")
        calendarInfo?.updated?.let { append(" Revisado em ${formatShortDate(it)}.") }
    }
    val sections = listOf(
        Section(
            Icons.Rounded.ConfirmationNumber, "O saldo",
            "O app não acessa o sistema do RU: o saldo é a conta do que você registra aqui. " +
                "Cada almoço ou jantar desconta 1 ticket e cada recarga soma. Se o número não bater com o real, " +
                "use \"Corrigir\" na tela inicial; a correção vale como ponto de partida e não conta como refeição nem recarga. " +
                "Todo registro pode ser desfeito na mensagem que aparece logo depois, ou excluído tocando nele no Histórico."
        ),
        Section(
            Icons.Rounded.Tune, "Registrar refeições",
            "Há quatro jeitos: os botões Almoço e Jantar da tela inicial; a tela do QR code; o \"Sim\" da notificação; " +
                "e \"Esqueci\", para lançar uma refeição de outro dia. O app avisa antes de registrar a mesma refeição duas vezes no dia."
        ),
        Section(
            Icons.Rounded.QrCode2, "QR code da carteirinha",
            "Toque no cartão de saldo (ou pressione e segure o ícone do app). Na primeira vez, leia o QR code da carteirinha com a câmera " +
                "ou escolha uma foto ou print. O app guarda só o conteúdo do código e o redesenha nítido, com o brilho no máximo. " +
                "Na mesma tela, \"Almoço\" ou \"Jantar\" registram a refeição e fecham. Se você quiser, o app abre direto no QR code " +
                "no horário do almoço (${formatTime(LUNCH_START)} às ${formatTime(LUNCH_END)}) ou do jantar " +
                "(${formatTime(DINNER_START)} às ${formatTime(DINNER_END)}), se a refeição ainda não foi registrada."
        ),
        Section(
            Icons.Rounded.NotificationsActive, "Lembretes",
            "No horário escolhido, o app pergunta se você usou o ticket; \"Sim\" desconta do saldo. A pergunta só aparece nos " +
                "dias da semana que você marcou, fora de feriados e recessos, e não aparece se a refeição já foi registrada. " +
                "Cada refeição pode ficar sem lembrete. Quando restarem 2 tickets ou menos, o app avisa."
        ),
        Section(
            Icons.Rounded.CalendarMonth, "Calendário de feriados e recessos",
            "$calendarSource O app baixa a versão mais nova ao abrir, no máximo a cada 12 horas. " +
                "Datas fora do calendário acadêmico (férias e recessos do RU) são incluídas à mão quando confirmadas. " +
                "No Histórico, os dias úteis sem RU aparecem riscados em vermelho."
        ),
        Section(
            Icons.Rounded.EventBusy, "Pausas suas",
            "Vai faltar por outro motivo (viagem, greve)? Em Ajustes → Lembretes, \"Pausa sua\" suspende os lembretes num período."
        ),
        Section(
            Icons.Rounded.Lock, "Privacidade",
            "Os registros e o QR code ficam no celular (e no backup automático do Android na sua conta Google, se estiver ativado). " +
                "O app não tem conta e não envia seus dados. Ele só acessa a internet para verificar se há versão nova e para baixar o calendário. " +
                "Em Ajustes → Dados você pode salvar um backup ou exportar uma planilha."
        ),
        Section(
            Icons.Rounded.Info, "Sobre",
            "Projeto independente, feito por um estudante, sem vínculo oficial com a universidade nem com a administração do RU."
        ),
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("help_screen"),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        sections.forEach { s ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(s.icon, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(s.title, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.padding(top = 8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (s.title.startsWith("Calendário")) {
                            TextButton(onClick = onOpenCalendarFile, contentPadding = PaddingValues(0.dp)) {
                                Text("Ver o arquivo do calendário")
                            }
                        }
                    }
                }
            }
        }
        item {
            TextButton(onClick = onFeedback, modifier = Modifier.fillMaxWidth()) {
                Text("Ficou alguma dúvida? Envie uma sugestão")
            }
        }
    }
}

private data class Section(val icon: ImageVector, val title: String, val text: String)
