package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.localization.LocalStrings
import com.example.model.AmbientTrack
import com.example.model.PomodoroPhase
import com.example.model.StudyMode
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
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.TreeGrowthTier
import com.example.ui.components.VibrantBlueLiquidGlassCard
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AuroraLavender
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraSky
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.FrostedBorderLight
import com.example.ui.theme.FrostedSurfaceLight
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OledPitchBlack
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.TimerGlowSky
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeUiState
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MIN_TIMER_MINUTES = 15
private const val MAX_TIMER_MINUTES = 120
private const val TIMER_STEP_MINUTES = 5

/**
 * Ultra-simple liquid-glass Focus page:
 * 1) Dial duration with an interactive circular glass slider
 * 2) Tap Start -> optional glass modal asks for Task, Subject, and Chapter
 */
@Composable
fun FocusStageScreen(
    state: StudyTimeUiState,
    onSelectSubject: (String) -> Unit,
    onSaveSubject: (SubjectDoc) -> Unit,
    onConfigureSession: (StudyMode, Int, Int, Int, Int) -> Unit,
    onStartSession: () -> Unit,
    onStartSessionWithTitle: (String) -> Unit = { onStartSession() },
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val snappedInitial = remember(state.focus.plannedMinutes) {
        snapMinutes(state.focus.plannedMinutes)
    }
    var selectedMinutes by remember { mutableIntStateOf(snappedInitial) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var showPreStartDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.focus.plannedMinutes) {
        if (!isDraggingSlider) {
            selectedMinutes = snapMinutes(state.focus.plannedMinutes)
        }
    }

    val formattedTime = remember(selectedMinutes) {
        String.format(Locale.US, "%02d:00", selectedMinutes)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        val isWideTablet = maxWidth >= 700.dp
        val isShortLandscape = maxWidth >= 520.dp && maxHeight < 460.dp
        // Always reserve space cleanly above the floating bottom bar on phones
        val bottomBarClearance = if (isWideTablet) 24.dp else 98.dp
        val safeHeight = (maxHeight - bottomBarClearance - 24.dp).coerceAtLeast(220.dp)
        val safeWidth = (maxWidth - 40.dp).coerceAtLeast(200.dp)

        if (isShortLandscape) {
            val dialSize = minOf(safeHeight * 0.88f, safeWidth * 0.44f).coerceIn(136.dp, 280.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = bottomBarClearance),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularGlassTimerSlider(
                    minutes = selectedMinutes,
                    dialSize = dialSize,
                    onDragStateChanged = { dragging -> isDraggingSlider = dragging },
                    onMinutesChange = { mins ->
                        if (mins != selectedMinutes) {
                            selectedMinutes = mins
                            onConfigureSession(
                                StudyMode.CUSTOM,
                                mins,
                                1,
                                state.focus.pomodoroStudyMinutes,
                                state.focus.pomodoroBreakMinutes
                            )
                        }
                    },
                    modifier = Modifier.testTag("circular_timer_slider")
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 46.sp,
                            lineHeight = 52.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = DeepForestGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("timer_display_readout")
                    )

                    LiquidGlassButton(
                        onClick = {
                            onConfigureSession(
                                StudyMode.CUSTOM,
                                selectedMinutes,
                                1,
                                state.focus.pomodoroStudyMinutes,
                                state.focus.pomodoroBreakMinutes
                            )
                            showPreStartDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp),
                        modifier = Modifier
                            .widthIn(min = 190.dp)
                            .testTag("start_task_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.startTask,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = strings.startTask,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // Exact proportional budget guarantees Dial + Time + Start Button ALL fit above the floating nav bar
            val compactVert = safeHeight < 500.dp
            val gapAfterDial = if (compactVert) 14.dp else 22.dp
            val gapAfterTime = if (compactVert) 16.dp else 24.dp
            val readoutSize = when {
                isWideTablet -> 62.sp
                compactVert -> 40.sp
                safeWidth < 330.dp -> 44.sp
                else -> 50.sp
            }
            val readoutReserve = if (compactVert) 52.dp else 68.dp
            val buttonReserve = if (compactVert) 54.dp else 60.dp
            val maxDialHeight = (safeHeight - readoutReserve - buttonReserve - gapAfterDial - gapAfterTime - 16.dp)
                .coerceAtLeast(136.dp)
            val maxDialWidth = safeWidth * (if (isWideTablet) 0.56f else 0.80f)
            val dialSize = minOf(maxDialWidth, maxDialHeight).coerceIn(136.dp, if (isWideTablet) 340.dp else 300.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = if (compactVert) 8.dp else 16.dp,
                            bottom = bottomBarClearance
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularGlassTimerSlider(
                        minutes = selectedMinutes,
                        dialSize = dialSize,
                        onDragStateChanged = { dragging -> isDraggingSlider = dragging },
                        onMinutesChange = { mins ->
                            if (mins != selectedMinutes) {
                                selectedMinutes = mins
                                onConfigureSession(
                                    StudyMode.CUSTOM,
                                    mins,
                                    1,
                                    state.focus.pomodoroStudyMinutes,
                                    state.focus.pomodoroBreakMinutes
                                )
                            }
                        },
                        modifier = Modifier.testTag("circular_timer_slider")
                    )

                    Spacer(modifier = Modifier.height(gapAfterDial))

                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = readoutSize,
                            lineHeight = readoutSize * 1.12f,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = DeepForestGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("timer_display_readout")
                    )

                    Spacer(modifier = Modifier.height(gapAfterTime))

                    LiquidGlassButton(
                        onClick = {
                            onConfigureSession(
                                StudyMode.CUSTOM,
                                selectedMinutes,
                                1,
                                state.focus.pomodoroStudyMinutes,
                                state.focus.pomodoroBreakMinutes
                            )
                            showPreStartDialog = true
                        },
                        contentPadding = PaddingValues(
                            horizontal = if (compactVert) 34.dp else 44.dp,
                            vertical = if (compactVert) 12.dp else 16.dp
                        ),
                        modifier = Modifier
                            .widthIn(min = 200.dp)
                            .testTag("start_task_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.startTask,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = strings.startTask,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showPreStartDialog) {
        PreSessionSetupDialog(
            selectedMinutes = selectedMinutes,
            subjects = state.subjects,
            tasks = state.tasks.filter { !it.completed },
            onDismiss = { showPreStartDialog = false },
            onSkipAndStart = {
                showPreStartDialog = false
                onStartSessionWithTitle("")
            },
            onConfirmAndStart = { chosenSubject, chapterInput ->
                val trimmedTitle = chapterInput.trim()
                if (chosenSubject != null) {
                    onSelectSubject(chosenSubject.id)
                    if (trimmedTitle.isNotEmpty()) {
                        onSaveSubject(chosenSubject.copy(currentChapterTitle = trimmedTitle))
                    }
                }
                showPreStartDialog = false
                onStartSessionWithTitle(trimmedTitle)
            }
        )
    }
}

private fun snapMinutes(raw: Int): Int {
    val clamped = raw.coerceIn(MIN_TIMER_MINUTES, MAX_TIMER_MINUTES)
    return (((clamped.toFloat() / TIMER_STEP_MINUTES).roundToInt()) * TIMER_STEP_MINUTES)
        .coerceIn(MIN_TIMER_MINUTES, MAX_TIMER_MINUTES)
}

/**
 * Interactive round circular liquid-glass timer dial (15..120 min, 5-min steps).
 * Sweeps clockwise from 12 o'clock with gentle haptics and a live-growing flower/tree inside.
 */
@Composable
private fun CircularGlassTimerSlider(
    minutes: Int,
    dialSize: Dp,
    onDragStateChanged: (Boolean) -> Unit,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val range = (MAX_TIMER_MINUTES - MIN_TIMER_MINUTES).toFloat()
    val rawFraction = ((minutes - MIN_TIMER_MINUTES) / range).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "dialFraction"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "dialAura")
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )

    val treeTier = when {
        minutes >= 100 -> TreeGrowthTier.GOLDEN_VERIFIED
        minutes >= 60 -> TreeGrowthTier.MATURE_TREE
        minutes >= 25 -> TreeGrowthTier.YOUNG_TREE
        else -> TreeGrowthTier.SAPLING
    }
    val treeProgress = when {
        minutes >= 100 -> 1f
        minutes >= 60 -> 0.82f + ((minutes - 60f) / 35f) * 0.14f
        minutes >= 25 -> 0.55f + ((minutes - 25f) / 30f) * 0.23f
        else -> 0.34f + ((minutes - 15f) / 10f) * 0.14f
    }.coerceIn(0.32f, 1f)

    var lastReportedMinutes by remember { mutableIntStateOf(minutes) }
    LaunchedEffect(minutes) {
        lastReportedMinutes = minutes
    }

    fun updateFromOffset(pos: Offset, size: Size, isDragging: Boolean) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val dx = pos.x - center.x
        val dy = pos.y - center.y
        // Angle clockwise from 12 o'clock (0..360)
        var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
        if (angleDeg < 0f) angleDeg += 360f
        val fraction = (angleDeg / 360f).coerceIn(0f, 1f)
        var nextMinutes = snapMinutes((MIN_TIMER_MINUTES + fraction * range).roundToInt())

        // Prevent jarring wrap-around jumps across 12 o'clock while dragging
        if (isDragging) {
            val delta = nextMinutes - lastReportedMinutes
            if (delta > 65) {
                nextMinutes = MIN_TIMER_MINUTES
            } else if (delta < -65) {
                nextMinutes = MAX_TIMER_MINUTES
            }
        }

        if (nextMinutes != lastReportedMinutes) {
            lastReportedMinutes = nextMinutes
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onMinutesChange(nextMinutes)
        }
    }

    Box(
        modifier = modifier
            .size(dialSize)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromOffset(
                        pos = offset,
                        size = Size(size.width.toFloat(), size.height.toFloat()),
                        isDragging = false
                    )
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onDragStateChanged(true)
                        updateFromOffset(
                            pos = offset,
                            size = Size(size.width.toFloat(), size.height.toFloat()),
                            isDragging = false
                        )
                    },
                    onDragEnd = { onDragStateChanged(false) },
                    onDragCancel = { onDragStateChanged(false) },
                    onDrag = { change, _ ->
                        change.consume()
                        updateFromOffset(
                            pos = change.position,
                            size = Size(size.width.toFloat(), size.height.toFloat()),
                            isDragging = true
                        )
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Background soft breathing ambient aura behind the frosted well
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuroraSky.copy(alpha = 0.28f),
                        AuroraLavender.copy(alpha = 0.18f),
                        AuroraRose.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (size.minDimension * 0.52f) * auraPulse
                ),
                radius = (size.minDimension * 0.52f) * auraPulse,
                center = center
            )
        }

        // Frosted inner glass well with animated growing tree
        val innerDiameter = dialSize * 0.66f
        Box(
            modifier = Modifier
                .size(innerDiameter)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.78f),
                            AuroraMint.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.46f)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.45f),
                            AuroraSky.copy(alpha = 0.45f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedBotanicalTree(
                progress = treeProgress,
                accentColor = BotanicalEmerald,
                tier = treeTier,
                isPaused = false,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(dialSize * 0.08f)
            )
        }

        // Outer glass track, radial ticks, liquid gradient arc, and draggable glass thumb
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = (size.minDimension * 0.075f).coerceIn(14.dp.toPx(), 26.dp.toPx())
            val radius = (size.minDimension / 2f) - strokeWidth * 0.95f
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Frosted glass track ring fill
            drawCircle(
                color = Color.White.copy(alpha = 0.44f),
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth)
            )

            // Outer & inner luminous glass rim hairlines
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = radius + strokeWidth / 2f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = radius - strokeWidth / 2f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle clock tick marks (24 steps around the dial)
            for (i in 0 until 24) {
                val isMajor = i % 6 == 0
                val rad = Math.toRadians((i * 15.0) - 90.0)
                val innerTick = radius - strokeWidth * (if (isMajor) 0.30f else 0.16f)
                val outerTick = radius + strokeWidth * (if (isMajor) 0.30f else 0.16f)
                drawLine(
                    color = if (isMajor) DeepForestGreen.copy(alpha = 0.28f) else DeepForestGreen.copy(alpha = 0.12f),
                    start = Offset(
                        center.x + (innerTick * cos(rad)).toFloat(),
                        center.y + (innerTick * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerTick * cos(rad)).toFloat(),
                        center.y + (outerTick * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Sweeping liquid-glass gradient arc (always clockwise from 12 o'clock)
            val sweepAngle = (animatedFraction * 360f).coerceAtLeast(10f)
            val arcGradient = Brush.linearGradient(
                colors = listOf(
                    BotanicalEmerald,
                    TimerElectricCyan,
                    LiquidPurple,
                    LiquidPink
                ),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            )

            // Soft glow halo underneath active arc
            drawArc(
                color = LiquidPurple.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth + 10.dp.toPx(), cap = StrokeCap.Round)
            )

            // Crisp active liquid gradient arc
            drawArc(
                brush = arcGradient,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 0.88f, cap = StrokeCap.Round)
            )

            // Subtle specular highlight along active arc center
            drawArc(
                color = Color.White.copy(alpha = 0.36f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 0.26f, cap = StrokeCap.Round)
            )

            // Interactive glowing frosted glass thumb orb
            val thumbAngleRad = Math.toRadians((animatedFraction * 360.0) - 90.0)
            val thumbCenter = Offset(
                center.x + (radius * cos(thumbAngleRad)).toFloat(),
                center.y + (radius * sin(thumbAngleRad)).toFloat()
            )
            val thumbRadius = strokeWidth * 0.72f

            // Soft halo behind thumb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPink.copy(alpha = 0.45f),
                        LiquidPurple.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = thumbCenter,
                    radius = thumbRadius * 1.9f
                ),
                radius = thumbRadius * 1.9f,
                center = thumbCenter
            )
            // White liquid glass orb body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        Color(0xFFF3ECFF),
                        LiquidPurple.copy(alpha = 0.32f)
                    ),
                    center = Offset(thumbCenter.x - thumbRadius * 0.28f, thumbCenter.y - thumbRadius * 0.28f),
                    radius = thumbRadius * 1.3f
                ),
                radius = thumbRadius,
                center = thumbCenter
            )
            // Colored jewel dot inside thumb
            drawCircle(
                brush = Brush.linearGradient(listOf(LiquidViolet, LiquidPink)),
                radius = thumbRadius * 0.40f,
                center = thumbCenter
            )
            // Crisp white rim
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = thumbCenter,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

