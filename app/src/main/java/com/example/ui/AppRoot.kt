package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.activity.result.PickVisualMediaRequest
import com.example.domain.mealWindowAt
import com.example.qr.QrCodes
import com.example.qr.QrScanner
import com.example.qr.ScanResult
import com.example.ui.qr.QrScreen
import com.example.ui.help.HelpScreen
import com.example.ui.icons.outlined.HelpOutline
import com.example.ui.onboarding.Onboarding
import java.time.LocalTime
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import com.example.notification.Notifications
import com.example.ui.components.AdjustBalanceDialog
import com.example.ui.components.ImportDialog
import com.example.ui.components.LogDetailsSheet
import com.example.ui.components.MealPromptDialog
import com.example.ui.components.PastMealDialog
import com.example.ui.components.RechargeDialog
import com.example.ui.history.HistoryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.icons.outlined.CalendarMonth
import com.example.ui.icons.outlined.Insights
import com.example.ui.icons.rounded.CalendarMonth
import com.example.ui.icons.rounded.Insights
import com.example.ui.settings.SettingsScreen
import com.example.ui.stats.StatsScreen
import com.example.ui.viewmodel.TicketViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private enum class Tab(val label: String, val title: String, val selected: ImageVector, val unselected: ImageVector, val tag: String) {
    HOME("Início", "Saldo RU", Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    HISTORY("Histórico", "Histórico", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "tab_history"),
    STATS("Estatísticas", "Estatísticas", Icons.Rounded.Insights, Icons.Outlined.Insights, "tab_stats"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: TicketViewModel, openQrRequest: Int = 0, rechargeRequest: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val state by vm.state.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val mealPrompt by vm.mealPrompt.collectAsStateWithLifecycle()
    val pendingImport by vm.pendingImport.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val checkingUpdate by vm.checkingUpdate.collectAsStateWithLifecycle()
    val updateDismissed by vm.updateDismissed.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showRecharge by rememberSaveable { mutableStateOf(false) }
    var showAdjust by rememberSaveable { mutableStateOf(false) }
    var showPastMeal by rememberSaveable { mutableStateOf(false) }
    var openLog by remember { mutableStateOf<TicketLog?>(null) }
    var showQr by rememberSaveable { mutableStateOf(false) }
    var qrBusy by remember { mutableStateOf(false) }
    val qrContent by vm.qrContent.collectAsStateWithLifecycle()
    val autoOpenQr by vm.autoOpenQr.collectAsStateWithLifecycle()
    val lowBalanceAlert by vm.lowBalanceAlert.collectAsStateWithLifecycle()
    val ruNotice by vm.ruNotice.collectAsStateWithLifecycle()
    val followCalendar by vm.followCalendar.collectAsStateWithLifecycle()
    val officialClosures by vm.officialClosures.collectAsStateWithLifecycle()
    val calendarInfo by vm.calendarInfo.collectAsStateWithLifecycle()
    // Atalho do ícone do app ("QR code"): cada pedido novo abre a tela do código.
    LaunchedEffect(openQrRequest) { if (openQrRequest > 0) showQr = true }
    // Toque no aviso de saldo baixo: abre a recarga.
    LaunchedEffect(rechargeRequest) { if (rechargeRequest > 0) { showQr = false; showSettings = false; showHelp = false; showRecharge = true } }

    // ---------- Permissão de notificação ----------
    var hasPermission by remember { mutableStateOf(Notifications.hasPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        vm.markPermissionAsked()
    }
    fun requestPermission() {
        val activity = context as? Activity
        val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null &&
            (!vm.permissionAsked() || activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        if (canAskAgain) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else openNotificationSettings(context)
    }
    // ---------- Boas-vindas (primeira abertura) ----------
    // Decidido uma vez, quando os registros carregam: quem já tem registros não vê as boas-vindas.
    var onboarding by rememberSaveable { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.loaded) {
        if (state.loaded && onboarding == null) {
            onboarding = !vm.onboardingDone && state.logs.isEmpty()
            if (onboarding == false) vm.finishOnboarding()
        }
    }
    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission && !vm.permissionAsked()) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(onboarding) { if (onboarding == false) askNotificationPermission() }
    LifecycleResumeEffect(Unit) {
        hasPermission = Notifications.hasPermission(context)
        vm.refreshClock()
        vm.checkForUpdates(manual = false)
        onPauseOrDispose { }
    }

    // ---------- Mensagens (snackbar) com "Desfazer" ----------
    LaunchedEffect(Unit) {
        vm.events.collect { ev ->
            if (ev is UiEvent.Message) scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val canUndo = ev.undoLogId != null || ev.restoreLog != null
                val result = snackbar.showSnackbar(
                    message = ev.text,
                    actionLabel = if (canUndo) "Desfazer" else null,
                    withDismissAction = canUndo,
                    duration = if (canUndo) SnackbarDuration.Long else SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    ev.undoLogId?.let(vm::undo)
                    ev.restoreLog?.let(vm::restoreLog)
                }
            }
        }
    }

    // ---------- Arquivos (backup / planilha) ----------
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportBackup)
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(vm::exportCsv)
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::prepareImport)
    }

    // ---------- QR code da carteirinha ----------
    val pickQrPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            qrBusy = true
            val text = QrCodes.decode(context, uri)
            qrBusy = false
            if (text != null) vm.saveQr(text)
            else vm.qrMessage("Não encontrei um QR code nessa imagem. Tente uma foto mais nítida, com o código inteiro.")
        }
    }
    fun scanQr() = scope.launch {
        when (val r = QrScanner.scan(context)) {
            is ScanResult.Success -> vm.saveQr(r.content)
            is ScanResult.Failed -> vm.qrMessage(r.message)
            ScanResult.Cancelled -> Unit
        }
    }
    fun pickQr() = pickQrPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    BackHandler(enabled = showQr && onboarding != true) { showQr = false }
    BackHandler(enabled = showSettings || showHelp) { showSettings = false; showHelp = false }
    BackHandler(enabled = !showSettings && !showHelp && tab != Tab.HOME) { tab = Tab.HOME }
    val subpage = showSettings || showHelp

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { if (!showQr && onboarding != true) SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(if (showSettings) "Ajustes" else if (showHelp) "Como funciona" else tab.title) },
                navigationIcon = {
                    if (subpage) IconButton(onClick = { showSettings = false; showHelp = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    if (!subpage) {
                        IconButton(onClick = { showHelp = true }, modifier = Modifier.testTag("help_button")) {
                            Icon(Icons.Outlined.HelpOutline, "Como funciona")
                        }
                        IconButton(onClick = { showSettings = true }, modifier = Modifier.testTag("settings_button")) {
                            Icon(Icons.Outlined.Settings, "Ajustes")
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        bottomBar = {
            if (!subpage) NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(if (tab == t) t.selected else t.unselected, contentDescription = null) },
                        label = { Text(t.label) },
                        modifier = Modifier.testTag(t.tag)
                    )
                }
            }
        }
    ) { padding ->
        val screen = if (showSettings) "settings" else if (showHelp) "help" else tab.name
        val motion = MaterialTheme.motionScheme
        AnimatedContent(
            screen,
            // Troca de aba: só opacidade, com mola sem quique (effects spec).
            transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
            label = "screen"
        ) { s ->
            when (s) {
                "settings" -> SettingsScreen(
                    contentPadding = padding,
                    reminders = reminders,
                    hasNotificationPermission = hasPermission,
                    themeMode = themeMode,
                    dynamicColor = dynamicColor,
                    versionName = BuildConfig.VERSION_NAME,
                    today = state.today,
                    onToggleReminders = { enabled ->
                        vm.setRemindersEnabled(enabled)
                        if (enabled && !hasPermission) requestPermission()
                    },
                    onReminderTime = vm::setReminderTime,
                    onRequestPermission = ::requestPermission,
                    onTestNotification = { vm.sendTestNotification(Meal.LUNCH) },
                    onThemeMode = vm::setThemeMode,
                    onDynamicColor = vm::setDynamicColor,
                    onExportBackup = { exportJson.launch("saldo-ru-backup-${LocalDate.now()}.json") },
                    onImportBackup = { importJson.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    onExportCsv = { exportCsv.launch("saldo-ru-${LocalDate.now()}.csv") },
                    onClearAll = vm::clearAll,
                    update = update,
                    checkingUpdate = checkingUpdate,
                    onCheckUpdates = { vm.checkForUpdates(manual = true) },
                    onDownloadUpdate = { update?.let { openUrl(context, it.downloadUrl) } },
                    onShareApp = { shareApp(context) },
                    hasQr = qrContent != null,
                    onShowQr = { showQr = true },
                    autoOpenQr = autoOpenQr,
                    onAutoOpenQr = vm::setAutoOpenQr,
                    onReminderDays = vm::setReminderDays,
                    onPause = vm::setPause,
                    lowBalanceAlert = lowBalanceAlert,
                    onLowBalanceAlert = vm::setLowBalanceAlert,
                    onFeedback = { openUrl(context, feedbackUrl()) },
                    followCalendar = followCalendar,
                    officialClosures = officialClosures,
                    onFollowCalendar = vm::setFollowCalendar,
                )
                "help" -> HelpScreen(
                    contentPadding = padding,
                    calendarInfo = calendarInfo,
                    onOpenCalendarFile = {
                        openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPO}/blob/main/calendario/calendario-ru.json")
                    },
                    onFeedback = { openUrl(context, feedbackUrl()) },
                )
                Tab.HOME.name -> HomeScreen(
                    state = state,
                    contentPadding = padding,
                    showPermissionBanner = reminders.enabled && !hasPermission,
                    onRequestPermission = ::requestPermission,
                    onShowQr = { showQr = true },
                    ruNotice = ruNotice,
                    update = update?.takeUnless { updateDismissed },
                    onDownloadUpdate = { update?.let { openUrl(context, it.downloadUrl) } },
                    onDismissUpdate = vm::dismissUpdate,
                    onMeal = vm::requestMeal,
                    onRecharge = { showRecharge = true },
                    onPastMeal = { showPastMeal = true },
                    onAdjust = { showAdjust = true },
                    onOpenLog = { openLog = it },
                    onSeeAll = { tab = Tab.HISTORY },
                )
                Tab.HISTORY.name -> {
                    // No histórico, o calendário oficial aparece mesmo para quem não o segue nos lembretes.
                    val historySchedule = reminders.schedule.copy(closures = officialClosures)
                    HistoryScreen(
                        state = state, contentPadding = padding, onOpenLog = { openLog = it },
                        closedReason = historySchedule::closedReason
                    )
                }
                else -> StatsScreen(state.stats, YearMonth.from(state.today), padding)
            }
        }
    }

    if (onboarding == true) {
        Onboarding(
            hasQr = qrContent != null,
            qrBusy = qrBusy,
            reminders = reminders,
            onBalance = vm::setInitialBalance,
            onScanQr = { scanQr() },
            onPickQr = { pickQr() },
            onRemindersEnabled = vm::setRemindersEnabled,
            onReminderDays = vm::setReminderDays,
            onReminderTime = vm::setReminderTime,
            onFinish = { vm.finishOnboarding(); onboarding = false },
        )
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 96.dp)
        )
    } else if (showQr) {
        QrScreen(
            content = qrContent,
            lunchDone = state.todayLunch != null,
            dinnerDone = state.todayDinner != null,
            suggested = mealWindowAt(LocalTime.now()) ?: if (LocalTime.now().hour < 16) Meal.LUNCH else Meal.DINNER,
            busy = qrBusy,
            onClose = { showQr = false },
            onMeal = { meal -> showQr = false; vm.requestMeal(meal) },
            onScan = { scanQr() },
            onPickPhoto = { pickQr() },
            onRemove = vm::removeQr,
        )
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 96.dp)
        )
    }
    }

    // ---------- Diálogos ----------
    if (showRecharge) RechargeDialog(onDismiss = { showRecharge = false }) { showRecharge = false; vm.recharge(it) }
    if (showAdjust) AdjustBalanceDialog(state.balance, onDismiss = { showAdjust = false }) { v, reason ->
        showAdjust = false; vm.setBalance(v, reason)
    }
    if (showPastMeal) PastMealDialog(state.today, state.activity, onDismiss = { showPastMeal = false }) { meal, date ->
        showPastMeal = false; vm.requestPastMeal(meal, date)
    }
    mealPrompt?.let { MealPromptDialog(it, state.today, onConfirm = vm::confirmPrompt, onDismiss = vm::dismissPrompt) }
    pendingImport?.let { ImportDialog(it, onConfirm = vm::confirmImport, onDismiss = vm::cancelImport) }
    openLog?.let { log ->
        LogDetailsSheet(log, state.today, onDelete = { openLog = null; vm.deleteLog(log) }, onDismiss = { openLog = null })
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/** Compartilha o link da página de download da versão mais recente. */
private fun shareApp(context: Context) {
    val link = "https://github.com/${BuildConfig.UPDATE_REPO}/releases/latest"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Saldo RU, app para controlar os tickets do RU: $link")
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Compartilhar o app")) }
}

/** Página de nova sugestão/erro no GitHub, já com a versão do app e do Android preenchidas. */
private fun feedbackUrl(): String {
    val body = """
        |**O que aconteceu, ou o que você sugere:**
        |
        |
        |**Se for um erro, como repetir:**
        |
        |
        |---
        |Saldo RU ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}
    """.trimMargin()
    return "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?body=" + Uri.encode(body)
}
