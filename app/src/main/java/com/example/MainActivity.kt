package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.CompositionLocalProvider
import com.example.audio.AppSoundEffect
import com.example.audio.FinDataAudioEngine
import com.example.audio.LocalAudioEngine
import com.example.data.mentor.configureAppCheck
import com.example.data.model.AppTab
import com.example.data.update.AndroidConnectivityProbe
import com.example.data.update.AppUpdateCoordinator
import com.example.data.update.UpdateLockState
import com.example.ui.FinDataViewModel
import com.example.ui.components.AudioControlsDialog
import com.example.ui.components.FinDataTopHeader
import com.example.ui.components.StreakFreezeDialog
import com.example.ui.components.UpdateRequiredScreen
import com.example.ui.labs.ArenaScreen
import com.example.ui.labs.CfoSimulatorLabScreen
import com.example.ui.labs.DetectiveBlitzLabScreen
import com.example.ui.labs.JoinXrayLabScreen
import com.example.ui.labs.LAB_ID_CFO_SIMULATOR
import com.example.ui.labs.LAB_ID_DETECTIVE_BLITZ
import com.example.ui.labs.LAB_ID_JOIN_XRAY
import com.example.ui.labs.LAB_ID_POWER_BI_STAR_DAX
import com.example.ui.labs.LAB_ID_QUERY_FOLDING
import com.example.ui.labs.PowerBiStarDaxLabScreen
import com.example.ui.labs.QueryFoldingLabScreen
import com.example.ui.mentor.AiMentorScreen
import com.example.ui.screens.AiAuditContent
import com.example.ui.screens.LibraryImportScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.scaling.AndroidViewportPixelMeasurer
import com.example.ui.scaling.LocalViewportMetrics
import com.example.ui.scaling.SharedPrefsViewportProfileStorage
import com.example.ui.scaling.VectorScaledViewport
import com.example.ui.scaling.ViewportCalibrationManager
import com.example.ui.tracks.TracksHubScreen
import com.example.ui.theme.FinDataGymTheme
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        // One-time first-launch pixel-exact viewport calibration (portrait & landscape)
        ViewportCalibrationManager(SharedPrefsViewportProfileStorage(this))
            .resolveProfile(AndroidViewportPixelMeasurer.measure(this))

        setContent {
            VectorScaledViewport {
                FinDataGymTheme {
                    FinDataApp()
                }
            }
        }
    }
}

