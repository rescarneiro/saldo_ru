package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.data.model.Meal
import java.time.LocalTime

enum class ThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Escuro") }

/** Preferências simples do app. */
class AppSettings private constructor(private val prefs: SharedPreferences) {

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
                INSTANCE ?: AppSettings(
                    context.applicationContext.getSharedPreferences("ru_prefs", Context.MODE_PRIVATE)
                ).also { INSTANCE = it }
            }
    }
}
