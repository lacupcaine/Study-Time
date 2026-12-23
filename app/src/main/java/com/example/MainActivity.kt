package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.ai.BookQuizGenerator
import com.example.data.LocalPreferencesStore
import com.example.data.LocalStudySettings
import com.example.data.StudyRepository
import com.example.data.configureAppCheck
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.localization.TrilingualStrings
import com.example.model.StudyTab
import com.example.network.LiveContentAndTasksClient
import com.example.ui.components.BotanicalGlassBackdrop
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassIconButton
import com.example.ui.screens.ActiveFocusOverlayScreen
import com.example.ui.screens.AiTutorWhiteboardModal
import com.example.ui.screens.AllowedStudyAppOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookQuizModal
import com.example.ui.screens.CalendarAutoPauseDialog
import com.example.ui.screens.FocusLockAndAppsScreen
import com.example.ui.screens.FocusStageScreen
import com.example.ui.screens.GoogleTasksPlannerScreen
import com.example.ui.screens.InSessionScheduleAndTasksModal
import com.example.ui.screens.MyForestAndStreakScreen
import com.example.ui.screens.RewardSummaryDialog
import com.example.ui.screens.StrictFocusInterventionOverlay
import com.example.ui.screens.SubjectsScreen
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.FrostedBorderLight
import com.example.ui.theme.FrostedSurfaceLight
import com.example.ui.theme.GlassShadowMint
import com.example.ui.theme.GlassShadowViolet
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StudyTimeTheme
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeViewModel
import com.example.viewmodel.attemptAutoSignIn
import com.example.viewmodel.onGoogleSignInClicked
import com.example.viewmodel.signOutFromGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST be initialized first before Firebase/AI Logic/ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            StudyTimeRootApp()
        }
    }
}

