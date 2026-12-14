package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.TicketDatabase
import com.example.data.model.Meal
import com.example.data.repository.TicketRepository
import com.example.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val meal = runCatching { Meal.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_MEAL) ?: "") }
            .getOrDefault(Meal.LUNCH)
        val isTest = intent.getBooleanExtra(EXTRA_TEST, false)

        if (!isTest) AlarmScheduler.scheduleNext(context, meal) // mantém o ciclo diário

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (isTest) {
                    Notifications.showMealPrompt(context, meal)
                    return@launch
                }
                val today = LocalDate.now()
                if (!AppSettings.getInstance(context).schedule.value.isRuDay(today)) {
                    Log.d(TAG, "Dia sem RU (fim de semana, dia não escolhido ou pausa): lembrete ignorado")
                    return@launch
                }
                val repo = TicketRepository(TicketDatabase.getInstance(context))
                if (repo.findMealOn(meal, today) != null) {
                    Log.d(TAG, "${meal.label} já registrado hoje: lembrete não enviado")
                    return@launch
                }
                Notifications.showMealPrompt(context, meal)
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao processar lembrete", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        /** Notificação de teste: ignora fim de semana e registro já existente. */
        const val EXTRA_TEST = "IS_TEST"

        fun sendTest(context: Context, meal: Meal) {
            context.sendBroadcast(
                Intent(context, AlarmReceiver::class.java)
                    .putExtra(AlarmScheduler.EXTRA_MEAL, meal.name)
                    .putExtra(EXTRA_TEST, true)
            )
        }
    }
}
