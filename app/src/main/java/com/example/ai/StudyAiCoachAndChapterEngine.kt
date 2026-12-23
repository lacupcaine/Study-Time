package com.example.ai

import android.util.Log
import com.example.localization.AppLanguage
import com.example.model.CompletionKind
import com.example.model.StudySessionDoc
import com.example.model.StudyTaskDoc
import com.example.model.SubjectDoc
import com.example.model.UserProfileDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyAiCoachEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_STREAM_TIMEOUT_MS = 20_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 15_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ChapterCompletionMatch(
    val subjectId: String,
    val subjectName: String,
    val chapterNumber: Int,
    val reason: String
)

sealed interface ChapterMatchOutcome {
    data class Matched(val match: ChapterCompletionMatch) : ChapterMatchOutcome
    data object NoMatch : ChapterMatchOutcome
    data class Error(val message: String) : ChapterMatchOutcome
}

sealed interface AnalyticsCoachOutcome {
    data class Success(val reply: String) : AnalyticsCoachOutcome
    data class Error(val message: String) : AnalyticsCoachOutcome
}

class StudyAiCoachAndChapterEngine {

    private val chapterMatchSchema = Schema.obj(
        properties = mapOf(
            "matched" to Schema.boolean(description = "True only if the completed session clearly finished or targeted a specific subject chapter."),
            "subjectId" to Schema.string(description = "Exact ID of the matching subject from the provided list, or empty string if none."),
            "chapterNumber" to Schema.integer(description = "1-based chapter number completed (e.g. 1 for 'Chapter 1'). Use 0 if no specific number."),
            "confidence" to Schema.double(description = "Confidence score between 0.0 and 1.0."),
            "reason" to Schema.string(description = "Short friendly explanation in the student's language.")
        )
    )

    private fun chapterSystemInstruction() = content {
        text(
            "You are a precise academic progress parser. Given a completed focus session title, optional selected subject/chapter, " +
                "and the student's list of subjects, determine which subject and 1-based chapter number the student finished. " +
                "Recognize natural phrasings across English, Arabic, and French (e.g. 'Finish Chapter 1 Physics', 'Ch 3 Math', " +
                "'إنهاء الفصل الأول فيزياء', 'Terminer Chapitre 2 Chimie'). Only return matched=true when confidence >= 0.6."
        )
    }

