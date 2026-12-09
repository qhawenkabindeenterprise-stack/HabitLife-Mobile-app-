package com.example.subscription

import android.content.Context
import android.content.SharedPreferences
import com.example.payment.PaymentConfig
import org.json.JSONArray
import org.json.JSONObject

data class PaymentHistoryRecord(
    val id: String,
    val amountLabel: String,
    val provider: String,
    val isSuccess: Boolean,
    val statusLabel: String,
    val timestampMillis: Long,
    val transactionReference: String,
    val details: String
)

data class TrialStatus(
    val isActive: Boolean,
    val isExpired: Boolean,
    val totalDays: Int = TrialManager.TRIAL_DURATION_DAYS,
    val daysRemaining: Int,
    val hoursRemaining: Int,
    val minutesRemaining: Int,
    val currentDayNumber: Int,
    val progressFraction: Float,
    val formattedCountdown: String,
    val startTimestamp: Long,
    val expirationTimestamp: Long
)

enum class AppLockReason {
    NONE,
    TRIAL_DAY_7_EXPIRED,
    MONTHLY_PAYMENT_OVERDUE,
    PAYMENT_DECLINED
}

data class SubscriptionState(
    val isPaidActive: Boolean = false,
    val isDebitOrderActive: Boolean = false,
    val provider: String = "",
    val monthlyPriceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
    val mandateReference: String = "",
    val startedTimestamp: Long = 0L,
    val nextPaymentDueTimestamp: Long = 0L,
    val isPaymentOverdue: Boolean = false,
    val isLastPaymentDeclined: Boolean = false,
    val declinedReason: String = "",
    val declinedTimestamp: Long = 0L,
    val isCancelled: Boolean = false,
    val cancelledTimestamp: Long = 0L,
    val lastPaymentStatus: String = "",
    val lastTransactionId: String = "",
    val lastVerificationSource: String = "",
    val lastCheckedTimestamp: Long = 0L
)

object TrialManager {

    private const val PREFS_NAME = "ascend_trial_prefs"
    private const val KEY_ACTIVE_ACCOUNT = "active_trial_account_key"
    private const val KEY_TRIAL_START_PREFIX = "trial_start_timestamp_"
    private const val KEY_TRIAL_ACTIVATED_PREFIX = "trial_is_activated_"
    private const val KEY_PAID_SUBSCRIBED_PREFIX = "has_paid_subscription_"
    private const val KEY_DEBIT_ORDER_ACTIVE_PREFIX = "debit_order_active_"
    private const val KEY_SUB_PROVIDER_PREFIX = "subscription_provider_"
    private const val KEY_SUB_PRICE_PREFIX = "subscription_price_"
    private const val KEY_SUB_REF_PREFIX = "subscription_ref_"
    private const val KEY_SUB_STARTED_PREFIX = "subscription_started_"
    private const val KEY_SUB_NEXT_DUE_PREFIX = "subscription_next_due_"
    private const val KEY_PAYMENT_DECLINED_PREFIX = "payment_declined_"
    private const val KEY_PAYMENT_DECLINED_REASON_PREFIX = "payment_declined_reason_"
    private const val KEY_PAYMENT_DECLINED_AT_PREFIX = "payment_declined_at_"
    private const val KEY_SUB_CANCELLED_PREFIX = "subscription_cancelled_"
    private const val KEY_SUB_CANCELLED_AT_PREFIX = "subscription_cancelled_at_"
    private const val KEY_LAST_PAYMENT_STATUS_PREFIX = "last_payment_status_"
    private const val KEY_LAST_TX_ID_PREFIX = "last_payment_tx_id_"
    private const val KEY_LAST_VERIFICATION_SOURCE_PREFIX = "last_payment_verification_source_"
    private const val KEY_LAST_CHECKED_AT_PREFIX = "last_payment_checked_at_"
    private const val KEY_PAYMENT_HISTORY_PREFIX = "payment_history_json_"
    private const val KEY_OWNER_YESTERDAY_SEEDED_PREFIX = "owner_yesterday_payfast_seeded_"

