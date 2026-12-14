package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TicketDatabase
import com.example.data.repository.TicketRepository
import com.example.data.settings.AppSettings
import com.example.notification.AlarmScheduler
import com.example.notification.Notifications
import com.example.domain.mealWindowAt
import com.example.ui.AppRoot
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TicketViewModel

class MainActivity : ComponentActivity() {

    /** Conta os pedidos do atalho "QR code"; cada incremento abre a tela do código. */
    private val openQrRequest = mutableIntStateOf(0)
    /** Pedidos vindos do aviso de saldo baixo: abre a recarga. */
    private val rechargeRequest = mutableIntStateOf(0)

    private lateinit var settings: AppSettings
    private lateinit var repository: TicketRepository

    /** Recriação da tela (girar, mudar tema): não conta como "abrir o app". */
    private var recreated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recreated = savedInstanceState != null
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()

        settings = AppSettings.getInstance(this)
        repository = TicketRepository(TicketDatabase.getInstance(this))
        val factory = TicketViewModel.Factory(application, repository, settings)

        Notifications.ensureChannels(this)
        AlarmScheduler.sync(this)

        setContent {
            val vm: TicketViewModel = viewModel(factory = factory)
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
            MyApplicationTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                AppRoot(vm, openQrRequest.intValue, rechargeRequest.intValue)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val away = System.currentTimeMillis() - lastStoppedAt > AUTO_OPEN_AFTER_MS
        if (!recreated && away) maybeOpenQr()
        recreated = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) lastStoppedAt = System.currentTimeMillis()
    }

    /**
     * Abre direto no QR code se a opção estiver ligada, houver QR salvo, for horário de
     * almoço ou jantar e essa refeição ainda não tiver sido registrada hoje.
     */
    private fun maybeOpenQr() {
        if (!settings.autoOpenQr.value || settings.qrContent.value == null) return
        if (!settings.schedule.value.isRuDay(LocalDate.now())) return
        val meal = mealWindowAt(LocalTime.now()) ?: return
        lifecycleScope.launch {
            if (repository.findMealOn(meal, LocalDate.now()) == null) openQrRequest.intValue++
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_SHOW_QR -> openQrRequest.intValue++
            ACTION_RECHARGE -> rechargeRequest.intValue++
        }
    }

    companion object {
        const val ACTION_SHOW_QR = "com.example.action.SHOW_QR"
        const val ACTION_RECHARGE = "com.example.action.RECHARGE"

        /** Voltar ao app depois de pelo menos 2 minutos fora conta como "abrir o app". */
        private const val AUTO_OPEN_AFTER_MS = 2 * 60 * 1000L
        /** Momento em que o app saiu da tela (0 = o processo acabou de iniciar). */
        private var lastStoppedAt = 0L
    }
}
