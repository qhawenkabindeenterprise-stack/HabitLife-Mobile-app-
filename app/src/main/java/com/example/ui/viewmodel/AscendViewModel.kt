package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantTracker
import com.example.ai.ElevenLabsAgentService
import com.example.ai.ElevenLabsAgentSummary
import com.example.ai.GeminiMikeAssistant
import com.example.ai.LiveSpeechRecognizerController
import com.example.ai.MikeActionType
import com.example.ai.MikeChatTurn
import com.example.ai.MikePendingActionPlan
import com.example.ai.MikeProposedAction
import com.example.calendar.GoogleCalendarSyncService
import com.example.calendar.GoogleCalendarSyncState
import com.example.data.db.AscendDatabase
import com.example.data.db.DatabaseInitializer
import com.example.data.model.AppBlockerConfigEntity
import com.example.data.model.FriendEntity
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitType
import com.example.data.model.PornCleanTrackerEntity
import com.example.data.model.ScienceStoryEntity
import com.example.data.model.TestimonialEntity
import com.example.data.model.UrgeSurfingLogEntity
import com.example.data.model.UserProfileEntity
import com.example.data.local.AdhdMealPlanEntry
import com.example.data.local.MikePlannerManager
import com.example.data.local.MikeScheduleBlock
import com.example.data.local.RememberItem
import com.example.data.local.RememberItemsManager
import com.example.data.local.TimeActivityLog
import com.example.data.local.TimeActivityLogManager
import com.example.data.local.TimeLogCategory
import com.example.data.repository.AscendRepository
import com.example.data.repository.FirestoreHabitSyncRepository
import com.example.reminder.ReminderManager
import com.example.shield.FilterEvaluationResult
import com.example.shield.PornContentFilterApi
import com.example.shield.WebsiteBlocklistManager
import com.example.update.AppUpdateService
import com.example.update.AppUpdateStatus
import com.google.android.play.core.install.model.InstallStatus
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AscendUiState(
    val goodHabits: List<HabitEntity> = emptyList(),
    val badHabits: List<HabitEntity> = emptyList(),
    val allHabits: List<HabitEntity> = emptyList(),
    val logs: List<HabitLogEntity> = emptyList(),
    val userProfile: UserProfileEntity = UserProfileEntity(),
    val appBlockers: List<AppBlockerConfigEntity> = emptyList(),
    val testimonials: List<TestimonialEntity> = emptyList(),
    val scienceStories: List<ScienceStoryEntity> = emptyList(),
    val urgeLogs: List<UrgeSurfingLogEntity> = emptyList(),
    val friends: List<FriendEntity> = emptyList(),
    val pornTracker: PornCleanTrackerEntity = PornCleanTrackerEntity(),
    val isDarkMode: Boolean = true,
    val selectedNavigationIndex: Int = 0,
    val habitSubTab: Int = 0, // 0 = Good Habits, 1 = Underload Taper
    val isUrgeSurferOpen: Boolean = false,
    val isEmergencySosOpen: Boolean = false,
    val isAddHabitOpen: Boolean = false,
    val isInviteFriendDialogOpen: Boolean = false,
    val isAddFriendDialogOpen: Boolean = false,
    val editingHabit: HabitEntity? = null,
    val activeScienceStory: ScienceStoryEntity? = null,
    val isFocusLockActive: Boolean = false,
    val focusLockRemainingMinutes: Int = 0,
    val testNotificationSent: Boolean = false,
    val safeSearchDnsEnabled: Boolean = true,
    val activePornIntervention: FilterEvaluationResult? = null,
    val lastCleanSearchUrl: String? = null,
    val isContentFilterChecking: Boolean = false,
    val contentFilterStatusNote: String? = null,
    val blockedWebsites: List<String> = emptyList(),
    val blocklistInputError: String? = null,
    val activeGuardedWebUrl: String? = null,
    val blockedWebsiteAttemptUrl: String? = null,
    val blockedWebsiteMatchedRule: String? = null,
    val calendarSyncState: GoogleCalendarSyncState = GoogleCalendarSyncState(),
    val calendarActionMessage: String? = null,
    val selectedOccupation: String = "",
    val selectedSetupCategories: Set<String> = emptySet(),
    val mikeMessages: List<MikeMessage> = emptyList(),
    val elevenLabsAgents: List<ElevenLabsAgentSummary> = emptyList(),
    val selectedElevenLabsAgentId: String? = null,
    val isElevenLabsConnected: Boolean = false,
    val isConnectingElevenLabs: Boolean = false,
    val isMikeResponding: Boolean = false,
    val isMikeSpeaking: Boolean = false,
    val isMikeVoiceResponsesEnabled: Boolean = true,
    val isMikeListeningLive: Boolean = false,
    val mikeDraftInput: String = "",
    val isRecordingAudio: Boolean = false,
    val isTranscribingAudio: Boolean = false,
    val transcribedAudioText: String? = null,
    val transcribedLanguage: String? = null,
    val transcribedFileName: String? = null,
    val mikeStatusNote: String? = null,
    val mikeError: String? = null,
    val mikeSchedules: List<MikeScheduleBlock> = emptyList(),
    val mikeMealPlan: List<AdhdMealPlanEntry> = emptyList(),
    val pendingConfirmationPlan: MikePendingActionPlan? = null,
    val appUpdateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    val fiveMinuteReminderHabitIds: Set<Long> = emptySet(),
    val rememberItems: List<RememberItem> = emptyList(),
    val isRememberTwoMinuteNotifyEnabled: Boolean = false,
    val timeActivityLogs: List<TimeActivityLog> = emptyList()
)

data class MikeMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sourceLabel: String? = null
)

class AscendViewModel(application: Application) : AndroidViewModel(application) {

