package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.BackupCodec
import com.example.data.model.LogType
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import com.example.data.repository.TicketRepository
import com.example.data.settings.AppSettings
import com.example.data.settings.ThemeMode
import com.example.domain.DayActivity
import com.example.domain.RuSchedule
import com.example.domain.MonthlyStats
import com.example.domain.activityByDay
import com.example.domain.localDate
import com.example.domain.mealsPerWeekday
import com.example.domain.monthlyStats
import com.example.domain.nextReminder
import com.example.domain.weekdaysCovered
import com.example.notification.AlarmReceiver
import com.example.notification.AlarmScheduler
import com.example.ui.format.formatTime
import com.example.update.AvailableUpdate
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class TicketUiState(
    val loaded: Boolean = false,
    val logs: List<TicketLog> = emptyList(),
    val balance: Int = 0,
    val today: LocalDate = LocalDate.now(),
    val todayLunch: TicketLog? = null,
    val todayDinner: TicketLog? = null,
    /** Refeições por dia útil nas últimas 4 semanas (null = poucos dados). */
    val mealsPerWeekday: Double? = null,
    val weekdaysCovered: Int? = null,
    val activity: Map<LocalDate, DayActivity> = emptyMap(),
    val stats: List<MonthlyStats> = emptyList(),
) {
    val isLow get() = balance in 0..2
    val isNegative get() = balance < 0

    /** Situação do saldo, que define a cor do cartão e do widget. */
    val level: BalanceLevel get() = balanceLevel(balance, loaded && logs.isNotEmpty())
}

data class ReminderUiState(
    val enabled: Boolean,
    val lunchTime: LocalTime,
    val dinnerTime: LocalTime,
    val next: LocalDateTime?,
    val exactAlarms: Boolean,
    val lunchOn: Boolean = true,
    val dinnerOn: Boolean = true,
    val schedule: RuSchedule = RuSchedule(),
) {
    fun isOn(meal: Meal) = if (meal == Meal.LUNCH) lunchOn else dinnerOn
    fun time(meal: Meal) = if (meal == Meal.LUNCH) lunchTime else dinnerTime
}

/** Confirmações exigidas antes de registrar uma refeição. */
sealed interface MealPrompt {
    val meal: Meal
    data class AlreadyRegistered(override val meal: Meal, val existing: TicketLog, val date: LocalDate) : MealPrompt
    data class WouldGoNegative(override val meal: Meal, val balance: Int) : MealPrompt
}

data class PendingImport(val logs: List<TicketLog>, val fileBalance: Int)

sealed interface UiEvent {
    data class Message(val text: String, val undoLogId: Int? = null, val restoreLog: TicketLog? = null) : UiEvent
}

