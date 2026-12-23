package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.model.CompletionKind
import com.example.model.StudySessionDoc
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSubCard
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.TimerRoyalBlue
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AnalyticsRange { WEEKLY, MONTHLY, ALL }

@Composable
fun AnalyticsScreen(
    state: StudyTimeUiState,
    onAskAi: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnalyticsOverviewSection(state = state, onAskAi = onAskAi)
        }
    }
}

/**
 * Real, detailed analytics dashboard computed strictly from actual sessions, subjects,
 * chapter completions, Final Exam status, and streaks — plus live Ask-AI Progress Coach.
 */
@Composable
fun AnalyticsOverviewSection(
    state: StudyTimeUiState,
    onAskAi: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var range by remember { mutableStateOf(AnalyticsRange.WEEKLY) }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val filteredSessions = remember(state.sessions, range) {
        if (range == AnalyticsRange.ALL) {
            state.sessions
        } else {
            val daysBack = if (range == AnalyticsRange.WEEKLY) 6 else 29
            val cutoffCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysBack)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val cutoffIso = dateFmt.format(cutoffCal.time)
            state.sessions.filter { s ->
                val d = s.studyDate
                d.isBlank() || d >= cutoffIso
            }
        }
    }

    val totalMinutes = filteredSessions.sumOf { it.focusedMinutes.toInt() }
    val totalHoursLabel = remember(totalMinutes) {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        if (h > 0) "${h}h ${m}m" else "${m}m"
    }
    val avgMinutes = if (filteredSessions.isEmpty()) 0 else totalMinutes / filteredSessions.size
    val fullCompletedCount = filteredSessions.count { it.resolvedCompletionKind() == CompletionKind.FULL }
    val minorEarlyCount = filteredSessions.count { it.resolvedCompletionKind() == CompletionKind.MINOR_EARLY }
    val earlyCount = filteredSessions.count { it.resolvedCompletionKind() == CompletionKind.SIGNIFICANT_EARLY }
    val quizVerifiedCount = filteredSessions.count { it.quizPassed }
    val completionRatePercent = if (filteredSessions.isEmpty()) 0 else {
        (((fullCompletedCount + minorEarlyCount + quizVerifiedCount) * 100f) / filteredSessions.size)
            .toInt()
            .coerceAtMost(100)
    }

    val totalChapters = state.subjects.sumOf { it.totalChapters.toInt() }.coerceAtLeast(0)
    val completedChaptersTotal = state.subjects.sumOf { subj ->
        val checkedCount = state.completedChapterIndices[subj.id]?.size ?: 0
        maxOf(subj.completedChapters.toInt(), checkedCount).coerceAtMost(subj.totalChapters.toInt())
    }
    val finalExamsPassed = state.subjects.count { subj ->
        1 in state.subjectExamSteps[subj.id].orEmpty()
    }

    // Real trend buckets directly from studyDate (zero fake filler numbers)
    val trendSeries = remember(filteredSessions, range) {
        when (range) {
            AnalyticsRange.WEEKLY -> {
                val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
                (6 downTo 0).map { offset ->
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
                    val iso = dateFmt.format(cal.time)
                    val label = dayFmt.format(cal.time).take(3)
                    val mins = filteredSessions.filter { it.studyDate == iso }.sumOf { it.focusedMinutes.toInt() }
                    label to mins
                }
            }

            AnalyticsRange.MONTHLY -> {
                (3 downTo 0).map { weekOffset ->
                    val endCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -(weekOffset * 7)) }
                    val startCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -(weekOffset * 7 + 6)) }
                    val startIso = dateFmt.format(startCal.time)
                    val endIso = dateFmt.format(endCal.time)
                    val mins = filteredSessions.filter { it.studyDate in startIso..endIso }.sumOf { it.focusedMinutes.toInt() }
                    "W${4 - weekOffset}" to mins
                }
            }

            AnalyticsRange.ALL -> {
                val grouped = filteredSessions.groupBy { it.studyDate.take(7).ifBlank { "Now" } }
                    .toSortedMap()
                    .entries
                    .toList()
                    .takeLast(6)
                if (grouped.isEmpty()) listOf("Now" to 0)
                else grouped.map { (ym, list) -> ym.takeLast(2) to list.sumOf { it.focusedMinutes.toInt() } }
            }
        }
    }

    // Real subject breakdown
    val subjectStats = remember(state.subjects, filteredSessions, state.completedChapterIndices, state.subjectExamSteps) {
        val map = mutableMapOf<String, Pair<Int, Color>>()
        filteredSessions.forEach { s ->
            val prev = map[s.subjectName]
            map[s.subjectName] = ((prev?.first ?: 0) + s.focusedMinutes.toInt()) to Color(s.subjectColorHex)
        }
        state.subjects.forEach { subj ->
            if (subj.name !in map) {
                map[subj.name] = 0 to Color(subj.colorHex)
            }
        }
        map.entries.map { (name, pair) ->
            val subj = state.subjects.firstOrNull { it.name.equals(name, ignoreCase = true) }
            val checkedCount = subj?.let { state.completedChapterIndices[it.id]?.size ?: 0 } ?: 0
            val doneCh = subj?.let { maxOf(it.completedChapters.toInt(), checkedCount).coerceAtMost(it.totalChapters.toInt()) } ?: 0
            val totalCh = subj?.totalChapters?.toInt() ?: 0
            val examPassed = subj != null && 1 in state.subjectExamSteps[subj.id].orEmpty()
            SubjectAnalyticsRow(name, pair.first, pair.second, doneCh, totalCh, examPassed)
        }.sortedByDescending { it.minutes }
    }

    // Real peak productivity hours from session createdAt timestamps
    val hourBuckets = remember(filteredSessions) {
        val counts = IntArray(4) // Morning, Afternoon, Evening, Night
        var hasTimestampCount = 0
        filteredSessions.forEach { s ->
            val createdDate = s.createdAt?.toDate()
            if (createdDate != null) {
                hasTimestampCount++
                val h = Calendar.getInstance().apply { time = createdDate }.get(Calendar.HOUR_OF_DAY)
                when (h) {
                    in 6..11 -> counts[0] += s.focusedMinutes.toInt()
                    in 12..16 -> counts[1] += s.focusedMinutes.toInt()
                    in 17..21 -> counts[2] += s.focusedMinutes.toInt()
                    else -> counts[3] += s.focusedMinutes.toInt()
                }
            }
        }
        listOf(
            "6–12" to counts[0],
            "12–17" to counts[1],
            "17–22" to counts[2],
            "22–6" to counts[3]
        ) to hasTimestampCount
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isTabletWide = maxWidth >= 680.dp

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // 1. Live AI Progress Coach ("Ask AI about your progress")
            AskAiProgressCard(
                state = state,
                onAskAi = onAskAi
            )

            // 2. Range Switcher & Detailed 6-Metric KPI Grid
            FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassSegmentedControl(
                        options = listOf(
                            AnalyticsRange.WEEKLY to strings.weeklyLabel,
                            AnalyticsRange.MONTHLY to strings.monthlyLabel,
                            AnalyticsRange.ALL to strings.allTimeLabel
                        ),
                        selected = range,
                        onSelect = { range = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            title = strings.totalStudyMinutes,
                            value = totalHoursLabel,
                            tint = TimerRoyalBlue,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.avgSessionLabel,
                            value = "${avgMinutes}m",
                            tint = LiquidPurple,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.completionRateLabel,
                            value = "$completionRatePercent%",
                            tint = BotanicalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            title = strings.daysStreak,
                            value = "${state.profile.currentStreak}d",
                            tint = WarmAmberGold,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.chaptersDoneLabel,
                            value = "$completedChaptersTotal/$totalChapters",
                            tint = LiquidPink,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.finalExamsPassedLabel,
                            value = "$finalExamsPassed/${state.subjects.size}",
                            tint = BotanicalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Real Trend Chart & Completion Tier Breakdown
            if (isTabletWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CompletionAndStreakCard(
                        completionRatePercent = completionRatePercent,
                        currentStreak = state.profile.currentStreak,
                        bestStreak = state.profile.bestStreak,
                        trendSeries = trendSeries,
                        fullCount = fullCompletedCount,
                        minorEarlyCount = minorEarlyCount,
                        earlyCount = earlyCount,
                        quizVerifiedCount = quizVerifiedCount,
                        modifier = Modifier.weight(1f)
                    )
                    SubjectMinutesChartCard(
                        title = strings.minutesPerSubjectLabel,
                        rows = subjectStats,
                        totalMinutes = totalMinutes,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                CompletionAndStreakCard(
                    completionRatePercent = completionRatePercent,
                    currentStreak = state.profile.currentStreak,
                    bestStreak = state.profile.bestStreak,
                    trendSeries = trendSeries,
                    fullCount = fullCompletedCount,
                    minorEarlyCount = minorEarlyCount,
                    earlyCount = earlyCount,
                    quizVerifiedCount = quizVerifiedCount,
                    modifier = Modifier.fillMaxWidth()
                )
                SubjectMinutesChartCard(
                    title = strings.minutesPerSubjectLabel,
                    rows = subjectStats,
                    totalMinutes = totalMinutes,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Real Peak Productivity Hours
            PeakProductivityHoursCard(
                title = strings.peakHoursLabel,
                buckets = hourBuckets.first,
                hasTimestamps = hourBuckets.second > 0
            )
        }
    }
}

private data class SubjectAnalyticsRow(
    val name: String,
    val minutes: Int,
    val color: Color,
    val doneChapters: Int,
    val totalChapters: Int,
    val finalExamPassed: Boolean
)

@Composable
private fun AskAiProgressCard(
    state: StudyTimeUiState,
    onAskAi: (String) -> Unit
) {
    val strings = LocalStrings.current
    val ai = state.analyticsAi
    var inputText by remember { mutableStateOf("") }
    val quickPrompts = remember(state.language) {
        when (state.language) {
            com.example.localization.AppLanguage.AR -> listOf(
                "كيف أدائي هذا الأسبوع؟",
                "ما المادة التي تحتاج تركيز أكثر؟",
                "أعطني خطة لأيامي القادمة"
            )
            com.example.localization.AppLanguage.FR -> listOf(
                "Comment je progresse ?",
                "Quelle matière prioriser ?",
                "Fais-moi un plan cette semaine"
            )
            com.example.localization.AppLanguage.EN -> listOf(
                "How am I doing?",
                "Which subject needs focus?",
                "Plan my next 3 days"
            )
        }
    }

    FrostedGlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_ai_coach_card"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(LiquidPurple.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = strings.askAiProgressTitle,
                    tint = LiquidPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = strings.askAiProgressTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DeepForestGreen
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                GlassChip(
                    label = prompt,
                    selected = false,
                    accentColor = LiquidPurple,
                    onClick = { onAskAi(prompt) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        strings.askAiInputHint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(LiquidPurple),
                modifier = Modifier
                    .weight(1f)
                    .testTag("analytics_ai_input")
            )
            GlassIconButton(
                onClick = {
                    val q = inputText.trim()
                    if (q.isNotBlank()) {
                        onAskAi(q)
                        inputText = ""
                    }
                },
                tint = if (inputText.isNotBlank()) LiquidPurple else Color.White.copy(alpha = 0.56f),
                borderColor = LiquidPurple.copy(alpha = 0.4f),
                modifier = Modifier.testTag("analytics_ai_send_button")
            ) {
                if (ai.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LiquidPurple
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.askAiSendLabel,
                        tint = if (inputText.isNotBlank()) Color.White else LiquidPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (ai.replyText.isNotBlank() || !ai.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassSubCard(
                shape = RoundedCornerShape(16.dp),
                tintColor = if (!ai.errorMessage.isNullOrBlank()) CoralAlert.copy(alpha = 0.1f) else LiquidPurple.copy(alpha = 0.08f),
                borderColor = if (!ai.errorMessage.isNullOrBlank()) CoralAlert.copy(alpha = 0.35f) else LiquidPurple.copy(alpha = 0.25f),
                contentPadding = PaddingValues(12.dp)
            ) {
                if (!ai.errorMessage.isNullOrBlank()) {
                    Text(
                        text = ai.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert
                    )
                } else {
                    Text(
                        text = ai.replyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepForestGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    GlassSubCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        tintColor = tint.copy(alpha = 0.14f),
        borderColor = tint.copy(alpha = 0.32f),
        contentPadding = PaddingValues(10.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubjectMinutesChartCard(
    title: String,
    rows: List<SubjectAnalyticsRow>,
    totalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val maxMins = (rows.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
    FrostedGlassPanel(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = LiquidPurple, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepForestGreen)
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (rows.isEmpty()) {
            Text("Complete a study session to see subject analytics.", color = MutedSlate)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    val sharePct = if (totalMinutes <= 0) 0 else ((row.minutes * 100f) / totalMinutes).toInt()
                    val frac by animateFloatAsState(
                        targetValue = (row.minutes.toFloat() / maxMins.toFloat()).coerceIn(if (row.minutes > 0) 0.06f else 0.02f, 1f),
                        animationSpec = tween(700, easing = FastOutSlowInEasing),
                        label = "bar_${row.name}"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = row.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (row.finalExamPassed) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BotanicalEmerald
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Final Exam Passed",
                                            tint = Color.White,
                                            modifier = Modifier.padding(2.dp).size(11.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${row.minutes}m ($sharePct%) · ${row.doneChapters}/${row.totalChapters} ch",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = row.color
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = row.color,
                            trackColor = row.color.copy(alpha = 0.14f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionAndStreakCard(
    completionRatePercent: Int,
    currentStreak: Long,
    bestStreak: Long,
    trendSeries: List<Pair<String, Int>>,
    fullCount: Int,
    minorEarlyCount: Int,
    earlyCount: Int,
    quizVerifiedCount: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val maxTrend = (trendSeries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    FrostedGlassPanel(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.streakHistoryLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepForestGreen)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarmAmberGold, modifier = Modifier.size(18.dp))
                Text("${currentStreak}d (Best ${bestStreak}d)", style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = MintDew,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(BotanicalEmerald, TimerElectricCyan, LiquidPink)),
                        startAngle = -90f,
                        sweepAngle = (completionRatePercent / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$completionRatePercent%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepForestGreen
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                ) {
                    val count = trendSeries.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = slotW * 0.52f
                    val points = mutableListOf<Offset>()

                    trendSeries.forEachIndexed { idx, (_, value) ->
                        val ratio = if (value == 0) 0.05f else (value.toFloat() / maxTrend.toFloat()).coerceIn(0.1f, 1f)
                        val barH = size.height * ratio * 0.85f
                        val x = idx * slotW + (slotW - barW) / 2f
                        val y = size.height - barH
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                if (value == 0) listOf(Color(0x3394A3B8), Color(0x2294A3B8))
                                else listOf(LiquidPurple, LiquidPink)
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        points.add(Offset(x + barW / 2f, y))
                    }

                    if (points.size > 1) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { p -> lineTo(p.x, p.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = TimerElectricCyan,
                            style = Stroke(width = 3f, cap = StrokeCap.Round)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    trendSeries.forEach { (label, _) ->
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Session tier breakdown pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TierCountBadge("Full", fullCount, BotanicalEmerald, Modifier.weight(1f))
            TierCountBadge("≥80%", minorEarlyCount, TimerRoyalBlue, Modifier.weight(1f))
            TierCountBadge("Early", earlyCount, CoralAlert, Modifier.weight(1f))
            TierCountBadge("Verified", quizVerifiedCount, WarmAmberGold, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TierCountBadge(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeakProductivityHoursCard(
    title: String,
    buckets: List<Pair<String, Int>>,
    hasTimestamps: Boolean
) {
    val maxVal = (buckets.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TimerRoyalBlue, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepForestGreen)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (!hasTimestamps) {
            Text(
                text = "Time-of-day distribution builds automatically from your logged focus sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            buckets.forEach { (label, mins) ->
                val intensity = if (mins == 0) 0.08f else (mins.toFloat() / maxVal.toFloat()).coerceIn(0.2f, 1f)
                GlassSubCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = TimerRoyalBlue.copy(alpha = 0.06f + 0.24f * intensity),
                    borderColor = Color.White.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepForestGreen
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }
            }
        }
    }
}
