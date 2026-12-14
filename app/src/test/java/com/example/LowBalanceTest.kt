package com.example

import android.app.Application
import android.app.NotificationManager
import android.Manifest
import androidx.test.core.app.ApplicationProvider
import com.example.data.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LowBalanceTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val nm get() = app.getSystemService(NotificationManager::class.java)
    private fun titles() = shadowOf(nm).allNotifications.map { it.extras.getString("android.title") }

    @Test fun `avisa ao chegar a 2 e some com a recarga`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        AppSettings.getInstance(app).setLowBalanceAlert(true)
        BalanceSync.onChanged(app, null, 2)          // abrir o app com saldo 2: sem aviso
        assertEquals(emptyList<String>(), titles())
        BalanceSync.onChanged(app, 3, 2)             // refeição: 3 -> 2
        assertEquals(listOf("Restam 2 tickets"), titles())
        BalanceSync.onChanged(app, 2, 1)
        assertEquals(listOf("Resta 1 ticket"), titles())
        BalanceSync.onChanged(app, 1, 11)            // recarga
        assertEquals(emptyList<String>(), titles())
    }

    @Test fun `desligado nao avisa`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        AppSettings.getInstance(app).setLowBalanceAlert(false)
        BalanceSync.onChanged(app, 3, 2)
        assertEquals(emptyList<String>(), titles())
        AppSettings.getInstance(app).setLowBalanceAlert(true)
    }
}
