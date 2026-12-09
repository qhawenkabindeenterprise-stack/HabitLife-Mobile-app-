package com.example.payment

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

sealed class PaymentVerificationOutcome {
    object Pending : PaymentVerificationOutcome()

    data class Succeeded(
        val provider: String,
        val priceLabel: String,
        val transactionId: String,
        val source: String
    ) : PaymentVerificationOutcome()

    data class Failed(
        val provider: String,
        val reason: String,
        val transactionId: String,
        val source: String
    ) : PaymentVerificationOutcome()
}

object PaymentTracker {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val successUrlPathMarkers = listOf(
        "/eng/process/complete",
        "/process/complete",
        "/checkoutweb/confirm",
        "/thank-you",
        "/thankyou",
        "/payment-success",
        "/payment/success",
        "/payment/complete",
        "/success",
        "/complete",
        "/receipt",
        "/confirmation"
    )

    private val failureUrlPathMarkers = listOf(
        "/eng/process/cancel",
        "/process/cancel",
        "/payment/declined",
        "/payment/failed",
        "/payment/cancel",
        "/payment-error",
        "/declined",
        "/decline",
        "/failed",
        "/failure",
        "/cancelled",
        "/canceled",
        "/cancel",
        "/instrument_declined",
        "/funding_failed"
    )

    private val failurePagePhrases = listOf(
        "payment declined",
        "your card was declined",
        "card was declined",
        "card declined",
        "transaction declined",
        "transaction failed",
        "payment failed",
        "payment unsuccessful",
        "transaction unsuccessful",
        "insufficient funds",
        "unable to process your payment",
        "we couldn't process your payment",
        "we could not process your payment",
        "your payment wasn't completed",
        "authorization failed",
        "authorisation failed",
        "do not honour",
        "do not honor",
        "payment has been cancelled",
        "payment cancelled",
        "payment canceled",
        "you have cancelled the payment",
        "things don't appear to be working",
        "instrument_declined"
    )

    private val successPagePhrases = listOf(
        "payment successful",
        "payment succeeded",
        "payment complete",
        "payment completed",
        "thank you for your payment",
        "thank you, your payment",
        "transaction approved",
        "transaction successful",
        "subscription is now active",
        "debit order authorized",
        "debit order authorised",
        "you've paid",
        "you paid r20",
        "you paid $2",
        "your payment was processed"
    )