@Composable
fun FinDataApp(
    viewModel: FinDataViewModel = viewModel(),
    updateCoordinator: AppUpdateCoordinator? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val coordinator = remember(context, updateCoordinator) {
        updateCoordinator ?: AppUpdateCoordinator.createDefault(context)
    }
    val updateLockState by coordinator.lockState.collectAsStateWithLifecycle()

    val inAppUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        // Re-verify if user canceled or returned from Play update UI (lock remains enforced!)
        scope.launch { coordinator.checkForUpdates(manualRetry = false) }
    }

    // Check for updates immediately on startup
    LaunchedEffect(coordinator) {
        coordinator.checkForUpdates(manualRetry = false)
        if (coordinator.hasStalledNativeUpdate()) {
            coordinator.tryLaunchNativePlayUpdate(inAppUpdateLauncher)
        }
    }

    // Re-check silently on app resume and when network connectivity becomes available
    DisposableEffect(lifecycleOwner, coordinator) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    coordinator.checkForUpdates(manualRetry = false)
                    if (coordinator.hasStalledNativeUpdate()) {
                        coordinator.tryLaunchNativePlayUpdate(inAppUpdateLauncher)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val unregisterNetwork = if (updateCoordinator == null) {
            AndroidConnectivityProbe(context).registerOnAvailable {
                scope.launch { coordinator.checkForUpdates(manualRetry = false) }
            }
        } else {
            {}
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterNetwork()
        }
    }

    when (val lock = updateLockState) {
        is UpdateLockState.Blocked -> {
            UpdateRequiredScreen(
                state = lock,
                onRetryCheck = {
                    scope.launch { coordinator.checkForUpdates(manualRetry = true) }
                },
                onUpdateClick = {
                    coordinator.tryLaunchNativePlayUpdate(inAppUpdateLauncher)
                }
            )
            return
        }
        UpdateLockState.Unlocked -> Unit
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var showAudioDialog by remember { mutableStateOf(false) }

    val audioEngine = remember(context) { FinDataAudioEngine(context) }
    val audioSettings by audioEngine.settings.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner, audioEngine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioEngine.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE -> audioEngine.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.release()
        }
    }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    fun copyToClipboard(label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        audioEngine.playSfx(AppSoundEffect.UI_TAP)
        showMessage(toastMessage)
    }

    // Zero-permission SAF JSON file picker
    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val rawText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()

            if (rawText.isNullOrBlank()) {
                showMessage("Не вдалося прочитати вибраний файл.")
            } else {
                viewModel.importLessonsJson(rawText) { res ->
                    val msg = buildString {
                        if (res.lessonsAdded > 0) append("Додано уроків: ${res.lessonsAdded}")
                        if (res.progressRestored > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("Відновлено прогрес: ${res.progressRestored}")
                        }
                        if (isEmpty()) append("Імпорт завершено")
                    }
                    showMessage(msg)
                }
            }
        }
    }

    // Zero-permission SAF JSON backup export
    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            showMessage(
                if (saved) "Бекап прогресу збережено у JSON" else "Помилка збереження файлу"
            )
        }
    }

    val viewportMetrics = LocalViewportMetrics.current

    CompositionLocalProvider(LocalAudioEngine provides audioEngine) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp || viewportMetrics.isLandscape

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Slate900,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Slate800,
                        contentColor = TextPrimary,
                        actionColor = Sky400
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(color = Slate700.copy(alpha = 0.65f))
                        NavigationBar(
                            containerColor = Slate850,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavItemSpec.entries.forEach { item ->
                                val selected = uiState.selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        audioEngine.playSfx(AppSoundEffect.TAB_SWITCH)
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Sky400,
                                        selectedTextColor = Sky300,
                                        indicatorColor = SkyContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = Slate850,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavItemSpec.entries.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    audioEngine.playSfx(AppSoundEffect.TAB_SWITCH)
                                    viewModel.selectTab(item.tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Sky400,
                                    selectedTextColor = Sky300,
                                    indicatorColor = SkyContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (viewportMetrics.isLandscape) 820.dp else 640.dp)
                    ) {
                        FinDataTopHeader(
                            streakState = uiState.streakState,
                            onStreakClick = {
                                audioEngine.playSfx(AppSoundEffect.UI_TAP)
                                viewModel.setShowStreakDialog(true)
                            },
                            onOpenLibraryClick = {
                                audioEngine.playSfx(AppSoundEffect.TAB_SWITCH)
                                if (uiState.selectedTab == AppTab.LIBRARY) {
                                    viewModel.selectTab(AppTab.TODAY)
                                } else {
                                    viewModel.selectTab(AppTab.LIBRARY)
                                }
                            },
                            isLibraryActive = uiState.selectedTab == AppTab.LIBRARY,
                            onOpenAudioClick = {
                                audioEngine.playSfx(AppSoundEffect.UI_TAP)
                                showAudioDialog = true
                            },
                            isAnyAudioEnabled = audioSettings.uiSfxEnabled ||
                                audioSettings.lessonCuesEnabled ||
                                audioSettings.visualMusicEnabled
                        )

                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Sky400)
                            }
                        } else {
                            when (uiState.selectedTab) {
                                AppTab.TODAY -> TodayScreen(
                                    uiState = uiState,
                                    onSelectEnergyMode = { mode ->
                                        audioEngine.playSfx(AppSoundEffect.TAB_SWITCH)
                                        viewModel.selectEnergyMode(mode)
                                    },
                                    onSetCardStep = { step ->
                                        audioEngine.playSfx(AppSoundEffect.UI_TAP)
                                        viewModel.setCardStep(step)
                                    },
                                    onSelectOption = { optionId ->
                                        val selected = uiState.activeLesson
                                            ?.scenarioQuestion
                                            ?.options
                                            ?.firstOrNull { it.id == optionId }
                                        when (selected?.isCorrect) {
                                            true -> audioEngine.playSfx(AppSoundEffect.SUCCESS_XP)
                                            false -> audioEngine.playSfx(AppSoundEffect.ERROR_SOFT)
                                            null -> audioEngine.playSfx(AppSoundEffect.UI_TAP)
                                        }
                                        viewModel.selectScenarioOption(optionId)
                                    },
                                    onRateLesson = { rating, correct ->
                                        val sfx = when (rating) {
                                            com.example.data.model.FsrsRating.AGAIN -> AppSoundEffect.ERROR_SOFT
                                            com.example.data.model.FsrsRating.HARD -> AppSoundEffect.UI_TAP
                                            com.example.data.model.FsrsRating.GOOD -> AppSoundEffect.SUCCESS_XP
                                            com.example.data.model.FsrsRating.EASY -> AppSoundEffect.STREAK_FANFARE
                                        }
                                        audioEngine.playSfx(sfx)
                                        viewModel.rateCurrentLesson(rating, correct)
                                        val msg = when (rating) {
                                            com.example.data.model.FsrsRating.AGAIN -> "Повернули на повторення · +5 XP"
                                            com.example.data.model.FsrsRating.HARD -> "Заплановано ближче повторення"
                                            com.example.data.model.FsrsRating.GOOD -> "Чудово! FSRS оновив інтервал"
                                            com.example.data.model.FsrsRating.EASY -> "Легко! Інтервал збільшено (+5 бонус XP)"
                                        }
                                        showMessage(msg)
                                    },
                                    onClaimBossAuditReward = { lessonId ->
                                        viewModel.claimBossAuditReward(lessonId) { granted ->
                                            if (granted) audioEngine.playSfx(AppSoundEffect.STREAK_FANFARE)
                                            showMessage(
                                                if (granted) {
                                                    "Boss-аудит пройдено! +150 XP та +1 Заморозка серії"
                                                } else {
                                                    "Бонус за цього боса вже отримано раніше"
                                                }
                                            )
                                        }
                                    },
                                    onToggleBacklogMode = { enabled ->
                                        viewModel.setBacklogModeEnabled(enabled)
                                        showMessage(
                                            if (enabled) {
                                                "Увімкнено розгрібання завалу (0 нових карток)"
                                            } else {
                                                "Нові картки знову ввімкнено"
                                            }
                                        )
                                    },
                                    onClearPinnedLesson = viewModel::clearPinnedLesson,
                                    onStartQuickReview = viewModel::startQuickReviewAnyCard,
                                    onOpenLibraryTab = { viewModel.selectTab(AppTab.LIBRARY) },
                                    onCopyCode = { code -> copyToClipboard("FinData Code", code, "Код скопійовано") },
                                    onCopyPrompt = { prompt -> copyToClipboard("AI Audit Prompt", prompt, "Промпт скопійовано") },
                                    onAuditSearchChange = viewModel::updateAuditSearchQuery,
                                    onAuditTagSelect = viewModel::selectAuditTag,
                                    onToggleRedFlag = viewModel::toggleRedFlagCheck,
                                    onOpenLessonFromAudit = viewModel::openLessonFromLibrary
                                )

                                AppTab.TRACKS -> TracksHubScreen(
                                    trackProgressMap = uiState.trackProgressMap,
                                    onExerciseCompleted = { exId, trackId, stage, attempts, hints, bestCode, xp ->
                                        viewModel.recordTrackExerciseCompletion(
                                            exerciseId = exId,
                                            trackId = trackId,
                                            stage = stage,
                                            attempts = attempts,
                                            hintsUsed = hints,
                                            bestCode = bestCode,
                                            xpReward = xp
                                        ) { firstTime ->
                                            audioEngine.playSfx(
                                                if (firstTime) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                            )
                                            if (firstTime) {
                                                showMessage("Вправу треку виконано! +$xp XP")
                                            }
                                        }
                                    },
                                    onAskMentor = { fragment, title ->
                                        viewModel.askMentorWithFragment(fragment, title)
                                    }
                                )

                                AppTab.MENTOR -> AiMentorScreen(
                                    pendingPrefillPrompt = uiState.pendingMentorPrompt,
                                    onPrefillConsumed = viewModel::consumePendingMentorPrompt,
                                    onCopyCode = { code -> copyToClipboard("Mentor Code", code, "Код скопійовано") },
                                    onOpenLessonById = viewModel::openLessonFromLibrary,
                                    onShowMessage = ::showMessage
                                )

                                AppTab.AUDIT -> {
                                    BackHandler { viewModel.selectTab(AppTab.TODAY) }
                                    AiAuditContent(
                                        searchQuery = uiState.auditSearchQuery,
                                        selectedTag = uiState.selectedAuditTag,
                                        availableTags = uiState.availableAuditTags,
                                        filteredLessons = uiState.filteredAuditLessons,
                                        checkedRedFlags = uiState.checkedRedFlags,
                                        onSearchQueryChange = viewModel::updateAuditSearchQuery,
                                        onSelectTag = viewModel::selectAuditTag,
                                        onToggleRedFlag = viewModel::toggleRedFlagCheck,
                                        onCopyPrompt = { prompt -> copyToClipboard("AI Audit Prompt", prompt, "Промпт скопійовано") },
                                        onOpenLesson = viewModel::openLessonFromLibrary,
                                        showHeaderBanner = true
                                    )
                                }

                                AppTab.LIBRARY -> {
                                    BackHandler { viewModel.selectTab(AppTab.TODAY) }
                                    LibraryImportScreen(
                                        lessons = uiState.lessons,
                                        progressMap = uiState.progressMap,
                                        showImportDialog = uiState.showImportDialog,
                                        lastImportResult = uiState.lastImportResult,
                                        onOpenLesson = viewModel::openLessonFromLibrary,
                                        onOpenImportDialog = { viewModel.setShowImportDialog(true) },
                                        onDismissImportDialog = { viewModel.setShowImportDialog(false) },
                                        onImportJsonText = { rawJson ->
                                            viewModel.importLessonsJson(rawJson) { res ->
                                                val msg = buildString {
                                                    if (res.lessonsAdded > 0) append("Додано уроків: ${res.lessonsAdded}")
                                                    if (res.progressRestored > 0) {
                                                        if (isNotEmpty()) append(" · ")
                                                        append("Відновлено прогрес: ${res.progressRestored}")
                                                    }
                                                    if (isEmpty()) append("Імпорт завершено")
                                                }
                                                showMessage(msg)
                                            }
                                        },
                                        onPickJsonFile = {
                                            openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                        onExportProgressFile = {
                                            viewModel.exportBackupJson { json ->
                                                pendingExportJson = json
                                                createJsonBackupLauncher.launch("findata_gym_backup.json")
                                            }
                                        },
                                        onCopyBackupToClipboard = {
                                            viewModel.exportBackupJson { json ->
                                                copyToClipboard("FinData Backup", json, "JSON-бекап скопійовано в буфер")
                                            }
                                        }
                                    )
                                }

                                AppTab.ARENA -> {
                                    when (uiState.activeLabId) {
                                        LAB_ID_JOIN_XRAY -> JoinXrayLabScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            onMissionSolved = { missionId, xp ->
                                                viewModel.awardLabXp(missionId, xp) { awarded ->
                                                    audioEngine.playSfx(
                                                        if (awarded) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                                    )
                                                    if (awarded) {
                                                        showMessage("Місію пройдено! +$xp XP нараховано")
                                                    }
                                                }
                                            },
                                            onCopyCode = { code ->
                                                copyToClipboard("JOIN-Рентген SQL", code, "T-SQL скопійовано")
                                            },
                                            onBack = viewModel::closeLab
                                        )

                                        LAB_ID_QUERY_FOLDING -> QueryFoldingLabScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            onMissionSolved = { missionId, xp ->
                                                viewModel.awardLabXp(missionId, xp) { awarded ->
                                                    audioEngine.playSfx(
                                                        if (awarded) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                                    )
                                                    if (awarded) {
                                                        showMessage("Місію пройдено! +$xp XP нараховано")
                                                    }
                                                }
                                            },
                                            onCopyCode = { code ->
                                                copyToClipboard("Power Query M", code, "M-код скопійовано")
                                            },
                                            onBack = viewModel::closeLab
                                        )

                                        LAB_ID_CFO_SIMULATOR -> CfoSimulatorLabScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            onMissionSolved = { missionId, xp ->
                                                viewModel.awardLabXp(missionId, xp) { awarded ->
                                                    audioEngine.playSfx(
                                                        if (awarded) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                                    )
                                                    if (awarded) {
                                                        showMessage("Місію пройдено! +$xp XP нараховано")
                                                    }
                                                }
                                            },
                                            onBack = viewModel::closeLab
                                        )

                                        LAB_ID_POWER_BI_STAR_DAX -> PowerBiStarDaxLabScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            onMissionSolved = { missionId, xp ->
                                                viewModel.awardLabXp(missionId, xp) { awarded ->
                                                    audioEngine.playSfx(
                                                        if (awarded) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                                    )
                                                    if (awarded) {
                                                        showMessage("Місію пройдено! +$xp XP нараховано")
                                                    }
                                                }
                                            },
                                            onBack = viewModel::closeLab
                                        )

                                        LAB_ID_DETECTIVE_BLITZ -> DetectiveBlitzLabScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            blitzHighScore = uiState.blitzHighScore,
                                            onSaveBlitzHighScore = viewModel::updateBlitzHighScore,
                                            onMissionSolved = { missionId, xp ->
                                                viewModel.awardLabXp(missionId, xp) { awarded ->
                                                    audioEngine.playSfx(
                                                        if (awarded) AppSoundEffect.STREAK_FANFARE else AppSoundEffect.SUCCESS_XP
                                                    )
                                                    if (awarded) {
                                                        showMessage("Місію пройдено! +$xp XP нараховано")
                                                    }
                                                }
                                            },
                                            onBack = viewModel::closeLab
                                        )

                                        else -> ArenaScreen(
                                            completedLabMissions = uiState.completedLabMissions,
                                            onOpenLab = { labId ->
                                                audioEngine.playSfx(AppSoundEffect.UI_TAP)
                                                viewModel.openLab(labId)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (uiState.showStreakDialog) {
        StreakFreezeDialog(
            streakState = uiState.streakState,
            onUpdateDailyNewCardLimit = viewModel::setDailyNewCardLimit,
            onDismiss = { viewModel.setShowStreakDialog(false) }
        )
    }

    if (showAudioDialog) {
        AudioControlsDialog(
            settings = audioSettings,
            onToggleUiSfx = audioEngine::setUiSfxEnabled,
            onToggleLessonCues = audioEngine::setLessonCuesEnabled,
            onToggleVisualMusic = audioEngine::setVisualMusicEnabled,
            onDismiss = { showAudioDialog = false }
        )
    }
}

private enum class NavItemSpec(
    val tab: AppTab,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
) {
    TODAY(
        tab = AppTab.TODAY,
        label = "Сьогодні",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_today"
    ),
    TRACKS(
        tab = AppTab.TRACKS,
        label = "Треки",
        selectedIcon = Icons.Filled.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_tab_tracks"
    ),
    MENTOR(
        tab = AppTab.MENTOR,
        label = "Ментор",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_mentor"
    ),
    ARENA(
        tab = AppTab.ARENA,
        label = "Арена",
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_tab_arena"
    )
}
