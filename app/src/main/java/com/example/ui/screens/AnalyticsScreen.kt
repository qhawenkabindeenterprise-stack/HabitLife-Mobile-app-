package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BadgeItem
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitType
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import com.example.ui.viewmodel.AscendUiState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class DailyTaskFilter {
    ALL,
    DONE,
    NOT_DONE
}

private data class DayTaskBreakdown(
    val date: LocalDate,
    val doneHabits: List<HabitEntity>,
    val notDoneHabits: List<HabitEntity>,
    val slippedHabitIds: Set<Long>
) {
    val totalCount: Int get() = doneHabits.size + notDoneHabits.size
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else doneHabits.size.toFloat() / totalCount.toFloat()
    val progressPercent: Int get() = (progressFraction * 100f).toInt()
}

private fun computeDayTaskBreakdown(
    date: LocalDate,
    habits: List<HabitEntity>,
    logsByDate: Map<String, List<HabitLogEntity>>
): DayTaskBreakdown {
    val dateKey = date.toString()
    val dayLogs = logsByDate[dateKey].orEmpty()
    val completedHabitIds = dayLogs
        .filter { it.status == "COMPLETED" || it.status == "UNDERLOAD_HONORED" }
        .map { it.habitId }
        .toSet()
    val slippedIds = dayLogs
        .filter { it.status == "RELAPSED" }
        .map { it.habitId }
        .toSet()

    val done = mutableListOf<HabitEntity>()
    val notDone = mutableListOf<HabitEntity>()
    for (habit in habits) {
        val isDone = habit.lastCompletedDate == dateKey || habit.id in completedHabitIds
        if (isDone) {
            done.add(habit)
        } else {
            notDone.add(habit)
        }
    }
    return DayTaskBreakdown(
        date = date,
        doneHabits = done,
        notDoneHabits = notDone,
        slippedHabitIds = slippedIds
    )
}