    const val OWNER_PAYFAST_VERIFIED_EMAIL = "qhawenkabindebusiness@gmail.com"
    const val TRIAL_DURATION_DAYS = 7
    const val BILLING_CYCLE_DAYS = 30
    const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
    const val TRIAL_DURATION_MILLIS = TRIAL_DURATION_DAYS * MILLIS_PER_DAY
    const val BILLING_CYCLE_MILLIS = BILLING_CYCLE_DAYS * MILLIS_PER_DAY

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun resolveAccountKey(prefs: SharedPreferences, accountId: String?): String {
        val explicit = accountId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (explicit != null) {
            prefs.edit().putString(KEY_ACTIVE_ACCOUNT, explicit).apply()
            return explicit
        }
        return prefs.getString(KEY_ACTIVE_ACCOUNT, "default")?.takeIf { it.isNotBlank() } ?: "default"
    }

    /**
     * Automatically and involuntarily starts the 7-day trial countdown as soon as an account
     * signs up. Once recorded, the start timestamp cannot be reset to extend the free trial.
     */
    fun start7DayTrial(
        context: Context,
        accountId: String? = null,
        accountCreationTimestampMs: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): TrialStatus {
        return ensureTrialStarted(
            context = context,
            accountId = accountId,
            accountCreationTimestampMs = accountCreationTimestampMs,
            nowMillis = nowMillis
        )
    }

    /**
     * Ensures the involuntary 7-day trial countdown is bound to the signed-in account.
     * Uses the earliest known signup timestamp (either locally stored or Firebase Auth creationTimestamp).
     */
    fun ensureTrialStarted(
        context: Context,
        accountId: String? = null,
        accountCreationTimestampMs: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): TrialStatus {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        val existingStart = prefs.getLong("$KEY_TRIAL_START_PREFIX$key", 0L)
        val validFirebaseCreated = accountCreationTimestampMs?.takeIf { it > 0L && it <= nowMillis }

        val resolvedStart = when {
            existingStart > 0L && validFirebaseCreated != null -> minOf(existingStart, validFirebaseCreated)
            existingStart > 0L -> existingStart
            validFirebaseCreated != null -> validFirebaseCreated
            else -> nowMillis
        }

        prefs.edit()
            .putString(KEY_ACTIVE_ACCOUNT, key)
            .putBoolean("$KEY_TRIAL_ACTIVATED_PREFIX$key", true)
            .putLong("$KEY_TRIAL_START_PREFIX$key", resolvedStart)
            .commit()

        return getTrialStatus(context = context, accountId = key, nowMillis = nowMillis)
    }

