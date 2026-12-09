package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthSessionManager
import com.example.payment.PaymentConfig
import com.example.subscription.TrialManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun verifyPaymentConfigurationDetailsWithoutPublicisingSecrets() {
    assertNotNull(PaymentConfig.PAYPAL_PAY_LINK)
    assertEquals("https://www.paypal.com/ncp/payment/BU46LSVZQ8BQJ", PaymentConfig.PAYPAL_PAY_LINK)
    assertEquals("R20 / month", PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT)
    assertEquals("20.00", PaymentConfig.SOUTH_AFRICA_PLAN_PRICE)
    assertEquals("ZAR", PaymentConfig.SOUTH_AFRICA_PLAN_CURRENCY)
    assertNotNull(PaymentConfig.payPalClientId)
    assertNotNull(PaymentConfig.payPalSecretKey)
    assertEquals(
      PaymentConfig.payPalClientId.isNotBlank() && !PaymentConfig.payPalClientId.startsWith("MY_PAYPAL_"),
      PaymentConfig.isPayPalConfigured()
    )
  }

  @Test
  fun verify7DayInvoluntaryTrialLockAndDebitOrderCancellation() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val accountId = "user_za_test_001"
    val signupTime = 1_760_000_000_000L

    // Trial starts automatically and involuntarily on sign-up
    val day1Status = TrialManager.start7DayTrial(
      context = context,
      accountId = accountId,
      accountCreationTimestampMs = signupTime,
      nowMillis = signupTime
    )
    assertTrue(day1Status.isActive)
    assertFalse(day1Status.isExpired)
    assertEquals(1, day1Status.currentDayNumber)
    assertEquals(7, day1Status.totalDays)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, accountId, signupTime))

    // Later attempts cannot reset or extend the original start timestamp
    val attemptReset = TrialManager.ensureTrialStarted(
      context = context,
      accountId = accountId,
      nowMillis = signupTime + (4L * TrialManager.MILLIS_PER_DAY)
    )
    assertEquals(signupTime, attemptReset.startTimestamp)
    assertEquals(5, attemptReset.currentDayNumber)

    // Still accessible before 7th day completes
    val day6Now = signupTime + (6L * TrialManager.MILLIS_PER_DAY)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, accountId, day6Now))

    // On the 7th day (7 days after sign-up), user is locked exclusively to the Payment Page
    val day7LockedNow = signupTime + (7L * TrialManager.MILLIS_PER_DAY)
    val lockedStatus = TrialManager.getTrialStatus(context, accountId, day7LockedNow)
    assertTrue(lockedStatus.isExpired)
    assertFalse(lockedStatus.isActive)
    assertFalse(TrialManager.hasProAccess(context, accountId, day7LockedNow))
    assertTrue(TrialManager.isAppLockedToPaymentPage(context, accountId, day7LockedNow))

    // Completing payment (R20 / month) unlocks all pages and activates debit order
    val activeSub = TrialManager.setPaidSubscriptionActive(
      context = context,
      active = true,
      provider = "PayFast South Africa (ZAR)",
      monthlyPriceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
      accountId = accountId,
      nowMillis = day7LockedNow
    )
    assertTrue(activeSub.isPaidActive)
    assertTrue(activeSub.isDebitOrderActive)
    assertFalse(activeSub.isCancelled)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, accountId, day7LockedNow))
    assertTrue(TrialManager.hasProAccess(context, accountId, day7LockedNow))

    // Paying R20 / month on Day 7 unlocks access and schedules next due date in 30 days
    val renewedSub = TrialManager.setPaidSubscriptionActive(
      context = context,
      active = true,
      provider = "PayFast South Africa (ZAR)",
      monthlyPriceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
      accountId = accountId,
      nowMillis = day7LockedNow
    )
    assertTrue(renewedSub.isPaidActive)
    assertFalse(renewedSub.isPaymentOverdue)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, accountId, day7LockedNow))

    // When the 30-day due date arrives without payment, user is locked from exploring app pages
    val dueDateNow = day7LockedNow + TrialManager.BILLING_CYCLE_MILLIS
    val overdueState = TrialManager.getSubscriptionState(context, accountId, dueDateNow)
    assertTrue(overdueState.isPaymentOverdue)
    assertFalse(overdueState.isPaidActive)
    assertTrue(TrialManager.isAppLockedToPaymentPage(context, accountId, dueDateNow))
    assertEquals(
      com.example.subscription.AppLockReason.MONTHLY_PAYMENT_OVERDUE,
      TrialManager.getAppLockReason(context, accountId, dueDateNow)
    )

    // Declined payment keeps app locked with PAYMENT_DECLINED lock reason until payment succeeds
    val declinedState = TrialManager.recordPaymentDeclined(
      context = context,
      accountId = accountId,
      reason = "Insufficient funds on bank card",
      provider = "PayFast South Africa (ZAR)",
      nowMillis = dueDateNow + 1000L
    )
    assertTrue(declinedState.isLastPaymentDeclined)
    assertFalse(declinedState.isPaidActive)
    assertEquals(
      com.example.subscription.AppLockReason.PAYMENT_DECLINED,
      TrialManager.getAppLockReason(context, accountId, dueDateNow + 1000L)
    )

    // Completing payment after decline unlocks all pages and clears declined error
    val recoveredSub = TrialManager.setPaidSubscriptionActive(
      context = context,
      active = true,
      provider = "PayFast South Africa (ZAR)",
      monthlyPriceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
      accountId = accountId,
      nowMillis = dueDateNow + 2000L
    )
    assertTrue(recoveredSub.isPaidActive)
    assertFalse(recoveredSub.isLastPaymentDeclined)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, accountId, dueDateNow + 2000L))

    // Cancelling subscription cancels the debit order immediately
    val cancelledSub = TrialManager.cancelSubscription(context, accountId, dueDateNow + 60_000L)
    assertFalse(cancelledSub.isPaidActive)
    assertFalse(cancelledSub.isDebitOrderActive)
    assertTrue(cancelledSub.isCancelled)
    assertTrue(TrialManager.isAppLockedToPaymentPage(context, accountId, dueDateNow + 60_000L))
  }

  @Test
  fun verifyLoginSessionPersistenceAndSignOutRetention() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    AuthSessionManager.saveLoginSession(
      context = context,
      uid = "uid_test_123",
      email = "alex@habitlife.app",
      displayName = "Alex",
      authProvider = "password"
    )

    val restored = AuthSessionManager.getSavedLoginSession(context)
    assertTrue(restored.isLoggedIn)
    assertEquals("uid_test_123", restored.uid)
    assertEquals("alex@habitlife.app", restored.email)
    assertEquals("Alex", restored.displayName)
    assertEquals("alex@habitlife.app", AuthSessionManager.getRememberedEmail(context))

    // Normal sign-out clears active session but remembers last email
    AuthSessionManager.clearActiveSession(context, wipeRememberedEmail = false)
    val afterSignOut = AuthSessionManager.getSavedLoginSession(context)
    assertFalse(afterSignOut.isLoggedIn)
    assertEquals("alex@habitlife.app", AuthSessionManager.getRememberedEmail(context))

    // Account deletion wipes everything including remembered email
    AuthSessionManager.clearActiveSession(context, wipeRememberedEmail = true)
    assertEquals("", AuthSessionManager.getRememberedEmail(context))
  }

  @Test
  fun verifyPayPalApiJsonParsingAndTrialTrackingPersistence() {
    val completedOutcome = com.example.payment.PaymentTracker.parsePayPalApiVerificationJson(
      jsonBody = """{"id":"8XY1234567890","status":"COMPLETED"}""",
      transactionId = "8XY1234567890"
    )
    assertTrue(completedOutcome is com.example.payment.PaymentVerificationOutcome.Succeeded)
    assertEquals(
      "8XY1234567890",
      (completedOutcome as com.example.payment.PaymentVerificationOutcome.Succeeded).transactionId
    )

    val declinedOutcome = com.example.payment.PaymentTracker.parsePayPalApiVerificationJson(
      jsonBody = """{"id":"8XY1234567890","status":"DECLINED"}""",
      transactionId = "8XY1234567890"
    )
    assertTrue(declinedOutcome is com.example.payment.PaymentVerificationOutcome.Failed)

    val pendingOutcome = com.example.payment.PaymentTracker.parsePayPalApiVerificationJson(
      jsonBody = """{"id":"8XY1234567890","status":"CREATED"}""",
      transactionId = "8XY1234567890"
    )
    assertTrue(pendingOutcome is com.example.payment.PaymentVerificationOutcome.Pending)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val accountId = "auto_track_test_002"
    val incomplete = TrialManager.recordCheckoutIncomplete(
      context = context,
      accountId = accountId,
      provider = "PayFast South Africa (ZAR)",
      reason = "Checkout closed early"
    )
    assertEquals("INCOMPLETE", incomplete.lastPaymentStatus)
    assertFalse(incomplete.isPaidActive)

    val verified = TrialManager.setPaidSubscriptionActive(
      context = context,
      active = true,
      provider = "PayPal",
      monthlyPriceLabel = PaymentConfig.PAYPAL_PLAN_AMOUNT,
      accountId = accountId,
      transactionId = "8XY1234567890",
      verificationSource = "PayPal REST API (COMPLETED)"
    )
    assertEquals("VERIFIED_PAID", verified.lastPaymentStatus)
    assertEquals("8XY1234567890", verified.lastTransactionId)
    assertEquals("PayPal REST API (COMPLETED)", verified.lastVerificationSource)
    assertTrue(verified.isPaidActive)
  }

  @Test
  fun verifyGoogleSignInResourcesConfigured() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val clientId = context.getString(R.string.default_web_client_id)
    val dbId = context.getString(R.string.firestore_database_id)
    assertTrue(clientId.isNotBlank())
    assertTrue(dbId.isNotBlank())
  }

  @Test
  fun verifyWebsiteBlocklistPersistenceAndRemovalUnlocksUrl() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val added = com.example.shield.WebsiteBlocklistManager.addBlockedWebsite(
      context,
      "https://www.youtube.com/shorts"
    )
    assertTrue(added.contains("youtube.com"))

    val persisted = com.example.shield.WebsiteBlocklistManager.getBlockedWebsites(context)
    assertEquals(listOf("youtube.com"), persisted)
    assertEquals(
      "youtube.com",
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://m.youtube.com/watch?v=abc",
        persisted
      )
    )

    // Still blocked until explicitly removed from the blocklist
    val afterRemoval = com.example.shield.WebsiteBlocklistManager.removeBlockedWebsite(
      context,
      "youtube.com"
    )
    assertFalse(afterRemoval.contains("youtube.com"))
    assertEquals(
      null,
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://m.youtube.com/watch?v=abc",
        afterRemoval
      )
    )
  }

  @Test
  fun verifyOwnerYesterdayPayFastPayment30DayLockWindow() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "uid_owner_qhawa_test"
    TrialManager.clearAccountTrialStateForDeletion(context, uid)

    val todayMillis = 1_765_270_000_000L
    val synced = TrialManager.syncOwnerYesterdayPayFastPaymentIfNeeded(
      context = context,
      accountId = uid,
      userEmail = TrialManager.OWNER_PAYFAST_VERIFIED_EMAIL,
      nowMillis = todayMillis
    )

    assertTrue(synced.isPaidActive)
    assertEquals("PayFast South Africa (ZAR)", synced.provider)
    assertEquals(PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT, synced.monthlyPriceLabel)
    assertEquals(todayMillis - TrialManager.MILLIS_PER_DAY, synced.startedTimestamp)
    assertEquals(29, TrialManager.getDaysUntilNextPayment(synced, todayMillis))
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, uid, todayMillis))

    // Day 29 from today (before 30 full days from yesterday's payment) must remain unlocked
    val day28AfterToday = todayMillis + (28L * TrialManager.MILLIS_PER_DAY)
    assertFalse(TrialManager.isAppLockedToPaymentPage(context, uid, day28AfterToday))

    // Once 30 days have elapsed since yesterday's payment, Payment Required shows up
    val thirtyDaysAfterYesterday = synced.startedTimestamp + TrialManager.BILLING_CYCLE_MILLIS
    assertTrue(TrialManager.isAppLockedToPaymentPage(context, uid, thirtyDaysAfterYesterday))

    val history = TrialManager.getPaymentHistory(context, uid)
    assertEquals(1, history.size)
    assertTrue(history.first().isSuccess)
    assertEquals("SUCCESS", history.first().statusLabel)
    assertEquals("R20 / month", history.first().amountLabel)
    assertEquals("PayFast South Africa (ZAR)", history.first().provider)
    assertEquals(todayMillis - TrialManager.MILLIS_PER_DAY, history.first().timestampMillis)
  }

  @Test
  fun verifyManagePaymentsHistoryLogsSuccessAndFailureTransactions() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val accountId = "history_test_account_01"
    TrialManager.clearAccountTrialStateForDeletion(context, accountId)

    val t1 = 1_765_000_000_000L
    TrialManager.recordPaymentDeclined(
      context = context,
      accountId = accountId,
      reason = "Card declined due to insufficient funds",
      provider = "PayFast South Africa (ZAR)",
      transactionId = "PF_FAIL_001",
      nowMillis = t1
    )

    val t2 = t1 + 60_000L
    TrialManager.setPaidSubscriptionActive(
      context = context,
      active = true,
      provider = "PayFast South Africa (ZAR)",
      monthlyPriceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
      accountId = accountId,
      transactionId = "PF_OK_002",
      verificationSource = "PayFast ITN Verified",
      nowMillis = t2
    )

    val history = TrialManager.getPaymentHistory(context, accountId)
    assertEquals(2, history.size)

    // Newest first: success then failure
    assertTrue(history[0].isSuccess)
    assertEquals("SUCCESS", history[0].statusLabel)
    assertEquals("PF_OK_002", history[0].transactionReference)

    assertFalse(history[1].isSuccess)
    assertEquals("FAILURE", history[1].statusLabel)
    assertEquals("PF_FAIL_001", history[1].transactionReference)
  }

  @Test
  fun verifyAsyncAppUpdateCheckerGracefulResolution() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val status = kotlinx.coroutines.runBlocking {
      com.example.update.AppUpdateService.checkForUpdatesAsync(
        context = context,
        timeoutMillis = 1_000L
      )
    }
    assertTrue(
      status is com.example.update.AppUpdateStatus.UpToDate ||
        status is com.example.update.AppUpdateStatus.UpdateAvailable ||
        status is com.example.update.AppUpdateStatus.ReadyToInstall
    )
  }

  @Test
  fun verifyFiveMinuteRepeatingReminderAndAlarmApiIntent() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val reminderManager = com.example.reminder.ReminderManager(context)
    val habitId = 4201L

    assertEquals(5 * 60 * 1000L, com.example.reminder.ReminderManager.FIVE_MINUTES_MILLIS)

    // Enable 5-min reminder for task
    val enabled = reminderManager.toggleFiveMinuteTaskReminder(habitId, "Finish Proposal")
    assertTrue(enabled)
    assertTrue(com.example.reminder.ReminderManager.isFiveMinuteReminderEnabled(context, habitId))
    assertEquals("Finish Proposal", com.example.reminder.ReminderManager.getFiveMinuteTaskTitle(context, habitId))

    // Marking done cancels 5-min repeating reminder
    reminderManager.cancelFiveMinuteTaskReminder(habitId)
    assertFalse(com.example.reminder.ReminderManager.isFiveMinuteReminderEnabled(context, habitId))

    // Verify AlarmClock API intent extras
    val alarmIntent = com.example.reminder.ReminderManager.buildSetAlarmIntent(
      hour24 = 14,
      minute = 35,
      message = "Focus Complete"
    )
    assertEquals(android.provider.AlarmClock.ACTION_SET_ALARM, alarmIntent.action)
    assertEquals(14, alarmIntent.getIntExtra(android.provider.AlarmClock.EXTRA_HOUR, -1))
    assertEquals(35, alarmIntent.getIntExtra(android.provider.AlarmClock.EXTRA_MINUTES, -1))
    assertEquals("Focus Complete", alarmIntent.getStringExtra(android.provider.AlarmClock.EXTRA_MESSAGE))
  }

  @Test
  fun verifyRememberItemsAndTimeActivityLoggingPersistence() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val addedItems = com.example.data.local.RememberItemsManager.addItem(context, "Bring charger")
    assertTrue(addedItems.any { it.text == "Bring charger" && !it.isDone })
    val itemId = addedItems.first { it.text == "Bring charger" }.id

    val toggled = com.example.data.local.RememberItemsManager.toggleItem(context, itemId)
    assertTrue(toggled.first { it.id == itemId }.isDone)

    val afterDelete = com.example.data.local.RememberItemsManager.deleteItem(context, itemId)
    assertFalse(afterDelete.any { it.id == itemId })

    com.example.data.local.TimeActivityLogManager.addLog(
      context,
      com.example.data.local.TimeLogCategory.PRODUCTIVE,
      1500
    )
    com.example.data.local.TimeActivityLogManager.addLog(
      context,
      com.example.data.local.TimeLogCategory.RELAX,
      600
    )
    com.example.data.local.TimeActivityLogManager.addLog(
      context,
      com.example.data.local.TimeLogCategory.IDLE,
      300
    )
    val allLogs = com.example.data.local.TimeActivityLogManager.addLog(
      context,
      com.example.data.local.TimeLogCategory.SLEEP,
      28800
    )
    val totals = com.example.data.local.TimeActivityLogManager.totalSecondsByCategory(allLogs)
    assertTrue((totals[com.example.data.local.TimeLogCategory.PRODUCTIVE] ?: 0) >= 1500)
    assertTrue((totals[com.example.data.local.TimeLogCategory.RELAX] ?: 0) >= 600)
    assertTrue((totals[com.example.data.local.TimeLogCategory.IDLE] ?: 0) >= 300)
    assertTrue((totals[com.example.data.local.TimeLogCategory.SLEEP] ?: 0) >= 28800)
  }
}
