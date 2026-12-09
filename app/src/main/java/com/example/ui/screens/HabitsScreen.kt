package com.example.ui.screens

import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ai.AiAssistantTracker
import com.example.calendar.GoogleCalendarSyncService
import com.example.data.local.TaskListClassifier
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitType
import com.example.ui.components.HabitCard
import com.example.ui.components.MascotBanner
import com.example.ui.components.UnderloadHabitCard
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacContainer
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextSoftViolet
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import com.example.ui.viewmodel.AscendUiState
import com.example.ui.viewmodel.AscendViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BlogArticleItem(
    val id: String,
    val title: String,
    val category: String,
    val emojiArt: String,
    val readMinutes: String
)

@Composable
fun HabitsScreen(
    viewModel: AscendViewModel,
    uiState: AscendUiState,
    paddingValues: PaddingValues,
    loggedInUserName: String = "",
    loggedInUserEmail: String = "",
    onOpenAuthModal: () -> Unit = {},
    onOpenCategoriesSetup: () -> Unit = {},
    onOpenSubscription: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showSlipDialogForHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }
    var slipNotes by remember { mutableStateOf("") }
    var showQuickLogMoodDialog by remember { mutableStateOf(false) }
    var showQuickLogFoodDialog by remember { mutableStateOf(false) }
    var showAddWorkTaskDialog by remember { mutableStateOf(false) }
    var workTaskInput by remember { mutableStateOf("") }
    var showAddHomeTaskDialog by remember { mutableStateOf(false) }
    var homeTaskInput by remember { mutableStateOf("") }
    var showRememberItemsDialog by remember { mutableStateOf(false) }
    var rememberItemInput by remember { mutableStateOf("") }

    val calState = uiState.calendarSyncState

    val calendarAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        GoogleCalendarSyncService.extractTokenFromIntent(context, activityResult.data)
            .onSuccess { token ->
                context.getSharedPreferences("habit_life_calendar_prefs", Context.MODE_PRIVATE)
                    .edit().putBoolean("gcal_sync_enabled", true).apply()
                viewModel.syncWithGoogleCalendarToken(token)
            }
            .onFailure { err ->
                viewModel.setCalendarSyncError(
                    err.localizedMessage ?: "Google Calendar authorization was cancelled."
                )
            }
    }

    val requestGoogleCalendarSync: (Boolean) -> Unit = { silentOnly ->
        if (activity != null) {
            if (!silentOnly) {
                viewModel.setCalendarSyncLoading()
            }
            GoogleCalendarSyncService.authorizeCalendarAccess(
                activity = activity,
                onNeedsResolution = { pendingIntent ->
                    if (!silentOnly) {
                        calendarAuthLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                },
                onTokenReady = { token ->
                    context.getSharedPreferences("habit_life_calendar_prefs", Context.MODE_PRIVATE)
                        .edit().putBoolean("gcal_sync_enabled", true).apply()
                    viewModel.syncWithGoogleCalendarToken(token)
                },
                onError = { err ->
                    if (!silentOnly) {
                        viewModel.setCalendarSyncError(err)
                    }
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(2200L)
        val previouslyLinked = withContext(Dispatchers.IO) {
            context.applicationContext.getSharedPreferences("habit_life_calendar_prefs", Context.MODE_PRIVATE)
                .getBoolean("gcal_sync_enabled", false)
        }
        if (previouslyLinked && !calState.isSyncedWithGoogle) {
            requestGoogleCalendarSync(true)
        }
    }

    val blogArticles = remember {
        listOf(
            BlogArticleItem(
                id = "1",
                title = "Foods That Soothe Your Body",
                category = "Nutrition & Fiber",
                emojiArt = "🥑 🥦 🍌",
                readMinutes = "3 min read"
            ),
            BlogArticleItem(
                id = "2",
                title = "You Might Be Bloated Because...",
                category = "Digestion Science",
                emojiArt = "💧 🧘 🌙",
                readMinutes = "4 min read"
            ),
            BlogArticleItem(
                id = "3",
                title = "Circadian Rhythm & Habit Stacking",
                category = "Neural Habits",
                emojiArt = "☀️ 🧠 🌿",
                readMinutes = "5 min read"
            )
        )
    }

    val homeTasksList = remember(uiState.goodHabits) {
        uiState.goodHabits.filter { TaskListClassifier.isHomeTask(it) }
    }
    val workTasksTabList = remember(uiState.goodHabits) {
        uiState.goodHabits.filter { TaskListClassifier.isWorkTask(it) }
    }
    val selectedTabIndex = uiState.habitSubTab.coerceIn(0, 3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==========================================
            // 1. TOP HEADER: Crescent Moon + "Habit Life"
            // ==========================================
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Logo + Brand
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onOpenAuthModal() }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo_official),
                            contentDescription = "Habit Life official logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Habit Life",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Action Icons: Notification bell + Settings gear
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // AI Notification Trigger
                        IconButton(
                            onClick = {
                                AiAssistantTracker.sendUpliftingNotification(context)
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(TwilightSurfaceElevated, CircleShape)
                                .testTag("btn_notification_uplift")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "AI Uplifting Notification",
                                tint = LilacPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Settings / Account Modal
                        IconButton(
                            onClick = onOpenAuthModal,
                            modifier = Modifier
                                .size(38.dp)
                                .background(TwilightSurfaceElevated, CircleShape)
                                .testTag("btn_settings_account")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings & Account",
                                tint = TextMutedLavender,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. GREETING
            // ==========================================
            item {
                val greetingName = loggedInUserName.ifBlank { null }
                    ?: loggedInUserEmail.substringBefore("@").ifBlank { null }
                val greetingText = if (!greetingName.isNullOrBlank()) "Welcome Back, $greetingName" else "Welcome to Habit Life"

                Column {
                    Text(
                        text = greetingText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMutedLavender
                    )
                }
            }


            // ==========================================
            // 3. GOOGLE CALENDAR API SYNCED DATE STRIP
            // ==========================================
            item {
                val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
                val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TwilightSurface, RoundedCornerShape(22.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    // Top Row: Synced Month/Year, Week Navigation, Google Calendar Sync Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.shiftCalendarWeek(-1) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("btn_calendar_prev_week")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Week",
                                    tint = TextMutedLavender,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.clickable { viewModel.jumpCalendarToToday() }
                            ) {
                                Text(
                                    text = calState.selectedDate.format(monthFormatter),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = if (calState.selectedDate == calState.syncedToday) {
                                        "Today • ${calState.selectedDate.format(selectedDateFormatter)}"
                                    } else {
                                        calState.selectedDate.format(selectedDateFormatter)
                                    },
                                    fontSize = 11.sp,
                                    color = LilacLight
                                )
                            }
                            IconButton(
                                onClick = { viewModel.shiftCalendarWeek(1) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("btn_calendar_next_week")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Week",
                                    tint = TextMutedLavender,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Google Calendar API Sync Pill
                        Surface(
                            onClick = { requestGoogleCalendarSync(false) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (calState.isSyncedWithGoogle) NeonEmerald.copy(alpha = 0.16f) else LilacAccent.copy(alpha = 0.22f),
                            border = BorderStroke(
                                1.dp,
                                if (calState.isSyncedWithGoogle) NeonEmerald.copy(alpha = 0.45f) else LilacPrimary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("btn_sync_google_calendar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (calState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        color = LilacPrimary,
                                        strokeWidth = 1.8.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (calState.isSyncedWithGoogle) Icons.Default.Refresh else Icons.Default.Sync,
                                        contentDescription = "Sync with Google Calendar",
                                        tint = if (calState.isSyncedWithGoogle) NeonEmerald else LilacPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        calState.isSyncing -> "Syncing..."
                                        calState.isSyncedWithGoogle -> "Google Cal Synced"
                                        else -> "Sync Google Cal"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (calState.isSyncedWithGoogle) NeonEmerald else LilacLight
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 7-Day Live Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_day_strip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        calState.weekDays.forEach { day ->
                            val isDaySelected = calState.selectedDate == day.date
                            Surface(
                                onClick = { viewModel.selectCalendarDate(day.date) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (isDaySelected) LilacPrimary else Color.Transparent,
                                border = if (!isDaySelected && day.isToday) {
                                    BorderStroke(1.dp, LilacPrimary.copy(alpha = 0.55f))
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .padding(horizontal = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = day.dayLetter,
                                        fontSize = 11.sp,
                                        fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isDaySelected) Color(0xFF170D36) else TextMutedLavender
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = day.dayNumber.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDaySelected) Color(0xFF170D36) else TextWhite
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    if (day.eventCount > 0 || day.isToday) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        day.eventCount > 0 && isDaySelected -> Color(0xFF170D36)
                                                        day.eventCount > 0 -> NeonEmerald
                                                        isDaySelected -> Color(0xFF170D36)
                                                        else -> LilacPrimary
                                                    }
                                                )
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(5.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Synced Google Calendar Events / Status for Selected Date
                    val dayEvents = calState.eventsByDate[calState.selectedDate].orEmpty()
                    if (calState.isSyncedWithGoogle || calState.syncError != null || uiState.calendarActionMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TwilightSurfaceElevated,
                            border = BorderStroke(1.dp, TwilightBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (calState.syncError != null) {
                                    Text(
                                        text = calState.syncError,
                                        fontSize = 11.sp,
                                        color = CoralWarning
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = NeonEmerald,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Google Calendar • ${calState.calendarTimeZone}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextWhite
                                            )
                                        }
                                        if (calState.lastSyncedLabel != null) {
                                            Text(
                                                text = calState.lastSyncedLabel,
                                                fontSize = 10.sp,
                                                color = NeonEmerald
                                            )
                                        }
                                    }

                                    if (uiState.calendarActionMessage != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = uiState.calendarActionMessage,
                                            fontSize = 11.sp,
                                            color = LilacLight
                                        )
                                    }

                                    if (dayEvents.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        dayEvents.take(3).forEach { event ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Event,
                                                    contentDescription = null,
                                                    tint = LilacPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${event.timeLabel} • ${event.title}",
                                                    fontSize = 11.sp,
                                                    color = TextMutedLavender,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else if (calState.isSyncedWithGoogle) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "No Google Calendar events on ${calState.selectedDate.format(selectedDateFormatter)}",
                                            fontSize = 11.sp,
                                            color = TextMutedLavender
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 4. CUTE MASCOT ILLUSTRATION BANNER
            // Purple-haired smiling character with floating hearts & sparkles
            // ==========================================
            item {
                MascotBanner()
            }

            // ==========================================
            // 5. THREE QUICK ACTION CARDS
            // [Log Food], [Log Mood], [Log Task]
            // ==========================================
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_action_cards_row"),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Quick Card 1: Log Food / Habit
                    QuickActionCard(
                        title = "Log Food",
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = GlowSky,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        borderColor = GlowSky.copy(alpha = 0.4f),
                        glowColor = GlowSky.copy(alpha = 0.15f),
                        onClick = { showQuickLogFoodDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_card_log_food")
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    // Quick Card 2: Log Mood
                    QuickActionCard(
                        title = "Log Mood",
                        icon = {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFDE047),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "😊", fontSize = 16.sp)
                                }
                            }
                        },
                        borderColor = Color(0xFFFDE047).copy(alpha = 0.4f),
                        glowColor = Color(0xFFFDE047).copy(alpha = 0.15f),
                        onClick = { showQuickLogMoodDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_card_log_mood")
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    // Quick Card 3: Log Task
                    QuickActionCard(
                        title = "Log Task",
                        icon = {
                            Icon(
                                imageVector = Icons.Default.AddTask,
                                contentDescription = "Log Task",
                                tint = LilacPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        borderColor = LilacAccent.copy(alpha = 0.45f),
                        glowColor = LilacAccent.copy(alpha = 0.18f),
                        onClick = { viewModel.openAddHabit(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_card_log_task")
                    )
                }
            }

            // ==========================================
            // 5B. CATEGORIES & ROUTINE SETUP ENTRY BUTTON
            // ==========================================
            item {
                Surface(
                    onClick = onOpenCategoriesSetup,
                    shape = RoundedCornerShape(20.dp),
                    color = LilacAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.2.dp, LilacPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_open_categories_setup")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = LilacPrimary.copy(alpha = 0.22f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = null,
                                        tint = LilacPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Categories & Routine Planner",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = "Work • Fitness • Life • Goals • Chores • Habits",
                                    fontSize = 11.sp,
                                    color = LilacLight
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Categories",
                            tint = LilacPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // ==========================================
            // 5B2. 'REMEMBER ITEMS' LIST BUTTON
            // ==========================================
            item {
                val pendingRememberCount = remember(uiState.rememberItems) {
                    uiState.rememberItems.count { !it.isDone }
                }
                Button(
                    onClick = { showRememberItemsDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TwilightSurfaceElevated,
                        contentColor = TextWhite
                    ),
                    border = BorderStroke(1.2.dp, AmberUnderload.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_remember_items_list")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = AmberUnderload.copy(alpha = 0.18f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = AmberUnderload,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Remember Items List",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = if (pendingRememberCount > 0) {
                                        "$pendingRememberCount item(s) to remember"
                                    } else {
                                        "Save quick items & things to remember"
                                    },
                                    fontSize = 11.sp,
                                    color = TextMutedLavender
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Remember Items List",
                            tint = AmberUnderload,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // ==========================================
            // 5C. WORK TASKS SECTION (RENAMED FROM SIGNAL)
            // ==========================================
            item {
                val workTasksList = remember(uiState.allHabits) {
                    uiState.allHabits.filter { TaskListClassifier.isWorkTask(it) }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TwilightSurface,
                    border = BorderStroke(1.2.dp, GlowSky.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("work_tasks_section")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = GlowSky.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Work,
                                            contentDescription = null,
                                            tint = GlowSky,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Work Tasks",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = if (uiState.selectedOccupation.isNotBlank()) {
                                            "Priority Work • ${uiState.selectedOccupation}"
                                        } else {
                                            "Priority Execution & Deadlines"
                                        },
                                        fontSize = 11.sp,
                                        color = GlowSky
                                    )
                                }
                            }

                            Surface(
                                onClick = { showAddWorkTaskDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = GlowSky.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_add_work_task")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Work Task",
                                        tint = GlowSky,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Work Task",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextWhite
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (workTasksList.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TwilightSurfaceElevated,
                                border = BorderStroke(1.dp, TwilightBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "No work tasks yet. Select your occupation or add a Work task.",
                                        fontSize = 12.sp,
                                        color = TextMutedLavender,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(onClick = onOpenCategoriesSetup) {
                                        Text("Set Role", color = GlowSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            val todayStr = calState.syncedToday.toString()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                workTasksList.forEach { task ->
                                    val isDone = task.lastCompletedDate == todayStr
                                    val has5MinReminder = task.id in uiState.fiveMinuteReminderHabitIds
                                    Surface(
                                        onClick = { viewModel.completeHabit(task) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = TwilightSurfaceElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isDone) NeonEmerald.copy(alpha = 0.5f) else TwilightBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("work_task_item_${task.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = if (isDone) "Completed" else "Mark done",
                                                    tint = if (isDone) NeonEmerald else GlowSky,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = task.title,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isDone) TextMutedLavender else TextWhite
                                                    )
                                                    val reminder = task.reminderTime
                                                    val subtitle = buildString {
                                                        append("Work Task")
                                                        if (!reminder.isNullOrBlank()) append(" • $reminder")
                                                        if (has5MinReminder && !isDone) append(" • 5m Alert ON")
                                                    }
                                                    Text(
                                                        text = subtitle,
                                                        fontSize = 10.sp,
                                                        color = if (has5MinReminder && !isDone) AmberUnderload else TextMutedLavender
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { viewModel.toggleFiveMinuteReminder(task) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("work_task_reminder_${task.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (has5MinReminder) {
                                                            Icons.Default.NotificationsActive
                                                        } else {
                                                            Icons.Default.NotificationsNone
                                                        },
                                                        contentDescription = if (has5MinReminder) {
                                                            "Disable 5-minute reminder for ${task.title}"
                                                        } else {
                                                            "Enable 5-minute reminder until done for ${task.title}"
                                                        },
                                                        tint = if (has5MinReminder) AmberUnderload else TextMutedLavender,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { habitPendingDelete = task },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("delete_work_task_${task.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Delete ${task.title}",
                                                        tint = CoralWarning.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(19.dp)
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
            }

            // ==========================================
            // 6. SUB-TABS: To-Do List | Home Tasks | Work Tasks | Underload Taper
            // ==========================================
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TwilightSurfaceElevated,
                    border = BorderStroke(1.dp, TwilightBorder)
                ) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        edgePadding = 6.dp,
                        divider = {}
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { viewModel.setHabitSubTab(0) },
                            modifier = Modifier.testTag("good_habits_tab"),
                            text = {
                                Text(
                                    text = "To-Do List (${uiState.goodHabits.size})",
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTabIndex == 0) LilacPrimary else TextMutedLavender
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { viewModel.setHabitSubTab(1) },
                            modifier = Modifier.testTag("home_tasks_tab"),
                            text = {
                                Text(
                                    text = "Home Tasks (${homeTasksList.size})",
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTabIndex == 1) NeonEmerald else TextMutedLavender
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 2,
                            onClick = { viewModel.setHabitSubTab(2) },
                            modifier = Modifier.testTag("work_tasks_tab"),
                            text = {
                                Text(
                                    text = "Work Tasks (${workTasksTabList.size})",
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTabIndex == 2) GlowSky else TextMutedLavender
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 3,
                            onClick = { viewModel.setHabitSubTab(3) },
                            modifier = Modifier.testTag("bad_habits_tab"),
                            text = {
                                Text(
                                    text = "Underload Taper (${uiState.badHabits.size})",
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTabIndex == 3) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTabIndex == 3) AmberUnderload else TextMutedLavender
                                )
                            }
                        )
                    }
                }
            }

            // ==========================================
            // 7. ACTIVE TASK PAGE HEADER & LIST
            // ==========================================
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedTabIndex) {
                            0 -> "To-Do List"
                            1 -> "Home Tasks"
                            2 -> "Work Tasks"
                            else -> "Underload Taper Habits"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    when (selectedTabIndex) {
                        1 -> TextButton(
                            onClick = { showAddHomeTaskDialog = true },
                            modifier = Modifier.testTag("btn_add_home_task")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Home Task", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonEmerald)
                        }
                        2 -> TextButton(
                            onClick = { showAddWorkTaskDialog = true },
                            modifier = Modifier.testTag("btn_add_work_task_tab")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GlowSky, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Work Task", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlowSky)
                        }
                        else -> Text(
                            text = "Tap bell for 5m alert",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMutedLavender
                        )
                    }
                }
            }

            val currentList = when (selectedTabIndex) {
                0 -> uiState.goodHabits
                1 -> homeTasksList
                2 -> workTasksTabList
                else -> uiState.badHabits
            }
            if (currentList.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TwilightSurface,
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = when (selectedTabIndex) {
                                    0 -> "No habits scheduled for today."
                                    1 -> "No Home Tasks yet."
                                    2 -> "No Work Tasks yet."
                                    else -> "No habits currently in underload tapering."
                                },
                                fontSize = 13.sp,
                                color = TextMutedLavender
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (selectedTabIndex) {
                                    1 -> "Tap 'Add Home Task' above to add chores, errands, or home routines."
                                    2 -> "Tap 'Add Work Task' above to create a focused work task."
                                    else -> "Tap the + button to add a new task."
                                },
                                fontSize = 11.sp,
                                color = TextMutedLavender.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(currentList, key = { "${selectedTabIndex}_${it.id}" }) { habit ->
                    if (habit.type == HabitType.GOOD) {
                        HabitCard(
                            habit = habit,
                            onComplete = { viewModel.completeHabit(habit) },
                            onDelete = { habitPendingDelete = habit },
                            isFiveMinuteReminderEnabled = habit.id in uiState.fiveMinuteReminderHabitIds,
                            onToggleFiveMinuteReminder = { viewModel.toggleFiveMinuteReminder(habit) },
                            onSyncToCalendar = if (calState.isSyncedWithGoogle) {
                                { viewModel.addHabitToGoogleCalendar(habit) }
                            } else null
                        )
                    } else {
                        UnderloadHabitCard(
                            habit = habit,
                            onCompleteUnderload = { viewModel.completeHabit(habit) },
                            onAdvanceStage = { viewModel.advanceUnderloadStage(habit) },
                            onLogSlipUp = { showSlipDialogForHabit = habit },
                            onLaunchUrgeSurfer = { viewModel.openUrgeSurfer(true) },
                            onDelete = { habitPendingDelete = habit }
                        )
                    }
                }
            }

            // ==========================================
            // 8. BLOG / INSIGHTS HORIZONTAL CAROUSEL (Screenshot 1 & 5)
            // ==========================================
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Blog",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = "View All",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = LilacPrimary,
                        modifier = Modifier.clickable { }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    blogArticles.forEach { article ->
                        Card(
                            modifier = Modifier
                                .width(200.dp)
                                .height(210.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                            border = BorderStroke(1.2.dp, TwilightBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Illustrated top graphic container
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TwilightSurfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(95.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = article.emojiArt, fontSize = 30.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = article.category.uppercase(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp,
                                    color = LilacPrimary
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Text(
                                    text = article.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite,
                                    maxLines = 2,
                                    lineHeight = 17.sp
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    text = article.readMinutes,
                                    fontSize = 10.sp,
                                    color = TextMutedLavender
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Button to Add Habit
        FloatingActionButton(
            onClick = { viewModel.openAddHabit(true) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_habit_fab"),
            containerColor = LilacAccent,
            contentColor = TextWhite,
            shape = CircleShape
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit")
        }
    }

    // Quick Mood Log Dialog
    if (showQuickLogMoodDialog) {
        Dialog(onDismissRequest = { showQuickLogMoodDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.5.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("How are you feeling today?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("Discomfort" to "😣", "Neutral" to "😐", "Great" to "😊").forEach { (mood, emoji) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        showQuickLogMoodDialog = false
                                        AiAssistantTracker.sendUpliftingNotification(context)
                                    }
                                    .padding(8.dp)
                            ) {
                                Text(text = emoji, fontSize = 34.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = mood, fontSize = 11.sp, color = TextMutedLavender)
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Food Log Dialog
    if (showQuickLogFoodDialog) {
        Dialog(onDismissRequest = { showQuickLogFoodDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.5.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Log Nourishment & Digestion", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Track gut-friendly fiber, whole foods, and water intake.", fontSize = 12.sp, color = TextMutedLavender)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showQuickLogFoodDialog = false
                            AiAssistantTracker.sendUpliftingNotification(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LilacAccent)
                    ) {
                        Text("Log Balanced Meal (+10 XP)", color = TextWhite)
                    }
                }
            }
        }
    }

    // Compassionate Slip-up Modal
    if (showSlipDialogForHabit != null) {
        val targetHabit = showSlipDialogForHabit!!
        Dialog(onDismissRequest = { showSlipDialogForHabit = null }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.5.dp, TwilightBorder),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Compassionate Reset",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CoralWarning
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Progressive underload treats a slip as information, not failure. What was the trigger?",
                        fontSize = 12.sp,
                        color = TextMutedLavender,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = slipNotes,
                        onValueChange = { slipNotes = it },
                        placeholder = { Text("e.g., Exhausted late at night, skipped dinner", fontSize = 12.sp, color = TextMutedLavender) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showSlipDialogForHabit = null }) {
                            Text("Cancel", color = TextMutedLavender)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.logRelapse(targetHabit, slipNotes, 8)
                                showSlipDialogForHabit = null
                                slipNotes = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralWarning)
                        ) {
                            Text("Log & Keep Tapering", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog for To-Do List / Work / Home Tasks
    if (habitPendingDelete != null) {
        val target = habitPendingDelete!!
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            title = {
                Text(
                    text = if (TaskListClassifier.isWorkTask(target)) "Delete Work Task?" else "Delete Task?",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.title}\" and cancel its scheduled reminders? This cannot be undone.",
                    color = TextMutedLavender,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHabit(target)
                        habitPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralWarning),
                    modifier = Modifier.testTag("confirm_delete_habit_btn")
                ) {
                    Text("Delete", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text("Cancel", color = TextMutedLavender)
                }
            },
            containerColor = TwilightSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Add Work Task Dialog (renamed from Signal)
    if (showAddWorkTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddWorkTaskDialog = false },
            title = {
                Text(
                    text = "Add Work Task",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column {
                    Text(
                        text = if (uiState.selectedOccupation.isNotBlank()) {
                            "Priority work task for ${uiState.selectedOccupation}:"
                        } else {
                            "Add an important task to your Work Tasks queue:"
                        },
                        fontSize = 12.sp,
                        color = TextMutedLavender
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = workTaskInput,
                        onValueChange = { workTaskInput = it },
                        placeholder = { Text("e.g., Prepare client proposal", fontSize = 12.sp, color = TextMutedLavender) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("work_task_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (workTaskInput.isNotBlank()) {
                            viewModel.addWorkTask(workTaskInput)
                            workTaskInput = ""
                            showAddWorkTaskDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlowSky),
                    modifier = Modifier.testTag("confirm_add_work_task_btn")
                ) {
                    Text("Add Work Task", color = Color(0xFF0A192F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWorkTaskDialog = false }) {
                    Text("Cancel", color = TextMutedLavender)
                }
            },
            containerColor = TwilightSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Add Home Task Dialog
    if (showAddHomeTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddHomeTaskDialog = false },
            title = {
                Text(
                    text = "Add Home Task",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column {
                    Text(
                        text = "Add a household chore, errand, or home routine:",
                        fontSize = 12.sp,
                        color = TextMutedLavender
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = homeTaskInput,
                        onValueChange = { homeTaskInput = it },
                        placeholder = { Text("e.g., Clean kitchen & wash dishes", fontSize = 12.sp, color = TextMutedLavender) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_task_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (homeTaskInput.isNotBlank()) {
                            viewModel.addHomeTask(homeTaskInput)
                            homeTaskInput = ""
                            showAddHomeTaskDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    modifier = Modifier.testTag("confirm_add_home_task_btn")
                ) {
                    Text("Add Home Task", color = Color(0xFF07251A), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHomeTaskDialog = false }) {
                    Text("Cancel", color = TextMutedLavender)
                }
            },
            containerColor = TwilightSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Remember Items List Dialog
    if (showRememberItemsDialog) {
        Dialog(onDismissRequest = { showRememberItemsDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.5.dp, AmberUnderload.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("remember_items_dialog")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remember Items List",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Quick checklist for items you must not forget",
                                fontSize = 11.sp,
                                color = TextMutedLavender
                            )
                        }
                        IconButton(
                            onClick = { showRememberItemsDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMutedLavender)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = rememberItemInput,
                            onValueChange = { rememberItemInput = it },
                            placeholder = { Text("Add item to remember...", fontSize = 12.sp, color = TextMutedLavender) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("remember_item_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (rememberItemInput.isNotBlank()) {
                                    viewModel.addRememberItem(rememberItemInput)
                                    rememberItemInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberUnderload),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("btn_add_remember_item")
                        ) {
                            Text("Add", color = Color(0xFF231600), fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (uiState.rememberItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TwilightSurfaceElevated,
                            border = BorderStroke(1.dp, TwilightBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Your Remember Items List is empty. Add keys, groceries, bills, or reminders above.",
                                fontSize = 12.sp,
                                color = TextMutedLavender,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.rememberItems, key = { it.id }) { item ->
                                Surface(
                                    onClick = { viewModel.toggleRememberItem(item.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = TwilightSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (item.isDone) NeonEmerald.copy(alpha = 0.45f) else TwilightBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("remember_item_row_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = if (item.isDone) "Remembered" else "Mark done",
                                                tint = if (item.isDone) NeonEmerald else AmberUnderload,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = item.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (item.isDone) TextMutedLavender else TextWhite
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteRememberItem(item.id) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_remember_item_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete ${item.text}",
                                                tint = CoralWarning.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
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
    }
}

@Composable
fun QuickActionCard(
    title: String,
    icon: @Composable () -> Unit,
    borderColor: Color,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(22.dp),
            color = TwilightSurface,
            border = BorderStroke(1.2.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(glowColor, Color.Transparent),
                            radius = 120f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextWhite,
            textAlign = TextAlign.Center
        )
    }
}