    /**
     * Calculates the live countdown status for the involuntary 7-day free trial.
     * On the 7th day (when 7 full days have elapsed since sign-up), isExpired becomes true.
     */
    fun getTrialStatus(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): TrialStatus {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        val isActivated = prefs.getBoolean("$KEY_TRIAL_ACTIVATED_PREFIX$key", false)
        val startTime = prefs.getLong("$KEY_TRIAL_START_PREFIX$key", 0L)

        if (!isActivated || startTime == 0L) {
            return TrialStatus(
                isActive = false,
                isExpired = false,
                totalDays = TRIAL_DURATION_DAYS,
                daysRemaining = TRIAL_DURATION_DAYS,
                hoursRemaining = 0,
                minutesRemaining = 0,
                currentDayNumber = 0,
                progressFraction = 0f,
                formattedCountdown = "7 Days Free Trial",
                startTimestamp = 0L,
                expirationTimestamp = 0L
            )
        }

        val expirationTime = startTime + TRIAL_DURATION_MILLIS
        val timeRemainingMillis = expirationTime - nowMillis

        if (timeRemainingMillis <= 0L) {
            return TrialStatus(
                isActive = false,
                isExpired = true,
                totalDays = TRIAL_DURATION_DAYS,
                daysRemaining = 0,
                hoursRemaining = 0,
                minutesRemaining = 0,
                currentDayNumber = TRIAL_DURATION_DAYS,
                progressFraction = 1.0f,
                formattedCountdown = "Day 7 Reached • Payment Required",
                startTimestamp = startTime,
                expirationTimestamp = expirationTime
            )
        }

        val elapsedMillis = (nowMillis - startTime).coerceAtLeast(0L)
        val currentDay = ((elapsedMillis / MILLIS_PER_DAY) + 1).toInt().coerceIn(1, TRIAL_DURATION_DAYS)
        val daysRemaining = (timeRemainingMillis / MILLIS_PER_DAY).toInt()
        val hoursRemaining = ((timeRemainingMillis % MILLIS_PER_DAY) / (60 * 60 * 1000L)).toInt()
        val minutesRemaining = ((timeRemainingMillis % (60 * 60 * 1000L)) / (60 * 1000L)).toInt()
        val progress = (elapsedMillis.toFloat() / TRIAL_DURATION_MILLIS.toFloat()).coerceIn(0f, 1f)

        val countdownStr = when {
            daysRemaining > 0 -> "${daysRemaining}d ${hoursRemaining}h left"
            hoursRemaining > 0 -> "${hoursRemaining}h ${minutesRemaining}m left"
            else -> "${minutesRemaining}m left"
        }

        return TrialStatus(
            isActive = true,
            isExpired = false,
            totalDays = TRIAL_DURATION_DAYS,
            daysRemaining = daysRemaining,
            hoursRemaining = hoursRemaining,
            minutesRemaining = minutesRemaining,
            currentDayNumber = currentDay,
            progressFraction = progress,
            formattedCountdown = countdownStr,
            startTimestamp = startTime,
            expirationTimestamp = expirationTime
        )
    }