    private val database: AscendDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AscendDatabase.getDatabase(application)
    }
    private val repository: AscendRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AscendRepository(database)
    }
    private val firestoreSyncRepository: FirestoreHabitSyncRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        FirestoreHabitSyncRepository(application)
    }
    private val reminderManager: ReminderManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ReminderManager(application)
    }

    private val _uiState = MutableStateFlow(AscendUiState())
    val uiState: StateFlow<AscendUiState> = _uiState.asStateFlow()

    init {
        // Initialize database, seed data, prefs, and Room flow collectors completely off the main thread
        // so MainActivity first-frame SurfaceSyncGroup transactions commit immediately.
        viewModelScope.launch(Dispatchers.IO) {
            val db = database
            DatabaseInitializer.populateInitialDataIfEmpty(db)
            val prefs = getApplication<Application>().getSharedPreferences("habit_life_setup_prefs", android.content.Context.MODE_PRIVATE)
            val savedOccupation = prefs.getString("user_occupation", "").orEmpty()
            val savedCats = prefs.getStringSet("setup_categories", emptySet()) ?: emptySet()
            val savedBlockedSites = WebsiteBlocklistManager.getBlockedWebsites(getApplication())
            val savedFiveMinIds = ReminderManager.getFiveMinuteReminderIds(getApplication())
            val savedRememberItems = RememberItemsManager.getItems(getApplication())
            val savedRememberTwoMin = RememberItemsManager.isTwoMinuteNotifyEnabled(getApplication())
            val savedTimeLogs = TimeActivityLogManager.getLogs(getApplication())
            val savedSchedules = MikePlannerManager.getScheduleBlocks(getApplication())
            val savedMeals = MikePlannerManager.getMealPlan(getApplication())
            val savedVoiceEnabled = MikePlannerManager.isVoiceResponsesEnabled(getApplication())
            if (savedRememberTwoMin && savedRememberItems.any { !it.isDone }) {
                reminderManager.scheduleNextTwoMinuteRememberTrigger()
            }
            _uiState.update {
                it.copy(
                    selectedOccupation = savedOccupation,
                    selectedSetupCategories = savedCats,
                    blockedWebsites = savedBlockedSites,
                    fiveMinuteReminderHabitIds = savedFiveMinIds,
                    rememberItems = savedRememberItems,
                    isRememberTwoMinuteNotifyEnabled = savedRememberTwoMin,
                    timeActivityLogs = savedTimeLogs,
                    mikeSchedules = savedSchedules,
                    mikeMealPlan = savedMeals,
                    isMikeVoiceResponsesEnabled = savedVoiceEnabled
                )
            }

            launch { checkForAppUpdatesInternal() }
            launch { observeAppUpdateProgress() }

            launch {
                combine(
                    repository.goodHabits.distinctUntilChanged(),
                    repository.badHabits.distinctUntilChanged(),
                    repository.allHabits.distinctUntilChanged(),
                    repository.allLogs.distinctUntilChanged(),
                    repository.userProfile.distinctUntilChanged()
                ) { good, bad, all, logs, profile ->
                    CoreHabitSnapshot(good, bad, all, logs, profile)
                }
                    .flowOn(Dispatchers.IO)
                    .collectLatest { snap ->
                        _uiState.update { state ->
                            state.copy(
                                goodHabits = snap.good,
                                badHabits = snap.bad,
                                allHabits = snap.all,
                                logs = snap.logs,
                                userProfile = snap.profile ?: state.userProfile
                            )
                        }
                    }
            }

            launch {
                combine(
                    combine(
                        repository.appBlockers.distinctUntilChanged(),
                        repository.testimonials.distinctUntilChanged(),
                        repository.scienceStories.distinctUntilChanged(),
                        ::Triple
                    ),
                    combine(
                        repository.urgeLogs.distinctUntilChanged(),
                        repository.friends.distinctUntilChanged(),
                        repository.pornTracker.distinctUntilChanged(),
                        ::Triple
                    )
                ) { (blockers, testimonials, stories), (urgeLogs, friends, pornTracker) ->
                    SecondaryDataSnapshot(blockers, testimonials, stories, urgeLogs, friends, pornTracker)
                }
                    .flowOn(Dispatchers.IO)
                    .collectLatest { snap ->
                        _uiState.update { state ->
                            state.copy(
                                appBlockers = snap.blockers,
                                testimonials = snap.testimonials,
                                scienceStories = snap.stories,
                                urgeLogs = snap.urgeLogs,
                                friends = snap.friends,
                                pornTracker = snap.pornTracker ?: state.pornTracker
                            )
                        }
                    }
            }
        }
    }

    private data class CoreHabitSnapshot(
        val good: List<HabitEntity>,
        val bad: List<HabitEntity>,
        val all: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val profile: UserProfileEntity?
    )

    private data class SecondaryDataSnapshot(
        val blockers: List<AppBlockerConfigEntity>,
        val testimonials: List<TestimonialEntity>,
        val stories: List<ScienceStoryEntity>,
        val urgeLogs: List<UrgeSurfingLogEntity>,
        val friends: List<FriendEntity>,
        val pornTracker: PornCleanTrackerEntity?
    )

    fun setNavigationIndex(index: Int) {
        _uiState.update { it.copy(selectedNavigationIndex = index) }
    }

    fun setHabitSubTab(tab: Int) {
        _uiState.update { it.copy(habitSubTab = tab) }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(isDarkMode = !it.isDarkMode) }
    }

    fun openUrgeSurfer(open: Boolean) {
        _uiState.update { it.copy(isUrgeSurferOpen = open) }
    }

    fun openEmergencySos(open: Boolean) {
        _uiState.update { it.copy(isEmergencySosOpen = open) }
    }

    fun openAddHabit(open: Boolean, habit: HabitEntity? = null) {
        _uiState.update { it.copy(isAddHabitOpen = open, editingHabit = habit) }
    }

    fun openScienceStory(story: ScienceStoryEntity?) {
        _uiState.update { it.copy(activeScienceStory = story) }
    }

    fun openInviteFriendDialog(open: Boolean) {
        _uiState.update { it.copy(isInviteFriendDialogOpen = open) }
    }

    fun openAddFriendDialog(open: Boolean) {
        _uiState.update { it.copy(isAddFriendDialogOpen = open) }
    }

    fun toggleSafeSearchDns() {
        _uiState.update { it.copy(safeSearchDnsEnabled = !it.safeSearchDnsEnabled) }
    }

    fun completeHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val markingDone = habit.lastCompletedDate != today
            repository.completeHabit(habit)
            if (markingDone) {
                reminderManager.cancelFiveMinuteTaskReminder(habit.id)
                _uiState.update {
                    it.copy(fiveMinuteReminderHabitIds = ReminderManager.getFiveMinuteReminderIds(getApplication()))
                }
            }
        }
    }

    fun toggleHabitForDate(habit: HabitEntity, date: LocalDate) {
        viewModelScope.launch(Dispatchers.IO) {
            val today = LocalDate.now()
            val markingDoneToday = date == today && habit.lastCompletedDate != today.toString()
            repository.toggleHabitForDate(habit, date.toString())
            if (markingDoneToday) {
                reminderManager.cancelFiveMinuteTaskReminder(habit.id)
                _uiState.update {
                    it.copy(fiveMinuteReminderHabitIds = ReminderManager.getFiveMinuteReminderIds(getApplication()))
                }
            }
        }
    }

    fun toggleFiveMinuteReminder(habit: HabitEntity) {
        val today = LocalDate.now().toString()
        val isDoneToday = habit.lastCompletedDate == today
        if (isDoneToday) {
            reminderManager.cancelFiveMinuteTaskReminder(habit.id)
        } else {
            reminderManager.toggleFiveMinuteTaskReminder(habit.id, habit.title)
        }
        _uiState.update {
            it.copy(fiveMinuteReminderHabitIds = ReminderManager.getFiveMinuteReminderIds(getApplication()))
        }
    }

    fun advanceUnderloadStage(habit: HabitEntity) {
        viewModelScope.launch {
            repository.advanceUnderloadPhase(habit)
        }
    }

    fun logRelapse(habit: HabitEntity, notes: String, cravingIntensity: Int) {
        viewModelScope.launch {
            repository.logRelapseOrSlipUp(habit, notes, cravingIntensity)
        }
    }

    fun saveHabit(
        title: String,
        description: String,
        type: HabitType,
        category: HabitCategory,
        reminderTime: String,
        dailyAllowance: Int,
        unit: String,
        replacement: String,
        triggerCue: String
    ) {
        viewModelScope.launch {
            val existing = _uiState.value.editingHabit
            if (existing != null) {
                val updated = existing.copy(
                    title = title,
                    description = description,
                    type = type,
                    category = category,
                    reminderTime = reminderTime,
                    currentDailyAllowance = dailyAllowance,
                    underloadUnit = unit,
                    replacementHabit = replacement,
                    triggerCue = triggerCue
                )
                repository.updateHabit(updated)
                if (updated.reminderEnabled && !updated.reminderTime.isNullOrEmpty()) {
                    reminderManager.scheduleHabitAlarm(updated.id, updated.title, updated.reminderTime)
                }
            } else {
                val newHabit = HabitEntity(
                    title = title,
                    description = description,
                    type = type,
                    category = category,
                    reminderTime = reminderTime,
                    currentDailyAllowance = dailyAllowance,
                    underloadUnit = unit,
                    replacementHabit = replacement,
                    triggerCue = triggerCue,
                    underloadStage = 1,
                    reductionPercent = if (type == HabitType.BAD) 20 else 0
                )
                val newId = repository.insertHabit(newHabit)
                if (!reminderTime.isNullOrEmpty()) {
                    reminderManager.scheduleHabitAlarm(newId, title, reminderTime)
                }
            }
            _uiState.update { it.copy(isAddHabitOpen = false, editingHabit = null) }
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            reminderManager.cancelHabitAlarm(habit.id)
            _uiState.update {
                it.copy(fiveMinuteReminderHabitIds = ReminderManager.getFiveMinuteReminderIds(getApplication()))
            }
            repository.deleteHabit(habit)
            firestoreSyncRepository.deleteHabitFromCloud(habit.id)
        }
    }

    // --- Google Calendar API Sync Methods ---
    fun selectCalendarDate(date: LocalDate) {
        _uiState.update { state ->
            state.copy(
                calendarSyncState = state.calendarSyncState.copy(selectedDate = date)
            )
        }
    }

    fun shiftCalendarWeek(deltaWeeks: Long) {
        val current = _uiState.value.calendarSyncState
        val newAnchor = current.weekAnchorDate.plusWeeks(deltaWeeks)
        val newSelected = current.selectedDate.plusWeeks(deltaWeeks)
        _uiState.update { state ->
            state.copy(
                calendarSyncState = state.calendarSyncState.copy(
                    weekAnchorDate = newAnchor,
                    selectedDate = newSelected,
                    weekDays = GoogleCalendarSyncService.buildWeekDays(
                        anchorDate = newAnchor,
                        today = current.syncedToday,
                        eventsByDate = current.eventsByDate
                    )
                )
            )
        }
        val token = current.accessToken
        if (!token.isNullOrBlank()) {
            syncWithGoogleCalendarToken(token, targetWeekAnchor = newAnchor, preserveSelectedDate = true)
        }
    }

    fun jumpCalendarToToday() {
        val current = _uiState.value.calendarSyncState
        val today = current.syncedToday
        _uiState.update { state ->
            state.copy(
                calendarSyncState = state.calendarSyncState.copy(
                    weekAnchorDate = today,
                    selectedDate = today,
                    weekDays = GoogleCalendarSyncService.buildWeekDays(
                        anchorDate = today,
                        today = today,
                        eventsByDate = current.eventsByDate
                    )
                )
            )
        }
        val token = current.accessToken
        if (!token.isNullOrBlank()) {
            syncWithGoogleCalendarToken(token, targetWeekAnchor = today, preserveSelectedDate = false)
        }
    }

    fun setCalendarSyncLoading() {
        _uiState.update { state ->
            state.copy(
                calendarSyncState = state.calendarSyncState.copy(isSyncing = true, syncError = null)
            )
        }
    }

    fun setCalendarSyncError(message: String) {
        _uiState.update { state ->
            state.copy(
                calendarSyncState = state.calendarSyncState.copy(isSyncing = false, syncError = message)
            )
        }
    }

    fun syncWithGoogleCalendarToken(
        accessToken: String,
        targetWeekAnchor: LocalDate? = null,
        preserveSelectedDate: Boolean = false
    ) {
        viewModelScope.launch {
            val prevState = _uiState.value.calendarSyncState
            _uiState.update {
                it.copy(calendarSyncState = prevState.copy(isSyncing = true, syncError = null))
            }
            val result = GoogleCalendarSyncService.syncCalendarWithToken(
                accessToken = accessToken,
                targetWeekAnchor = targetWeekAnchor,
                preserveSelectedDate = preserveSelectedDate,
                previousSelectedDate = prevState.selectedDate
            )
            result.onSuccess { syncedState ->
                _uiState.update {
                    it.copy(
                        calendarSyncState = syncedState,
                        calendarActionMessage = "Calendar date synced (${syncedState.syncedToday})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        calendarSyncState = it.calendarSyncState.copy(
                            isSyncing = false,
                            syncError = err.localizedMessage ?: "Failed to sync with Google Calendar API."
                        )
                    )
                }
            }
        }
    }

    fun addHabitToGoogleCalendar(habit: HabitEntity) {
        val calState = _uiState.value.calendarSyncState
        val token = calState.accessToken
        if (token.isNullOrBlank()) {
            _uiState.update {
                it.copy(calendarActionMessage = "Tap 'Sync Google Calendar' first to link your account.")
            }
            return
        }
        viewModelScope.launch {
            val result = GoogleCalendarSyncService.createHabitEventOnGoogleCalendar(
                accessToken = token,
                title = habit.title,
                description = habit.description,
                date = calState.selectedDate,
                reminderTime = habit.reminderTime,
                timeZoneId = calState.calendarTimeZone
            )
            result.onSuccess {
                syncWithGoogleCalendarToken(
                    accessToken = token,
                    targetWeekAnchor = calState.weekAnchorDate,
                    preserveSelectedDate = true
                )
                _uiState.update {
                    it.copy(calendarActionMessage = "Added \"${habit.title}\" to Google Calendar")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(calendarActionMessage = err.localizedMessage ?: "Failed to add event to Google Calendar")
                }
            }
        }
    }

    fun clearCalendarActionMessage() {
        _uiState.update { it.copy(calendarActionMessage = null) }
    }

    fun recordUrgeSurfing(
        category: HabitCategory,
        title: String,
        intensityBefore: Int,
        intensityAfter: Int,
        durationSeconds: Int,
        technique: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.recordUrgeSurfing(
                category = category,
                title = title,
                intensityBefore = intensityBefore,
                intensityAfter = intensityAfter,
                durationSeconds = durationSeconds,
                technique = technique,
                notes = notes
            )
            _uiState.update { it.copy(isUrgeSurferOpen = false) }
        }
    }

    fun toggleAppBlocker(blocker: AppBlockerConfigEntity) {
        viewModelScope.launch {
            repository.toggleBlocker(blocker)
        }
    }

    fun updateBlockerLimit(blocker: AppBlockerConfigEntity, newLimitMinutes: Int) {
        viewModelScope.launch {
            repository.updateBlocker(blocker.copy(dailyLimitMinutes = newLimitMinutes))
        }
    }

    fun startFocusLockout(minutes: Int) {
        _uiState.update {
            it.copy(
                isFocusLockActive = true,
                focusLockRemainingMinutes = minutes
            )
        }
    }

    fun endFocusLockout() {
        _uiState.update {
            it.copy(
                isFocusLockActive = false,
                focusLockRemainingMinutes = 0
            )
        }
    }

    fun addCommunityTestimonial(
        title: String,
        story: String,
        practicalTip: String,
        category: HabitCategory
    ) {
        viewModelScope.launch {
            val today = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
            val testimonial = TestimonialEntity(
                authorName = "You (Member)",
                avatarInitial = "Y",
                streakBadge = "Rising Member",
                category = category,
                title = title,
                story = story,
                practicalTip = practicalTip,
                likesCount = 1,
                datePosted = today,
                isUserCreated = true
            )
            repository.addTestimonial(testimonial)
        }
    }

    fun toggleLikeTestimonial(testimonial: TestimonialEntity) {
        viewModelScope.launch {
            repository.toggleLikeTestimonial(testimonial)
        }
    }

    fun markScienceStoryRead(story: ScienceStoryEntity) {
        viewModelScope.launch {
            repository.completeScienceStory(story)
        }
    }

    fun sendTestReminder() {
        reminderManager.triggerTestNotification(
            title = "Habit Life Daily Alarm: Accountability Check",
            message = "Your evening reflection is ready. Stay committed to your streak!"
        )
        _uiState.update { it.copy(testNotificationSent = true) }
    }

    // --- Friends & Accountability Squad Methods ---
    fun addFriend(name: String, code: String) {
        viewModelScope.launch {
            repository.addFriend(name, code)
            _uiState.update { it.copy(isAddFriendDialogOpen = false) }
        }
    }

    fun cheerFriend(friend: FriendEntity) {
        viewModelScope.launch {
            repository.cheerFriend(friend)
        }
    }

    // --- Porn / Sexual Content Filter API & Day Tracker Methods ---
    fun logCleanPornDay() {
        viewModelScope.launch {
            repository.logCleanPornDay()
        }
    }

    fun resetPornTracker(notes: String) {
        viewModelScope.launch {
            repository.resetPornTracker(notes)
        }
    }

    fun evaluateSearchQuery(query: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isContentFilterChecking = true,
                    activePornIntervention = null,
                    contentFilterStatusNote = null
                )
            }
            val result = PornContentFilterApi.evaluateSearchQueryWithNsfwApi(query)
            if (result.isBlocked) {
                repository.recordBlockedPornSearch(query)
                _uiState.update {
                    it.copy(
                        isContentFilterChecking = false,
                        activePornIntervention = result,
                        lastCleanSearchUrl = null,
                        contentFilterStatusNote = result.source
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isContentFilterChecking = false,
                        activePornIntervention = null,
                        lastCleanSearchUrl = result.safeSearchRedirectUrl,
                        contentFilterStatusNote = result.source
                    )
                }
            }
        }
    }

    fun evaluateImageUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isContentFilterChecking = true,
                    activePornIntervention = null,
                    lastCleanSearchUrl = null,
                    contentFilterStatusNote = null
                )
            }
            val app = getApplication<Application>()
            val imageData = kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    val mimeType = app.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = app.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes()
                    }
                    if (bytes == null || bytes.isEmpty() || bytes.size > 8 * 1024 * 1024) {
                        null
                    } else {
                        Triple(bytes, uri.lastPathSegment ?: "selected_image.jpg", mimeType)
                    }
                }.getOrNull()
            }

            if (imageData == null) {
                _uiState.update {
                    it.copy(
                        isContentFilterChecking = false,
                        contentFilterStatusNote = "Could not read image (ensure file is under 8 MB)."
                    )
                }
                return@launch
            }

            val result = PornContentFilterApi.evaluateImageBytesWithNsfwApi(
                imageBytes = imageData.first,
                fileName = imageData.second,
                mimeType = imageData.third
            )
            if (result.isBlocked) {
                repository.recordBlockedPornSearch("NSFW Image")
                _uiState.update {
                    it.copy(
                        isContentFilterChecking = false,
                        activePornIntervention = result,
                        lastCleanSearchUrl = null,
                        contentFilterStatusNote = result.source
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isContentFilterChecking = false,
                        activePornIntervention = null,
                        lastCleanSearchUrl = null,
                        contentFilterStatusNote = result.source
                    )
                }
            }
        }
    }

    fun dismissPornIntervention() {
        _uiState.update { it.copy(activePornIntervention = null) }
    }

    // --- Website Blocklist & 20-Second Kick-Out Guard ---
    fun clearBlocklistError() {
        _uiState.update { it.copy(blocklistInputError = null) }
    }

    fun addBlockedWebsite(rawInput: String) {
        val normalized = WebsiteBlocklistManager.normalizeDomainInput(rawInput)
        if (normalized == null) {
            _uiState.update {
                it.copy(blocklistInputError = "Enter a valid website domain (e.g. instagram.com).")
            }
            return
        }
        val updated = WebsiteBlocklistManager.addBlockedWebsite(getApplication(), normalized)
        _uiState.update {
            it.copy(
                blockedWebsites = updated,
                blocklistInputError = null
            )
        }
    }

    fun removeBlockedWebsite(domain: String) {
        val updated = WebsiteBlocklistManager.removeBlockedWebsite(getApplication(), domain)
        _uiState.update {
            it.copy(
                blockedWebsites = updated,
                blocklistInputError = null
            )
        }
    }

    fun openWebsiteUrl(rawUrl: String) {
        val navigable = WebsiteBlocklistManager.normalizeNavigableUrl(rawUrl)
        if (navigable == null) {
            _uiState.update {
                it.copy(blocklistInputError = "Enter a valid website URL (e.g. example.com).")
            }
            return
        }
        val matchedRule = WebsiteBlocklistManager.findMatchingBlockedDomain(
            urlOrDomain = navigable,
            blockedDomains = _uiState.value.blockedWebsites
        )
        if (matchedRule != null) {
            viewModelScope.launch {
                repository.recordBlockedPornSearch(matchedRule)
            }
            _uiState.update {
                it.copy(
                    blocklistInputError = null,
                    activeGuardedWebUrl = null,
                    blockedWebsiteAttemptUrl = navigable,
                    blockedWebsiteMatchedRule = matchedRule
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    blocklistInputError = null,
                    blockedWebsiteAttemptUrl = null,
                    blockedWebsiteMatchedRule = null,
                    activeGuardedWebUrl = navigable
                )
            }
        }
    }

    fun interceptInBrowserUrl(targetUrl: String): Boolean {
        val matchedRule = WebsiteBlocklistManager.findMatchingBlockedDomain(
            urlOrDomain = targetUrl,
            blockedDomains = _uiState.value.blockedWebsites
        )
        if (matchedRule != null) {
            viewModelScope.launch {
                repository.recordBlockedPornSearch(matchedRule)
            }
            _uiState.update {
                it.copy(
                    activeGuardedWebUrl = null,
                    blockedWebsiteAttemptUrl = targetUrl,
                    blockedWebsiteMatchedRule = matchedRule
                )
            }
            return true
        }
        return false
    }

    fun closeGuardedBrowser() {
        _uiState.update { it.copy(activeGuardedWebUrl = null) }
    }

    fun kickOutFromBlockedWebsite() {
        _uiState.update {
            it.copy(
                blockedWebsiteAttemptUrl = null,
                blockedWebsiteMatchedRule = null,
                activeGuardedWebUrl = null
            )
        }
    }

    fun resetForNewUser(displayName: String, email: String, clearHabits: Boolean = false) {
        viewModelScope.launch {
            repository.clearDemoHabitsAndResetForNewUser(displayName, email, clearHabits)
            val user = com.example.auth.FirebaseAuthService.currentUser
            val uid = user?.uid
            val creationMs = user?.metadata?.creationTimestamp
            val key = uid?.takeIf { it.isNotBlank() } ?: email.takeIf { it.isNotBlank() }
            com.example.subscription.TrialManager.start7DayTrial(
                context = getApplication(),
                accountId = key,
                accountCreationTimestampMs = creationMs
            )
        }
    }

    fun subscribeNewsletter(name: String, email: String) {
        viewModelScope.launch {
            repository.clearDemoHabitsAndResetForNewUser(name, email, clearHabits = false)
            val user = com.example.auth.FirebaseAuthService.currentUser
            val uid = user?.uid
            val creationMs = user?.metadata?.creationTimestamp
            val key = uid?.takeIf { it.isNotBlank() } ?: email.takeIf { it.isNotBlank() }
            com.example.subscription.TrialManager.ensureTrialStarted(
                context = getApplication(),
                accountId = key,
                accountCreationTimestampMs = creationMs
            )
        }
    }

    // --- Categories, Occupation (Work Tasks), Home Tasks, Fitness & Life Routine Setup ---
    fun saveSetupCategories(categories: Set<String>) {
        _uiState.update { it.copy(selectedSetupCategories = categories) }
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = getApplication<Application>().getSharedPreferences("habit_life_setup_prefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().putStringSet("setup_categories", categories).apply()
        }
    }

    fun saveOccupationAndAddSignalTask(occupation: String) {
        val cleanOccupation = occupation.trim()
        _uiState.update { it.copy(selectedOccupation = cleanOccupation) }
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = getApplication<Application>().getSharedPreferences("habit_life_setup_prefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().putString("user_occupation", cleanOccupation).apply()

            if (cleanOccupation.isNotBlank()) {
                val taskTitle = "Work Task: $cleanOccupation Focus"
                val existingTitles = _uiState.value.allHabits.map { it.title.lowercase() }.toSet()
                if (taskTitle.lowercase() !in existingTitles) {
                    val workHabit = HabitEntity(
                        title = taskTitle,
                        description = "Work task for $cleanOccupation",
                        type = HabitType.GOOD,
                        category = HabitCategory.PRODUCTIVITY,
                        reminderTime = "09:00",
                        xpReward = 65
                    )
                    val newId = repository.insertHabit(workHabit)
                    reminderManager.scheduleHabitAlarm(newId, taskTitle, "09:00")
                }
            }
        }
    }

    fun addWorkTask(title: String, reminderTime: String = "09:00") {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val occupation = _uiState.value.selectedOccupation
            val desc = if (occupation.isNotBlank()) {
                "Work task ($occupation)"
            } else {
                "Work task"
            }
            val workHabit = HabitEntity(
                title = cleanTitle,
                description = desc,
                type = HabitType.GOOD,
                category = HabitCategory.PRODUCTIVITY,
                reminderTime = reminderTime,
                xpReward = 60
            )
            val newId = repository.insertHabit(workHabit)
            reminderManager.scheduleHabitAlarm(newId, cleanTitle, reminderTime)
        }
    }

    fun addSignalWorkTask(title: String, reminderTime: String = "09:00") {
        addWorkTask(title, reminderTime)
    }

    fun addHomeTask(title: String, reminderTime: String = "08:30") {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val homeHabit = HabitEntity(
                title = cleanTitle,
                description = "Home Task",
                type = HabitType.GOOD,
                category = HabitCategory.HEALTH,
                reminderTime = reminderTime,
                xpReward = 50
            )
            val newId = repository.insertHabit(homeHabit)
            reminderManager.scheduleHabitAlarm(newId, cleanTitle, reminderTime)
        }
    }

    // --- Remember / Remind Items List (Home Page) ---
    fun setRememberTwoMinuteNotifyEnabled(enabled: Boolean) {
        if (enabled) {
            reminderManager.enableTwoMinuteRememberItemsReminder()
            if (_uiState.value.rememberItems.any { !it.isDone }) {
                reminderManager.pushBeforeLeavingRememberNotifications()
            }
        } else {
            reminderManager.cancelTwoMinuteRememberItemsReminder(clearToggleFlag = true)
        }
        _uiState.update { it.copy(isRememberTwoMinuteNotifyEnabled = enabled) }
    }

    private fun syncTwoMinuteRememberTrigger(items: List<RememberItem>) {
        if (!_uiState.value.isRememberTwoMinuteNotifyEnabled) return
        if (items.any { !it.isDone }) {
            reminderManager.scheduleNextTwoMinuteRememberTrigger()
        } else {
            reminderManager.cancelTwoMinuteRememberItemsReminder(clearToggleFlag = false)
        }
    }

    fun addRememberItem(
        text: String,
        reminderEnabled: Boolean = false,
        reminderTime: String? = null
    ) {
        val updated = RememberItemsManager.addItem(
            context = getApplication(),
            text = text,
            reminderEnabled = reminderEnabled,
            reminderTime = reminderTime
        )
        updated.firstOrNull()?.let { created ->
            if (created.reminderEnabled && !created.reminderTime.isNullOrBlank()) {
                reminderManager.scheduleRememberItemNotification(created)
            }
        }
        _uiState.update { it.copy(rememberItems = updated) }
        syncTwoMinuteRememberTrigger(updated)
    }

    fun setRememberItemReminder(
        id: String,
        enabled: Boolean,
        reminderTime: String?
    ) {
        val updated = RememberItemsManager.setItemReminder(
            context = getApplication(),
            id = id,
            enabled = enabled,
            reminderTime = reminderTime
        )
        val target = updated.firstOrNull { it.id == id }
        if (target != null && target.reminderEnabled && !target.isDone && !target.reminderTime.isNullOrBlank()) {
            reminderManager.scheduleRememberItemNotification(target)
        } else {
            reminderManager.cancelRememberItemNotification(id)
        }
        _uiState.update { it.copy(rememberItems = updated) }
    }

    fun toggleRememberItem(id: String) {
        val updated = RememberItemsManager.toggleItem(getApplication(), id)
        val target = updated.firstOrNull { it.id == id }
        if (target != null && target.reminderEnabled && !target.isDone && !target.reminderTime.isNullOrBlank()) {
            reminderManager.scheduleRememberItemNotification(target)
        } else {
            reminderManager.cancelRememberItemNotification(id)
        }
        _uiState.update { it.copy(rememberItems = updated) }
        syncTwoMinuteRememberTrigger(updated)
    }

    fun deleteRememberItem(id: String) {
        reminderManager.cancelRememberItemNotification(id)
        val updated = RememberItemsManager.deleteItem(getApplication(), id)
        _uiState.update { it.copy(rememberItems = updated) }
        syncTwoMinuteRememberTrigger(updated)
    }

    // --- Productivity Timer Activity Logs ---
    fun logTimeActivity(category: TimeLogCategory, durationSeconds: Int, note: String = "") {
        val updated = TimeActivityLogManager.addLog(
            context = getApplication(),
            category = category,
            durationSeconds = durationSeconds,
            note = note
        )
        _uiState.update { it.copy(timeActivityLogs = updated) }
    }

    fun deleteTimeActivityLog(id: String) {
        val updated = TimeActivityLogManager.deleteLog(getApplication(), id)
        _uiState.update { it.copy(timeActivityLogs = updated) }
    }

    fun saveRoutineItems(
        titles: List<String>,
        category: HabitCategory,
        descriptionTag: String,
        defaultReminderTime: String
    ) {
        val cleaned = titles.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existingTitles = _uiState.value.allHabits.map { it.title.lowercase() }.toMutableSet()
            cleaned.forEach { itemTitle ->
                if (itemTitle.lowercase() !in existingTitles) {
                    existingTitles.add(itemTitle.lowercase())
                    val habit = HabitEntity(
                        title = itemTitle,
                        description = descriptionTag,
                        type = HabitType.GOOD,
                        category = category,
                        reminderTime = defaultReminderTime,
                        reminderEnabled = true,
                        xpReward = 45
                    )
                    val newId = repository.insertHabit(habit)
                    reminderManager.scheduleHabitAlarm(newId, itemTitle, defaultReminderTime)
                }
            }
        }
    }

    // --- Mike Gemini AI Assistant (Firebase AI Logic) + Optional Voice Input/Output ---
    fun connectElevenLabs() {
        if (_uiState.value.isConnectingElevenLabs || !ElevenLabsAgentService.isElevenLabsConfigured()) return
        _uiState.update { it.copy(isConnectingElevenLabs = true) }
        viewModelScope.launch {
            val info = ElevenLabsAgentService.connectAndDiscoverAgents(
                preferredAgentId = _uiState.value.selectedElevenLabsAgentId
            )
            _uiState.update { state ->
                state.copy(
                    isConnectingElevenLabs = false,
                    isElevenLabsConnected = info.isApiKeyConfigured,
                    elevenLabsAgents = info.agents,
                    selectedElevenLabsAgentId = info.activeAgent?.agentId ?: state.selectedElevenLabsAgentId
                )
            }
        }
    }

    fun selectElevenLabsAgent(agent: ElevenLabsAgentSummary) {
        ElevenLabsAgentService.setActiveAgent(agent)
        _uiState.update {
            it.copy(
                selectedElevenLabsAgentId = agent.agentId,
                mikeStatusNote = "Voice profile switched to ${agent.name ?: agent.agentId}"
            )
        }
    }

    fun setMikeVoiceResponsesEnabled(enabled: Boolean) {
        MikePlannerManager.setVoiceResponsesEnabled(getApplication(), enabled)
        if (!enabled) {
            ElevenLabsAgentService.stopAudioPlayback()
        }
        _uiState.update {
            it.copy(
                isMikeVoiceResponsesEnabled = enabled,
                isMikeSpeaking = if (enabled) it.isMikeSpeaking else false,
                mikeStatusNote = if (enabled) {
                    "Mike voice enabled (ElevenLabs ${ElevenLabsAgentService.MIKE_VOICE_ID})"
                } else {
                    "Mike voice muted (text replies only)"
                }
            )
        }
    }

    fun updateMikeDraftInput(text: String) {
        _uiState.update { it.copy(mikeDraftInput = text) }
    }

    fun startLiveSpeechWithMike(autoSendWhenFinished: Boolean = true) {
        // Interrupt Mike immediately if he is speaking so the user can give a new instruction
        stopElevenLabsSpeech()

        val app = getApplication<Application>()
        if (!LiveSpeechRecognizerController.isAvailable(app)) {
            startRecordingForTranscription()
            return
        }

        _uiState.update {
            it.copy(
                isMikeListeningLive = true,
                mikeError = null,
                mikeStatusNote = "Listening live... Speak clearly to Mike"
            )
        }

        LiveSpeechRecognizerController.startListening(
            context = app,
            onPartialTranscript = { partial ->
                _uiState.update {
                    it.copy(
                        mikeDraftInput = partial,
                        transcribedAudioText = partial,
                        transcribedFileName = "Live Speech"
                    )
                }
            },
            onFinalTranscript = { finalText ->
                _uiState.update {
                    it.copy(
                        isMikeListeningLive = false,
                        mikeDraftInput = finalText,
                        transcribedAudioText = finalText,
                        transcribedFileName = "Live Speech",
                        mikeStatusNote = "Transcribed live speech — edit or confirm below"
                    )
                }
                if (autoSendWhenFinished && finalText.isNotBlank()) {
                    sendMikeMessage(finalText)
                }
            },
            onError = { message, shouldFallback ->
                _uiState.update {
                    it.copy(
                        isMikeListeningLive = false,
                        mikeStatusNote = message
                    )
                }
                if (shouldFallback) {
                    startRecordingForTranscription()
                }
            }
        )
    }

    fun stopLiveSpeechWithMike() {
        LiveSpeechRecognizerController.stopListening()
        _uiState.update { it.copy(isMikeListeningLive = false) }
    }

    fun startRecordingForTranscription() {
        // Interrupt Mike immediately if speaking
        stopElevenLabsSpeech()
        LiveSpeechRecognizerController.cancelListening()
        val result = ElevenLabsAgentService.startMicrophoneRecording(getApplication())
        result.onSuccess {
            _uiState.update {
                it.copy(
                    isMikeListeningLive = false,
                    isRecordingAudio = true,
                    mikeError = null,
                    mikeStatusNote = "Recording voice note... Tap stop when finished"
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRecordingAudio = false,
                    mikeStatusNote = err.localizedMessage ?: "Unable to start microphone recording"
                )
            }
        }
    }

    fun stopRecordingAndTranscribe(sendToAssistant: Boolean = false) {
        val stopResult = ElevenLabsAgentService.stopMicrophoneRecording()
        stopResult.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRecordingAudio = false,
                    mikeStatusNote = err.localizedMessage ?: "Recording failed"
                )
            }
            return
        }

        val audioFile = stopResult.getOrNull() ?: return
        _uiState.update {
            it.copy(
                isRecordingAudio = false,
                isTranscribingAudio = true,
                mikeStatusNote = "Transcribing voice note with ElevenLabs Scribe..."
            )
        }

        viewModelScope.launch {
            try {
                val transcription = ElevenLabsAgentService.transcribeAudioFile(
                    audioFile = audioFile,
                    displayName = "voice_note.m4a",
                    mimeType = "audio/mp4"
                )
                transcription.onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isTranscribingAudio = false,
                            mikeDraftInput = res.text,
                            transcribedAudioText = res.text,
                            transcribedLanguage = res.languageCode,
                            transcribedFileName = "Voice Note",
                            mikeStatusNote = buildString {
                                append("Voice note transcribed — edit or send to Mike")
                                if (!res.languageCode.isNullOrBlank()) {
                                    append(" (${res.languageCode.uppercase()})")
                                }
                            }
                        )
                    }
                    if (sendToAssistant && res.text.isNotBlank()) {
                        sendMikeMessage(res.text)
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isTranscribingAudio = false,
                            mikeStatusNote = err.localizedMessage ?: "Audio transcription failed"
                        )
                    }
                }
            } finally {
                runCatching { audioFile.delete() }
            }
        }
    }

    fun transcribeSelectedAudioUri(uri: Uri, sendToAssistant: Boolean = false) {
        _uiState.update {
            it.copy(
                isTranscribingAudio = true,
                mikeStatusNote = "Transcribing audio file with ElevenLabs Scribe..."
            )
        }
        viewModelScope.launch {
            val transcription = ElevenLabsAgentService.transcribeAudioUri(
                context = getApplication(),
                uri = uri
            )
            transcription.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        isTranscribingAudio = false,
                        mikeDraftInput = res.text,
                        transcribedAudioText = res.text,
                        transcribedLanguage = res.languageCode,
                        transcribedFileName = res.fileName,
                        mikeStatusNote = buildString {
                            append("Transcribed ${res.fileName} — edit or ask Mike")
                            if (!res.languageCode.isNullOrBlank()) {
                                append(" • ${res.languageCode.uppercase()}")
                            }
                        }
                    )
                }
                if (sendToAssistant && res.text.isNotBlank()) {
                    sendMikeMessage(res.text)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTranscribingAudio = false,
                        mikeStatusNote = err.localizedMessage ?: "Audio transcription failed"
                    )
                }
            }
        }
    }

    fun clearTranscribedAudio() {
        _uiState.update {
            it.copy(
                transcribedAudioText = null,
                transcribedLanguage = null,
                transcribedFileName = null
            )
        }
    }

    fun cancelAudioRecording() {
        LiveSpeechRecognizerController.cancelListening()
        ElevenLabsAgentService.cancelMicrophoneRecording()
        _uiState.update {
            it.copy(
                isMikeListeningLive = false,
                isRecordingAudio = false
            )
        }
    }

    fun clearMikeError() {
        _uiState.update { it.copy(mikeError = null) }
    }

    fun sendMikeMessage(prompt: String, autoSpeakReply: Boolean? = null) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || _uiState.value.isMikeResponding) return

        // Interrupt any ongoing audio immediately so new instructions take priority
        stopElevenLabsSpeech()

        val stateSnapshot = _uiState.value
        val activePending = stateSnapshot.pendingConfirmationPlan
        if (activePending != null) {
            if (GeminiMikeAssistant.isVoiceConfirmCommand(cleanPrompt)) {
                _uiState.update { it.copy(mikeDraftInput = "") }
                confirmAndApplyPendingPlan()
                return
            }
            if (GeminiMikeAssistant.isVoiceCancelCommand(cleanPrompt)) {
                _uiState.update { it.copy(mikeDraftInput = "") }
                dismissPendingPlan()
                return
            }
        }

        val previousHistory = stateSnapshot.mikeMessages.map {
            MikeChatTurn(isUser = it.isUser, text = it.text)
        }

        val userMsg = MikeMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanPrompt
        )
        val streamingMsgId = UUID.randomUUID().toString()

        val todayDate = LocalDate.now()
        val todayIso = todayDate.toString()
        val tomorrowIso = todayDate.plusDays(1).toString()
        val doneToday = stateSnapshot.allHabits.count { it.lastCompletedDate == todayIso }
        val total = stateSnapshot.allHabits.size
        val occupationPart = stateSnapshot.selectedOccupation.takeIf { it.isNotBlank() }?.let { ", occupation=$it" }.orEmpty()
        val scheduleSummary = stateSnapshot.mikeSchedules.take(8).joinToString("; ") {
            "${it.dateIso} ${it.startTime} ${it.title} (${it.durationMinutes}m)"
        }
        val mealSummary = stateSnapshot.mikeMealPlan.joinToString("; ") {
            "${it.mealSlot} ${it.suggestedTime}: ${it.title}"
        }
        val habitSummary = buildString {
            append("$doneToday/$total habits completed today$occupationPart")
            if (scheduleSummary.isNotBlank()) append(" | Schedule: $scheduleSummary")
            if (mealSummary.isNotBlank()) append(" | ADHD Meals: $mealSummary")
        }

        _uiState.update {
            it.copy(
                mikeMessages = it.mikeMessages + userMsg,
                mikeDraftInput = "",
                isMikeResponding = true,
                mikeError = null,
                mikeStatusNote = "Mike is thinking..."
            )
        }

        val shouldSpeak = autoSpeakReply ?: stateSnapshot.isMikeVoiceResponsesEnabled

        viewModelScope.launch {
            try {
                val (replyResult, detectedPlan) = coroutineScope {
                    val planDeferred = async {
                        runCatching {
                            GeminiMikeAssistant.detectActionPlan(
                                userMessage = cleanPrompt,
                                todayIso = todayIso,
                                tomorrowIso = tomorrowIso,
                                existingScheduleSummary = scheduleSummary,
                                existingMealPlanSummary = mealSummary
                            )
                        }.getOrNull()
                    }
                    val chatReply = GeminiMikeAssistant.streamChatReply(
                        history = previousHistory,
                        prompt = cleanPrompt,
                        habitContextSummary = habitSummary,
                        onPartialText = { partialText ->
                            _uiState.update { current ->
                                val existingIndex = current.mikeMessages.indexOfFirst { it.id == streamingMsgId }
                                val streamMsg = MikeMessage(
                                    id = streamingMsgId,
                                    isUser = false,
                                    text = partialText,
                                    sourceLabel = "Mike • Gemini AI"
                                )
                                val updatedMessages = if (existingIndex >= 0) {
                                    current.mikeMessages.toMutableList().apply { set(existingIndex, streamMsg) }
                                } else {
                                    current.mikeMessages + streamMsg
                                }
                                current.copy(mikeMessages = updatedMessages)
                            }
                        }
                    )
                    chatReply to planDeferred.await()
                }

                val finalMsg = MikeMessage(
                    id = streamingMsgId,
                    isUser = false,
                    text = replyResult.replyText,
                    sourceLabel = "Mike • ${replyResult.modelName}"
                )
                _uiState.update { current ->
                    val existingIndex = current.mikeMessages.indexOfFirst { it.id == streamingMsgId }
                    val updatedMessages = if (existingIndex >= 0) {
                        current.mikeMessages.toMutableList().apply { set(existingIndex, finalMsg) }
                    } else {
                        current.mikeMessages + finalMsg
                    }
                    current.copy(
                        mikeMessages = updatedMessages,
                        isMikeResponding = false,
                        mikeError = null,
                        pendingConfirmationPlan = detectedPlan ?: current.pendingConfirmationPlan,
                        mikeStatusNote = if (detectedPlan != null) {
                            "Plan detected — confirm below before saving"
                        } else {
                            "Powered by Gemini (${replyResult.modelName})"
                        }
                    )
                }

                if (shouldSpeak && ElevenLabsAgentService.isElevenLabsConfigured()) {
                    speakWithElevenLabs(replyResult.replyText)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("AscendViewModel", "Mike Gemini stream timed out", e)
                _uiState.update {
                    it.copy(
                        isMikeResponding = false,
                        mikeError = "Mike timed out waiting for Gemini. Please try again.",
                        mikeStatusNote = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AscendViewModel", "Mike Gemini request failed", e)
                _uiState.update {
                    it.copy(
                        isMikeResponding = false,
                        mikeError = e.localizedMessage ?: "Mike could not reach Gemini AI right now.",
                        mikeStatusNote = null
                    )
                }
            }
        }
    }

    fun toggleProposedActionSelection(actionId: String) {
        _uiState.update { state ->
            val plan = state.pendingConfirmationPlan ?: return@update state
            val updated = plan.actions.map { action ->
                if (action.id == actionId) action.copy(isSelected = !action.isSelected) else action
            }
            state.copy(pendingConfirmationPlan = plan.copy(actions = updated))
        }
    }

    fun updateProposedAction(
        actionId: String,
        title: String,
        dateIso: String,
        startTime: String,
        durationMinutes: Int
    ) {
        _uiState.update { state ->
            val plan = state.pendingConfirmationPlan ?: return@update state
            val updated = plan.actions.map { action ->
                if (action.id == actionId) {
                    action.copy(
                        title = title,
                        dateIso = dateIso,
                        startTime = startTime,
                        durationMinutes = durationMinutes.coerceIn(5, 720)
                    )
                } else {
                    action
                }
            }
            state.copy(pendingConfirmationPlan = plan.copy(actions = updated))
        }
    }

    fun dismissPendingPlan() {
        val hadPlan = _uiState.value.pendingConfirmationPlan != null
        _uiState.update {
            it.copy(
                pendingConfirmationPlan = null,
                mikeStatusNote = if (hadPlan) "Proposed changes cancelled." else it.mikeStatusNote
            )
        }
    }

    fun confirmAndApplyPendingPlan() {
        val plan = _uiState.value.pendingConfirmationPlan ?: return
        val selectedActions = plan.actions.filter { it.isSelected }
        if (selectedActions.isEmpty()) {
            dismissPendingPlan()
            return
        }

        val app = getApplication<Application>()
        viewModelScope.launch {
            val appliedDescriptions = mutableListOf<String>()
            val newScheduleBlocks = mutableListOf<MikeScheduleBlock>()

            selectedActions.forEach { action ->
                when (action.type) {
                    MikeActionType.CREATE_SCHEDULE -> {
                        val block = MikeScheduleBlock(
                            title = action.title,
                            dateIso = action.dateIso.ifBlank { LocalDate.now().toString() },
                            startTime = action.startTime.ifBlank { "09:00" },
                            durationMinutes = action.durationMinutes.coerceAtLeast(5),
                            category = action.category.ifBlank { "Focus" }
                        )
                        newScheduleBlocks.add(block)
                        appliedDescriptions.add("Scheduled ${block.title} on ${block.dateIso} at ${block.startTime} (${block.durationMinutes}m)")
                    }
                    MikeActionType.UPDATE_SCHEDULE -> {
                        val target = action.targetTitle.ifBlank { action.title }
                        MikePlannerManager.updateScheduleBlock(
                            context = app,
                            targetIdOrTitle = target,
                            newTitle = action.title.takeIf { it.isNotBlank() && it != action.targetTitle },
                            newDateIso = action.dateIso.takeIf { it.isNotBlank() },
                            newStartTime = action.startTime.takeIf { it.isNotBlank() },
                            newDurationMinutes = action.durationMinutes.takeIf { it > 0 }
                        )
                        appliedDescriptions.add("Updated schedule: $target")
                    }
                    MikeActionType.DELETE_SCHEDULE -> {
                        val target = action.targetTitle.ifBlank { action.title }
                        MikePlannerManager.deleteScheduleBlock(
                            context = app,
                            idOrTitle = target,
                            dateIso = action.dateIso.takeIf { it.isNotBlank() }
                        )
                        appliedDescriptions.add("Removed schedule: $target")
                    }
                    MikeActionType.ADD_REMINDER -> {
                        val timeParts = action.startTime.split(":")
                        val hour = timeParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                        val min = timeParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        val timeStr = String.format(Locale.US, "%02d:%02d", hour, min)
                        val workHabit = HabitEntity(
                            title = action.title,
                            description = "Mike AI Reminder",
                            type = HabitType.GOOD,
                            category = HabitCategory.PRODUCTIVITY,
                            reminderTime = timeStr,
                            reminderEnabled = true,
                            xpReward = 45
                        )
                        val newId = repository.insertHabit(workHabit)
                        reminderManager.scheduleHabitAlarm(newId, action.title, timeStr)
                        if (action.repeatingFiveMinutes) {
                            reminderManager.enableFiveMinuteTaskReminder(newId, action.title)
                        }
                        appliedDescriptions.add("Added reminder \"${action.title}\" at $timeStr")
                    }
                    MikeActionType.UPDATE_MEAL_PLAN -> {
                        val slot = action.mealSlot.ifBlank { "Meal" }
                        MikePlannerManager.upsertMealSlot(
                            context = app,
                            mealSlot = slot,
                            title = action.title,
                            nutritionNote = action.nutritionNote.ifBlank { "Steady ADHD nutrition support." },
                            suggestedTime = action.startTime.takeIf { it.isNotBlank() }
                        )
                        appliedDescriptions.add("Updated $slot to ${action.title}")
                    }
                    MikeActionType.ADD_WORK_TASK -> {
                        addWorkTask(action.title, action.startTime.ifBlank { "09:00" })
                        appliedDescriptions.add("Added Work Task: ${action.title}")
                    }
                    MikeActionType.ADD_HOME_TASK -> {
                        addHomeTask(action.title, action.startTime.ifBlank { "08:30" })
                        appliedDescriptions.add("Added Home Task: ${action.title}")
                    }
                    MikeActionType.ADD_REMEMBER_ITEM -> {
                        addRememberItem(action.title)
                        appliedDescriptions.add("Added to Remember Items: ${action.title}")
                    }
                    MikeActionType.BLOCK_WEBSITE -> {
                        addBlockedWebsite(action.title)
                        appliedDescriptions.add("Blocked website: ${action.title}")
                    }
                }
            }

            if (newScheduleBlocks.isNotEmpty()) {
                MikePlannerManager.addScheduleBlocks(app, newScheduleBlocks)
            }

            val updatedSchedules = MikePlannerManager.getScheduleBlocks(app)
            val updatedMeals = MikePlannerManager.getMealPlan(app)
            val updatedFiveMin = ReminderManager.getFiveMinuteReminderIds(app)
            val summaryText = "Confirmed and saved: ${appliedDescriptions.joinToString("; ")}."

            val confirmMsg = MikeMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = summaryText,
                sourceLabel = "Mike • Saved"
            )

            _uiState.update {
                it.copy(
                    mikeSchedules = updatedSchedules,
                    mikeMealPlan = updatedMeals,
                    fiveMinuteReminderHabitIds = updatedFiveMin,
                    pendingConfirmationPlan = null,
                    mikeMessages = it.mikeMessages + confirmMsg,
                    mikeStatusNote = "All confirmed changes saved"
                )
            }

            if (_uiState.value.isMikeVoiceResponsesEnabled && ElevenLabsAgentService.isElevenLabsConfigured()) {
                speakWithElevenLabs(summaryText)
            }
        }
    }

    fun toggleScheduleBlockCompleted(blockId: String) {
        val updated = MikePlannerManager.toggleScheduleCompleted(getApplication(), blockId)
        _uiState.update { it.copy(mikeSchedules = updated) }
    }

    fun deleteScheduleBlockById(blockId: String) {
        val updated = MikePlannerManager.deleteScheduleBlock(getApplication(), blockId)
        _uiState.update { it.copy(mikeSchedules = updated) }
    }

    fun readScheduleAloud() {
        val text = MikePlannerManager.buildSpokenScheduleSummary(_uiState.value.mikeSchedules)
        speakMikeCustomText(text, sourceLabel = "Mike • Schedule Briefing")
    }

    fun readMealPlanAloud() {
        val text = MikePlannerManager.buildSpokenMealPlanSummary(_uiState.value.mikeMealPlan)
        speakMikeCustomText(text, sourceLabel = "Mike • ADHD Nutrition Briefing")
    }

    fun readRemindersAloud() {
        val tasksWithReminders = _uiState.value.goodHabits.filter { it.reminderEnabled }
        val text = if (tasksWithReminders.isEmpty()) {
            "You have no active task reminders scheduled right now."
        } else {
            val listText = tasksWithReminders.take(6).joinToString(", ") {
                "${it.title} at ${it.reminderTime ?: "09:00"}"
            }
            "Here are your active reminders: $listText. Stay steady on your next small step."
        }
        speakMikeCustomText(text, sourceLabel = "Mike • Reminders Briefing")
    }

    fun readMotivationAloud() {
        val msg = AiAssistantTracker.getRandomUpliftingMessage()
        val text = "${msg.title.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\s]"), "")}. ${msg.message}"
        speakMikeCustomText(text, sourceLabel = "Mike • Motivation")
    }

    private fun speakMikeCustomText(text: String, sourceLabel: String) {
        stopElevenLabsSpeech()
        val msg = MikeMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = text,
            sourceLabel = sourceLabel
        )
        _uiState.update {
            it.copy(
                mikeMessages = it.mikeMessages + msg,
                mikeError = null
            )
        }
        if (_uiState.value.isMikeVoiceResponsesEnabled && ElevenLabsAgentService.isElevenLabsConfigured()) {
            speakWithElevenLabs(text)
        }
    }

    fun speakWithElevenLabs(text: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return

        _uiState.update {
            it.copy(
                isMikeSpeaking = true,
                mikeStatusNote = "Speaking via ElevenLabs (${ElevenLabsAgentService.MIKE_VOICE_ID})..."
            )
        }
        viewModelScope.launch {
            val result = ElevenLabsAgentService.speakTextWithElevenLabs(
                context = getApplication(),
                text = cleanText,
                voiceId = ElevenLabsAgentService.MIKE_VOICE_ID,
                onPlaybackFinished = {
                    _uiState.update { it.copy(isMikeSpeaking = false) }
                }
            )
            result.onSuccess { status ->
                _uiState.update { it.copy(mikeStatusNote = status) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isMikeSpeaking = false,
                        mikeStatusNote = err.localizedMessage ?: "Unable to play Mike's voice"
                    )
                }
            }
        }
    }

    fun stopElevenLabsSpeech() {
        ElevenLabsAgentService.stopAudioPlayback()
        _uiState.update { it.copy(isMikeSpeaking = false) }
    }

    fun checkForAppUpdatesAsync() {
        if (_uiState.value.appUpdateStatus is AppUpdateStatus.Checking) return
        viewModelScope.launch(Dispatchers.IO) {
            checkForAppUpdatesInternal()
        }
    }

    fun completeAppUpdateAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            AppUpdateService.completeDownloadedUpdateAsync(getApplication())
        }
    }

    private suspend fun checkForAppUpdatesInternal() {
        _uiState.update { it.copy(appUpdateStatus = AppUpdateStatus.Checking) }
        val status = AppUpdateService.checkForUpdatesAsync(getApplication())
        _uiState.update { it.copy(appUpdateStatus = status) }
    }

    private suspend fun observeAppUpdateProgress() {
        AppUpdateService.observeInstallStatusFlow(getApplication())
            .collectLatest { progress ->
                when (progress.installStatus) {
                    InstallStatus.DOWNLOADING -> {
                        _uiState.update {
                            it.copy(
                                appUpdateStatus = AppUpdateStatus.Downloading(
                                    bytesDownloaded = progress.bytesDownloaded,
                                    totalBytesToDownload = progress.totalBytesToDownload,
                                    progressFraction = progress.progressFraction
                                )
                            )
                        }
                    }
                    InstallStatus.DOWNLOADED -> {
                        _uiState.update {
                            it.copy(
                                appUpdateStatus = AppUpdateStatus.ReadyToInstall(
                                    currentVersionName = com.example.BuildConfig.VERSION_NAME
                                )
                            )
                        }
                    }
                    InstallStatus.INSTALLED -> {
                        checkForAppUpdatesInternal()
                    }
                }
            }
    }

    override fun onCleared() {
        super.onCleared()
        LiveSpeechRecognizerController.cancelListening()
        ElevenLabsAgentService.stopAudioPlayback()
        ElevenLabsAgentService.cancelMicrophoneRecording()
    }
}
