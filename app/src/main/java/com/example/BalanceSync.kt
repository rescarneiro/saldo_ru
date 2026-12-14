package com.example

import android.content.Context
import com.example.data.settings.AppSettings
import com.example.notification.Notifications
import com.example.widget.BalanceWidget

/**
 * Tudo o que depende do saldo fora da tela do app: o widget e o aviso de saldo baixo.
 * Chamado pelo app (a cada mudança nos registros) e pelas ações da notificação.
 */
object BalanceSync {

    /** [before] é null quando não se sabe o saldo anterior (primeira leitura): só atualiza o widget. */
    fun onChanged(context: Context, before: Int?, after: Int) {
        BalanceWidget.update(context, after)
        val settings = AppSettings.getInstance(context)
        when {
            after > AppSettings.LOW_BALANCE || !settings.lowBalanceAlert.value -> Notifications.cancelLowBalance(context)
            before != null && after < before -> Notifications.showLowBalance(context, after)
        }
    }
}
