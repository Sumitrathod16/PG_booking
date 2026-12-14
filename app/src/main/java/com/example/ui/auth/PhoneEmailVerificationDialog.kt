package com.example.ui.auth

import android.annotation.SuppressLint
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.repository.PhoneEmailClient
import com.example.data.repository.VerifiedPhoneResult
import kotlinx.coroutines.launch
import java.net.URLEncoder

private const val BIRDS_CALLBACK_URL = "https://auth.phone.email/birds-verified"

private class VerificationJsBridge(
    private val onPayloadReceived: (String) -> Unit,
    private val onFailure: (String) -> Unit
) {
    @JavascriptInterface
    fun onVerified(payload: String) {
        onPayloadReceived(payload)
    }

    @JavascriptInterface
    fun onPayload(payload: String) {
        onPayloadReceived(payload)
    }

    @JavascriptInterface
    fun sendTokenToApp(token: String) {
        onPayloadReceived(token)
    }

    @JavascriptInterface
    fun onError(reason: String) {
        onFailure(reason.ifBlank { "Unable to verify mobile number." })
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PhoneEmailVerificationDialog(
    clientId: String,
    prefillPhone: String? = null,
    onVerified: (VerifiedPhoneResult) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isPageLoading by remember { mutableStateOf(true) }
    var isVerifyingToken by remember { mutableStateOf(false) }
    var loadErrorMessage by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var containerRef by remember { mutableStateOf<FrameLayout?>(null) }

    val safeClientId = remember(clientId) { clientId.trim() }
    val widgetHtml = remember(safeClientId, prefillPhone, reloadNonce) {
        buildVerificationHostHtml(clientId = safeClientId, prefillPhone = prefillPhone)
    }

    DisposableEffect(Unit) {
        onDispose {
            containerRef?.let { container ->
                for (i in container.childCount - 1 downTo 0) {
                    val child = container.getChildAt(i) as? WebView
                    runCatching {
                        child?.stopLoading()
                        child?.loadUrl("about:blank")
                        container.removeViewAt(i)
                        child?.destroy()
                    }
                }
            }
            containerRef = null
        }
    }

    Dialog(
        onDismissRequest = { if (!isVerifyingToken) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(600.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verify Mobile Number",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (!prefillPhone.isNullOrBlank()) {
                                "SMS OTP check for $prefillPhone"
                            } else {
                                "Enter your number to receive an SMS OTP"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isVerifyingToken,
                        modifier = Modifier.testTag("close_phone_email_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Mobile Verification")
                    }
                }

                if (isPageLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val container = FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }

                            var verificationHandled = false

                            fun handlePayload(rawPayload: String) {
                                container.post {
                                    if (verificationHandled || isVerifyingToken) return@post
                                    if (PhoneEmailClient.extractVerificationPayload(rawPayload) == null) return@post
                                    verificationHandled = true
                                    isVerifyingToken = true
                                    scope.launch {
                                        val res = PhoneEmailClient.resolveVerification(
                                            rawInput = rawPayload,
                                            clientId = safeClientId
                                        )
                                        isVerifyingToken = false
                                        res.fold(
                                            onSuccess = { verified -> onVerified(verified) },
                                            onFailure = { err ->
                                                verificationHandled = false
                                                onError(err.localizedMessage ?: "Mobile verification failed.")
                                            }
                                        )
                                    }
                                }
                            }

                            val bridge = VerificationJsBridge(
                                onPayloadReceived = { payload -> handlePayload(payload) },
                                onFailure = { reason ->
                                    container.post { onError(reason) }
                                }
                            )

                            val cookieManager = CookieManager.getInstance()
                            cookieManager.setAcceptCookie(true)

                            fun configureWebViewSettings(webView: WebView, allowMultiWindow: Boolean) {
                                cookieManager.setAcceptThirdPartyCookies(webView, true)
                                webView.settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    setSupportMultipleWindows(allowMultiWindow)
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    userAgentString = userAgentString.replace("; wv", "")
                                }
                                webView.addJavascriptInterface(bridge, "AndroidPhoneEmail")
                                webView.addJavascriptInterface(bridge, "Android")
                                webView.addJavascriptInterface(bridge, "AndroidInterface")
                            }

                            fun createCallbackClient(): WebViewClient = object : WebViewClient() {
                                private fun inspectUrl(url: String?): Boolean {
                                    val candidate = url?.trim().orEmpty()
                                    if (candidate.isEmpty()) return false
                                    if (PhoneEmailClient.extractVerificationPayload(candidate) != null) {
                                        handlePayload(candidate)
                                        return true
                                    }
                                    if (candidate.startsWith(BIRDS_CALLBACK_URL, ignoreCase = true)) {
                                        container.post {
                                            loadErrorMessage = "Verification completed without a valid token. Please try again."
                                        }
                                        return true
                                    }
                                    return false
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val target = request?.url?.toString()
                                    if (inspectUrl(target)) return true
                                    return false
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: android.graphics.Bitmap?
                                ) {
                                    if (inspectUrl(url)) {
                                        view?.stopLoading()
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isPageLoading = false
                                    view?.evaluateJavascript(CALLBACK_RELAY_JS, null)
                                    val safeUrl = url.orEmpty()
                                    if (PhoneEmailClient.extractVerificationPayload(safeUrl) != null) {
                                        handlePayload(safeUrl)
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        val failingUrl = request.url?.toString().orEmpty()
                                        if (!failingUrl.startsWith(BIRDS_CALLBACK_URL, ignoreCase = true)) {
                                            isPageLoading = false
                                            loadErrorMessage = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                                ?: "Unable to load verification page. Please check your connection."
                                        }
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                        val failingUrl = request.url?.toString().orEmpty()
                                        if (!failingUrl.startsWith(BIRDS_CALLBACK_URL, ignoreCase = true)) {
                                            isPageLoading = false
                                            loadErrorMessage = "Verification service returned HTTP ${errorResponse?.statusCode}. Please try again."
                                        }
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    isPageLoading = false
                                    loadErrorMessage = "Verification view stopped unexpectedly. Tap Retry to continue."
                                    return true
                                }
                            }

                            val mainWebView = WebView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                                configureWebViewSettings(this, allowMultiWindow = true)
                                webViewClient = createCallbackClient()

                                webChromeClient = object : WebChromeClient() {
                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?
                                    ): Boolean {
                                        val popupWebView = WebView(ctx).apply {
                                            layoutParams = FrameLayout.LayoutParams(
                                                FrameLayout.LayoutParams.MATCH_PARENT,
                                                FrameLayout.LayoutParams.MATCH_PARENT
                                            )
                                            configureWebViewSettings(this, allowMultiWindow = false)
                                            webViewClient = createCallbackClient()
                                            webChromeClient = object : WebChromeClient() {
                                                override fun onCloseWindow(window: WebView?) {
                                                    window?.let {
                                                        container.removeView(it)
                                                        runCatching { it.destroy() }
                                                    }
                                                }
                                            }
                                        }
                                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                        container.addView(popupWebView)
                                        isPageLoading = true
                                        transport.webView = popupWebView
                                        resultMsg.sendToTarget()
                                        return true
                                    }

                                    override fun onCloseWindow(window: WebView?) {
                                        window?.let {
                                            container.removeView(it)
                                            runCatching { it.destroy() }
                                        }
                                    }
                                }

                                loadDataWithBaseURL(
                                    "https://auth.phone.email",
                                    widgetHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }

                            containerRef = container
                            container.addView(mainWebView)
                            container
                        },
                        update = { container ->
                            val mainWebView = container.getChildAt(0) as? WebView
                            if (mainWebView != null && mainWebView.tag != reloadNonce) {
                                mainWebView.tag = reloadNonce
                                if (reloadNonce > 0) {
                                    isPageLoading = true
                                    loadErrorMessage = null
                                    while (container.childCount > 1) {
                                        val extra = container.getChildAt(container.childCount - 1) as? WebView
                                        container.removeViewAt(container.childCount - 1)
                                        runCatching { extra?.destroy() }
                                    }
                                    mainWebView.loadDataWithBaseURL(
                                        "https://auth.phone.email",
                                        widgetHtml,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        }
                    )

                    val activeError = loadErrorMessage
                    if (activeError != null && !isVerifyingToken) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Verification Could Not Load",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        loadErrorMessage = null
                                        isPageLoading = true
                                        reloadNonce += 1
                                    }
                                ) {
                                    Text("Retry")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(onClick = onDismiss) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }

                    if (isVerifyingToken) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Confirming verified mobile number...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CALLBACK_RELAY_JS = """
    (function() {
      try {
        if (window.__birdsPatched) return;
        window.__birdsPatched = true;

        function forwardPayload(data) {
          if (!data || !window.AndroidPhoneEmail) return;
          var raw = typeof data === 'string' ? data : JSON.stringify(data);
          if (
            raw.indexOf('user_json_url') !== -1 ||
            raw.indexOf('access_token') !== -1 ||
            raw.indexOf('phtoken') !== -1 ||
            raw.indexOf('phone_no') !== -1 ||
            raw.indexOf('user_phone_number') !== -1
          ) {
            window.AndroidPhoneEmail.onPayload(raw);
          }
        }

        window.addEventListener('message', function(e) {
          if (e && e.data) forwardPayload(e.data);
        });

        if (window.opener && window.opener.postMessage && !window.__birdsOpenerWrapped) {
          window.__birdsOpenerWrapped = true;
          var origPost = window.opener.postMessage.bind(window.opener);
          window.opener.postMessage = function(data, targetOrigin) {
            try { forwardPayload(data); } catch (err) {}
            try { return origPost(data, targetOrigin || '*'); } catch (err2) {}
          };
        } else if (!window.opener) {
          window.opener = {
            postMessage: function(data) { forwardPayload(data); }
          };
        }

        if (!window.sendTokenToApp) {
          window.sendTokenToApp = function(token) {
            if (window.AndroidPhoneEmail && token) {
              window.AndroidPhoneEmail.sendTokenToApp(
                typeof token === 'string' ? token : JSON.stringify(token)
              );
            }
          };
        }
      } catch (e) {}
    })();
""".trimIndent()

private fun buildVerificationHostHtml(clientId: String, prefillPhone: String?): String {
    val sanitizedClientId = clientId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
    val encodedClientId = URLEncoder.encode(sanitizedClientId, "UTF-8")
    val encodedRedirect = URLEncoder.encode(BIRDS_CALLBACK_URL, "UTF-8")
    val directAuthUrl = "https://auth.phone.email/log-in?client_id=$encodedClientId&redirect_url=$encodedRedirect"

    val safePhoneHint = prefillPhone.orEmpty()
        .filter { it.isDigit() || it == '+' || it == ' ' }
        .take(20)

    val hintLine = if (safePhoneHint.isNotBlank()) {
        "<p style=\"margin:0 0 18px 0; font-size:13px; color:#176B63; font-weight:600;\">Number: $safePhoneHint</p>"
    } else {
        ""
    }

    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            * { box-sizing: border-box; }
            body {
              margin: 0;
              padding: 24px;
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
              background: #F7F6F0;
              color: #20343B;
              display: flex;
              flex-direction: column;
              align-items: center;
              justify-content: center;
              min-height: 82vh;
            }
            .card {
              background: #FFFFFF;
              border: 1px solid #D9DFDC;
              border-radius: 18px;
              padding: 24px;
              max-width: 360px;
              width: 100%;
              text-align: center;
              box-shadow: 0 2px 10px rgba(16, 42, 48, 0.05);
            }
            .btn-primary {
              width: 100%;
              min-height: 48px;
              border: none;
              border-radius: 12px;
              background: #0E746B;
              color: #FFFFFF;
              font-size: 15px;
              font-weight: 600;
              cursor: pointer;
              padding: 12px 16px;
            }
            .btn-primary:disabled {
              opacity: 0.7;
            }
            .pe-hidden-host {
              position: fixed;
              left: -9999px;
              top: -9999px;
              width: 10px;
              height: 10px;
              opacity: 0.01;
              overflow: hidden;
            }
          </style>
          <script>
            function dispatchVerifiedPayload(payload) {
              try {
                if (!payload || !window.AndroidPhoneEmail) return;
                var serialized = typeof payload === 'string' ? payload : JSON.stringify(payload);
                window.AndroidPhoneEmail.onPayload(serialized);
              } catch (e) {
                if (window.AndroidPhoneEmail) {
                  window.AndroidPhoneEmail.onError(e.message || 'Verification callback failed.');
                }
              }
            }

            function phoneEmailListener(userObj) {
              dispatchVerifiedPayload(userObj);
            }

            function phoneEmailReceiver(userObj) {
              dispatchVerifiedPayload(userObj);
            }

            function sendTokenToApp(token) {
              dispatchVerifiedPayload(token);
            }

            window.addEventListener('message', function(event) {
              if (!event || !event.data) return;
              var raw = typeof event.data === 'string' ? event.data : JSON.stringify(event.data);
              if (
                raw.indexOf('user_json_url') !== -1 ||
                raw.indexOf('access_token') !== -1 ||
                raw.indexOf('phtoken') !== -1 ||
                raw.indexOf('phone_no') !== -1
              ) {
                dispatchVerifiedPayload(raw);
              }
            });

            var autoTriggered = false;
            var fallbackTimer = null;

            function findWidgetButton() {
              var host = document.getElementById('pe-hidden-host');
              if (!host) return null;
              return host.querySelector('button, a, [role="button"], input[type="button"], input[type="submit"]');
            }

            function triggerVerification(isManual) {
              var btn = findWidgetButton();
              if (btn && !autoTriggered) {
                autoTriggered = true;
                try {
                  btn.click();
                  var statusEl = document.getElementById('status-text');
                  if (statusEl) statusEl.textContent = 'Opening SMS verification window...';
                  fallbackTimer = setTimeout(function() {
                    var actionBtn = document.getElementById('birds-verify-btn');
                    if (actionBtn) {
                      actionBtn.disabled = false;
                      actionBtn.textContent = 'Continue to SMS OTP';
                    }
                    if (isManual) {
                      window.location.href = '$directAuthUrl';
                    }
                  }, isManual ? 700 : 2500);
                  return;
                } catch (err) {}
              }
              if (isManual) {
                window.location.href = '$directAuthUrl';
              }
            }

            document.addEventListener('DOMContentLoaded', function() {
              var host = document.getElementById('pe-hidden-host');
              if (host && typeof MutationObserver !== 'undefined') {
                var observer = new MutationObserver(function() {
                  if (!autoTriggered && findWidgetButton()) {
                    observer.disconnect();
                    triggerVerification(false);
                  }
                });
                observer.observe(host, { childList: true, subtree: true });
              }

              var attempts = 0;
              var poll = setInterval(function() {
                attempts++;
                if (autoTriggered) {
                  clearInterval(poll);
                  return;
                }
                if (findWidgetButton()) {
                  clearInterval(poll);
                  triggerVerification(false);
                } else if (attempts >= 18) {
                  clearInterval(poll);
                  var actionBtn = document.getElementById('birds-verify-btn');
                  if (actionBtn) {
                    actionBtn.disabled = false;
                    actionBtn.textContent = 'Continue to SMS OTP';
                  }
                  var statusEl = document.getElementById('status-text');
                  if (statusEl) statusEl.textContent = 'Tap below to enter your mobile number and SMS OTP.';
                }
              }, 200);
            });
          </script>
        </head>
        <body>
          <div class="card">
            <h3 style="margin:0 0 8px 0; font-size:18px; color:#20343B;">SMS OTP Verification</h3>
            <p id="status-text" style="margin:0 0 14px 0; font-size:13px; line-height:1.45; color:#4E5E63;">
              Opening SMS verification for your Birds account...
            </p>
            $hintLine
            <button id="birds-verify-btn" class="btn-primary" onclick="triggerVerification(true)">
              Continue to SMS OTP
            </button>
          </div>
          <div id="pe-hidden-host" class="pe-hidden-host">
            <div class="pe_signin_button" data-client-id="$sanitizedClientId"></div>
            <script src="https://www.phone.email/sign_in_button_v1.js" async></script>
          </div>
        </body>
        </html>
    """.trimIndent()
}
