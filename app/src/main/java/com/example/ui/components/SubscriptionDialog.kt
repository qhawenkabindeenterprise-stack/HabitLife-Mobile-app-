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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.payment.PaymentConfig
import com.example.payment.PaymentVerificationOutcome
import com.example.subscription.AppLockReason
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

/**
 * Full-screen mandatory or voluntary Payment Page.
 * When [isLocked] is true (Day 7 reached, monthly payment due/overdue, or payment declined),
 * this is the ONLY accessible landing page in the mobile app until payment is made.
 */
@Composable
fun PaymentPageScreen(
    isLocked: Boolean,
    lockReason: AppLockReason = AppLockReason.TRIAL_DAY_7_EXPIRED,
    accountId: String?,
    userEmail: String,
    trialStatus: TrialStatus,
    subscriptionState: SubscriptionState,
    onDismiss: (() -> Unit)? = null,
    onPaymentSuccess: (provider: String, priceLabel: String) -> Unit,
    onPaymentDeclined: (reason: String, provider: String) -> Unit = { _, _ -> },
    onSubscriptionCancelled: () -> Unit,
    onSignOut: (() -> Unit)? = null
) {
    BackHandler(enabled = true) {
        if (!isLocked) {
            onDismiss?.invoke()
        }
        // Locked users cannot exit the Payment Page / Payment Declined Error Page until payment is made.
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (isLocked) "locked_payment_landing_page" else "payment_page_screen"),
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
            PaymentPageContent(
                isLocked = isLocked,
                lockReason = lockReason,
                accountId = accountId,
                userEmail = userEmail,
                initialTrialStatus = trialStatus,
                initialSubscriptionState = subscriptionState,
                onDismiss = if (isLocked) null else onDismiss,
                onPaymentSuccess = onPaymentSuccess,
                onPaymentDeclined = onPaymentDeclined,
                onSubscriptionCancelled = onSubscriptionCancelled,
                onSignOut = onSignOut,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}

/**
 * Voluntary Subscription Dialog opened from top bar or Home during active 7-day trial or subscription.
 */
@Composable
fun SubscriptionDialog(
    accountId: String?,
    userEmail: String,
    trialStatus: TrialStatus,
    subscriptionState: SubscriptionState,
    onDismiss: () -> Unit,
    onPaymentSuccess: (provider: String, priceLabel: String) -> Unit,
    onPaymentDeclined: (reason: String, provider: String) -> Unit = { _, _ -> },
    onSubscriptionCancelled: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("subscription_dialog"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, TwilightBorder)
        ) {
            PaymentPageContent(
                isLocked = false,
                lockReason = AppLockReason.NONE,
                accountId = accountId,
                userEmail = userEmail,
                initialTrialStatus = trialStatus,
                initialSubscriptionState = subscriptionState,
                onDismiss = onDismiss,
                onPaymentSuccess = { provider, priceLabel ->
                    onPaymentSuccess(provider, priceLabel)
                    onDismiss()
                },
                onPaymentDeclined = onPaymentDeclined,
                onSubscriptionCancelled = onSubscriptionCancelled,
                onSignOut = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            )
        }
    }
}

/**
 * Dedicated Payment Declined Error Page displayed whenever a PayFast or PayPal payment declines,
 * fails authorization, or lapses past the due date. Prevents accessing app pages when [isLocked] is true.
 */