/**
 * Optional pre-start frosted glass dialog triggered when the user clicks Start.
 * Lets the student optionally attach a Task, Subject, and Chapter/Section — or skip right in.
 */
@Composable
private fun PreSessionSetupDialog(
    selectedMinutes: Int,
    subjects: List<SubjectDoc>,
    tasks: List<StudyTaskDoc>,
    onDismiss: () -> Unit,
    onSkipAndStart: () -> Unit,
    onConfirmAndStart: (SubjectDoc?, String) -> Unit
) {
    val strings = LocalStrings.current
    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var chapterText by remember { mutableStateOf("") }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val accentColor = Color(selectedSubject?.colorHex ?: 0xFF7C3AEDL)
    val formattedTime = remember(selectedMinutes) {
        String.format(Locale.US, "%02d:00", selectedMinutes)
    }

    GlassDialogContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with duration badge + optional title + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassSubCard(
                    shape = RoundedCornerShape(50),
                    tintColor = LiquidPurple.copy(alpha = 0.14f),
                    borderColor = LiquidPurple.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = LiquidPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DeepForestGreen
                        )
                    }
                }

                Text(
                    text = strings.sessionDetailsOptional,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepForestGreen,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                GlassIconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("prestart_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = DeepForestGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Optional Task Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = BotanicalEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.optionalTaskLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepForestGreen
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = strings.noneLabel,
                        selected = selectedTaskId == null,
                        onClick = { selectedTaskId = null },
                        accentColor = BotanicalEmerald,
                        modifier = Modifier.testTag("prestart_task_none")
                    )
                    tasks.forEach { task ->
                        GlassChip(
                            label = task.title,
                            selected = selectedTaskId == task.id,
                            onClick = {
                                selectedTaskId = task.id
                                if (chapterText.isBlank()) {
                                    chapterText = task.title
                                }
                                if (selectedSubjectId == null && task.subjectId.isNotBlank() &&
                                    subjects.any { it.id == task.subjectId }
                                ) {
                                    selectedSubjectId = task.subjectId
                                }
                            },
                            accentColor = BotanicalEmerald,
                            modifier = Modifier.testTag("prestart_task_${task.id}")
                        )
                    }
                }
            }

            // Optional Subject Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = LiquidPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.optionalSubjectLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepForestGreen
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = strings.noneLabel,
                        selected = selectedSubjectId == null,
                        onClick = { selectedSubjectId = null },
                        accentColor = LiquidPurple,
                        modifier = Modifier.testTag("prestart_subject_none")
                    )
                    subjects.forEach { subject ->
                        val subjectColor = Color(subject.colorHex)
                        GlassChip(
                            label = subject.name,
                            selected = selectedSubjectId == subject.id,
                            onClick = { selectedSubjectId = subject.id },
                            accentColor = subjectColor,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(subjectColor)
                                )
                            },
                            modifier = Modifier.testTag("prestart_subject_${subject.id}")
                        )
                    }
                }
            }

            // Optional Session Name (AI automatically checks off matching chapters when finished!)
            OutlinedTextField(
                value = chapterText,
                onValueChange = { chapterText = it },
                label = { Text(strings.sessionNameLabel) },
                placeholder = if (!selectedSubject?.currentChapterTitle.isNullOrBlank()) {
                    { Text(selectedSubject?.currentChapterTitle.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prestart_chapter_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Actions: Skip & Start | Start
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedPillButton(
                    onClick = onSkipAndStart,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prestart_skip_button")
                ) {
                    Text(
                        text = strings.skipAndStart,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepForestGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LiquidGlassButton(
                    onClick = { onConfirmAndStart(selectedSubject, chapterText) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prestart_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = strings.startTask,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.startTask,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmbientSoundPlayerContent(
    selectedTrack: AmbientTrack,
    isPlaying: Boolean,
    volume: Float,
    darkStage: Boolean,
    onSelectTrack: (AmbientTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSetVolume: (Float) -> Unit
) {
    val strings = LocalStrings.current
    val tracks = listOf(
        Triple(AmbientTrack.RAIN, strings.trackRain, Icons.Rounded.WaterDrop),
        Triple(AmbientTrack.FOREST_BIRDS, strings.trackBirds, Icons.Rounded.Forest),
        Triple(AmbientTrack.COFFEE_SHOP, strings.trackCafe, Icons.Rounded.LocalCafe),
        Triple(AmbientTrack.LOFI_BEATS, strings.trackLofi, Icons.Rounded.MusicNote)
    )

    val contentColor = if (darkStage) Color.White else DeepForestGreen
    val secondaryColor = if (darkStage) Color.White.copy(alpha = 0.78f) else MutedSlate

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (darkStage) TimerElectricCyan else BotanicalEmerald
            )
            Text(
                text = if (isPlaying) "Playing" else "Paused",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = secondaryColor
            )
        }
        GlassIconButton(
            onClick = onTogglePlayPause,
            tint = if (isPlaying) BotanicalEmerald.copy(alpha = 0.88f) else (if (darkStage) Color.White.copy(alpha = 0.22f) else MintDew.copy(alpha = 0.65f)),
            modifier = Modifier.testTag("ambient_play_pause_button")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) strings.pause else strings.resume,
                tint = if (isPlaying) Color.White else contentColor
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tracks.forEach { (track, label, icon) ->
            val isSelected = selectedTrack == track
            GlassChip(
                label = label,
                selected = isSelected,
                darkSurface = darkStage,
                accentColor = BotanicalEmerald,
                onClick = { onSelectTrack(track) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = when {
                            isSelected -> BotanicalEmerald
                            darkStage -> Color.White.copy(alpha = 0.82f)
                            else -> MutedSlate
                        },
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("ambient_track_${track.name.lowercase()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = strings.volumeLabel,
            tint = secondaryColor,
            modifier = Modifier.size(18.dp)
        )
        Slider(
            value = volume,
            onValueChange = onSetVolume,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = if (darkStage) Color.White else BotanicalEmerald,
                activeTrackColor = if (darkStage) TimerElectricCyan else BotanicalEmerald,
                inactiveTrackColor = if (darkStage) Color.White.copy(alpha = 0.28f) else MintDew
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("ambient_volume_slider")
        )
        Text(
            text = "${(volume * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = secondaryColor
        )
    }
}

@Composable
fun AmbientSoundPlayerCard(
    selectedTrack: AmbientTrack,
    isPlaying: Boolean,
    volume: Float,
    darkStage: Boolean,
    onSelectTrack: (AmbientTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSetVolume: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    FrostedGlassPanel(
        modifier = modifier.fillMaxWidth(),
        tintColor = if (darkStage) Color(0x30FFFFFF) else FrostedSurfaceLight,
        accentBorderColor = if (darkStage) Color.White.copy(alpha = 0.42f) else FrostedBorderLight,
        contentPadding = PaddingValues(16.dp)
    ) {
        AmbientSoundPlayerContent(
            selectedTrack = selectedTrack,
            isPlaying = isPlaying,
            volume = volume,
            darkStage = darkStage,
            onSelectTrack = onSelectTrack,
            onTogglePlayPause = onTogglePlayPause,
            onSetVolume = onSetVolume
        )
    }
}

/**
 * Full-Screen Active Focus Stage featuring glassmorphic chrome over live nature wallpaper.
 */
@Composable
fun ActiveFocusOverlayScreen(
    state: StudyTimeUiState,
    onSwipeRevealTime: () -> Unit,
    onTogglePinTime: () -> Unit,
    onTogglePause: () -> Unit,
    onSkipPomodoroBreak: () -> Unit,
    onFinishEarly: () -> Unit,
    onAbandon: () -> Unit,
    onToggleOledAod: (Boolean) -> Unit,
    onRefreshScenery: () -> Unit,
    onOpenAllowedAppsSheet: () -> Unit,
    onSimulateLeaveApp: () -> Unit,
    onSelectAmbientTrack: (AmbientTrack) -> Unit,
    onToggleAmbientPlayPause: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenScheduleDrawer: () -> Unit
) {
    val strings = LocalStrings.current
    val focus = state.focus
    val subject = state.selectedSubject
    val subjectColor = Color(subject?.colorHex ?: 0xFF10B981L)
    var showAmbientDialog by remember { mutableStateOf(false) }

    val totalPhaseSeconds = when {
        focus.studyMode == StudyMode.POMODORO && focus.pomodoroPhase == PomodoroPhase.BREAK ->
            focus.pomodoroBreakMinutes * 60
        else -> focus.plannedMinutes * 60
    }.coerceAtLeast(1)

    val phaseProgress = 1f - (focus.remainingSeconds.toFloat() / totalPhaseSeconds.toFloat())
    val formattedTime = remember(focus.remainingSeconds) {
        val m = focus.remainingSeconds / 60
        val s = focus.remainingSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    // Ken Burns subtle motion for Live Nature Wallpaper
    val kenBurnsTransition = rememberInfiniteTransition(label = "kenBurns")
    val bgScale by kenBurnsTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgScale"
    )

    if (focus.isOledAodEnabled) {
        val aodDrift by kenBurnsTransition.animateFloat(
            initialValue = -10f,
            targetValue = 10f,
            animationSpec = infiniteRepeatable(
                animation = tween(11000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aodDrift"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledPitchBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onToggleOledAod(false) })
                }
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .offset { IntOffset(aodDrift.roundToInt(), (aodDrift * 0.6f).roundToInt()) }
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    text = if (focus.pomodoroPhase == PomodoroPhase.BREAK) strings.pomodoroBreakPhase else subject?.name.orEmpty(),
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = formattedTime,
                    color = Color(0xFF93C5FD),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                    fontWeight = FontWeight.Bold
                )
                AnimatedContent(
                    targetState = focus.currentQuote,
                    transitionSpec = {
                        (fadeIn(tween(600)) + slideInVertically { it / 4 }) togetherWith fadeOut(tween(400))
                    },
                    label = "aodQuote"
                ) { quote ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "“${quote.text}”",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "— ${quote.author}",
                            color = Color.White.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    onClick = { onToggleOledAod(false) },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("exit_oled_aod_button")
                ) {
                    Text(
                        text = strings.exitAodMode,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
        }
        return
    }

    // Active Focus Stage with Live Landscape Nature Wallpaper
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0F2B24), Color(0xFF1B4332), Color(0xFF2D1E3E))
                    )
                )
        )
        AsyncImage(
            model = focus.wallpaperUrl,
            contentDescription = strings.refreshScenery,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(bgScale)
                .alpha(0.68f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x880B1D19),
                            Color(0x5512242F),
                            Color(0xAA101727)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val availableHeight = maxHeight
            val isCompactHeight = availableHeight < 700.dp
            val sectionGap = if (isCompactHeight) 8.dp else 12.dp
            val treeHaloSize = (availableHeight * if (isCompactHeight) 0.23f else 0.27f)
                .coerceIn(140.dp, 212.dp)
            val timerCardHeight = if (isCompactHeight) 98.dp else 116.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                // 1. Top bar: Compact Subject glass pill + 4 quick GlassIconButtons (Sound, Wallpaper, AOD, Apps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (focus.pomodoroPhase == PomodoroPhase.BREAK) Icons.Rounded.Bedtime else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = GoldenLeaf,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (focus.pomodoroPhase == PomodoroPhase.BREAK) {
                                    strings.pomodoroBreakTitle
                                } else {
                                    subject?.name.orEmpty().ifBlank { strings.navFocus }
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        GlassIconButton(
                            onClick = { showAmbientDialog = true },
                            tint = if (focus.isAmbientPlaying) {
                                BotanicalEmerald.copy(alpha = 0.55f)
                            } else {
                                Color.White.copy(alpha = 0.20f)
                            },
                            borderColor = if (focus.isAmbientPlaying) {
                                TimerElectricCyan.copy(alpha = 0.85f)
                            } else {
                                Color.White.copy(alpha = 0.48f)
                            },
                            modifier = Modifier.testTag("open_ambient_sound_button")
                        ) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = strings.ambientSoundsTitle,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        GlassIconButton(
                            onClick = onRefreshScenery,
                            tint = Color.White.copy(alpha = 0.20f),
                            borderColor = Color.White.copy(alpha = 0.48f),
                            modifier = Modifier.testTag("refresh_scenery_button")
                        ) {
                            Icon(
                                Icons.Rounded.Landscape,
                                contentDescription = strings.refreshScenery,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        GlassIconButton(
                            onClick = { onToggleOledAod(true) },
                            tint = Color.White.copy(alpha = 0.20f),
                            borderColor = Color.White.copy(alpha = 0.48f),
                            modifier = Modifier.testTag("oled_aod_button")
                        ) {
                            Icon(
                                Icons.Rounded.Bedtime,
                                contentDescription = strings.oledAodMode,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        GlassIconButton(
                            onClick = onOpenAllowedAppsSheet,
                            tint = Color.White.copy(alpha = 0.20f),
                            borderColor = Color.White.copy(alpha = 0.48f),
                            modifier = Modifier.testTag("allowed_apps_quick_button")
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                contentDescription = strings.allowedAppsTitle,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Upcoming Meeting/Class Heads-Up Banner (only when active)
                val headsUp = state.calendarAutoPause.upcomingWarningEvent
                AnimatedVisibility(visible = headsUp != null) {
                    if (headsUp != null) {
                        FrostedGlassPanel(
                            tintColor = WarmAmberGold.copy(alpha = 0.30f),
                            accentBorderColor = GoldenLeaf.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calendar_headsup_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = GoldenLeaf,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${strings.upcomingEventHeadsUp} (${state.calendarAutoPause.upcomingStartsInSeconds}s): ${headsUp.title}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Pomodoro cycle pips + Skip Break
                if (focus.studyMode == StudyMode.POMODORO) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${if (focus.pomodoroPhase == PomodoroPhase.STUDY) strings.pomodoroStudyPhase else strings.pomodoroBreakPhase} · ${focus.completedPomodoroCycles + 1}/${focus.targetPomodoroCycles}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                repeat(focus.targetPomodoroCycles) { idx ->
                                    val filled = idx < focus.completedPomodoroCycles ||
                                        (idx == focus.completedPomodoroCycles && focus.pomodoroPhase == PomodoroPhase.BREAK)
                                    val current = idx == focus.completedPomodoroCycles && focus.pomodoroPhase == PomodoroPhase.STUDY
                                    Box(
                                        modifier = Modifier
                                            .size(if (current) 9.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    filled -> GoldenLeaf
                                                    current -> TimerElectricCyan
                                                    else -> Color.White.copy(alpha = 0.35f)
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        if (focus.pomodoroPhase == PomodoroPhase.BREAK) {
                            Surface(
                                onClick = onSkipPomodoroBreak,
                                shape = RoundedCornerShape(50),
                                color = TimerElectricCyan.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("skip_break_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text(strings.skipBreak, color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // 2. Centered Botanical Halo + Compact Live Quote (flexible weight so zero scrolling!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(treeHaloSize)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.4.dp, Color.White.copy(alpha = 0.38f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { phaseProgress.coerceIn(0.02f, 1f) },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            color = subjectColor,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            strokeWidth = 5.dp
                        )
                        AnimatedBotanicalTree(
                            progress = phaseProgress,
                            accentColor = subjectColor,
                            isPaused = focus.isPaused,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(treeHaloSize * 0.12f)
                        )
                    }

                    // Compact live quote right below the tree halo
                    AnimatedContent(
                        targetState = focus.currentQuote,
                        transitionSpec = {
                            (fadeIn(tween(500)) + slideInVertically { it / 4 }) togetherWith fadeOut(tween(300))
                        },
                        label = "liveQuote"
                    ) { quote ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "“${quote.text}”",
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "— ${quote.author}",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. Clean Blurred Liquid Glass Timer Card with Swipe-to-Reveal
                SwipeToRevealBlueTimerCard(
                    formattedTime = formattedTime,
                    isRevealed = focus.isTimeRevealed,
                    isPinned = focus.isTimePinned,
                    swipeHint = strings.swipeToRevealTime,
                    pinLabel = strings.pinTimer,
                    cardHeight = timerCardHeight,
                    onSwipeReveal = onSwipeRevealTime,
                    onTogglePin = onTogglePinTime
                )

                // 4. AI Tutor & Whiteboard + 7-Day Schedule Dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onOpenAiTutor,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .testTag("open_ai_tutor_button")
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = strings.aiTutorWhiteboardBtn,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FrostedPillButton(
                        onClick = onOpenScheduleDrawer,
                        tint = Color.White.copy(alpha = 0.22f),
                        borderColor = Color.White.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_schedule_drawer_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = TimerElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = strings.scheduleTasksBtn,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 5. Primary Controls Row: Pause/Resume & Finish Early
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrostedPillButton(
                        onClick = onTogglePause,
                        tint = Color.White.copy(alpha = 0.22f),
                        borderColor = Color.White.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pause_resume_button")
                    ) {
                        Icon(
                            if (focus.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = if (focus.isPaused) strings.resume else strings.pause,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    LiquidGlassButton(
                        onClick = onFinishEarly,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("finish_early_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = strings.finishEarly,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // 6. Subtle Footer Row: Test Focus Lock & Abandon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onSimulateLeaveApp,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("simulate_lock_button")
                    ) {
                        Text(
                            text = strings.simulateLeaveApp,
                            color = Color.White.copy(alpha = 0.86f),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1
                        )
                    }

                    Surface(
                        onClick = onAbandon,
                        shape = RoundedCornerShape(50),
                        color = CoralAlert.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("abandon_session_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = strings.abandonSession,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Compact Ambient Sound Modal Sheet/Dialog
        if (showAmbientDialog) {
            GlassDialogContainer(onDismiss = { showAmbientDialog = false }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.ambientSoundsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepForestGreen
                    )
                    IconButton(onClick = { showAmbientDialog = false }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = strings.cancel,
                            tint = MutedSlate
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                AmbientSoundPlayerContent(
                    selectedTrack = focus.selectedAmbientTrack,
                    isPlaying = focus.isAmbientPlaying,
                    volume = focus.ambientVolume,
                    darkStage = false,
                    onSelectTrack = onSelectAmbientTrack,
                    onTogglePlayPause = onToggleAmbientPlayPause,
                    onSetVolume = onSetAmbientVolume
                )
            }
        }
    }
}

@Composable
private fun SwipeToRevealBlueTimerCard(
    formattedTime: String,
    isRevealed: Boolean,
    isPinned: Boolean,
    swipeHint: String,
    pinLabel: String,
    cardHeight: Dp = 116.dp,
    onSwipeReveal: () -> Unit,
    onTogglePin: () -> Unit
) {
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurRadius by animateDpAsState(
        targetValue = if (isRevealed) 0.dp else 22.dp,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "timerBlurRadius"
    )
    val hintAlpha by animateFloatAsState(
        targetValue = if (isRevealed) 0f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "timerHintAlpha"
    )
    val digitsAlpha by animateFloatAsState(
        targetValue = when {
            isRevealed -> 1f
            supportsNativeBlur -> 0.72f
            else -> 0.16f
        },
        animationSpec = tween(durationMillis = 320),
        label = "timerDigitsAlpha"
    )

    VibrantBlueLiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += kotlin.math.abs(dragAmount)
                        if (dragAccumulated > 24f) {
                            onSwipeReveal()
                        }
                    }
                )
            }
            .clickable { onSwipeReveal() }
            .testTag("swipe_reveal_timer_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live countdown digits — blurred directly behind frosted glass when hidden
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formattedTime,
                    color = Color.White,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (cardHeight < 106.dp) 46.sp else 54.sp,
                        letterSpacing = 2.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .alpha(digitsAlpha)
                        .then(
                            if (blurRadius > 0.dp) {
                                Modifier.blur(
                                    radius = blurRadius,
                                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }

            // Minimal frosted pill hint floating over the blurred time
            if (hintAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(hintAlpha),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.50f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Swipe,
                                contentDescription = null,
                                tint = TimerGlowSky,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = swipeHint,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Clean Pin toggle anchored in the top-end corner (48.dp touch target)
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("pin_timer_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPinned) TimerElectricCyan else Color.White.copy(alpha = 0.18f)
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.48f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = pinLabel,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
