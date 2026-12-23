package com.example.ai

import android.util.Log
import com.example.localization.AppLanguage
import com.example.model.QuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BookQuizGenerator"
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

sealed interface QuizGenerationOutcome {
    data class Success(val questions: List<QuizQuestion>, val usedGemini: Boolean, val warning: String? = null) : QuizGenerationOutcome
    data class Error(val message: String, val fallbackQuestions: List<QuizQuestion>) : QuizGenerationOutcome
}

class BookQuizGenerator {

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "A clear comprehension question grounded strictly in the attached book section."),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 plausible multiple-choice options."
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0..3) of the single correct option."),
                        "explanation" to Schema.string(description = "Short explanation referencing the specific concept from the section.")
                    )
                ),
                description = "Exactly 3 multiple-choice comprehension questions testing only the selected section."
            )
        )
    )

    private fun buildSystemInstruction() = content {
        text(
            "You are a strict academic study verifier. Generate exactly 3 multiple-choice comprehension " +
                "questions grounded EXCLUSIVELY in the student's attached book excerpt and specified section range. " +
                "Never ask questions about topics outside that excerpt. Match the requested language accurately."
        )
    }

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction()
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
            val combined = "${e.message.orEmpty()} ${describeCauseChain(e)}"
            return !isNonTransientText(combined)
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isNonTransientText(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            Log.w(TAG, "Primary quiz model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary quiz model hit transient/stream error [${e::class.simpleName}] cause=[${describeCauseChain(e)}]; falling back", e)
        }
        try {
            return withTimeout(FALLBACK_STREAM_TIMEOUT_MS) { streamCall(fallbackModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fallback quiz stream timed out; retrying unary request", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is UnknownException && e !is SerializationException && e !is RequestTimeoutException) throw e
            Log.w(TAG, "Fallback quiz stream hit [${e::class.simpleName}] cause=[${describeCauseChain(e)}]; retrying unary request", e)
        }
        return withTimeout(FALLBACK_UNARY_TIMEOUT_MS) { unaryCall(fallbackModel) }
    }

    suspend fun generateSectionQuiz(
        subjectName: String,
        sectionRange: String,
        bookExcerpt: String,
        language: AppLanguage
    ): QuizGenerationOutcome {
        val cleanExcerpt = bookExcerpt.trim()
        if (cleanExcerpt.length < 30) {
            val builtIn = buildSectionFallbackQuestions(subjectName, sectionRange, cleanExcerpt, language)
            return QuizGenerationOutcome.Success(
                questions = builtIn,
                usedGemini = false,
                warning = when (language) {
                    AppLanguage.AR -> "تم استخدام أسئلة المراجعة الذكية السريعة لعدم وجود نص كافٍ في المرفق."
                    AppLanguage.FR -> "Quiz rapide généré localement (ajoutez un extrait de livre plus long pour Gemini)."
                    AppLanguage.EN -> "Used built-in section analyzer (attach a longer book excerpt for AI-tailored questions)."
                }
            )
        }

        val targetLanguageLabel = when (language) {
            AppLanguage.AR -> "Arabic"
            AppLanguage.FR -> "French"
            AppLanguage.EN -> "English"
        }

        val prompt = """
            Subject: $subjectName
            Target Chapter / Section Range: $sectionRange
            Output Language: $targetLanguageLabel

            Attached Book Excerpt (generate questions STRICTLY from this text only):
            ---
            ${cleanExcerpt.take(8000)}
            ---

            Create 3 targeted multiple-choice questions (4 options each, 1 correct answer) verifying that the student understood the concepts inside "$sectionRange".
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(
                streamCall = { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString().trim()
                },
                unaryCall = { model ->
                    model.generateContent(prompt).text.orEmpty().trim()
                }
            )

            if (jsonString.isBlank()) {
                val fallback = buildSectionFallbackQuestions(subjectName, sectionRange, cleanExcerpt, language)
                return QuizGenerationOutcome.Error("Gemini returned an empty response.", fallback)
            }

            val root = JSONObject(jsonString)
            val arr = root.getJSONArray("questions")
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val optsJson = obj.getJSONArray("options")
                val opts = (0 until optsJson.length()).map { optsJson.getString(it) }
                if (opts.size < 2) null else QuizQuestion(
                    id = "q_${i + 1}",
                    prompt = obj.getString("prompt"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                    explanation = obj.optString("explanation", "")
                )
            }
            if (parsed.isEmpty()) {
                val fallback = buildSectionFallbackQuestions(subjectName, sectionRange, cleanExcerpt, language)
                QuizGenerationOutcome.Error("Could not parse quiz questions from response.", fallback)
            } else {
                QuizGenerationOutcome.Success(questions = parsed, usedGemini = true)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out after fallback", e)
            val fallback = buildSectionFallbackQuestions(subjectName, sectionRange, cleanExcerpt, language)
            QuizGenerationOutcome.Error("Quiz generation timed out. Using offline section quiz.", fallback)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI quiz generation failed", e)
            val fallback = buildSectionFallbackQuestions(subjectName, sectionRange, cleanExcerpt, language)
            QuizGenerationOutcome.Error(e.localizedMessage ?: "AI quiz service unavailable.", fallback)
        }
    }

    /**
     * Built-in deterministic text-analysis fallback generator so students can still verify
     * their reading offline or when testing in Demo Mode without network/App Check.
     */
    fun buildSectionFallbackQuestions(
        subjectName: String,
        sectionRange: String,
        bookExcerpt: String,
        language: AppLanguage
    ): List<QuizQuestion> {
        val sentences = bookExcerpt
            .split(Regex("[.!?؟\n]+"))
            .map { it.trim() }
            .filter { it.length >= 24 }

        val keySentence1 = sentences.getOrNull(0)
            ?: "$subjectName — $sectionRange focuses on core definitions and relationships."
        val keySentence2 = sentences.getOrNull(1)
            ?: "Careful verification of formulas and section examples prevents early mistakes."
        val keyTerms = bookExcerpt
            .split(Regex("[\\s,.;:()]+"))
            .map { it.trim() }
            .filter { it.length >= 5 }
            .distinct()
            .take(6)

        val primaryTerm = keyTerms.firstOrNull() ?: sectionRange

        return when (language) {
            AppLanguage.AR -> listOf(
                QuizQuestion(
                    id = "fb_1",
                    prompt = "وفقاً للنص المرفق في ($sectionRange)، أي عبارة تلخص الفكرة الرئيسية بدقة؟",
                    options = listOf(
                        keySentence1.take(110),
                        "تجاهل القوانين الأساسية والاكتفاء بالحفظ السطحي",
                        "هذا القسم يتحدث فقط عن تاريخ الطباعة القديمة",
                        "لا توجد علاقة بين المفاهيم الواردة في هذا الفصل"
                    ),
                    correctIndex = 0,
                    explanation = "تم استخلاص الإجابة مباشرة من مستهل القسم المحدد في كتابك."
                ),
                QuizQuestion(
                    id = "fb_2",
                    prompt = "أي مفهوم ورد بشكل محوري ضمن مقتطف ($subjectName)؟",
                    options = listOf(
                        "التجارة البحرية في العصور الوسطى",
                        primaryTerm,
                        "تركيب المحركات النفاثة",
                        "أساسيات الخط المعماري الحديث"
                    ),
                    correctIndex = 1,
                    explanation = "المصطلح ($primaryTerm) عنصر رئيسي في النص الذي درسته للتو."
                ),
                QuizQuestion(
                    id = "fb_3",
                    prompt = "أي تفصيل إضافي يدعم فهمك للجزئية الحالية ($sectionRange)؟",
                    options = listOf(
                        "ترك جميع التمارين دون مراجعة",
                        "الاكتفاء بالعنوان الفرعي فقط",
                        keySentence2.take(110),
                        "استبدال المفاهيم العلمية بافتراضات عشوائية"
                    ),
                    correctIndex = 2,
                    explanation = "هذا المبدأ مذكور في المقطع الثاني من جزئية دراستك."
                )
            )

            AppLanguage.FR -> listOf(
                QuizQuestion(
                    id = "fb_1",
                    prompt = "Selon l'extrait étudié dans ($sectionRange), quelle affirmation est exacte ?",
                    options = listOf(
                        keySentence1.take(110),
                        "Ce chapitre ne contient aucune règle ni définition",
                        "Les exemples de cette section sont hors programme",
                        "Aucune des notions du texte ne s'applique ici"
                    ),
                    correctIndex = 0,
                    explanation = "Extrait direct de votre section attachée."
                ),
                QuizQuestion(
                    id = "fb_2",
                    prompt = "Quel terme clé apparaît directement dans votre extrait de $subjectName ?",
                    options = listOf(
                        "Astronomie antique",
                        primaryTerm,
                        "Architecture gothique",
                        "Botanique marine"
                    ),
                    correctIndex = 1,
                    explanation = "Le concept « $primaryTerm » est central dans le passage étudié."
                ),
                QuizQuestion(
                    id = "fb_3",
                    prompt = "Quelle précision complète correctement la section ($sectionRange) ?",
                    options = listOf(
                        "Sauter les exercices pratiques",
                        "Ignorer les conditions initiales",
                        keySentence2.take(110),
                        "Mélanger deux chapitres sans lien"
                    ),
                    correctIndex = 2,
                    explanation = "Tiré directement du corps de votre extrait."
                )
            )

            AppLanguage.EN -> listOf(
                QuizQuestion(
                    id = "fb_1",
                    prompt = "Based strictly on your attached excerpt for ($sectionRange), which statement is accurate?",
                    options = listOf(
                        keySentence1.take(115),
                        "The section states that definitions do not affect problem solving.",
                        "This chapter excludes all quantitative or conceptual relationships.",
                        "None of the ideas in the attached reading apply to $subjectName."
                    ),
                    correctIndex = 0,
                    explanation = "Directly grounded in the opening of your selected study section."
                ),
                QuizQuestion(
                    id = "fb_2",
                    prompt = "Which key concept appears prominently inside your $subjectName reading?",
                    options = listOf(
                        "Medieval maritime trade routes",
                        primaryTerm,
                        "Volcanic plate subduction",
                        "Renaissance fresco pigments"
                    ),
                    correctIndex = 1,
                    explanation = "\"$primaryTerm\" is explicitly covered in the excerpt you attached."
                ),
                QuizQuestion(
                    id = "fb_3",
                    prompt = "Which supporting detail reinforces your mastery of ($sectionRange)?",
                    options = listOf(
                        "Skipping conceptual verification completely",
                        "Replacing section rules with unrelated guesses",
                        keySentence2.take(115),
                        "Ignoring section boundaries when summarizing"
                    ),
                    correctIndex = 2,
                    explanation = "Captured directly from the body of your attached book section."
                )
            )
        }
    }
}
