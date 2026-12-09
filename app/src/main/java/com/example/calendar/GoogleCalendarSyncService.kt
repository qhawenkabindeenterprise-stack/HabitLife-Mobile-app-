package com.example.calendar

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@JsonClass(generateAdapter = true)
data class GoogleCalendarPrimaryResponse(
    val id: String? = null,
    val summary: String? = null,
    val timeZone: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventsResponse(
    val summary: String? = null,
    val timeZone: String? = null,
    val items: List<GoogleCalendarEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val status: String? = null,
    val start: GoogleCalendarDateTimeDto? = null,
    val end: GoogleCalendarDateTimeDto? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarDateTimeDto(
    val dateTime: String? = null,
    val date: String? = null,
    val timeZone: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateCalendarEventRequest(
    val summary: String,
    val description: String? = null,
    val start: GoogleCalendarDateTimeDto,
    val end: GoogleCalendarDateTimeDto
)

interface GoogleCalendarApi {
    @GET("calendars/primary")
    suspend fun getPrimaryCalendar(
        @Header("Authorization") authHeader: String
    ): Response<GoogleCalendarPrimaryResponse>

    @GET("calendars/primary/events")
    suspend fun getEvents(
        @Header("Authorization") authHeader: String,
        @Query("timeMin") timeMin: String,
        @Query("timeMax") timeMax: String,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime",
        @Query("maxResults") maxResults: Int = 50
    ): Response<GoogleCalendarEventsResponse>

    @POST("calendars/primary/events")
    suspend fun createEvent(
        @Header("Authorization") authHeader: String,
        @Body event: CreateCalendarEventRequest
    ): Response<GoogleCalendarEventDto>
}

data class CalendarDayItem(
    val date: LocalDate,
    val dayLetter: String,
    val dayNumber: Int,
    val isToday: Boolean,
    val eventCount: Int = 0
)

data class SyncedCalendarEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val timeLabel: String
)

data class GoogleCalendarSyncState(
    val syncedToday: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val weekAnchorDate: LocalDate = LocalDate.now(),
    val weekDays: List<CalendarDayItem> = GoogleCalendarSyncService.buildWeekDays(
        anchorDate = LocalDate.now(),
        today = LocalDate.now(),
        eventsByDate = emptyMap()
    ),
    val calendarTimeZone: String = ZoneId.systemDefault().id,
    val calendarSummary: String? = null,
    val isSyncedWithGoogle: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedLabel: String? = null,
    val syncError: String? = null,
    val eventsByDate: Map<LocalDate, List<SyncedCalendarEvent>> = emptyMap(),
    val accessToken: String? = null
)

object GoogleCalendarSyncService {

    private const val TAG = "GoogleCalendarSync"
    private const val BASE_URL = "https://www.googleapis.com/calendar/v3/"

    val CALENDAR_SCOPES: List<Scope> by lazy {
        listOf(
            Scope("https://www.googleapis.com/auth/calendar.readonly"),
            Scope("https://www.googleapis.com/auth/calendar.events")
        )
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logger)
            .build()
    }

    private val api: GoogleCalendarApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleCalendarApi::class.java)
    }

    fun buildWeekDays(
        anchorDate: LocalDate,
        today: LocalDate,
        eventsByDate: Map<LocalDate, List<SyncedCalendarEvent>>
    ): List<CalendarDayItem> {
        val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (0..6).map { offset ->
            val date = monday.plusDays(offset.toLong())
            val letter = when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "M"
                DayOfWeek.TUESDAY -> "T"
                DayOfWeek.WEDNESDAY -> "W"
                DayOfWeek.THURSDAY -> "T"
                DayOfWeek.FRIDAY -> "F"
                DayOfWeek.SATURDAY -> "S"
                DayOfWeek.SUNDAY -> "S"
            }
            CalendarDayItem(
                date = date,
                dayLetter = letter,
                dayNumber = date.dayOfMonth,
                isToday = date == today,
                eventCount = eventsByDate[date]?.size ?: 0
            )
        }
    }

    fun authorizeCalendarAccess(
        activity: Activity,
        onNeedsResolution: (PendingIntent) -> Unit,
        onTokenReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(CALENDAR_SCOPES)
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        onNeedsResolution(pendingIntent)
                    } else {
                        onError("Google Calendar permission intent unavailable.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onTokenReady(token)
                    } else {
                        onError("Unable to obtain Google Calendar access token.")
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Google Calendar authorization failed: ${e.message}")
                onError(e.localizedMessage ?: "Google Calendar authorization failed.")
            }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): Result<String> {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                Result.success(token)
            } else {
                Result.failure(IllegalStateException("Google Calendar access token was empty."))
            }
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncCalendarWithToken(
        accessToken: String,
        targetWeekAnchor: LocalDate? = null,
        preserveSelectedDate: Boolean = false,
        previousSelectedDate: LocalDate = LocalDate.now()
    ): Result<GoogleCalendarSyncState> = withContext(Dispatchers.IO) {
        try {
            val authHeader = "Bearer $accessToken"
            val primaryResponse = api.getPrimaryCalendar(authHeader)
            if (!primaryResponse.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("Google Calendar API error (${primaryResponse.code()}).")
                )
            }

            val primaryBody = primaryResponse.body()
            val zoneId = resolveZoneId(primaryBody?.timeZone)
            val serverInstant = parseServerInstant(primaryResponse.headers()["Date"])
            val syncedToday = ZonedDateTime.ofInstant(serverInstant, zoneId).toLocalDate()
            val anchor = targetWeekAnchor ?: syncedToday
            val selected = if (preserveSelectedDate) previousSelectedDate else syncedToday

            val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekEndExclusive = monday.plusDays(7)

            val timeMinIso = monday.atStartOfDay(zoneId).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val timeMaxIso = weekEndExclusive.atStartOfDay(zoneId).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

            val eventsResponse = api.getEvents(
                authHeader = authHeader,
                timeMin = timeMinIso,
                timeMax = timeMaxIso
            )

            val eventsMap = mutableMapOf<LocalDate, MutableList<SyncedCalendarEvent>>()
            if (eventsResponse.isSuccessful) {
                val items = eventsResponse.body()?.items.orEmpty()
                items.forEachIndexed { idx, dto ->
                    if (dto.status == "cancelled") return@forEachIndexed
                    val parsed = parseEventStart(dto.start, zoneId)
                    if (parsed != null) {
                        val (eventDate, timeLabel) = parsed
                        val title = dto.summary?.ifBlank { null } ?: "(Untitled Event)"
                        val eventItem = SyncedCalendarEvent(
                            id = dto.id ?: "gcal_$idx",
                            title = title,
                            date = eventDate,
                            timeLabel = timeLabel
                        )
                        eventsMap.getOrPut(eventDate) { mutableListOf() }.add(eventItem)
                    }
                }
            }

            val syncedTimeStr = ZonedDateTime.ofInstant(serverInstant, zoneId)
                .format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))

            Result.success(
                GoogleCalendarSyncState(
                    syncedToday = syncedToday,
                    selectedDate = selected,
                    weekAnchorDate = anchor,
                    weekDays = buildWeekDays(anchor, syncedToday, eventsMap),
                    calendarTimeZone = zoneId.id,
                    calendarSummary = primaryBody?.summary ?: primaryBody?.id,
                    isSyncedWithGoogle = true,
                    isSyncing = false,
                    lastSyncedLabel = "Synced $syncedTimeStr",
                    syncError = null,
                    eventsByDate = eventsMap,
                    accessToken = accessToken
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed syncing Google Calendar", e)
            Result.failure(e)
        }
    }

    suspend fun createHabitEventOnGoogleCalendar(
        accessToken: String,
        title: String,
        description: String,
        date: LocalDate,
        reminderTime: String?,
        timeZoneId: String
    ): Result<SyncedCalendarEvent> = withContext(Dispatchers.IO) {
        try {
            val zoneId = resolveZoneId(timeZoneId)
            val parsedTime = parseReminderTime(reminderTime)
            val startZoned = ZonedDateTime.of(date, parsedTime, zoneId)
            val endZoned = startZoned.plusMinutes(30)

            val request = CreateCalendarEventRequest(
                summary = "Habit Life: $title",
                description = description.ifBlank { "Scheduled habit routine from Habit Life" },
                start = GoogleCalendarDateTimeDto(
                    dateTime = startZoned.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    timeZone = zoneId.id
                ),
                end = GoogleCalendarDateTimeDto(
                    dateTime = endZoned.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    timeZone = zoneId.id
                )
            )

            val response = api.createEvent("Bearer $accessToken", request)
            if (response.isSuccessful) {
                val body = response.body()
                val timeLabel = parsedTime.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
                Result.success(
                    SyncedCalendarEvent(
                        id = body?.id ?: "gcal_${System.currentTimeMillis()}",
                        title = body?.summary ?: request.summary,
                        date = date,
                        timeLabel = timeLabel
                    )
                )
            } else {
                Result.failure(IllegalStateException("Could not create event (${response.code()})."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseServerInstant(dateHeader: String?): Instant {
        if (dateHeader.isNullOrBlank()) return Instant.now()
        return try {
            ZonedDateTime.parse(dateHeader, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
        } catch (_: Exception) {
            Instant.now()
        }
    }

    internal fun resolveZoneId(timeZone: String?): ZoneId {
        if (timeZone.isNullOrBlank()) return ZoneId.systemDefault()
        return try {
            ZoneId.of(timeZone)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }
    }

    private fun parseEventStart(
        start: GoogleCalendarDateTimeDto?,
        fallbackZone: ZoneId
    ): Pair<LocalDate, String>? {
        if (start == null) return null
        val dt = start.dateTime
        if (!dt.isNullOrBlank()) {
            return try {
                val offsetDateTime = OffsetDateTime.parse(dt)
                val zoned = offsetDateTime.atZoneSameInstant(fallbackZone)
                val label = zoned.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
                zoned.toLocalDate() to label
            } catch (_: Exception) {
                null
            }
        }
        val dateOnly = start.date
        if (!dateOnly.isNullOrBlank()) {
            return try {
                LocalDate.parse(dateOnly) to "All day"
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun parseReminderTime(reminderTime: String?): LocalTime {
        if (reminderTime.isNullOrBlank()) return LocalTime.of(9, 0)
        return try {
            val parts = reminderTime.trim().split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
            val min = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            LocalTime.of(hour, min)
        } catch (_: Exception) {
            LocalTime.of(9, 0)
        }
    }
}
