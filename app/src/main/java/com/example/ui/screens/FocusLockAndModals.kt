package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.model.AllowedStudyApp
import com.example.model.AppWhitelistCatalog
import com.example.model.BookQuizState
import com.example.model.RewardBreakdown
import com.example.ui.components.AnimatedBotanicalTree
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.FrostedPillButton
import com.example.ui.components.GlassDialogContainer
import com.example.ui.components.GlassSubCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.TreeGrowthTier
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MintDew
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.WarmAmberGold
import com.example.viewmodel.StudyTimeUiState

fun allowedAppIcon(iconKey: String): ImageVector = when (iconKey) {
    "calculate" -> Icons.Rounded.Calculate
    "picture_as_pdf" -> Icons.Rounded.PictureAsPdf
    "translate" -> Icons.Rounded.Translate
    "edit_note" -> Icons.Rounded.EditNote
    "g_translate" -> Icons.Rounded.GTranslate
    else -> Icons.Rounded.DocumentScanner
}

fun AllowedStudyApp.localizedName(lang: AppLanguage): String = when (lang) {
    AppLanguage.AR -> nameAr
    AppLanguage.FR -> nameFr
    AppLanguage.EN -> nameEn
}

// ---------------------------------------------------------------------------
// 5. Strict Focus Lock & Allowed Study Apps Settings Screen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusLockAndAppsScreen(
    state: StudyTimeUiState,
    onToggleStrictLock: (Boolean) -> Unit,
    onToggleWhitelistedApp: (String) -> Unit,
    onOpenAllowedApp: (AllowedStudyApp) -> Unit,
    onAttemptBlockedApp: (String) -> Unit,
    onResetCooldown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = LocalAppLanguage.current
    val lock = state.focusLock
    val remainingCapMins = ((30 * 60 - lock.allowedUsedTotalSeconds).coerceAtLeast(0)) / 60

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = BotanicalEmerald)
                        Column {
                            Text(
                                text = strings.strictFocusLockTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepForestGreen
                            )
                            Text(
                                text = strings.strictFocusLockDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                    Switch(
                        checked = lock.strictLockEnabled,
                        onCheckedChange = onToggleStrictLock,
                        modifier = Modifier.testTag("strict_lock_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintDew.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Budget: $remainingCapMins / 30 min left",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepForestGreen
                        )
                        if (lock.cooldownRemainingSeconds > 0) {
                            TextButton(onClick = onResetCooldown) {
                                Text("Cooldown: ${lock.cooldownRemainingSeconds / 60}m")
                            }
                        }
                    }
                }
            }
        }

        // Allowed Study Apps (15-min window -> +5m up to 30m hard cap)
        item {
            FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.allowedAppsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepForestGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (lock.cooldownRemainingSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralAlert.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(strings.cooldownLockedTitle, fontWeight = FontWeight.Bold, color = CoralAlert)
                            Text(strings.cooldownLockedBody, style = MaterialTheme.typography.bodyMedium, color = DeepForestGreen)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                AppWhitelistCatalog.studyApps.forEach { app ->
                    val enabled = app.id in state.whitelistedAppIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = enabled,
                                onCheckedChange = { onToggleWhitelistedApp(app.id) }
                            )
                            Icon(allowedAppIcon(app.iconKey), contentDescription = null, tint = BotanicalEmerald)
                            Column {
                                Text(app.localizedName(lang), style = MaterialTheme.typography.titleSmall, color = DeepForestGreen)
                                Text(app.category, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                        }
                        FrostedPillButton(
                            onClick = { onOpenAllowedApp(app) },
                            enabled = enabled && lock.cooldownRemainingSeconds == 0,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("open_allowed_${app.id}")
                        ) {
                            Text(strings.openAllowedApp, style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
                        }
                    }
                }
            }
        }

        // Hard-Blocked Social Media & Entertainment Guard
        item {
            FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = CoralAlert)
                    Text(
                        text = strings.socialMediaBlockedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepForestGreen
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppWhitelistCatalog.hardBlockedSocialApps.forEach { blocked ->
                        Surface(
                            onClick = { onAttemptBlockedApp(blocked.name) },
                            shape = RoundedCornerShape(16.dp),
                            color = CoralAlert.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("blocked_social_${blocked.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(14.dp))
                                Column {
                                    Text(blocked.name, style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                                    Text(strings.blockedToProtectFocus, style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Simulated In-App Timed Study Utility + Strict 15-30 Min Extension Prompt
// ---------------------------------------------------------------------------

@Composable
fun AllowedStudyAppOverlay(
    app: AllowedStudyApp,
    remainingSeconds: Int,
    usedTotalSeconds: Int,
    showExtensionPrompt: Boolean,
    onExtendFiveMins: () -> Unit,
    onCloseApp: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalAppLanguage.current
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val canExtend = usedTotalSeconds < 30 * 60
    var calcExpression by remember { mutableStateOf("9.81 * sin(30°)") }

    Dialog(
        onDismissRequest = onCloseApp,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC0F172A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp)
            ) {
                // Floating countdown pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MintDew
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = BotanicalEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                fontWeight = FontWeight.Bold,
                                color = DeepForestGreen
                            )
                        }
                    }
                    Text(
                        text = "Used: ${usedTotalSeconds / 60}/30 min cap",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = app.localizedName(lang),
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepForestGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                GlassSubCard(
                    shape = RoundedCornerShape(18.dp),
                    tintColor = Color.White.copy(alpha = 0.48f),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (app.id == "calculator") "Scientific Scratchpad: $calcExpression = 4.905"
                        else "Study Utility Sandbox Active — Focus timer continues safely in the background.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DeepForestGreen
                    )
                }

                if (showExtensionPrompt) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmAmberGold.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (canExtend) "15-min window completed. Need 5 more minutes?" else strings.cooldownLockedTitle,
                                fontWeight = FontWeight.Bold,
                                color = DeepForestGreen
                            )
                            if (canExtend) {
                                LiquidGlassButton(
                                    onClick = onExtendFiveMins,
                                    modifier = Modifier.fillMaxWidth().testTag("extend_5_min_button")
                                ) {
                                    Text(strings.extendFiveMinutes, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                FrostedPillButton(
                    onClick = onCloseApp,
                    modifier = Modifier.fillMaxWidth().testTag("close_allowed_app_button")
                ) {
                    Text(strings.returnToStudy, color = DeepForestGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Full-Screen Strict Focus Lock Intervention Overlay ("Display Over Other Apps")
// ---------------------------------------------------------------------------

@Composable
fun StrictFocusInterventionOverlay(
    blockedAttemptLabel: String,
    onReturnToStudy: () -> Unit
) {
    val strings = LocalStrings.current

    Dialog(
        onDismissRequest = onReturnToStudy,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF02B111C), Color(0xF51A1328), Color(0xFA11221B))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(CoralAlert.copy(alpha = 0.22f))
                        .border(2.dp, CoralAlert, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = GoldenLeaf,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = strings.focusLockBannerTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.focusLockBannerBody,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                if (blockedAttemptLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CoralAlert.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = blockedAttemptLabel,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LiquidGlassButton(
                    onClick = onReturnToStudy,
                    modifier = Modifier.fillMaxWidth().testTag("return_to_study_lock_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White)
                    Text(
                        text = strings.returnToStudy,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Smart Section Comprehension Quiz Modal
// ---------------------------------------------------------------------------

@Composable
fun BookQuizModal(
    quiz: BookQuizState,
    onSelectAnswer: (String, Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBB0F172A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                shape = RoundedCornerShape(28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = LiquidPurple)
                    Column {
                        Text(strings.quizTitle, style = MaterialTheme.typography.titleLarge, color = DeepForestGreen)
                        Text("${quiz.subjectName} · ${quiz.sectionLabel}", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.quizSubtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)

                if (quiz.errorNotice != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmAmberGold.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = quiz.errorNotice,
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepForestGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (quiz.isLoading) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = LiquidPurple)
                        Text("Generating section-specific quiz...", color = MutedSlate)
                    }
                } else {
                    quiz.questions.forEachIndexed { idx, q ->
                        val chosen = quiz.selectedAnswers[q.id]
                        GlassSubCard(
                            shape = RoundedCornerShape(18.dp),
                            tintColor = Color.White.copy(alpha = 0.56f),
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                                Text(
                                    text = "${idx + 1}. ${q.prompt}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepForestGreen
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                q.options.forEachIndexed { optIdx, optionText ->
                                    val isChosen = chosen == optIdx
                                    val isCorrect = optIdx == q.correctIndex
                                    val highlightColor = when {
                                        quiz.submitted && isCorrect -> MintDew
                                        quiz.submitted && isChosen && !isCorrect -> CoralAlert.copy(alpha = 0.16f)
                                        isChosen -> LiquidPurple.copy(alpha = 0.12f)
                                        else -> Color.Transparent
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(highlightColor)
                                            .clickable(enabled = !quiz.submitted) { onSelectAnswer(q.id, optIdx) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isChosen,
                                            onClick = if (!quiz.submitted) ({ onSelectAnswer(q.id, optIdx) }) else null
                                        )
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DeepForestGreen
                                        )
                                    }
                                }
                                if (quiz.submitted && q.explanation.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BotanicalEmerald
                                    )
                                }
                        }
                    }

                    if (quiz.submitted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (quiz.passed) MintDew else CoralAlert.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${quiz.scorePercent}% — ${if (quiz.passed) strings.quizPassedTitle else strings.quizFailedTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepForestGreen,
                                    textAlign = TextAlign.Center
                                )
                                quiz.upgradedReward?.let { reward ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "+${reward.totalPoints} pts (+${reward.quizMasteryBonus} Mastery Bonus)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BotanicalEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!quiz.submitted) {
                        LiquidGlassButton(
                            onClick = onSubmit,
                            enabled = quiz.selectedAnswers.size == quiz.questions.size && quiz.questions.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().testTag("submit_quiz_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                            Text(strings.submitQuiz, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().testTag("close_quiz_button")
                        ) {
                            Text(strings.close, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reward Celebration Summary Dialog
// ---------------------------------------------------------------------------

@Composable
fun RewardSummaryDialog(
    reward: RewardBreakdown,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    GlassDialogContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "+${reward.totalPoints} pts!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DeepForestGreen
            )
            Box(modifier = Modifier.size(136.dp)) {
                AnimatedBotanicalTree(
                    progress = 1f,
                    accentColor = BotanicalEmerald,
                    tier = reward.treeTier,
                    modifier = Modifier.fillMaxSize()
                )
            }
            GlassSubCard(
                modifier = Modifier.fillMaxWidth(),
                tintColor = MintDew.copy(alpha = 0.44f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Focused: ${reward.focusedMinutes} min (${reward.basePoints} base pts)", color = DeepForestGreen)
                    if (reward.completionBonus > 0) Text("Completion Bonus: +${reward.completionBonus} pts", color = BotanicalEmerald)
                    if (reward.pomodoroComboBonus > 0) Text("Pomodoro Combo: +${reward.pomodoroComboBonus} pts", color = LiquidPurple)
                    if (reward.streakBonus > 0) Text("Streak Bonus (+${reward.streakMultiplierPercent}%): +${reward.streakBonus} pts", color = WarmAmberGold)
                }
            }
            LiquidGlassButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.close, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
