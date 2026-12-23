package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.model.CalendarAutoPauseState
import com.example.model.CalendarEventCategory
import com.example.model.CalendarEventItem
import com.example.model.StudyTaskDoc
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.FrostedPillButton
import com.example.ui.components.GlassDialogContainer
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.VibrantBlueLiquidGlassCard
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun InSessionScheduleAndTasksModal(
    state: StudyTimeUiState,
    onDismiss: () -> Unit,
    onSyncNow: () -> Unit,
    onSaveOAuthCredentials: (String, String) -> Unit,
    onToggleTask: (StudyTaskDoc) -> Unit,
    onAddTask: (String, String, String, Long) -> Unit,
    onSimulateMeetingNow: () -> Unit,
    onSimulateStudyEventNow: () -> Unit
) {
    val strings = LocalStrings.current
    var showOAuthDialog by remember { mutableStateOf(false) }
    var quickTaskTitle by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val dayBuckets = remember(state.calendarEvents) {
        (0..6).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val label = when (offset) {
                0 -> "Today · ${dayFmt.format(cal.time)}"
                1 -> "Tomorrow · ${dayFmt.format(cal.time)}"
                else -> dayFmt.format(cal.time)
            }
            val dayEvents = state.calendarEvents
                .filter { it.dayOffset == offset }
                .sortedBy { it.startEpochMs }
            Triple(offset, label, dayEvents)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD90F172A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            FrostedGlassPanel(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = BotanicalEmerald)
                        Column {
                            Text(
                                text = strings.scheduleTasksTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepForestGreen
                            )
                            Text(
                                text = if (state.googleTasksConfig.isConnected) strings.connectedCalendarTasks else strings.localDemoSyncMode,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.googleTasksConfig.isConnected) BotanicalEmerald else LiquidPurple
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showOAuthDialog = true }, modifier = Modifier.size(44.dp).testTag("schedule_oauth_btn")) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.connectOAuthScopes, tint = DeepForestGreen)
                        }
                        IconButton(onClick = onSyncNow, modifier = Modifier.size(44.dp).testTag("schedule_sync_now_btn")) {
                            Icon(Icons.Rounded.Sync, contentDescription = strings.syncNow, tint = BotanicalEmerald)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp).testTag("close_schedule_drawer_btn")) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = DeepForestGreen)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Interactive Auto-Pause Verifier Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrostedPillButton(
                        onClick = onSimulateMeetingNow,
                        tint = WarmAmberGold.copy(alpha = 0.22f),
                        borderColor = WarmAmberGold,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("simulate_meeting_autopause_btn")
                    ) {
                        Text(
                            text = strings.testAutoPauseMeeting,
                            color = DeepForestGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FrostedPillButton(
                        onClick = onSimulateStudyEventNow,
                        tint = MintDew.copy(alpha = 0.72f),
                        borderColor = BotanicalEmerald,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("simulate_study_ignored_btn")
                    ) {
                        Text(
                            text = strings.testIgnoreStudyEvent,
                            color = DeepForestGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Unified 7-Day Rolling Agenda (Calendar Events + Tasks Together)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick-Add Study Task inside drawer
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickTaskTitle,
                                onValueChange = { quickTaskTitle = it },
                                placeholder = { Text(strings.addTask) },
                                shape = RoundedCornerShape(18.dp),
                                colors = glassTextFieldColors(BotanicalEmerald),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_quick_task_input")
                            )
                            IconButton(
                                onClick = {
                                    if (quickTaskTitle.isNotBlank()) {
                                        onAddTask(
                                            quickTaskTitle,
                                            "",
                                            state.selectedSubjectId,
                                            state.selectedSubject?.currentChapterIndex ?: 1L
                                        )
                                        quickTaskTitle = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(BotanicalEmerald)
                                    .testTag("drawer_quick_task_add_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.addTask, tint = Color.White)
                            }
                        }
                    }

                    dayBuckets.forEach { (offset, dayLabel, events) ->
                        item(key = "day_$offset") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MintDew),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepForestGreen
                                    )

                                    if (events.isEmpty() && offset > 0) {
                                        Text(
                                            text = "No scheduled events — clear focus window",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MutedSlate
                                        )
                                    } else {
                                        events.forEach { ev ->
                                            CalendarEventRow(ev = ev, timeFmt = timeFmt)
                                        }
                                    }

                                    // Show active Google Tasks unified on Today's agenda card
                                    if (offset == 0 && state.tasks.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = strings.googleTasksTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = LiquidPurple
                                        )
                                        state.tasks.forEach { task ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = task.completed,
                                                    onCheckedChange = { onToggleTask(task) }
                                                )
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                                    ),
                                                    color = if (task.completed) MutedSlate else DeepForestGreen,
                                                    modifier = Modifier.weight(1f)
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
    }

    if (showOAuthDialog) {
        CalendarAndTasksOAuthDialog(
            initialClientId = state.googleTasksConfig.clientId,
            initialToken = state.googleTasksConfig.accessToken,
            onDismiss = { showOAuthDialog = false },
            onSave = { cid, tok ->
                onSaveOAuthCredentials(cid, tok)
                showOAuthDialog = false
            }
        )
    }
}

