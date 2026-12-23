package com.example.network

import com.example.localization.AppLanguage
import com.example.localization.TrilingualStrings
import com.example.model.CalendarClassificationEngine
import com.example.model.CalendarEventItem
import com.example.model.MotivationalQuote
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------
// Live Quotes API (https://dummyjson.com/quotes/random)
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class DummyJsonQuoteDto(
    val id: Int = 0,
    val quote: String = "",
    val author: String = ""
)

interface QuotesApi {
    @GET("quotes/random")
    suspend fun getRandomQuote(): DummyJsonQuoteDto
}

// ---------------------------------------------------------------------------
// Google Tasks REST API (https://tasks.googleapis.com/tasks/v1/)
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class GoogleTaskListDto(
    val id: String = "",
    val title: String = ""
)

@JsonClass(generateAdapter = true)
data class GoogleTaskListsResponse(
    val items: List<GoogleTaskListDto>? = null
)

@JsonClass(generateAdapter = true)
data class CreateTaskListRequest(
    val title: String
)

@JsonClass(generateAdapter = true)
data class GoogleTaskItemDto(
    val id: String = "",
    val title: String = "",
    val notes: String? = null,
    val status: String = "needsAction"
)

@JsonClass(generateAdapter = true)
data class GoogleTaskItemsResponse(
    val items: List<GoogleTaskItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleTaskPatchRequest(
    val status: String? = null,
    val title: String? = null,
    val notes: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleTaskCreateRequest(
    val title: String,
    val notes: String = ""
)

interface GoogleTasksApi {
    @GET("users/@me/lists")
    suspend fun getTaskLists(
        @Header("Authorization") bearerToken: String
    ): GoogleTaskListsResponse

    @POST("users/@me/lists")
    suspend fun createTaskList(
        @Header("Authorization") bearerToken: String,
        @Body body: CreateTaskListRequest
    ): GoogleTaskListDto

    @GET("lists/{tasklist}/tasks")
    suspend fun getTasks(
        @Header("Authorization") bearerToken: String,
        @Path("tasklist") taskListId: String
    ): GoogleTaskItemsResponse

    @POST("lists/{tasklist}/tasks")
    suspend fun createTask(
        @Header("Authorization") bearerToken: String,
        @Path("tasklist") taskListId: String,
        @Body body: GoogleTaskCreateRequest
    ): GoogleTaskItemDto

    @PATCH("lists/{tasklist}/tasks/{task}")
    suspend fun patchTask(
        @Header("Authorization") bearerToken: String,
        @Path("tasklist") taskListId: String,
        @Path("task") taskId: String,
        @Body body: GoogleTaskPatchRequest
    ): GoogleTaskItemDto
}

// ---------------------------------------------------------------------------
// Google Calendar REST API (https://www.googleapis.com/calendar/v3/)
// Scopes: https://www.googleapis.com/auth/calendar.readonly
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class GoogleCalendarDateTimeDto(
    val dateTime: String? = null,
    val date: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String = "",
    val summary: String? = null,
    val description: String? = null,
    val status: String? = null,
    val start: GoogleCalendarDateTimeDto? = null,
    val end: GoogleCalendarDateTimeDto? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventsResponse(
    val items: List<GoogleCalendarEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventCreateRequest(
    val summary: String,
    val description: String = "",
    val colorId: String = "10", // Basil Emerald — matches app accent color
    val transparency: String = "opaque", // Marks the focus block as Busy
    val start: GoogleCalendarDateTimeDto,
    val end: GoogleCalendarDateTimeDto
)

interface GoogleCalendarApi {
    @GET("calendars/primary/events")
    suspend fun getUpcomingEvents(
        @Header("Authorization") bearerToken: String,
        @Query("timeMin") timeMinIso: String,
        @Query("timeMax") timeMaxIso: String,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime",
        @Query("maxResults") maxResults: Int = 60
    ): GoogleCalendarEventsResponse

    @POST("calendars/primary/events")
    suspend fun createEvent(
        @Header("Authorization") bearerToken: String,
        @Body body: GoogleCalendarEventCreateRequest
    ): GoogleCalendarEventDto
}

object LiveNatureWallpapers {
    // Curated landscape nature photo IDs from Picsum (mountains, lakes, misty forests, lush valleys)
    private val landscapeSeeds = listOf(10, 11, 15, 16, 17, 28, 29, 43, 54, 57, 67, 77, 89, 103, 110)

    fun nextNatureWallpaperUrl(step: Int): String {
        val id = landscapeSeeds[(step.coerceAtLeast(0)) % landscapeSeeds.size]
        return "https://picsum.photos/id/$id/1600/900"
    }
}

class LiveContentAndTasksClient {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val quotesApi: QuotesApi = Retrofit.Builder()
        .baseUrl("https://dummyjson.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(QuotesApi::class.java)

    private val googleTasksApi: GoogleTasksApi = Retrofit.Builder()
        .baseUrl("https://tasks.googleapis.com/tasks/v1/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleTasksApi::class.java)

    private val googleCalendarApi: GoogleCalendarApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/calendar/v3/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleCalendarApi::class.java)

    suspend fun fetchMotivationalQuote(language: AppLanguage, fallbackIndex: Int): MotivationalQuote =
        withContext(Dispatchers.IO) {
            if (language == AppLanguage.EN) {
                try {
                    val dto = quotesApi.getRandomQuote()
                    if (dto.quote.isNotBlank()) {
                        return@withContext MotivationalQuote(
                            text = dto.quote,
                            author = dto.author.ifBlank { "Inspirational" },
                            isLiveApi = true
                        )
                    }
                } catch (_: Exception) {
                    // Graceful fallback to curated trilingual pool when offline
                }
            } else {
                // Attempt live quote and enrich, or serve native AR/FR wisdom
                try {
                    val dto = quotesApi.getRandomQuote()
                    if (dto.quote.isNotBlank() && fallbackIndex % 3 == 2) {
                        return@withContext MotivationalQuote(
                            text = dto.quote,
                            author = dto.author,
                            isLiveApi = true
                        )
                    }
                } catch (_: Exception) {
                }
            }

            val pool = TrilingualStrings.forLanguage(language).quotesFallback
            val picked = pool[fallbackIndex % pool.size]
            MotivationalQuote(text = picked.first, author = picked.second, isLiveApi = false)
        }

    suspend fun ensureStudyTimeListAndFetchTasks(accessToken: String): Result<Pair<String, List<GoogleTaskItemDto>>> =
        withContext(Dispatchers.IO) {
            try {
                val authHeader = "Bearer ${accessToken.removePrefix("Bearer ").trim()}"
                val lists = googleTasksApi.getTaskLists(authHeader).items.orEmpty()
                val studyList = lists.firstOrNull { it.title.equals("Study Time", ignoreCase = true) }
                    ?: googleTasksApi.createTaskList(authHeader, CreateTaskListRequest("Study Time"))
                val tasks = googleTasksApi.getTasks(authHeader, studyList.id).items.orEmpty()
                Result.success(studyList.id to tasks)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createGoogleTask(
        accessToken: String,
        taskListId: String,
        title: String,
        notes: String
    ): Result<GoogleTaskItemDto> = withContext(Dispatchers.IO) {
        try {
            val authHeader = "Bearer ${accessToken.removePrefix("Bearer ").trim()}"
            val created = googleTasksApi.createTask(
                authHeader,
                taskListId,
                GoogleTaskCreateRequest(title = title, notes = notes)
            )
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setGoogleTaskCompleted(
        accessToken: String,
        taskListId: String,
        googleTaskId: String,
        completed: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val authHeader = "Bearer ${accessToken.removePrefix("Bearer ").trim()}"
            googleTasksApi.patchTask(
                authHeader,
                taskListId,
                googleTaskId,
                GoogleTaskPatchRequest(status = if (completed) "completed" else "needsAction")
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSevenDayCalendarEvents(accessToken: String): Result<List<CalendarEventItem>> =
        withContext(Dispatchers.IO) {
            try {
                val authHeader = "Bearer ${accessToken.removePrefix("Bearer ").trim()}"
                val now = System.currentTimeMillis()
                val sevenDaysLater = now + 7L * 24L * 60L * 60L * 1000L
                val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val startDayCal = Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startOfTodayMs = startDayCal.timeInMillis

                val response = googleCalendarApi.getUpcomingEvents(
                    bearerToken = authHeader,
                    timeMinIso = isoFmt.format(Date(startOfTodayMs)),
                    timeMaxIso = isoFmt.format(Date(sevenDaysLater))
                )

                val mapped = response.items.orEmpty()
                    .filter { it.status != "cancelled" }
                    .mapNotNull { dto ->
                        val title = dto.summary?.trim().orEmpty()
                        if (title.isBlank()) return@mapNotNull null
                        val startMs = parseCalendarEpoch(dto.start) ?: return@mapNotNull null
                        val endMs = parseCalendarEpoch(dto.end) ?: (startMs + 30L * 60L * 1000L)
                        val offset = ((startMs - startOfTodayMs) / (24L * 60L * 60L * 1000L)).toInt().coerceIn(0, 6)
                        CalendarEventItem(
                            id = dto.id.ifBlank { "gcal_${startMs}" },
                            title = title,
                            description = dto.description.orEmpty(),
                            startEpochMs = startMs,
                            endEpochMs = endMs,
                            dayOffset = offset,
                            category = CalendarClassificationEngine.classify(title, dto.description.orEmpty()),
                            isLiveGoogleCalendar = true
                        )
                    }
                Result.success(mapped)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createCalendarFocusEvent(
        accessToken: String,
        title: String,
        description: String,
        startEpochMs: Long,
        endEpochMs: Long,
        colorId: String = "10"
    ): Result<CalendarEventItem> = withContext(Dispatchers.IO) {
        try {
            val authHeader = "Bearer ${accessToken.removePrefix("Bearer ").trim()}"
            val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val request = GoogleCalendarEventCreateRequest(
                summary = title,
                description = description,
                colorId = colorId,
                transparency = "opaque",
                start = GoogleCalendarDateTimeDto(dateTime = isoFmt.format(Date(startEpochMs))),
                end = GoogleCalendarDateTimeDto(dateTime = isoFmt.format(Date(endEpochMs)))
            )
            val created = googleCalendarApi.createEvent(authHeader, request)
            Result.success(
                CalendarEventItem(
                    id = created.id.ifBlank { "focus_${startEpochMs}" },
                    title = created.summary?.takeIf { it.isNotBlank() } ?: title,
                    description = created.description ?: description,
                    startEpochMs = startEpochMs,
                    endEpochMs = endEpochMs,
                    dayOffset = 0,
                    category = CalendarClassificationEngine.classify(title, description),
                    isLiveGoogleCalendar = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCalendarEpoch(dt: GoogleCalendarDateTimeDto?): Long? {
        if (dt == null) return null
        val rawDateTime = dt.dateTime
        if (!rawDateTime.isNullOrBlank()) {
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
            )
            for (p in patterns) {
                runCatching {
                    val fmt = SimpleDateFormat(p, Locale.US)
                    if (p.endsWith("'Z'")) fmt.timeZone = TimeZone.getTimeZone("UTC")
                    return fmt.parse(rawDateTime)?.time
                }
            }
        }
        val rawDate = dt.date
        if (!rawDate.isNullOrBlank()) {
            runCatching {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                return fmt.parse(rawDate)?.time
            }
        }
        return null
    }
}
