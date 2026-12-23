package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyTimeDataStore by preferencesDataStore(name = "study_time_prefs")

data class LocalStudySettings(
    val languageOverride: String = "auto",
    val googleClientId: String = "",
    val googleAccessToken: String = "",
    val googleTaskListId: String = "",
    val strictLockEnabled: Boolean = true,
    val whitelistedAppIds: Set<String> = setOf("calculator", "pdf_reader", "dictionary", "notes"),
    val allowedBudgetMinutes: Int = 15,
    val allowedUsedSecondsToday: Int = 0,
    val cooldownUntilEpochMs: Long = 0L,
    val demoModeActive: Boolean = false,
    val subjectDueDates: Map<String, String> = emptyMap(),
    val subjectExamSteps: Map<String, Set<Int>> = emptyMap(),
    val completedChapterIndices: Map<String, Set<Int>> = emptyMap()
)

class LocalPreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_override")
        val GOOGLE_CLIENT_ID = stringPreferencesKey("google_client_id")
        val GOOGLE_ACCESS_TOKEN = stringPreferencesKey("google_access_token")
        val GOOGLE_TASK_LIST_ID = stringPreferencesKey("google_task_list_id")
        val STRICT_LOCK_ENABLED = booleanPreferencesKey("strict_lock_enabled")
        val WHITELISTED_APPS = stringSetPreferencesKey("whitelisted_apps")
        val ALLOWED_BUDGET_MINS = intPreferencesKey("allowed_budget_mins")
        val ALLOWED_USED_SECS = intPreferencesKey("allowed_used_secs")
        val COOLDOWN_UNTIL_MS = longPreferencesKey("cooldown_until_ms")
        val DEMO_MODE = booleanPreferencesKey("demo_mode_active")
        val SUBJECT_DUE_DATES = stringSetPreferencesKey("subject_due_dates")
        val SUBJECT_EXAM_STEPS = stringSetPreferencesKey("subject_exam_steps")
        val COMPLETED_CHAPTER_INDICES = stringSetPreferencesKey("completed_chapter_indices")
    }

    val settingsFlow: Flow<LocalStudySettings> = context.studyTimeDataStore.data.map { prefs ->
        val dueDatesMap = (prefs[Keys.SUBJECT_DUE_DATES] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.indexOf('|')
                if (idx > 0 && idx < entry.lastIndex) {
                    entry.substring(0, idx) to entry.substring(idx + 1)
                } else null
            }
            .toMap()

        val examStepsMap = mutableMapOf<String, MutableSet<Int>>()
        (prefs[Keys.SUBJECT_EXAM_STEPS] ?: emptySet()).forEach { entry ->
            val idx = entry.indexOf('|')
            if (idx > 0 && idx < entry.lastIndex) {
                val id = entry.substring(0, idx)
                val step = entry.substring(idx + 1).toIntOrNull()
                if (step != null && step in 1..2) {
                    examStepsMap.getOrPut(id) { mutableSetOf() }.add(step)
                }
            }
        }

        val chaptersMap = mutableMapOf<String, MutableSet<Int>>()
        (prefs[Keys.COMPLETED_CHAPTER_INDICES] ?: emptySet()).forEach { entry ->
            val idx = entry.indexOf('|')
            if (idx > 0 && idx < entry.lastIndex) {
                val id = entry.substring(0, idx)
                val chapter = entry.substring(idx + 1).toIntOrNull()
                if (chapter != null && chapter >= 1) {
                    chaptersMap.getOrPut(id) { mutableSetOf() }.add(chapter)
                }
            }
        }

        LocalStudySettings(
            languageOverride = prefs[Keys.LANGUAGE] ?: "auto",
            googleClientId = prefs[Keys.GOOGLE_CLIENT_ID] ?: "",
            googleAccessToken = prefs[Keys.GOOGLE_ACCESS_TOKEN] ?: "",
            googleTaskListId = prefs[Keys.GOOGLE_TASK_LIST_ID] ?: "",
            strictLockEnabled = prefs[Keys.STRICT_LOCK_ENABLED] ?: true,
            whitelistedAppIds = prefs[Keys.WHITELISTED_APPS] ?: setOf("calculator", "pdf_reader", "dictionary", "notes"),
            allowedBudgetMinutes = prefs[Keys.ALLOWED_BUDGET_MINS] ?: 15,
            allowedUsedSecondsToday = prefs[Keys.ALLOWED_USED_SECS] ?: 0,
            cooldownUntilEpochMs = prefs[Keys.COOLDOWN_UNTIL_MS] ?: 0L,
            demoModeActive = prefs[Keys.DEMO_MODE] ?: false,
            subjectDueDates = dueDatesMap,
            subjectExamSteps = examStepsMap.mapValues { it.value.toSet() },
            completedChapterIndices = chaptersMap.mapValues { it.value.toSet() }
        )
    }

    suspend fun setLanguageOverride(code: String) {
        context.studyTimeDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setGoogleTasksConfig(clientId: String, accessToken: String, listId: String) {
        context.studyTimeDataStore.edit {
            it[Keys.GOOGLE_CLIENT_ID] = clientId.trim()
            it[Keys.GOOGLE_ACCESS_TOKEN] = accessToken.trim()
            it[Keys.GOOGLE_TASK_LIST_ID] = listId.trim()
        }
    }

    suspend fun setStrictLockEnabled(enabled: Boolean) {
        context.studyTimeDataStore.edit { it[Keys.STRICT_LOCK_ENABLED] = enabled }
    }

    suspend fun setWhitelistedApps(ids: Set<String>) {
        context.studyTimeDataStore.edit { it[Keys.WHITELISTED_APPS] = ids }
    }

    suspend fun setAllowedAppUsage(usedSeconds: Int, cooldownUntilMs: Long) {
        context.studyTimeDataStore.edit {
            it[Keys.ALLOWED_USED_SECS] = usedSeconds
            it[Keys.COOLDOWN_UNTIL_MS] = cooldownUntilMs
        }
    }

    suspend fun setDemoModeActive(active: Boolean) {
        context.studyTimeDataStore.edit { it[Keys.DEMO_MODE] = active }
    }

    suspend fun setSubjectDueDate(subjectId: String, dueDate: String) {
        val cleanId = subjectId.trim()
        if (cleanId.isEmpty()) return
        context.studyTimeDataStore.edit { prefs ->
            val current = (prefs[Keys.SUBJECT_DUE_DATES] ?: emptySet())
                .filterNot { it.startsWith("$cleanId|") }
                .toMutableSet()
            if (dueDate.isNotBlank()) {
                current.add("$cleanId|${dueDate.trim()}")
            }
            prefs[Keys.SUBJECT_DUE_DATES] = current
        }
    }

    suspend fun setSubjectExamStepPassed(subjectId: String, step: Int, passed: Boolean) {
        val cleanId = subjectId.trim()
        if (cleanId.isEmpty() || step !in 1..2) return
        val key = "$cleanId|$step"
        context.studyTimeDataStore.edit { prefs ->
            val current = (prefs[Keys.SUBJECT_EXAM_STEPS] ?: emptySet()).toMutableSet()
            if (passed) current.add(key) else current.remove(key)
            prefs[Keys.SUBJECT_EXAM_STEPS] = current
        }
    }

    suspend fun markChapterCompleted(subjectId: String, chapterNumber: Int) {
        val cleanId = subjectId.trim()
        if (cleanId.isEmpty() || chapterNumber < 1) return
        val key = "$cleanId|$chapterNumber"
        context.studyTimeDataStore.edit { prefs ->
            val current = (prefs[Keys.COMPLETED_CHAPTER_INDICES] ?: emptySet()).toMutableSet()
            current.add(key)
            prefs[Keys.COMPLETED_CHAPTER_INDICES] = current
        }
    }
}
