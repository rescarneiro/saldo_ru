package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.TicketDatabase
import com.example.data.repository.TicketRepository
import com.example.ui.viewmodel.BalanceLevel
import com.example.ui.viewmodel.balanceLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget da tela inicial: saldo de tickets e atalho para o QR code da carteirinha.
 * Usa RemoteViews simples, sem bibliotecas extras. O app atualiza o widget a cada mudança
 * no saldo (ver BalanceSync); o sistema chama onUpdate ao adicioná-lo.
 */
class BalanceWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val balance = TicketRepository(TicketDatabase.getInstance(context)).currentBalance()
                update(context, balance)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun update(context: Context, balance: Int) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, BalanceWidget::class.java))
            if (ids.isEmpty()) return
            manager.updateAppWidget(ids, views(context, balance))
        }

        fun views(context: Context, balance: Int): RemoteViews = RemoteViews(context.packageName, R.layout.widget_balance).apply {
            setTextViewText(R.id.widget_balance, if (balance < 0) "−${-balance}" else balance.toString())
            // Mesma cor do cartão do app: azul, âmbar (1 ou 2 tickets) ou vermelho (zero ou negativo).
            setInt(
                R.id.widget_root, "setBackgroundResource",
                when (balanceLevel(balance)) {
                    BalanceLevel.OK -> R.drawable.widget_background
                    BalanceLevel.LOW -> R.drawable.widget_background_low
                    BalanceLevel.EMPTY, BalanceLevel.NEGATIVE -> R.drawable.widget_background_empty
                }
            )
            setTextViewText(R.id.widget_unit, if (balance == 1 || balance == -1) "ticket" else "tickets")
            setOnClickPendingIntent(R.id.widget_root, activity(context, 210, null))
            setOnClickPendingIntent(R.id.widget_qr, activity(context, 211, MainActivity.ACTION_SHOW_QR))
        }

        private fun activity(context: Context, code: Int, action: String?): PendingIntent =
            PendingIntent.getActivity(
                context, code,
                Intent(context, MainActivity::class.java).setAction(action ?: Intent.ACTION_MAIN)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
