package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AnalyticsCoachOutcome
import com.example.ai.BookQuizGenerator
import com.example.ai.ChapterMatchOutcome
import com.example.ai.QuizGenerationOutcome
import com.example.ai.SocraticTutorEngine
import com.example.ai.StudyAiCoachAndChapterEngine
import com.example.ai.TutorTurnOutcome
import com.example.audio.AmbientSoundPlayer
import com.example.data.LocalPreferencesStore
import com.example.data.LocalStudySettings
import com.example.data.StudyRepository
import com.example.localization.AppLanguage
import com.example.model.AiTutorUiState
import com.example.model.AllowedStudyApp
import com.example.model.AmbientTrack
import com.example.model.BookQuizState
import com.example.model.CalendarAutoPauseState
import com.example.model.CalendarClassificationEngine
import com.example.model.CalendarEventCategory
import com.example.model.CalendarEventItem
import com.example.model.CompletionKind
import com.example.model.GoogleTasksConfig
import com.example.model.MotivationalQuote
import com.example.model.PomodoroPhase
import com.example.model.RewardBreakdown
import com.example.model.RewardsEngine
import com.example.model.SampleData
import com.example.model.StudyMode
import com.example.model.StudySessionDoc
import com.example.model.StudyTab
import com.example.model.StudyTaskDoc
import com.example.model.SubjectDoc
import com.example.model.TutorMessage
import com.example.model.TutorRole
import com.example.model.TutorWorkspaceMode
import com.example.model.UserProfileDoc
import com.example.model.WhiteboardSnapshot
import com.example.model.todayIsoDate
import com.example.network.LiveContentAndTasksClient
import com.example.network.LiveNatureWallpapers
import com.example.ui.components.TreeGrowthTier
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudyTimeVM"
private const val MAX_ALLOWED_APP_CAP_SECONDS = 30 * 60 // 30 minutes hard cap
private const val INITIAL_ALLOWED_WINDOW_SECONDS = 15 * 60 // 15 minutes initial access
private const val EXTENSION_STEP_SECONDS = 5 * 60 // +5 mins extension
private const val COOLDOWN_DURATION_MS = 30 * 60 * 1000L // 30 mins pure study cooldown

data class ActiveSessionUiState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val sessionTitle: String = "",
    val studyMode: StudyMode = StudyMode.POMODORO,
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.STUDY,
    val plannedMinutes: Int = 25,
    val pomodoroStudyMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val targetPomodoroCycles: Int = 2,
    val completedPomodoroCycles: Int = 0,
    val remainingSeconds: Int = 25 * 60,
    val elapsedStudySeconds: Int = 0,
    val isTimeRevealed: Boolean = false,
    val isTimePinned: Boolean = false,
    val isOledAodEnabled: Boolean = false,
    val selectedAmbientTrack: AmbientTrack = AmbientTrack.RAIN,
    val isAmbientPlaying: Boolean = false,
    val ambientVolume: Float = 0.55f,
    val wallpaperStep: Int = 0,
    val wallpaperUrl: String = LiveNatureWallpapers.nextNatureWallpaperUrl(0),
    val currentQuote: MotivationalQuote = MotivationalQuote(
        text = "Deep focus for twenty-five minutes beats three distracted hours.",
        author = "Study Time"
    )
)

data class FocusLockUiState(
    val strictLockEnabled: Boolean = true,
    val interventionVisible: Boolean = false,
    val blockedAttemptLabel: String = "",
    val activeAllowedApp: AllowedStudyApp? = null,
    val allowedWindowRemainingSeconds: Int = 0,
    val allowedUsedTotalSeconds: Int = 0,
    val showExtensionPrompt: Boolean = false,
    val cooldownRemainingSeconds: Int = 0
)

data class AnalyticsAiUiState(
    val isLoading: Boolean = false,
    val lastQuestion: String = "",
    val replyText: String = "",
    val errorMessage: String? = null
)

data class StudyTimeUiState(
    val isDemoMode: Boolean = false,
    val currentUserId: String = "",
    val activeTab: StudyTab = StudyTab.FOCUS,
    val language: AppLanguage = AppLanguage.detectDeviceLanguage(),
    val profile: UserProfileDoc = UserProfileDoc(),
    val subjects: List<SubjectDoc> = emptyList(),
    val selectedSubjectId: String = "",
    val sessions: List<StudySessionDoc> = emptyList(),
    val tasks: List<StudyTaskDoc> = emptyList(),
    val focus: ActiveSessionUiState = ActiveSessionUiState(),
    val focusLock: FocusLockUiState = FocusLockUiState(),
    val whitelistedAppIds: Set<String> = setOf("calculator", "pdf_reader", "dictionary", "notes"),
    val googleTasksConfig: GoogleTasksConfig = GoogleTasksConfig(),
    val isSyncingTasks: Boolean = false,
    val lastRewardSummary: RewardBreakdown? = null,
    val quizState: BookQuizState? = null,
    val aiTutor: AiTutorUiState = AiTutorUiState(),
    val analyticsAi: AnalyticsAiUiState = AnalyticsAiUiState(),
    val calendarEvents: List<CalendarEventItem> = CalendarClassificationEngine.demoSevenDaySchedule(),
    val isScheduleDrawerVisible: Boolean = false,
    val calendarAutoPause: CalendarAutoPauseState = CalendarAutoPauseState(),
    val subjectDueDates: Map<String, String> = emptyMap(),
    val subjectExamSteps: Map<String, Set<Int>> = emptyMap(),
    val completedChapterIndices: Map<String, Set<Int>> = emptyMap(),
    val statusBanner: String? = null,
    val errorBanner: String? = null
) {
    val selectedSubject: SubjectDoc?
        get() = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.firstOrNull()
}

