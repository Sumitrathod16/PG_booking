package com.example.ui.tenant

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.repository.RazorpayOrderPayload
import org.json.JSONObject

data class LiveCheckoutRequest(
    val bookingId: String,
    val method: String,
    val order: RazorpayOrderPayload,
    val prefillName: String,
    val prefillEmail: String,
    val prefillPhone: String
)

private class RazorpayJsBridge(
    private val onSuccess: (orderId: String, paymentId: String, signature: String) -> Unit,
    private val onFailure: (reason: String) -> Unit,
    private val onDismissed: () -> Unit
) {
    @JavascriptInterface
    fun onPaymentSuccess(orderId: String, paymentId: String, signature: String) {
        onSuccess(orderId, paymentId, signature)
    }

    @JavascriptInterface
    fun onPaymentError(reason: String) {
        onFailure(reason.ifBlank { "Payment was declined or cancelled." })
    }

    @JavascriptInterface
    fun onCheckoutDismissed() {
        onDismissed()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RazorpayWebCheckoutDialog(
    request: LiveCheckoutRequest,
    onSuccess: (orderId: String, paymentId: String, signature: String) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val checkoutHtml = buildRazorpayHtml(request)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(620.dp),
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
                            text = "Razorpay Secure Checkout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = request.order.propertyName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Razorpay Checkout")
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    req: WebResourceRequest?
                                ): Boolean {
                                    val url = req?.url?.toString().orEmpty()
                                    if (url.startsWith("upi://") ||
                                        url.startsWith("tez://") ||
                                        url.startsWith("phonepe://") ||
                                        url.startsWith("paytmmp://")
                                    ) {
                                        runCatching {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                        return true
                                    }
                                    return false
                                }
                            }
                            addJavascriptInterface(
                                RazorpayJsBridge(
                                    onSuccess = { oid, pid, sig ->
                                        post { onSuccess(oid, pid, sig) }
                                    },
                                    onFailure = { reason ->
                                        post { onError(reason) }
                                    },
                                    onDismissed = {
                                        post { onDismiss() }
                                    }
                                ),
                                "AndroidCheckout"
                            )
                            loadDataWithBaseURL(
                                "https://checkout.razorpay.com",
                                checkoutHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    }
                )
            }
        }
    }
}

private fun buildRazorpayHtml(req: LiveCheckoutRequest): String {
    val optionsJson = JSONObject()
        .put("key", req.order.keyId)
        .put("amount", req.order.amountPaise)
        .put("currency", req.order.currency)
        .put("name", req.order.propertyName.take(80))
        .put("description", req.order.description.take(120))
        .put("order_id", req.order.orderId)
        .put(
            "prefill",
            JSONObject()
                .put("name", req.prefillName)
                .put("email", req.prefillEmail)
                .put("contact", req.prefillPhone)
        )
        .put("theme", JSONObject().put("color", "#176B63"))

    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
        </head>
        <body style="font-family: sans-serif; display:flex; align-items:center; justify-content:center; min-height:90vh; background:#F7F6F0; color:#20343B;">
          <div style="text-align:center; padding:24px;">
            <h3>Opening Razorpay Checkout...</h3>
            <p style="font-size:14px;">Please complete payment in the secure Razorpay sheet.</p>
          </div>
          <script>
            (function() {
              var opts = $optionsJson;
              opts.handler = function(response) {
                AndroidCheckout.onPaymentSuccess(
                  response.razorpay_order_id || opts.order_id,
                  response.razorpay_payment_id || "",
                  response.razorpay_signature || ""
                );
              };
              opts.modal = {
                ondismiss: function() {
                  AndroidCheckout.onCheckoutDismissed();
                }
              };
              try {
                var rzp = new Razorpay(opts);
                rzp.on('payment.failed', function(resp) {
                  var msg = (resp && resp.error && resp.error.description) ? resp.error.description : "Payment failed";
                  AndroidCheckout.onPaymentError(msg);
                });
                rzp.open();
              } catch (e) {
                AndroidCheckout.onPaymentError(e.message || "Unable to initialize Razorpay checkout");
              }
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}
