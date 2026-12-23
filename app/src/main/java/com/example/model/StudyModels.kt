package com.example.model

import androidx.annotation.Keep
import com.example.ui.components.TreeGrowthTier
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Firestore-Persisted Models (@Keep + @IgnoreExtraProperties + @DocumentId)
// Zero `is`-prefixed Boolean fields; all defaults provided for no-arg ctor.
// ---------------------------------------------------------------------------

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val email: String = "",
    val photoUrl: String? = null,
    val totalPoints: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val dailyGoalMinutes: Long = 60L,
    val todayMinutes: Long = 0L,
    val lastStudyDate: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val iconName: String = "menu_book",
    val colorHex: Long = 0xFF10B981L,
    val languageTag: String = "en",
    val totalChapters: Long = 10L,
    val completedChapters: Long = 0L,
    val currentChapterIndex: Long = 1L,
    val currentChapterTitle: String = "",
    val bookTitle: String = "",
    val bookRangeLabel: String = "",
    val bookContent: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val subjectColorHex: Long = 0xFF10B981L,
    val chapterTitle: String = "",
    val bookRangeLabel: String = "",
    val plannedMinutes: Long = 25L,
    val focusedMinutes: Long = 25L,
    val pointsEarned: Long = 50L,
    val treeTier: String = TreeGrowthTier.MATURE_TREE.name,
    val completionKind: String = CompletionKind.FULL.name,
    val quizPassed: Boolean = false,
    val quizScorePercent: Long = 0L,
    val pomodoroCycles: Long = 1L,
    val studyDate: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun resolvedTreeTier(): TreeGrowthTier =
        TreeGrowthTier.entries.firstOrNull { it.name == treeTier } ?: TreeGrowthTier.SAPLING

    fun resolvedCompletionKind(): CompletionKind =
        CompletionKind.entries.firstOrNull { it.name == completionKind } ?: CompletionKind.FULL
}

@Keep
@IgnoreExtraProperties
data class StudyTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val subjectId: String = "",
    val chapterIndex: Long = 1L,
    val completed: Boolean = false,
    val googleTaskId: String = "",
    val googleTaskListId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ---------------------------------------------------------------------------
// Focus, Rewards, Lock, Quiz & Live Quote Domain Models
// ---------------------------------------------------------------------------

enum class StudyTab {
    FOCUS,
    SUBJECTS,
    TASKS,
    FOREST,
    ANALYTICS,
    LOCK
}

enum class AmbientTrack {
    NONE,
    RAIN,
    FOREST_BIRDS,
    COFFEE_SHOP,
    LOFI_BEATS
}

enum class StudyMode {
    CUSTOM,
    POMODORO
}

enum class PomodoroPhase {
    STUDY,
    BREAK
}

enum class CompletionKind {
    FULL,
    MINOR_EARLY,
    SIGNIFICANT_EARLY
}

data class RewardBreakdown(
    val focusedMinutes: Int,
    val plannedMinutes: Int,
    val basePoints: Int,
    val completionBonus: Int,
    val pomodoroComboBonus: Int,
    val streakBonus: Int,
    val quizMasteryBonus: Int,
    val totalPoints: Int,
    val streakMultiplierPercent: Int,
    val completionKind: CompletionKind,
    val treeTier: TreeGrowthTier,
    val unlocksQuiz: Boolean
)

object RewardsEngine {
    fun streakMultiplierPercent(currentStreakDays: Long): Int = when {
        currentStreakDays >= 14 -> 15
        currentStreakDays >= 7 -> 10
        currentStreakDays >= 3 -> 5
        else -> 0
    }

