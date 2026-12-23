package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.model.CalendarEventCategory
import com.example.model.CalendarEventItem
import com.example.model.CompletionKind
import com.example.model.StudySessionDoc
import com.example.model.StudyTaskDoc
import com.example.model.SubjectDoc
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.FrostedPillButton
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSubCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TimerRoyalBlue
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Smart matcher that automatically organizes Google Tasks and Google Calendar events
 * into the right Subject page (works across English, Arabic, and French).
 */
object SubjectAutoOrganizer {

    private val subjectAliases: Map<String, List<String>> = mapOf(
        "phys" to listOf("phys", "friction", "force", "wave", "optic", "quantum", "فيز", "احتكاك"),
        "math" to listOf("math", "calc", "algebra", "geom", "integral", "matrix", "رياض", "تفاضل", "تكامل", "جبر"),
        "chem" to listOf("chem", "organic", "atom", "acid", "mole", "كيم", "عضوي"),
        "bio" to listOf("bio", "cell", "gene", "dna", "anatomy", "أحي", "حيو", "خلي"),
        "hist" to listOf("hist", "war", "empire", "civil", "تار", "حضار"),
        "comp" to listOf("comp", "code", "algo", "prog", "cs", "software", "برمج", "حاس"),
        "arab" to listOf("arab", "عرب", "نحو", "أدب"),
        "fren" to listOf("fren", "fran", "فرن"),
        "engl" to listOf("engl", "انج", "إنج")
    )

    fun matchSubjectForText(subjects: List<SubjectDoc>, text: String): SubjectDoc? {
        val lower = text.lowercase()
        if (lower.isBlank()) return null

        // 1. Exact subject name or word >= 4 chars
        subjects.firstOrNull { subj ->
            val subjName = subj.name.lowercase().trim()
            if (subjName.length >= 3 && subjName in lower) return@firstOrNull true
            subjName.split(Regex("[\\s/&\\-,]+"))
                .filter { it.length >= 4 }
                .any { token -> token in lower }
        }?.let { return it }

        // 2. Multilingual topic alias hints
        return subjects.firstOrNull { subj ->
            val subjLower = subj.name.lowercase()
            subjectAliases.any { (stem, keywords) ->
                (stem in subjLower || keywords.any { it in subjLower }) &&
                    keywords.any { it in lower }
            }
        }
    }

    fun matchSubjectForTask(subjects: List<SubjectDoc>, task: StudyTaskDoc): SubjectDoc? {
        if (task.subjectId.isNotBlank()) {
            subjects.firstOrNull { it.id == task.subjectId }?.let { return it }
        }
        return matchSubjectForText(subjects, "${task.title} ${task.notes}")
    }

    fun matchSubjectForEvent(subjects: List<SubjectDoc>, event: CalendarEventItem): SubjectDoc? {
        return matchSubjectForText(subjects, "${event.title} ${event.description}")
    }

    fun tasksForSubject(subject: SubjectDoc, allSubjects: List<SubjectDoc>, tasks: List<StudyTaskDoc>): List<StudyTaskDoc> =
        tasks.filter { matchSubjectForTask(allSubjects, it)?.id == subject.id }

    fun eventsForSubject(subject: SubjectDoc, allSubjects: List<SubjectDoc>, events: List<CalendarEventItem>): List<CalendarEventItem> =
        events.filter { matchSubjectForEvent(allSubjects, it)?.id == subject.id }

    fun sessionsForSubject(subject: SubjectDoc, sessions: List<StudySessionDoc>): List<StudySessionDoc> =
        sessions.filter {
            it.subjectId == subject.id ||
                it.subjectName.equals(subject.name, ignoreCase = true)
        }
}

/**
 * Dedicated per-subject detail page featuring:
 * - Compact designed top banner tailored to the subject's color & icon
 * - Dual tabs: Plan & Tasks (chapters, Final Exam, auto-organized Google Tasks & Calendar)
 *   and Analytics (real subject-only stats, 7-day trend, tier breakdown, peak hours, Ask AI)
 */
