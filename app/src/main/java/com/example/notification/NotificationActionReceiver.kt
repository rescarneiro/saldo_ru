package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BalanceSync
import com.example.data.local.TicketDatabase
import com.example.data.model.Meal
import com.example.data.repository.TicketRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val meal = runCatching { Meal.valueOf(intent.getStringExtra(Notifications.EXTRA_MEAL) ?: "") }
            .getOrDefault(Meal.LUNCH)

        when (intent.action) {
            Notifications.ACTION_NO -> Notifications.cancelPrompt(context, meal)
            Notifications.ACTION_YES -> {
                Notifications.cancelPrompt(context, meal)
                runAsync { registerMeal(context, meal) }
            }
            Notifications.ACTION_UNDO -> {
                val id = intent.getIntExtra(Notifications.EXTRA_LOG_ID, -1)
                Notifications.cancelResult(context)
                if (id > 0) runAsync { undo(context, meal, id) }
            }
        }
    }

    private suspend fun registerMeal(context: Context, meal: Meal) {
        val repo = TicketRepository(TicketDatabase.getInstance(context))
        val existing = repo.findMealOn(meal, LocalDate.now())
        if (existing != null) {
            // Evita contar duas vezes (ex.: registrado no app e depois na notificação)
            val hour = java.time.Instant.ofEpochMilli(existing.timestamp).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH:mm"))
            Notifications.showResult(
                context, meal,
                "${meal.label} já estava registrado",
                "Havia um registro às $hour, então nada foi descontado. Saldo: ${repo.currentBalance()} tickets."
            )
            return
        }
        val before = repo.currentBalance()
        val log = repo.addMeal(meal, notes = "Pela notificação")
        val balance = repo.currentBalance()
        BalanceSync.onChanged(context, before, balance)
        val text = when {
            balance < 0 -> "Saldo negativo: $balance. Registre a recarga que faltou ou corrija o saldo."
            balance <= 2 -> "Saldo baixo: $balance ${if (balance == 1) "ticket" else "tickets"}. Hora de recarregar."
            else -> "Saldo atual: $balance tickets."
        }
        Notifications.showResult(context, meal, "${meal.label} registrado · −1 ticket", text, undoLogId = log.id)
    }

    private suspend fun undo(context: Context, meal: Meal, id: Int) {
        val repo = TicketRepository(TicketDatabase.getInstance(context))
        val before = repo.currentBalance()
        if (repo.delete(id) != null) {
            val after = repo.currentBalance()
            BalanceSync.onChanged(context, before, after)
            Notifications.showResult(context, meal, "Registro desfeito", "Saldo atual: $after tickets.")
        }
    }

    private fun runAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                block()
            } catch (e: Exception) {
                Log.e("NotificationAction", "Falha ao atualizar saldo pela notificação", e)
            } finally {
                pending.finish()
            }
        }
    }
}