    private fun chapterConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = chapterMatchSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChapterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chapterConfig(ThinkingLevel.LOW),
            systemInstruction = chapterSystemInstruction()
        )
    }

    private val fallbackChapterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chapterConfig(ThinkingLevel.MINIMAL),
            systemInstruction = chapterSystemInstruction()
        )
    }

    private fun coachSystemInstruction() = content {
        text(
            "You are Study Time's insightful, encouraging AI study analytics coach. " +
                "Answer the student's questions about their real study habits, progress, streaks, weak/neglected subjects, " +
                "chapter completion, Final Exams, and peak hours using ONLY the exact numbers provided in their telemetry snapshot. " +
                "Keep answers structured, actionable, warm, and concise (3-6 short lines/bullets). " +
                "Always reply in the requested language (Arabic, French, or English)."
        )
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction()
        )
    }

    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction()
        )
    }

    private fun describeCauseChain(e: Throwable): String {
        return generateSequence(e.cause) { it.cause }
            .take(3)
            .mapNotNull { t ->
                val name = t::class.simpleName ?: "Exception"
                val msg = t.message?.take(100)
                if (msg.isNullOrBlank()) name else "$name: $msg"
            }
            .joinToString(" -> ")
    }

    private fun isNonTransientText(text: String): Boolean {
        val lower = text.lowercase()
        return "app check" in lower ||
            "api key" in lower ||
            "permission" in lower ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is SerializationException) return true
        if (e is UnknownException) {
            return !isNonTransientText("${e.message.orEmpty()} ${describeCauseChain(e)}")
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isNonTransientText(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        streamCall: suspend (GenerativeModel) -> T,
        unaryCall: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamCall(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error [${e::class.simpleName}]; falling back", e)
        }
        try {
            return withTimeout(FALLBACK_STREAM_TIMEOUT_MS) { streamCall(fallback) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fallback stream timed out; retrying unary", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is UnknownException && e !is SerializationException && e !is RequestTimeoutException) throw e
            Log.w(TAG, "Fallback stream hit [${e::class.simpleName}]; retrying unary", e)
        }
        return withTimeout(FALLBACK_UNARY_TIMEOUT_MS) { unaryCall(fallback) }
    }

    suspend fun analyzeCompletedSessionForChapters(
        sessionTitle: String,
        selectedSubject: SubjectDoc?,
        chapterNote: String,
        focusedMinutes: Int,
        subjects: List<SubjectDoc>,
        completedChapterIndices: Map<String, Set<Int>>,
        language: AppLanguage
    ): ChapterMatchOutcome {
        if (subjects.isEmpty()) return ChapterMatchOutcome.NoMatch
        val combinedSignal = listOf(sessionTitle, chapterNote, selectedSubject?.name.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        if (combinedSignal.isBlank()) return ChapterMatchOutcome.NoMatch

        val langName = when (language) {
            AppLanguage.AR -> "Arabic"
            AppLanguage.FR -> "French"
            AppLanguage.EN -> "English"
        }

        val subjectsList = subjects.joinToString("\n") { s ->
            val checked = completedChapterIndices[s.id].orEmpty().sorted().joinToString(",")
            "- id=\"${s.id}\", name=\"${s.name}\", totalChapters=${s.totalChapters}, " +
                "currentChapterTitle=\"${s.currentChapterTitle}\", completedIndices=[$checked]"
        }

        val prompt = """
            Output Language for reason: $langName
            Completed Focus Session Title: "$sessionTitle"
            Chapter / Section Note: "$chapterNote"
            Selected Subject (may be generic or empty): "${selectedSubject?.name.orEmpty()}" (id="${selectedSubject?.id.orEmpty()}")
            Focused Minutes: $focusedMinutes

            Student Subjects:
            $subjectsList

            Did this completed focus session finish a specific chapter in one of the subjects above?
            Pick the exact matching subjectId and 1-based chapterNumber (1..totalChapters).
            If the session title says e.g. "Finish Chapter 1 Physics", match Physics and chapterNumber=1 even if another subject was selected.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(
                primary = primaryChapterModel,
                fallback = fallbackChapterModel,
                streamCall = { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buffer.append(delta)
                    }
                    buffer.toString().trim()
                },
                unaryCall = { model ->
                    model.generateContent(prompt).text.orEmpty().trim()
                }
            )
            if (jsonString.isBlank()) return ChapterMatchOutcome.NoMatch
            val obj = JSONObject(jsonString)
            val matched = obj.optBoolean("matched", false)
            val subjectId = obj.optString("subjectId", "").trim()
            val chapterNum = obj.optInt("chapterNumber", 0)
            val confidence = obj.optDouble("confidence", 0.0)
            val reason = obj.optString("reason", "").trim()

            val targetSubject = subjects.firstOrNull { it.id == subjectId }
                ?: if (matched && selectedSubject != null && chapterNum > 0) selectedSubject else null

            if (!matched || targetSubject == null || chapterNum <= 0 || confidence < 0.55) {
                ChapterMatchOutcome.NoMatch
            } else {
                val safeChapter = chapterNum.coerceIn(1, targetSubject.totalChapters.coerceAtLeast(1L).toInt())
                ChapterMatchOutcome.Matched(
                    ChapterCompletionMatch(
                        subjectId = targetSubject.id,
                        subjectName = targetSubject.name,
                        chapterNumber = safeChapter,
                        reason = reason
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chapter AI analysis timed out", e)
            ChapterMatchOutcome.Error("AI chapter check timed out.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chapter AI analysis failed", e)
            ChapterMatchOutcome.Error(e.localizedMessage ?: "AI chapter analysis failed.")
        }
    }

    suspend fun askProgressCoachStream(
        question: String,
        profile: UserProfileDoc,
        subjects: List<SubjectDoc>,
        sessions: List<StudySessionDoc>,
        tasks: List<StudyTaskDoc>,
        completedChapterIndices: Map<String, Set<Int>>,
        examPassedMap: Map<String, Set<Int>>,
        language: AppLanguage,
        history: List<Content>,
        onStreamingText: (String) -> Unit
    ): AnalyticsCoachOutcome {
        val langName = when (language) {
            AppLanguage.AR -> "Arabic"
            AppLanguage.FR -> "French"
            AppLanguage.EN -> "English"
        }
        val telemetry = buildTelemetrySummary(
            profile = profile,
            subjects = subjects,
            sessions = sessions,
            tasks = tasks,
            completedChapterIndices = completedChapterIndices,
            examPassedMap = examPassedMap
        )
        val userTurn = """
            Reply Language: $langName
            Student Question: $question

            LIVE ANALYTICS SNAPSHOT (use these exact figures):
            $telemetry
        """.trimIndent()

        return try {
            val reply = runWithFallback(
                primary = primaryCoachModel,
                fallback = fallbackCoachModel,
                streamCall = { model ->
                    val chat = model.startChat(history = history)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(userTurn).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            onStreamingText(buffer.toString())
                        }
                    }
                    buffer.toString().trim()
                },
                unaryCall = { model ->
                    val chat = model.startChat(history = history)
                    val text = chat.sendMessage(userTurn).text.orEmpty().trim()
                    if (text.isNotEmpty()) onStreamingText(text)
                    text
                }
            )
            if (reply.isBlank()) {
                AnalyticsCoachOutcome.Error("AI coach returned an empty reply.")
            } else {
                AnalyticsCoachOutcome.Success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Analytics AI coach timed out", e)
            AnalyticsCoachOutcome.Error("AI analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Analytics AI coach failed", e)
            AnalyticsCoachOutcome.Error(e.localizedMessage ?: "AI coach unavailable.")
        }
    }

    private fun buildTelemetrySummary(
        profile: UserProfileDoc,
        subjects: List<SubjectDoc>,
        sessions: List<StudySessionDoc>,
        tasks: List<StudyTaskDoc>,
        completedChapterIndices: Map<String, Set<Int>>,
        examPassedMap: Map<String, Set<Int>>
    ): String {
        val totalMinutes = sessions.sumOf { it.focusedMinutes.toInt() }
        val avgMinutes = if (sessions.isEmpty()) 0 else totalMinutes / sessions.size
        val fullCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.FULL }
        val minorEarlyCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.MINOR_EARLY }
        val earlyCount = sessions.count { it.resolvedCompletionKind() == CompletionKind.SIGNIFICANT_EARLY }
        val quizPassedCount = sessions.count { it.quizPassed }
        val completionPct = if (sessions.isEmpty()) 0 else {
            (((fullCount + minorEarlyCount + quizPassedCount) * 100f) / sessions.size).toInt().coerceAtMost(100)
        }

        val hoursMap = mutableMapOf("Morning(6-12)" to 0, "Afternoon(12-17)" to 0, "Evening(17-22)" to 0, "Night(22-6)" to 0)
        sessions.forEach { s ->
            val date = s.createdAt?.toDate()
            if (date != null) {
                val h = Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
                val key = when (h) {
                    in 6..11 -> "Morning(6-12)"
                    in 12..16 -> "Afternoon(12-17)"
                    in 17..21 -> "Evening(17-22)"
                    else -> "Night(22-6)"
                }
                hoursMap[key] = (hoursMap[key] ?: 0) + s.focusedMinutes.toInt()
            }
        }

        val subjectLines = subjects.joinToString("\n") { subj ->
            val mins = sessions.filter { it.subjectId == subj.id || it.subjectName.equals(subj.name, ignoreCase = true) }
                .sumOf { it.focusedMinutes.toInt() }
            val checkedSet = completedChapterIndices[subj.id].orEmpty()
            val chaptersDone = maxOf(subj.completedChapters.toInt(), checkedSet.size)
            val finalExamPassed = 1 in examPassedMap[subj.id].orEmpty()
            "- ${subj.name}: ${mins}m studied, chapters $chaptersDone/${subj.totalChapters}, finalExamPassed=$finalExamPassed, current=\"${subj.currentChapterTitle}\""
        }

        val recentSessions = sessions.take(6).joinToString("; ") {
            "${it.studyDate} ${it.subjectName} (${it.focusedMinutes}m, ${it.chapterTitle.ifBlank { it.completionKind }})"
        }
        val openTasks = tasks.count { !it.completed }
        val doneTasks = tasks.count { it.completed }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

        return """
            Today: $today
            Profile: todayMinutes=${profile.todayMinutes}/${profile.dailyGoalMinutes}, streak=${profile.currentStreak}d, bestStreak=${profile.bestStreak}d, totalPoints=${profile.totalPoints}
            Sessions (${sessions.size} total): totalMinutes=${totalMinutes}m, avg=${avgMinutes}m, full=$fullCount, minorEarly=$minorEarlyCount, early=$earlyCount, quizVerified=$quizPassedCount, completionRate=$completionPct%
            Tasks: $doneTasks completed, $openTasks open
            HourBuckets: ${hoursMap.entries.joinToString(", ") { "${it.key}=${it.value}m" }}
            Subjects:
            $subjectLines
            RecentSessions: $recentSessions
        """.trimIndent()
    }
}