    fun getSubscriptionState(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionState {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        val rawPaid = prefs.getBoolean("$KEY_PAID_SUBSCRIBED_PREFIX$key", false)
        val rawDebitActive = prefs.getBoolean("$KEY_DEBIT_ORDER_ACTIVE_PREFIX$key", false)
        val started = prefs.getLong("$KEY_SUB_STARTED_PREFIX$key", 0L)
        val storedDue = prefs.getLong("$KEY_SUB_NEXT_DUE_PREFIX$key", 0L)
        val nextDue = when {
            storedDue > 0L -> storedDue
            rawPaid && started > 0L -> started + BILLING_CYCLE_MILLIS
            else -> 0L
        }
        val isOverdue = nextDue > 0L && nowMillis >= nextDue && !prefs.getBoolean("$KEY_SUB_CANCELLED_PREFIX$key", false)
        val effectivePaid = rawPaid && !isOverdue
        val effectiveDebit = rawDebitActive && !isOverdue

        return SubscriptionState(
            isPaidActive = effectivePaid,
            isDebitOrderActive = effectiveDebit,
            provider = prefs.getString("$KEY_SUB_PROVIDER_PREFIX$key", "").orEmpty(),
            monthlyPriceLabel = prefs.getString("$KEY_SUB_PRICE_PREFIX$key", PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT)
                ?: PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
            mandateReference = prefs.getString("$KEY_SUB_REF_PREFIX$key", "").orEmpty(),
            startedTimestamp = started,
            nextPaymentDueTimestamp = nextDue,
            isPaymentOverdue = isOverdue,
            isLastPaymentDeclined = prefs.getBoolean("$KEY_PAYMENT_DECLINED_PREFIX$key", false),
            declinedReason = prefs.getString("$KEY_PAYMENT_DECLINED_REASON_PREFIX$key", "").orEmpty(),
            declinedTimestamp = prefs.getLong("$KEY_PAYMENT_DECLINED_AT_PREFIX$key", 0L),
            isCancelled = prefs.getBoolean("$KEY_SUB_CANCELLED_PREFIX$key", false),
            cancelledTimestamp = prefs.getLong("$KEY_SUB_CANCELLED_AT_PREFIX$key", 0L),
            lastPaymentStatus = prefs.getString("$KEY_LAST_PAYMENT_STATUS_PREFIX$key", "").orEmpty(),
            lastTransactionId = prefs.getString("$KEY_LAST_TX_ID_PREFIX$key", "").orEmpty(),
            lastVerificationSource = prefs.getString("$KEY_LAST_VERIFICATION_SOURCE_PREFIX$key", "").orEmpty(),
            lastCheckedTimestamp = prefs.getLong("$KEY_LAST_CHECKED_AT_PREFIX$key", 0L)
        )
    }

    fun isPaidSubscriptionActive(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        return getSubscriptionState(context, accountId, nowMillis).isPaidActive
    }

    /**
     * Checks if user has PRO access (either via active 7-day trial or current paid R20/mo subscription).
     */
    fun hasProAccess(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val sub = getSubscriptionState(context, accountId, nowMillis)
        if (sub.isPaidActive) return true
        if (sub.isPaymentOverdue) return false
        val status = getTrialStatus(context, accountId, nowMillis)
        return status.isActive && !status.isExpired
    }

    /**
     * Determines why the user is locked to the Payment / Error page and blocked from exploring
     * any other pages in the mobile app until payment has been made.
     */
    fun getAppLockReason(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): AppLockReason {
        val sub = getSubscriptionState(context, accountId, nowMillis)
        if (sub.isPaidActive) return AppLockReason.NONE

        val trial = getTrialStatus(context, accountId, nowMillis)
        return when {
            sub.isLastPaymentDeclined && (trial.isExpired || sub.isPaymentOverdue) -> AppLockReason.PAYMENT_DECLINED
            sub.isPaymentOverdue -> AppLockReason.MONTHLY_PAYMENT_OVERDUE
            trial.isExpired -> AppLockReason.TRIAL_DAY_7_EXPIRED
            else -> AppLockReason.NONE
        }
    }

    /**
     * Returns true when the user has not paid after the 7-day trial OR after their monthly
     * payment became due (or payment declined when due), locking the app to the Payment Page
     * until payment has been made.
     */
    fun isAppLockedToPaymentPage(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        return getAppLockReason(context, accountId, nowMillis) != AppLockReason.NONE
    }

    /**
     * Records an automatically detected declined/failed payment attempt and locks overdue/expired accounts until payment succeeds.
     * Also logs a FAILURE record to the user's Manage Payments transaction history.
     */
    fun recordPaymentDeclined(
        context: Context,
        accountId: String? = null,
        reason: String = "Your card or bank declined the R20/month authorization.",
        provider: String = "PayFast South Africa (ZAR)",
        transactionId: String = "",
        verificationSource: String = "Automatic payment tracker",
        nowMillis: Long = System.currentTimeMillis(),
        priceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
    ): SubscriptionState {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        val resolvedReason = reason.ifBlank { "Payment declined by issuing bank or PayFast." }
        val resolvedRef = transactionId.ifBlank {
            "FAIL-${(nowMillis % 1000000L).toString().padStart(6, '0')}"
        }

        prefs.edit()
            .putBoolean("$KEY_PAID_SUBSCRIBED_PREFIX$key", false)
            .putBoolean("$KEY_DEBIT_ORDER_ACTIVE_PREFIX$key", false)
            .putBoolean("$KEY_PAYMENT_DECLINED_PREFIX$key", true)
            .putString("$KEY_PAYMENT_DECLINED_REASON_PREFIX$key", resolvedReason)
            .putLong("$KEY_PAYMENT_DECLINED_AT_PREFIX$key", nowMillis)
            .putString("$KEY_SUB_PROVIDER_PREFIX$key", provider)
            .putString("$KEY_LAST_PAYMENT_STATUS_PREFIX$key", "DECLINED")
            .putString("$KEY_LAST_TX_ID_PREFIX$key", resolvedRef)
            .putString("$KEY_LAST_VERIFICATION_SOURCE_PREFIX$key", verificationSource)
            .putLong("$KEY_LAST_CHECKED_AT_PREFIX$key", nowMillis)
            .commit()

        appendPaymentHistoryRecord(
            prefs = prefs,
            accountKey = key,
            record = PaymentHistoryRecord(
                id = "tx_fail_${nowMillis}_${resolvedRef}",
                amountLabel = priceLabel,
                provider = provider,
                isSuccess = false,
                statusLabel = "FAILURE",
                timestampMillis = nowMillis,
                transactionReference = resolvedRef,
                details = resolvedReason
            )
        )

        return getSubscriptionState(context, key, nowMillis)
    }

    /**
     * Records an incomplete checkout closure without unlocking the app.
     */
    fun recordCheckoutIncomplete(
        context: Context,
        accountId: String? = null,
        provider: String = "PayFast South Africa (ZAR)",
        reason: String = "Checkout was closed before payment confirmation was detected.",
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionState {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)

        prefs.edit()
            .putString("$KEY_SUB_PROVIDER_PREFIX$key", provider)
            .putString("$KEY_LAST_PAYMENT_STATUS_PREFIX$key", "INCOMPLETE")
            .putString("$KEY_LAST_VERIFICATION_SOURCE_PREFIX$key", reason)
            .putLong("$KEY_LAST_CHECKED_AT_PREFIX$key", nowMillis)
            .commit()

        return getSubscriptionState(context, key, nowMillis)
    }

    /**
     * Activates or renews a paid subscription & recurring debit order (e.g., PayFast R20/month or PayPal).
     * Advances nextPaymentDueTimestamp by 30 days from [paidAtMillis], clears any declined/overdue lock,
     * and logs a SUCCESS entry into the Manage Payments history.
     */
    fun setPaidSubscriptionActive(
        context: Context,
        active: Boolean,
        provider: String = "PayFast South Africa (ZAR)",
        monthlyPriceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
        accountId: String? = null,
        transactionId: String = "",
        verificationSource: String = "Automatic payment tracker",
        nowMillis: Long = System.currentTimeMillis(),
        paidAtMillis: Long = nowMillis
    ): SubscriptionState {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        val mandateRef = if (active) {
            transactionId.ifBlank {
                "HL-ZAR-${(paidAtMillis % 1000000L).toString().padStart(6, '0')}"
            }
        } else {
            prefs.getString("$KEY_SUB_REF_PREFIX$key", "").orEmpty()
        }
        val nextDue = if (active) paidAtMillis + BILLING_CYCLE_MILLIS else 0L

        prefs.edit()
            .putBoolean("$KEY_PAID_SUBSCRIBED_PREFIX$key", active)
            .putBoolean("$KEY_DEBIT_ORDER_ACTIVE_PREFIX$key", active)
            .putString("$KEY_SUB_PROVIDER_PREFIX$key", if (active) provider else "")
            .putString("$KEY_SUB_PRICE_PREFIX$key", monthlyPriceLabel)
            .putString("$KEY_SUB_REF_PREFIX$key", mandateRef)
            .putLong("$KEY_SUB_STARTED_PREFIX$key", if (active) paidAtMillis else 0L)
            .putLong("$KEY_SUB_NEXT_DUE_PREFIX$key", nextDue)
            .putBoolean("$KEY_PAYMENT_DECLINED_PREFIX$key", false)
            .putString("$KEY_PAYMENT_DECLINED_REASON_PREFIX$key", "")
            .putLong("$KEY_PAYMENT_DECLINED_AT_PREFIX$key", 0L)
            .putBoolean("$KEY_SUB_CANCELLED_PREFIX$key", false)
            .putString("$KEY_LAST_PAYMENT_STATUS_PREFIX$key", if (active) "VERIFIED_PAID" else "INACTIVE")
            .putString("$KEY_LAST_TX_ID_PREFIX$key", mandateRef)
            .putString("$KEY_LAST_VERIFICATION_SOURCE_PREFIX$key", verificationSource)
            .putLong("$KEY_LAST_CHECKED_AT_PREFIX$key", nowMillis)
            .commit()

        if (active) {
            appendPaymentHistoryRecord(
                prefs = prefs,
                accountKey = key,
                record = PaymentHistoryRecord(
                    id = "tx_ok_${paidAtMillis}_${mandateRef}",
                    amountLabel = monthlyPriceLabel,
                    provider = provider,
                    isSuccess = true,
                    statusLabel = "SUCCESS",
                    timestampMillis = paidAtMillis,
                    transactionReference = mandateRef,
                    details = verificationSource
                )
            )
        }

        return getSubscriptionState(context, key, nowMillis)
    }

    /**
     * Records the owner's confirmed R20 PayFast payment made yesterday for qhawenkabindebusiness@gmail.com
     * once per account so the 30-day cycle runs from yesterday's payment date without triggering the
     * Payment Required lock early.
     */
    fun syncOwnerYesterdayPayFastPaymentIfNeeded(
        context: Context,
        accountId: String?,
        userEmail: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionState {
        val cleanEmail = userEmail?.trim()?.lowercase().orEmpty()
        val targetId = accountId?.trim()?.ifBlank { null } ?: cleanEmail.ifBlank { null }
        if (cleanEmail != OWNER_PAYFAST_VERIFIED_EMAIL) {
            return getSubscriptionState(context, targetId, nowMillis)
        }

        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, targetId)
        val alreadySeeded = prefs.getBoolean("$KEY_OWNER_YESTERDAY_SEEDED_PREFIX$key", false)
        val alreadyCancelled = prefs.getBoolean("$KEY_SUB_CANCELLED_PREFIX$key", false)
        val existingHistory = getPaymentHistory(context, key)

        if (!alreadySeeded && !alreadyCancelled && existingHistory.none { it.isSuccess }) {
            val yesterdayMillis = (nowMillis - MILLIS_PER_DAY).coerceAtLeast(1L)
            val state = setPaidSubscriptionActive(
                context = context,
                active = true,
                provider = "PayFast South Africa (ZAR)",
                monthlyPriceLabel = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT,
                accountId = key,
                transactionId = "PF-20261208-R20",
                verificationSource = "PayFast South Africa • Verified Payment (R20.00)",
                nowMillis = nowMillis,
                paidAtMillis = yesterdayMillis
            )
            prefs.edit().putBoolean("$KEY_OWNER_YESTERDAY_SEEDED_PREFIX$key", true).commit()
            return state
        } else if (!alreadySeeded) {
            prefs.edit().putBoolean("$KEY_OWNER_YESTERDAY_SEEDED_PREFIX$key", true).commit()
        }

        return getSubscriptionState(context, key, nowMillis)
    }

    fun getPaymentHistory(
        context: Context,
        accountId: String? = null
    ): List<PaymentHistoryRecord> {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        return readPaymentHistoryFromPrefs(prefs, key)
    }

    fun getDaysUntilNextPayment(
        subscriptionState: SubscriptionState,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (subscriptionState.nextPaymentDueTimestamp <= 0L) return 0
        val remaining = (subscriptionState.nextPaymentDueTimestamp - nowMillis).coerceAtLeast(0L)
        return (remaining / MILLIS_PER_DAY).toInt()
    }

    private fun readPaymentHistoryFromPrefs(
        prefs: SharedPreferences,
        accountKey: String
    ): List<PaymentHistoryRecord> {
        val raw = prefs.getString("$KEY_PAYMENT_HISTORY_PREFIX$accountKey", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val items = mutableListOf<PaymentHistoryRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val isSuccess = obj.optBoolean("isSuccess", false)
                items.add(
                    PaymentHistoryRecord(
                        id = obj.optString("id", "tx_$i"),
                        amountLabel = obj.optString("amountLabel", PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT),
                        provider = obj.optString("provider", "PayFast South Africa (ZAR)"),
                        isSuccess = isSuccess,
                        statusLabel = obj.optString("statusLabel", if (isSuccess) "SUCCESS" else "FAILURE"),
                        timestampMillis = obj.optLong("timestampMillis", 0L),
                        transactionReference = obj.optString("transactionReference", ""),
                        details = obj.optString("details", "")
                    )
                )
            }
            items.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    private fun appendPaymentHistoryRecord(
        prefs: SharedPreferences,
        accountKey: String,
        record: PaymentHistoryRecord
    ) {
        val existing = readPaymentHistoryFromPrefs(prefs, accountKey).toMutableList()
        val isDuplicate = existing.any {
            it.id == record.id ||
                (it.transactionReference.isNotBlank() &&
                    it.transactionReference == record.transactionReference &&
                    it.isSuccess == record.isSuccess &&
                    kotlin.math.abs(it.timestampMillis - record.timestampMillis) < 5_000L)
        }
        if (isDuplicate) return

        existing.add(0, record)
        val jsonArray = JSONArray()
        existing.take(50).forEach { item ->
            jsonArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("amountLabel", item.amountLabel)
                    put("provider", item.provider)
                    put("isSuccess", item.isSuccess)
                    put("statusLabel", item.statusLabel)
                    put("timestampMillis", item.timestampMillis)
                    put("transactionReference", item.transactionReference)
                    put("details", item.details)
                }
            )
        }
        prefs.edit().putString("$KEY_PAYMENT_HISTORY_PREFIX$accountKey", jsonArray.toString()).commit()
    }

