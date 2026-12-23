package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.localization.AppLanguage
import com.example.model.PedagogyStage
import com.example.model.WhiteboardCommand
import com.example.model.WhiteboardDrawType
import com.example.model.WhiteboardInkColor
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private const val TAG = "SocraticTutorEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_STREAM_TIMEOUT_MS = 20_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 15_000L

private val TUTOR_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val TUTOR_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TUTOR_TRANSIENT_PHRASES = listOf(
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

data class SocraticTutorReply(
    val pedagogyStage: PedagogyStage,
    val tutorReply: String,
    val studentPromptChip: String,
    val whiteboardTitle: String,
    val whiteboardCommands: List<WhiteboardCommand>
)

sealed interface TutorTurnOutcome {
    data class Success(val reply: SocraticTutorReply) : TutorTurnOutcome
    data class Error(val message: String) : TutorTurnOutcome
}

class SocraticTutorEngine {

    private val whiteboardCommandSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = listOf("TEXT", "LINE", "ARROW", "RECT", "CIRCLE", "AXES", "NUMBER_LINE", "CURVE"),
                description = "Visual primitive drawn on the AI whiteboard."
            ),
            "inkColor" to Schema.enumeration(
                values = listOf("BLUE", "GREEN", "CORAL", "AMBER", "WHITE"),
                description = "BLUE for concepts/axes, GREEN for helpful steps/hints, CORAL/AMBER for highlights, WHITE for labels."
            ),
            "x1" to Schema.double(description = "Normalized start X coordinate from 0.05 to 0.95"),
            "y1" to Schema.double(description = "Normalized start Y coordinate from 0.08 to 0.92"),
            "x2" to Schema.double(description = "Normalized end X coordinate from 0.05 to 0.95"),
            "y2" to Schema.double(description = "Normalized end Y coordinate from 0.08 to 0.92"),
            "label" to Schema.string(description = "Short clear label, equation step, or annotation (under 40 chars).")
        ),
        optionalProperties = listOf("x2", "y2", "label")
    )

    private val tutorResponseSchema = Schema.obj(
        properties = mapOf(
            "pedagogyStage" to Schema.enumeration(
                values = listOf("METHOD_GUIDE", "CORRECT_CELEBRATION", "CORRECTION_WITH_ANSWER", "FOLLOW_UP_CHECK"),
                description = "Current teaching phase."
            ),
            "tutorReply" to Schema.string(
                description = "Warm, very simple, jargon-free explanation using friendly analogies as if explaining to a young learner."
            ),
            "studentPromptChip" to Schema.string(
                description = "Short helpful quick-reply starter for the student (e.g., 'My answer is ...' or 'Step 1 gives ...')."
            ),
            "whiteboardTitle" to Schema.string(
                description = "Short title shown at top of the AI Whiteboard."
            ),
            "whiteboardCommands" to Schema.array(
                items = whiteboardCommandSchema,
                description = "4 to 8 sequential drawing commands that visually illustrate the concept or step without spoiling an unattempted final answer."
            )
        )
    )

    private val sharedSystemInstruction = content {
        text(
            """
            You are Study Time's friendly, encouraging Socratic AI Tutor & Visual Whiteboard Teacher.
            Follow these STRICT pedagogical rules on every turn:
            1. NEVER GIVE THE DIRECT FINAL ANSWER FIRST: When a student asks a question, shares a math/science/language problem, or attaches an image of an exercise, NEVER give the final numeric or text answer on the first ask. Set pedagogyStage = "METHOD_GUIDE".
            2. EXPLAIN METHOD SIMPLY: Explain the step-by-step method, concept, formula, or reasoning in very simple, friendly, jargon-free language using concrete everyday analogies (like explaining simply to a curious young learner while remaining curriculum-accurate). Prompt the student to try solving it themselves and wait for their attempt.
            3. GRADING & FEEDBACK LOOP:
               - If the student submits an answer attempt and it is CORRECT: set pedagogyStage = "CORRECT_CELEBRATION", celebrate encouragingly, confirm why their method worked, and suggest a quick follow-up check.
               - If the student submits an answer attempt and it is WRONG: set pedagogyStage = "CORRECTION_WITH_ANSWER", gently explain exactly WHY and WHERE their step/reasoning went off track, NOW provide the correct final answer/result clearly, and offer a supportive next step.
            4. AI WHITEBOARD VISUALS: Populate 4 to 8 whiteboardCommands using normalized coordinates (0.05..0.95). Use BLUE ink for core concepts/axes/shapes, GREEN ink for helpful step-by-step hints, CORAL or AMBER for key highlights or corrections, and WHITE for short clean labels. Never write the spoiled final answer on the board during METHOD_GUIDE!
            5. LANGUAGE MATCHING: Always reply and write whiteboard labels in the requested language (Arabic when Arabic is requested, French when French is requested, English otherwise).
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tutorResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    suspend fun sendTutorTurn(
        context: Context,
        subjectName: String,
        chapterContext: String,
        language: AppLanguage,
        conversationHistory: List<Content>,
        studentText: String,
        attachedImageUri: String?
    ): TutorTurnOutcome {
        val langName = when (language) {
            AppLanguage.AR -> "Arabic (العربية)"
            AppLanguage.FR -> "French (Français)"
            AppLanguage.EN -> "English"
        }

        val bitmap: Bitmap? = if (!attachedImageUri.isNullOrBlank()) {
            decodeAndScaleBitmap(context, attachedImageUri)
        } else null

        val promptInstructions = buildString {
            appendLine("Active Subject: $subjectName")
            if (chapterContext.isNotBlank()) appendLine("Current Chapter/Section: $chapterContext")
            appendLine("Response Language: $langName")
            if (bitmap != null) {
                appendLine("An image of the student's textbook problem, diagram, or notes is attached. Analyze it carefully and guide the student step-by-step WITHOUT giving the final answer upfront.")
            }
            appendLine("Student Message: ${studentText.ifBlank { "Please look at this image and help me understand how to solve it step by step." }}")
        }

        val userTurnContent = content("user") {
            if (bitmap != null) {
                image(bitmap)
            }
            text(promptInstructions)
        }

        return try {
            val rawJson = runWithFallback(
                streamCall = { model ->
                    val chat = model.startChat(history = conversationHistory)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(userTurnContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString().trim()
                },
                unaryCall = { model ->
                    val chat = model.startChat(history = conversationHistory)
                    chat.sendMessage(userTurnContent).text.orEmpty().trim()
                }
            )

            if (rawJson.isBlank()) {
                return TutorTurnOutcome.Error("AI Tutor returned an empty response. Please try again.")
            }

            TutorTurnOutcome.Success(parseTutorJson(rawJson))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Tutor timed out after primary + fallback", e)
            TutorTurnOutcome.Error("Tutor request timed out. Please check connection and retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val causeSummary = describeCauseChain(e)
            Log.e(TAG, "AI Tutor inference failed [${e::class.simpleName}] cause=[$causeSummary]: ${e.message}", e)
            val userMessage = if (e is UnknownException && causeSummary.isNotBlank()) {
                "AI Tutor encountered a connection or stream error ($causeSummary). Please try again."
            } else {
                e.localizedMessage ?: "AI Tutor could not reach Gemini service."
            }
            TutorTurnOutcome.Error(userMessage)
        }
    }

    internal fun parseTutorJson(rawJson: String): SocraticTutorReply {
        val json = JSONObject(rawJson.trim())
        val stageStr = json.optString("pedagogyStage", "METHOD_GUIDE")
        val stage = PedagogyStage.entries.firstOrNull { it.name == stageStr } ?: PedagogyStage.METHOD_GUIDE
        val reply = json.optString("tutorReply", "").trim()
        val chip = json.optString("studentPromptChip", "").trim()
        val boardTitle = json.optString("whiteboardTitle", "Visual Method").trim()

        val cmdArray = json.optJSONArray("whiteboardCommands")
        val commands = mutableListOf<WhiteboardCommand>()
        if (cmdArray != null) {
            for (i in 0 until cmdArray.length()) {
                val obj = cmdArray.optJSONObject(i) ?: continue
                val typeStr = obj.optString("type", "TEXT")
                val drawType = WhiteboardDrawType.entries.firstOrNull { it.name == typeStr } ?: WhiteboardDrawType.TEXT
                val inkStr = obj.optString("inkColor", "BLUE")
                val inkColor = WhiteboardInkColor.entries.firstOrNull { it.name == inkStr } ?: WhiteboardInkColor.BLUE
                val x1 = obj.optDouble("x1", 0.15).toFloat().coerceIn(0.04f, 0.96f)
                val y1 = obj.optDouble("y1", 0.25).toFloat().coerceIn(0.06f, 0.94f)
                val x2 = obj.optDouble("x2", (x1 + 0.3f).toDouble()).toFloat().coerceIn(0.04f, 0.96f)
                val y2 = obj.optDouble("y2", y1.toDouble()).toFloat().coerceIn(0.06f, 0.94f)
                val label = obj.optString("label", "").take(60)
                commands.add(
                    WhiteboardCommand(
                        id = "cmd_${System.currentTimeMillis()}_$i",
                        type = drawType,
                        inkColor = inkColor,
                        x1 = x1,
                        y1 = y1,
                        x2 = x2,
                        y2 = y2,
                        label = label,
                        strokeWidth = if (drawType == WhiteboardDrawType.AXES || drawType == WhiteboardDrawType.NUMBER_LINE) 3.5f else 4.5f
                    )
                )
            }
        }

        return SocraticTutorReply(
            pedagogyStage = stage,
            tutorReply = reply.ifBlank { "Let's break this down together step by step! What do you think our first step should be?" },
            studentPromptChip = chip,
            whiteboardTitle = boardTitle.ifBlank { "Step-by-Step Visual" },
            whiteboardCommands = commands
        )
    }

    private suspend fun decodeAndScaleBitmap(context: Context, uriString: String): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

                val maxEdge = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxEdge / sampleSize > 1024) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                    ?: return@withContext null

                // Re-compress slightly if large to keep multimodal payload well under 20MB
                val out = ByteArrayOutputStream()
                decoded.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val compressed = out.toByteArray()
                BitmapFactory.decodeByteArray(compressed, 0, compressed.size) ?: decoded
            } catch (e: Exception) {
                Log.w(TAG, "Failed to decode attached image URI: ${e.message}")
                null
            }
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
            TUTOR_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(lower)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is SerializationException) {
            return true
        }
        if (e is UnknownException) {
            val combined = "${e.message.orEmpty()} ${describeCauseChain(e)}"
            return !isNonTransientText(combined)
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if (isNonTransientText(msg)) return false
            return TUTOR_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TUTOR_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        streamCall: suspend (GenerativeModel) -> T,
        unaryCall: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamCall(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary tutor model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(
                TAG,
                "Primary tutor model hit transient/stream error [${e::class.simpleName}] cause=[${describeCauseChain(e)}]; failing over to flash-lite",
                e
            )
        }

        try {
            return withTimeout(FALLBACK_STREAM_TIMEOUT_MS) { streamCall(fallbackModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fallback streaming timed out; retrying unary request on flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is UnknownException && e !is SerializationException && e !is RequestTimeoutException) {
                throw e
            }
            Log.w(
                TAG,
                "Fallback streaming hit [${e::class.simpleName}] cause=[${describeCauseChain(e)}]; retrying unary request on flash-lite",
                e
            )
        }

        return withTimeout(FALLBACK_UNARY_TIMEOUT_MS) { unaryCall(fallbackModel) }
    }
}