    fun calculate(
        focusedMinutes: Int,
        plannedMinutes: Int,
        pomodoroCyclesCompleted: Int,
        currentStreakDays: Long,
        quizPassed: Boolean = false
    ): RewardBreakdown {
        val safeFocused = focusedMinutes.coerceAtLeast(1)
        val safePlanned = plannedMinutes.coerceAtLeast(1)
        val ratio = safeFocused.toFloat() / safePlanned.toFloat()

        val basePoints = safeFocused * 2

        val completionKind = when {
            ratio >= 1.0f -> CompletionKind.FULL
            ratio >= 0.80f -> CompletionKind.MINOR_EARLY
            else -> CompletionKind.SIGNIFICANT_EARLY
        }

        val completionBonus = when (completionKind) {
            CompletionKind.FULL -> (basePoints * 0.25f).roundToInt()
            CompletionKind.MINOR_EARLY -> (basePoints * 0.10f).roundToInt()
            CompletionKind.SIGNIFICANT_EARLY -> 0
        }

        val pomodoroComboBonus = if (pomodoroCyclesCompleted >= 2) {
            (basePoints * 0.10f).roundToInt()
        } else {
            0
        }

        val streakPct = streakMultiplierPercent(currentStreakDays)
        val streakBonus = (basePoints * (streakPct / 100f)).roundToInt()

        val unlocksQuiz = completionKind == CompletionKind.SIGNIFICANT_EARLY
        val quizMasteryBonus = if (unlocksQuiz && quizPassed) {
            (basePoints * 0.35f).roundToInt()
        } else {
            0
        }

        val treeTier = when {
            unlocksQuiz && quizPassed -> TreeGrowthTier.GOLDEN_VERIFIED
            safeFocused <= 20 -> TreeGrowthTier.SAPLING
            completionKind == CompletionKind.FULL -> TreeGrowthTier.MATURE_TREE
            completionKind == CompletionKind.MINOR_EARLY -> TreeGrowthTier.YOUNG_TREE
            else -> TreeGrowthTier.SAPLING
        }

        val total = basePoints + completionBonus + pomodoroComboBonus + streakBonus + quizMasteryBonus

        return RewardBreakdown(
            focusedMinutes = safeFocused,
            plannedMinutes = safePlanned,
            basePoints = basePoints,
            completionBonus = completionBonus,
            pomodoroComboBonus = pomodoroComboBonus,
            streakBonus = streakBonus,
            quizMasteryBonus = quizMasteryBonus,
            totalPoints = total,
            streakMultiplierPercent = streakPct,
            completionKind = completionKind,
            treeTier = treeTier,
            unlocksQuiz = unlocksQuiz
        )
    }
}

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class BookQuizState(
    val sessionId: String? = null,
    val subjectName: String = "",
    val sectionLabel: String = "",
    val baseReward: RewardBreakdown? = null,
    val isLoading: Boolean = false,
    val errorNotice: String? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val submitted: Boolean = false,
    val scorePercent: Int = 0,
    val passed: Boolean = false,
    val upgradedReward: RewardBreakdown? = null
)

data class MotivationalQuote(
    val text: String,
    val author: String,
    val isLiveApi: Boolean = false
)

data class AllowedStudyApp(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameFr: String,
    val iconKey: String,
    val category: String
)

data class BlockedSocialApp(
    val id: String,
    val name: String,
    val category: String
)

data class GoogleTasksConfig(
    val clientId: String = "",
    val accessToken: String = "",
    val taskListId: String = "",
    val taskListTitle: String = "Study Time",
    val isConnected: Boolean = false,
    val lastSyncLabel: String = ""
)

object AppWhitelistCatalog {
    val studyApps = listOf(
        AllowedStudyApp("calculator", "Calculator", "الآلة الحاسبة", "Calculatrice", "calculate", "Math & STEM"),
        AllowedStudyApp("pdf_reader", "PDF Reader", "قارئ الكتب PDF", "Lecteur PDF", "picture_as_pdf", "Reading"),
        AllowedStudyApp("dictionary", "Dictionary", "القاموس العلمي", "Dictionnaire", "translate", "Languages"),
        AllowedStudyApp("notes", "Study Notes", "دفتر الملاحظات", "Bloc-notes", "edit_note", "Writing"),
        AllowedStudyApp("translator", "Translator", "المترجم", "Traducteur", "g_translate", "Languages"),
        AllowedStudyApp("scanner", "Doc Scanner", "ماسح الصفحات", "Scanner", "document_scanner", "Capture")
    )