class TicketViewModel(
    application: Application,
    private val repository: TicketRepository,
    private val settings: AppSettings,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : AndroidViewModel(application) {

    private val today = MutableStateFlow(LocalDate.now(zone))

    val state: StateFlow<TicketUiState> = combine(repository.logs, today) { logs, day ->
        buildState(logs, day, zone)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TicketUiState())

    private val now = MutableStateFlow(LocalDateTime.now(zone))

    val reminders: StateFlow<ReminderUiState> = combine(
        settings.remindersEnabled, settings.lunchTime, settings.dinnerTime,
        settings.lunchReminderOn, settings.dinnerReminderOn, now, settings.schedule
    ) { values ->
        val enabled = values[0] as Boolean
        val lunch = values[1] as LocalTime
        val dinner = values[2] as LocalTime
        val lunchOn = values[3] as Boolean
        val dinnerOn = values[4] as Boolean
        val current = values[5] as LocalDateTime
        val schedule = values[6] as RuSchedule
        val active = listOfNotNull(lunch.takeIf { lunchOn }, dinner.takeIf { dinnerOn })
        ReminderUiState(
            enabled = enabled,
            lunchTime = lunch,
            dinnerTime = dinner,
            next = if (enabled) nextReminder(current, active, schedule) else null,
            exactAlarms = AlarmScheduler.canScheduleExact(getApplication()),
            lunchOn = lunchOn,
            dinnerOn = dinnerOn,
            schedule = schedule,
        )
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000),
        ReminderUiState(false, AppSettings.DEFAULT_LUNCH, AppSettings.DEFAULT_DINNER, null, false)
    )

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val dynamicColor: StateFlow<Boolean> = settings.dynamicColor

    init {
        // Widget e aviso de saldo baixo acompanham qualquer mudança feita no app.
        viewModelScope.launch {
            var previous: Int? = null
            repository.logs.collect { logs ->
                val balance = logs.firstOrNull()?.balanceAfter ?: 0
                if (balance != previous) com.example.BalanceSync.onChanged(getApplication(), previous, balance)
                previous = balance
            }
        }
    }

    private val _mealPrompt = MutableStateFlow<MealPrompt?>(null)
    val mealPrompt: StateFlow<MealPrompt?> = _mealPrompt.asStateFlow()

    private val _pendingImport = MutableStateFlow<PendingImport?>(null)
    val pendingImport: StateFlow<PendingImport?> = _pendingImport.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // ---------- QR code da carteirinha ----------

    val qrContent: StateFlow<String?> = settings.qrContent

    fun saveQr(content: String) {
        val replaced = settings.qrContent.value != null
        settings.setQrContent(content)
        viewModelScope.launch { _events.send(UiEvent.Message(if (replaced) "QR code substituído" else "QR code salvo")) }
    }

    fun removeQr() {
        settings.setQrContent(null)
        viewModelScope.launch { _events.send(UiEvent.Message("QR code removido deste celular")) }
    }

    fun qrMessage(text: String) {
        viewModelScope.launch { _events.send(UiEvent.Message(text)) }
    }

    // ---------- Atualizações ----------

    private val _update = MutableStateFlow<AvailableUpdate?>(null)
    /** Versão nova disponível no GitHub (para o aviso na tela inicial e em Ajustes). */
    val update: StateFlow<AvailableUpdate?> = _update.asStateFlow()

    private val _checkingUpdate = MutableStateFlow(false)
    val checkingUpdate: StateFlow<Boolean> = _checkingUpdate.asStateFlow()

    private val _updateDismissed = MutableStateFlow(false)
    /** true se o usuário dispensou o aviso desta versão (continua visível em Ajustes). */
    val updateDismissed: StateFlow<Boolean> = _updateDismissed.asStateFlow()

    /**
     * Verifica se há versão nova. A automática roda no máximo a cada 12 horas;
     * a manual (Ajustes) sempre consulta e informa o resultado.
     */
    fun checkForUpdates(manual: Boolean) {
        if (_checkingUpdate.value) return
        val nowMs = System.currentTimeMillis()
        // O calendário oficial é consultado junto (com o próprio intervalo mínimo).
        viewModelScope.launch {
            if (com.example.update.CalendarSync.sync(getApplication(), force = manual)) {
                AlarmScheduler.sync(getApplication())
                refreshClock()
            }
        }
        if (!manual && nowMs - settings.lastUpdateCheck < UPDATE_INTERVAL_MS) return
        _checkingUpdate.value = true
        viewModelScope.launch {
            val result = UpdateChecker.check(BuildConfig.UPDATE_REPO, BuildConfig.VERSION_NAME)
            _checkingUpdate.value = false
            if (result !is UpdateCheckResult.Failed) settings.lastUpdateCheck = nowMs
            when (result) {
                is UpdateCheckResult.Available -> {
                    _update.value = result.update
                    _updateDismissed.value = !manual && settings.dismissedUpdateVersion == result.update.version
                    if (manual) _events.send(UiEvent.Message("Versão ${result.update.version} disponível"))
                }
                UpdateCheckResult.UpToDate -> {
                    _update.value = null
                    if (manual) _events.send(UiEvent.Message("Você já está na versão mais recente"))
                }
                UpdateCheckResult.Failed ->
                    if (manual) _events.send(UiEvent.Message("Não foi possível verificar. Confira a internet."))
            }
        }
    }

    @androidx.annotation.VisibleForTesting
    fun setAvailableUpdateForTest(u: AvailableUpdate?) { _update.value = u; _updateDismissed.value = false }

    fun dismissUpdate() {
        _update.value?.let { settings.dismissedUpdateVersion = it.version }
        _updateDismissed.value = true
    }

    /** Chamado ao voltar para o app: atualiza "hoje" (pode ter virado o dia) e o próximo lembrete. */
    fun refreshClock() {
        today.value = LocalDate.now(zone)
        now.value = LocalDateTime.now(zone)
    }

    // ---------- Refeições ----------

    /** Registro rápido de hoje, com verificação de duplicidade e de saldo. */
    fun requestMeal(meal: Meal) = viewModelScope.launch {
        val day = LocalDate.now(zone)
        val existing = repository.findMealOn(meal, day)
        val balance = repository.currentBalance()
        _mealPrompt.value = when {
            existing != null -> MealPrompt.AlreadyRegistered(meal, existing, day)
            balance <= 0 -> MealPrompt.WouldGoNegative(meal, balance)
            else -> { registerNow(meal); null }
        }
    }

    fun confirmPrompt() {
        val p = _mealPrompt.value ?: return
        _mealPrompt.value = null
        viewModelScope.launch {
            if (p is MealPrompt.AlreadyRegistered && p.date != LocalDate.now(zone)) {
                registerPast(p.meal, p.date)
            } else {
                registerNow(p.meal)
            }
        }
    }

    fun dismissPrompt() { _mealPrompt.value = null }

    private suspend fun registerNow(meal: Meal) {
        val log = repository.addMeal(meal)
        _events.send(UiEvent.Message("${meal.label} registrado · saldo ${repository.currentBalance()}", undoLogId = log.id))
    }

    /** Refeição esquecida em outro dia. Avisa se já houver uma refeição do mesmo tipo naquela data. */
    fun requestPastMeal(meal: Meal, date: LocalDate) = viewModelScope.launch {
        val existing = repository.findMealOn(meal, date)
        if (existing != null) {
            _mealPrompt.value = MealPrompt.AlreadyRegistered(meal, existing, date)
        } else {
            registerPast(meal, date)
        }
    }

    private suspend fun registerPast(meal: Meal, date: LocalDate) {
        val time = if (meal == Meal.LUNCH) LocalTime.of(12, 0) else LocalTime.of(18, 30)
        val ts = if (date == LocalDate.now(zone)) System.currentTimeMillis()
        else date.atTime(time).atZone(zone).toInstant().toEpochMilli()
        val log = repository.addMeal(meal, timestamp = ts, notes = "Registrado depois")
        val latest = repository.currentBalance()
        _events.send(UiEvent.Message("${meal.label} de ${com.example.ui.format.formatShortDate(date)} registrado · saldo $latest", undoLogId = log.id))
    }

    // ---------- Saldo ----------

    fun recharge(amount: Int) = viewModelScope.launch {
        val log = repository.recharge(amount)
        _events.send(UiEvent.Message("+$amount tickets · saldo ${repository.currentBalance()}", undoLogId = log.id))
    }

    /** Saldo informado nas boas-vindas (sem mensagem na tela). */
    fun setInitialBalance(target: Int) = viewModelScope.launch {
        if (target != repository.currentBalance()) repository.setBalance(target, "Saldo inicial")
    }

    val onboardingDone: Boolean get() = settings.onboardingDone
    fun finishOnboarding() { settings.onboardingDone = true }

    fun setBalance(target: Int, reason: String) = viewModelScope.launch {
        val log = repository.setBalance(target, reason.trim())
        _events.send(UiEvent.Message("Saldo corrigido para $target", undoLogId = log.id))
    }

    /** Desfaz um lançamento recém-criado (snackbar). */
    fun undo(logId: Int) = viewModelScope.launch {
        repository.delete(logId)
        _events.send(UiEvent.Message("Registro desfeito"))
    }

    fun deleteLog(log: TicketLog) = viewModelScope.launch {
        val removed = repository.delete(log.id) ?: return@launch
        _events.send(UiEvent.Message("Registro excluído", restoreLog = removed))
    }

    fun restoreLog(log: TicketLog) = viewModelScope.launch {
        repository.restore(log)
        _events.send(UiEvent.Message("Registro restaurado"))
    }

    // ---------- Ajustes ----------

    fun setRemindersEnabled(enabled: Boolean) {
        settings.setRemindersEnabled(enabled)
        AlarmScheduler.sync(getApplication())
        refreshClock()
    }

    /** Horário do lembrete de uma refeição; null = sem lembrete. */
    fun setReminderTime(meal: Meal, time: LocalTime?) {
        settings.setMealReminder(meal, time)
        AlarmScheduler.sync(getApplication())
        refreshClock()
        val text = if (time != null) "Lembrete do ${meal.label.lowercase()} às ${formatTime(time)}"
        else "${meal.label} sem lembrete"
        viewModelScope.launch { _events.send(UiEvent.Message(text)) }
    }

    fun setReminderDays(days: Set<java.time.DayOfWeek>) {
        settings.setReminderDays(days)
        refreshClock()
    }

    fun setPause(start: LocalDate?, end: LocalDate?) {
        settings.setPause(start, end)
        refreshClock()
        val text = if (start != null && end != null)
            "Pausa de ${com.example.ui.format.formatShortDate(start)} a ${com.example.ui.format.formatShortDate(end)}"
        else "Pausa removida"
        viewModelScope.launch { _events.send(UiEvent.Message(text)) }
    }

    /** Aviso da tela inicial sobre recesso, feriado ou pausa. */
    val ruNotice: StateFlow<com.example.domain.RuNotice?> = combine(settings.schedule, today) { s, day ->
        com.example.domain.ruNotice(s, day)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val calendarInfo: StateFlow<com.example.domain.CalendarInfo?> = settings.calendarInfo
    val followCalendar: StateFlow<Boolean> = settings.followCalendar
    val officialClosures: StateFlow<List<com.example.domain.Closure>> = settings.officialClosures
    fun setFollowCalendar(v: Boolean) {
        settings.setFollowCalendar(v)
        refreshClock()
    }

    val lowBalanceAlert: StateFlow<Boolean> = settings.lowBalanceAlert
    fun setLowBalanceAlert(v: Boolean) {
        settings.setLowBalanceAlert(v)
        if (!v) com.example.notification.Notifications.cancelLowBalance(getApplication())
    }

    val autoOpenQr: StateFlow<Boolean> = settings.autoOpenQr
    fun setAutoOpenQr(v: Boolean) = settings.setAutoOpenQr(v)

    fun permissionAsked(): Boolean = settings.notificationPermissionAsked
    fun markPermissionAsked() { settings.notificationPermissionAsked = true }

    fun sendTestNotification(meal: Meal) = AlarmReceiver.sendTest(getApplication(), meal)

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)
    fun setDynamicColor(enabled: Boolean) = settings.setDynamicColor(enabled)

    // ---------- Dados ----------

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        val result = runCatching {
            val json = BackupCodec.toJson(repository.getAllChronological())
            writeText(uri, json)
        }
        _events.send(UiEvent.Message(if (result.isSuccess) "Backup salvo" else "Não foi possível salvar o backup"))
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        val result = runCatching { writeText(uri, BackupCodec.toCsv(repository.getAllChronological(), zone)) }
        _events.send(UiEvent.Message(if (result.isSuccess) "Planilha exportada" else "Não foi possível exportar a planilha"))
    }

    fun prepareImport(uri: Uri) = viewModelScope.launch {
        val result = runCatching {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            } ?: error("Arquivo vazio")
            BackupCodec.fromJson(text)
        }
        result.onSuccess { logs ->
            val ordered = logs.sortedWith(compareBy({ it.timestamp }, { it.id }))
            val changed = TicketRepository.recomputeChain(ordered).associateBy { it.id }
            val last = ordered.lastOrNull()?.let { changed[it.id] ?: it }?.balanceAfter ?: 0
            _pendingImport.value = PendingImport(logs, last)
        }.onFailure { e ->
            _events.send(UiEvent.Message(e.message ?: "Arquivo inválido"))
        }
    }

    fun confirmImport() {
        val p = _pendingImport.value ?: return
        _pendingImport.value = null
        viewModelScope.launch {
            repository.replaceAll(p.logs)
            _events.send(UiEvent.Message("Backup restaurado: ${p.logs.size} registros"))
        }
    }

    fun cancelImport() { _pendingImport.value = null }

    fun clearAll() = viewModelScope.launch {
        repository.clearAll()
        _events.send(UiEvent.Message("Todos os registros foram apagados"))
    }

    private suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use {
            it.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("Sem acesso ao arquivo")
    }

    class Factory(
        private val application: Application,
        private val repository: TicketRepository,
        private val settings: AppSettings,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TicketViewModel::class.java)) { "ViewModel desconhecido" }
            return TicketViewModel(application, repository, settings) as T
        }
    }

    companion object {
        private const val UPDATE_INTERVAL_MS = 12 * 60 * 60 * 1000L

        /** Monta o estado da interface a partir dos registros (função pura, usada também nos testes). */
        fun buildState(logs: List<TicketLog>, day: LocalDate, zone: ZoneId): TicketUiState {
            val todays = logs.filter { it.localDate(zone) == day }
            val balance = logs.firstOrNull()?.balanceAfter ?: 0
            val rate = mealsPerWeekday(logs, day, zone)
            return TicketUiState(
                loaded = true,
                logs = logs,
                balance = balance,
                today = day,
                todayLunch = todays.firstOrNull { it.type == LogType.LUNCH },
                todayDinner = todays.firstOrNull { it.type == LogType.DINNER },
                mealsPerWeekday = rate,
                weekdaysCovered = weekdaysCovered(balance, rate),
                activity = activityByDay(logs, zone),
                stats = monthlyStats(logs, day, zone),
            )
        }
    }
}

enum class BalanceLevel { OK, LOW, EMPTY, NEGATIVE }

/** Saldo baixo = 1 ou 2 tickets; sem registros, o cartão fica neutro (azul). */
fun balanceLevel(balance: Int, hasData: Boolean = true): BalanceLevel = when {
    !hasData -> BalanceLevel.OK
    balance < 0 -> BalanceLevel.NEGATIVE
    balance == 0 -> BalanceLevel.EMPTY
    balance <= com.example.data.settings.AppSettings.LOW_BALANCE -> BalanceLevel.LOW
    else -> BalanceLevel.OK
}
