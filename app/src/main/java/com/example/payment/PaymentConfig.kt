package com.example.payment

import com.example.BuildConfig

object PaymentConfig {
    // South African Rand (ZAR) Monthly Subscription Configuration - R20 / month (All Features Unlocked)
    const val SOUTH_AFRICA_PLAN_AMOUNT = "R20 / month"
    const val SOUTH_AFRICA_PLAN_PRICE = "20.00"
    const val SOUTH_AFRICA_PLAN_CURRENCY = "ZAR"
    const val SOUTH_AFRICA_PLAN_BILLING_NOTE = "R20/month recurring debit order • All PRO features unlocked for South Africans"

    // PayPal Subscription Configuration (International USD option)
    const val PAYPAL_PLAN_AMOUNT = "$2.00 / month"
    const val PAYPAL_PLAN_PRICE = "2.00"
    const val PAYPAL_PLAN_CURRENCY = "USD"
    const val PAYPAL_PAY_LINK = "https://www.paypal.com/ncp/payment/BU46LSVZQ8BQJ"

    // PayPal credentials loaded exclusively from Secrets panel / BuildConfig (never hardcoded or displayed in UI)
    val payPalClientId: String
        get() = BuildConfig.PAYPAL_CLIENT_ID

    val payPalSecretKey: String
        get() = BuildConfig.PAYPAL_SECRET_KEY

    fun isPayPalConfigured(): Boolean {
        val id = payPalClientId.trim()
        return id.isNotBlank() && !id.startsWith("MY_PAYPAL_")
    }

    // PayFast South Africa Monthly Debit Order / Instant EFT / Card Configuration (R20 / month)
    const val PAYFAST_PAY_LINK = "https://payment.payfast.io/eng/process/payment/a5d39113-b766-4c36-bdca-fa752a706e20#cc"
}
