package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TicketDatabase
import com.example.data.repository.TicketRepository
import com.example.data.settings.AppSettings
import com.example.notification.AlarmScheduler
import com.example.notification.Notifications
import com.example.ui.AppRoot
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TicketViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settings = AppSettings.getInstance(this)
        val repository = TicketRepository(TicketDatabase.getInstance(this))
        val factory = TicketViewModel.Factory(application, repository, settings)

        Notifications.ensureChannels(this)
        AlarmScheduler.sync(this)

        setContent {
            val vm: TicketViewModel = viewModel(factory = factory)
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
            MyApplicationTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                AppRoot(vm)
            }
        }
    }
}
