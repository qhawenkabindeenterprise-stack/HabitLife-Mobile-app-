package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.GlowAmber
import com.example.ui.theme.GlowCoral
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UnderloadHabitCard(
    habit: HabitEntity,
    onCompleteUnderload: () -> Unit,
    onAdvanceStage: () -> Unit,
    onLogSlipUp: () -> Unit,
    onLaunchUrgeSurfer: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val isHonoredToday = habit.lastCompletedDate == today

    val stageText = "Stage ${habit.underloadStage} Taper (${habit.reductionPercent}%)"
    val phaseProgress = (habit.daysInCurrentPhase.toFloat() / habit.nextPhaseUnlockedAtDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("underload_card_${habit.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHonoredToday) Color(0xFF26154C) else TwilightSurface
        ),
        border = BorderStroke(
            1.2.dp,
            if (isHonoredToday) NeonEmerald.copy(alpha = 0.5f) else GlowAmber.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left progress circle with category icon
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 3.dp.toPx()
                            drawCircle(color = Color(0xFF33206E), style = Stroke(width = stroke))
                            val sweep = if (isHonoredToday) 360f else (phaseProgress * 360f).coerceAtLeast(60f)
                            drawArc(
                                color = if (isHonoredToday) NeonEmerald else GlowAmber,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF231349),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val icon = when (habit.category) {
                                    HabitCategory.PORN_ADULT -> Icons.Default.Shield
                                    HabitCategory.SOCIAL_MEDIA -> Icons.Default.PhoneAndroid
                                    HabitCategory.DRUGS_SUBSTANCE -> Icons.Default.SmokingRooms
                                    HabitCategory.GAMING -> Icons.Default.SportsEsports
                                    HabitCategory.PROCRASTINATION -> Icons.Default.HourglassEmpty
                                    else -> Icons.Default.WarningAmber
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = habit.category.displayName,
                                    tint = if (isHonoredToday) NeonEmerald else GlowAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextWhite,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isHonoredToday) "Adherence Honored" else stageText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isHonoredToday) NeonEmerald else GlowAmber
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Delete option for Underload To-Do item
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_underload_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${habit.title}",
                            tint = GlowCoral.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Checkmark toggle
                    Surface(
                        onClick = onCompleteUnderload,
                        shape = CircleShape,
                        color = if (isHonoredToday) NeonEmerald else Color.Transparent,
                        border = if (isHonoredToday) null else BorderStroke(1.5.dp, GlowAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("checkin_underload_${habit.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isHonoredToday) {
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

            Spacer(modifier = Modifier.height(10.dp))

            // Quota Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quota: ≤ ${habit.currentDailyAllowance} ${habit.underloadUnit}/day",
                    fontSize = 11.sp,
                    color = TextMutedLavender
                )
                Text(
                    text = "${habit.daysInCurrentPhase}/${habit.nextPhaseUnlockedAtDays}d to next level",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LilacLight
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { phaseProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = GlowAmber,
                trackColor = Color(0xFF22144E)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onLaunchUrgeSurfer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlowAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Waves, contentDescription = null, tint = GlowAmber, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Surge SOS", fontSize = 11.sp, color = GlowAmber)
                }

                OutlinedButton(
                    onClick = onLogSlipUp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlowCoral.copy(alpha = 0.5f))
                ) {
                    Text(text = "Slip", fontSize = 11.sp, color = GlowCoral)
                }
            }
        }
    }
}
