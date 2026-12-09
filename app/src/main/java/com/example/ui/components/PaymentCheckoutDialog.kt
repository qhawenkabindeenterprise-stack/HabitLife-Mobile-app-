package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.payment.PaymentTracker
import com.example.payment.PaymentVerificationOutcome
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONTokener

/**
 * Full-screen in-app checkout modal hosting PayFast / PayPal in a tracked WebView.
 * Automatically detects and verifies payment completion, decline, failure, or cancellation
 * via URL redirects, HTTP responses, live SPA DOM inspection, and PayPal REST API verification.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PaymentCheckoutDialog(
    checkoutUrl: String,
    provider: String,
    priceLabel: String,
    onVerifiedSuccess: (PaymentVerificationOutcome.Succeeded) -> Unit,
    onVerifiedFailure: (PaymentVerificationOutcome.Failed) -> Unit,
    onClosedIncomplete: (provider: String, lastUrl: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentUrl by remember(checkoutUrl) { mutableStateOf(checkoutUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var trackingStatus by remember { mutableStateOf("Auto-tracking $provider checkout...") }
    var isVerifyingApi by remember { mutableStateOf(false) }
    var outcomeSettled by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val checkedPayPalIds = remember { mutableSetOf<String>() }

    fun handleOutcome(outcome: PaymentVerificationOutcome) {
        if (outcomeSettled) return
        when (outcome) {
            is PaymentVerificationOutcome.Succeeded -> {
                outcomeSettled = true
                trackingStatus = "Payment verified! Unlocking app..."
                onVerifiedSuccess(outcome)
            }
            is PaymentVerificationOutcome.Failed -> {
                outcomeSettled = true
                trackingStatus = "Payment declined or failed."
                onVerifiedFailure(outcome)
            }
            PaymentVerificationOutcome.Pending -> Unit
        }
    }

    fun inspectUrlAndTriggerPayPalApi(url: String) {
        if (outcomeSettled || url.isBlank()) return
        currentUrl = url

        val urlOutcome = PaymentTracker.analyzeCheckoutUrl(
            provider = provider,
            url = url,
            priceLabel = priceLabel
        )
        if (urlOutcome !is PaymentVerificationOutcome.Pending) {
            handleOutcome(urlOutcome)
            return
        }

        if (provider.contains("PayPal", ignoreCase = true) || url.contains("paypal.com", ignoreCase = true)) {
            val (orderId, subId) = PaymentTracker.extractPayPalIds(url)
            val cacheKey = "${orderId.orEmpty()}|${subId.orEmpty()}"
            if ((!orderId.isNullOrBlank() || !subId.isNullOrBlank()) && checkedPayPalIds.add(cacheKey)) {
                scope.launch {
                    isVerifyingApi = true
                    trackingStatus = "Verifying PayPal transaction via API..."
                    val apiOutcome = PaymentTracker.verifyPayPalViaRestApi(
                        orderId = orderId,
                        subscriptionId = subId,
                        provider = provider,
                        priceLabel = priceLabel
                    )
                    isVerifyingApi = false
                    if (!outcomeSettled) {
                        if (apiOutcome !is PaymentVerificationOutcome.Pending) {
                            handleOutcome(apiOutcome)
                        } else {
                            trackingStatus = "Auto-tracking $provider checkout..."
                        }
                    }
                }
            }
        }
    }

    fun inspectWebViewDom(view: WebView?) {
        if (view == null || outcomeSettled) return
        val liveUrl = view.url.orEmpty().ifBlank { currentUrl }
        inspectUrlAndTriggerPayPalApi(liveUrl)
        if (outcomeSettled) return

        view.evaluateJavascript(
            "(function(){ try { return (document.body && document.body.innerText) ? document.body.innerText.slice(0, 4500) : ''; } catch(e) { return ''; } })();"
        ) { rawResult ->
            if (outcomeSettled || rawResult.isNullOrBlank() || rawResult == "null") return@evaluateJavascript
            val decodedText = runCatching {
                JSONTokener(rawResult).nextValue()?.toString().orEmpty()
            }.getOrDefault(rawResult)

            val outcome = PaymentTracker.evaluateCheckoutState(
                provider = provider,
                url = liveUrl,
                pageText = decodedText,
                priceLabel = priceLabel
            )
            if (outcome !is PaymentVerificationOutcome.Pending) {
                handleOutcome(outcome)
            }
        }
    }

    fun closeCheckoutSafely() {
        if (outcomeSettled) return
        val view = webViewRef
        val latestUrl = view?.url.orEmpty().ifBlank { currentUrl }
        val urlOutcome = PaymentTracker.analyzeCheckoutUrl(
            provider = provider,
            url = latestUrl,
            priceLabel = priceLabel
        )
        if (urlOutcome !is PaymentVerificationOutcome.Pending) {
            handleOutcome(urlOutcome)
        } else {
            outcomeSettled = true
            onClosedIncomplete(provider, latestUrl)
        }
    }

    // Continuous SPA observer so single-page checkouts (PayFast #cc / PayPal NCP) are detected immediately
    LaunchedEffect(webViewRef, outcomeSettled) {
        val view = webViewRef ?: return@LaunchedEffect
        while (isActive && !outcomeSettled) {
            delay(1500L)
            inspectWebViewDom(view)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = { closeCheckoutSafely() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = true) {
            val view = webViewRef
            if (view != null && view.canGoBack()) {
                view.goBack()
            } else {
                closeCheckoutSafely()
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("payment_checkout_webview_dialog"),
            color = TwilightDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Header Bar with Live Payment Verification Indicator
                Surface(
                    color = TwilightSurface,
                    border = BorderStroke(1.dp, TwilightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = NeonEmerald.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isVerifyingApi) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = NeonEmerald,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                tint = NeonEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "$provider • $priceLabel",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val host = runCatching { Uri.parse(currentUrl).host.orEmpty() }
                                            .getOrDefault("")
                                            .ifBlank { "secure checkout" }
                                        Text(
                                            text = "$trackingStatus ($host)",
                                            fontSize = 10.sp,
                                            color = LilacLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { closeCheckoutSafely() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_close_checkout_webview")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close checkout",
                                    tint = TextMutedLavender
                                )
                            }
                        }

                        if (loadProgress in 1..99 || isVerifyingApi) {
                            LinearProgressIndicator(
                                progress = {
                                    if (isVerifyingApi) 0.85f else (loadProgress / 100f).coerceIn(0.05f, 0.99f)
                                },
                                color = LilacPrimary,
                                trackColor = TwilightSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                            )
                        }
                    }
                }

                // Embedded Tracked Checkout WebView
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White)
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("checkout_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    loadsImagesAutomatically = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    setSupportMultipleWindows(true)
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                }
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                    }

                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?
                                    ): Boolean {
                                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                        val popupWebView = WebView(ctx)
                                        popupWebView.webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                popupView: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val targetUrl = request?.url?.toString().orEmpty()
                                                if (targetUrl.isNotBlank()) {
                                                    inspectUrlAndTriggerPayPalApi(targetUrl)
                                                    if (!outcomeSettled && (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))) {
                                                        view?.loadUrl(targetUrl)
                                                    }
                                                }
                                                popupView?.destroy()
                                                return true
                                            }
                                        }
                                        transport.webView = popupWebView
                                        resultMsg.sendToTarget()
                                        return true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        if (url.isBlank()) return false

                                        inspectUrlAndTriggerPayPalApi(url)
                                        if (outcomeSettled) return true

                                        val lower = url.lowercase()
                                        if (lower.startsWith("http://") || lower.startsWith("https://")) {
                                            return false
                                        }

                                        // Support South African banking apps (Instant EFT / 3DS) or intent:// URLs
                                        runCatching {
                                            val externalIntent = if (lower.startsWith("intent://")) {
                                                Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                                            } else {
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            }
                                            externalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            ctx.startActivity(externalIntent)
                                        }
                                        return true
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        if (!url.isNullOrBlank()) {
                                            inspectUrlAndTriggerPayPalApi(url)
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        loadProgress = 100
                                        if (!url.isNullOrBlank()) {
                                            inspectUrlAndTriggerPayPalApi(url)
                                        }
                                        inspectWebViewDom(view)
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        super.onReceivedError(view, request, error)
                                        if (request?.isForMainFrame == true && !outcomeSettled) {
                                            val desc = error?.description?.toString().orEmpty()
                                                .ifBlank { "Network or gateway connection error." }
                                            handleOutcome(
                                                PaymentVerificationOutcome.Failed(
                                                    provider = provider,
                                                    reason = "$provider checkout could not complete ($desc).",
                                                    transactionId = PaymentTracker.extractTransactionId(currentUrl),
                                                    source = "Checkout connection/gateway error"
                                                )
                                            )
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        super.onReceivedHttpError(view, request, errorResponse)
                                        val code = errorResponse?.statusCode ?: 0
                                        if (request?.isForMainFrame == true && code >= 400 && !outcomeSettled) {
                                            handleOutcome(
                                                PaymentVerificationOutcome.Failed(
                                                    provider = provider,
                                                    reason = "$provider returned HTTP error $code during checkout.",
                                                    transactionId = PaymentTracker.extractTransactionId(currentUrl),
                                                    source = "Gateway HTTP $code"
                                                )
                                            )
                                        }
                                    }
                                }

                                webViewRef = this
                                loadUrl(checkoutUrl)
                            }
                        }
                    )
                }

                // Bottom Live Tracking Assurance Strip
                Surface(
                    color = TwilightSurface,
                    border = BorderStroke(1.dp, TwilightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Habit Life automatically verifies your payment outcome — no manual confirmation needed.",
                            fontSize = 11.sp,
                            color = TextMutedLavender
                        )
                    }
                }
            }
        }
    }
}