@Composable
fun PaymentDeclinedErrorPage(
    provider: String,
    reason: String,
    amountDue: String,
    isLocked: Boolean,
    userEmail: String,
    onRetryPayFast: () -> Unit,
    onTryPayPal: () -> Unit,
    onReturnToPaymentPage: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onReturnToPaymentPage()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag("payment_declined_error_page"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Distinct Coral/Crimson Error Alert Emblem
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFEF4444).copy(alpha = 0.16f),
                border = BorderStroke(2.dp, CoralWarning.copy(alpha = 0.7f)),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.GppBad,
                        contentDescription = "Payment declined error",
                        tint = CoralWarning,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            if (isLocked) {
                Surface(
                    shape = CircleShape,
                    color = TwilightDark,
                    border = BorderStroke(1.5.dp, CoralWarning),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "App locked until payment",
                            tint = CoralWarning,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CoralWarning.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, CoralWarning.copy(alpha = 0.45f))
        ) {
            Text(
                text = if (isLocked) "PAYMENT DECLINED • APP LOCKED" else "PAYMENT DECLINED",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = CoralWarning,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Your Payment Was Declined",
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isLocked) {
                "Your subscription amount ($amountDue) is unpaid or overdue. You cannot explore any pages in Habit Life until your payment goes through."
            } else {
                "Your $amountDue charge via $provider did not succeed. No money was deducted."
            },
            fontSize = 13.sp,
            color = TextMutedLavender,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Decline Reason & Amount Due Details Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF280B14),
            border = BorderStroke(1.2.dp, CoralWarning.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = CoralWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Decline Details",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CoralWarning
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Provider: $provider",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextWhite
                )
                Text(
                    text = "Amount Due: $amountDue",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonEmerald
                )
                if (userEmail.isNotBlank()) {
                    Text(
                        text = "Account: $userEmail",
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = reason,
                        fontSize = 12.sp,
                        color = Color(0xFFFCA5A5),
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Troubleshooting Checklist Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TwilightSurfaceElevated,
            border = BorderStroke(1.dp, TwilightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "How to Resolve & Unlock Access",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                val steps = listOf(
                    "1. Ensure at least R20.00 ZAR is available in your bank account.",
                    "2. Enable online & recurring card/EFT purchases in your banking app.",
                    "3. Retry PayFast (Instant EFT / Card) or complete checkout via PayPal."
                )
                steps.forEach { step ->
                    Text(
                        text = step,
                        fontSize = 11.sp,
                        color = TextMutedLavender,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Retry PayFast (R20 / month)
        Button(
            onClick = onRetryPayFast,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFDC2626),
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("btn_retry_payfast_from_error")
        ) {
            Icon(imageVector = Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Retry PayFast Payment (${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT})",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Try PayPal Instead
        Button(
            onClick = onTryPayPal,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF003087),
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("btn_switch_paypal_from_error")
        ) {
            Icon(imageVector = Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Pay with PayPal (${PaymentConfig.PAYPAL_PLAN_AMOUNT})",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Return to Payment Page Only (never bypasses lock)
        OutlinedButton(
            onClick = onReturnToPaymentPage,
            border = BorderStroke(1.dp, TwilightBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("btn_back_to_payment_from_error")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = LilacLight,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Return to Payment Page",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = LilacLight
            )
        }

        if (isLocked && onSignOut != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onSignOut,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_error_page_sign_out")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = TextMutedLavender,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sign Out / Switch Account",
                    fontSize = 12.sp,
                    color = TextMutedLavender
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PaymentPageContent(
    isLocked: Boolean,
    lockReason: AppLockReason,
    accountId: String?,
    userEmail: String,
    initialTrialStatus: TrialStatus,
    initialSubscriptionState: SubscriptionState,
    onDismiss: (() -> Unit)?,
    onPaymentSuccess: (provider: String, priceLabel: String) -> Unit,
    onPaymentDeclined: (reason: String, provider: String) -> Unit,
    onSubscriptionCancelled: () -> Unit,
    onSignOut: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPaymentErrorState by remember(initialSubscriptionState.isLastPaymentDeclined, isLocked) {
        mutableStateOf(
            initialSubscriptionState.isLastPaymentDeclined &&
                (isLocked || lockReason == AppLockReason.PAYMENT_DECLINED)
        )
    }
    var selectedProvider by remember {
        mutableStateOf(
            initialSubscriptionState.provider.ifBlank { "PayFast South Africa (ZAR)" }
        )
    }
    var activeCheckoutSession by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var checkoutNotice by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember(initialSubscriptionState.declinedReason) {
        mutableStateOf(
            initialSubscriptionState.declinedReason.ifBlank {
                "Transaction was declined by issuing bank, card limit, or PayFast authorization."
            }
        )
    }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    var cancelFeedbackMessage by remember { mutableStateOf<String?>(null) }

    var trialStatus by remember(initialTrialStatus) { mutableStateOf(initialTrialStatus) }
    var subscriptionState by remember(initialSubscriptionState) { mutableStateOf(initialSubscriptionState) }

    fun launchPayment(url: String, provider: String, priceLabel: String) {
        selectedProvider = provider
        cancelFeedbackMessage = null
        checkoutNotice = null
        isPaymentErrorState = false
        activeCheckoutSession = Triple(url, provider, priceLabel)
    }

    activeCheckoutSession?.let { (checkoutUrl, checkoutProvider, checkoutPriceLabel) ->
        PaymentCheckoutDialog(
            checkoutUrl = checkoutUrl,
            provider = checkoutProvider,
            priceLabel = checkoutPriceLabel,
            onVerifiedSuccess = { outcome: PaymentVerificationOutcome.Succeeded ->
                activeCheckoutSession = null
                val updated = TrialManager.setPaidSubscriptionActive(
                    context = context,
                    active = true,
                    provider = outcome.provider,
                    monthlyPriceLabel = outcome.priceLabel,
                    accountId = accountId,
                    transactionId = outcome.transactionId,
                    verificationSource = outcome.source
                )
                subscriptionState = updated
                trialStatus = TrialManager.getTrialStatus(context, accountId)
                checkoutNotice = "Verified automatically via ${outcome.source}."
                cancelFeedbackMessage = null
                onPaymentSuccess(outcome.provider, outcome.priceLabel)
            },
            onVerifiedFailure = { outcome: PaymentVerificationOutcome.Failed ->
                activeCheckoutSession = null
                errorMessage = outcome.reason
                subscriptionState = TrialManager.recordPaymentDeclined(
                    context = context,
                    accountId = accountId,
                    reason = outcome.reason,
                    provider = outcome.provider,
                    transactionId = outcome.transactionId,
                    verificationSource = outcome.source
                )
                isPaymentErrorState = true
                onPaymentDeclined(outcome.reason, outcome.provider)
            },
            onClosedIncomplete = { closedProvider, _ ->
                activeCheckoutSession = null
                val incompleteMsg = "Checkout window closed before $closedProvider confirmed payment."
                checkoutNotice = incompleteMsg
                subscriptionState = TrialManager.recordCheckoutIncomplete(
                    context = context,
                    accountId = accountId,
                    provider = closedProvider,
                    reason = incompleteMsg
                )
            }
        )
    }

    if (showCancelConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            containerColor = TwilightSurface,
            title = {
                Text(
                    text = "Cancel Subscription & Debit Order?",
                    fontWeight = FontWeight.Bold,
                    color = CoralWarning
                )
            },
            text = {
                Text(
                    text = "Clicking confirm will cancel your active ${subscriptionState.monthlyPriceLabel} subscription and stop the recurring debit order mandate immediately.",
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmDialog = false
                        val updated = TrialManager.cancelSubscription(context, accountId)
                        subscriptionState = updated
                        trialStatus = TrialManager.getTrialStatus(context, accountId)
                        cancelFeedbackMessage = "Debit order cancelled. No future monthly charges will be processed."
                        onSubscriptionCancelled()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralWarning, contentColor = TextWhite),
                    modifier = Modifier.testTag("btn_confirm_cancel_subscription")
                ) {
                    Text("Yes, Cancel Debit Order", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }) {
                    Text("Keep Subscription", color = LilacLight)
                }
            }
        )
    }

    if (isPaymentErrorState) {
        PaymentDeclinedErrorPage(
            provider = selectedProvider,
            reason = errorMessage,
            amountDue = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
            isLocked = isLocked,
            userEmail = userEmail,
            onRetryPayFast = {
                launchPayment(
                    url = PaymentConfig.PAYFAST_PAY_LINK,
                    provider = "PayFast South Africa (ZAR)",
                    priceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
                )
            },
            onTryPayPal = {
                launchPayment(
                    url = PaymentConfig.PAYPAL_PAY_LINK,
                    provider = "PayPal",
                    priceLabel = "${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT} (${PaymentConfig.PAYPAL_PLAN_AMOUNT})"
                )
            },
            onReturnToPaymentPage = {
                isPaymentErrorState = false
            },
            onSignOut = if (isLocked) onSignOut else null,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isLocked -> CoralWarning.copy(alpha = 0.2f)
                        subscriptionState.isPaidActive -> NeonEmerald.copy(alpha = 0.2f)
                        else -> LilacAccent.copy(alpha = 0.2f)
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = when {
                                isLocked -> CoralWarning
                                subscriptionState.isPaidActive -> NeonEmerald
                                else -> LilacPrimary
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isLocked) "Payment Required" else "Habit Life PRO Payment",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isLocked) CoralWarning else TextWhite
                    )
                    Text(
                        text = when {
                            lockReason == AppLockReason.MONTHLY_PAYMENT_OVERDUE ->
                                "Monthly R20 Payment Overdue • Unlock to Continue"
                            isLocked ->
                                "Payment Required Before Exploring App Pages"
                            else ->
                                "R20 / month (ZAR) • 7-Day Trial & Debit Order"
                        },
                        fontSize = 11.sp,
                        color = TextMutedLavender
                    )
                }
            }

            if (onDismiss != null && !isLocked) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_close_payment_page")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close payment page",
                        tint = TextMutedLavender
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isLocked) {
            val bannerTitle = when (lockReason) {
                AppLockReason.MONTHLY_PAYMENT_OVERDUE -> "Monthly Subscription Payment Due"
                AppLockReason.PAYMENT_DECLINED -> "Payment Declined — Account Locked"
                else -> "App Locked on Day 7 Until Payment"
            }
            val bannerBody = when (lockReason) {
                AppLockReason.MONTHLY_PAYMENT_OVERDUE ->
                    "Your R20/month subscription payment was due and has not been paid. You cannot explore any pages in Habit Life until your payment is completed below."
                AppLockReason.PAYMENT_DECLINED ->
                    "Your last payment attempt declined (${subscriptionState.declinedReason.ifBlank { "bank authorization failed" }}). Complete payment below to restore access."
                else ->
                    "Your 7-day automatic free trial has ended. Complete your monthly subscription payment (R20/month in South African Rands) below to explore the app."
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoralWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoralWarning.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day7_lock_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = CoralWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bannerTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarning
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bannerBody,
                        fontSize = 12.sp,
                        color = TextWhite,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 7-Day Trial & Subscription Countdown Tracker
        TrialCountdownCard(
            trialStatus = trialStatus,
            subscriptionState = subscriptionState,
            onOpenSubscription = {
                launchPayment(
                    PaymentConfig.PAYFAST_PAY_LINK,
                    "PayFast South Africa (ZAR)",
                    PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
                )
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // South African Rand (R20/month) Plan Banner — NEVER displays PayPal Client ID
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = TwilightSurfaceElevated,
            border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("south_africa_r20_plan_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "South Africa All-Access Plan",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlowSky
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Every feature unlocked for South Africans",
                            fontSize = 11.sp,
                            color = TextMutedLavender
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val features = listOf(
                    "All Habits, Underload Taper & Calendar Sync",
                    "Strict Adult Content Filter & App Blocker Shield",
                    "Marlatt Urge Surfing, Timer & Analytics",
                    "Mike AI Assistant & Audio-to-Text Transcription",
                    "Unlimited Accountability Circle & Cloud Sync"
                )
                features.forEach { feat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = feat, fontSize = 11.sp, color = TextWhite)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = LilacPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Private encrypted checkout • Cancel debit order anytime",
                        fontSize = 10.sp,
                        color = TextMutedLavender
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Automatic PayFast & PayPal Payment Tracking Status Banner (no manual confirmation buttons)
        if (!subscriptionState.isPaidActive) {
            val noticeToShow = checkoutNotice ?: if (subscriptionState.lastPaymentStatus == "INCOMPLETE") {
                subscriptionState.lastVerificationSource
            } else {
                null
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (noticeToShow != null) Color(0xFF280B14) else TwilightSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (noticeToShow != null) CoralWarning.copy(alpha = 0.45f) else NeonEmerald.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_payment_tracker_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (noticeToShow != null) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (noticeToShow != null) CoralWarning else NeonEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (noticeToShow != null) "Payment Not Yet Verified" else "Automatic Payment Tracking Active",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (noticeToShow != null) CoralWarning else NeonEmerald
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = noticeToShow
                                ?: "PayFast and PayPal transactions are tracked and verified automatically by Habit Life as soon as checkout succeeds or declines.",
                            fontSize = 11.sp,
                            color = TextMutedLavender,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Choose Payment Method:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextWhite
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 1. Primary South African Rand Subscription (PayFast R20/month)
            Button(
                onClick = {
                    launchPayment(
                        url = PaymentConfig.PAYFAST_PAY_LINK,
                        provider = "PayFast South Africa (ZAR)",
                        priceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("payfast_payment_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White
                )
            ) {
                Icon(imageVector = Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pay R20 / month • PayFast (Card, EFT & Debit Order)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. PayPal International Checkout (Client ID kept private in BuildConfig)
            Button(
                onClick = {
                    launchPayment(
                        url = PaymentConfig.PAYPAL_PAY_LINK,
                        provider = "PayPal",
                        priceLabel = "${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT} (${PaymentConfig.PAYPAL_PLAN_AMOUNT})"
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("paypal_payment_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF003087),
                    contentColor = Color.White
                )
            ) {
                Icon(imageVector = Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Subscribe with PayPal (${PaymentConfig.PAYPAL_PLAN_AMOUNT})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // ==========================================================
        // SUBSCRIPTION & DEBIT ORDER MANAGEMENT / CANCELLATION CARD
        // ==========================================================
        HorizontalDivider(color = TwilightBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TwilightSurfaceElevated,
            border = BorderStroke(
                1.dp,
                when {
                    subscriptionState.isDebitOrderActive -> NeonEmerald.copy(alpha = 0.4f)
                    subscriptionState.isCancelled -> CoralWarning.copy(alpha = 0.4f)
                    else -> TwilightBorder
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("debit_order_management_card")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Debit Order & Subscription Control",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        subscriptionState.isDebitOrderActive ->
                            "Active ${subscriptionState.monthlyPriceLabel} mandate via ${subscriptionState.provider} (Ref: ${subscriptionState.mandateReference})."
                        subscriptionState.isPaymentOverdue ->
                            "Monthly R20 subscription payment is overdue. Complete payment above to unlock all app pages."
                        subscriptionState.isCancelled ->
                            "Debit order cancelled. No recurring monthly payments will be deducted."
                        else ->
                            "No active debit order on this account (${userEmail.ifBlank { "current profile" }})."
                    },
                    fontSize = 11.sp,
                    color = when {
                        subscriptionState.isDebitOrderActive -> NeonEmerald
                        subscriptionState.isPaymentOverdue -> CoralWarning
                        else -> TextMutedLavender
                    },
                    lineHeight = 16.sp
                )

                if (cancelFeedbackMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = cancelFeedbackMessage.orEmpty(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CoralWarning
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showCancelConfirmDialog = true },
                    enabled = subscriptionState.isPaidActive || subscriptionState.isDebitOrderActive,
                    border = BorderStroke(
                        1.dp,
                        if (subscriptionState.isPaidActive || subscriptionState.isDebitOrderActive) CoralWarning else TwilightBorder
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_cancel_subscription")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (subscriptionState.isPaidActive || subscriptionState.isDebitOrderActive) CoralWarning else TextMutedLavender,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (subscriptionState.isPaidActive || subscriptionState.isDebitOrderActive) {
                            "Cancel Subscription (Stop Debit Order)"
                        } else {
                            "Cancel Subscription (No Active Debit Order)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscriptionState.isPaidActive || subscriptionState.isDebitOrderActive) CoralWarning else TextMutedLavender
                    )
                }
            }
        }

        if (isLocked && onSignOut != null) {
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onSignOut,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .testTag("btn_locked_payment_sign_out")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = TextMutedLavender,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sign Out / Switch Account",
                    fontSize = 12.sp,
                    color = TextMutedLavender,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
