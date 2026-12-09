package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subscription.SubscriptionState
import com.example.subscription.TrialManager
import com.example.subscription.TrialStatus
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

/**
 * 7-Day Free Trial Countdown Tracker & Paid Subscription Card
 */
@Composable
fun TrialCountdownCard(
    trialStatus: TrialStatus,
    subscriptionState: SubscriptionState = SubscriptionState(),
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPaid = subscriptionState.isPaidActive
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trial_countdown_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TwilightSurface),
        border = BorderStroke(
            1.5.dp,
            when {
                isPaid -> NeonEmerald.copy(alpha = 0.6f)
                trialStatus.isExpired -> CoralWarning.copy(alpha = 0.7f)
                trialStatus.isActive -> NeonEmerald.copy(alpha = 0.5f)
                else -> LilacPrimary.copy(alpha = 0.4f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isPaid || trialStatus.isActive -> NeonEmerald.copy(alpha = 0.2f)
                            trialStatus.isExpired -> CoralWarning.copy(alpha = 0.2f)
                            else -> LilacAccent.copy(alpha = 0.2f)
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isPaid -> Icons.Default.Verified
                                    trialStatus.isExpired -> Icons.Default.Lock
                                    trialStatus.isActive -> Icons.Default.LockOpen
                                    else -> Icons.Default.WorkspacePremium
                                },
                                contentDescription = null,
                                tint = when {
                                    isPaid || trialStatus.isActive -> NeonEmerald
                                    trialStatus.isExpired -> CoralWarning
                                    else -> LilacPrimary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when {
                                isPaid -> "PRO Subscription Active"
                                subscriptionState.isPaymentOverdue -> "Monthly Payment Due"
                                trialStatus.isExpired -> "7-Day Trial Ended"
                                else -> "7-Day Free Trial"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = when {
                                isPaid -> "${subscriptionState.monthlyPriceLabel} • Debit Order Active"
                                subscriptionState.isPaymentOverdue -> "R20/month due — pay to unlock app"
                                trialStatus.isExpired -> "R20/month required to unlock app"
                                else -> "Started automatically on sign-up"
                            },
                            fontSize = 11.sp,
                            color = TextMutedLavender
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isPaid || trialStatus.isActive -> NeonEmerald.copy(alpha = 0.15f)
                        trialStatus.isExpired || subscriptionState.isPaymentOverdue -> CoralWarning.copy(alpha = 0.15f)
                        else -> LilacContainer
                    }
                ) {
                    Text(
                        text = when {
                            isPaid -> "SUBSCRIBED"
                            subscriptionState.isPaymentOverdue -> "PAST DUE"
                            trialStatus.isExpired -> "LOCKED"
                            trialStatus.isActive -> "ACTIVE"
                            else -> "7 DAYS"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = when {
                            isPaid || trialStatus.isActive -> NeonEmerald
                            trialStatus.isExpired || subscriptionState.isPaymentOverdue -> CoralWarning
                            else -> LilacPrimary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isPaid) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NeonEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "All PRO features unlocked (${subscriptionState.monthlyPriceLabel}). You can manage or cancel your debit order below.",
                            fontSize = 12.sp,
                            color = TextWhite,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else if (trialStatus.isActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TwilightSurfaceElevated,
                    border = BorderStroke(1.dp, TwilightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Day ${trialStatus.currentDayNumber}",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonEmerald
                                )
                                Text(
                                    text = " of ${TrialManager.TRIAL_DURATION_DAYS}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextMutedLavender
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${trialStatus.formattedCountdown} • Payment required on Day 7",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextWhite
                            )
                        }

                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val animatedProgress by animateFloatAsState(
                                targetValue = (1f - trialStatus.progressFraction).coerceIn(0.05f, 1f),
                                animationSpec = tween(600),
                                label = "trialProgress"
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 5.dp.toPx()
                                drawCircle(
                                    color = Color(0xFF22144E),
                                    style = Stroke(width = strokeWidth)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(NeonEmerald, GlowSky, LilacAccent, NeonEmerald)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }

                            Text(
                                text = "${trialStatus.daysRemaining}d",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { trialStatus.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = LilacPrimary,
                    trackColor = TwilightSurfaceElevated
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (day in 1..TrialManager.TRIAL_DURATION_DAYS) {
                        val isPassed = day <= trialStatus.currentDayNumber
                        Surface(
                            shape = CircleShape,
                            color = if (isPassed) NeonEmerald else TwilightSurfaceElevated,
                            modifier = Modifier.size(10.dp)
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onOpenSubscription,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TwilightSurfaceElevated,
                        contentColor = LilacLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Subscribe Now • R20 / month (ZAR)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralWarning.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (subscriptionState.isPaymentOverdue) {
                                "Your R20/month payment is due and unpaid."
                            } else {
                                "Your 7-day free trial has ended."
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarning
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Subscribe for R20/month (South African Rands) via PayFast or PayPal to unlock all Habit Life features again.",
                            fontSize = 11.sp,
                            color = TextMutedLavender,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onOpenSubscription,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LilacAccent,
                        contentColor = TextWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(text = "Pay R20 / month to Unlock App", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
