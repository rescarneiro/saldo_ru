package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.data.model.Meal
import com.example.domain.CalendarInfo
import com.example.domain.Closure
import com.example.domain.RuCalendar
import com.example.domain.RuSchedule
import com.example.domain.WEEKDAYS
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

enum class ThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Escuro") }

/** Preferências simples do app. */
class AppSettings private constructor(
    private val prefs: SharedPreferences,
    /** Calendário oficial embutido no APK (cópia de calendario/calendario-ru.json). */
    private val bundledCalendar: () -> String?,
) {

    private val _remindersEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMINDERS, true))
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _lunchTime = MutableStateFlow(readTime(KEY_LUNCH_TIME, DEFAULT_LUNCH))
    val lunchTime: StateFlow<LocalTime> = _lunchTime.asStateFlow()

    private val _dinnerTime = MutableStateFlow(readTime(KEY_DINNER_TIME, DEFAULT_DINNER))
    val dinnerTime: StateFlow<LocalTime> = _dinnerTime.asStateFlow()

    private val _lunchReminderOn = MutableStateFlow(prefs.getBoolean(KEY_LUNCH_ON, true))
    /** false = almoço "sem lembrete" (o horário escolhido fica guardado para quando religar). */
    val lunchReminderOn: StateFlow<Boolean> = _lunchReminderOn.asStateFlow()

    private val _dinnerReminderOn = MutableStateFlow(prefs.getBoolean(KEY_DINNER_ON, true))
    val dinnerReminderOn: StateFlow<Boolean> = _dinnerReminderOn.asStateFlow()

    private val _autoOpenQr = MutableStateFlow(prefs.getBoolean(KEY_AUTO_OPEN_QR, true))
    /** Abrir direto no QR code no horário de uma refeição ainda não registrada. */
    val autoOpenQr: StateFlow<Boolean> = _autoOpenQr.asStateFlow()

    // ---------- Calendário oficial do RU ----------

    private val _followCalendar = MutableStateFlow(prefs.getBoolean(KEY_FOLLOW_CALENDAR, true))
    /** Seguir as pausas do calendário oficial (recessos, feriados). */
    val followCalendar: StateFlow<Boolean> = _followCalendar.asStateFlow()

    private val _officialClosures = MutableStateFlow(readOfficialClosures())
    /** Pausas do calendário oficial, mesmo que a pessoa não as siga. */
    val officialClosures: StateFlow<List<Closure>> = _officialClosures.asStateFlow()

    var lastCalendarFetch: Long
        get() = prefs.getLong(KEY_LAST_CALENDAR_FETCH, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CALENDAR_FETCH, value).apply()

    /** Versão mais recente (campo "atualizado") entre a baixada e a embutida no APK. */
    private fun bestCalendarJson(): String? =
        listOfNotNull(prefs.getString(KEY_CALENDAR, null), runCatching { bundledCalendar() }.getOrNull())
            .maxByOrNull { calendarUpdated(it) }

    private fun readOfficialClosures(): List<Closure> =
        bestCalendarJson()?.let { runCatching { RuCalendar.parse(it) }.getOrNull() } ?: emptyList()

    private fun readCalendarInfo(): CalendarInfo? =
        bestCalendarJson()?.let { runCatching { RuCalendar.info(it) }.getOrNull() }

    private val _calendarInfo = MutableStateFlow(readCalendarInfo())
    /** Fonte e data de revisão do calendário em uso. */
    val calendarInfo: StateFlow<CalendarInfo?> = _calendarInfo.asStateFlow()

    private fun calendarUpdated(json: String): String =
        runCatching { org.json.JSONObject(json).optString("atualizado") }.getOrDefault("")

    /** Guarda o calendário baixado, se for válido. Devolve true se as pausas mudaram. */
    fun setCalendarJson(json: String): Boolean {
        val closures = runCatching { RuCalendar.parse(json) }.getOrNull() ?: return false
        prefs.edit().putString(KEY_CALENDAR, json).apply()
        val best = readOfficialClosures()
        val changed = best != _officialClosures.value
        _officialClosures.value = best
        _calendarInfo.value = readCalendarInfo()
        refreshSchedule()
        return changed
    }

    fun setFollowCalendar(v: Boolean) {
        prefs.edit().putBoolean(KEY_FOLLOW_CALENDAR, v).apply(); _followCalendar.value = v
        refreshSchedule()
    }

    private fun refreshSchedule() {
        _schedule.value = _schedule.value.copy(closures = if (_followCalendar.value) _officialClosures.value else emptyList())
    }

    private val _schedule = MutableStateFlow(readSchedule().copy(
        closures = if (_followCalendar.value) _officialClosures.value else emptyList()
    ))
    /** Dias em que a pessoa vai ao RU e pausa (recesso, feriado). */
    val schedule: StateFlow<RuSchedule> = _schedule.asStateFlow()

    fun setReminderDays(days: Set<DayOfWeek>) {
        prefs.edit().putString(KEY_DAYS, days.map { it.value }.sorted().joinToString(",")).apply()
        _schedule.value = _schedule.value.copy(days = days)
    }

    /** Pausa com as duas datas incluídas; null em [start] remove a pausa. */
    fun setPause(start: LocalDate?, end: LocalDate?) {
        prefs.edit().apply {
            if (start == null || end == null) { remove(KEY_PAUSE_START); remove(KEY_PAUSE_END) }
            else { putString(KEY_PAUSE_START, start.toString()); putString(KEY_PAUSE_END, end.toString()) }
        }.apply()
        _schedule.value = _schedule.value.copy(pauseStart = start?.takeIf { end != null }, pauseEnd = end?.takeIf { start != null })
    }

    private fun readSchedule(): RuSchedule {
        val days = prefs.getString(KEY_DAYS, null)?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 1..7 }?.map { DayOfWeek.of(it) }?.toSet() ?: WEEKDAYS
        fun date(key: String) = prefs.getString(key, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return RuSchedule(days, date(KEY_PAUSE_START), date(KEY_PAUSE_END))
    }

    private val _lowBalanceAlert = MutableStateFlow(prefs.getBoolean(KEY_LOW_BALANCE, true))
    /** Notificação quando o saldo chega a [LOW_BALANCE] tickets ou menos. */
    val lowBalanceAlert: StateFlow<Boolean> = _lowBalanceAlert.asStateFlow()

    fun setLowBalanceAlert(v: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_BALANCE, v).apply(); _lowBalanceAlert.value = v
    }

    /** Boas-vindas já concluídas (ou dispensadas por quem já usava o app). */
    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "") }.getOrDefault(ThemeMode.SYSTEM)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC, false))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _qrContent = MutableStateFlow(prefs.getString(KEY_QR, null))
    /** Conteúdo do QR code da carteirinha (null se ainda não foi adicionado). Não entra no backup .json do app. */
    val qrContent: StateFlow<String?> = _qrContent.asStateFlow()

    fun setQrContent(v: String?) {
        prefs.edit().apply { if (v == null) remove(KEY_QR) else putString(KEY_QR, v) }.apply()
        _qrContent.value = v
    }

    var notificationPermissionAsked: Boolean
        get() = prefs.getBoolean(KEY_PERMISSION_ASKED, false)
        set(value) = prefs.edit().putBoolean(KEY_PERMISSION_ASKED, value).apply()

    /** Momento (epoch ms) da última verificação automática de atualização. */
    var lastUpdateCheck: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

    /** Versão cujo aviso o usuário dispensou ("Agora não"); o aviso volta só numa versão mais nova. */
    var dismissedUpdateVersion: String?
        get() = prefs.getString(KEY_DISMISSED_UPDATE, null)
        set(value) = prefs.edit().putString(KEY_DISMISSED_UPDATE, value).apply()

    fun setRemindersEnabled(v: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDERS, v).apply(); _remindersEnabled.value = v
    }

    fun setLunchTime(t: LocalTime) {
        prefs.edit().putInt(KEY_LUNCH_TIME, t.hour * 60 + t.minute).apply(); _lunchTime.value = t
    }

    fun setDinnerTime(t: LocalTime) {
        prefs.edit().putInt(KEY_DINNER_TIME, t.hour * 60 + t.minute).apply(); _dinnerTime.value = t
    }

    /** Horário do lembrete da refeição, ou null se ela está "sem lembrete". */
    fun reminderTime(meal: Meal): LocalTime? = when (meal) {
        Meal.LUNCH -> _lunchTime.value.takeIf { _lunchReminderOn.value }
        Meal.DINNER -> _dinnerTime.value.takeIf { _dinnerReminderOn.value }
    }

    /** Define o horário do lembrete de uma refeição; null = sem lembrete. */
    fun setMealReminder(meal: Meal, time: LocalTime?) {
        val on = time != null
        when (meal) {
            Meal.LUNCH -> {
                time?.let(::setLunchTime)
                prefs.edit().putBoolean(KEY_LUNCH_ON, on).apply(); _lunchReminderOn.value = on
            }
            Meal.DINNER -> {
                time?.let(::setDinnerTime)
                prefs.edit().putBoolean(KEY_DINNER_ON, on).apply(); _dinnerReminderOn.value = on
            }
        }
    }

    fun setAutoOpenQr(v: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_OPEN_QR, v).apply(); _autoOpenQr.value = v
    }

    fun setThemeMode(m: ThemeMode) {
        prefs.edit().putString(KEY_THEME, m.name).apply(); _themeMode.value = m
    }

    fun setDynamicColor(v: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC, v).apply(); _dynamicColor.value = v
    }

    private fun readTime(key: String, default: LocalTime): LocalTime {
        val minutes = prefs.getInt(key, -1)
        return if (minutes in 0 until 24 * 60) LocalTime.of(minutes / 60, minutes % 60) else default
    }

    companion object {
        private const val KEY_REMINDERS = "reminders_enabled"
        private const val KEY_LUNCH_TIME = "lunch_reminder_minutes"
        private const val KEY_DINNER_TIME = "dinner_reminder_minutes"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DYNAMIC = "dynamic_color"
        private const val KEY_PERMISSION_ASKED = "notification_permission_asked"
        private const val KEY_QR = "card_qr_content"
        private const val KEY_DAYS = "reminder_days"
        private const val KEY_CALENDAR = "official_calendar_json"
        private const val KEY_FOLLOW_CALENDAR = "follow_official_calendar"
        private const val KEY_LAST_CALENDAR_FETCH = "last_calendar_fetch"
        const val CALENDAR_ASSET = "calendario-ru.json"
        private const val KEY_PAUSE_START = "pause_start"
        private const val KEY_PAUSE_END = "pause_end"
        private const val KEY_LOW_BALANCE = "low_balance_alert"
        private const val KEY_ONBOARDING = "onboarding_done"
        const val LOW_BALANCE = 2
        private const val KEY_LUNCH_ON = "lunch_reminder_on"
        private const val KEY_DINNER_ON = "dinner_reminder_on"
        private const val KEY_AUTO_OPEN_QR = "auto_open_qr"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        private const val KEY_DISMISSED_UPDATE = "dismissed_update_version"
        val DEFAULT_LUNCH: LocalTime = LocalTime.of(14, 0)
        val DEFAULT_DINNER: LocalTime = LocalTime.of(20, 0)

        @Volatile private var INSTANCE: AppSettings? = null

        fun getInstance(context: Context): AppSettings =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val app = context.applicationContext
                    AppSettings(app.getSharedPreferences("ru_prefs", Context.MODE_PRIVATE)) {
                        app.assets.open(CALENDAR_ASSET).bufferedReader().use { it.readText() }
                    }
                }.also { INSTANCE = it }
            }
    }
}
