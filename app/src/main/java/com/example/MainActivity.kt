package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.auth.AuthResult
import com.example.auth.AuthSessionManager
import com.example.auth.FirebaseAuthService
import com.google.firebase.auth.FirebaseAuth
import com.example.data.model.HabitCategory
import com.example.payment.PaymentConfig
import com.example.payment.PaymentTracker
import com.example.payment.PaymentVerificationOutcome
import com.example.subscription.AppLockReason
import com.example.subscription.SubscriptionState
import com.example.subscription.TrialManager
import com.example.subscription.TrialStatus
import com.example.update.AppUpdateService
import com.example.update.AppUpdateStatus
import com.example.ui.components.AddEditHabitDialog
import com.example.ui.components.AiAssistantQuickDialog
import com.example.ui.components.AuthModalDialog
import com.example.ui.components.EmergencySosDialog
import com.example.ui.components.ManagePaymentsDialog
import com.example.ui.components.MovingCloudAiAssistantButton
import com.example.ui.components.PaymentPageScreen
import com.example.ui.components.SubscriptionDialog
import com.example.ui.components.UrgeSurfingDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CategoriesLandingScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.FitnessLandingScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.LifeLandingScreen
import com.example.ui.screens.LifeRemindersLandingScreen
import com.example.ui.screens.OccupationLandingScreen
import com.example.ui.screens.ProductivityTimerScreen
import com.example.ui.screens.CreateAccountScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.RoutineSetupStep
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.screens.ScienceStoriesScreen
import com.example.ui.screens.ShieldBlockerScreen
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacContainer
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import com.example.ui.viewmodel.AscendViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AscendViewModel by viewModels()
    private var incomingPaymentUri by mutableStateOf<android.net.Uri?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val data = intent.data
        if (data != null && data.scheme == "habitlife" && data.host == "payment") {
            incomingPaymentUri = data
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val initialData = intent?.data
        if (initialData != null && initialData.scheme == "habitlife" && initialData.host == "payment") {
            incomingPaymentUri = initialData
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val context = LocalContext.current
            var showSubscriptionDialog by remember { mutableStateOf(false) }
            var showManagePaymentsDialog by remember { mutableStateOf(false) }
            var showAuthModal by remember { mutableStateOf(false) }
            var showCreateAccountScreen by remember { mutableStateOf(false) }
            var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
            var showAiAssistantDialog by remember { mutableStateOf(false) }
            var trialStatus by remember {
                mutableStateOf(
                    TrialStatus(
                        isActive = false,
                        isExpired = false,
                        totalDays = TrialManager.TRIAL_DURATION_DAYS,
                        daysRemaining = TrialManager.TRIAL_DURATION_DAYS,
                        hoursRemaining = 0,
                        minutesRemaining = 0,
                        currentDayNumber = 0,
                        progressFraction = 0f,
                        formattedCountdown = "7 Days Free Trial",
                        startTimestamp = 0L,
                        expirationTimestamp = 0L
                    )
                )
            }
            var subscriptionState by remember { mutableStateOf(SubscriptionState()) }
            var isStartupReady by remember { mutableStateOf(false) }
            var isAuthenticated by remember { mutableStateOf(false) }
            var hasSkippedLogin by remember { mutableStateOf(false) }
            var loggedInUserUid by remember { mutableStateOf("") }
            var loggedInUserName by remember { mutableStateOf("Habit Explorer") }
            var loggedInUserEmail by remember { mutableStateOf("") }
            val activeAccountKey = loggedInUserUid.ifBlank { loggedInUserEmail }.ifBlank { null }

            val appContext = context.applicationContext

            // Request Notification permission on Android 13+
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* permission result handled */ }

            // Play In-App Updates consent flow launcher
            val updateFlowLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult()
            ) {
                viewModel.checkForAppUpdatesAsync()
            }

            // Keep auth state synchronized with Firebase Google Authentication
            DisposableEffect(isStartupReady) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    if (!isStartupReady) return@AuthStateListener
                    val fbUser = firebaseAuth.currentUser
                    if (fbUser != null) {
                        val resolvedEmail = fbUser.email?.trim().orEmpty()
                        val resolvedName = fbUser.displayName?.ifBlank { null }
                            ?: resolvedEmail.substringBefore("@").ifBlank { "Habit Explorer" }
                        loggedInUserUid = fbUser.uid
                        loggedInUserEmail = resolvedEmail
                        loggedInUserName = resolvedName
                        isAuthenticated = true
                    } else {
                        isAuthenticated = false
                        loggedInUserUid = ""
                        loggedInUserEmail = ""
                        loggedInUserName = "Habit Explorer"
                    }
                }
                FirebaseAuthService.auth.addAuthStateListener(listener)
                onDispose {
                    FirebaseAuthService.auth.removeAuthStateListener(listener)
                }
            }

            LaunchedEffect(Unit) {
                // Commit Frame 1 immediately so SurfaceSyncGroup(wmsSync-VRI[MainActivity]) completes cleanly
                withFrameNanos { }

                val startupData = withContext(Dispatchers.IO) {
                    var fbUser = FirebaseAuthService.currentUser
                    if (fbUser == null) {
                        val autoResult = FirebaseAuthService.attemptAutoSignIn(appContext)
                        if (autoResult is AuthResult.Success) {
                            fbUser = autoResult.user
                        }
                    }

                    val session = if (fbUser != null) {
                        val resolvedEmail = fbUser.email?.trim().orEmpty()
                        val resolvedName = fbUser.displayName?.ifBlank { null }
                            ?: resolvedEmail.substringBefore("@").ifBlank { "Habit Explorer" }
                        AuthSessionManager.saveLoginSession(
                            context = appContext,
                            uid = fbUser.uid,
                            email = resolvedEmail,
                            displayName = resolvedName,
                            authProvider = "google.com"
                        )
                        AuthSessionManager.getSavedLoginSession(appContext)
                    } else {
                        AuthSessionManager.clearActiveSession(appContext, wipeRememberedEmail = false)
                        AuthSessionManager.getSavedLoginSession(appContext)
                    }

                    val key = fbUser?.uid?.ifBlank { null }
                        ?: session.uid.ifBlank { session.email }.ifBlank { null }
                    val trial = if (fbUser != null) {
                        TrialManager.ensureTrialStarted(
                            context = appContext,
                            accountId = key,
                            accountCreationTimestampMs = fbUser.metadata?.creationTimestamp
                        )
                    } else {
                        TrialManager.getTrialStatus(appContext, accountId = key)
                    }
                    val sub = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                        context = appContext,
                        accountId = key,
                        userEmail = session.email
                    )
                    Triple(session, trial, sub)
                }

                val session = startupData.first
                val loadedTrial = startupData.second
                val loadedSub = startupData.third

                trialStatus = loadedTrial
                subscriptionState = loadedSub
                isAuthenticated = session.isLoggedIn && FirebaseAuthService.currentUser != null
                loggedInUserUid = session.uid
                loggedInUserEmail = session.email
                loggedInUserName = session.displayName.ifBlank { null }
                    ?: loggedInUserEmail.substringBefore("@").ifBlank { "Habit Explorer" }

                isStartupReady = true
                withFrameNanos { }
                withFrameNanos { }
                runCatching { reportFullyDrawn() }
            }

            // Automatically verify deep-link payment returns (habitlife://payment/...)
            LaunchedEffect(incomingPaymentUri, isStartupReady, activeAccountKey) {
                val uri = incomingPaymentUri ?: return@LaunchedEffect
                if (!isStartupReady) return@LaunchedEffect

                val urlStr = uri.toString()
                val provider = if (urlStr.contains("paypal", ignoreCase = true) ||
                    uri.getQueryParameter("token") != null
                ) {
                    "PayPal"
                } else {
                    "PayFast South Africa (ZAR)"
                }
                val priceLabel = if (provider == "PayPal") {
                    "${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT} (${PaymentConfig.PAYPAL_PLAN_AMOUNT})"
                } else {
                    PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
                }

                val (orderId, subId) = PaymentTracker.extractPayPalIds(urlStr)
                val outcome = if (provider == "PayPal" && (!orderId.isNullOrBlank() || !subId.isNullOrBlank())) {
                    val apiOutcome = PaymentTracker.verifyPayPalViaRestApi(
                        orderId = orderId,
                        subscriptionId = subId,
                        provider = provider,
                        priceLabel = priceLabel
                    )
                    if (apiOutcome !is PaymentVerificationOutcome.Pending) apiOutcome
                    else PaymentTracker.analyzeCheckoutUrl(provider = provider, url = urlStr, priceLabel = priceLabel)
                } else {
                    PaymentTracker.analyzeCheckoutUrl(provider = provider, url = urlStr, priceLabel = priceLabel)
                }

                when (outcome) {
                    is PaymentVerificationOutcome.Succeeded -> {
                        subscriptionState = TrialManager.setPaidSubscriptionActive(
                            context = appContext,
                            active = true,
                            provider = outcome.provider,
                            monthlyPriceLabel = outcome.priceLabel,
                            accountId = activeAccountKey,
                            transactionId = outcome.transactionId,
                            verificationSource = outcome.source
                        )
                        trialStatus = TrialManager.getTrialStatus(appContext, activeAccountKey)
                    }
                    is PaymentVerificationOutcome.Failed -> {
                        subscriptionState = TrialManager.recordPaymentDeclined(
                            context = appContext,
                            accountId = activeAccountKey,
                            reason = outcome.reason,
                            provider = outcome.provider,
                            transactionId = outcome.transactionId,
                            verificationSource = outcome.source
                        )
                    }
                    PaymentVerificationOutcome.Pending -> Unit
                }
                incomingPaymentUri = null
            }

            // Refresh trial & overdue monthly payment status when app resumes
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, isAuthenticated, isStartupReady, activeAccountKey) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME && isStartupReady && isAuthenticated) {
                        trialStatus = TrialManager.getTrialStatus(appContext, activeAccountKey)
                        subscriptionState = TrialManager.getSubscriptionState(appContext, activeAccountKey)
                        viewModel.checkForAppUpdatesAsync()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Continuously monitor the 7-day trial & monthly billing due date while signed in
            LaunchedEffect(isAuthenticated, isStartupReady, activeAccountKey, loggedInUserEmail) {
                if (isStartupReady && isAuthenticated) {
                    val syncedSub = withContext(Dispatchers.IO) {
                        TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                            context = appContext,
                            accountId = activeAccountKey,
                            userEmail = loggedInUserEmail
                        )
                    }
                    subscriptionState = syncedSub
                    trialStatus = withContext(Dispatchers.IO) {
                        TrialManager.getTrialStatus(appContext, activeAccountKey)
                    }
                    while (true) {
                        delay(30_000L)
                        val updatedTrial = withContext(Dispatchers.IO) {
                            TrialManager.getTrialStatus(appContext, activeAccountKey)
                        }
                        val updatedSub = withContext(Dispatchers.IO) {
                            TrialManager.getSubscriptionState(appContext, activeAccountKey)
                        }
                        trialStatus = updatedTrial
                        subscriptionState = updatedSub
                    }
                }
            }

            LaunchedEffect(isAuthenticated, isStartupReady) {
                if (isStartupReady && isAuthenticated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withFrameNanos { }
                    delay(1800L)
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            MyApplicationTheme(darkTheme = uiState.isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TwilightDark
                ) {
                    if (!isStartupReady) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(TwilightDark)
                        )
                    } else if (!isAuthenticated) {
                        if (showCreateAccountScreen) {
                            CreateAccountScreen(
                                viewModel = viewModel,
                                onBack = { showCreateAccountScreen = false },
                                onNavigateToLogin = { showCreateAccountScreen = false },
                                onAccountCreated = { name, email ->
                                    val user = FirebaseAuthService.currentUser
                                    val uid = user?.uid.orEmpty()
                                    val creationMs = user?.metadata?.creationTimestamp
                                    val key = uid.ifBlank { email }.ifBlank { null }
                                    loggedInUserUid = uid
                                    loggedInUserName = name
                                    loggedInUserEmail = email
                                    isAuthenticated = true
                                    trialStatus = TrialManager.start7DayTrial(context, key, creationMs)
                                    subscriptionState = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                                        context = context,
                                        accountId = key,
                                        userEmail = email
                                    )
                                    showCreateAccountScreen = false
                                    viewModel.setNavigationIndex(0)
                                }
                            )
                        } else {
                            LoginScreen(
                                onLoginSuccess = { name, email ->
                                    val user = FirebaseAuthService.currentUser
                                    val uid = user?.uid.orEmpty()
                                    val creationMs = user?.metadata?.creationTimestamp
                                    val key = uid.ifBlank { email }.ifBlank { null }
                                    loggedInUserUid = uid
                                    loggedInUserName = name
                                    loggedInUserEmail = email
                                    isAuthenticated = true
                                    trialStatus = TrialManager.ensureTrialStarted(context, key, creationMs)
                                    subscriptionState = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                                        context = context,
                                        accountId = key,
                                        userEmail = email
                                    )
                                    viewModel.setNavigationIndex(0)
                                },
                                onNavigateToCreateAccount = {
                                    showCreateAccountScreen = true
                                }
                            )
                        }
                    } else if (
                        !subscriptionState.isPaidActive &&
                        (trialStatus.isExpired || subscriptionState.isPaymentOverdue)
                    ) {
                        val lockReason = when {
                            subscriptionState.isLastPaymentDeclined -> AppLockReason.PAYMENT_DECLINED
                            subscriptionState.isPaymentOverdue -> AppLockReason.MONTHLY_PAYMENT_OVERDUE
                            else -> AppLockReason.TRIAL_DAY_7_EXPIRED
                        }
                        // User cannot explore any other pages until payment is completed on the Payment Page.
                        PaymentPageScreen(
                            isLocked = true,
                            lockReason = lockReason,
                            accountId = activeAccountKey,
                            userEmail = loggedInUserEmail,
                            trialStatus = trialStatus,
                            subscriptionState = subscriptionState,
                            onDismiss = null,
                            onPaymentSuccess = { _, _ ->
                                subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                            },
                            onPaymentDeclined = { _, _ ->
                                subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                            },
                            onSubscriptionCancelled = {
                                subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                            },
                            onSignOut = {
                                lifecycleScope.launch {
                                    FirebaseAuthService.signOut(context)
                                    isAuthenticated = false
                                    loggedInUserUid = ""
                                    loggedInUserEmail = ""
                                    loggedInUserName = "Habit Explorer"
                                    showSubscriptionDialog = false
                                }
                            }
                        )
                    } else {
                        var activeSetupStep by remember { mutableStateOf(RoutineSetupStep.NONE) }

                        when (activeSetupStep) {
                            RoutineSetupStep.CATEGORIES -> {
                                CategoriesLandingScreen(
                                    initialSelected = uiState.selectedSetupCategories,
                                    onBack = { activeSetupStep = RoutineSetupStep.NONE },
                                    onContinueToOccupation = { selectedCategories ->
                                        viewModel.saveSetupCategories(selectedCategories)
                                        activeSetupStep = RoutineSetupStep.OCCUPATION
                                    }
                                )
                            }
                            RoutineSetupStep.OCCUPATION -> {
                                OccupationLandingScreen(
                                    initialOccupation = uiState.selectedOccupation,
                                    onBack = { activeSetupStep = RoutineSetupStep.CATEGORIES },
                                    onContinueToFitness = { occupation ->
                                        viewModel.saveOccupationAndAddSignalTask(occupation)
                                        activeSetupStep = RoutineSetupStep.FITNESS
                                    }
                                )
                            }
                            RoutineSetupStep.FITNESS -> {
                                FitnessLandingScreen(
                                    onBack = { activeSetupStep = RoutineSetupStep.OCCUPATION },
                                    onContinueToLifeReminders = { fitnessItems ->
                                        viewModel.saveRoutineItems(
                                            titles = fitnessItems,
                                            category = HabitCategory.FITNESS,
                                            descriptionTag = "Fitness routine task",
                                            defaultReminderTime = "07:30"
                                        )
                                        activeSetupStep = RoutineSetupStep.LIFE_REMINDERS
                                    }
                                )
                            }
                            RoutineSetupStep.LIFE_REMINDERS -> {
                                LifeRemindersLandingScreen(
                                    onBack = { activeSetupStep = RoutineSetupStep.FITNESS },
                                    onCompleteToLifeHub = { reminderItems ->
                                        viewModel.saveRoutineItems(
                                            titles = reminderItems,
                                            category = HabitCategory.HEALTH,
                                            descriptionTag = "Daily life reminder",
                                            defaultReminderTime = "08:00"
                                        )
                                        activeSetupStep = RoutineSetupStep.LIFE_HUB
                                    }
                                )
                            }
                            RoutineSetupStep.LIFE_HUB -> {
                                LifeLandingScreen(
                                    onBack = { activeSetupStep = RoutineSetupStep.LIFE_REMINDERS },
                                    onFinishToHome = { lifeHubItems ->
                                        viewModel.saveRoutineItems(
                                            titles = lifeHubItems,
                                            category = HabitCategory.MINDFULNESS,
                                            descriptionTag = "Life organizer task",
                                            defaultReminderTime = "12:00"
                                        )
                                        activeSetupStep = RoutineSetupStep.NONE
                                        viewModel.setNavigationIndex(0)
                                    }
                                )
                            }
                            RoutineSetupStep.NONE -> {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            // Top Utility Bar with Real Account Status & Subscription Trial
                            Surface(
                                color = TwilightDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 7-Day Free Trial / R20 PRO Countdown Tracker Chip
                                    val isPaid = subscriptionState.isPaidActive
                                    val isTrialActive = trialStatus.isActive && !isPaid
                                    val isTrialExpired = trialStatus.isExpired && !isPaid
                                    Button(
                                        onClick = { showSubscriptionDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPaid || isTrialActive) NeonEmerald.copy(alpha = 0.15f)
                                            else if (isTrialExpired) CoralWarning.copy(alpha = 0.15f)
                                            else LilacAccent,
                                            contentColor = if (isPaid || isTrialActive) NeonEmerald
                                            else if (isTrialExpired) CoralWarning
                                            else TextWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("subscription_trigger_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isPaid || isTrialActive) Icons.Default.WorkspacePremium
                                            else Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = when {
                                                isPaid -> "PRO • R20/mo"
                                                isTrialActive -> "Day ${trialStatus.currentDayNumber}/7 • ${trialStatus.formattedCountdown}"
                                                isTrialExpired -> "Day 7 • Pay R20/mo"
                                                else -> "7-Day Free Trial"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Account Profile / Login & Signup Trigger
                                    Surface(
                                        onClick = {
                                            if (!isAuthenticated) {
                                                hasSkippedLogin = false
                                            } else {
                                                showAuthModal = true
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = TwilightSurfaceElevated,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, TwilightBorder),
                                        modifier = Modifier.testTag("user_account_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountCircle,
                                                contentDescription = null,
                                                tint = if (isAuthenticated) NeonEmerald else LilacPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isAuthenticated) loggedInUserName else "Sign In / Sign Up",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isAuthenticated) TextWhite else LilacLight
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            AscendBottomNavigation(
                                selectedIndex = uiState.selectedNavigationIndex,
                                onSelect = { viewModel.setNavigationIndex(it) }
                            )
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (uiState.selectedNavigationIndex) {
                                0 -> HabitsScreen(
                                    viewModel = viewModel,
                                    uiState = uiState,
                                    paddingValues = paddingValues,
                                    loggedInUserName = loggedInUserName,
                                    loggedInUserEmail = loggedInUserEmail,
                                    onOpenAuthModal = { showAuthModal = true },
                                    onOpenCategoriesSetup = { activeSetupStep = RoutineSetupStep.CATEGORIES },
                                    onOpenSubscription = { showSubscriptionDialog = true }
                                )
                                1 -> ProductivityTimerScreen(
                                    paddingValues = paddingValues,
                                    timeLogs = uiState.timeActivityLogs,
                                    onLogTimeCategory = { category, durationSeconds ->
                                        viewModel.logTimeActivity(category, durationSeconds)
                                    },
                                    onDeleteTimeLog = { logId ->
                                        viewModel.deleteTimeActivityLog(logId)
                                    },
                                    onSessionCompleted = { mins ->
                                        if (mins > 0) {
                                            viewModel.logTimeActivity(
                                                category = com.example.data.local.TimeLogCategory.PRODUCTIVE,
                                                durationSeconds = mins * 60,
                                                note = "Completed timer session"
                                            )
                                        }
                                    }
                                )
                                2 -> AnalyticsScreen(
                                    uiState = uiState,
                                    paddingValues = paddingValues,
                                    onToggleHabitForDate = { habit, date ->
                                        viewModel.toggleHabitForDate(habit, date)
                                    }
                                )
                                3 -> ShieldBlockerScreen(viewModel = viewModel, uiState = uiState, paddingValues = paddingValues)
                                4 -> CommunityScreen(viewModel = viewModel, uiState = uiState, paddingValues = paddingValues)
                            }

                            // Floating Moving Cloud AI Assistant Icon in Bottom-Left Corner
                            MovingCloudAiAssistantButton(
                                onClick = { showAiAssistantDialog = true },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(paddingValues)
                                    .padding(start = 16.dp, bottom = 16.dp)
                            )
                        }

                        // Urge Surfing Interactive Dialog
                        if (uiState.isUrgeSurferOpen) {
                            UrgeSurfingDialog(
                                onDismiss = { viewModel.openUrgeSurfer(false) },
                                onCompleteSurfing = { category, title, before, after, duration, technique, notes ->
                                    viewModel.recordUrgeSurfing(category, title, before, after, duration, technique, notes)
                                }
                            )
                        }

                        // Emergency SOS Dialog
                        if (uiState.isEmergencySosOpen) {
                            EmergencySosDialog(
                                onDismiss = { viewModel.openEmergencySos(false) },
                                onActivateLockout = { mins -> viewModel.startFocusLockout(mins) },
                                onLaunchSurfer = { viewModel.openUrgeSurfer(true) }
                            )
                        }

                        // Add/Edit Habit Dialog
                        if (uiState.isAddHabitOpen) {
                            AddEditHabitDialog(
                                initialHabit = uiState.editingHabit,
                                onDismiss = { viewModel.openAddHabit(false) },
                                onSave = { title, desc, type, cat, time, allowance, unit, rep, cue ->
                                    viewModel.saveHabit(title, desc, type, cat, time, allowance, unit, rep, cue)
                                }
                            )
                        }

                        // PayFast (R20/month) & PayPal Payment Dialog
                        if (showSubscriptionDialog) {
                            SubscriptionDialog(
                                accountId = activeAccountKey,
                                userEmail = loggedInUserEmail,
                                trialStatus = trialStatus,
                                subscriptionState = subscriptionState,
                                onDismiss = { showSubscriptionDialog = false },
                                onPaymentSuccess = { _, _ ->
                                    subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                    trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                                },
                                onPaymentDeclined = { _, _ ->
                                    subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                    trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                                },
                                onSubscriptionCancelled = {
                                    subscriptionState = TrialManager.getSubscriptionState(context, activeAccountKey)
                                    trialStatus = TrialManager.getTrialStatus(context, activeAccountKey)
                                }
                            )
                        }

                        // Auth Modal Dialog: Google Account Session & Profile
                        if (showAuthModal) {
                            AuthModalDialog(
                                subscriptionState = subscriptionState,
                                appUpdateStatus = uiState.appUpdateStatus,
                                onDismiss = { showAuthModal = false },
                                onLoginSuccess = { name, email, method ->
                                    loggedInUserName = name
                                    loggedInUserEmail = email
                                    if (email.isBlank() || name == "Guest" || method == "Signed Out" || method == "Account Deleted") {
                                        isAuthenticated = false
                                        hasSkippedLogin = false
                                        loggedInUserUid = ""
                                    } else {
                                        val uid = FirebaseAuthService.currentUser?.uid.orEmpty()
                                        loggedInUserUid = uid
                                        isAuthenticated = true
                                    }
                                    val key = loggedInUserUid.ifBlank { email }.ifBlank { null }
                                    trialStatus = TrialManager.getTrialStatus(context, key)
                                    subscriptionState = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                                        context = context,
                                        accountId = key,
                                        userEmail = email
                                    )
                                    showAuthModal = false
                                },
                                onOpenCreateAccount = {
                                    showAuthModal = false
                                    showCreateAccountScreen = true
                                },
                                onOpenManagePayments = {
                                    showAuthModal = false
                                    showManagePaymentsDialog = true
                                },
                                onCheckForUpdates = {
                                    viewModel.checkForAppUpdatesAsync()
                                },
                                onInstallUpdate = {
                                    when (uiState.appUpdateStatus) {
                                        is AppUpdateStatus.ReadyToInstall -> viewModel.completeAppUpdateAsync()
                                        is AppUpdateStatus.UpdateAvailable -> {
                                            lifecycleScope.launch {
                                                AppUpdateService.launchPlayUpdateFlowAsync(appContext, updateFlowLauncher)
                                            }
                                        }
                                        else -> viewModel.checkForAppUpdatesAsync()
                                    }
                                }
                            )
                        }

                        // Manage Payments Dialog opened from Profile Account Page
                        if (showManagePaymentsDialog) {
                            ManagePaymentsDialog(
                                accountId = activeAccountKey,
                                userEmail = loggedInUserEmail,
                                trialStatus = trialStatus,
                                subscriptionState = subscriptionState,
                                onDismiss = { showManagePaymentsDialog = false },
                                onOpenSubscriptionOptions = {
                                    showManagePaymentsDialog = false
                                    showSubscriptionDialog = true
                                }
                            )
                        }

                        // Dedicated Create Account Screen
                        if (showCreateAccountScreen) {
                            CreateAccountScreen(
                                viewModel = viewModel,
                                onBack = { showCreateAccountScreen = false },
                                onNavigateToLogin = {
                                    showCreateAccountScreen = false
                                    showAuthModal = true
                                },
                                onAccountCreated = { name, email ->
                                    val user = FirebaseAuthService.currentUser
                                    val uid = user?.uid.orEmpty()
                                    val creationMs = user?.metadata?.creationTimestamp
                                    val key = uid.ifBlank { email }.ifBlank { null }
                                    loggedInUserUid = uid
                                    loggedInUserName = name
                                    loggedInUserEmail = email
                                    isAuthenticated = true
                                    trialStatus = TrialManager.start7DayTrial(context, key, creationMs)
                                    subscriptionState = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
                                        context = context,
                                        accountId = key,
                                        userEmail = email
                                    )
                                    showCreateAccountScreen = false
                                    viewModel.setNavigationIndex(0)
                                }
                            )
                        }

                        if (showPrivacyPolicyDialog) {
                            PrivacyPolicyDialog(
                                onDismiss = { showPrivacyPolicyDialog = false }
                            )
                        }

                        if (showAiAssistantDialog) {
                            AiAssistantQuickDialog(
                                uiState = uiState,
                                onDismiss = { showAiAssistantDialog = false },
                                onOpenTimerCoach = { viewModel.setNavigationIndex(1) },
                                onOpenUrgeSurfer = { viewModel.openUrgeSurfer(true) },
                                onToggleVoiceResponses = { enabled -> viewModel.setMikeVoiceResponsesEnabled(enabled) },
                                onStartLiveSpeech = { viewModel.startLiveSpeechWithMike(autoSendWhenFinished = true) },
                                onStopLiveSpeech = { viewModel.stopLiveSpeechWithMike() },
                                onStartRecording = { viewModel.startRecordingForTranscription() },
                                onStopRecordingAndTranscribe = { send -> viewModel.stopRecordingAndTranscribe(send) },
                                onCancelRecording = { viewModel.cancelAudioRecording() },
                                onTranscribeAudioUri = { uri, send -> viewModel.transcribeSelectedAudioUri(uri, send) },
                                onUpdateDraftInput = { draft -> viewModel.updateMikeDraftInput(draft) },
                                onSendAgentMessage = { prompt -> viewModel.sendMikeMessage(prompt) },
                                onSpeakText = { text -> viewModel.speakWithElevenLabs(text) },
                                onStopSpeaking = { viewModel.stopElevenLabsSpeech() },
                                onToggleProposedAction = { id -> viewModel.toggleProposedActionSelection(id) },
                                onUpdateProposedAction = { id, title, dateIso, time, mins ->
                                    viewModel.updateProposedAction(id, title, dateIso, time, mins)
                                },
                                onConfirmPendingPlan = { viewModel.confirmAndApplyPendingPlan() },
                                onDismissPendingPlan = { viewModel.dismissPendingPlan() },
                                onReadScheduleAloud = { viewModel.readScheduleAloud() },
                                onReadMealPlanAloud = { viewModel.readMealPlanAloud() },
                                onReadRemindersAloud = { viewModel.readRemindersAloud() },
                                onReadMotivationAloud = { viewModel.readMotivationAloud() },
                                onToggleScheduleBlock = { id -> viewModel.toggleScheduleBlockCompleted(id) },
                                onDeleteScheduleBlock = { id -> viewModel.deleteScheduleBlockById(id) }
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


/**
 * Bottom Navigation Dock styled to match reference screenshots:
 * Dark twilight capsule bar, active soft lilac pill indicator with dark icon/text.
 */
@Composable
fun AscendBottomNavigation(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        color = TwilightSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ascend_bottom_nav")
    ) {
        NavigationBar(
            containerColor = TwilightSurface,
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                Triple("Home", Icons.Default.Home, "nav_habits"),
                Triple("Timer", Icons.Default.Timer, "nav_timer"),
                Triple("Analytics", Icons.Default.BarChart, "nav_analytics"),
                Triple("Shield", Icons.Default.Shield, "nav_shield"),
                Triple("Circle", Icons.Default.Groups, "nav_community")
            )

            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    icon = {
                        Icon(imageVector = item.second, contentDescription = item.first)
                    },
                    label = {
                        Text(
                            text = item.first,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF170D36),
                        selectedTextColor = LilacPrimary,
                        indicatorColor = LilacPrimary,
                        unselectedIconColor = TextMutedLavender,
                        unselectedTextColor = TextMutedLavender
                    ),
                    modifier = Modifier.testTag(item.third)
                )
            }
        }
    }
}