    fun parseQueryParams(url: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val query = runCatching {
            val uri = URI(url)
            uri.rawQuery
        }.getOrNull() ?: url.substringAfter('?', "").substringBefore('#')

        if (query.isBlank()) return result
        for (pair in query.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
            val rawVal = if (idx >= 0) pair.substring(idx + 1) else ""
            val key = decodeUrlComponent(rawKey).trim().lowercase()
            val value = decodeUrlComponent(rawVal).trim()
            if (key.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun decodeUrlComponent(value: String): String {
        return runCatching {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        }.getOrDefault(value)
    }

    fun extractTransactionId(url: String): String {
        val params = parseQueryParams(url)
        val candidateKeys = listOf(
            "pf_payment_id",
            "m_payment_id",
            "subscription_id",
            "ba_token",
            "order_id",
            "token",
            "tx",
            "paymentid",
            "payerid",
            "reference"
        )
        for (key in candidateKeys) {
            val found = params[key]?.trim().orEmpty()
            if (found.isNotEmpty()) return found
        }
        return ""
    }

    fun extractPayPalIds(url: String): Pair<String?, String?> {
        val params = parseQueryParams(url)
        val subId = params["subscription_id"]?.takeIf { it.isNotBlank() }
            ?: params["ba_token"]?.takeIf { it.isNotBlank() }
        val orderId = params["order_id"]?.takeIf { it.isNotBlank() }
            ?: params["token"]?.takeIf { it.isNotBlank() && !it.startsWith("BA-") }
            ?: params["tx"]?.takeIf { it.isNotBlank() }
        return orderId to subId
    }

    fun analyzeCheckoutUrl(
        provider: String,
        url: String,
        priceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
    ): PaymentVerificationOutcome {
        if (url.isBlank()) return PaymentVerificationOutcome.Pending

        val trimmed = url.trim()
        val lower = trimmed.lowercase()
        val params = parseQueryParams(trimmed)
        val txId = extractTransactionId(trimmed)
        val pathOnly = runCatching { URI(trimmed).path.orEmpty().lowercase() }
            .getOrElse { lower.substringBefore('?').substringBefore('#') }

        // 1. Explicit app deep-link return handlers
        if (lower.startsWith("habitlife://payment")) {
            return when {
                lower.contains("success") || lower.contains("complete") ||
                    params["payment_status"]?.equals("COMPLETE", ignoreCase = true) == true ||
                    params["status"]?.equals("COMPLETED", ignoreCase = true) == true -> {
                    PaymentVerificationOutcome.Succeeded(
                        provider = provider,
                        priceLabel = priceLabel,
                        transactionId = txId,
                        source = "Deep-link return verified"
                    )
                }
                else -> {
                    val reason = params["reason"]?.ifBlank { null }
                        ?: "Payment was declined or cancelled during $provider checkout."
                    PaymentVerificationOutcome.Failed(
                        provider = provider,
                        reason = reason,
                        transactionId = txId,
                        source = "Deep-link failure/cancel return"
                    )
                }
            }
        }

        // 2. Explicit gateway status query parameters (PayFast ITN/Return & PayPal)
        val payFastStatus = params["payment_status"]?.uppercase().orEmpty()
        val genericStatus = params["status"]?.uppercase().orEmpty()
        val errorParam = params["error"]?.trim().orEmpty()
        val errorDesc = params["error_description"]?.trim().orEmpty()
        val declinedFlag = params["declined"]?.equals("true", ignoreCase = true) == true

        if (payFastStatus == "COMPLETE") {
            return PaymentVerificationOutcome.Succeeded(
                provider = provider,
                priceLabel = priceLabel,
                transactionId = txId,
                source = "PayFast payment_status=COMPLETE"
            )
        }
        if (payFastStatus == "FAILED" || payFastStatus == "CANCELLED") {
            return PaymentVerificationOutcome.Failed(
                provider = provider,
                reason = "PayFast reported payment status: $payFastStatus.",
                transactionId = txId,
                source = "PayFast status parameter ($payFastStatus)"
            )
        }

        if (genericStatus in setOf("COMPLETED", "APPROVED", "ACTIVE", "CAPTURED", "SUCCEEDED")) {
            return PaymentVerificationOutcome.Succeeded(
                provider = provider,
                priceLabel = priceLabel,
                transactionId = txId,
                source = "$provider status=$genericStatus"
            )
        }
        if (genericStatus in setOf("DECLINED", "FAILED", "CANCELLED", "CANCELED", "VOIDED", "ERROR") ||
            errorParam.isNotEmpty() || declinedFlag
        ) {
            val detail = errorDesc.ifBlank { errorParam }.ifBlank { genericStatus.ifBlank { "DECLINED" } }
            return PaymentVerificationOutcome.Failed(
                provider = provider,
                reason = "$provider reported checkout failure: $detail.",
                transactionId = txId,
                source = "$provider error/status parameter"
            )
        }

        // 3. Explicit failure/cancel path segments
        if (failureUrlPathMarkers.any { marker -> pathOnly.contains(marker) }) {
            return PaymentVerificationOutcome.Failed(
                provider = provider,
                reason = "Checkout was declined, failed, or cancelled on $provider.",
                transactionId = txId,
                source = "Checkout failure/cancel URL redirect"
            )
        }

        // 4. Explicit completion/success path segments (guard against PayPal NCP entry URL `/ncp/payment/<id>`)
        val isPayPalNcpEntry = lower.contains("/ncp/payment/") &&
            !pathOnly.endsWith("/complete") &&
            !pathOnly.endsWith("/success") &&
            !pathOnly.endsWith("/confirmation")
        val isPayFastEntry = lower.contains("payment.payfast.io/eng/process/payment/") &&
            !pathOnly.contains("/complete") &&
            !pathOnly.contains("/success") &&
            !pathOnly.contains("/return")

        if (!isPayPalNcpEntry && !isPayFastEntry &&
            successUrlPathMarkers.any { marker -> pathOnly.contains(marker) }
        ) {
            return PaymentVerificationOutcome.Succeeded(
                provider = provider,
                priceLabel = priceLabel,
                transactionId = txId,
                source = "$provider completion URL redirect"
            )
        }

        // PayFast pf_payment_id or PayPal PayerID + token returned after checkout approval
        val hasPayFastId = !params["pf_payment_id"].isNullOrBlank()
        val hasPayPalReturnPair = !params["payerid"].isNullOrBlank() && !params["token"].isNullOrBlank() &&
            !pathOnly.contains("/checkoutnow")
        if (hasPayFastId || hasPayPalReturnPair) {
            return PaymentVerificationOutcome.Succeeded(
                provider = provider,
                priceLabel = priceLabel,
                transactionId = txId,
                source = "$provider transaction ID confirmed"
            )
        }

        return PaymentVerificationOutcome.Pending
    }

    fun analyzePageText(
        provider: String,
        url: String,
        pageText: String,
        priceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
    ): PaymentVerificationOutcome {
        if (pageText.isBlank()) return PaymentVerificationOutcome.Pending

        val lowerText = pageText.replace(Regex("\\s+"), " ").lowercase()
        val txId = extractTransactionId(url).ifBlank {
            extractReferenceFromText(pageText)
        }

        val matchedFailure = failurePagePhrases.firstOrNull { phrase -> lowerText.contains(phrase) }
        if (matchedFailure != null) {
            return PaymentVerificationOutcome.Failed(
                provider = provider,
                reason = "Checkout reported: \"${matchedFailure.replaceFirstChar { it.uppercase() }}\". No subscription charge completed.",
                transactionId = txId,
                source = "$provider checkout page verification"
            )
        }

        val matchedSuccess = successPagePhrases.firstOrNull { phrase -> lowerText.contains(phrase) }
        if (matchedSuccess != null) {
            return PaymentVerificationOutcome.Succeeded(
                provider = provider,
                priceLabel = priceLabel,
                transactionId = txId,
                source = "$provider receipt verified"
            )
        }

        return PaymentVerificationOutcome.Pending
    }

    fun evaluateCheckoutState(
        provider: String,
        url: String,
        pageText: String = "",
        priceLabel: String = PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT
    ): PaymentVerificationOutcome {
        val urlOutcome = analyzeCheckoutUrl(provider = provider, url = url, priceLabel = priceLabel)
        if (urlOutcome !is PaymentVerificationOutcome.Pending) return urlOutcome
        return analyzePageText(provider = provider, url = url, pageText = pageText, priceLabel = priceLabel)
    }

    private fun extractReferenceFromText(pageText: String): String {
        val regex = Regex("""(?:pf_payment_id|reference|order\s*id|transaction\s*id|receipt\s*#?)\s*[:#]?\s*([A-Za-z0-9\-]{5,32})""", RegexOption.IGNORE_CASE)
        return regex.find(pageText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    fun parsePayPalApiVerificationJson(
        jsonBody: String,
        transactionId: String,
        provider: String = "PayPal",
        priceLabel: String = "${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT} (${PaymentConfig.PAYPAL_PLAN_AMOUNT})"
    ): PaymentVerificationOutcome {
        return try {
            val json = JSONObject(jsonBody)
            val status = json.optString("status", "").trim().uppercase()
            val resolvedId = json.optString("id", "").ifBlank { transactionId }
            when (status) {
                "COMPLETED", "APPROVED", "ACTIVE", "CAPTURED" -> {
                    PaymentVerificationOutcome.Succeeded(
                        provider = provider,
                        priceLabel = priceLabel,
                        transactionId = resolvedId,
                        source = "PayPal REST API ($status)"
                    )
                }
                "DECLINED", "VOIDED", "CANCELLED", "SUSPENDED", "EXPIRED", "FAILED" -> {
                    PaymentVerificationOutcome.Failed(
                        provider = provider,
                        reason = "PayPal API reported order/subscription status: $status.",
                        transactionId = resolvedId,
                        source = "PayPal REST API ($status)"
                    )
                }
                else -> PaymentVerificationOutcome.Pending
            }
        } catch (_: Exception) {
            PaymentVerificationOutcome.Pending
        }
    }

    /**
     * Verifies a PayPal Order ID or Subscription ID directly with PayPal's REST API
     * using private credentials stored in BuildConfig (never exposed in UI).
     */
    suspend fun verifyPayPalViaRestApi(
        orderId: String? = null,
        subscriptionId: String? = null,
        provider: String = "PayPal",
        priceLabel: String = "${PaymentConfig.SOUTH_AFRICA_PLAN_AMOUNT} (${PaymentConfig.PAYPAL_PLAN_AMOUNT})"
    ): PaymentVerificationOutcome = withContext(Dispatchers.IO) {
        if (orderId.isNullOrBlank() && subscriptionId.isNullOrBlank()) {
            return@withContext PaymentVerificationOutcome.Pending
        }

        val clientId = PaymentConfig.payPalClientId.trim()
        val secretKey = PaymentConfig.payPalSecretKey.trim()
        if (!PaymentConfig.isPayPalConfigured() || secretKey.isBlank() || secretKey.startsWith("MY_PAYPAL_")) {
            return@withContext PaymentVerificationOutcome.Pending
        }

        val baseUrls = listOf("https://api-m.paypal.com", "https://api-m.sandbox.paypal.com")
        for (baseUrl in baseUrls) {
            val accessToken = fetchPayPalAccessToken(baseUrl, clientId, secretKey) ?: continue
            val endpoint = if (!subscriptionId.isNullOrBlank()) {
                "$baseUrl/v1/billing/subscriptions/$subscriptionId"
            } else {
                "$baseUrl/v2/checkout/orders/$orderId"
            }
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Accept", "application/json")
                .get()
                .build()

            val responseBody = runCatching {
                httpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()

            if (!responseBody.isNullOrBlank()) {
                val parsed = parsePayPalApiVerificationJson(
                    jsonBody = responseBody,
                    transactionId = subscriptionId ?: orderId.orEmpty(),
                    provider = provider,
                    priceLabel = priceLabel
                )
                if (parsed !is PaymentVerificationOutcome.Pending) {
                    return@withContext parsed
                }
            }
        }

        PaymentVerificationOutcome.Pending
    }

    private fun fetchPayPalAccessToken(baseUrl: String, clientId: String, secretKey: String): String? {
        val rawCreds = "$clientId:$secretKey"
        val basicAuth = Base64.encodeToString(rawCreds.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        val body = FormBody.Builder()
            .add("grant_type", "client_credentials")
            .build()
        val request = Request.Builder()
            .url("$baseUrl/v1/oauth2/token")
            .addHeader("Authorization", "Basic $basicAuth")
            .addHeader("Accept", "application/json")
            .post(body)
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("access_token", "").ifBlank { null }
            }
        }.getOrNull()
    }
}
