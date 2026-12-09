package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HabitCard(
    habit: HabitEntity,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    isFiveMinuteReminderEnabled: Boolean = false,
    onToggleFiveMinuteReminder: (() -> Unit)? = null,
    onSyncToCalendar: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val isCompletedToday = habit.lastCompletedDate == today

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_card_${habit.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompletedToday) Color(0xFF26154C) else TwilightSurface
        ),
        border = BorderStroke(
            1.dp,
            if (isCompletedToday) LilacAccent.copy(alpha = 0.5f) else TwilightBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Icon with Circular Progress Indicator ring around it
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer progress ring
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 3.dp.toPx()
                            drawCircle(
                                color = Color(0xFF33206E),
                                style = Stroke(width = stroke)
                            )
                            val progressSweep = if (isCompletedToday) 360f else 220f
                            drawArc(
                                color = if (isCompletedToday) NeonEmerald else LilacAccent,
                                startAngle = -90f,
                                sweepAngle = progressSweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }

                        // Inner icon circle
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF231349),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val icon = when (habit.category) {
                                    HabitCategory.MINDFULNESS -> Icons.Default.SelfImprovement
                                    HabitCategory.FITNESS -> Icons.Default.FitnessCenter
                                    HabitCategory.HEALTH -> Icons.Default.LocalDrink
                                    else -> Icons.Default.MenuBook
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = habit.category.displayName,
                                    tint = if (isCompletedToday) NeonEmerald else LilacPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // Title and status
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextWhite,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val statusText = when {
                            isCompletedToday -> "Done"
                            isFiveMinuteReminderEnabled -> "5m Reminder ON"
                            else -> "In progress"
                        }
                        Text(
                            text = statusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = when {
                                isCompletedToday -> LilacLight
                                isFiveMinuteReminderEnabled -> AmberUnderload
                                else -> TextMutedLavender
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onSyncToCalendar != null) {
                        IconButton(
                            onClick = onSyncToCalendar,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sync_habit_calendar_${habit.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventAvailable,
                                contentDescription = "Add ${habit.title} to Google Calendar",
                                tint = LilacPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 5-Minute Repeating Task Reminder Icon Button
                    if (onToggleFiveMinuteReminder != null) {
                        IconButton(
                            onClick = onToggleFiveMinuteReminder,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reminder_5min_habit_${habit.id}")
                        ) {
                            Icon(
                                imageVector = if (isFiveMinuteReminderEnabled) {
                                    Icons.Default.NotificationsActive
                                } else {
                                    Icons.Default.NotificationsNone
                                },
                                contentDescription = if (isFiveMinuteReminderEnabled) {
                                    "Disable 5-minute reminder for ${habit.title}"
                                } else {
                                    "Remind every 5 minutes until ${habit.title} is done"
                                },
                                tint = if (isFiveMinuteReminderEnabled) {
                                    AmberUnderload
                                } else {
                                    TextMutedLavender.copy(alpha = 0.8f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Delete option for To-Do / Work / Home Task item
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_habit_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${habit.title}",
                            tint = CoralWarning.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Right checkmark / toggle button
                    Surface(
                        onClick = onComplete,
                        shape = CircleShape,
                        color = if (isCompletedToday) NeonEmerald else Color.Transparent,
                        border = if (isCompletedToday) null else BorderStroke(1.5.dp, LilacPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("checkin_habit_${habit.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCompletedToday) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (habit.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (isCompletedToday) 1f else 0.6f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (isCompletedToday) NeonEmerald else LilacAccent,
                    trackColor = Color(0xFF22144E)
                )
            }
        }
    }
}