    val hardBlockedSocialApps = listOf(
        BlockedSocialApp("tiktok", "TikTok", "Short Video"),
        BlockedSocialApp("instagram", "Instagram", "Social Media"),
        BlockedSocialApp("facebook", "Facebook", "Social Media"),
        BlockedSocialApp("x_twitter", "X (Twitter)", "Social Feed"),
        BlockedSocialApp("snapchat", "Snapchat", "Messaging"),
        BlockedSocialApp("youtube_shorts", "YouTube Shorts", "Entertainment"),
        BlockedSocialApp("reddit", "Reddit", "Feeds"),
        BlockedSocialApp("mobile_games", "Games Hub", "Gaming")
    )
}

fun todayIsoDate(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

object SampleData {
    fun starterSubjects(userId: String): List<SubjectDoc> = listOf(
        SubjectDoc(
            id = "sub_physics",
            userId = userId,
            name = "Physics — الفيزياء",
            iconName = "science",
            colorHex = 0xFF3B82F6L,
            languageTag = "en",
            totalChapters = 12,
            completedChapters = 4,
            currentChapterIndex = 5,
            currentChapterTitle = "Chapter 3: Newton's Laws — Section 3.2 Friction & Inclined Planes",
            bookTitle = "University Physics Vol. 1",
            bookRangeLabel = "Ch 3 · Sec 3.2 (pp. 82–94)",
            bookContent = "Newton's Second Law states that net force equals mass times acceleration (F_net = ma). On an inclined plane at angle theta, gravity decomposes into a parallel component mg*sin(theta) pulling the block down the slope and a perpendicular normal component mg*cos(theta). Static friction resists the onset of motion up to f_s_max = mu_s * N, while kinetic friction acts opposite to sliding velocity with constant magnitude f_k = mu_k * N, where mu_k is typically smaller than mu_s."
        ),
        SubjectDoc(
            id = "sub_arabic_lit",
            userId = userId,
            name = "البلاغة والأدب العربي",
            iconName = "menu_book",
            colorHex = 0xFF10B981L,
            languageTag = "ar",
            totalChapters = 10,
            completedChapters = 6,
            currentChapterIndex = 7,
            currentChapterTitle = "الفصل الرابع: علم البيان — التشبيه والاستعارة",
            bookTitle = "جواهر البلاغة في المعاني والبيان",
            bookRangeLabel = "الفصل 4 · ص 114–128",
            bookContent = "يقوم علم البيان على إيراد المعنى الواحد بطرق متعددة في وضوح الدلالة عليه. التشبيه هو عقد مماثلة بين أمرين أو أكثر لاشتراكهما في صفة أو أكثر بأداة ظاهرة أو مقدرة، وأركانه أربعة: المشبه، والمشبه به، وأداة التشبيه، ووجه الشبه. أما الاستعارة فهي تشبيه حُذف أحد طرفيه (المشبه أو المشبه به)، وتنقسم إلى استعارة تصريحية واستعارة مكنية، وتزيد المعنى إيجازاً وقوة وتأثيراً في نفس السامع."
        ),
        SubjectDoc(
            id = "sub_calculus",
            userId = userId,
            name = "Calculus II",
            iconName = "functions",
            colorHex = 0xFF8B5CF6L,
            languageTag = "en",
            totalChapters = 9,
            completedChapters = 3,
            currentChapterIndex = 4,
            currentChapterTitle = "Chapter 5: Integration by Parts & Substitution",
            bookTitle = "Early Transcendentals",
            bookRangeLabel = "Ch 5 · Sec 5.1–5.3",
            bookContent = "Integration by parts derives directly from the product rule for derivatives: the integral of u dv equals u*v minus the integral of v du. Choosing u according to the LIATE heuristic (Logarithmic, Inverse trig, Algebraic, Trigonometric, Exponential) simplifies repeated differentiation. Definite integrals evaluate the signed area between a curve and the horizontal axis via the Fundamental Theorem of Calculus."
        ),
        SubjectDoc(
            id = "sub_org_chem",
            userId = userId,
            name = "Organic Chemistry",
            iconName = "biotech",
            colorHex = 0xFFF43F5EL,
            languageTag = "fr",
            totalChapters = 14,
            completedChapters = 5,
            currentChapterIndex = 6,
            currentChapterTitle = "Chapitre 6 : Stéréochimie et Chiralité",
            bookTitle = "Chimie Organique Fondamentale",
            bookRangeLabel = "Ch 6 · pp. 140–156",
            bookContent = "Une molécule est chirale lorsqu'elle n'est pas superposable à son image dans un miroir. Un carbone asymétrique lié à quatre substituants différents génère deux énantiomères aux propriétés optiques opposées selon les règles de priorité Cahn-Ingold-Prelog (configurations R et S). Un mélange équimolaire de deux énantiomères est appelé mélange racémique et n'a pas d'activité optique nette."
        ),
        SubjectDoc(
            id = "sub_cs",
            userId = userId,
            name = "Computer Science",
            iconName = "terminal",
            colorHex = 0xFF14B8A6L,
            languageTag = "en",
            totalChapters = 11,
            completedChapters = 7,
            currentChapterIndex = 8,
            currentChapterTitle = "Chapter 8: Graph Traversal — BFS vs Dijkstra",
            bookTitle = "Algorithms & Data Structures",
            bookRangeLabel = "Ch 8 · Sec 8.3",
            bookContent = "Breadth-First Search (BFS) explores vertices layer by layer using a FIFO queue and guarantees shortest paths in unweighted graphs in O(V + E) time. For weighted graphs with non-negative edge weights, Dijkstra's algorithm uses a min-priority queue to greedily finalize the closest unvisited node, relaxing outgoing edges in O((V + E) log V) time."
        )
    )

    fun starterTasks(userId: String): List<StudyTaskDoc> = listOf(
        StudyTaskDoc(
            id = "task_1",
            userId = userId,
            title = "Solve Friction & Inclined Plane problems (1–8)",
            notes = "Focus on static vs kinetic coefficient transitions",
            subjectId = "sub_physics",
            chapterIndex = 5,
            completed = false
        ),
        StudyTaskDoc(
            id = "task_2",
            userId = userId,
            title = "تلخيص أركان التشبيه وأمثلة الاستعارة المكنية",
            notes = "مراجعة أمثلة الفصل الرابع قبل الاختبار",
            subjectId = "sub_arabic_lit",
            chapterIndex = 7,
            completed = false
        ),
        StudyTaskDoc(
            id = "task_3",
            userId = userId,
            title = "Practice 6 Integration by Parts integrals",
            notes = "Verify LIATE ordering",
            subjectId = "sub_calculus",
            chapterIndex = 4,
            completed = true
        )
    )

    fun starterSessions(userId: String): List<StudySessionDoc> = listOf(
        StudySessionDoc(
            id = "sess_seed_1",
            userId = userId,
            subjectId = "sub_physics",
            subjectName = "Physics — الفيزياء",
            subjectColorHex = 0xFF3B82F6L,
            chapterTitle = "Newton's Laws Sec 3.1",
            bookRangeLabel = "pp. 74–81",
            plannedMinutes = 45,
            focusedMinutes = 45,
            pointsEarned = 118,
            treeTier = TreeGrowthTier.MATURE_TREE.name,
            completionKind = CompletionKind.FULL.name,
            quizPassed = false,
            quizScorePercent = 0,
            pomodoroCycles = 1,
            studyDate = todayIsoDate()
        ),
        StudySessionDoc(
            id = "sess_seed_2",
            userId = userId,
            subjectId = "sub_arabic_lit",
            subjectName = "البلاغة والأدب العربي",
            subjectColorHex = 0xFF10B981L,
            chapterTitle = "مقدمة علم البيان",
            bookRangeLabel = "ص 98–112",
            plannedMinutes = 50,
            focusedMinutes = 28,
            pointsEarned = 76,
            treeTier = TreeGrowthTier.GOLDEN_VERIFIED.name,
            completionKind = CompletionKind.SIGNIFICANT_EARLY.name,
            quizPassed = true,
            quizScorePercent = 100,
            pomodoroCycles = 1,
            studyDate = todayIsoDate()
        ),
        StudySessionDoc(
            id = "sess_seed_3",
            userId = userId,
            subjectId = "sub_cs",
            subjectName = "Computer Science",
            subjectColorHex = 0xFF14B8A6L,
            chapterTitle = "Trees & Heaps",
            bookRangeLabel = "Ch 7",
            plannedMinutes = 30,
            focusedMinutes = 26,
            pointsEarned = 57,
            treeTier = TreeGrowthTier.YOUNG_TREE.name,
            completionKind = CompletionKind.MINOR_EARLY.name,
            quizPassed = false,
            quizScorePercent = 0,
            pomodoroCycles = 1,
            studyDate = todayIsoDate()
        )
    )
}

// ---------------------------------------------------------------------------
// 7. In-Session AI Tutor & AI-Controlled Whiteboard Domain Models
// ---------------------------------------------------------------------------

enum class TutorRole {
    STUDENT,
    AI_TUTOR
}

enum class PedagogyStage {
    METHOD_GUIDE,
    CORRECT_CELEBRATION,
    CORRECTION_WITH_ANSWER,
    FOLLOW_UP_CHECK
}

enum class WhiteboardInkColor(val hex: Long) {
    BLUE(0xFF60A5FA),
    GREEN(0xFF34D399),
    CORAL(0xFFFB7185),
    AMBER(0xFFFBBF24),
    WHITE(0xFFF8FAFC)
}

enum class WhiteboardDrawType {
    TEXT,
    LINE,
    ARROW,
    RECT,
    CIRCLE,
    AXES,
    NUMBER_LINE,
    CURVE
}

data class WhiteboardCommand(
    val id: String,
    val type: WhiteboardDrawType,
    val inkColor: WhiteboardInkColor = WhiteboardInkColor.BLUE,
    val x1: Float = 0.1f,
    val y1: Float = 0.2f,
    val x2: Float = 0.8f,
    val y2: Float = 0.2f,
    val label: String = "",
    val strokeWidth: Float = 4f
)

data class WhiteboardSnapshot(
    val id: String,
    val title: String,
    val commands: List<WhiteboardCommand>,
    val savedAtLabel: String
)

data class TutorMessage(
    val id: String,
    val role: TutorRole,
    val text: String,
    val pedagogyStage: PedagogyStage? = null,
    val attachedImageUri: String? = null,
    val quickReplyPrompt: String? = null,
    val whiteboardTitle: String = "",
    val whiteboardCommands: List<WhiteboardCommand> = emptyList(),
    val timestampLabel: String = ""
)

enum class TutorWorkspaceMode {
    SPLIT_TEACHER_BOARD,
    WHITEBOARD_FOCUS,
    CHAT_FOCUS
}

data class AiTutorUiState(
    val isVisible: Boolean = false,
    val isThinking: Boolean = false,
    val workspaceMode: TutorWorkspaceMode = TutorWorkspaceMode.SPLIT_TEACHER_BOARD,
    val messages: List<TutorMessage> = emptyList(),
    val activeBoardTitle: String = "",
    val activeBoardCommands: List<WhiteboardCommand> = emptyList(),
    val boardReplayNonce: Int = 0,
    val savedSnapshots: List<WhiteboardSnapshot> = emptyList(),
    val pendingImageUri: String? = null,
    val errorMessage: String? = null
)

// ---------------------------------------------------------------------------
// 8. In-App 7-Day Google Calendar & Smart Auto-Pause Engine Models
// ---------------------------------------------------------------------------

enum class CalendarEventCategory {
    MEETING_CLASS,
    STUDY_IGNORED,
    GENERAL
}

data class CalendarEventItem(
    val id: String,
    val title: String,
    val description: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long,
    val dayOffset: Int = 0,
    val category: CalendarEventCategory = CalendarEventCategory.GENERAL,
    val isLiveGoogleCalendar: Boolean = false
)

data class CalendarAutoPauseState(
    val activeEvent: CalendarEventItem? = null,
    val upcomingWarningEvent: CalendarEventItem? = null,
    val upcomingStartsInSeconds: Int = 0,
    val pauseRemainingSeconds: Int = 0,
    val eventEndedReadyToResume: Boolean = false,
    val dismissedEventIds: Set<String> = emptySet()
)

object CalendarClassificationEngine {
    private val studyIgnoreKeywords = listOf(
        "study", "studying", "revision", "revise", "homework",
        "مذاكرة", "دراسة", "مراجعة", "واجب"
    )

    private val importantMeetingClassKeywords = listOf(
        "meeting", "class", "lecture", "session", "call", "seminar",
        "standup", "sync", "tutorial", "lab", "workshop",
        "اجتماع", "حصة", "محاضرة", "كلاس", "درس", "ميتينج", "جلسة"
    )

    /**
     * Classifies an event strictly: Study-labeled events are ALWAYS ignored
     * (even if titled "Study Session") so the focus timer never pauses unnecessarily.
     * Meeting/Class commitments trigger duration-aware auto-pause.
     */
    fun classify(title: String, description: String = ""): CalendarEventCategory {
        val haystack = "$title $description".lowercase()
        if (studyIgnoreKeywords.any { kw -> haystack.contains(kw) }) {
            return CalendarEventCategory.STUDY_IGNORED
        }
        if (importantMeetingClassKeywords.any { kw -> haystack.contains(kw) }) {
            return CalendarEventCategory.MEETING_CLASS
        }
        return CalendarEventCategory.GENERAL
    }

    fun demoSevenDaySchedule(nowMs: Long = System.currentTimeMillis()): List<CalendarEventItem> {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val hourMs = 60 * 60 * 1000L
        val minMs = 60 * 1000L
        val baseHourStart = cal.apply { set(java.util.Calendar.MINUTE, 0) }.timeInMillis

        val todayPlus2H = maxOf(nowMs + 40 * minMs, baseHourStart + 2 * hourMs)
        val todayPlus4H = todayPlus2H + 2 * hourMs

        val dayMs = 24 * hourMs
        val day1Morning = baseHourStart + dayMs + (10 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs
        val day2Afternoon = baseHourStart + 2 * dayMs + (14 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs
        val day3Morning = baseHourStart + 3 * dayMs + (9 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs
        val day4Evening = baseHourStart + 4 * dayMs + (18 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs
        val day5Afternoon = baseHourStart + 5 * dayMs + (15 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs
        val day6Morning = baseHourStart + 6 * dayMs + (11 - cal.get(java.util.Calendar.HOUR_OF_DAY)) * hourMs

        val raw = listOf(
            CalendarEventItem(
                id = "demo_cal_1",
                title = "Physics Revision & Study Session",
                description = "Self-paced revision (ignored by auto-pause)",
                startEpochMs = todayPlus2H,
                endEpochMs = todayPlus2H + 45 * minMs,
                dayOffset = 0
            ),
            CalendarEventItem(
                id = "demo_cal_2",
                title = "Calculus II Live Lecture",
                description = "Integration by parts Q&A",
                startEpochMs = todayPlus4H,
                endEpochMs = todayPlus4H + 50 * minMs,
                dayOffset = 0
            ),
            CalendarEventItem(
                id = "demo_cal_3",
                title = "Study Group Project Meeting",
                description = "Weekly lab sync call",
                startEpochMs = day1Morning,
                endEpochMs = day1Morning + 30 * minMs,
                dayOffset = 1
            ),
            CalendarEventItem(
                id = "demo_cal_4",
                title = "Organic Chemistry Seminar",
                description = "Stereochemistry lab seminar",
                startEpochMs = day2Afternoon,
                endEpochMs = day2Afternoon + 60 * minMs,
                dayOffset = 2
            ),
            CalendarEventItem(
                id = "demo_cal_5",
                title = "مذاكرة البلاغة والأدب",
                description = "Self study homework block",
                startEpochMs = day3Morning,
                endEpochMs = day3Morning + 60 * minMs,
                dayOffset = 3
            ),
            CalendarEventItem(
                id = "demo_cal_6",
                title = "حصة الفيزياء المباشرة",
                description = "Live online physics class",
                startEpochMs = day4Evening,
                endEpochMs = day4Evening + 45 * minMs,
                dayOffset = 4
            ),
            CalendarEventItem(
                id = "demo_cal_7",
                title = "CS Mentor 1:1 Call",
                description = "Algorithms feedback meeting",
                startEpochMs = day5Afternoon,
                endEpochMs = day5Afternoon + 25 * minMs,
                dayOffset = 5
            ),
            CalendarEventItem(
                id = "demo_cal_8",
                title = "Biology Lab Class",
                description = "Cell respiration practical session",
                startEpochMs = day6Morning,
                endEpochMs = day6Morning + 60 * minMs,
                dayOffset = 6
            )
        )
        return raw.map { it.copy(category = classify(it.title, it.description)) }
    }
}

