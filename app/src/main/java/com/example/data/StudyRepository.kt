package com.example.data

import android.content.Context
import com.example.R
import com.example.model.SampleData
import com.example.model.StudySessionDoc
import com.example.model.StudyTaskDoc
import com.example.model.SubjectDoc
import com.example.model.UserProfileDoc
import com.example.model.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(userId: String): Flow<List<SubjectDoc>> = flow {
        val path = "users/$userId/subjects"
        emitAll(
            db.collection("users").document(userId).collection("subjects")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubjectDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<StudySessionDoc>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudySessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<StudyTaskDoc>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudyTaskDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserSeeded(userId: String, displayName: String, email: String, photoUrl: String?): Result<Unit> {
        val userRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile write." }
            val existingProfile = userRef.get().await()
            if (!existingProfile.exists()) {
                val safeName = displayName.ifBlank { "Student" }.take(80)
                val safeEmail = email.take(120)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "totalPoints" to 251L,
                    "currentStreak" to 3L,
                    "bestStreak" to 7L,
                    "dailyGoalMinutes" to 60L,
                    "todayMinutes" to 45L,
                    "lastStudyDate" to todayIsoDate(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    payload["photoUrl"] = photoUrl.take(500)
                }
                userRef.set(payload).await()
            }

            // Seed realistic starter subjects, tasks & forest trees on first sign-in if empty
            val subjectsSnap = userRef.collection("subjects").limit(1).get().await()
            if (subjectsSnap.isEmpty) {
                SampleData.starterSubjects(uid).forEach { subject ->
                    val ref = userRef.collection("subjects").document(subject.id)
                    ref.set(subjectCreateMap(uid, subject)).await()
                }
                SampleData.starterTasks(uid).forEach { task ->
                    val ref = userRef.collection("tasks").document(task.id)
                    ref.set(taskCreateMap(uid, task)).await()
                }
                SampleData.starterSessions(uid).forEach { session ->
                    val ref = userRef.collection("sessions").document(session.id)
                    ref.set(sessionCreateMap(uid, session)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertSubject(subject: SubjectDoc): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val subjectId = subject.id.ifBlank { db.collection("users").document(uid).collection("subjects").document().id }
        val docRef = db.collection("users").document(uid).collection("subjects").document(subjectId)
        return try {
            requireUserId()
            val sanitized = subject.copy(
                name = subject.name.trim().ifBlank { "Untitled Subject" }.take(80),
                iconName = subject.iconName.ifBlank { "menu_book" }.take(40),
                languageTag = if (subject.languageTag in listOf("ar", "en", "fr")) subject.languageTag else "en",
                totalChapters = subject.totalChapters.coerceIn(1L, 200L),
                completedChapters = subject.completedChapters.coerceIn(0L, 200L),
                currentChapterIndex = subject.currentChapterIndex.coerceIn(1L, 200L),
                currentChapterTitle = subject.currentChapterTitle.take(160),
                bookTitle = subject.bookTitle.take(160),
                bookRangeLabel = subject.bookRangeLabel.take(160),
                bookContent = subject.bookContent.take(120000)
            )
            if (subject.id.isBlank()) {
                docRef.set(subjectCreateMap(uid, sanitized)).await()
            } else {
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    docRef.update(
                        mapOf(
                            "name" to sanitized.name,
                            "iconName" to sanitized.iconName,
                            "colorHex" to sanitized.colorHex,
                            "languageTag" to sanitized.languageTag,
                            "totalChapters" to sanitized.totalChapters,
                            "completedChapters" to sanitized.completedChapters,
                            "currentChapterIndex" to sanitized.currentChapterIndex,
                            "currentChapterTitle" to sanitized.currentChapterTitle,
                            "bookTitle" to sanitized.bookTitle,
                            "bookRangeLabel" to sanitized.bookRangeLabel,
                            "bookContent" to sanitized.bookContent,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(subjectCreateMap(uid, sanitized)).await()
                }
            }
            Result.success(subjectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("subjects").document(subjectId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createStudySession(session: StudySessionDoc): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("sessions").document()
        return try {
            requireUserId()
            docRef.set(sessionCreateMap(uid, session)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upgradeSessionWithQuiz(
        sessionId: String,
        newTotalPoints: Long,
        newTreeTier: String,
        scorePercent: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "pointsEarned" to newTotalPoints.coerceIn(0L, 50000L),
                    "treeTier" to newTreeTier,
                    "quizPassed" to true,
                    "quizScorePercent" to scorePercent.toLong().coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileStats(
        totalPoints: Long,
        currentStreak: Long,
        bestStreak: Long,
        todayMinutes: Long,
        dailyGoalMinutes: Long,
        lastStudyDate: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "totalPoints" to totalPoints.coerceAtLeast(0L),
                    "currentStreak" to currentStreak.coerceAtLeast(0L),
                    "bestStreak" to bestStreak.coerceAtLeast(0L),
                    "todayMinutes" to todayMinutes.coerceAtLeast(0L),
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(10L, 600L),
                    "lastStudyDate" to lastStudyDate.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertTask(task: StudyTaskDoc): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val taskId = task.id.ifBlank { db.collection("users").document(uid).collection("tasks").document().id }
        val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
        return try {
            requireUserId()
            val sanitized = task.copy(
                title = task.title.trim().ifBlank { "Study Task" }.take(160),
                notes = task.notes.take(500),
                subjectId = task.subjectId.take(128),
                chapterIndex = task.chapterIndex.coerceIn(0L, 200L),
                googleTaskId = task.googleTaskId.take(200),
                googleTaskListId = task.googleTaskListId.take(200)
            )
            if (task.id.isBlank()) {
                docRef.set(taskCreateMap(uid, sanitized)).await()
            } else {
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    docRef.update(
                        mapOf(
                            "title" to sanitized.title,
                            "notes" to sanitized.notes,
                            "subjectId" to sanitized.subjectId,
                            "chapterIndex" to sanitized.chapterIndex,
                            "completed" to sanitized.completed,
                            "googleTaskId" to sanitized.googleTaskId,
                            "googleTaskListId" to sanitized.googleTaskListId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(taskCreateMap(uid, sanitized)).await()
                }
            }
            Result.success(taskId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    private fun subjectCreateMap(uid: String, s: SubjectDoc): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to s.name.take(80),
        "iconName" to s.iconName.take(40),
        "colorHex" to s.colorHex,
        "languageTag" to (if (s.languageTag in listOf("ar", "en", "fr")) s.languageTag else "en"),
        "totalChapters" to s.totalChapters.coerceIn(1L, 200L),
        "completedChapters" to s.completedChapters.coerceIn(0L, 200L),
        "currentChapterIndex" to s.currentChapterIndex.coerceIn(1L, 200L),
        "currentChapterTitle" to s.currentChapterTitle.take(160),
        "bookTitle" to s.bookTitle.take(160),
        "bookRangeLabel" to s.bookRangeLabel.take(160),
        "bookContent" to s.bookContent.take(120000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun sessionCreateMap(uid: String, s: StudySessionDoc): Map<String, Any> = mapOf(
        "userId" to uid,
        "subjectId" to s.subjectId.take(128),
        "subjectName" to s.subjectName.take(80),
        "subjectColorHex" to s.subjectColorHex,
        "chapterTitle" to s.chapterTitle.take(160),
        "bookRangeLabel" to s.bookRangeLabel.take(160),
        "plannedMinutes" to s.plannedMinutes.coerceIn(1L, 300L),
        "focusedMinutes" to s.focusedMinutes.coerceIn(0L, 300L),
        "pointsEarned" to s.pointsEarned.coerceIn(0L, 50000L),
        "treeTier" to s.treeTier,
        "completionKind" to s.completionKind,
        "quizPassed" to s.quizPassed,
        "quizScorePercent" to s.quizScorePercent.coerceIn(0L, 100L),
        "pomodoroCycles" to s.pomodoroCycles.coerceIn(0L, 20L),
        "studyDate" to s.studyDate.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun taskCreateMap(uid: String, t: StudyTaskDoc): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to t.title.take(160),
        "notes" to t.notes.take(500),
        "subjectId" to t.subjectId.take(128),
        "chapterIndex" to t.chapterIndex.coerceIn(0L, 200L),
        "completed" to t.completed,
        "googleTaskId" to t.googleTaskId.take(200),
        "googleTaskListId" to t.googleTaskListId.take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
