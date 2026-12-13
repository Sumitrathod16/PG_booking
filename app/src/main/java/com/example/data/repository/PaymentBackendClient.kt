package com.example.data.repository

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RazorpayOrderPayload(
    val orderId: String,
    val amountPaise: Long,
    val currency: String,
    val keyId: String,
    val propertyName: String,
    val description: String
)

object PaymentBackendClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun getBaseUrl(context: Context): String =
        runCatching { context.getString(R.string.payment_backend_url).trim().trimEnd('/') }
            .getOrDefault("")

    fun isConfigured(context: Context): Boolean {
        val url = getBaseUrl(context)
        return url.startsWith("https://") ||
            url.startsWith("http://10.0.2.2") ||
            url.startsWith("http://127.0.0.1")
    }

    suspend fun createRazorpayOrder(
        context: Context,
        bookingId: String
    ): Result<RazorpayOrderPayload> {
        val body = JSONObject().put("bookingId", bookingId)
        return postAuthenticated(context, "createRazorpayOrder", body).mapCatching { json ->
            val orderId = json.optString("orderId").trim()
            val keyId = json.optString("keyId").trim()
            require(orderId.isNotEmpty() && keyId.isNotEmpty()) {
                "Server returned an incomplete Razorpay order."
            }
            RazorpayOrderPayload(
                orderId = orderId,
                amountPaise = json.optLong("amountPaise"),
                currency = json.optString("currency", "INR"),
                keyId = keyId,
                propertyName = json.optString("propertyName", "PG Booking"),
                description = json.optString("description", "Bed Reservation")
            )
        }
    }

    suspend fun verifyRazorpayPayment(
        context: Context,
        bookingId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        method: String
    ): Result<String> {
        val body = JSONObject()
            .put("bookingId", bookingId)
            .put("razorpayOrderId", razorpayOrderId)
            .put("razorpayPaymentId", razorpayPaymentId)
            .put("razorpaySignature", razorpaySignature)
            .put("method", method)
        return postAuthenticated(context, "verifyRazorpayPayment", body).mapCatching { json ->
            require(json.optBoolean("verified", false)) {
                "Server payment verification did not confirm transaction."
            }
            json.optString("razorpayPaymentId", razorpayPaymentId)
        }
    }

    suspend fun processRazorpayRefund(
        context: Context,
        bookingId: String
    ): Result<String> {
        val body = JSONObject().put("bookingId", bookingId)
        return postAuthenticated(context, "processRazorpayRefund", body).mapCatching { json ->
            require(json.optBoolean("refunded", false)) {
                "Refund endpoint did not confirm completion."
            }
            json.optString("refundRefId", "REFUNDED")
        }
    }

    suspend fun settleOwnerPayout(
        context: Context,
        payoutId: String,
        referenceNote: String
    ): Result<Unit> {
        val body = JSONObject()
            .put("payoutId", payoutId)
            .put("referenceNote", referenceNote)
        return postAuthenticated(context, "settleOwnerPayout", body).mapCatching { json ->
            require(json.optBoolean("settled", false)) {
                "Payout settlement endpoint did not confirm completion."
            }
        }
    }

    private suspend fun postAuthenticated(
        context: Context,
        endpoint: String,
        payload: JSONObject
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = getBaseUrl(context)
            require(isConfigured(context)) {
                "Payment backend URL is not configured in strings.xml."
            }
            val token = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                ?: return@withContext Result.failure(IllegalStateException("User must be signed in."))

            val request = Request.Builder()
                .url("$baseUrl/$endpoint")
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful) {
                    val serverMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "Server returned HTTP ${response.code}"
                    return@withContext Result.failure(IllegalStateException(serverMsg))
                }
                Result.success(parsed ?: JSONObject())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