@Composable
private fun StudyTimeRootApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefsStore = remember(appContext) { LocalPreferencesStore(appContext) }
    val liveClient = remember { LiveContentAndTasksClient() }
    val quizGenerator = remember { BookQuizGenerator() }

    val settings by prefsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = LocalStudySettings())
    val activeLanguage = remember(settings.languageOverride) {
        if (settings.languageOverride == "auto") AppLanguage.detectDeviceLanguage()
        else AppLanguage.fromCode(settings.languageOverride)
    }
    val strings = remember(activeLanguage) { TrilingualStrings.forLanguage(activeLanguage) }
    val layoutDirection = if (activeLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember(settings.demoModeActive) { mutableStateOf(settings.demoModeActive) }
    var authCheckDone by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null && !settings.demoModeActive) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    authCheckDone = true
                },
                onUnauthenticated = {
                    authCheckDone = true
                },
                scope = scope
            )
        } else {
            authCheckDone = true
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides activeLanguage,
        LocalStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        StudyTimeTheme(isArabic = activeLanguage == AppLanguage.AR) {
            val signedInUser = currentUser
            when {
                !authCheckDone && signedInUser == null && !isDemoMode -> {
                    BotanicalGlassBackdrop {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BotanicalEmerald)
                        }
                    }
                }

                signedInUser != null -> {
                    val user: FirebaseUser = signedInUser
                    key(user.uid) {
                        val vm: StudyTimeViewModel = viewModel(
                            key = "vm_${user.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    StudyTimeViewModel(
                                        appContext = appContext,
                                        repository = StudyRepository(appContext),
                                        prefsStore = prefsStore,
                                        liveClient = liveClient,
                                        quizGenerator = quizGenerator,
                                        currentUserId = user.uid,
                                        initialDisplayName = user.displayName ?: "Student",
                                        initialEmail = user.email ?: "",
                                        initialPhotoUrl = user.photoUrl?.toString(),
                                        isDemoMode = false
                                    )
                                }
                            }
                        )
                        StudyTimeShell(
                            viewModel = vm,
                            onConnectGoogleFromDemo = {},
                            onSignOut = {
                                scope.launch { prefsStore.setDemoModeActive(false) }
                                isDemoMode = false
                                signOutFromGoogle(credentialManager, scope) {
                                    currentUser = null
                                }
                            }
                        )
                    }
                }

                isDemoMode -> {
                    key("demo") {
                        val vm: StudyTimeViewModel = viewModel(
                            key = "vm_demo",
                            factory = viewModelFactory {
                                initializer {
                                    StudyTimeViewModel(
                                        appContext = appContext,
                                        repository = null,
                                        prefsStore = prefsStore,
                                        liveClient = liveClient,
                                        quizGenerator = quizGenerator,
                                        currentUserId = "demo_user",
                                        initialDisplayName = "Demo Student",
                                        initialEmail = "student@studytime.demo",
                                        initialPhotoUrl = null,
                                        isDemoMode = true
                                    )
                                }
                            }
                        )
                        StudyTimeShell(
                            viewModel = vm,
                            onConnectGoogleFromDemo = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        scope.launch { prefsStore.setDemoModeActive(false) }
                                        isDemoMode = false
                                        currentUser = Firebase.auth.currentUser
                                    },
                                    onAuthError = {},
                                    scope = scope
                                )
                            },
                            onSignOut = {
                                scope.launch { prefsStore.setDemoModeActive(false) }
                                isDemoMode = false
                            }
                        )
                    }
                }

                else -> {
                    AuthScreen(
                        onGoogleAuthSuccess = {
                            scope.launch { prefsStore.setDemoModeActive(false) }
                            isDemoMode = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onDemoModeSelected = {
                            scope.launch { prefsStore.setDemoModeActive(true) }
                            isDemoMode = true
                        },
                        onLanguageSelected = { lang ->
                            scope.launch { prefsStore.setLanguageOverride(lang.code) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyTimeShell(
    viewModel: StudyTimeViewModel,
    onConnectGoogleFromDemo: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    // Tracks sub-tab inside Forest (0 = Forest, 1 = Analytics)
    var forestSubTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.activeTab) {
        if (state.activeTab == StudyTab.ANALYTICS) {
            forestSubTab = 1
        }
    }

    // Detect leaving app during active Focus session for Strict Focus Lock intervention
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgroundedDuringFocus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Show transient status or error banners via Snackbar
    LaunchedEffect(state.statusBanner, state.errorBanner) {
        val msg = state.errorBanner ?: state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanners()
        }
    }

    // Handle Back navigation cleanly inside custom tab shell
    BackHandler(enabled = state.activeTab != StudyTab.FOCUS && !state.focus.isActive) {
        viewModel.selectTab(StudyTab.FOCUS)
    }

    BackHandler(enabled = state.focus.isActive) {
        when {
            state.focus.isOledAodEnabled -> viewModel.toggleOledAod(false)
            state.focusLock.strictLockEnabled -> viewModel.triggerStrictFocusIntervention("Back Navigation")
            else -> viewModel.abandonSession()
        }
    }

    // Ultra-simple 3-tab navigation bar: Focus, Forest, Subjects
    val navItems = listOf(
        Triple(StudyTab.FOCUS, strings.navFocus, Icons.Rounded.Timer),
        Triple(StudyTab.FOREST, strings.navForest, Icons.Rounded.Forest),
        Triple(StudyTab.TASKS, strings.navSubjects, Icons.Rounded.MenuBook)
    )
    val effectiveSelectedTab = when (state.activeTab) {
        StudyTab.ANALYTICS -> StudyTab.FOREST
        StudyTab.FOCUS, StudyTab.FOREST, StudyTab.TASKS -> state.activeTab
        else -> StudyTab.FOCUS
    }

    BotanicalGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isTabletWide = maxWidth >= 700.dp

                if (isTabletWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Tablet Floating Glass Navigation Rail (3 tabs)
                        FrostedGlassNavigationRail(
                            items = navItems,
                            selectedTab = effectiveSelectedTab,
                            onSelectTab = { tab ->
                                if (tab == StudyTab.FOREST && state.activeTab == StudyTab.ANALYTICS) {
                                    forestSubTab = 0
                                }
                                viewModel.selectTab(tab)
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            StudyTimeTabContent(
                                state = state,
                                viewModel = viewModel,
                                forestSubTab = forestSubTab,
                                onChangeForestSubTab = { forestSubTab = it },
                                onConnectGoogle = onConnectGoogleFromDemo,
                                onSignOut = onSignOut,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            StudyTimeTabContent(
                                state = state,
                                viewModel = viewModel,
                                forestSubTab = forestSubTab,
                                onChangeForestSubTab = { forestSubTab = it },
                                onConnectGoogle = onConnectGoogleFromDemo,
                                onSignOut = onSignOut,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Mobile Floating Liquid-Glass 3-Tab Bottom Bar
                        FrostedBottomNavigationBar(
                            items = navItems,
                            selectedTab = effectiveSelectedTab,
                            onSelectTab = { tab ->
                                if (tab == StudyTab.FOREST && state.activeTab == StudyTab.ANALYTICS) {
                                    forestSubTab = 0
                                }
                                viewModel.selectTab(tab)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 24.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }

    // Active Focus Full-Screen Stage
    if (state.focus.isActive) {
        ActiveFocusOverlayScreen(
            state = state,
            onSwipeRevealTime = viewModel::revealTimerBySwipe,
            onTogglePinTime = viewModel::togglePinTimer,
            onTogglePause = viewModel::togglePauseSession,
            onSkipPomodoroBreak = viewModel::skipPomodoroBreak,
            onFinishEarly = viewModel::finishSessionEarly,
            onAbandon = viewModel::abandonSession,
            onToggleOledAod = viewModel::toggleOledAod,
            onRefreshScenery = viewModel::refreshNatureScenery,
            onOpenAllowedAppsSheet = {
                viewModel.abandonSession()
                viewModel.selectTab(StudyTab.LOCK)
            },
            onSimulateLeaveApp = {
                viewModel.triggerStrictFocusIntervention("Instagram Reels")
            },
            onSelectAmbientTrack = viewModel::selectAmbientTrack,
            onToggleAmbientPlayPause = viewModel::toggleAmbientPlayPause,
            onSetAmbientVolume = viewModel::setAmbientVolume,
            onOpenAiTutor = viewModel::openAiTutorWorkspace,
            onOpenScheduleDrawer = viewModel::openScheduleDrawer
        )
    }

    // In-Session AI Tutor & AI-Controlled Whiteboard Modal
    if (state.aiTutor.isVisible) {
        BackHandler { viewModel.closeAiTutorWorkspace() }
        val m = state.focus.remainingSeconds / 60
        val s = state.focus.remainingSeconds % 60
        AiTutorWhiteboardModal(
            tutor = state.aiTutor,
            subjectName = state.selectedSubject?.name ?: strings.appTitle,
            formattedRemainingTime = String.format("%02d:%02d", m, s),
            onDismiss = viewModel::closeAiTutorWorkspace,
            onSetWorkspaceMode = viewModel::setTutorWorkspaceMode,
            onAttachImageUri = viewModel::setPendingTutorImageUri,
            onSendMessage = viewModel::sendTutorMessage,
            onReplayBoard = viewModel::replayWhiteboard,
            onClearBoard = viewModel::clearWhiteboard,
            onSaveSnapshot = viewModel::saveWhiteboardSnapshot,
            onLoadSnapshot = viewModel::loadWhiteboardSnapshot
        )
    }

    // In-Session 7-Day Google Calendar & Google Tasks Drawer
    if (state.isScheduleDrawerVisible) {
        BackHandler { viewModel.closeScheduleDrawer() }
        InSessionScheduleAndTasksModal(
            state = state,
            onDismiss = viewModel::closeScheduleDrawer,
            onSyncNow = { viewModel.syncCalendarAndTasks() },
            onSaveOAuthCredentials = viewModel::saveGoogleTasksCredentials,
            onToggleTask = viewModel::toggleTaskCompleted,
            onAddTask = viewModel::addStudyTask,
            onSimulateMeetingNow = { viewModel.simulateCalendarEventNow(isStudyEvent = false) },
            onSimulateStudyEventNow = { viewModel.simulateCalendarEventNow(isStudyEvent = true) }
        )
    }

    // Liquid-Glass Smart Meeting/Class Auto-Pause Notification Modal
    if (state.calendarAutoPause.activeEvent != null) {
        BackHandler { viewModel.resumeStudyEarlyFromCalendar() }
        CalendarAutoPauseDialog(
            autoPause = state.calendarAutoPause,
            onResumeEarly = viewModel::resumeStudyEarlyFromCalendar,
            onResumeAfterEnded = viewModel::resumeStudyAfterCalendarEnded
        )
    }

    // Timed Allowed Study App Sandbox Modal (15-30 min budget)
    state.focusLock.activeAllowedApp?.let { activeApp ->
        BackHandler { viewModel.closeAllowedStudyApp() }
        AllowedStudyAppOverlay(
            app = activeApp,
            remainingSeconds = state.focusLock.allowedWindowRemainingSeconds,
            usedTotalSeconds = state.focusLock.allowedUsedTotalSeconds,
            showExtensionPrompt = state.focusLock.showExtensionPrompt,
            onExtendFiveMins = viewModel::grantFiveMinuteExtension,
            onCloseApp = viewModel::closeAllowedStudyApp
        )
    }

    // Strict Focus Lock Full-Screen Intervention Overlay ("Finish your work first!")
    if (state.focusLock.interventionVisible) {
        BackHandler { viewModel.dismissStrictFocusIntervention() }
        StrictFocusInterventionOverlay(
            blockedAttemptLabel = state.focusLock.blockedAttemptLabel,
            onReturnToStudy = viewModel::dismissStrictFocusIntervention
        )
    }

    // Book-Section Smart Quiz Modal
    state.quizState?.let { quiz ->
        BackHandler { viewModel.dismissQuiz() }
        BookQuizModal(
            quiz = quiz,
            onSelectAnswer = viewModel::selectQuizAnswer,
            onSubmit = viewModel::submitQuiz,
            onDismiss = viewModel::dismissQuiz
        )
    }

    // Reward Breakdown Celebration Dialog
    state.lastRewardSummary?.let { reward ->
        BackHandler { viewModel.dismissRewardSummary() }
        RewardSummaryDialog(
            reward = reward,
            onDismiss = viewModel::dismissRewardSummary
        )
    }
}

@Composable
private fun StudyTimeTabContent(
    state: com.example.viewmodel.StudyTimeUiState,
    viewModel: StudyTimeViewModel,
    forestSubTab: Int,
    onChangeForestSubTab: (Int) -> Unit,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state.activeTab) {
        StudyTab.FOCUS -> FocusStageScreen(
            state = state,
            onSelectSubject = viewModel::selectSubject,
            onSaveSubject = viewModel::saveSubject,
            onConfigureSession = viewModel::configureSessionSetup,
            onStartSession = viewModel::startFocusSession,
            onStartSessionWithTitle = { title -> viewModel.startFocusSession(title) },
            modifier = modifier
        )

        StudyTab.SUBJECTS -> SubjectsScreen(
            state = state,
            onSelectSubject = viewModel::selectSubject,
            onSaveSubject = viewModel::saveSubject,
            onDeleteSubject = viewModel::deleteSubject,
            onCompleteChapter = viewModel::incrementSubjectChapter,
            onTestSection = viewModel::triggerManualSectionQuiz,
            modifier = modifier
        )

        StudyTab.TASKS -> GoogleTasksPlannerScreen(
            state = state,
            onAddTask = viewModel::addStudyTask,
            onToggleTask = viewModel::toggleTaskCompleted,
            onDeleteTask = viewModel::deleteTask,
            onSyncNow = { viewModel.syncWithGoogleTasks() },
            onSaveGoogleCredentials = viewModel::saveGoogleTasksCredentials,
            onCompleteChapter = viewModel::incrementSubjectChapter,
            onSetSubjectDueDate = viewModel::setSubjectDueDate,
            onSyncCalendarAndTasks = { viewModel.syncCalendarAndTasks() },
            onSaveSubject = viewModel::saveSubject,
            onLaunchAiExam = viewModel::triggerAiExamForSubject,
            onSyncSubjectsToGoogleTasks = viewModel::syncSubjectsToGoogleTasks,
            onOpenFocusForSubject = { subj ->
                viewModel.selectSubject(subj.id)
                viewModel.selectTab(StudyTab.FOCUS)
            },
            onAskSubjectAi = viewModel::askAnalyticsAi,
            modifier = modifier
        )

        StudyTab.FOREST, StudyTab.ANALYTICS -> MyForestAndStreakScreen(
            state = state,
            onUpdateDailyGoal = viewModel::updateDailyGoal,
            selectedSubTab = forestSubTab,
            onSelectSubTab = onChangeForestSubTab,
            onAskAnalyticsAi = viewModel::askAnalyticsAi,
            onOpenSubjects = { viewModel.selectTab(StudyTab.SUBJECTS) },
            onOpenLock = { viewModel.selectTab(StudyTab.LOCK) },
            onSelectLanguage = viewModel::setLanguage,
            onConnectGoogle = onConnectGoogle,
            onSignOut = onSignOut,
            modifier = modifier
        )

        StudyTab.LOCK -> FocusLockAndAppsScreen(
            state = state,
            onToggleStrictLock = viewModel::setStrictLockEnabled,
            onToggleWhitelistedApp = viewModel::toggleWhitelistedApp,
            onOpenAllowedApp = viewModel::openAllowedStudyApp,
            onAttemptBlockedApp = { name -> viewModel.triggerStrictFocusIntervention(name) },
            onResetCooldown = viewModel::resetAllowedCooldownForPreview,
            modifier = modifier
        )
    }
}

@Composable
private fun FrostedGlassNavigationRail(
    items: List<Triple<StudyTab, String, ImageVector>>,
    selectedTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .width(86.dp)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = GlassShadowViolet,
                spotColor = GlassShadowMint
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x88FFFFFF),
                        Color(0x52FFFFFF),
                        Color(0x66FFFFFF)
                    )
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White, FrostedBorderLight, Color.White.copy(alpha = 0.5f))
                ),
                shape = shape
            )
            .padding(vertical = 18.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { (tab, label, icon) ->
                val selected = tab == selectedTab
                val itemShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(itemShape)
                        .background(
                            if (selected) {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.88f),
                                        MintDew.copy(alpha = 0.68f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (selected) {
                                Modifier.border(1.dp, Color.White, itemShape)
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) BotanicalEmerald else MutedSlate,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = if (selected) DeepForestGreen else MutedSlate,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FrostedBottomNavigationBar(
    items: List<Triple<StudyTab, String, ImageVector>>,
    selectedTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = GlassShadowViolet,
                spotColor = GlassShadowMint
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0x99FFFFFF),
                        Color(0x5EFFFFFF),
                        Color(0x78FFFFFF)
                    )
                )
            )
            .border(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color(0x88F9A8D4),
                        Color.White.copy(alpha = 0.56f)
                    )
                ),
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, label, icon) ->
                val selected = tab == selectedTab
                val itemShape = RoundedCornerShape(24.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(itemShape)
                        .background(
                            if (selected) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.92f),
                                        MintDew.copy(alpha = 0.68f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.96f),
                                    shape = itemShape
                                )
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) BotanicalEmerald else MutedSlate,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = if (selected) DeepForestGreen else MutedSlate,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


