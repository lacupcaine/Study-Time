package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.CalendarEventCategory
import com.example.model.CalendarEventItem
import com.example.model.GoogleTasksConfig
import com.example.model.RewardsEngine
import com.example.model.StudySessionDoc
import com.example.model.StudyTaskDoc
import com.example.model.SubjectDoc
import com.example.ui.components.AnimatedBotanicalTree
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.FrostedPillButton
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialogContainer
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSubCard
import com.example.ui.components.Isometric3DForestScene
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.TreeGrowthTier
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.LiquidPink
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

// ---------------------------------------------------------------------------
// 3. Subjects Hub: Chapters + 2 AI Exams Progress Bar, Due Dates,
//    Google Tasks, Google Calendar (Busy Focus Blocks) & Google Keep Export
//    (Zero top bar — pinned floating '+' buttons so no scrolling is needed)
// ---------------------------------------------------------------------------

private fun shareSubjectsToGoogleKeep(
    context: Context,
    state: StudyTimeUiState
) {
    val body = buildString {
        appendLine("Study Time — ${state.profile.todayMinutes} min focused today")
        appendLine("Streak: ${state.profile.currentStreak} days • Points: ${state.profile.totalPoints}")
        appendLine()
        appendLine("Subjects & Progress:")
        state.subjects.forEach { subj ->
            val passedExams = state.subjectExamSteps[subj.id].orEmpty()
            val exam1 = if (1 in passedExams) "✅" else "⬜"
            val exam2 = if (2 in passedExams) "✅" else "⬜"
            val due = state.subjectDueDates[subj.id].orEmpty()
            append("• ${subj.name}: ${subj.completedChapters}/${subj.totalChapters} chapters")
            if (due.isNotBlank()) append(" (Due: $due)")
            appendLine()
            appendLine("   AI Exam 1: $exam1   AI Exam 2: $exam2")
        }
        if (state.tasks.isNotEmpty()) {
            appendLine()
            appendLine("Google Tasks:")
            state.tasks.forEach { task ->
                val mark = if (task.completed) "✅" else "⬜"
                appendLine("$mark ${task.title}")
            }
        }
    }

    val keepIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Study Time — Subjects & Focus")
        putExtra(Intent.EXTRA_TEXT, body)
        setPackage("com.google.android.keep")
    }
    try {
        context.startActivity(keepIntent)
    } catch (_: ActivityNotFoundException) {
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Study Time — Subjects & Focus")
                putExtra(Intent.EXTRA_TEXT, body)
            },
            "Export to Google Keep"
        )
        context.startActivity(chooser)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoogleTasksPlannerScreen(
    state: StudyTimeUiState,
    onAddTask: (String, String, String, Long) -> Unit,
    onToggleTask: (StudyTaskDoc) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSaveGoogleCredentials: (String, String) -> Unit,
    onCompleteChapter: (SubjectDoc) -> Unit = {},
    onSetSubjectDueDate: (String, String) -> Unit = { _, _ -> },
    onSyncCalendarAndTasks: () -> Unit = onSyncNow,
    onSaveSubject: (SubjectDoc) -> Unit = {},
    onLaunchAiExam: (SubjectDoc, Int) -> Unit = { _, _ -> },
    onSyncSubjectsToGoogleTasks: () -> Unit = {},
    onOpenFocusForSubject: (SubjectDoc) -> Unit = {},
    onAskSubjectAi: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var showConfigDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var editingDueDateSubject by remember { mutableStateOf<SubjectDoc?>(null) }
    var openedSubjectId by remember { mutableStateOf<String?>(null) }

    val openedSubject = openedSubjectId?.let { id -> state.subjects.firstOrNull { it.id == id } }

    if (openedSubject != null) {
        SubjectDetailScreen(
            subject = openedSubject,
            state = state,
            onBack = { openedSubjectId = null },
            onAddTask = onAddTask,
            onToggleTask = onToggleTask,
            onDeleteTask = onDeleteTask,
            onLaunchFinalExam = onLaunchAiExam,
            onEditDueDate = { editingDueDateSubject = it },
            onStartFocusForSubject = onOpenFocusForSubject,
            onAskSubjectAi = onAskSubjectAi,
            onSyncNow = {
                onSyncCalendarAndTasks()
                onSyncSubjectsToGoogleTasks()
            },
            onOpenSyncSettings = { showConfigDialog = true },
            onShareToKeep = { shareSubjectsToGoogleKeep(context, state) },
            modifier = modifier
        )
    } else {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 700.dp
        val fabBottomPad = if (isTabletWide) 24.dp else 104.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Subjects to Finish with Chapters + 2 AI Exam Steps Progress Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = LiquidPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.subjectsToFinish,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DeepForestGreen
                        )
                    }
                    Text(
                        text = strings.chaptersAndExamsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.subjects.isEmpty()) {
                item {
                    FrostedGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(
                            text = strings.addSubject,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MutedSlate
                        )
                    }
                }
            } else {
                items(state.subjects, key = { "subj_plan_${it.id}" }) { subject ->
                    val accent = Color(subject.colorHex)
                    val total = subject.totalChapters.coerceAtLeast(1L).toInt()
                    val checkedSet = state.completedChapterIndices[subject.id].orEmpty()
                    val done = maxOf(subject.completedChapters.toInt(), checkedSet.size).coerceIn(0, total)
                    val remaining = (total - done).coerceAtLeast(0)
                    val dueDate = state.subjectDueDates[subject.id].orEmpty()
                    val finalExamPassed = 1 in state.subjectExamSteps[subject.id].orEmpty()
                    val matchedTasks = remember(state.tasks, state.subjects, subject.id) {
                        SubjectAutoOrganizer.tasksForSubject(subject, state.subjects, state.tasks)
                    }
                    val matchedEvents = remember(state.calendarEvents, state.subjects, subject.id) {
                        SubjectAutoOrganizer.eventsForSubject(subject, state.subjects, state.calendarEvents)
                    }
                    val subjectMins = remember(state.sessions, subject.id) {
                        SubjectAutoOrganizer.sessionsForSubject(subject, state.sessions).sumOf { it.focusedMinutes.toInt() }
                    }

                    FrostedGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { openedSubjectId = subject.id }
                            .testTag("tasks_subject_card_${subject.id}"),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        // Compact Subject accent top banner strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(accent, accent.copy(alpha = 0.45f))
                                    )
                                )
                        )

                        Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = subjectIconForName(subject.iconName),
                                    contentDescription = subject.name,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepForestGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subject.currentChapterTitle.ifBlank {
                                        strings.chaptersLeftFormat.format(remaining)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Target Finish Date Pill ("When")
                            Surface(
                                onClick = { editingDueDateSubject = subject },
                                shape = RoundedCornerShape(50),
                                color = if (dueDate.isNotBlank()) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.56f),
                                border = BorderStroke(
                                    1.dp,
                                    if (dueDate.isNotBlank()) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("subject_due_pill_${subject.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Event,
                                        contentDescription = strings.setDueDate,
                                        tint = if (dueDate.isNotBlank()) accent else MutedSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (dueDate.isNotBlank()) dueDate else strings.setDueDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (dueDate.isNotBlank()) DeepForestGreen else MutedSlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // AI-checked chapter progress bar (no manual clicking — checked automatically from Focus sessions!)
                        val displaySteps = total.coerceAtMost(8)
                        val completedSegments = if (total <= 8) done else ((done.toFloat() / total) * displaySteps).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeat(displaySteps) { idx ->
                                val chapterNum = idx + 1
                                val isChapterDone = if (total <= 8 && checkedSet.isNotEmpty()) {
                                    chapterNum in checkedSet || idx < subject.completedChapters.toInt()
                                } else {
                                    idx < completedSegments
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isChapterDone) BotanicalEmerald else accent.copy(alpha = 0.16f)
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            color = if (isChapterDone) Color.White.copy(alpha = 0.6f) else accent.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(50)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChapterDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "AI-checked chapter $chapterNum",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "$done/$total",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (done >= total) BotanicalEmerald else accent,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = LiquidPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.aiChecksChaptersHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Single Final Exam button (green + checkmark once passed!)
                        AiExamStepNode(
                            label = strings.finalExamLabel,
                            passed = finalExamPassed,
                            onClick = { onLaunchAiExam(subject, 1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("final_exam_step_${subject.id}")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Auto-organized counts + tap affordance into dedicated Subject page
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.googleTasksTitle,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${matchedTasks.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepForestGreen
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = strings.googleCalendarTitle,
                                        tint = TimerRoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${matchedEvents.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepForestGreen
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = strings.minutesPerSubjectLabel,
                                        tint = MutedSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${subjectMins}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepForestGreen
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = subject.name,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        }
                    }
                }
            }
        }

        // ONLY Floating Action Button on Subjects page: New Subject
        LiquidGlassButton(
            onClick = { showAddSubjectDialog = true },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = fabBottomPad)
                .shadow(12.dp, CircleShape)
                .testTag("fab_add_subject")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = strings.addSubject,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = strings.addSubject,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
    }

    if (showAddSubjectDialog) {
        AddSubjectQuickDialog(
            onDismiss = { showAddSubjectDialog = false },
            onSave = { newSubj, dueDate ->
                onSaveSubject(newSubj)
                if (dueDate.isNotBlank()) {
                    onSetSubjectDueDate(newSubj.id, dueDate)
                }
                showAddSubjectDialog = false
            }
        )
    }

    if (showConfigDialog) {
        GoogleTasksConfigDialog(
            config = state.googleTasksConfig,
            onDismiss = { showConfigDialog = false },
            onSave = { clientId, token ->
                onSaveGoogleCredentials(clientId, token)
                showConfigDialog = false
            }
        )
    }

    editingDueDateSubject?.let { subject ->
        SubjectDueDateDialog(
            subject = subject,
            currentDueDate = state.subjectDueDates[subject.id].orEmpty(),
            onDismiss = { editingDueDateSubject = null },
            onSave = { newDate ->
                onSetSubjectDueDate(subject.id, newDate)
                editingDueDateSubject = null
            }
        )
    }
}

@Composable
private fun AiExamStepNode(
    label: String,
    passed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (passed) BotanicalEmerald else Color.White.copy(alpha = 0.62f)
    val borderColor = if (passed) Color.White.copy(alpha = 0.85f) else LiquidPurple.copy(alpha = 0.35f)
    val contentColor = if (passed) Color.White else LiquidPurple

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = if (passed) Icons.Rounded.Check else Icons.Rounded.Quiz,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSubjectQuickDialog(
    onDismiss: () -> Unit,
    onSave: (SubjectDoc, String) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var chapterTitle by remember { mutableStateOf("") }
    var totalChaptersText by remember { mutableStateOf("8") }
    var dueDate by remember { mutableStateOf("") }
    val palette = remember {
        listOf(0xFF10B981L, 0xFF6366F1L, 0xFF0EA5E9L, 0xFFEC4899L, 0xFFF59E0BL, 0xFF8B5CF6L)
    }
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = strings.addSubject,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(strings.optionalSubjectLabel) },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(Color(selectedColor)),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_add_subject_name")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = chapterTitle,
            onValueChange = { chapterTitle = it },
            label = { Text(strings.optionalChapterHint) },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(Color(selectedColor)),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = totalChaptersText,
                onValueChange = { totalChaptersText = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text(strings.chapterProgress) },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(Color(selectedColor)),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text(strings.finishByLabel) },
                placeholder = { Text("YYYY-MM-DD") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(Color(selectedColor)),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            palette.forEach { hex ->
                val isSelected = selectedColor == hex
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 34.dp else 30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .then(if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier)
                        .clickable { selectedColor = hex }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(strings.cancel, color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
            }
            LiquidGlassButton(
                onClick = {
                    val total = totalChaptersText.toLongOrNull()?.coerceIn(1L, 30L) ?: 8L
                    val doc = SubjectDoc(
                        id = "sub_${System.currentTimeMillis()}",
                        name = name.trim(),
                        iconName = "menu_book",
                        colorHex = selectedColor,
                        totalChapters = total,
                        completedChapters = 0L,
                        currentChapterIndex = 1L,
                        currentChapterTitle = chapterTitle.trim()
                    )
                    onSave(doc, dueDate.trim())
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_add_subject_save")
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AddTaskQuickDialog(
    subjects: List<SubjectDoc>,
    defaultSubjectId: String,
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var linkedSubjectId by remember { mutableStateOf(defaultSubjectId) }

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = strings.addTask,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(strings.addTask) },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(BotanicalEmerald),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_task_title_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(strings.optionalChapterHint) },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(BotanicalEmerald),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (subjects.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjects.forEach { subj ->
                    GlassChip(
                        label = subj.name,
                        selected = linkedSubjectId == subj.id,
                        onClick = { linkedSubjectId = subj.id },
                        accentColor = Color(subj.colorHex)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(strings.cancel, color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
            }
            LiquidGlassButton(
                onClick = { onAdd(title.trim(), notes.trim(), linkedSubjectId) },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_task_submit_button")
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CalendarAgendaCard(
    event: CalendarEventItem,
    timeFormat: SimpleDateFormat,
    matchedSubject: SubjectDoc? = null,
    onOpenSubject: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val isFocusBusy = event.title.startsWith("Focus:", ignoreCase = true) ||
        event.description.contains("Busy", ignoreCase = true)
    val isMeeting = !isFocusBusy && event.category == CalendarEventCategory.MEETING_CLASS
    val accent = when {
        isFocusBusy -> BotanicalEmerald
        isMeeting -> WarmAmberGold
        else -> BotanicalEmerald
    }
    val badgeText = when {
        isFocusBusy -> strings.busyBadgeLabel
        isMeeting -> strings.meetingClassBadge.substringBefore(" ")
        else -> strings.studyIgnoredBadge.substringBefore(" ")
    }
    val whenLabel = remember(event.startEpochMs) {
        timeFormat.format(Date(event.startEpochMs))
    }

    FrostedGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isFocusBusy) BotanicalEmerald else accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (isFocusBusy) Color.White else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepForestGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val durationMins = ((event.endEpochMs - event.startEpochMs) / 60_000L).toInt()
                Text(
                    text = listOfNotNull(
                        whenLabel,
                        durationMins.takeIf { it > 0 }?.let { "${it}m" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                if (matchedSubject != null && onOpenSubject != null) {
                    val subjAccent = Color(matchedSubject.colorHex)
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        onClick = onOpenSubject,
                        shape = RoundedCornerShape(50),
                        color = subjAccent.copy(alpha = 0.14f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = matchedSubject.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = subjAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isFocusBusy) BotanicalEmerald else accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFocusBusy) Color.White else accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectDueDateDialog(
    subject: SubjectDoc,
    currentDueDate: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val strings = LocalStrings.current
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var dateText by remember { mutableStateOf(currentDueDate) }

    fun offsetDate(days: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        return dateFmt.format(cal.time)
    }

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = "${subject.name} · ${strings.finishByLabel}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Today" to offsetDate(0),
                "+3d" to offsetDate(3),
                "+1w" to offsetDate(7),
                "+2w" to offsetDate(14),
                "+1m" to offsetDate(30)
            ).forEach { (label, value) ->
                GlassChip(
                    label = label,
                    selected = dateText == value,
                    accentColor = Color(subject.colorHex),
                    onClick = { dateText = value }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = dateText,
            onValueChange = { dateText = it },
            label = { Text("YYYY-MM-DD") },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(Color(subject.colorHex)),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(
                onClick = { onSave("") },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.delete, color = CoralAlert, fontWeight = FontWeight.SemiBold)
            }
            LiquidGlassButton(
                onClick = { onSave(dateText) },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GoogleTasksConfigDialog(
    config: GoogleTasksConfig,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val strings = LocalStrings.current
    var clientId by remember { mutableStateOf(config.clientId) }
    var accessToken by remember { mutableStateOf(config.accessToken) }

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = strings.tasksSettings,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Connect directly to Google Tasks & Calendar API using your OAuth Client ID and Bearer Token, or leave blank for Local Demo Sync.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = clientId,
            onValueChange = { clientId = it },
            label = { Text("Google OAuth Client ID (Optional)") },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(BotanicalEmerald),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = accessToken,
            onValueChange = { accessToken = it },
            label = { Text("OAuth Bearer Token (Tasks & Calendar)") },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(BotanicalEmerald),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(strings.cancel, color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
            }
            LiquidGlassButton(
                onClick = { onSave(clientId, accessToken) },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Unified 3D Forest + Streaks + Full Analytics Hub (Zero top bar!)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyForestAndStreakScreen(
    state: StudyTimeUiState,
    onUpdateDailyGoal: (Int) -> Unit,
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    onAskAnalyticsAi: (String) -> Unit = {},
    onOpenSubjects: () -> Unit = {},
    onOpenLock: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onConnectGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var subjectFilter by remember { mutableStateOf<String?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    val filteredSessions = remember(state.sessions, subjectFilter) {
        if (subjectFilter == null) state.sessions
        else state.sessions.filter { it.subjectId == subjectFilter }
    }

    val goalProgress = (state.profile.todayMinutes.toFloat() /
        state.profile.dailyGoalMinutes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val streakMultiplier = RewardsEngine.streakMultiplierPercent(state.profile.currentStreak)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridCols = if (maxWidth >= 700.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Dual-Tab Liquid Glass Switcher: Forest | Analytics
            item {
                GlassSegmentedControl(
                    options = listOf(
                        0 to strings.navForest,
                        1 to strings.navAnalytics
                    ),
                    selected = selectedSubTab.coerceIn(0, 1),
                    onSelect = onSelectSubTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forest_analytics_tab_switcher")
                )
            }

            if (selectedSubTab == 1) {
                item {
                    AnalyticsOverviewSection(
                        state = state,
                        onAskAi = onAskAnalyticsAi
                    )
                }
            } else {
            // 1. Live Interactive 3D Isometric Forest Island (every tree grows!)
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Isometric3DForestScene(
                        sessions = filteredSessions,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Tiny discreet floating overflow menu orb (zero top bar)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        GlassIconButton(
                            onClick = { showMenu = true },
                            tint = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.testTag("forest_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = strings.edit,
                                tint = DeepForestGreen
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = Color(0xEBFFFFFF),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color.White)
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.navSubjects, color = DeepForestGreen) },
                                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = BotanicalEmerald) },
                                onClick = { showMenu = false; onOpenSubjects() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.navLock, color = DeepForestGreen) },
                                leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null, tint = BotanicalEmerald) },
                                onClick = { showMenu = false; onOpenLock() }
                            )
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            lang.nativeLabel,
                                            fontWeight = if (lang == state.language) FontWeight.Bold else FontWeight.Normal,
                                            color = if (lang == state.language) BotanicalEmerald else DeepForestGreen
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, tint = MutedSlate) },
                                    onClick = { showMenu = false; onSelectLanguage(lang) }
                                )
                            }
                            if (state.isDemoMode) {
                                DropdownMenuItem(
                                    text = { Text(strings.connectGoogleAccount, color = BotanicalEmerald, fontWeight = FontWeight.Bold) },
                                    onClick = { showMenu = false; onConnectGoogle() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.signOut, color = CoralAlert) },
                                leadingIcon = { Icon(Icons.Rounded.Logout, contentDescription = null, tint = CoralAlert) },
                                onClick = { showMenu = false; onSignOut() }
                            )
                        }
                    }
                }
            }

            // 2. Subject Filter Pills for both 3D Forest & Tree List
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassChip(
                        label = "All (${state.sessions.size})",
                        selected = subjectFilter == null,
                        accentColor = BotanicalEmerald,
                        onClick = { subjectFilter = null }
                    )
                    state.subjects.forEach { subj ->
                        GlassChip(
                            label = subj.name,
                            selected = subjectFilter == subj.id,
                            accentColor = Color(subj.colorHex),
                            onClick = { subjectFilter = if (subjectFilter == subj.id) null else subj.id }
                        )
                    }
                }
            }

            // 3. Streaks, Points & Daily Goal Glass Card
            item {
                FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = WarmAmberGold,
                            value = "${state.profile.currentStreak}d",
                            label = strings.daysStreak,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.EmojiEvents,
                            tint = LiquidPink,
                            value = "${state.profile.totalPoints}",
                            label = strings.totalPoints,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.Forest,
                            tint = BotanicalEmerald,
                            value = "${state.sessions.size}",
                            label = strings.plantedTrees,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.bestStreak}: ${state.profile.bestStreak}d · +$streakMultiplier%",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepForestGreen
                        )
                        Text(
                            text = "${state.profile.todayMinutes}/${state.profile.dailyGoalMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = BotanicalEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = BotanicalEmerald,
                        trackColor = MintDew
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")
                        val activeDays = state.profile.currentStreak.toInt().coerceIn(0, 7)
                        dayLabels.forEachIndexed { idx, day ->
                            val lit = idx >= (7 - activeDays)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (lit) BotanicalEmerald else Color.White.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day,
                                    color = if (lit) Color.White else MutedSlate,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90, 120).forEach { goal ->
                            GlassChip(
                                label = "${goal}m",
                                selected = state.profile.dailyGoalMinutes == goal.toLong(),
                                accentColor = BotanicalEmerald,
                                onClick = { onUpdateDailyGoal(goal) }
                            )
                        }
                    }
                }
            }

            // 4. Individual Planted Trees & Flowers Grid
            item {
                val rows = filteredSessions.chunked(gridCols)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { session ->
                                ForestTreeCard(
                                    session = session,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < gridCols) {
                                repeat(gridCols - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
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

@Composable
private fun StatBadgeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    GlassSubCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        tintColor = tint.copy(alpha = 0.14f),
        borderColor = tint.copy(alpha = 0.32f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DeepForestGreen)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ForestTreeCard(
    session: StudySessionDoc,
    modifier: Modifier = Modifier
) {
    val tier = session.resolvedTreeTier()
    val accent = Color(session.subjectColorHex)
    val strings = LocalStrings.current
    val tierLabel = when (tier) {
        TreeGrowthTier.GOLDEN_VERIFIED -> "Golden Verified"
        TreeGrowthTier.MATURE_TREE -> "Mature Tree"
        TreeGrowthTier.YOUNG_TREE -> "Young Tree"
        TreeGrowthTier.SAPLING -> strings.smallFlowerLabel
    }

    FrostedGlassPanel(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedBotanicalTree(
                progress = when (tier) {
                    TreeGrowthTier.SAPLING -> 0.35f
                    TreeGrowthTier.YOUNG_TREE -> 0.72f
                    TreeGrowthTier.MATURE_TREE, TreeGrowthTier.GOLDEN_VERIFIED -> 1.0f
                },
                accentColor = accent,
                tier = tier,
                modifier = Modifier.fillMaxSize().padding(8.dp)
            )
            if (session.quizPassed) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Quiz Verified",
                    tint = WarmAmberGold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = session.subjectName,
            style = MaterialTheme.typography.titleSmall,
            color = DeepForestGreen,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${session.focusedMinutes}m · +${session.pointsEarned} pts",
            style = MaterialTheme.typography.labelMedium,
            color = BotanicalEmerald,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = tierLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (tier == TreeGrowthTier.GOLDEN_VERIFIED) WarmAmberGold else MutedSlate
        )
    }
}
