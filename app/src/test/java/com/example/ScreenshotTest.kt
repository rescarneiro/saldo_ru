package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TicketDatabase
import com.example.data.repository.TicketRepository
import com.example.data.settings.AppSettings
import com.example.data.settings.ThemeMode
import com.example.ui.AppRoot
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TicketViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import androidx.compose.ui.test.performScrollToNode
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Capturas de tela do app inteiro, com dados fictícios. Saem em app/src/test/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-" + RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var db: TicketDatabase

    @After fun tearDown() { if (::db.isInitialized) db.close() }

    private fun launch(dark: Boolean = false, withData: Boolean = true, balanceOverride: Int? = null, update: com.example.update.AvailableUpdate? = null, qr: String? = null, dinnerOff: Boolean = false) {
        if (dark) RuntimeEnvironment.setQualifiers("+night")
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        db = Room.inMemoryDatabaseBuilder(app, TicketDatabase::class.java).allowMainThreadQueries().build()
        val repo = TicketRepository(db)
        if (withData) runBlocking {
            val logs = TestData.history(LocalDate.now())
            db.ticketDao().insertAll(logs)
            if (balanceOverride != null) repo.setBalance(balanceOverride, "")
        }
        val settings = AppSettings.getInstance(app)
        settings.setThemeMode(ThemeMode.SYSTEM)
        settings.lastUpdateCheck = System.currentTimeMillis() // sem acesso à rede nos testes
        settings.setQrContent(qr)
        settings.setMealReminder(com.example.data.model.Meal.LUNCH, java.time.LocalTime.of(14, 0))
        settings.setMealReminder(com.example.data.model.Meal.DINNER, if (dinnerOff) null else java.time.LocalTime.of(20, 0))
        val vm = TicketViewModel(app, repo, settings)
        update?.let { vm.setAvailableUpdateForTest(it) }
        compose.setContent { MyApplicationTheme(themeMode = ThemeMode.SYSTEM) { AppRoot(vm) } }
        compose.waitUntil(5000) { runCatching { compose.onNodeWithTag("balance_card").assertExists(); true }.getOrDefault(false) }
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        Thread.sleep(300)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test fun home_light() { launch(); shot("01_inicio_claro") }
    @Test fun home_update() {
        launch(update = com.example.update.AvailableUpdate("1.1", "", "https://example.invalid/app.apk", "https://example.invalid"))
        shot("12_inicio_atualizacao")
    }
    @Test fun home_dark() { launch(dark = true); shot("02_inicio_escuro") }
    @Test fun home_negative() { launch(balanceOverride = -2); shot("03_inicio_negativo") }
    @Test fun home_empty() { launch(withData = false); shot("04_inicio_vazio") }

    @Test fun history_light() {
        launch(); compose.onNodeWithTag("tab_history").performClick(); shot("05_historico_claro")
    }

    @Test fun history_dark() {
        launch(dark = true); compose.onNodeWithTag("tab_history").performClick(); shot("06_historico_escuro")
    }

    @Test fun stats_light() {
        launch(); compose.onNodeWithTag("tab_stats").performClick(); shot("07_estatisticas_claro")
    }

    @Test fun settings_light() {
        launch(); compose.onNodeWithTag("settings_button").performClick(); shot("08_ajustes_claro")
    }

    @Test fun settings_about() {
        launch(); compose.onNodeWithTag("settings_button").performClick()
        compose.onNode(androidx.compose.ui.test.hasScrollAction())
            .performScrollToNode(androidx.compose.ui.test.hasText("Compartilhar o app"))
        shot("13_ajustes_sobre")
    }

    @Test fun qr_empty() {
        launch(); compose.onNodeWithTag("qr_button").performClick(); shot("14_qr_vazio")
    }

    @Test fun qr_code() {
        launch(qr = "2026001234"); compose.onNodeWithTag("qr_button").performClick(); shot("15_qr_codigo")
    }

    @Test fun qr_code_dark() {
        launch(dark = true, qr = "2026001234"); compose.onNodeWithTag("qr_button").performClick(); shot("16_qr_codigo_escuro")
    }

    @Test fun settings_dinner_off() {
        launch(qr = "2026001234", dinnerOff = true); compose.onNodeWithTag("settings_button").performClick(); shot("17_ajustes_sem_jantar")
    }

    @Test fun time_picker_none() {
        launch(); compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("Pergunta do jantar").performClick(); shot("18_relogio_sem_lembrete")
    }

    @Test fun past_meal_dialog() {
        launch(); compose.onNodeWithTag("past_meal_button").performClick(); shot("09_esqueci")
    }

    @Test fun duplicate_prompt() {
        launch()
        compose.onNodeWithTag("consume_lunch_button").performClick()
        compose.waitUntil(5000) { runCatching { compose.onNodeWithText("Registrar mesmo assim").assertExists(); true }.getOrDefault(false) }
        shot("10_aviso_duplicado")
    }

    @Test fun register_dinner_snackbar() {
        launch()
        compose.onNodeWithTag("consume_dinner_button").performClick()
        compose.waitUntil(5000) { runCatching { compose.onNodeWithText("Desfazer").assertExists(); true }.getOrDefault(false) }
        shot("11_jantar_registrado")
    }
}