class StudyTimeViewModel(
    private val appContext: Context,
    private val repository: StudyRepository?,
    private val prefsStore: LocalPreferencesStore,
    private val liveClient: LiveContentAndTasksClient,
    private val quizGenerator: BookQuizGenerator,
    private val tutorEngine: SocraticTutorEngine = SocraticTutorEngine(),
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialPhotoUrl: String?,
    private val isDemoMode: Boolean
) : ViewModel() {

    private val _localDemoProfile = MutableStateFlow(
        UserProfileDoc(
            id = "demo_user",
            userId = "demo_user",
            displayName = initialDisplayName.ifBlank { "Demo Student" },
            email = initialEmail.ifBlank { "student@studytime.demo" },
            photoUrl = initialPhotoUrl,
            totalPoints = 251L,
            currentStreak = 3L,
            bestStreak = 7L,
            dailyGoalMinutes = 60L,
            todayMinutes = 45L,
            lastStudyDate = todayIsoDate()
        )
    )
    private val _localDemoSubjects = MutableStateFlow(SampleData.starterSubjects("demo_user"))
    private val _localDemoSessions = MutableStateFlow(SampleData.starterSessions("demo_user"))
    private val _localDemoTasks = MutableStateFlow(SampleData.starterTasks("demo_user"))

    private val _uiControl = MutableStateFlow(
        StudyTimeUiState(
            isDemoMode = isDemoMode,
            currentUserId = currentUserId,
            language = AppLanguage.detectDeviceLanguage()
        )
    )

    private var timerJob: Job? = null
    private var quoteJob: Job? = null
    private var revealerJob: Job? = null
    private var allowedAppJob: Job? = null
    private var quoteTickIndex = 0
    private var pendingExamSubjectId: String? = null
    private var pendingExamStep: Int? = null
    private val ambientPlayer = AmbientSoundPlayer(viewModelScope)
    private val tutorConversationHistory = mutableListOf<Content>()
    private val studyAiEngine = StudyAiCoachAndChapterEngine()
    private val analyticsAiHistory = mutableListOf<Content>()

    private val settingsState: StateFlow<LocalStudySettings> = prefsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalStudySettings())

    val uiState: StateFlow<StudyTimeUiState> = buildUiStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = _uiControl.value
        )

    init {
        if (!isDemoMode && repository != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val seedResult = repository.ensureUserSeeded(
                    userId = currentUserId,
                    displayName = initialDisplayName,
                    email = initialEmail,
                    photoUrl = initialPhotoUrl
                )
                seedResult.onFailure { err ->
                    _uiControl.update { it.copy(errorBanner = err.localizedMessage ?: "Cloud sync warning") }
                }
            }
        }
        viewModelScope.launch {
            settingsState.collect { settings ->
                val resolvedLang = if (settings.languageOverride == "auto") {
                    AppLanguage.detectDeviceLanguage()
                } else {
                    AppLanguage.fromCode(settings.languageOverride)
                }
                val now = System.currentTimeMillis()
                val cooldownSecs = ((settings.cooldownUntilEpochMs - now) / 1000L).coerceAtLeast(0L).toInt()
                _uiControl.update { state ->
                    state.copy(
                        language = resolvedLang,
                        whitelistedAppIds = settings.whitelistedAppIds,
                        googleTasksConfig = state.googleTasksConfig.copy(
                            clientId = settings.googleClientId,
                            accessToken = settings.googleAccessToken,
                            taskListId = settings.googleTaskListId,
                            isConnected = settings.googleAccessToken.isNotBlank()
                        ),
                        focusLock = state.focusLock.copy(
                            strictLockEnabled = settings.strictLockEnabled,
                            allowedUsedTotalSeconds = settings.allowedUsedSecondsToday,
                            cooldownRemainingSeconds = cooldownSecs
                        ),
                        subjectDueDates = settings.subjectDueDates,
                        subjectExamSteps = settings.subjectExamSteps,
                        completedChapterIndices = settings.completedChapterIndices
                    )
                }
            }
        }
        refreshQuoteOnce()
    }

    private fun buildUiStateFlow() = if (isDemoMode || repository == null || currentUserId.isBlank()) {
        combine(
            _uiControl,
            _localDemoProfile,
            _localDemoSubjects,
            _localDemoSessions,
            _localDemoTasks
        ) { ctrl, profile, subjects, sessions, tasks ->
            val selectedId = ctrl.selectedSubjectId.ifBlank { subjects.firstOrNull()?.id.orEmpty() }
            ctrl.copy(
                profile = profile,
                subjects = subjects,
                selectedSubjectId = selectedId,
                sessions = sessions,
                tasks = tasks
            )
        }
    } else {
        val profileFlow = repository.observeProfile(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Profile observe error", root)
                _uiControl.update { it.copy(errorBanner = root.message ?: "Failed to load profile") }
            }

        val subjectsFlow = repository.observeSubjects(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Subjects observe error", root)
                _uiControl.update { it.copy(errorBanner = root.message ?: "Failed to load subjects") }
            }

        val sessionsFlow = repository.observeSessions(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Sessions observe error", root)
                _uiControl.update { it.copy(errorBanner = root.message ?: "Failed to load forest") }
            }

        val tasksFlow = repository.observeTasks(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Tasks observe error", root)
                _uiControl.update { it.copy(errorBanner = root.message ?: "Failed to load tasks") }
            }

        combine(
            _uiControl,
            profileFlow,
            subjectsFlow,
            sessionsFlow,
            tasksFlow
        ) { ctrl, profile, subjects, sessions, tasks ->
            val selectedId = ctrl.selectedSubjectId.ifBlank { subjects.firstOrNull()?.id.orEmpty() }
            ctrl.copy(
                profile = profile ?: ctrl.profile,
                subjects = subjects,
                selectedSubjectId = selectedId,
                sessions = sessions,
                tasks = tasks
            )
        }
    }

    fun selectTab(tab: StudyTab) {
        _uiControl.update { it.copy(activeTab = tab) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsStore.setLanguageOverride(language.code)
        }
        _uiControl.update { it.copy(language = language) }
        refreshQuoteOnce()
    }

    fun selectSubject(subjectId: String) {
        _uiControl.update { it.copy(selectedSubjectId = subjectId) }
    }

    fun clearBanners() {
        _uiControl.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun dismissRewardSummary() {
        _uiControl.update { it.copy(lastRewardSummary = null) }
    }

    // -----------------------------------------------------------------------
    // Focus Timer & Pomodoro (25/5) + Live Wallpaper + Live Quotes + AOD
    // -----------------------------------------------------------------------

    fun configureSessionSetup(
        mode: StudyMode,
        customMinutes: Int,
        pomodoroCycles: Int,
        pomodoroStudyMinutes: Int = _uiControl.value.focus.pomodoroStudyMinutes,
        pomodoroBreakMinutes: Int = _uiControl.value.focus.pomodoroBreakMinutes
    ) {
        if (_uiControl.value.focus.isActive) return
        val safeStudy = pomodoroStudyMinutes.coerceIn(15, 90)
        val safeBreak = pomodoroBreakMinutes.coerceIn(2, 30)
        val mins = if (mode == StudyMode.POMODORO) safeStudy else customMinutes.coerceIn(15, 180)
        _uiControl.update { state ->
            state.copy(
                focus = state.focus.copy(
                    studyMode = mode,
                    plannedMinutes = mins,
                    pomodoroStudyMinutes = safeStudy,
                    pomodoroBreakMinutes = safeBreak,
                    targetPomodoroCycles = pomodoroCycles.coerceIn(1, 6),
                    remainingSeconds = mins * 60,
                    pomodoroPhase = PomodoroPhase.STUDY,
                    completedPomodoroCycles = 0,
                    elapsedStudySeconds = 0
                )
            )
        }
    }

    fun startFocusSession(sessionTitle: String = "") {
        val snapshot = uiState.value
        val focus = snapshot.focus
        val cleanTitle = sessionTitle.trim()
        val plannedSeconds = focus.plannedMinutes * 60
        val now = System.currentTimeMillis()
        val endMs = now + plannedSeconds * 1000L
        val subjectName = snapshot.selectedSubject?.name?.takeIf { it.isNotBlank() } ?: "Study Time"
        val focusEventId = "focus_$now"
        val focusEventTitle = if (cleanTitle.isNotBlank()) {
            "Focus: $cleanTitle (${focus.plannedMinutes}m)"
        } else {
            "Focus: $subjectName (${focus.plannedMinutes}m)"
        }
        val focusEventDesc = "Busy — Study Time focus session"
        // Use STUDY_IGNORED locally so auto-pause never pauses the user's own focus block
        val localFocusEvent = CalendarEventItem(
            id = focusEventId,
            title = focusEventTitle,
            description = focusEventDesc,
            startEpochMs = now,
            endEpochMs = endMs,
            dayOffset = 0,
            category = CalendarEventCategory.STUDY_IGNORED,
            isLiveGoogleCalendar = false
        )

        _uiControl.update { state ->
            state.copy(
                focus = state.focus.copy(
                    isActive = true,
                    isPaused = false,
                    sessionTitle = cleanTitle,
                    pomodoroPhase = PomodoroPhase.STUDY,
                    remainingSeconds = plannedSeconds,
                    elapsedStudySeconds = 0,
                    completedPomodoroCycles = 0,
                    isTimeRevealed = false,
                    isTimePinned = false,
                    isOledAodEnabled = false
                ),
                calendarEvents = listOf(localFocusEvent) + state.calendarEvents,
                statusBanner = com.example.localization.TrilingualStrings
                    .forLanguage(state.language).focusEventSyncedBanner
            )
        }

        val accessToken = snapshot.googleTasksConfig.accessToken
        if (accessToken.isNotBlank()) {
            viewModelScope.launch {
                liveClient.createCalendarFocusEvent(
                    accessToken = accessToken,
                    title = focusEventTitle,
                    description = focusEventDesc,
                    startEpochMs = now,
                    endEpochMs = endMs,
                    colorId = "10" // Basil Emerald accent
                ).onSuccess { remoteEvent ->
                    _uiControl.update { state ->
                        state.copy(
                            calendarEvents = state.calendarEvents.map { ev ->
                                if (ev.id == focusEventId) remoteEvent.copy(category = CalendarEventCategory.STUDY_IGNORED)
                                else ev
                            }
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Google Calendar focus event sync failed: ${err.message}")
                }
            }
        }

        startTicker()
        startAutoRotatingQuotes()
    }

    fun togglePauseSession() {
        val currentlyPaused = _uiControl.value.focus.isPaused
        _uiControl.update { it.copy(focus = it.focus.copy(isPaused = !currentlyPaused)) }
    }

    fun abandonSession() {
        stopSessionTimers()
        val planned = _uiControl.value.focus.plannedMinutes
        _uiControl.update { state ->
            state.copy(
                focus = state.focus.copy(
                    isActive = false,
                    isPaused = false,
                    remainingSeconds = planned * 60,
                    elapsedStudySeconds = 0,
                    isOledAodEnabled = false
                ),
                focusLock = state.focusLock.copy(
                    interventionVisible = false,
                    activeAllowedApp = null
                )
            )
        }
    }

    fun revealTimerBySwipe() {
        _uiControl.update { it.copy(focus = it.focus.copy(isTimeRevealed = true)) }
        revealerJob?.cancel()
        revealerJob = viewModelScope.launch {
            delay(6000L)
            if (!_uiControl.value.focus.isTimePinned) {
                _uiControl.update { it.copy(focus = it.focus.copy(isTimeRevealed = false)) }
            }
        }
    }

    fun togglePinTimer() {
        val newPin = !_uiControl.value.focus.isTimePinned
        _uiControl.update {
            it.copy(
                focus = it.focus.copy(
                    isTimePinned = newPin,
                    isTimeRevealed = if (newPin) true else it.focus.isTimeRevealed
                )
            )
        }
    }

    fun toggleOledAod(enabled: Boolean) {
        _uiControl.update { it.copy(focus = it.focus.copy(isOledAodEnabled = enabled)) }
    }

    fun refreshNatureScenery() {
        val nextStep = _uiControl.value.focus.wallpaperStep + 1
        _uiControl.update {
            it.copy(
                focus = it.focus.copy(
                    wallpaperStep = nextStep,
                    wallpaperUrl = LiveNatureWallpapers.nextNatureWallpaperUrl(nextStep)
                )
            )
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                evaluateCalendarAutoPauseTick(System.currentTimeMillis())
                val state = _uiControl.value
                val focus = state.focus
                if (!focus.isActive) break
                if (focus.isPaused) continue

                if (focus.remainingSeconds > 1) {
                    val addStudySec = if (focus.pomodoroPhase == PomodoroPhase.STUDY) 1 else 0
                    _uiControl.update { s ->
                        s.copy(
                            focus = s.focus.copy(
                                remainingSeconds = s.focus.remainingSeconds - 1,
                                elapsedStudySeconds = s.focus.elapsedStudySeconds + addStudySec
                            )
                        )
                    }
                } else {
                    handlePhaseOrSessionCompleted()
                }
            }
        }
    }

    private fun handlePhaseOrSessionCompleted() {
        val focus = _uiControl.value.focus
        if (focus.studyMode == StudyMode.POMODORO) {
            if (focus.pomodoroPhase == PomodoroPhase.STUDY) {
                val nextCompleted = focus.completedPomodoroCycles + 1
                if (nextCompleted >= focus.targetPomodoroCycles) {
                    completeStudySession(isEarlyFinish = false)
                } else {
                    // Transition automatically to configured Pomodoro Break
                    _uiControl.update { s ->
                        s.copy(
                            focus = s.focus.copy(
                                pomodoroPhase = PomodoroPhase.BREAK,
                                completedPomodoroCycles = nextCompleted,
                                remainingSeconds = focus.pomodoroBreakMinutes * 60
                            )
                        )
                    }
                }
            } else {
                // Transition from Break back to Pomodoro Study cycle
                _uiControl.update { s ->
                    s.copy(
                        focus = s.focus.copy(
                            pomodoroPhase = PomodoroPhase.STUDY,
                            remainingSeconds = focus.pomodoroStudyMinutes * 60
                        )
                    )
                }
            }
        } else {
            completeStudySession(isEarlyFinish = false)
        }
    }

    fun skipPomodoroBreak() {
        val focus = _uiControl.value.focus
        if (!focus.isActive || focus.studyMode != StudyMode.POMODORO || focus.pomodoroPhase != PomodoroPhase.BREAK) return
        _uiControl.update { s ->
            s.copy(
                focus = s.focus.copy(
                    pomodoroPhase = PomodoroPhase.STUDY,
                    remainingSeconds = focus.pomodoroStudyMinutes * 60
                )
            )
        }
    }

    fun selectAmbientTrack(track: AmbientTrack) {
        val focus = _uiControl.value.focus
        if (track == AmbientTrack.NONE) {
            ambientPlayer.stop()
            _uiControl.update {
                it.copy(focus = it.focus.copy(selectedAmbientTrack = AmbientTrack.NONE, isAmbientPlaying = false))
            }
            return
        }
        val shouldPlay = if (focus.selectedAmbientTrack == track) !focus.isAmbientPlaying else true
        if (shouldPlay) {
            ambientPlayer.start(track, focus.ambientVolume)
        } else {
            ambientPlayer.stop()
        }
        _uiControl.update {
            it.copy(
                focus = it.focus.copy(
                    selectedAmbientTrack = track,
                    isAmbientPlaying = shouldPlay
                )
            )
        }
    }

    fun toggleAmbientPlayPause() {
        val focus = _uiControl.value.focus
        val track = if (focus.selectedAmbientTrack == AmbientTrack.NONE) AmbientTrack.RAIN else focus.selectedAmbientTrack
        val nextPlaying = !focus.isAmbientPlaying
        if (nextPlaying) {
            ambientPlayer.start(track, focus.ambientVolume)
        } else {
            ambientPlayer.stop()
        }
        _uiControl.update {
            it.copy(
                focus = it.focus.copy(
                    selectedAmbientTrack = track,
                    isAmbientPlaying = nextPlaying
                )
            )
        }
    }

    fun setAmbientVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        ambientPlayer.setVolume(clamped)
        _uiControl.update {
            it.copy(focus = it.focus.copy(ambientVolume = clamped))
        }
    }

    fun finishSessionEarly() {
        completeStudySession(isEarlyFinish = true)
    }

    private fun completeStudySession(isEarlyFinish: Boolean) {
        val snapshot = uiState.value
        val focus = snapshot.focus
        stopSessionTimers()

        val subject = snapshot.selectedSubject ?: SubjectDoc(
            id = "sub_general",
            userId = currentUserId,
            name = "General Study",
            colorHex = 0xFF10B981L
        )

        val totalPlannedMinutes = if (focus.studyMode == StudyMode.POMODORO) {
            focus.plannedMinutes * focus.targetPomodoroCycles
        } else {
            focus.plannedMinutes
        }

        val focusedMinutes = if (!isEarlyFinish) {
            totalPlannedMinutes
        } else {
            ((focus.elapsedStudySeconds + 59) / 60).coerceAtLeast(1)
        }

        val cyclesCompleted = if (focus.studyMode == StudyMode.POMODORO) {
            if (!isEarlyFinish) focus.targetPomodoroCycles else focus.completedPomodoroCycles.coerceAtLeast(1)
        } else 0

        val reward = RewardsEngine.calculate(
            focusedMinutes = focusedMinutes,
            plannedMinutes = totalPlannedMinutes,
            pomodoroCyclesCompleted = cyclesCompleted,
            currentStreakDays = snapshot.profile.currentStreak,
            quizPassed = false
        )

        _uiControl.update { state ->
            state.copy(
                focus = state.focus.copy(
                    isActive = false,
                    isPaused = false,
                    isOledAodEnabled = false,
                    remainingSeconds = focus.plannedMinutes * 60,
                    elapsedStudySeconds = 0
                ),
                focusLock = state.focusLock.copy(
                    interventionVisible = false,
                    activeAllowedApp = null
                )
            )
        }

        viewModelScope.launch {
            val savedSessionId = persistSessionAndStreak(
                subject = subject,
                plannedMinutes = totalPlannedMinutes,
                reward = reward,
                cyclesCompleted = cyclesCompleted,
                sessionTitle = focus.sessionTitle
            )

            // Ask Gemini AI to automatically infer & check off completed chapters from session title/notes
            if (focus.sessionTitle.isNotBlank() || subject.currentChapterTitle.isNotBlank()) {
                when (
                    val matchOutcome = studyAiEngine.analyzeCompletedSessionForChapters(
                        sessionTitle = focus.sessionTitle,
                        selectedSubject = snapshot.selectedSubject,
                        chapterNote = subject.currentChapterTitle,
                        focusedMinutes = reward.focusedMinutes,
                        subjects = snapshot.subjects,
                        completedChapterIndices = snapshot.completedChapterIndices,
                        language = snapshot.language
                    )
                ) {
                    is ChapterMatchOutcome.Matched -> {
                        val m = matchOutcome.match
                        prefsStore.markChapterCompleted(m.subjectId, m.chapterNumber)
                        val targetSubj = snapshot.subjects.firstOrNull { it.id == m.subjectId }
                        if (targetSubj != null) {
                            val updatedSet = snapshot.completedChapterIndices[m.subjectId].orEmpty() + m.chapterNumber
                            val newDoneCount = maxOf(targetSubj.completedChapters, updatedSet.size.toLong())
                                .coerceAtMost(targetSubj.totalChapters)
                            saveSubject(
                                targetSubj.copy(
                                    completedChapters = newDoneCount,
                                    currentChapterIndex = (m.chapterNumber + 1L).coerceAtMost(targetSubj.totalChapters)
                                )
                            )
                        }
                        _uiControl.update {
                            it.copy(
                                statusBanner = "AI checked off ${m.subjectName} · Chapter ${m.chapterNumber}!"
                            )
                        }
                    }

                    is ChapterMatchOutcome.Error -> {
                        Log.w(TAG, "AI chapter auto-check warning: ${matchOutcome.message}")
                    }

                    ChapterMatchOutcome.NoMatch -> Unit
                }
            }

            if (reward.unlocksQuiz) {
                launchBookSectionQuiz(
                    sessionId = savedSessionId,
                    subject = subject,
                    baseReward = reward
                )
            } else {
                _uiControl.update { it.copy(lastRewardSummary = reward) }
            }
        }
    }

    fun askAnalyticsAi(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isBlank() || _uiControl.value.analyticsAi.isLoading) return
        val snapshot = uiState.value

        _uiControl.update {
            it.copy(
                analyticsAi = it.analyticsAi.copy(
                    isLoading = true,
                    lastQuestion = question,
                    replyText = "",
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            when (
                val outcome = studyAiEngine.askProgressCoachStream(
                    question = question,
                    profile = snapshot.profile,
                    subjects = snapshot.subjects,
                    sessions = snapshot.sessions,
                    tasks = snapshot.tasks,
                    completedChapterIndices = snapshot.completedChapterIndices,
                    examPassedMap = snapshot.subjectExamSteps,
                    language = snapshot.language,
                    history = analyticsAiHistory.toList(),
                    onStreamingText = { partial ->
                        _uiControl.update { s ->
                            s.copy(
                                analyticsAi = s.analyticsAi.copy(
                                    isLoading = false,
                                    replyText = partial
                                )
                            )
                        }
                    }
                )
            ) {
                is AnalyticsCoachOutcome.Success -> {
                    analyticsAiHistory.add(content("user") { text(question) })
                    analyticsAiHistory.add(content("model") { text(outcome.reply) })
                    _uiControl.update { s ->
                        s.copy(
                            analyticsAi = s.analyticsAi.copy(
                                isLoading = false,
                                replyText = outcome.reply,
                                errorMessage = null
                            )
                        )
                    }
                }

                is AnalyticsCoachOutcome.Error -> {
                    _uiControl.update { s ->
                        s.copy(
                            analyticsAi = s.analyticsAi.copy(
                                isLoading = false,
                                errorMessage = outcome.message
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun persistSessionAndStreak(
        subject: SubjectDoc,
        plannedMinutes: Int,
        reward: RewardBreakdown,
        cyclesCompleted: Int,
        sessionTitle: String = ""
    ): String {
        val today = todayIsoDate()
        val currentProfile = uiState.value.profile
        val newTodayMins = currentProfile.todayMinutes + reward.focusedMinutes.toLong()
        val goalMetToday = newTodayMins >= currentProfile.dailyGoalMinutes
        val newStreak = if (goalMetToday && currentProfile.lastStudyDate != today) {
            currentProfile.currentStreak + 1L
        } else if (currentProfile.currentStreak == 0L && reward.focusedMinutes > 0) {
            1L
        } else {
            currentProfile.currentStreak
        }
        val newBest = maxOf(currentProfile.bestStreak, newStreak)
        val newTotalPoints = currentProfile.totalPoints + reward.totalPoints.toLong()

        val sessionDoc = StudySessionDoc(
            id = if (isDemoMode) "demo_sess_${System.currentTimeMillis()}" else "",
            userId = currentUserId,
            subjectId = subject.id,
            subjectName = subject.name,
            subjectColorHex = subject.colorHex,
            chapterTitle = sessionTitle.ifBlank {
                subject.currentChapterTitle.ifBlank { "Chapter ${subject.currentChapterIndex}" }
            },
            bookRangeLabel = subject.bookRangeLabel,
            plannedMinutes = plannedMinutes.toLong(),
            focusedMinutes = reward.focusedMinutes.toLong(),
            pointsEarned = reward.totalPoints.toLong(),
            treeTier = reward.treeTier.name,
            completionKind = reward.completionKind.name,
            quizPassed = false,
            quizScorePercent = 0L,
            pomodoroCycles = cyclesCompleted.toLong(),
            studyDate = today
        )

        if (isDemoMode || repository == null) {
            _localDemoSessions.update { listOf(sessionDoc) + it }
            _localDemoProfile.update {
                it.copy(
                    totalPoints = newTotalPoints,
                    currentStreak = newStreak,
                    bestStreak = newBest,
                    todayMinutes = newTodayMins,
                    lastStudyDate = today
                )
            }
            return sessionDoc.id
        }

        val sessionRes = repository.createStudySession(sessionDoc)
        repository.updateProfileStats(
            totalPoints = newTotalPoints,
            currentStreak = newStreak,
            bestStreak = newBest,
            todayMinutes = newTodayMins,
            dailyGoalMinutes = currentProfile.dailyGoalMinutes,
            lastStudyDate = today
        )
        return sessionRes.getOrElse { "" }
    }

    private fun startAutoRotatingQuotes() {
        quoteJob?.cancel()
        quoteJob = viewModelScope.launch {
            while (true) {
                refreshQuoteOnce()
                delay(26_000L)
                if (!_uiControl.value.focus.isActive) break
            }
        }
    }

    fun refreshQuoteOnce() {
        val lang = _uiControl.value.language
        val idx = quoteTickIndex++
        viewModelScope.launch {
            val quote = liveClient.fetchMotivationalQuote(lang, idx)
            _uiControl.update { it.copy(focus = it.focus.copy(currentQuote = quote)) }
        }
    }

    private fun stopSessionTimers() {
        timerJob?.cancel()
        quoteJob?.cancel()
        revealerJob?.cancel()
        allowedAppJob?.cancel()
    }

    // -----------------------------------------------------------------------
    // Book-Range Smart Quiz ("Test Me") & Early-Finish Verification
    // -----------------------------------------------------------------------

    fun triggerManualSectionQuiz() {
        val subject = uiState.value.selectedSubject ?: return
        pendingExamSubjectId = subject.id
        pendingExamStep = 1
        launchBookSectionQuiz(sessionId = null, subject = subject, baseReward = null)
    }

    fun triggerAiExamForSubject(subject: SubjectDoc, examStep: Int = 1) {
        pendingExamSubjectId = subject.id
        pendingExamStep = 1
        _uiControl.update { it.copy(selectedSubjectId = subject.id) }
        launchBookSectionQuiz(sessionId = null, subject = subject, baseReward = null)
    }

    private fun launchBookSectionQuiz(
        sessionId: String?,
        subject: SubjectDoc,
        baseReward: RewardBreakdown?
    ) {
        val sectionLabel = buildString {
            if (subject.currentChapterTitle.isNotBlank()) append(subject.currentChapterTitle)
            if (subject.bookRangeLabel.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(subject.bookRangeLabel)
            }
        }.ifBlank { "Selected Section" }

        val quizLang = AppLanguage.fromCode(subject.languageTag).let {
            // Match app language unless subject explicitly specifies Arabic/French content
            if (subject.languageTag in listOf("ar", "fr", "en")) AppLanguage.fromCode(subject.languageTag)
            else _uiControl.value.language
        }

        _uiControl.update {
            it.copy(
                quizState = BookQuizState(
                    sessionId = sessionId,
                    subjectName = subject.name,
                    sectionLabel = sectionLabel,
                    baseReward = baseReward,
                    isLoading = true
                )
            )
        }

        viewModelScope.launch {
            when (
                val outcome = quizGenerator.generateSectionQuiz(
                    subjectName = subject.name,
                    sectionRange = sectionLabel,
                    bookExcerpt = subject.bookContent,
                    language = quizLang
                )
            ) {
                is QuizGenerationOutcome.Success -> {
                    _uiControl.update { state ->
                        state.copy(
                            quizState = state.quizState?.copy(
                                isLoading = false,
                                questions = outcome.questions,
                                errorNotice = outcome.warning
                            )
                        )
                    }
                }

                is QuizGenerationOutcome.Error -> {
                    _uiControl.update { state ->
                        state.copy(
                            quizState = state.quizState?.copy(
                                isLoading = false,
                                questions = outcome.fallbackQuestions,
                                errorNotice = outcome.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectQuizAnswer(questionId: String, optionIndex: Int) {
        _uiControl.update { state ->
            val current = state.quizState ?: return@update state
            if (current.submitted) return@update state
            state.copy(
                quizState = current.copy(
                    selectedAnswers = current.selectedAnswers + (questionId to optionIndex)
                )
            )
        }
    }

    fun submitQuiz() {
        val currentQuiz = _uiControl.value.quizState ?: return
        if (currentQuiz.questions.isEmpty() || currentQuiz.submitted) return

        val correctCount = currentQuiz.questions.count { q ->
            currentQuiz.selectedAnswers[q.id] == q.correctIndex
        }
        val scorePercent = ((correctCount * 100f) / currentQuiz.questions.size).toInt()
        val passed = scorePercent >= 70

        val baseReward = currentQuiz.baseReward
        val upgradedReward = if (baseReward != null && passed) {
            val profile = uiState.value.profile
            RewardsEngine.calculate(
                focusedMinutes = baseReward.focusedMinutes,
                plannedMinutes = baseReward.plannedMinutes,
                pomodoroCyclesCompleted = if (baseReward.pomodoroComboBonus > 0) 2 else 0,
                currentStreakDays = profile.currentStreak,
                quizPassed = true
            )
        } else {
            baseReward
        }

        _uiControl.update { state ->
            state.copy(
                quizState = currentQuiz.copy(
                    submitted = true,
                    scorePercent = scorePercent,
                    passed = passed,
                    upgradedReward = upgradedReward
                )
            )
        }

        if (passed) {
            val targetSubjectId = pendingExamSubjectId ?: uiState.value.selectedSubject?.id
            if (!targetSubjectId.isNullOrBlank()) {
                viewModelScope.launch {
                    prefsStore.setSubjectExamStepPassed(targetSubjectId, 1, true)
                }
            }
        }

        if (passed && baseReward != null && upgradedReward != null) {
            val deltaPoints = (upgradedReward.totalPoints - baseReward.totalPoints).coerceAtLeast(0)
            val sessionId = currentQuiz.sessionId
            viewModelScope.launch {
                val profile = uiState.value.profile
                val newTotalPoints = profile.totalPoints + deltaPoints
                if (isDemoMode || repository == null) {
                    _localDemoSessions.update { list ->
                        list.map { s ->
                            if (s.id == sessionId) {
                                s.copy(
                                    pointsEarned = upgradedReward.totalPoints.toLong(),
                                    treeTier = TreeGrowthTier.GOLDEN_VERIFIED.name,
                                    quizPassed = true,
                                    quizScorePercent = scorePercent.toLong()
                                )
                            } else s
                        }
                    }
                    _localDemoProfile.update { it.copy(totalPoints = newTotalPoints) }
                } else {
                    if (!sessionId.isNullOrBlank()) {
                        repository.upgradeSessionWithQuiz(
                            sessionId = sessionId,
                            newTotalPoints = upgradedReward.totalPoints.toLong(),
                            newTreeTier = TreeGrowthTier.GOLDEN_VERIFIED.name,
                            scorePercent = scorePercent
                        )
                    }
                    repository.updateProfileStats(
                        totalPoints = newTotalPoints,
                        currentStreak = profile.currentStreak,
                        bestStreak = profile.bestStreak,
                        todayMinutes = profile.todayMinutes,
                        dailyGoalMinutes = profile.dailyGoalMinutes,
                        lastStudyDate = profile.lastStudyDate
                    )
                }
            }
        }
    }

    fun dismissQuiz() {
        pendingExamSubjectId = null
        pendingExamStep = null
        _uiControl.update { it.copy(quizState = null) }
    }

    // -----------------------------------------------------------------------
    // Strict Focus Lock & Allowed Study Apps (15–30 Mins Strict Budget)
    // -----------------------------------------------------------------------

    fun setStrictLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setStrictLockEnabled(enabled) }
    }

    fun toggleWhitelistedApp(appId: String) {
        val current = _uiControl.value.whitelistedAppIds.toMutableSet()
        if (appId in current) current.remove(appId) else current.add(appId)
        viewModelScope.launch { prefsStore.setWhitelistedApps(current) }
    }

    fun onAppBackgroundedDuringFocus() {
        val state = _uiControl.value
        if (state.focus.isActive &&
            !state.focus.isPaused &&
            state.focus.pomodoroPhase == PomodoroPhase.STUDY &&
            state.focusLock.strictLockEnabled &&
            state.focusLock.activeAllowedApp == null
        ) {
            triggerStrictFocusIntervention("External App / Tab Switch")
        }
    }

    fun triggerStrictFocusIntervention(appLabel: String) {
        _uiControl.update { state ->
            state.copy(
                focusLock = state.focusLock.copy(
                    interventionVisible = true,
                    blockedAttemptLabel = appLabel
                )
            )
        }
    }

    fun dismissStrictFocusIntervention() {
        _uiControl.update { state ->
            state.copy(
                focusLock = state.focusLock.copy(
                    interventionVisible = false,
                    blockedAttemptLabel = ""
                )
            )
        }
    }

    fun openAllowedStudyApp(app: AllowedStudyApp) {
        val lock = _uiControl.value.focusLock
        val now = System.currentTimeMillis()
        if (lock.cooldownRemainingSeconds > 0 || lock.allowedUsedTotalSeconds >= MAX_ALLOWED_APP_CAP_SECONDS) {
            _uiControl.update {
                it.copy(
                    focusLock = it.focusLock.copy(
                        cooldownRemainingSeconds = lock.cooldownRemainingSeconds.coerceAtLeast(1800)
                    )
                )
            }
            return
        }

        val remainingCap = MAX_ALLOWED_APP_CAP_SECONDS - lock.allowedUsedTotalSeconds
        val grantSeconds = minOf(INITIAL_ALLOWED_WINDOW_SECONDS, remainingCap)

        _uiControl.update {
            it.copy(
                focusLock = it.focusLock.copy(
                    activeAllowedApp = app,
                    allowedWindowRemainingSeconds = grantSeconds,
                    showExtensionPrompt = false
                )
            )
        }

        allowedAppJob?.cancel()
        allowedAppJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentLock = _uiControl.value.focusLock
                if (currentLock.activeAllowedApp == null) break

                val newUsed = currentLock.allowedUsedTotalSeconds + 1
                val newWindow = (currentLock.allowedWindowRemainingSeconds - 1).coerceAtLeast(0)
                val hitHardCap = newUsed >= MAX_ALLOWED_APP_CAP_SECONDS

                if (hitHardCap) {
                    val cooldownEnd = now + COOLDOWN_DURATION_MS
                    prefsStore.setAllowedAppUsage(MAX_ALLOWED_APP_CAP_SECONDS, cooldownEnd)
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                activeAllowedApp = null,
                                allowedWindowRemainingSeconds = 0,
                                allowedUsedTotalSeconds = MAX_ALLOWED_APP_CAP_SECONDS,
                                showExtensionPrompt = false,
                                cooldownRemainingSeconds = (COOLDOWN_DURATION_MS / 1000L).toInt()
                            )
                        )
                    }
                    break
                } else if (newWindow == 0) {
                    prefsStore.setAllowedAppUsage(newUsed, 0L)
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                allowedWindowRemainingSeconds = 0,
                                allowedUsedTotalSeconds = newUsed,
                                showExtensionPrompt = true
                            )
                        )
                    }
                    break
                } else {
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                allowedWindowRemainingSeconds = newWindow,
                                allowedUsedTotalSeconds = newUsed
                            )
                        )
                    }
                }
            }
        }
    }

    fun grantFiveMinuteExtension() {
        val lock = _uiControl.value.focusLock
        val remainingCap = MAX_ALLOWED_APP_CAP_SECONDS - lock.allowedUsedTotalSeconds
        if (remainingCap <= 0) {
            closeAllowedStudyApp()
            return
        }
        val grant = minOf(EXTENSION_STEP_SECONDS, remainingCap)
        val app = lock.activeAllowedApp ?: return
        _uiControl.update {
            it.copy(
                focusLock = it.focusLock.copy(
                    allowedWindowRemainingSeconds = grant,
                    showExtensionPrompt = false
                )
            )
        }
        openAllowedStudyAppResume(app)
    }

    private fun openAllowedStudyAppResume(app: AllowedStudyApp) {
        allowedAppJob?.cancel()
        allowedAppJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentLock = _uiControl.value.focusLock
                if (currentLock.activeAllowedApp == null) break
                val newUsed = currentLock.allowedUsedTotalSeconds + 1
                val newWindow = (currentLock.allowedWindowRemainingSeconds - 1).coerceAtLeast(0)
                if (newUsed >= MAX_ALLOWED_APP_CAP_SECONDS) {
                    val cooldownEnd = System.currentTimeMillis() + COOLDOWN_DURATION_MS
                    prefsStore.setAllowedAppUsage(MAX_ALLOWED_APP_CAP_SECONDS, cooldownEnd)
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                activeAllowedApp = null,
                                allowedWindowRemainingSeconds = 0,
                                allowedUsedTotalSeconds = MAX_ALLOWED_APP_CAP_SECONDS,
                                showExtensionPrompt = false,
                                cooldownRemainingSeconds = (COOLDOWN_DURATION_MS / 1000L).toInt()
                            )
                        )
                    }
                    break
                } else if (newWindow == 0) {
                    prefsStore.setAllowedAppUsage(newUsed, 0L)
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                allowedWindowRemainingSeconds = 0,
                                allowedUsedTotalSeconds = newUsed,
                                showExtensionPrompt = true
                            )
                        )
                    }
                    break
                } else {
                    _uiControl.update { s ->
                        s.copy(
                            focusLock = s.focusLock.copy(
                                allowedWindowRemainingSeconds = newWindow,
                                allowedUsedTotalSeconds = newUsed
                            )
                        )
                    }
                }
            }
        }
    }

    fun closeAllowedStudyApp() {
        allowedAppJob?.cancel()
        val used = _uiControl.value.focusLock.allowedUsedTotalSeconds
        viewModelScope.launch { prefsStore.setAllowedAppUsage(used, 0L) }
        _uiControl.update {
            it.copy(
                focusLock = it.focusLock.copy(
                    activeAllowedApp = null,
                    allowedWindowRemainingSeconds = 0,
                    showExtensionPrompt = false
                )
            )
        }
    }

    fun resetAllowedCooldownForPreview() {
        viewModelScope.launch { prefsStore.setAllowedAppUsage(0, 0L) }
        _uiControl.update {
            it.copy(
                focusLock = it.focusLock.copy(
                    allowedUsedTotalSeconds = 0,
                    cooldownRemainingSeconds = 0,
                    showExtensionPrompt = false
                )
            )
        }
    }

    // -----------------------------------------------------------------------
    // Subjects & Book Chapters CRUD
    // -----------------------------------------------------------------------

    fun saveSubject(subject: SubjectDoc) {
        viewModelScope.launch {
            if (isDemoMode || repository == null) {
                val id = subject.id.ifBlank { "demo_sub_${System.currentTimeMillis()}" }
                val updatedItem = subject.copy(id = id, userId = "demo_user")
                _localDemoSubjects.update { list ->
                    if (list.any { it.id == id }) list.map { if (it.id == id) updatedItem else it }
                    else list + updatedItem
                }
                _uiControl.update { it.copy(selectedSubjectId = id) }
            } else {
                repository.upsertSubject(subject)
                    .onSuccess { id -> _uiControl.update { it.copy(selectedSubjectId = id) } }
                    .onFailure { err -> _uiControl.update { it.copy(errorBanner = err.localizedMessage) } }
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            if (isDemoMode || repository == null) {
                _localDemoSubjects.update { list -> list.filterNot { it.id == subjectId } }
            } else {
                repository.deleteSubject(subjectId)
                    .onFailure { err -> _uiControl.update { it.copy(errorBanner = err.localizedMessage) } }
            }
        }
    }

    fun incrementSubjectChapter(subject: SubjectDoc) {
        val nextCompleted = (subject.completedChapters + 1L).coerceAtMost(subject.totalChapters)
        val nextCurrent = (subject.currentChapterIndex + 1L).coerceAtMost(subject.totalChapters)
        saveSubject(
            subject.copy(
                completedChapters = nextCompleted,
                currentChapterIndex = nextCurrent
            )
        )
    }

    fun setSubjectDueDate(subjectId: String, dueDate: String) {
        viewModelScope.launch {
            prefsStore.setSubjectDueDate(subjectId, dueDate)
        }
    }

    // -----------------------------------------------------------------------
    // Google Tasks Sync & Study Planner
    // -----------------------------------------------------------------------

    fun saveGoogleTasksCredentials(clientId: String, accessToken: String) {
        viewModelScope.launch {
            prefsStore.setGoogleTasksConfig(clientId, accessToken, _uiControl.value.googleTasksConfig.taskListId)
            if (accessToken.isNotBlank()) {
                syncWithGoogleTasks(accessToken)
            }
        }
    }

    fun syncWithGoogleTasks(overrideToken: String? = null) {
        val token = overrideToken ?: _uiControl.value.googleTasksConfig.accessToken
        if (token.isBlank()) {
            _uiControl.update { it.copy(statusBanner = "Synced locally in Demo/Offline Tasks mode.") }
            return
        }
        viewModelScope.launch {
            _uiControl.update { it.copy(isSyncingTasks = true) }
            liveClient.ensureStudyTimeListAndFetchTasks(token)
                .onSuccess { (listId, remoteTasks) ->
                    prefsStore.setGoogleTasksConfig(
                        _uiControl.value.googleTasksConfig.clientId,
                        token,
                        listId
                    )
                    // Merge remote tasks into local/Firestore store
                    val existingRemoteIds = uiState.value.tasks.map { it.googleTaskId }.toSet()
                    remoteTasks.filter { it.id !in existingRemoteIds }.forEach { remote ->
                        val doc = StudyTaskDoc(
                            id = if (isDemoMode) "gt_${remote.id}" else "",
                            userId = currentUserId,
                            title = remote.title.ifBlank { "Google Task" },
                            notes = remote.notes.orEmpty(),
                            subjectId = uiState.value.selectedSubject?.id.orEmpty(),
                            chapterIndex = 1L,
                            completed = remote.status == "completed",
                            googleTaskId = remote.id,
                            googleTaskListId = listId
                        )
                        if (isDemoMode || repository == null) {
                            _localDemoTasks.update { listOf(doc) + it }
                        } else {
                            repository.upsertTask(doc)
                        }
                    }
                    _uiControl.update {
                        it.copy(
                            isSyncingTasks = false,
                            googleTasksConfig = it.googleTasksConfig.copy(
                                taskListId = listId,
                                isConnected = true,
                                lastSyncLabel = "Just now"
                            ),
                            statusBanner = "Synced ${remoteTasks.size} Google Tasks"
                        )
                    }
                    syncCalendarOnly(token)
                }
                .onFailure { err ->
                    _uiControl.update {
                        it.copy(
                            isSyncingTasks = false,
                            errorBanner = "Google Tasks sync failed: ${err.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun syncSubjectsToGoogleTasks() {
        val snapshot = uiState.value
        val token = snapshot.googleTasksConfig.accessToken
        if (token.isBlank()) {
            _uiControl.update {
                it.copy(statusBanner = "Subjects & tasks synced locally (add OAuth token for live Google Tasks).")
            }
            return
        }
        viewModelScope.launch {
            _uiControl.update { it.copy(isSyncingTasks = true) }
            liveClient.ensureStudyTimeListAndFetchTasks(token)
                .onSuccess { (listId, remoteTasks) ->
                    val existingTitles = remoteTasks.map { it.title.lowercase() }.toSet()
                    var pushed = 0
                    snapshot.subjects.forEach { subj ->
                        val title = subj.name
                        if (title.lowercase() !in existingTitles) {
                            val due = snapshot.subjectDueDates[subj.id].orEmpty()
                            val notes = buildString {
                                append("Chapters: ${subj.completedChapters}/${subj.totalChapters}")
                                if (subj.currentChapterTitle.isNotBlank()) append(" • ${subj.currentChapterTitle}")
                                if (due.isNotBlank()) append(" • Due: $due")
                            }
                            if (liveClient.createGoogleTask(token, listId, title, notes).isSuccess) {
                                pushed++
                            }
                        }
                    }
                    _uiControl.update {
                        it.copy(
                            isSyncingTasks = false,
                            statusBanner = "Synced $pushed new subject(s) to Google Tasks."
                        )
                    }
                }
                .onFailure { err ->
                    _uiControl.update {
                        it.copy(
                            isSyncingTasks = false,
                            errorBanner = "Subject sync failed: ${err.localizedMessage}"
                        )
                    }
                }
        }
    }

    // -----------------------------------------------------------------------
    // 7. In-Session AI Tutor & AI-Controlled Whiteboard
    // -----------------------------------------------------------------------

    fun openAiTutorWorkspace() {
        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    isVisible = true,
                    errorMessage = null
                )
            )
        }
    }

    fun closeAiTutorWorkspace() {
        _uiControl.update { state ->
            state.copy(aiTutor = state.aiTutor.copy(isVisible = false))
        }
    }

    fun setTutorWorkspaceMode(mode: TutorWorkspaceMode) {
        _uiControl.update { state ->
            state.copy(aiTutor = state.aiTutor.copy(workspaceMode = mode))
        }
    }

    fun setPendingTutorImageUri(uri: String?) {
        _uiControl.update { state ->
            state.copy(aiTutor = state.aiTutor.copy(pendingImageUri = uri))
        }
    }

    fun sendTutorMessage(rawText: String) {
        val text = rawText.trim()
        val pendingImg = _uiControl.value.aiTutor.pendingImageUri
        if (text.isBlank() && pendingImg.isNullOrBlank()) return
        if (_uiControl.value.aiTutor.isThinking) return

        val nowLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val studentMsg = TutorMessage(
            id = "msg_stu_${System.currentTimeMillis()}",
            role = TutorRole.STUDENT,
            text = text.ifBlank { "Attached problem image" },
            attachedImageUri = pendingImg,
            timestampLabel = nowLabel
        )

        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    isThinking = true,
                    pendingImageUri = null,
                    errorMessage = null,
                    messages = state.aiTutor.messages + studentMsg
                )
            )
        }

        val snapshot = uiState.value
        val subject = snapshot.selectedSubject
        val chapterCtx = listOfNotNull(
            subject?.currentChapterTitle?.takeIf { it.isNotBlank() },
            subject?.bookRangeLabel?.takeIf { it.isNotBlank() }
        ).joinToString(" · ")

        viewModelScope.launch {
            when (
                val outcome = tutorEngine.sendTutorTurn(
                    context = appContext,
                    subjectName = subject?.name ?: "General Studies",
                    chapterContext = chapterCtx,
                    language = snapshot.language,
                    conversationHistory = tutorConversationHistory.toList(),
                    studentText = text,
                    attachedImageUri = pendingImg
                )
            ) {
                is TutorTurnOutcome.Success -> {
                    val reply = outcome.reply
                    tutorConversationHistory.add(content("user") { text(studentMsg.text) })
                    tutorConversationHistory.add(content("model") { text(reply.tutorReply) })

                    val tutorMsg = TutorMessage(
                        id = "msg_ai_${System.currentTimeMillis()}",
                        role = TutorRole.AI_TUTOR,
                        text = reply.tutorReply,
                        pedagogyStage = reply.pedagogyStage,
                        quickReplyPrompt = reply.studentPromptChip,
                        whiteboardTitle = reply.whiteboardTitle,
                        whiteboardCommands = reply.whiteboardCommands,
                        timestampLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    )

                    _uiControl.update { state ->
                        val nextBoardCommands = if (reply.whiteboardCommands.isNotEmpty()) {
                            reply.whiteboardCommands
                        } else {
                            state.aiTutor.activeBoardCommands
                        }
                        state.copy(
                            aiTutor = state.aiTutor.copy(
                                isThinking = false,
                                messages = state.aiTutor.messages + tutorMsg,
                                activeBoardTitle = reply.whiteboardTitle.ifBlank { state.aiTutor.activeBoardTitle },
                                activeBoardCommands = nextBoardCommands,
                                boardReplayNonce = state.aiTutor.boardReplayNonce + 1
                            )
                        )
                    }
                }

                is TutorTurnOutcome.Error -> {
                    _uiControl.update { state ->
                        state.copy(
                            aiTutor = state.aiTutor.copy(
                                isThinking = false,
                                errorMessage = outcome.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun replayWhiteboard() {
        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    boardReplayNonce = state.aiTutor.boardReplayNonce + 1
                )
            )
        }
    }

    fun clearWhiteboard() {
        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    activeBoardTitle = "",
                    activeBoardCommands = emptyList(),
                    boardReplayNonce = state.aiTutor.boardReplayNonce + 1
                )
            )
        }
    }

    fun saveWhiteboardSnapshot() {
        val board = _uiControl.value.aiTutor
        if (board.activeBoardCommands.isEmpty()) return
        val snap = WhiteboardSnapshot(
            id = "snap_${System.currentTimeMillis()}",
            title = board.activeBoardTitle.ifBlank { "Board Snapshot" },
            commands = board.activeBoardCommands,
            savedAtLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        )
        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    savedSnapshots = listOf(snap) + state.aiTutor.savedSnapshots
                ),
                statusBanner = "Saved whiteboard snapshot: ${snap.title}"
            )
        }
    }

    fun loadWhiteboardSnapshot(snapshot: WhiteboardSnapshot) {
        _uiControl.update { state ->
            state.copy(
                aiTutor = state.aiTutor.copy(
                    activeBoardTitle = snapshot.title,
                    activeBoardCommands = snapshot.commands,
                    boardReplayNonce = state.aiTutor.boardReplayNonce + 1,
                    workspaceMode = TutorWorkspaceMode.SPLIT_TEACHER_BOARD
                )
            )
        }
    }

    // -----------------------------------------------------------------------
    // 8. In-App 7-Day Google Calendar & Tasks Panel + Smart Auto-Pause
    // -----------------------------------------------------------------------

    fun openScheduleDrawer() {
        _uiControl.update { it.copy(isScheduleDrawerVisible = true) }
    }

    fun closeScheduleDrawer() {
        _uiControl.update { it.copy(isScheduleDrawerVisible = false) }
    }

    fun syncCalendarAndTasks(overrideToken: String? = null) {
        val token = overrideToken ?: _uiControl.value.googleTasksConfig.accessToken
        if (token.isBlank()) {
            _uiControl.update {
                it.copy(
                    calendarEvents = CalendarClassificationEngine.demoSevenDaySchedule(),
                    statusBanner = "7-Day Schedule & Tasks refreshed in Demo Sync mode."
                )
            }
            return
        }
        syncWithGoogleTasks(token)
    }

    private fun syncCalendarOnly(token: String) {
        viewModelScope.launch {
            liveClient.fetchSevenDayCalendarEvents(token)
                .onSuccess { remoteEvents ->
                    if (remoteEvents.isNotEmpty()) {
                        _uiControl.update {
                            it.copy(
                                calendarEvents = remoteEvents,
                                statusBanner = "Synced ${remoteEvents.size} events from 7-Day Google Calendar"
                            )
                        }
                    }
                }
                .onFailure { err ->
                    Log.w("StudyTimeVM", "Calendar fetch failed (Tasks still synced): ${err.message}")
                }
        }
    }

    fun simulateCalendarEventNow(isStudyEvent: Boolean) {
        val now = System.currentTimeMillis()
        val durationMs = 2 * 60 * 1000L
        val title = if (isStudyEvent) {
            when (_uiControl.value.language) {
                AppLanguage.AR -> "مذاكرة الفصل الثالث (Study Session)"
                AppLanguage.FR -> "Révision Calcul & Study"
                AppLanguage.EN -> "Calculus Revision & Study Session"
            }
        } else {
            when (_uiControl.value.language) {
                AppLanguage.AR -> "اجتماع الفريق الدراسي المباشر"
                AppLanguage.FR -> "Cours en direct — Réunion Physique"
                AppLanguage.EN -> "Live Physics Lecture Meeting"
            }
        }
        val testEvent = CalendarEventItem(
            id = "sim_${now}",
            title = title,
            description = if (isStudyEvent) "Self-study block" else "Scheduled commitment",
            startEpochMs = now - 2_000L,
            endEpochMs = now + durationMs,
            dayOffset = 0,
            category = CalendarClassificationEngine.classify(title)
        )
        _uiControl.update { state ->
            state.copy(
                calendarEvents = listOf(testEvent) + state.calendarEvents,
                statusBanner = if (testEvent.category == CalendarEventCategory.STUDY_IGNORED) {
                    "Detected Study event '${testEvent.title}' — explicitly ignored (timer keeps running)!"
                } else null
            )
        }
        evaluateCalendarAutoPauseTick(now)
    }

    private fun evaluateCalendarAutoPauseTick(nowMs: Long) {
        val state = _uiControl.value
        val focus = state.focus
        if (!focus.isActive) return

        val dismissed = state.calendarAutoPause.dismissedEventIds
        val activePauseEvent = state.calendarAutoPause.activeEvent

        // 1. Check if an active paused event just ended
        if (activePauseEvent != null && nowMs >= activePauseEvent.endEpochMs) {
            _uiControl.update { s ->
                s.copy(
                    calendarAutoPause = s.calendarAutoPause.copy(
                        pauseRemainingSeconds = 0,
                        eventEndedReadyToResume = true
                    )
                )
            }
            return
        }

        // 2. Find any live MEETING_CLASS event happening right now (STUDY_IGNORED is never matched)
        val liveImportant = state.calendarEvents.firstOrNull { event ->
            event.category == CalendarEventCategory.MEETING_CLASS &&
                event.id !in dismissed &&
                nowMs >= event.startEpochMs &&
                nowMs < event.endEpochMs
        }

        if (liveImportant != null) {
            val remainingSecs = ((liveImportant.endEpochMs - nowMs) / 1000L).toInt().coerceAtLeast(1)
            _uiControl.update { s ->
                s.copy(
                    focus = s.focus.copy(isPaused = true),
                    calendarAutoPause = s.calendarAutoPause.copy(
                        activeEvent = liveImportant,
                        pauseRemainingSeconds = remainingSecs,
                        eventEndedReadyToResume = false,
                        upcomingWarningEvent = null,
                        upcomingStartsInSeconds = 0
                    )
                )
            }
            return
        }

        // 3. Check for 1-minute heads-up warning for upcoming MEETING_CLASS
        val upcomingSoon = state.calendarEvents.firstOrNull { event ->
            event.category == CalendarEventCategory.MEETING_CLASS &&
                event.id !in dismissed &&
                event.startEpochMs > nowMs &&
                (event.startEpochMs - nowMs) <= 60_000L
        }
        val startsInSecs = upcomingSoon?.let { ((it.startEpochMs - nowMs) / 1000L).toInt().coerceAtLeast(1) } ?: 0

        if (state.calendarAutoPause.upcomingWarningEvent?.id != upcomingSoon?.id ||
            state.calendarAutoPause.upcomingStartsInSeconds != startsInSecs
        ) {
            _uiControl.update { s ->
                s.copy(
                    calendarAutoPause = s.calendarAutoPause.copy(
                        upcomingWarningEvent = upcomingSoon,
                        upcomingStartsInSeconds = startsInSecs
                    )
                )
            }
        }
    }

    fun resumeStudyEarlyFromCalendar() {
        val currentEvent = _uiControl.value.calendarAutoPause.activeEvent
        _uiControl.update { s ->
            val updatedDismissed = if (currentEvent != null) {
                s.calendarAutoPause.dismissedEventIds + currentEvent.id
            } else s.calendarAutoPause.dismissedEventIds
            s.copy(
                focus = s.focus.copy(isPaused = false),
                calendarAutoPause = s.calendarAutoPause.copy(
                    activeEvent = null,
                    pauseRemainingSeconds = 0,
                    eventEndedReadyToResume = false,
                    dismissedEventIds = updatedDismissed
                )
            )
        }
    }

    fun resumeStudyAfterCalendarEnded() {
        val currentEvent = _uiControl.value.calendarAutoPause.activeEvent
        _uiControl.update { s ->
            val updatedDismissed = if (currentEvent != null) {
                s.calendarAutoPause.dismissedEventIds + currentEvent.id
            } else s.calendarAutoPause.dismissedEventIds
            s.copy(
                focus = s.focus.copy(isPaused = false),
                calendarAutoPause = s.calendarAutoPause.copy(
                    activeEvent = null,
                    pauseRemainingSeconds = 0,
                    eventEndedReadyToResume = false,
                    dismissedEventIds = updatedDismissed
                )
            )
        }
    }

    fun addStudyTask(title: String, notes: String, subjectId: String, chapterIndex: Long) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch {
            val cfg = _uiControl.value.googleTasksConfig
            var remoteTaskId = ""
            var remoteListId = cfg.taskListId
            if (cfg.accessToken.isNotBlank() && cfg.taskListId.isNotBlank()) {
                liveClient.createGoogleTask(cfg.accessToken, cfg.taskListId, cleanTitle, notes)
                    .onSuccess { created -> remoteTaskId = created.id }
            }
            val newTask = StudyTaskDoc(
                id = if (isDemoMode) "demo_task_${System.currentTimeMillis()}" else "",
                userId = currentUserId,
                title = cleanTitle,
                notes = notes.trim(),
                subjectId = subjectId,
                chapterIndex = chapterIndex,
                completed = false,
                googleTaskId = remoteTaskId,
                googleTaskListId = remoteListId
            )
            if (isDemoMode || repository == null) {
                _localDemoTasks.update { listOf(newTask) + it }
            } else {
                repository.upsertTask(newTask)
                    .onFailure { err -> _uiControl.update { it.copy(errorBanner = err.localizedMessage) } }
            }
        }
    }

    fun toggleTaskCompleted(task: StudyTaskDoc) {
        val toggled = task.copy(completed = !task.completed)
        viewModelScope.launch {
            val cfg = _uiControl.value.googleTasksConfig
            if (cfg.accessToken.isNotBlank() && task.googleTaskId.isNotBlank() && task.googleTaskListId.isNotBlank()) {
                liveClient.setGoogleTaskCompleted(
                    cfg.accessToken,
                    task.googleTaskListId,
                    task.googleTaskId,
                    toggled.completed
                )
            }
            if (isDemoMode || repository == null) {
                _localDemoTasks.update { list -> list.map { if (it.id == task.id) toggled else it } }
            } else {
                repository.upsertTask(toggled)
                    .onFailure { err -> _uiControl.update { it.copy(errorBanner = err.localizedMessage) } }
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            if (isDemoMode || repository == null) {
                _localDemoTasks.update { list -> list.filterNot { it.id == taskId } }
            } else {
                repository.deleteTask(taskId)
                    .onFailure { err -> _uiControl.update { it.copy(errorBanner = err.localizedMessage) } }
            }
        }
    }

    fun updateDailyGoal(minutes: Int) {
        val clamped = minutes.coerceIn(15, 360).toLong()
        viewModelScope.launch {
            val p = uiState.value.profile
            if (isDemoMode || repository == null) {
                _localDemoProfile.update { it.copy(dailyGoalMinutes = clamped) }
            } else {
                repository.updateProfileStats(
                    totalPoints = p.totalPoints,
                    currentStreak = p.currentStreak,
                    bestStreak = p.bestStreak,
                    todayMinutes = p.todayMinutes,
                    dailyGoalMinutes = clamped,
                    lastStudyDate = p.lastStudyDate
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSessionTimers()
        ambientPlayer.stop()
    }
}
