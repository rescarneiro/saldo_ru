package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.Meal
import com.example.data.settings.AppSettings
import com.example.domain.nextDailyOccurrence
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Agenda um alarme diário para cada refeição. O filtro de dias úteis é feito no AlarmReceiver.
 *
 * Usa alarme exato quando o sistema permite (Android 12 e anteriores, ou com a permissão
 * USE_EXACT_ALARM no Android 13+). Caso contrário, usa alarme inexato, que o Android pode
 * atrasar alguns minutos em modo de economia de bateria.
 */
object AlarmScheduler {
    private const val TAG = "AlarmScheduler"
    const val ACTION_MEAL_ALARM = "com.example.action.MEAL_ALARM"
    const val EXTRA_MEAL = "MEAL_TYPE"

    fun requestCode(meal: Meal) = if (meal == Meal.LUNCH) 1001 else 1002

    /** Agenda ou cancela conforme as preferências. */
    fun sync(context: Context) {
        val settings = AppSettings.getInstance(context)
        if (settings.remindersEnabled.value) {
            Meal.entries.forEach { meal ->
                val time = settings.reminderTime(meal)
                if (time != null) schedule(context, meal, time) else cancel(context, meal)
            }
        } else {
            cancelAll(context)
        }
    }

    fun scheduleNext(context: Context, meal: Meal) {
        val settings = AppSettings.getInstance(context)
        if (!settings.remindersEnabled.value) return
        settings.reminderTime(meal)?.let { schedule(context, meal, it) }
    }

    private fun cancel(context: Context, meal: Meal) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context, meal))
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        Meal.entries.forEach { am.cancel(pendingIntent(context, it)) }
        Log.d(TAG, "Lembretes cancelados")
    }

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun schedule(context: Context, meal: Meal, time: LocalTime) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val zone = ZoneId.systemDefault()
        val at = nextDailyOccurrence(LocalDateTime.now(zone), time).atZone(zone).toInstant().toEpochMilli()
        val pi = pendingIntent(context, meal)
        try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Alarme exato negado; usando inexato", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        Log.d(TAG, "Lembrete de ${meal.label} agendado para $at")
    }

    private fun pendingIntent(context: Context, meal: Meal): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_MEAL_ALARM)
            .putExtra(EXTRA_MEAL, meal.name)
        return PendingIntent.getBroadcast(
            context, requestCode(meal), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