@Composable
fun AnalyticsScreen(
    uiState: AscendUiState,
    paddingValues: PaddingValues,
    onToggleHabitForDate: (HabitEntity, LocalDate) -> Unit = { _, _ -> }
) {
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var taskFilter by remember { mutableStateOf(DailyTaskFilter.ALL) }

    val allTasks = remember(uiState.allHabits, uiState.goodHabits, uiState.badHabits) {
        uiState.allHabits.ifEmpty { uiState.goodHabits + uiState.badHabits }
    }

    val logsByDate = remember(uiState.logs) {
        uiState.logs.groupBy { it.date }
    }

    val weekDays by remember(today, weekOffset) {
        derivedStateOf {
            val anchor = today.plusWeeks(weekOffset.toLong())
            val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (0L..6L).map { monday.plusDays(it) }
        }
    }

    val weekBreakdowns by remember(weekDays, allTasks, logsByDate) {
        derivedStateOf {
            weekDays.map { date -> computeDayTaskBreakdown(date, allTasks, logsByDate) }
        }
    }

    val selectedBreakdown by remember(selectedDate, allTasks, logsByDate) {
        derivedStateOf {
            computeDayTaskBreakdown(selectedDate, allTasks, logsByDate)
        }
    }

    val totalCleanDays = uiState.userProfile.cleanDaysTotal
    val totalUrgesSurfed = uiState.userProfile.urgesDefeated
    val bestStreak = allTasks.maxOfOrNull { it.bestStreak } ?: 14
    val activeStreaks = allTasks.sumOf { it.streak }

    val badges = listOf(
        BadgeItem("1", "First Clean Step", "Logged first day underload adherence", "Star", isUnlocked = true),
        BadgeItem("2", "7-Day Fortress", "Maintained streaks for 7 consecutive days", "Shield", isUnlocked = true),
        BadgeItem("3", "Marlatt Urge Surfer", "Defeated 5 cravings with Urge Surfing", "Waves", isUnlocked = totalUrgesSurfed >= 5),
        BadgeItem("4", "Dopamine Rewire", "Achieved 30 days of underload tapering", "Psychology", isUnlocked = totalCleanDays >= 30, progress = totalCleanDays / 30f),
        BadgeItem("5", "Social Detox Champion", "Restricted doomscrolling under 25m/day", "Star", isUnlocked = true),
        BadgeItem("6", "Habit Life Vanguard", "Reached Level 5 in self-mastery", "EmojiEvents", isUnlocked = uiState.userProfile.level >= 5, progress = uiState.userProfile.level / 5f)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp)
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Progress & Analytics",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Text(
                text = "Daily task completion linked day-by-day to done & remaining tasks",
                fontSize = 12.sp,
                color = TextMutedLavender
            )
        }

        // ==========================================
        // 1. 7-DAY COMPLETED TASKS PROGRESS CHART + DAY PICKER
        // ==========================================
        item {
            DailyCompletionWeekCard(
                today = today,
                selectedDate = selectedDate,
                weekOffset = weekOffset,
                weekBreakdowns = weekBreakdowns,
                onSelectDate = { clickedDate -> selectedDate = clickedDate },
                onPreviousWeek = {
                    val newOffset = weekOffset - 1
                    weekOffset = newOffset
                    selectedDate = today.plusWeeks(newOffset.toLong())
                },
                onNextWeek = {
                    if (weekOffset < 0) {
                        val newOffset = weekOffset + 1
                        weekOffset = newOffset
                        val candidate = today.plusWeeks(newOffset.toLong())
                        selectedDate = if (candidate.isAfter(today)) today else candidate
                    }
                },
                onJumpToToday = {
                    weekOffset = 0
                    selectedDate = today
                }
            )
        }

        // ==========================================
        // 2. SELECTED DAY COMPLETION SUMMARY + FILTER CHIPS
        // ==========================================
        item {
            SelectedDayProgressHeroCard(
                breakdown = selectedBreakdown,
                today = today,
                activeFilter = taskFilter,
                onFilterChange = { taskFilter = it }
            )
        }

        // ==========================================
        // 3. LINKED DAILY TASK LISTS: DONE & NOT DONE
        // ==========================================
        if (allTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                    border = BorderStroke(1.dp, TwilightBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.TaskAlt,
                            contentDescription = null,
                            tint = LilacPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No daily tasks yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add habits on Home to track daily done and not done progress here.",
                            fontSize = 12.sp,
                            color = TextMutedLavender
                        )
                    }
                }
            }
        } else {
            val showDoneSection = taskFilter == DailyTaskFilter.ALL || taskFilter == DailyTaskFilter.DONE
            val showNotDoneSection = taskFilter == DailyTaskFilter.ALL || taskFilter == DailyTaskFilter.NOT_DONE

            if (showDoneSection) {
                item {
                    DayTaskSectionHeader(
                        title = "Done on ${formatShortDayLabel(selectedDate, today)}",
                        count = selectedBreakdown.doneHabits.size,
                        accentColor = NeonEmerald
                    )
                }

                if (selectedBreakdown.doneHabits.isEmpty()) {
                    item {
                        EmptyDayTaskBucketCard(
                            message = "No tasks completed yet on ${formatShortDayLabel(selectedDate, today)}."
                        )
                    }
                } else {
                    items(
                        items = selectedBreakdown.doneHabits,
                        key = { habit -> "done_${selectedDate}_${habit.id}" }
                    ) { habit ->
                        LinkedDayTaskRow(
                            habit = habit,
                            isDone = true,
                            wasSlipped = false,
                            onToggle = { onToggleHabitForDate(habit, selectedDate) }
                        )
                    }
                }
            }

            if (showNotDoneSection) {
                item {
                    DayTaskSectionHeader(
                        title = "Not Done on ${formatShortDayLabel(selectedDate, today)}",
                        count = selectedBreakdown.notDoneHabits.size,
                        accentColor = CoralWarning
                    )
                }

                if (selectedBreakdown.notDoneHabits.isEmpty()) {
                    item {
                        EmptyDayTaskBucketCard(
                            message = "All ${selectedBreakdown.totalCount} tasks completed for ${formatShortDayLabel(selectedDate, today)}!",
                            accentColor = NeonEmerald
                        )
                    }
                } else {
                    items(
                        items = selectedBreakdown.notDoneHabits,
                        key = { habit -> "todo_${selectedDate}_${habit.id}" }
                    ) { habit ->
                        LinkedDayTaskRow(
                            habit = habit,
                            isDone = false,
                            wasSlipped = habit.id in selectedBreakdown.slippedHabitIds,
                            onToggle = { onToggleHabitForDate(habit, selectedDate) }
                        )
                    }
                }
            }
        }

        // ==========================================
        // 4. GLOWING CURVED SPLINE MOOD CHART
        // ==========================================
        item {
            MoodSplineChartCard()
        }

        // ==========================================
        // 5. TOP METRICS GRID (Streak & Urges)
        // ==========================================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Active Streaks
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                    border = BorderStroke(1.2.dp, TwilightBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Streak Sum", fontSize = 11.sp, color = TextMutedLavender)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$activeStreaks d",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(text = "Best: $bestStreak days", fontSize = 10.sp, color = TextMutedLavender)
                    }
                }

                // Urges Defeated
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                    border = BorderStroke(1.2.dp, TwilightBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Waves,
                                contentDescription = null,
                                tint = AmberUnderload,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Urges Surfed", fontSize = 11.sp, color = TextMutedLavender)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$totalUrgesSurfed",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(text = "92% wave victory rate", fontSize = 10.sp, color = NeonEmerald)
                    }
                }
            }
        }

        // ==========================================
        // 6. DOPAMINE RE-SENSITIZATION CURVE
        // ==========================================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurface),
                border = BorderStroke(1.2.dp, TwilightBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = LilacPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Dopamine Receptor Re-Sensitization",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "According to Stanford neuroscience, D2 receptors re-sensitize over a 30-to-90 day progressive underload curve.",
                        fontSize = 12.sp,
                        color = TextMutedLavender,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val rewireProgress = (totalCleanDays / 30f).coerceIn(0.1f, 1f)
                    LinearProgressIndicator(
                        progress = { rewireProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = LilacPrimary,
                        trackColor = TwilightSurfaceElevated
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Phase 1: Acute ($totalCleanDays/30d)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LilacPrimary
                        )
                        Text(
                            text = "Goal: 90d Total Reset",
                            fontSize = 11.sp,
                            color = TextMutedLavender
                        )
                    }
                }
            }
        }

        // ==========================================
        // 7. TROPHY & DISCIPLINE BADGES
        // ==========================================
        item {
            Text(
                text = "Trophy & Discipline Badges",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Milestones unlocked through continuous progressive discipline",
                fontSize = 12.sp,
                color = TextMutedLavender
            )
        }

        items(badges.size) { index ->
            val badge = badges[index]
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (badge.isUnlocked) TwilightSurface else TwilightSurfaceElevated.copy(alpha = 0.4f)
                ),
                border = BorderStroke(
                    1.2.dp,
                    if (badge.isUnlocked) NeonEmerald.copy(alpha = 0.4f) else TwilightBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (badge.isUnlocked) NeonEmerald.copy(alpha = 0.15f) else TwilightSurfaceElevated,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = when (badge.iconName) {
                                "Shield" -> Icons.Default.Shield
                                "Waves" -> Icons.Default.Waves
                                "Psychology" -> Icons.Default.Psychology
                                "EmojiEvents" -> Icons.Default.EmojiEvents
                                else -> Icons.Default.Star
                            },
                            contentDescription = null,
                            tint = if (badge.isUnlocked) NeonEmerald else TextMutedLavender.copy(alpha = 0.5f),
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = badge.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (badge.isUnlocked) TextWhite else TextMutedLavender
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            if (badge.isUnlocked) {
                                Text(
                                    text = "UNLOCKED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NeonEmerald
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = badge.description,
                            fontSize = 11.sp,
                            color = TextMutedLavender,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyCompletionWeekCard(
    today: LocalDate,
    selectedDate: LocalDate,
    weekOffset: Int,
    weekBreakdowns: List<DayTaskBreakdown>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToToday: () -> Unit
) {
    val weekRangeLabel = remember(weekBreakdowns) {
        val first = weekBreakdowns.firstOrNull()?.date
        val last = weekBreakdowns.lastOrNull()?.date
        if (first != null && last != null) {
            val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
            "${first.format(fmt)} – ${last.format(fmt)}"
        } else {
            "This Week"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_completion_week_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TwilightSurface),
        border = BorderStroke(1.2.dp, TwilightBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Completed Tasks",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = weekRangeLabel,
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (weekOffset != 0 || selectedDate != today) {
                        TextButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.testTag("analytics_jump_today_btn")
                        ) {
                            Text(
                                text = "Today",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald
                            )
                        }
                    }

                    IconButton(
                        onClick = onPreviousWeek,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("analytics_prev_week_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous week",
                            tint = LilacLight
                        )
                    }

                    IconButton(
                        onClick = onNextWeek,
                        enabled = weekOffset < 0,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("analytics_next_week_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next week",
                            tint = if (weekOffset < 0) LilacLight else TextMutedLavender.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 7-day bar chart + linked day selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekBreakdowns.forEach { dayBreakdown ->
                    val isSelected = dayBreakdown.date == selectedDate
                    val isToday = dayBreakdown.date == today
                    val isFuture = dayBreakdown.date.isAfter(today)
                    val animatedHeight by animateFloatAsState(
                        targetValue = dayBreakdown.progressFraction.coerceIn(0.06f, 1f),
                        animationSpec = spring(),
                        label = "dayBar_${dayBreakdown.date}"
                    )
                    val barColor = when {
                        dayBreakdown.doneHabits.isEmpty() -> TwilightBorder
                        dayBreakdown.progressPercent >= 100 -> NeonEmerald
                        else -> LilacPrimary
                    }

                    Surface(
                        onClick = { if (!isFuture) onSelectDate(dayBreakdown.date) },
                        enabled = !isFuture,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) TwilightSurfaceElevated else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.2.dp, LilacPrimary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("analytics_day_${dayBreakdown.date}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isFuture) "—" else "${dayBreakdown.progressPercent}%",
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isFuture -> TextMutedLavender.copy(alpha = 0.35f)
                                    dayBreakdown.progressPercent >= 100 -> NeonEmerald
                                    isSelected -> TextWhite
                                    else -> TextMutedLavender
                                }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(TwilightSurfaceElevated.copy(alpha = if (isFuture) 0.35f else 0.9f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (!isFuture) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(
                                                if (dayBreakdown.doneHabits.isEmpty()) 0.08f else animatedHeight
                                            )
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(barColor)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = dayBreakdown.date.dayOfWeek.name.take(3)
                                    .lowercase()
                                    .replaceFirstChar { it.uppercase() },
                                fontSize = 10.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isToday -> NeonEmerald
                                    isSelected -> LilacLight
                                    isFuture -> TextMutedLavender.copy(alpha = 0.35f)
                                    else -> TextMutedLavender
                                }
                            )
                            Text(
                                text = "${dayBreakdown.date.dayOfMonth}",
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isFuture) TextMutedLavender.copy(alpha = 0.35f) else TextWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDayProgressHeroCard(
    breakdown: DayTaskBreakdown,
    today: LocalDate,
    activeFilter: DailyTaskFilter,
    onFilterChange: (DailyTaskFilter) -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = breakdown.progressFraction,
        animationSpec = spring(),
        label = "selectedDayProgress"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_day_progress_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = TwilightSurface),
        border = BorderStroke(1.2.dp, TwilightBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatFullDayLabel(breakdown.date, today),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${breakdown.doneHabits.size} of ${breakdown.totalCount} tasks completed",
                        fontSize = 12.sp,
                        color = TextMutedLavender
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (breakdown.progressPercent >= 100) NeonEmerald.copy(alpha = 0.16f) else LilacAccent.copy(alpha = 0.18f),
                    border = BorderStroke(
                        1.dp,
                        if (breakdown.progressPercent >= 100) NeonEmerald.copy(alpha = 0.45f) else LilacPrimary.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = "${breakdown.progressPercent}%",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (breakdown.progressPercent >= 100) NeonEmerald else LilacLight,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (breakdown.progressPercent >= 100) NeonEmerald else LilacPrimary,
                trackColor = TwilightSurfaceElevated
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Pills: All / Done / Not Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterOptions = listOf(
                    Triple(DailyTaskFilter.ALL, "All (${breakdown.totalCount})", LilacLight),
                    Triple(DailyTaskFilter.DONE, "Done (${breakdown.doneHabits.size})", NeonEmerald),
                    Triple(DailyTaskFilter.NOT_DONE, "Not Done (${breakdown.notDoneHabits.size})", CoralWarning)
                )

                filterOptions.forEach { (filter, label, accent) ->
                    val selected = activeFilter == filter
                    Surface(
                        onClick = { onFilterChange(filter) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent.copy(alpha = 0.18f) else TwilightSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) accent else TwilightBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("analytics_filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accent else TextMutedLavender,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayTaskSectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
        ) {
            Text(
                text = "$count",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun EmptyDayTaskBucketCard(
    message: String,
    accentColor: Color = TextMutedLavender
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TwilightSurfaceElevated.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, TwilightBorder)
    ) {
        Text(
            text = message,
            fontSize = 12.sp,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun LinkedDayTaskRow(
    habit: HabitEntity,
    isDone: Boolean,
    wasSlipped: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onToggle() }
            .testTag("analytics_task_row_${habit.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) TwilightSurface else TwilightSurfaceElevated.copy(alpha = 0.72f)
        ),
        border = BorderStroke(
            1.1.dp,
            when {
                isDone -> NeonEmerald.copy(alpha = 0.4f)
                wasSlipped -> CoralWarning.copy(alpha = 0.45f)
                else -> TwilightBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("analytics_toggle_task_${habit.id}")
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (isDone) "Mark ${habit.title} not done" else "Mark ${habit.title} done",
                    tint = if (isDone) NeonEmerald else if (wasSlipped) CoralWarning else LilacPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) TextWhite.copy(alpha = 0.85f) else TextWhite,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (habit.type == HabitType.GOOD) "Daily Habit" else "Underload Taper",
                        fontSize = 11.sp,
                        color = if (habit.type == HabitType.GOOD) GlowSky else AmberUnderload,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = " • ${habit.streak}d streak",
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )
                    if (wasSlipped && !isDone) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Slip logged",
                            tint = CoralWarning,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Slipped",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarning
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDone) NeonEmerald.copy(alpha = 0.14f) else CoralWarning.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (isDone) "Done" else "Not Done",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDone) NeonEmerald else CoralWarning,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun formatShortDayLabel(date: LocalDate, today: LocalDate): String {
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }
}

private fun formatFullDayLabel(date: LocalDate, today: LocalDate): String {
    val fmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    return when (date) {
        today -> "Today • ${date.format(fmt)}"
        today.minusDays(1) -> "Yesterday • ${date.format(fmt)}"
        else -> date.format(fmt)
    }
}

/**
 * Curved Spline Mood Chart.
 * Shows Great, Neutral, Discomfort along Y-axis,
 * Mon-Sun along X-axis, with a glowing spline curve and glowing dots.
 */
@Composable
fun MoodSplineChartCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mood_spline_chart_card"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = TwilightSurface),
        border = BorderStroke(1.2.dp, TwilightBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                // Left Y-Axis: 3 Mood Avatars + Text (Great, Neutral, Discomfort)
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .height(180.dp)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Great (top)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(shape = CircleShape, color = NeonEmerald.copy(alpha = 0.2f), modifier = Modifier.size(26.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(text = "😊", fontSize = 13.sp) }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Great", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonEmerald)
                    }

                    // Neutral (middle)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(shape = CircleShape, color = AmberUnderload.copy(alpha = 0.2f), modifier = Modifier.size(26.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(text = "😐", fontSize = 13.sp) }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Neutral", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AmberUnderload)
                    }

                    // Discomfort (bottom)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(shape = CircleShape, color = CoralWarning.copy(alpha = 0.2f), modifier = Modifier.size(26.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(text = "😣", fontSize = 13.sp) }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Discomfort", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CoralWarning)
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        val yGreat = h * 0.18f
                        val yNeutral = h * 0.52f
                        val yDiscomfort = h * 0.85f

                        val gridLineColor = Color(0xFF2A195E).copy(alpha = 0.6f)
                        drawLine(gridLineColor, Offset(0f, yGreat), Offset(w, yGreat), strokeWidth = 1.5f)
                        drawLine(gridLineColor, Offset(0f, yNeutral), Offset(w, yNeutral), strokeWidth = 1.5f)
                        drawLine(gridLineColor, Offset(0f, yDiscomfort), Offset(w, yDiscomfort), strokeWidth = 1.5f)

                        val stepX = w / 6.5f
                        val pts = listOf(
                            Offset(stepX * 0.4f, yDiscomfort),
                            Offset(stepX * 1.4f, yNeutral - 6f),
                            Offset(stepX * 2.4f, yNeutral + 24f),
                            Offset(stepX * 3.6f, yGreat + 30f),
                            Offset(stepX * 4.8f, yGreat - 8f),
                            Offset(stepX * 5.8f, yGreat + 14f)
                        )

                        val splinePath = Path().apply {
                            moveTo(pts[0].x, pts[0].y)
                            for (i in 0 until pts.size - 1) {
                                val p0 = pts[i]
                                val p1 = pts[i + 1]
                                val controlX1 = p0.x + (p1.x - p0.x) / 2f
                                val controlY1 = p0.y
                                val controlX2 = p0.x + (p1.x - p0.x) / 2f
                                val controlY2 = p1.y
                                cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(splinePath)
                            lineTo(pts.last().x, yDiscomfort)
                            lineTo(pts.first().x, yDiscomfort)
                            close()
                        }
                        drawPath(
                            fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    LilacAccent.copy(alpha = 0.25f),
                                    Color(0xFF6D28D9).copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                startY = yGreat,
                                endY = yDiscomfort
                            )
                        )

                        drawPath(
                            path = splinePath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(CoralWarning, AmberUnderload, Color(0xFFBEF264), NeonEmerald),
                                startX = pts.first().x,
                                endX = pts.last().x
                            ),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        val dotColors = listOf(
                            CoralWarning,
                            AmberUnderload,
                            AmberUnderload,
                            Color(0xFFBEF264),
                            NeonEmerald,
                            NeonEmerald
                        )

                        pts.forEachIndexed { idx, pt ->
                            val color = dotColors[idx]
                            drawCircle(color = color.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = pt)
                            drawCircle(color = color, radius = 5.dp.toPx(), center = pt)
                            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 80.dp, end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    val isSat = day == "Sat"
                    Text(
                        text = day,
                        fontSize = 11.sp,
                        fontWeight = if (isSat) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSat) LilacPrimary else TextMutedLavender
                    )
                }
            }
        }
    }
}