@Composable
private fun CalendarEventRow(
    ev: CalendarEventItem,
    timeFmt: SimpleDateFormat
) {
    val strings = LocalStrings.current
    val startStr = remember(ev.startEpochMs) { timeFmt.format(Date(ev.startEpochMs)) }
    val endStr = remember(ev.endEpochMs) { timeFmt.format(Date(ev.endEpochMs)) }

    val (badgeLabel, badgeColor) = when (ev.category) {
        CalendarEventCategory.MEETING_CLASS -> strings.meetingClassBadge to WarmAmberGold
        CalendarEventCategory.STUDY_IGNORED -> strings.studyIgnoredBadge to BotanicalEmerald
        CalendarEventCategory.GENERAL -> "Event" to MutedSlate
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = badgeColor.copy(alpha = 0.11f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ev.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DeepForestGreen
                )
                Text(
                    text = "$startStr – $endStr · $badgeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ev.category == CalendarEventCategory.MEETING_CLASS) Color(0xFF9A5B00) else BotanicalEmerald
                )
            }
            Icon(
                imageVector = if (ev.category == CalendarEventCategory.MEETING_CLASS) Icons.Rounded.NotificationsActive else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CalendarAndTasksOAuthDialog(
    initialClientId: String,
    initialToken: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val strings = LocalStrings.current
    var clientId by remember { mutableStateOf(initialClientId) }
    var token by remember { mutableStateOf(initialToken) }

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = strings.connectOAuthScopes,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = strings.oauthScopesHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Scopes:\n• https://www.googleapis.com/auth/calendar.readonly\n• https://www.googleapis.com/auth/tasks",
            style = MaterialTheme.typography.labelSmall,
            color = BotanicalEmerald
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
            value = token,
            onValueChange = { token = it },
            label = { Text("OAuth Bearer Token") },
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
                onClick = { onSave(clientId, token) },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Liquid-Glass Notification Modal shown automatically the moment an important
 * Google Calendar Meeting or Class starts during an active focus session.
 */
@Composable
fun CalendarAutoPauseDialog(
    autoPause: CalendarAutoPauseState,
    onResumeEarly: () -> Unit,
    onResumeAfterEnded: () -> Unit
) {
    val event = autoPause.activeEvent ?: return
    val strings = LocalStrings.current
    val lang = LocalAppLanguage.current
    val endFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val endTimeLabel = remember(event.endEpochMs) { endFmt.format(Date(event.endEpochMs)) }

    val countdownText = remember(autoPause.pauseRemainingSeconds) {
        val m = autoPause.pauseRemainingSeconds / 60
        val s = autoPause.pauseRemainingSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    val localizedBody = when (lang) {
        AppLanguage.AR -> "بدأ موعد \"${event.title}\"! أوقف تطبيق وقت الدراسة مؤقتك لحين انتهاء الحدث (حتى $endTimeLabel) مع الحفاظ الكامل على تقدمك وشجرتك."
        AppLanguage.FR -> "Votre événement « ${event.title} » a commencé ! Study Time a mis votre minuteur en pause jusqu'à $endTimeLabel tout en préservant votre progression."
        AppLanguage.EN -> "Your ${event.title} has started! Study Time has paused your timer for the duration of this event (until $endTimeLabel) while preserving your progress."
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC0A1628))
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            VibrantBlueLiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (autoPause.eventEndedReadyToResume) Icons.Rounded.CheckCircle else Icons.Rounded.EventBusy,
                            contentDescription = null,
                            tint = if (autoPause.eventEndedReadyToResume) Color(0xFF34D399) else GoldenLeaf,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = if (autoPause.eventEndedReadyToResume) strings.resumeStudyReady else strings.autoPauseModalTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = localizedBody,
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )

                    if (!autoPause.eventEndedReadyToResume) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.autoPauseRemainingLabel,
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = countdownText,
                                    color = TimerElectricCyan,
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        LiquidGlassButton(
                            onClick = onResumeEarly,
                            modifier = Modifier.fillMaxWidth().testTag("resume_early_calendar_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                            Text(strings.resumeStudyEarly, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = onResumeAfterEnded,
                            modifier = Modifier.fillMaxWidth().testTag("resume_after_calendar_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                            Text(strings.resume, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
