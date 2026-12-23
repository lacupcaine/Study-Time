package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.localization.LocalStrings
import com.example.model.AiTutorUiState
import com.example.model.PedagogyStage
import com.example.model.TutorMessage
import com.example.model.TutorRole
import com.example.model.TutorWorkspaceMode
import com.example.model.WhiteboardCommand
import com.example.model.WhiteboardDrawType
import com.example.model.WhiteboardInkColor
import com.example.model.WhiteboardSnapshot
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.LiquidGlassButton
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.FrostedBorderLight
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.WarmAmberGold
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AiTutorWhiteboardModal(
    tutor: AiTutorUiState,
    subjectName: String,
    formattedRemainingTime: String,
    onDismiss: () -> Unit,
    onSetWorkspaceMode: (TutorWorkspaceMode) -> Unit,
    onAttachImageUri: (String?) -> Unit,
    onSendMessage: (String) -> Unit,
    onReplayBoard: () -> Unit,
    onClearBoard: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onLoadSnapshot: (WhiteboardSnapshot) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draftInput by remember { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onAttachImageUri(it.toString()) }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            saveTempBitmapToCacheUri(context, bitmap)?.let { uriStr ->
                onAttachImageUri(uriStr)
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                draftInput = if (draftInput.isBlank()) spoken else "$draftInput $spoken"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF5111B24), Color(0xFA0C151D))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Title + Running Study Timer Pill + Mode Switcher + Close
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                Icon(
                                    Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = TimerElectricCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = strings.aiTutorTitle,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$subjectName · ${strings.aiTutorSubtitle}",
                                        color = Color.White.copy(alpha = 0.72f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BotanicalEmerald.copy(alpha = 0.35f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = GoldenLeaf,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = formattedRemainingTime,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .testTag("close_ai_tutor_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                                }
                            }
                        }

                        // Workspace Mode Switcher
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            val modes = listOf(
                                TutorWorkspaceMode.SPLIT_TEACHER_BOARD to strings.splitViewMode,
                                TutorWorkspaceMode.WHITEBOARD_FOCUS to strings.boardFocusMode,
                                TutorWorkspaceMode.CHAT_FOCUS to strings.chatFocusMode
                            )
                            modes.forEach { (mode, label) ->
                                FilterChip(
                                    selected = tutor.workspaceMode == mode,
                                    onClick = { onSetWorkspaceMode(mode) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White,
                                        selectedContainerColor = TimerElectricCyan.copy(alpha = 0.92f),
                                        selectedLabelColor = Color(0xFF0A1D4E)
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = tutor.workspaceMode == mode,
                                        borderColor = Color.White.copy(alpha = 0.35f),
                                        selectedBorderColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("tutor_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Body: Tablet Wide Split vs Portrait Stack
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWide = maxWidth >= 700.dp

                    when (tutor.workspaceMode) {
                        TutorWorkspaceMode.WHITEBOARD_FOCUS -> {
                            AiWhiteboardPanel(
                                tutor = tutor,
                                onReplay = onReplayBoard,
                                onClear = onClearBoard,
                                onSaveSnapshot = onSaveSnapshot,
                                onLoadSnapshot = onLoadSnapshot,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        TutorWorkspaceMode.CHAT_FOCUS -> {
                            TutorChatColumn(
                                tutor = tutor,
                                draftInput = draftInput,
                                voiceNotice = voiceNotice,
                                onDraftChange = { draftInput = it },
                                onSend = {
                                    val msg = draftInput
                                    draftInput = ""
                                    onSendMessage(msg)
                                },
                                onQuickReply = { chip -> draftInput = chip },
                                onPickPhoto = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onTakePhoto = { cameraPreviewLauncher.launch(null) },
                                onPasteClipboard = {
                                    val clipText = clipboard.getText()?.text.orEmpty()
                                    if (clipText.isNotBlank()) {
                                        draftInput = if (draftInput.isBlank()) clipText else "$draftInput\n$clipText"
                                    }
                                },
                                onVoiceInput = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        }
                                        voiceLauncher.launch(intent)
                                    } catch (_: Exception) {
                                        voiceNotice = "Speech recognition unavailable on this device."
                                    }
                                },
                                onClearPendingImage = { onAttachImageUri(null) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        TutorWorkspaceMode.SPLIT_TEACHER_BOARD -> {
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AiWhiteboardPanel(
                                        tutor = tutor,
                                        onReplay = onReplayBoard,
                                        onClear = onClearBoard,
                                        onSaveSnapshot = onSaveSnapshot,
                                        onLoadSnapshot = onLoadSnapshot,
                                        modifier = Modifier.weight(1.05f).fillMaxHeight()
                                    )
                                    TutorChatColumn(
                                        tutor = tutor,
                                        draftInput = draftInput,
                                        voiceNotice = voiceNotice,
                                        onDraftChange = { draftInput = it },
                                        onSend = {
                                            val msg = draftInput
                                            draftInput = ""
                                            onSendMessage(msg)
                                        },
                                        onQuickReply = { chip -> draftInput = chip },
                                        onPickPhoto = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onTakePhoto = { cameraPreviewLauncher.launch(null) },
                                        onPasteClipboard = {
                                            val clipText = clipboard.getText()?.text.orEmpty()
                                            if (clipText.isNotBlank()) {
                                                draftInput = if (draftInput.isBlank()) clipText else "$draftInput\n$clipText"
                                            }
                                        },
                                        onVoiceInput = {
                                            try {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                }
                                                voiceLauncher.launch(intent)
                                            } catch (_: Exception) {
                                                voiceNotice = "Speech recognition unavailable on this device."
                                            }
                                        },
                                        onClearPendingImage = { onAttachImageUri(null) },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AiWhiteboardPanel(
                                        tutor = tutor,
                                        onReplay = onReplayBoard,
                                        onClear = onClearBoard,
                                        onSaveSnapshot = onSaveSnapshot,
                                        onLoadSnapshot = onLoadSnapshot,
                                        modifier = Modifier.weight(0.46f).fillMaxWidth()
                                    )
                                    TutorChatColumn(
                                        tutor = tutor,
                                        draftInput = draftInput,
                                        voiceNotice = voiceNotice,
                                        onDraftChange = { draftInput = it },
                                        onSend = {
                                            val msg = draftInput
                                            draftInput = ""
                                            onSendMessage(msg)
                                        },
                                        onQuickReply = { chip -> draftInput = chip },
                                        onPickPhoto = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onTakePhoto = { cameraPreviewLauncher.launch(null) },
                                        onPasteClipboard = {
                                            val clipText = clipboard.getText()?.text.orEmpty()
                                            if (clipText.isNotBlank()) {
                                                draftInput = if (draftInput.isBlank()) clipText else "$draftInput\n$clipText"
                                            }
                                        },
                                        onVoiceInput = {
                                            try {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                }
                                                voiceLauncher.launch(intent)
                                            } catch (_: Exception) {
                                                voiceNotice = "Speech recognition unavailable on this device."
                                            }
                                        },
                                        onClearPendingImage = { onAttachImageUri(null) },
                                        modifier = Modifier.weight(0.54f).fillMaxWidth()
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

@Composable
private fun AiWhiteboardPanel(
    tutor: AiTutorUiState,
    onReplay: () -> Unit,
    onClear: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onLoadSnapshot: (WhiteboardSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val commands = tutor.activeBoardCommands
    val progressAnim = remember(commands, tutor.boardReplayNonce) { Animatable(0f) }

    LaunchedEffect(commands, tutor.boardReplayNonce) {
        if (commands.isNotEmpty()) {
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = commands.size.toFloat(),
                animationSpec = tween(
                    durationMillis = (commands.size * 520).coerceIn(900, 4200),
                    easing = LinearEasing
                )
            )
        }
    }

    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0D201B),
        border = BorderStroke(1.2.dp, Color(0x4460A5FA))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            // Board Header & Pen Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, tint = TimerElectricCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = tutor.activeBoardTitle.ifBlank { strings.whiteboardTitle },
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onReplay, modifier = Modifier.size(40.dp).testTag("replay_whiteboard_btn")) {
                        Icon(Icons.Rounded.Replay, contentDescription = strings.replayBoard, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onSaveSnapshot, modifier = Modifier.size(40.dp).testTag("save_whiteboard_btn")) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.saveSnapshot, tint = GoldenLeaf, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onClear, modifier = Modifier.size(40.dp).testTag("clear_whiteboard_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = strings.clearBoard, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Virtual AI Pen Color Indicator Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                listOf(
                    WhiteboardInkColor.BLUE to "Concept",
                    WhiteboardInkColor.GREEN to "Step",
                    WhiteboardInkColor.CORAL to "Highlight",
                    WhiteboardInkColor.AMBER to "Tip"
                ).forEach { (ink, tag) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(ink.hex)))
                        Text(tag, color = Color.White.copy(alpha = 0.68f), fontSize = 10.sp)
                    }
                }
            }

            // Interactive Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A1714))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            ) {
                if (commands.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TimerElectricCyan, modifier = Modifier.size(32.dp))
                        Text(
                            text = strings.aiTutorSubtitle,
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle academic grid lines
                        val gridStep = 42.dp.toPx()
                        var gx = gridStep
                        while (gx < size.width) {
                            drawLine(Color.White.copy(alpha = 0.04f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            gx += gridStep
                        }
                        var gy = gridStep
                        while (gy < size.height) {
                            drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                            gy += gridStep
                        }

                        val progress = progressAnim.value
                        commands.forEachIndexed { idx, cmd ->
                            val localFrac = (progress - idx.toFloat()).coerceIn(0f, 1f)
                            if (localFrac > 0.01f) {
                                drawWhiteboardCommand(cmd, localFrac, textMeasurer)
                            }
                        }
                    }
                }
            }

            // Saved Snapshots quick switcher if any
            if (tutor.savedSnapshots.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.savedSnapshotsLabel}:",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    tutor.savedSnapshots.forEach { snap ->
                        Surface(
                            onClick = { onLoadSnapshot(snap) },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${snap.title} (${snap.savedAtLabel})",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWhiteboardCommand(
    cmd: WhiteboardCommand,
    fraction: Float,
    textMeasurer: TextMeasurer
) {
    val color = Color(cmd.inkColor.hex)
    val start = Offset(cmd.x1 * size.width, cmd.y1 * size.height)
    val end = Offset(cmd.x2 * size.width, cmd.y2 * size.height)
    val curEnd = Offset(
        start.x + (end.x - start.x) * fraction,
        start.y + (end.y - start.y) * fraction
    )
    val sw = cmd.strokeWidth.dp.toPx().coerceIn(2f, 8f)

    when (cmd.type) {
        WhiteboardDrawType.LINE -> {
            drawLine(color = color, start = start, end = curEnd, strokeWidth = sw, cap = StrokeCap.Round)
        }

        WhiteboardDrawType.ARROW -> {
            drawLine(color = color, start = start, end = curEnd, strokeWidth = sw, cap = StrokeCap.Round)
            if (fraction > 0.75f) {
                val angle = atan2((curEnd.y - start.y).toDouble(), (curEnd.x - start.x).toDouble())
                val headLen = 14.dp.toPx()
                val wing = 0.52
                val p1 = Offset(
                    curEnd.x - (headLen * cos(angle - wing)).toFloat(),
                    curEnd.y - (headLen * sin(angle - wing)).toFloat()
                )
                val p2 = Offset(
                    curEnd.x - (headLen * cos(angle + wing)).toFloat(),
                    curEnd.y - (headLen * sin(angle + wing)).toFloat()
                )
                drawLine(color, curEnd, p1, strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color, curEnd, p2, strokeWidth = sw, cap = StrokeCap.Round)
            }
        }

        WhiteboardDrawType.RECT -> {
            val left = minOf(start.x, end.x)
            val top = minOf(start.y, end.y)
            val w = (kotlin.math.abs(end.x - start.x)).coerceAtLeast(36.dp.toPx()) * fraction
            val h = (kotlin.math.abs(end.y - start.y)).coerceAtLeast(28.dp.toPx()) * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = sw)
            )
        }

        WhiteboardDrawType.CIRCLE -> {
            val radius = (kotlin.math.hypot(end.x - start.x, end.y - start.y) * 0.5f).coerceAtLeast(22.dp.toPx())
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(start.x - radius, start.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }

        WhiteboardDrawType.AXES -> {
            val cx = (start.x + end.x) * 0.5f
            val cy = (start.y + end.y) * 0.5f
            val left = minOf(start.x, end.x)
            val right = maxOf(start.x, end.x).coerceAtLeast(left + 120.dp.toPx())
            val top = minOf(start.y, end.y)
            val bottom = maxOf(start.y, end.y).coerceAtLeast(top + 100.dp.toPx())
            drawLine(color, Offset(left, cy), Offset(left + (right - left) * fraction, cy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(cx, bottom), Offset(cx, bottom - (bottom - top) * fraction), strokeWidth = sw, cap = StrokeCap.Round)
        }

        WhiteboardDrawType.NUMBER_LINE -> {
            val rightX = start.x + (end.x - start.x).coerceAtLeast(140.dp.toPx()) * fraction
            drawLine(color, start, Offset(rightX, start.y), strokeWidth = sw, cap = StrokeCap.Round)
            val ticks = 5
            for (t in 0..ticks) {
                val tx = start.x + ((rightX - start.x) * (t.toFloat() / ticks))
                drawLine(color, Offset(tx, start.y - 8.dp.toPx()), Offset(tx, start.y + 8.dp.toPx()), strokeWidth = 2.dp.toPx())
            }
        }

        WhiteboardDrawType.CURVE -> {
            val ctrl = Offset((start.x + curEnd.x) * 0.5f, minOf(start.y, curEnd.y) - 48.dp.toPx() * fraction)
            val path = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(ctrl.x, ctrl.y, curEnd.x, curEnd.y)
            }
            drawPath(path, color = color, style = Stroke(width = sw, cap = StrokeCap.Round))
        }

        WhiteboardDrawType.TEXT -> Unit
    }

    if (cmd.label.isNotBlank() && fraction > 0.35f) {
        val measured = textMeasurer.measure(
            text = cmd.label,
            style = TextStyle(
                color = if (cmd.type == WhiteboardDrawType.TEXT) color else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
        val labelX = if (cmd.type == WhiteboardDrawType.TEXT) start.x else (start.x + end.x) * 0.5f - measured.size.width * 0.5f
        val labelY = if (cmd.type == WhiteboardDrawType.TEXT) start.y else minOf(start.y, end.y) - 20.dp.toPx()
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                labelX.coerceIn(6f, (size.width - measured.size.width - 6f).coerceAtLeast(6f)),
                labelY.coerceIn(6f, (size.height - measured.size.height - 6f).coerceAtLeast(6f))
            ),
            alpha = ((fraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
        )
    }
}

@Composable
private fun TutorChatColumn(
    tutor: AiTutorUiState,
    draftInput: String,
    voiceNotice: String?,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickReply: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onPasteClipboard: () -> Unit,
    onVoiceInput: () -> Unit,
    onClearPendingImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val listState = rememberLazyListState()

    LaunchedEffect(tutor.messages.size) {
        if (tutor.messages.isNotEmpty()) {
            listState.animateScrollToItem(tutor.messages.size - 1)
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                if (tutor.messages.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = BotanicalEmerald.copy(alpha = 0.24f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.aiTutorTitle,
                                    color = GoldenLeaf,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.aiTutorSubtitle,
                                    color = Color.White.copy(alpha = 0.88f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                items(tutor.messages, key = { it.id }) { msg ->
                    TutorMessageBubble(msg = msg, onUseQuickReply = onQuickReply)
                }

                if (tutor.isThinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TimerElectricCyan, strokeWidth = 2.dp)
                            Text("Thinking & drawing on whiteboard...", color = TimerElectricCyan, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (!tutor.errorMessage.isNullOrBlank() || !voiceNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralAlert.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(
                        text = tutor.errorMessage ?: voiceNotice.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Pending image attachment preview
            AnimatedVisibility(visible = !tutor.pendingImageUri.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    AsyncImage(
                        model = tutor.pendingImageUri,
                        contentDescription = strings.attachPhoto,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text(strings.attachPhoto, color = TimerElectricCyan, style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = onClearPendingImage, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.delete, tint = Color.White)
                    }
                }
            }

            // Attachment & Voice Action Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)
            ) {
                SmallActionChip(Icons.Rounded.PhotoLibrary, strings.attachPhoto, onPickPhoto, "tutor_attach_photo_btn")
                SmallActionChip(Icons.Rounded.CameraAlt, strings.takePhoto, onTakePhoto, "tutor_camera_btn")
                SmallActionChip(Icons.Rounded.ContentPaste, strings.pasteFromClipboard, onPasteClipboard, "tutor_paste_btn")
                SmallActionChip(Icons.Rounded.Mic, strings.voiceInput, onVoiceInput, "tutor_voice_btn")
            }

            // Input Field + Send Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftInput,
                    onValueChange = onDraftChange,
                    placeholder = { Text(strings.aiTutorInputHint, color = Color.White.copy(alpha = 0.55f)) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.14f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.09f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = TimerElectricCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.36f)
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("tutor_message_input")
                )
                IconButton(
                    onClick = onSend,
                    enabled = !tutor.isThinking && (draftInput.isNotBlank() || !tutor.pendingImageUri.isNullOrBlank()),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(LiquidPurple, LiquidPink)))
                        .testTag("tutor_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.aiTutorInputHint, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = TimerElectricCyan, modifier = Modifier.size(15.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TutorMessageBubble(
    msg: TutorMessage,
    onUseQuickReply: (String) -> Unit
) {
    val isStudent = msg.role == TutorRole.STUDENT
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isStudent) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isStudent) LiquidPurple.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (msg.pedagogyStage != null) {
                    val (badgeText, badgeColor) = when (msg.pedagogyStage) {
                        PedagogyStage.METHOD_GUIDE -> "Method First" to TimerElectricCyan
                        PedagogyStage.CORRECT_CELEBRATION -> "Great Job!" to Color(0xFF34D399)
                        PedagogyStage.CORRECTION_WITH_ANSWER -> "Step Correction" to WarmAmberGold
                        PedagogyStage.FOLLOW_UP_CHECK -> "Next Step" to GoldenLeaf
                    }
                    Surface(shape = RoundedCornerShape(50), color = badgeColor.copy(alpha = 0.22f)) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!msg.attachedImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = msg.attachedImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Text(
                    text = msg.text,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (!msg.quickReplyPrompt.isNullOrBlank()) {
                    Surface(
                        onClick = { onUseQuickReply(msg.quickReplyPrompt) },
                        shape = RoundedCornerShape(50),
                        color = TimerElectricCyan.copy(alpha = 0.2f),
                        modifier = Modifier.testTag("tutor_quick_reply_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TimerElectricCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = msg.quickReplyPrompt,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun saveTempBitmapToCacheUri(context: Context, bitmap: Bitmap): String? {
    return try {
        val file = File(context.cacheDir, "tutor_cam_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        Uri.fromFile(file).toString()
    } catch (_: Exception) {
        null
    }
}
