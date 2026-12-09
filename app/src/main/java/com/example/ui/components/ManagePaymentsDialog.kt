package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.subscription.PaymentHistoryRecord
import com.example.subscription.SubscriptionState
import com.example.subscription.TrialManager
import com.example.subscription.TrialStatus
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ManagePaymentsDialog(
    accountId: String?,
    userEmail: String,
    trialStatus: TrialStatus,
    subscriptionState: SubscriptionState,
    onDismiss: () -> Unit,
    onOpenSubscriptionOptions: () -> Unit
) {
    val context = LocalContext.current
    val historyRecords = remember(accountId, subscriptionState) {
        TrialManager.getPaymentHistory(context, accountId)
    }
    val nowMillis = remember(subscriptionState) { System.currentTimeMillis() }
    val daysUntilNextDue = remember(subscriptionState, nowMillis) {
        TrialManager.getDaysUntilNextPayment(subscriptionState, nowMillis)
    }
    val successCount = historyRecords.count { it.isSuccess }
    val failureCount = historyRecords.count { !it.isSuccess }

    BackHandler(enabled = true) {
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("manage_payments_screen"),
            color = TwilightDark
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF170D36),
                                TwilightDark,
                                Color(0xFF0A0618)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar
                    Surface(
                        color = TwilightSurface,
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_close_manage_payments")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to profile",
                                        tint = TextWhite
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Manage Payments",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = userEmail.ifBlank { "Subscription & transaction history" },
                                        fontSize = 11.sp,
                                        color = TextMutedLavender,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (subscriptionState.isPaidActive) {
                                    NeonEmerald.copy(alpha = 0.16f)
                                } else {
                                    CoralWarning.copy(alpha = 0.16f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (subscriptionState.isPaidActive) NeonEmerald.copy(alpha = 0.45f)
                                    else CoralWarning.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = when {
                                        subscriptionState.isPaidActive -> "PAID"
                                        subscriptionState.isPaymentOverdue -> "DUE NOW"
                                        subscriptionState.isCancelled -> "CANCELLED"
                                        else -> "TRIAL"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (subscriptionState.isPaidActive) NeonEmerald else CoralWarning,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }

                        // 1. Billing Cycle & Next Payment Required Summary Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = TwilightSurface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (subscriptionState.isPaidActive) {
                                        NeonEmerald.copy(alpha = 0.55f)
                                    } else {
                                        CoralWarning.copy(alpha = 0.55f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manage_payments_summary_card")
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (subscriptionState.isPaidActive) {
                                                    NeonEmerald.copy(alpha = 0.18f)
                                                } else {
                                                    LilacAccent.copy(alpha = 0.18f)
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (subscriptionState.isPaidActive) {
                                                            Icons.Default.Verified
                                                        } else {
                                                            Icons.Default.Payments
                                                        },
                                                        contentDescription = null,
                                                        tint = if (subscriptionState.isPaidActive) NeonEmerald else LilacPrimary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = when {
                                                        subscriptionState.isPaidActive -> "Subscription Paid & Active"
                                                        subscriptionState.isPaymentOverdue -> "Monthly Payment Required"
                                                        subscriptionState.isCancelled -> "Subscription Cancelled"
                                                        else -> "7-Day Free Trial (Day ${trialStatus.currentDayNumber}/7)"
                                                    },
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextWhite
                                                )
                                                Text(
                                                    text = if (subscriptionState.isPaidActive) {
                                                        "${subscriptionState.monthlyPriceLabel} • ${subscriptionState.provider}"
                                                    } else {
                                                        "R20 / month (ZAR) via PayFast or PayPal"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = TextMutedLavender
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = TwilightBorder)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (subscriptionState.isPaidActive && subscriptionState.startedTimestamp > 0L) {
                                        val lastPaidLabel = formatPaymentDateWithYesterday(
                                            timestampMillis = subscriptionState.startedTimestamp,
                                            nowMillis = nowMillis
                                        )
                                        val nextDueLabel = formatDateOnly(subscriptionState.nextPaymentDueTimestamp)

                                        PaymentDetailRow(
                                            icon = Icons.Default.CalendarToday,
                                            label = "Last Payment Made",
                                            value = lastPaidLabel,
                                            valueColor = NeonEmerald
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        PaymentDetailRow(
                                            icon = Icons.Default.Schedule,
                                            label = "Next Payment Required",
                                            value = "$nextDueLabel (in $daysUntilNextDue days • 30-day cycle)",
                                            valueColor = GlowSky
                                        )
                                        if (subscriptionState.mandateReference.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            PaymentDetailRow(
                                                icon = Icons.Default.ReceiptLong,
                                                label = "Reference",
                                                value = subscriptionState.mandateReference,
                                                valueColor = TextWhite
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = if (subscriptionState.isPaymentOverdue) {
                                                "Your 30-day billing period has ended. Complete a R20 payment below to restore full access."
                                            } else {
                                                "Your monthly R20 subscription renews every 30 days once paid via PayFast or PayPal."
                                            },
                                            fontSize = 12.sp,
                                            color = TextMutedLavender,
                                            lineHeight = 17.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Button(
                                        onClick = onOpenSubscriptionOptions,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (subscriptionState.isPaidActive) {
                                                TwilightSurfaceElevated
                                            } else {
                                                LilacAccent
                                            },
                                            contentColor = TextWhite
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_manage_payments_open_checkout")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CreditCard,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (subscriptionState.isPaidActive) {
                                                "Manage Debit Order / Cancel Subscription"
                                            } else {
                                                "Pay R20 / month via PayFast or PayPal"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Payment History Section Header
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Transaction History",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = NeonEmerald.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "$successCount Success",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonEmerald,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CoralWarning.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "$failureCount Failure",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CoralWarning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Transaction History List (Success / Failure per transaction)
                        if (historyRecords.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TwilightSurfaceElevated,
                                    border = BorderStroke(1.dp, TwilightBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manage_payments_empty_history")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = TextMutedLavender,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "No payment transactions yet",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextWhite
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Every PayFast and PayPal payment attempt will appear here automatically as Success or Failure.",
                                            fontSize = 11.sp,
                                            color = TextMutedLavender
                                        )
                                    }
                                }
                            }
                        } else {
                            items(historyRecords, key = { it.id }) { record ->
                                PaymentHistoryItemCard(
                                    record = record,
                                    nowMillis = nowMillis
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextMutedLavender,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextMutedLavender
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaymentHistoryItemCard(
    record: PaymentHistoryRecord,
    nowMillis: Long
) {
    val accentColor = if (record.isSuccess) NeonEmerald else CoralWarning
    val statusBadgeText = if (record.isSuccess) "SUCCESS" else "FAILURE"
    val dateLabel = formatPaymentDateWithYesterday(record.timestampMillis, nowMillis)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TwilightSurfaceElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_history_card_${record.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        color = accentColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (record.isSuccess) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.Cancel
                                },
                                contentDescription = statusBadgeText,
                                tint = accentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = record.amountLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextWhite
                        )
                        Text(
                            text = record.provider,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LilacLight
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag(
                        if (record.isSuccess) "payment_status_success" else "payment_status_failure"
                    )
                ) {
                    Text(
                        text = statusBadgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Paid On: $dateLabel",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite
            )

            if (record.transactionReference.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Ref: ${record.transactionReference}",
                    fontSize = 11.sp,
                    color = TextMutedLavender
                )
            }

            if (record.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = record.details,
                    fontSize = 11.sp,
                    color = if (record.isSuccess) TextMutedLavender else Color(0xFFFCA5A5),
                    lineHeight = 15.sp
                )
            }
        }
    }
}

private fun formatPaymentDateWithYesterday(timestampMillis: Long, nowMillis: Long): String {
    if (timestampMillis <= 0L) return "Unknown date"
    val zone = ZoneId.systemDefault()
    val txDateTime = Instant.ofEpochMilli(timestampMillis).atZone(zone)
    val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val txDate = txDateTime.toLocalDate()
    val dateStr = txDateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.getDefault()))

    return when (txDate) {
        todayDate -> "Today • $dateStr"
        todayDate.minusDays(1) -> "Yesterday • $dateStr"
        else -> dateStr
    }
}

private fun formatDateOnly(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "N/A"
    val zone = ZoneId.systemDefault()
    val dt = Instant.ofEpochMilli(timestampMillis).atZone(zone)
    return dt.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}