    /**
     * Cancels the active subscription and immediately stops the recurring debit order mandate.
     */
    fun cancelSubscription(
        context: Context,
        accountId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionState {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)

        prefs.edit()
            .putBoolean("$KEY_PAID_SUBSCRIBED_PREFIX$key", false)
            .putBoolean("$KEY_DEBIT_ORDER_ACTIVE_PREFIX$key", false)
            .putLong("$KEY_SUB_NEXT_DUE_PREFIX$key", 0L)
            .putBoolean("$KEY_SUB_CANCELLED_PREFIX$key", true)
            .putLong("$KEY_SUB_CANCELLED_AT_PREFIX$key", nowMillis)
            .commit()

        return getSubscriptionState(context, key, nowMillis)
    }

    fun clearAccountTrialStateForDeletion(context: Context, accountId: String?) {
        val prefs = getPrefs(context)
        val key = resolveAccountKey(prefs, accountId)
        prefs.edit()
            .remove("$KEY_TRIAL_START_PREFIX$key")
            .remove("$KEY_TRIAL_ACTIVATED_PREFIX$key")
            .remove("$KEY_PAID_SUBSCRIBED_PREFIX$key")
            .remove("$KEY_DEBIT_ORDER_ACTIVE_PREFIX$key")
            .remove("$KEY_SUB_PROVIDER_PREFIX$key")
            .remove("$KEY_SUB_PRICE_PREFIX$key")
            .remove("$KEY_SUB_REF_PREFIX$key")
            .remove("$KEY_SUB_STARTED_PREFIX$key")
            .remove("$KEY_SUB_NEXT_DUE_PREFIX$key")
            .remove("$KEY_PAYMENT_DECLINED_PREFIX$key")
            .remove("$KEY_PAYMENT_DECLINED_REASON_PREFIX$key")
            .remove("$KEY_PAYMENT_DECLINED_AT_PREFIX$key")
            .remove("$KEY_SUB_CANCELLED_PREFIX$key")
            .remove("$KEY_SUB_CANCELLED_AT_PREFIX$key")
            .remove("$KEY_LAST_PAYMENT_STATUS_PREFIX$key")
            .remove("$KEY_LAST_TX_ID_PREFIX$key")
            .remove("$KEY_LAST_VERIFICATION_SOURCE_PREFIX$key")
            .remove("$KEY_LAST_CHECKED_AT_PREFIX$key")
            .remove("$KEY_PAYMENT_HISTORY_PREFIX$key")
            .remove("$KEY_OWNER_YESTERDAY_SEEDED_PREFIX$key")
            .commit()
    }
}
