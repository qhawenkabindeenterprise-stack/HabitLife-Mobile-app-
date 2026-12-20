package com.example

import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitType
import com.example.payment.PaymentConfig
import com.example.subscription.TrialManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun verifyHabitProgressiveUnderloadModel() {
    val badHabit = HabitEntity(
      title = "Taper Social Media",
      description = "Stage 2 reduction",
      type = HabitType.BAD,
      category = HabitCategory.SOCIAL_MEDIA,
      streak = 5,
      underloadStage = 2,
      currentDailyAllowance = 25,
      reductionPercent = 40
    )

    assertEquals(HabitType.BAD, badHabit.type)
    assertEquals(2, badHabit.underloadStage)
    assertEquals(25, badHabit.currentDailyAllowance)
    assertTrue(badHabit.streak > 0)
  }

  @Test
  fun verifyPaymentEndpoints() {
    assertEquals("https://www.paypal.com/ncp/payment/BU46LSVZQ8BQJ", PaymentConfig.PAYPAL_PAY_LINK)
    assertEquals(
      "https://payment.payfast.io/eng/process/payment/a5d39113-b766-4c36-bdca-fa752a706e20#cc",
      PaymentConfig.PAYFAST_PAY_LINK
    )
  }

  @Test
  fun verify7DayTrialAndSouthAfricaPricingConfiguration() {
    assertEquals(7, TrialManager.TRIAL_DURATION_DAYS)
    assertEquals("R20 / month", PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT)
    assertEquals("20.00", PaymentConfig.SOUTH_AFRICA_PLAN_PRICE)
    assertEquals("ZAR", PaymentConfig.SOUTH_AFRICA_PLAN_CURRENCY)
  }

  @Test
  fun verifyGoogleCalendarWeekBuilderUsesRealWeekAndMarksToday() {
    val sampleToday = java.time.LocalDate.of(2026, 11, 14) // Saturday
    val weekDays = com.example.calendar.GoogleCalendarSyncService.buildWeekDays(
      anchorDate = sampleToday,
      today = sampleToday,
      eventsByDate = emptyMap()
    )

    assertEquals(7, weekDays.size)
    assertEquals(java.time.LocalDate.of(2026, 11, 9), weekDays.first().date) // Monday
    assertEquals(java.time.LocalDate.of(2026, 11, 15), weekDays.last().date) // Sunday
    assertEquals(1, weekDays.count { it.isToday })
    assertEquals(14, weekDays.first { it.isToday }.dayNumber)
  }

  @Test
  fun verifyGoogleCalendarServerDateAndTimezoneSync() {
    val instant = com.example.calendar.GoogleCalendarSyncService.parseServerInstant(
      "Sat, 14 Nov 2026 23:30:00 GMT"
    )
    val jhbZone = com.example.calendar.GoogleCalendarSyncService.resolveZoneId("Africa/Johannesburg")
    val syncedDate = java.time.ZonedDateTime.ofInstant(instant, jhbZone).toLocalDate()

    assertEquals(java.time.LocalDate.of(2026, 11, 15), syncedDate)
  }

  @Test
  fun verifyRapidApiNsfwUrlExtractionAndResponseParsing() {
    assertEquals(
      "https://example.com",
      com.example.shield.PornContentFilterApi.extractInspectableUrl("example.com")
    )
    assertEquals(
      "https://www.test.org/page",
      com.example.shield.PornContentFilterApi.extractInspectableUrl("https://www.test.org/page")
    )
    assertEquals(
      null,
      com.example.shield.PornContentFilterApi.extractInspectableUrl("mindfulness meditation")
    )

    val blockedResponse = com.example.shield.RapidApiNsfwResponse(
      results = listOf(
        com.example.shield.RapidApiNsfwResultItem(
          name = "nsfw",
          status = com.example.shield.RapidApiNsfwStatus(success = true, code = 200),
          entities = listOf(
            com.example.shield.RapidApiNsfwEntity(
              classes = mapOf("nsfw" to 0.96, "sfw" to 0.04)
            )
          )
        )
      )
    )
    val parsedBlocked = com.example.shield.PornContentFilterApi.parseRapidApiNsfwResponse(
      targetLabel = "https://example.com/sample.jpg",
      response = blockedResponse
    )
    assertTrue(parsedBlocked.isBlocked)
    assertEquals("https://example.com/sample.jpg", parsedBlocked.matchedKeyword)
    assertTrue(parsedBlocked.category?.contains("96%") == true)

    val safeResponse = com.example.shield.RapidApiNsfwResponse(
      results = listOf(
        com.example.shield.RapidApiNsfwResultItem(
          name = "nsfw",
          status = com.example.shield.RapidApiNsfwStatus(success = true, code = 200),
          entities = listOf(
            com.example.shield.RapidApiNsfwEntity(
              classes = mapOf("nsfw" to 0.02, "sfw" to 0.98)
            )
          )
        )
      )
    )
    val parsedSafe = com.example.shield.PornContentFilterApi.parseRapidApiNsfwResponse(
      targetLabel = "https://developer.android.com/logo.png",
      response = safeResponse
    )
    assertTrue(!parsedSafe.isBlocked)
    assertEquals("RapidAPI NSFW API Verified (SFW 98%)", parsedSafe.source)

    assertTrue(!com.example.shield.PornContentFilterApi.isNsfwApiKeyConfigured(""))
    assertTrue(!com.example.shield.PornContentFilterApi.isNsfwApiKeyConfigured("MY_RAPIDAPI_NSFW_API_KEY"))
    assertTrue(com.example.shield.PornContentFilterApi.isNsfwApiKeyConfigured("sample_test_token_123"))
  }

  @Test
  fun verifyElevenLabsAgentServiceConfigurationAndEventParsing() {
    assertTrue(!com.example.ai.ElevenLabsAgentService.isElevenLabsConfigured(""))
    assertTrue(!com.example.ai.ElevenLabsAgentService.isElevenLabsConfigured("MY_ELEVENLABS_API_KEY"))
    assertTrue(com.example.ai.ElevenLabsAgentService.isElevenLabsConfigured("sample_elevenlabs_token"))

    val pingJson = """{"type":"ping","ping_event":{"event_id":42}}"""
    val parsedPing = com.example.ai.ElevenLabsAgentService.parseAgentWebSocketEvent(pingJson)
    assertEquals(com.example.ai.ParsedWsEvent.Ping(42L), parsedPing)

    val replyJson = """{"type":"agent_response","agent_response_event":{"agent_response":"Stay steady on your goals today."}}"""
    val parsedReply = com.example.ai.ElevenLabsAgentService.parseAgentWebSocketEvent(replyJson)
    assertEquals(
      com.example.ai.ParsedWsEvent.AgentResponse("Stay steady on your goals today."),
      parsedReply
    )

    val sttResponse = com.example.ai.ElevenLabsTranscriptionResponse(
      text = "  Stay focused on Signal work today.  ",
      languageCode = "en",
      languageProbability = 0.985
    )
    val parsedTranscript = com.example.ai.ElevenLabsAgentService.parseTranscriptionResponse(
      response = sttResponse,
      fileName = "voice_note.m4a"
    )
    assertEquals("Stay focused on Signal work today.", parsedTranscript.text)
    assertEquals("en", parsedTranscript.languageCode)
    assertEquals(98, parsedTranscript.confidencePercent)
    assertEquals("audio/mpeg", com.example.ai.ElevenLabsAgentService.resolveAudioMimeType("clip.mp3"))
    assertEquals("audio/wav", com.example.ai.ElevenLabsAgentService.resolveAudioMimeType("recording.wav"))
    assertEquals("audio/mp4", com.example.ai.ElevenLabsAgentService.resolveAudioMimeType("voice_note.m4a"))
  }

  @Test
  fun verifyAutomaticPayFastAndPayPalTrackingRules() {
    // Entry checkout URLs must remain Pending (no false positives)
    assertTrue(
      com.example.payment.PaymentTracker.evaluateCheckoutState(
        provider = "PayFast South Africa (ZAR)",
        url = PaymentConfig.PAYFAST_PAY_LINK,
        pageText = "Complete your payment R20.00 Cancel and return to merchant"
      ) is com.example.payment.PaymentVerificationOutcome.Pending
    )
    assertTrue(
      com.example.payment.PaymentTracker.evaluateCheckoutState(
        provider = "PayPal",
        url = PaymentConfig.PAYPAL_PAY_LINK,
        pageText = "Pay with PayPal Cancel and return"
      ) is com.example.payment.PaymentVerificationOutcome.Pending
    )

    // PayFast completion URL / payment_status=COMPLETE resolves to Succeeded automatically
    val pfSuccess = com.example.payment.PaymentTracker.evaluateCheckoutState(
      provider = "PayFast South Africa (ZAR)",
      url = "https://payment.payfast.io/eng/process/complete?pf_payment_id=PF987654&payment_status=COMPLETE"
    )
    assertTrue(pfSuccess is com.example.payment.PaymentVerificationOutcome.Succeeded)
    assertEquals("PF987654", (pfSuccess as com.example.payment.PaymentVerificationOutcome.Succeeded).transactionId)

    // PayFast decline / failure page text resolves to Failed automatically
    val pfDeclined = com.example.payment.PaymentTracker.evaluateCheckoutState(
      provider = "PayFast South Africa (ZAR)",
      url = PaymentConfig.PAYFAST_PAY_LINK,
      pageText = "Your card was declined due to insufficient funds. Please try another card."
    )
    assertTrue(pfDeclined is com.example.payment.PaymentVerificationOutcome.Failed)

    // PayPal deep-link / cancel URL resolves to Failed automatically
    val ppCancelled = com.example.payment.PaymentTracker.evaluateCheckoutState(
      provider = "PayPal",
      url = "https://www.paypal.com/checkoutnow/cancel?token=9AB12345CD"
    )
    assertTrue(ppCancelled is com.example.payment.PaymentVerificationOutcome.Failed)
    assertEquals("9AB12345CD", (ppCancelled as com.example.payment.PaymentVerificationOutcome.Failed).transactionId)

    // Deep-link success return resolves to Succeeded automatically
    val deepLinkSuccess = com.example.payment.PaymentTracker.analyzeCheckoutUrl(
      provider = "PayFast South Africa (ZAR)",
      url = "habitlife://payment/success?pf_payment_id=PF112233"
    )
    assertTrue(deepLinkSuccess is com.example.payment.PaymentVerificationOutcome.Succeeded)
  }

  @Test
  fun verifyWebsiteBlocklistNormalizationAndMatching() {
    assertEquals(20, com.example.shield.WebsiteBlocklistManager.KICKOUT_COUNTDOWN_SECONDS)
    assertEquals(
      "instagram.com",
      com.example.shield.WebsiteBlocklistManager.normalizeDomainInput("https://www.Instagram.com/reels/123")
    )
    assertEquals(
      "reddit.com",
      com.example.shield.WebsiteBlocklistManager.normalizeDomainInput("reddit.com")
    )
    assertEquals(null, com.example.shield.WebsiteBlocklistManager.normalizeDomainInput("not a domain"))
    assertEquals(
      "https://wikipedia.org/wiki/Focus",
      com.example.shield.WebsiteBlocklistManager.normalizeNavigableUrl("wikipedia.org/wiki/Focus")
    )

    val blockedList = listOf("instagram.com", "reddit.com")
    assertEquals(
      "instagram.com",
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://www.instagram.com/explore/",
        blockedList
      )
    )
    assertEquals(
      "reddit.com",
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://m.reddit.com/r/all",
        blockedList
      )
    )
    assertEquals(
      null,
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://developer.android.com",
        blockedList
      )
    )

    // Removing the domain from the blocklist allows access again
    val afterRemoval = blockedList.filterNot { it == "instagram.com" }
    assertEquals(
      null,
      com.example.shield.WebsiteBlocklistManager.findMatchingBlockedDomain(
        "https://www.instagram.com/explore/",
        afterRemoval
      )
    )
  }

  @Test
  fun verifyAsyncAppUpdateEvaluationLogic() {
    assertTrue(com.example.update.AppUpdateService.isNewerVersionAvailable(2, 3))
    assertTrue(!com.example.update.AppUpdateService.isNewerVersionAvailable(2, 2))

    val available = com.example.update.AppUpdateService.resolveUpdateAvailabilityStatus(
      updateAvailability = com.google.android.play.core.install.model.UpdateAvailability.UPDATE_AVAILABLE,
      installStatus = com.google.android.play.core.install.model.InstallStatus.UNKNOWN,
      availableVersionCode = 5,
      isFlexibleAllowed = true,
      isImmediateAllowed = false,
      currentVersionName = "1.0.1",
      currentVersionCode = 2,
      checkedAtMillis = 1_765_000_000_000L
    )
    assertTrue(available is com.example.update.AppUpdateStatus.UpdateAvailable)
    assertEquals(5, (available as com.example.update.AppUpdateStatus.UpdateAvailable).availableVersionCode)

    val ready = com.example.update.AppUpdateService.resolveUpdateAvailabilityStatus(
      updateAvailability = com.google.android.play.core.install.model.UpdateAvailability.UPDATE_AVAILABLE,
      installStatus = com.google.android.play.core.install.model.InstallStatus.DOWNLOADED,
      availableVersionCode = 5,
      isFlexibleAllowed = true,
      isImmediateAllowed = false,
      currentVersionName = "1.0.1",
      currentVersionCode = 2,
      checkedAtMillis = 1_765_000_000_000L
    )
    assertTrue(ready is com.example.update.AppUpdateStatus.ReadyToInstall)
  }

  @Test
  fun verifyTimerDurationHmsBoundsAndFormatting() {
    assertEquals(24, com.example.data.local.TimerDurationConfig.MAX_HOURS)
    assertEquals(60, com.example.data.local.TimerDurationConfig.MAX_MINUTES)
    assertEquals(60, com.example.data.local.TimerDurationConfig.MAX_SECONDS)

    assertEquals(24, com.example.data.local.TimerDurationConfig.clampHours(30))
    assertEquals(0, com.example.data.local.TimerDurationConfig.clampHours(-2))
    assertEquals(60, com.example.data.local.TimerDurationConfig.clampMinutes(75))
    assertEquals(60, com.example.data.local.TimerDurationConfig.clampSeconds(99))

    val totalSecs = com.example.data.local.TimerDurationConfig.toTotalSeconds(
      hours = 2,
      minutes = 15,
      seconds = 30
    )
    assertEquals(8130, totalSecs)
    assertEquals("02:15:30", com.example.data.local.TimerDurationConfig.formatHms(totalSecs))
    assertEquals("2h 15m 30s", com.example.data.local.TimerDurationConfig.formatDurationReadable(totalSecs))
  }

  @Test
  fun verifyWorkAndHomeTaskClassification() {
    val workTask = HabitEntity(
      title = "Quarterly Report",
      description = "Work task (Accountant)",
      type = HabitType.GOOD,
      category = HabitCategory.PRODUCTIVITY
    )
    val legacySignalTask = HabitEntity(
      title = "Deep Focus",
      description = "Signal work task",
      type = HabitType.GOOD,
      category = HabitCategory.PRODUCTIVITY
    )
    val homeTask = HabitEntity(
      title = "Wash dishes",
      description = "Home Task",
      type = HabitType.GOOD,
      category = HabitCategory.HEALTH
    )

    assertTrue(com.example.data.local.TaskListClassifier.isWorkTask(workTask))
    assertTrue(!com.example.data.local.TaskListClassifier.isHomeTask(workTask))
    assertTrue(com.example.data.local.TaskListClassifier.isWorkTask(legacySignalTask))
    assertTrue(com.example.data.local.TaskListClassifier.isHomeTask(homeTask))
    assertTrue(!com.example.data.local.TaskListClassifier.isWorkTask(homeTask))
  }

  @Test
  fun verifyGeminiMikeAssistantConfigurationAndPromptContext() {
    assertEquals("Mike", com.example.ai.GeminiMikeAssistant.ASSISTANT_NAME)
    assertEquals("gemini-4-hydrogen", com.example.ai.GeminiMikeAssistant.PRIMARY_MODEL_NAME)
    assertEquals("gemini-3.5-flash-lite", com.example.ai.GeminiMikeAssistant.FALLBACK_MODEL_NAME)

    val contextual = com.example.ai.GeminiMikeAssistant.buildContextualUserMessage(
      userPrompt = "Help me stay focused",
      habitContextSummary = "3/5 habits completed today"
    )
    assertTrue(contextual.contains("3/5 habits completed today"))
    assertTrue(contextual.contains("Help me stay focused"))

    assertEquals(
      "Motivate me",
      com.example.ai.GeminiMikeAssistant.buildContextualUserMessage("  Motivate me  ", "")
    )
  }

  @Test
  fun verifyMikeElevenLabsVoiceIdentityAndNaturalSpeechFormatting() {
    assertEquals("r8TufvmR3IABF89eoRij", com.example.ai.ElevenLabsAgentService.MIKE_VOICE_ID)

    val formatted = com.example.ai.ElevenLabsAgentService.formatTextForNaturalSpeech(
      "**Tomorrow's Plan**\n- Study Mathematics for 2 hours\n- Exercise for 30 minutes\n- `Focus` on business"
    )
    assertTrue(!formatted.contains("**"))
    assertTrue(!formatted.contains("`"))
    assertTrue(formatted.contains("... "))
    assertTrue(formatted.contains("Study Mathematics for 2 hours"))
  }

  @Test
  fun verifyVoiceConfirmAndCancelCommands() {
    assertTrue(com.example.ai.GeminiMikeAssistant.isVoiceConfirmCommand("Yes, confirm!"))
    assertTrue(com.example.ai.GeminiMikeAssistant.isVoiceConfirmCommand("go ahead"))
    assertTrue(!com.example.ai.GeminiMikeAssistant.isVoiceConfirmCommand("create a schedule"))
    assertTrue(com.example.ai.GeminiMikeAssistant.isVoiceCancelCommand("cancel"))
    assertTrue(com.example.ai.GeminiMikeAssistant.isVoiceCancelCommand("never mind"))
  }

  @Test
  fun verifyRememberItemCustomNotificationTimeParsingAndSchedulingCalculation() {
    assertEquals("08:05", com.example.data.local.RememberItemsManager.normalizeTimeString(8, 5))
    assertEquals("23:59", com.example.data.local.RememberItemsManager.normalizeTimeString(29, 99))
    assertEquals(14 to 30, com.example.data.local.RememberItemsManager.parseTimePair("14:30"))
    assertEquals(null, com.example.data.local.RememberItemsManager.parseTimePair("invalid"))
    assertEquals("2:30 PM", com.example.data.local.RememberItemsManager.formatTimeDisplay("14:30"))
    assertEquals("12:05 AM", com.example.data.local.RememberItemsManager.formatTimeDisplay("00:05"))

    val calNow = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 16, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val sameDayTrigger = com.example.reminder.ReminderManager.computeNextTriggerMillis(
      timeString = "15:45",
      nowMillis = calNow.timeInMillis
    )
    assertTrue(sameDayTrigger != null && sameDayTrigger > calNow.timeInMillis)
    val sameDayCal = java.util.Calendar.getInstance().apply { timeInMillis = sameDayTrigger!! }
    assertEquals(16, sameDayCal.get(java.util.Calendar.DAY_OF_MONTH))
    assertEquals(15, sameDayCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(45, sameDayCal.get(java.util.Calendar.MINUTE))

    // Past time on the same day rolls cleanly to tomorrow
    val nextDayTrigger = com.example.reminder.ReminderManager.computeNextTriggerMillis(
      timeString = "08:15",
      nowMillis = calNow.timeInMillis
    )
    assertTrue(nextDayTrigger != null && nextDayTrigger > calNow.timeInMillis)
    val nextDayCal = java.util.Calendar.getInstance().apply { timeInMillis = nextDayTrigger!! }
    assertEquals(17, nextDayCal.get(java.util.Calendar.DAY_OF_MONTH))
    assertEquals(8, nextDayCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(15, nextDayCal.get(java.util.Calendar.MINUTE))

    // Verify 2-minute interval & distinct per-item notification IDs
    assertEquals(2 * 60 * 1000L, com.example.reminder.ReminderManager.TWO_MINUTES_MILLIS)
    val idA = com.example.reminder.ReminderManager.rememberTwoMinuteItemNotificationId("item-keys-a")
    val idB = com.example.reminder.ReminderManager.rememberTwoMinuteItemNotificationId("item-wallet-b")
    assertTrue(idA != idB)
  }
}
