package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.Meal

object Notifications {
    const val CHANNEL_REMINDERS = "ru_reminders"
    const val CHANNEL_UPDATES = "ru_updates"
    const val CHANNEL_ALERTS = "ru_alerts"

    const val ACTION_YES = "YES_CONSUMED"
    const val ACTION_NO = "NO_CONSUMED"
    const val ACTION_UNDO = "UNDO_CONSUMED"
    const val EXTRA_MEAL = "MEAL_TYPE"
    const val EXTRA_LOG_ID = "LOG_ID"

    private const val ID_RESULT = 103
    private const val ID_LOW_BALANCE = 104
    fun promptId(meal: Meal) = if (meal == Meal.LUNCH) 101 else 102

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Lembretes de refeição", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Pergunta, nos dias úteis, se você usou um ticket no almoço ou no jantar" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_UPDATES, "Confirmações de saldo", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Confirma o registro feito pela notificação e mostra o saldo" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "Saldo baixo", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Avisa quando restam poucos tickets" }
        )
    }

    private fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 200,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun action(context: Context, action: String, meal: Meal, requestCode: Int, logId: Int? = null): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(action)
            .putExtra(EXTRA_MEAL, meal.name)
        if (logId != null) intent.putExtra(EXTRA_LOG_ID, logId)
        return PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showMealPrompt(context: Context, meal: Meal) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val question = if (meal == Meal.LUNCH) "Você almoçou no RU hoje?" else "Você jantou no RU hoje?"
        val n = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_ticket)
            .setContentTitle(question)
            .setContentText("Toque em \"Sim\" para descontar 1 ticket do saldo.")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .addAction(0, "Sim, usei 1 ticket", action(context, ACTION_YES, meal, 300 + meal.ordinal))
            .addAction(0, "Não", action(context, ACTION_NO, meal, 310 + meal.ordinal))
            .build()
        notifySafely(context, promptId(meal), n)
    }

    fun showResult(context: Context, meal: Meal, title: String, text: String, undoLogId: Int? = null) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val b = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_ticket)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60 * 1000L)
        if (undoLogId != null) {
            b.addAction(0, "Desfazer", action(context, ACTION_UNDO, meal, 320 + meal.ordinal, undoLogId))
        }
        notifySafely(context, ID_RESULT, b.build())
    }

    /** Aviso de saldo baixo. Atualizações seguintes substituem o aviso sem tocar de novo. */
    fun showLowBalance(context: Context, balance: Int) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val title = when {
            balance < 0 -> "Saldo negativo: −${-balance}"
            balance == 0 -> "Seus tickets acabaram"
            balance == 1 -> "Resta 1 ticket"
            else -> "Restam $balance tickets"
        }
        val text = when {
            balance <= 0 -> "Recarregue antes da próxima refeição. Toque para registrar a recarga."
            balance == 1 -> "Dá para mais uma refeição. Toque para registrar a recarga."
            else -> "Dá para mais $balance refeições. Toque para registrar a recarga."
        }
        val open = PendingIntent.getActivity(
            context, 201,
            Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_RECHARGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_ticket)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        notifySafely(context, ID_LOW_BALANCE, n)
    }

    fun cancelLowBalance(context: Context) = NotificationManagerCompat.from(context).cancel(ID_LOW_BALANCE)

    fun cancelPrompt(context: Context, meal: Meal) = NotificationManagerCompat.from(context).cancel(promptId(meal))
    fun cancelResult(context: Context) = NotificationManagerCompat.from(context).cancel(ID_RESULT)

    private fun notifySafely(context: Context, id: Int, n: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // Permissão revogada entre a verificação e o envio: nada a fazer.
        }
    }
}
