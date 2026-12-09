package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAssistantTracker
import com.example.data.local.TimeActivityLog
import com.example.data.local.TimeActivityLogManager
import com.example.data.local.TimeLogCategory
import com.example.data.local.TimerDurationConfig
import com.example.reminder.ReminderManager
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacContainer
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TimerMode(val title: String, val defaultMinutes: Int) {
    POMODORO("Deep Work", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Rest & Digest", 15)
}

@Composable
fun ProductivityTimerScreen(
    paddingValues: PaddingValues,
    timeLogs: List<TimeActivityLog> = emptyList(),
    onLogTimeCategory: (TimeLogCategory, Int) -> Unit = { _, _ -> },
    onDeleteTimeLog: (String) -> Unit = {},
    onSessionCompleted: (minutes: Int) -> Unit
) {
    val context = LocalContext.current

    var selectedMode by remember { mutableStateOf(TimerMode.POMODORO) }
    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(25) }
    var customSeconds by remember { mutableIntStateOf(0) }

    var hoursText by remember { mutableStateOf("0") }
    var minutesText by remember { mutableStateOf("25") }
    var secondsText by remember { mutableStateOf("0") }

    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var secondsRemaining by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var completedSessionsCount by remember { mutableIntStateOf(2) }
    var currentAiQuote by remember {
        mutableStateOf(AiAssistantTracker.getRandomUpliftingMessage())
    }
    var timerFeedbackMessage by remember { mutableStateOf<String?>(null) }

    // Set Alarm Dialog state (Android Alarm API)
    var showSetAlarmDialog by remember { mutableStateOf(false) }
    var alarmHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var alarmMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var alarmMessageInput by remember { mutableStateOf("Habit Life Timer Alarm") }

    fun applyHmsDuration(h: Int, m: Int, s: Int) {
        val safeH = TimerDurationConfig.clampHours(h)
        val safeM = TimerDurationConfig.clampMinutes(m)
        val safeS = TimerDurationConfig.clampSeconds(s)
        customHours = safeH
        customMinutes = safeM
        customSeconds = safeS
        hoursText = safeH.toString()
        minutesText = safeM.toString()
        secondsText = safeS.toString()
        val computed = TimerDurationConfig.toTotalSeconds(safeH, safeM, safeS)
        totalSeconds = computed.coerceAtLeast(1)
        secondsRemaining = computed.coerceAtLeast(1)
        isRunning = false
    }

    fun switchMode(mode: TimerMode) {
        selectedMode = mode
        applyHmsDuration(0, mode.defaultMinutes, 0)
    }

    LaunchedEffect(isRunning) {
        while (isRunning && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        }
        if (isRunning && secondsRemaining == 0) {
            isRunning = false
            completedSessionsCount += 1
            onSessionCompleted((totalSeconds / 60).coerceAtLeast(1))
            currentAiQuote = AiAssistantTracker.sendUpliftingNotification(context)
        }
    }

    val progress = if (totalSeconds > 0) {
        (secondsRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 500),
        label = "timerProgress"
    )

    val categoryTotals = remember(timeLogs) {
        TimeActivityLogManager.totalSecondsByCategory(timeLogs)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp)
            .testTag("productivity_timer_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Productivity Timer",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = "Custom H/M/S countdown, time logs & alarms",
                        fontSize = 12.sp,
                        color = TextMutedLavender
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TwilightSurfaceElevated,
                    border = BorderStroke(1.dp, TwilightBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = LilacPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$completedSessionsCount Sprints",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LilacPrimary
                        )
                    }
                }
            }
        }

        // Mode Selector: Deep Work / Short Break / Rest & Digest
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TwilightSurfaceElevated,
                border = BorderStroke(1.dp, TwilightBorder)
            ) {
                TabRow(
                    selectedTabIndex = selectedMode.ordinal,
                    containerColor = Color.Transparent,
                    divider = {}
                ) {
                    TimerMode.values().forEach { mode ->
                        Tab(
                            selected = selectedMode == mode,
                            onClick = { switchMode(mode) },
                            text = {
                                Text(
                                    text = mode.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedMode == mode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedMode == mode) LilacPrimary else TextMutedLavender
                                )
                            }
                        )
                    }
                }
            }
        }

        // ==========================================
        // CIRCULAR COUNTDOWN VISUALIZER (HH:MM:SS)
        // ==========================================
        item {
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    drawCircle(
                        color = Color(0xFF22144E),
                        style = Stroke(width = strokeWidth)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(LilacAccent, LilacPrimary, GlowSky, LilacAccent)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = TimerDurationConfig.formatHms(secondsRemaining),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextWhite,
                        modifier = Modifier.testTag("timer_countdown_display")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isRunning) "Flow State Active" else "Ready • Max 24h 60m 60s",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isRunning) NeonEmerald else TextMutedLavender
                    )
                }
            }
        }

        // Timer Controls: Reset, Play/Pause, Notification, and Set Alarm
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            applyHmsDuration(customHours, customMinutes, customSeconds)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(TwilightSurfaceElevated, CircleShape)
                            .testTag("timer_reset_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset Timer", tint = TextMutedLavender)
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Button(
                        onClick = { isRunning = !isRunning },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LilacAccent,
                            contentColor = TextWhite
                        ),
                        modifier = Modifier
                            .height(54.dp)
                            .width(160.dp)
                            .testTag("timer_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) "Pause" else "Focus Now",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    IconButton(
                        onClick = {
                            currentAiQuote = AiAssistantTracker.sendUpliftingNotification(context)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(TwilightSurfaceElevated, CircleShape)
                            .testTag("ai_trigger_notification_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Trigger AI Notification",
                            tint = LilacPrimary
                        )
                    }
                }

                // Set Alarm Button using Android Alarm API
                Button(
                    onClick = {
                        val targetCal = Calendar.getInstance().apply {
                            add(Calendar.SECOND, secondsRemaining.coerceAtLeast(60))
                        }
                        alarmHour = targetCal.get(Calendar.HOUR_OF_DAY)
                        alarmMinute = targetCal.get(Calendar.MINUTE)
                        showSetAlarmDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlowSky,
                        contentColor = Color(0xFF0A192F)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_set_alarm")
                ) {
                    Icon(imageVector = Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Set Alarm",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (!timerFeedbackMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = timerFeedbackMessage!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // ==========================================
        // CUSTOM TIMER DURATION (Hours 0..24, Minutes 0..60, Seconds 0..60)
        // ==========================================
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_hms_timer_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.2.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Set Custom Timer Duration",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = "Hours (max 24) • Minutes (max 60) • Seconds (max 60)",
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeUnitStepperBox(
                            label = "Hours",
                            maxValue = TimerDurationConfig.MAX_HOURS,
                            textValue = hoursText,
                            onTextChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(2)
                                if (digits.isEmpty()) {
                                    hoursText = ""
                                } else {
                                    val clamped = TimerDurationConfig.clampHours(digits.toInt())
                                    hoursText = clamped.toString()
                                    applyHmsDuration(clamped, customMinutes, customSeconds)
                                }
                            },
                            onIncrement = {
                                applyHmsDuration(customHours + 1, customMinutes, customSeconds)
                            },
                            onDecrement = {
                                applyHmsDuration(customHours - 1, customMinutes, customSeconds)
                            },
                            tagPrefix = "hours",
                            modifier = Modifier.weight(1f)
                        )

                        TimeUnitStepperBox(
                            label = "Minutes",
                            maxValue = TimerDurationConfig.MAX_MINUTES,
                            textValue = minutesText,
                            onTextChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(2)
                                if (digits.isEmpty()) {
                                    minutesText = ""
                                } else {
                                    val clamped = TimerDurationConfig.clampMinutes(digits.toInt())
                                    minutesText = clamped.toString()
                                    applyHmsDuration(customHours, clamped, customSeconds)
                                }
                            },
                            onIncrement = {
                                applyHmsDuration(customHours, customMinutes + 1, customSeconds)
                            },
                            onDecrement = {
                                applyHmsDuration(customHours, customMinutes - 1, customSeconds)
                            },
                            tagPrefix = "minutes",
                            modifier = Modifier.weight(1f)
                        )

                        TimeUnitStepperBox(
                            label = "Seconds",
                            maxValue = TimerDurationConfig.MAX_SECONDS,
                            textValue = secondsText,
                            onTextChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(2)
                                if (digits.isEmpty()) {
                                    secondsText = ""
                                } else {
                                    val clamped = TimerDurationConfig.clampSeconds(digits.toInt())
                                    secondsText = clamped.toString()
                                    applyHmsDuration(customHours, customMinutes, clamped)
                                }
                            },
                            onIncrement = {
                                applyHmsDuration(customHours, customMinutes, customSeconds + 1)
                            },
                            onDecrement = {
                                applyHmsDuration(customHours, customMinutes, customSeconds - 1)
                            },
                            tagPrefix = "seconds",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // ==========================================
        // LOG TIME CATEGORY BUTTONS (Productive, Relax, Idle, Sleep)
        // ==========================================
        item {
            val elapsedSeconds = (totalSeconds - secondsRemaining).coerceAtLeast(0)
            val durationToLog = if (elapsedSeconds > 0) elapsedSeconds else totalSeconds.coerceAtLeast(60)
            val formattedToLog = TimerDurationConfig.formatDurationReadable(durationToLog)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("log_time_category_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.2.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Log Time",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = "Tap a category below to log $formattedToLog (${if (elapsedSeconds > 0) "elapsed" else "configured timer"}):",
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeCategoryLogButton(
                            label = "Productive Time",
                            icon = Icons.Default.Bolt,
                            accent = GlowSky,
                            testTag = "btn_log_productive_time",
                            onClick = {
                                onLogTimeCategory(TimeLogCategory.PRODUCTIVE, durationToLog)
                                timerFeedbackMessage = "Logged $formattedToLog as Productive Time"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeCategoryLogButton(
                            label = "Relax Time",
                            icon = Icons.Default.SelfImprovement,
                            accent = LilacPrimary,
                            testTag = "btn_log_relax_time",
                            onClick = {
                                onLogTimeCategory(TimeLogCategory.RELAX, durationToLog)
                                timerFeedbackMessage = "Logged $formattedToLog as Relax Time"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeCategoryLogButton(
                            label = "Idle Time",
                            icon = Icons.Default.HourglassEmpty,
                            accent = AmberUnderload,
                            testTag = "btn_log_idle_time",
                            onClick = {
                                onLogTimeCategory(TimeLogCategory.IDLE, durationToLog)
                                timerFeedbackMessage = "Logged $formattedToLog as Idle Time"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeCategoryLogButton(
                            label = "Sleep Time",
                            icon = Icons.Default.Bedtime,
                            accent = NeonEmerald,
                            testTag = "btn_log_sleep_time",
                            onClick = {
                                onLogTimeCategory(TimeLogCategory.SLEEP, durationToLog)
                                timerFeedbackMessage = "Logged $formattedToLog as Sleep Time"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Totals summary row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TimeLogCategory.entries.forEach { cat ->
                            val secs = categoryTotals[cat] ?: 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TwilightSurfaceElevated,
                                border = BorderStroke(1.dp, TwilightBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = TimerDurationConfig.formatDurationReadable(secs),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = cat.displayName.removeSuffix(" Time"),
                                        fontSize = 10.sp,
                                        color = TextMutedLavender,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (timeLogs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            timeLogs.take(5).forEach { log ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TwilightSurfaceElevated,
                                    border = BorderStroke(1.dp, TwilightBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${log.category.displayName} • ${TimerDurationConfig.formatDurationReadable(log.durationSeconds)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextWhite
                                            )
                                            Text(
                                                text = "Logged at ${formatter.format(Date(log.loggedAtMillis))}",
                                                fontSize = 10.sp,
                                                color = TextMutedLavender
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteTimeLog(log.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete time log",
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

        // ==========================================
        // AI TRACKING ASSISTANT NOTIFICATION CARD
        // ==========================================
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_assistant_uplifting_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.2.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = LilacAccent.copy(alpha = 0.2f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "✨", fontSize = 16.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "AI Tracking Assistant",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = "Uplifting messages & habit notifications",
                                    fontSize = 11.sp,
                                    color = TextMutedLavender
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LilacContainer
                        ) {
                            Text(
                                text = "API ACTIVE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = LilacPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TwilightSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = currentAiQuote.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = LilacLight
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${currentAiQuote.message}\"",
                                fontSize = 12.sp,
                                color = TextWhite,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            currentAiQuote = AiAssistantTracker.sendUpliftingNotification(context)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightSurfaceElevated,
                            contentColor = LilacPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Send Instant Uplifting AI Notification", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Android Alarm API Configuration Dialog
    if (showSetAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showSetAlarmDialog = false },
            title = {
                Text(
                    text = "Set Alarm (Android Alarm API)",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose target clock time and label to schedule an alarm via Android's AlarmClock & AlarmManager API:",
                        fontSize = 12.sp,
                        color = TextMutedLavender
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TwilightSurfaceElevated,
                            border = BorderStroke(1.dp, TwilightBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Hour (0-23)", fontSize = 11.sp, color = TextMutedLavender)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { alarmHour = (alarmHour + 23) % 24 },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease Alarm Hour", tint = TextWhite)
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%02d", alarmHour),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GlowSky
                                    )
                                    IconButton(
                                        onClick = { alarmHour = (alarmHour + 1) % 24 },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase Alarm Hour", tint = TextWhite)
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TwilightSurfaceElevated,
                            border = BorderStroke(1.dp, TwilightBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Minute (0-59)", fontSize = 11.sp, color = TextMutedLavender)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { alarmMinute = (alarmMinute + 59) % 60 },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease Alarm Minute", tint = TextWhite)
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%02d", alarmMinute),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GlowSky
                                    )
                                    IconButton(
                                        onClick = { alarmMinute = (alarmMinute + 1) % 60 },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase Alarm Minute", tint = TextWhite)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = alarmMessageInput,
                        onValueChange = { alarmMessageInput = it },
                        label = { Text("Alarm Label") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_label_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val outcome = ReminderManager(context).scheduleTimerClockAlarm(
                            hour24 = alarmHour,
                            minute = alarmMinute,
                            message = alarmMessageInput
                        )
                        timerFeedbackMessage = outcome.statusMessage
                        showSetAlarmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlowSky),
                    modifier = Modifier.testTag("confirm_set_alarm_btn")
                ) {
                    Text("Set Alarm", color = Color(0xFF0A192F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetAlarmDialog = false }) {
                    Text("Cancel", color = TextMutedLavender)
                }
            },
            containerColor = TwilightSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun TimeUnitStepperBox(
    label: String,
    maxValue: Int,
    textValue: String,
    onTextChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TwilightSurfaceElevated,
        border = BorderStroke(1.dp, TwilightBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$label (0-$maxValue)",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMutedLavender,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = textValue,
                onValueChange = onTextChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timer_input_$tagPrefix"),
                shape = RoundedCornerShape(10.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timer_dec_$tagPrefix")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease $label",
                        tint = TextMutedLavender,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timer_inc_$tagPrefix")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase $label",
                        tint = LilacPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeCategoryLogButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = accent.copy(alpha = 0.12f),
            contentColor = TextWhite
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        modifier = modifier
            .height(52.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            maxLines = 1
        )
    }
}