@Composable
fun SubjectDetailScreen(
    subject: SubjectDoc,
    state: StudyTimeUiState,
    onBack: () -> Unit,
    onAddTask: (String, String, String, Long) -> Unit,
    onToggleTask: (StudyTaskDoc) -> Unit,
    onDeleteTask: (String) -> Unit,
    onLaunchFinalExam: (SubjectDoc, Int) -> Unit,
    onEditDueDate: (SubjectDoc) -> Unit,
    onStartFocusForSubject: (SubjectDoc) -> Unit,
    onAskSubjectAi: (String) -> Unit,
    onSyncNow: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {},
    onShareToKeep: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    var activeSubTab by remember { mutableIntStateOf(0) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskNotes by remember { mutableStateOf("") }

    val accent = Color(subject.colorHex)
    val totalChapters = subject.totalChapters.coerceAtLeast(1L).toInt()
    val checkedSet = state.completedChapterIndices[subject.id].orEmpty()
    val doneChapters = maxOf(subject.completedChapters.toInt(), checkedSet.size).coerceIn(0, totalChapters)
    val finalExamPassed = 1 in state.subjectExamSteps[subject.id].orEmpty()
    val dueDate = state.subjectDueDates[subject.id].orEmpty()

    val subjectTasks = remember(subject, state.subjects, state.tasks) {
        SubjectAutoOrganizer.tasksForSubject(subject, state.subjects, state.tasks)
    }
    val subjectEvents = remember(subject, state.subjects, state.calendarEvents) {
        SubjectAutoOrganizer.eventsForSubject(subject, state.subjects, state.calendarEvents)
    }
    val subjectSessions = remember(subject, state.sessions) {
        SubjectAutoOrganizer.sessionsForSubject(subject, state.sessions)
    }
    val timeFormat = remember { SimpleDateFormat("EEE · HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Small Designed Top Banner for this Subject
        item {
            SubjectCompactTopBanner(
                subject = subject,
                doneChapters = doneChapters,
                totalChapters = totalChapters,
                dueDate = dueDate,
                finalExamPassed = finalExamPassed,
                onBack = onBack,
                onEditDueDate = { onEditDueDate(subject) }
            )
        }

        // 2. Two-Tab Switcher: Plan & Tasks | Analytics
        item {
            GlassSegmentedControl(
                options = listOf(
                    0 to strings.subjectPlanTasksTab,
                    1 to strings.navAnalytics
                ),
                selected = activeSubTab,
                onSelect = { activeSubTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_detail_tab_switcher")
            )
        }

        if (activeSubTab == 0) {
            // Quick Start Focus Action + AI-checked Chapters + Single Final Exam
            item {
                FrostedGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = { onStartFocusForSubject(subject) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subject_start_focus_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.navFocus, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        FrostedPillButton(
                            onClick = { onEditDueDate(subject) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (dueDate.isNotBlank()) dueDate else strings.setDueDate,
                                color = DeepForestGreen,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // AI-checked Chapter Segments
                    val displaySteps = totalChapters.coerceAtMost(8)
                    val completedSegments = if (totalChapters <= 8) doneChapters else ((doneChapters.toFloat() / totalChapters) * displaySteps).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(displaySteps) { idx ->
                            val chapterNum = idx + 1
                            val isDone = if (totalChapters <= 8 && checkedSet.isNotEmpty()) {
                                chapterNum in checkedSet || idx < subject.completedChapters.toInt()
                            } else {
                                idx < completedSegments
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isDone) BotanicalEmerald else accent.copy(alpha = 0.16f))
                                    .border(
                                        0.8.dp,
                                        if (isDone) Color.White.copy(alpha = 0.7f) else accent.copy(alpha = 0.28f),
                                        RoundedCornerShape(50)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Text(
                            text = "$doneChapters/$totalChapters",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (doneChapters >= totalChapters) BotanicalEmerald else accent,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LiquidPurple, modifier = Modifier.size(13.dp))
                        Text(
                            text = strings.aiChecksChaptersHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Single Final Exam button
                    Surface(
                        onClick = { onLaunchFinalExam(subject, 1) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (finalExamPassed) BotanicalEmerald else Color.White.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (finalExamPassed) Color.White.copy(alpha = 0.9f) else accent.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("subject_detail_final_exam_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = if (finalExamPassed) Icons.Rounded.Check else Icons.Rounded.Quiz,
                                contentDescription = strings.finalExamLabel,
                                tint = if (finalExamPassed) Color.White else accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.finalExamLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (finalExamPassed) Color.White else DeepForestGreen
                            )
                        }
                    }
                }
            }

            // Google Tasks, Calendar & Keep Sync Bar (moved from Subjects Hub)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (state.googleTasksConfig.isConnected) MintDew.copy(alpha = 0.85f) else Color(0x99FFF3E0),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.googleTasksConfig.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (state.googleTasksConfig.isConnected) BotanicalEmerald else WarmAmberGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.googleTasksConfig.isConnected) {
                                    strings.connectedToGoogleTasks
                                } else {
                                    strings.localDemoSyncMode
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepForestGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassIconButton(
                            onClick = onShareToKeep,
                            tint = WarmAmberGold.copy(alpha = 0.16f),
                            borderColor = WarmAmberGold.copy(alpha = 0.4f),
                            modifier = Modifier.testTag("export_google_keep_button")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = strings.syncToKeepLabel,
                                tint = WarmAmberGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        GlassIconButton(
                            onClick = onOpenSyncSettings,
                            tint = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.testTag("tasks_settings_button")
                        ) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = strings.tasksSettings,
                                tint = DeepForestGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        GlassIconButton(
                            onClick = onSyncNow,
                            tint = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.testTag("sync_google_tasks_button")
                        ) {
                            if (state.isSyncingTasks) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = strings.syncNow,
                                    tint = BotanicalEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Auto-Organized Google Tasks for this Subject
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${subject.name} · ${strings.navTasks}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${subjectTasks.size}", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                }
            }

            // Inline Add Task linked to THIS subject
            item {
                FrostedGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it },
                            placeholder = { Text(strings.addTask, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(accent),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subject_inline_task_input")
                        )
                        GlassIconButton(
                            onClick = {
                                if (newTaskTitle.isNotBlank()) {
                                    onAddTask(newTaskTitle.trim(), newTaskNotes.trim(), subject.id, 1L)
                                    newTaskTitle = ""
                                    newTaskNotes = ""
                                }
                            },
                            tint = if (newTaskTitle.isNotBlank()) accent else Color.White.copy(alpha = 0.56f),
                            borderColor = accent.copy(alpha = 0.4f),
                            modifier = Modifier.testTag("subject_inline_task_add")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = strings.addTask,
                                tint = if (newTaskTitle.isNotBlank()) Color.White else accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (subjectTasks.isEmpty()) {
                item {
                    FrostedGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "No tasks matched ${subject.name} yet. Add one above or sync Google Tasks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            } else {
                items(subjectTasks, key = { "sd_task_${it.id}" }) { task ->
                    FrostedGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_item_${task.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleTask(task) },
                                modifier = Modifier.testTag("task_checkbox_${task.id}")
                            )
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (task.completed) MutedSlate else DeepForestGreen,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (task.notes.isNotBlank()) {
                                    Text(task.notes, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = CoralAlert)
                            }
                        }
                    }
                }
            }

            // Auto-Organized Google Calendar Events for this Subject
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = TimerRoyalBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${subject.name} · ${strings.googleCalendarTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${subjectEvents.size}", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                }
            }

            if (subjectEvents.isEmpty()) {
                item {
                    FrostedGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "No scheduled events matched ${subject.name} yet. Starting a focus session drops a Busy block here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            } else {
                items(subjectEvents, key = { "sd_cal_${it.id}" }) { event ->
                    val isFocusBusy = event.title.startsWith("Focus:", ignoreCase = true) ||
                        event.description.contains("Busy", ignoreCase = true)
                    val isMeeting = !isFocusBusy && event.category == CalendarEventCategory.MEETING_CLASS
                    val evAccent = when {
                        isFocusBusy -> BotanicalEmerald
                        isMeeting -> WarmAmberGold
                        else -> BotanicalEmerald
                    }
                    val badgeText = when {
                        isFocusBusy -> strings.busyBadgeLabel
                        isMeeting -> strings.meetingClassBadge.substringBefore(" ")
                        else -> strings.studyIgnoredBadge.substringBefore(" ")
                    }
                    val whenLabel = remember(event.startEpochMs) { timeFormat.format(Date(event.startEpochMs)) }
                    val durationMins = ((event.endEpochMs - event.startEpochMs) / 60_000L).toInt()

                    FrostedGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isFocusBusy) BotanicalEmerald else evAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = if (isFocusBusy) Color.White else evAccent, modifier = Modifier.size(17.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = DeepForestGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = listOfNotNull(
                                        whenLabel,
                                        durationMins.takeIf { it > 0 }?.let { "${it}m" }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isFocusBusy) BotanicalEmerald else evAccent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFocusBusy) Color.White else evAccent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // 2. Per-Subject Real Analytics Tab
            item {
                SubjectAnalyticsSection(
                    subject = subject,
                    sessions = subjectSessions,
                    aiReply = state.analyticsAi.replyText,
                    aiLoading = state.analyticsAi.isLoading,
                    aiError = state.analyticsAi.errorMessage,
                    onAskSubjectAi = {
                        onAskSubjectAi("Give me a concise progress analysis and study recommendation specifically for ${subject.name}.")
                    }
                )
            }
        }
    }
}

@Composable
private fun SubjectCompactTopBanner(
    subject: SubjectDoc,
    doneChapters: Int,
    totalChapters: Int,
    dueDate: String,
    finalExamPassed: Boolean,
    onBack: () -> Unit,
    onEditDueDate: () -> Unit
) {
    val strings = LocalStrings.current
    val accent = Color(subject.colorHex)
    val deeperAccent = Color(
        red = (accent.red * 0.65f).coerceIn(0f, 1f),
        green = (accent.green * 0.65f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .shadow(12.dp, shape, ambientColor = accent.copy(alpha = 0.35f), spotColor = accent.copy(alpha = 0.35f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent, deeperAccent)
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.48f), shape)
            .testTag("subject_top_banner")
    ) {
        // Decorative botanical waves & geometric rings tailored to the subject banner
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.height * 0.72f,
                center = Offset(size.width * 0.90f, size.height * 0.18f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.height * 0.50f,
                center = Offset(size.width * 0.16f, size.height * 1.05f)
            )
            val wave = Path().apply {
                moveTo(0f, size.height * 0.78f)
                quadraticTo(size.width * 0.32f, size.height * 0.58f, size.width * 0.64f, size.height * 0.80f)
                quadraticTo(size.width * 0.86f, size.height * 0.94f, size.width, size.height * 0.70f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(wave, color = Color.White.copy(alpha = 0.10f))
        }

        // Large soft watermark subject icon on the trailing edge
        Icon(
            imageVector = subjectIconForName(subject.iconName),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
                .size(68.dp)
                .alpha(0.22f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassIconButton(
                    onClick = onBack,
                    tint = Color.White.copy(alpha = 0.24f),
                    borderColor = Color.White.copy(alpha = 0.48f),
                    modifier = Modifier.testTag("subject_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.close,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onEditDueDate,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (dueDate.isNotBlank()) dueDate else "$doneChapters/$totalChapters ch",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (finalExamPassed) {
                        Surface(shape = CircleShape, color = BotanicalEmerald) {
                            Icon(Icons.Rounded.Check, contentDescription = strings.finalExamLabel, tint = Color.White, modifier = Modifier.padding(4.dp).size(14.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subject.currentChapterTitle.ifBlank {
                        "$doneChapters/$totalChapters · ${strings.chaptersLeftFormat.format((totalChapters - doneChapters).coerceAtLeast(0))}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SubjectAnalyticsSection(
    subject: SubjectDoc,
    sessions: List<StudySessionDoc>,
    aiReply: String,
    aiLoading: Boolean,
    aiError: String?,
    onAskSubjectAi: () -> Unit
) {
    val strings = LocalStrings.current
    val accent = Color(subject.colorHex)
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }

    val totalMinutes = sessions.sumOf { it.focusedMinutes.toInt() }
    val avgMinutes = if (sessions.isEmpty()) 0 else totalMinutes / sessions.size
    val fullCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.FULL }
    val minorEarlyCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.MINOR_EARLY }
    val earlyCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.SIGNIFICANT_EARLY }
    val quizCount = sessions.count { it.quizPassed }
    val completionPct = if (sessions.isEmpty()) 0 else (((fullCount + minorEarlyCount + quizCount) * 100f) / sessions.size).toInt().coerceAtMost(100)

    val weekTrend = remember(sessions) {
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val iso = dateFmt.format(cal.time)
            val mins = sessions.filter { it.studyDate == iso }.sumOf { it.focusedMinutes.toInt() }
            dayFmt.format(cal.time).take(3) to mins
        }
    }
    val maxTrend = (weekTrend.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Ask AI specifically about this Subject
        FrostedGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${strings.askAiProgressTitle} · ${subject.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepForestGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FrostedPillButton(
                    onClick = onAskSubjectAi,
                    modifier = Modifier.testTag("subject_ask_ai_button")
                ) {
                    if (aiLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Text(strings.askAiSendLabel, color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (aiReply.isNotBlank() || !aiError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassSubCard(
                    shape = RoundedCornerShape(14.dp),
                    tintColor = accent.copy(alpha = 0.08f),
                    borderColor = accent.copy(alpha = 0.25f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(
                        text = aiError ?: aiReply,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!aiError.isNullOrBlank()) CoralAlert else DeepForestGreen
                    )
                }
            }
        }

        // 4 Subject KPI Tiles
        FrostedGlassPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectMiniMetric(strings.totalStudyMinutes, "${totalMinutes}m", accent, Modifier.weight(1f))
                SubjectMiniMetric(strings.avgSessionLabel, "${avgMinutes}m", LiquidPurple, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectMiniMetric(strings.completionRateLabel, "$completionPct%", BotanicalEmerald, Modifier.weight(1f))
                SubjectMiniMetric(strings.sessionsCountLabel, "${sessions.size}", TimerRoyalBlue, Modifier.weight(1f))
            }
        }

        // 7-Day Real Focus Trend for THIS Subject
        FrostedGlassPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Text(
                text = "${subject.name} · ${strings.weeklyLabel}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DeepForestGreen
            )
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                val count = weekTrend.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = slotW * 0.50f
                val pts = mutableListOf<Offset>()
                weekTrend.forEachIndexed { idx, (_, mins) ->
                    val ratio = if (mins == 0) 0.05f else (mins.toFloat() / maxTrend.toFloat()).coerceIn(0.12f, 1f)
                    val h = size.height * ratio * 0.85f
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = size.height - h
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            if (mins == 0) listOf(Color(0x3394A3B8), Color(0x1894A3B8))
                            else listOf(accent, accent.copy(alpha = 0.55f))
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    pts.add(Offset(x + barW / 2f, y))
                }
                if (pts.size > 1) {
                    val p = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(p, color = accent, style = Stroke(width = 3f, cap = StrokeCap.Round))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                weekTrend.forEach { (label, _) ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubjectMiniMetric("Full", "$fullCount", BotanicalEmerald, Modifier.weight(1f))
                SubjectMiniMetric("≥80%", "$minorEarlyCount", TimerRoyalBlue, Modifier.weight(1f))
                SubjectMiniMetric("Early", "$earlyCount", CoralAlert, Modifier.weight(1f))
                SubjectMiniMetric("Quiz", "$quizCount", WarmAmberGold, Modifier.weight(1f))
            }
        }

        // Recent Sessions for this Subject
        if (sessions.isNotEmpty()) {
            sessions.take(5).forEach { sess ->
                FrostedGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sess.chapterTitle.ifBlank { sess.subjectName },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepForestGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sess.studyDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        }
                        Text(
                            text = "${sess.focusedMinutes}m · +${sess.pointsEarned} pts",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectMiniMetric(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    GlassSubCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        tintColor = tint.copy(alpha = 0.11f),
        borderColor = tint.copy(alpha = 0.25f),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
