package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AuthInputValidator
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class VerifiedPhoneResult(
    val countryCode: String,
    val phoneNumber: String,
    val e164Phone: String,
    val firstName: String? = null,
    val lastName: String? = null
)

sealed interface VerificationCallbackPayload {
    data class UserJsonUrl(val url: String) : VerificationCallbackPayload
    data class AccessToken(val token: String) : VerificationCallbackPayload
    data class DirectPhone(val result: VerifiedPhoneResult) : VerificationCallbackPayload
}

private data class PhoneEmailUserJson(
    @Json(name = "status") val status: Any? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "user_country_code") val userCountryCode: String? = null,
    @Json(name = "user_phone_number") val userPhoneNumber: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "phone_no") val phoneNo: String? = null,
    @Json(name = "user_first_name") val userFirstName: String? = null,
    @Json(name = "user_last_name") val userLastName: String? = null
)

private data class PhoneEmailCallbackEnvelope(
    @Json(name = "user_json_url") val userJsonUrl: String? = null,
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "phtoken") val phToken: String? = null,
    @Json(name = "token") val token: String? = null,
    @Json(name = "user_country_code") val userCountryCode: String? = null,
    @Json(name = "user_phone_number") val userPhoneNumber: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "phone_no") val phoneNo: String? = null
)

object PhoneEmailClient {
    private const val GET_USER_ENDPOINT = "https://eapi.phone.email/getuser"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val userJsonAdapter by lazy {
        moshi.adapter(PhoneEmailUserJson::class.java)
    }

    private val callbackEnvelopeAdapter by lazy {
        moshi.adapter(PhoneEmailCallbackEnvelope::class.java)
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun getClientId(context: Context): String =
        runCatching { context.getString(R.string.phone_email_client_id).trim() }
            .getOrDefault("")

    fun isConfigured(context: Context): Boolean = isValidClientId(getClientId(context))

    fun isValidClientId(clientId: String): Boolean {
        val trimmed = clientId.trim()
        return trimmed.length in 6..128 && trimmed.all { it.isLetterOrDigit() || it == '_' || it == '-' }
    }

    fun isTrustedUserJsonUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 512) return false
        return runCatching {
            val uri = URI(trimmed)
            val host = uri.host.orEmpty().lowercase()
            uri.scheme.equals("https", ignoreCase = true) &&
                (host == "user.phone.email" || host.endsWith(".phone.email")) &&
                !uri.path.isNullOrBlank() &&
                uri.path != "/" &&
                trimmed.contains(".json", ignoreCase = true)
        }.getOrDefault(false)
    }

    fun parseVerifiedUserJson(rawJson: String): Result<VerifiedPhoneResult> {
        return runCatching {
            val payload = userJsonAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Verification response was empty.")

            val status = payload.status
            if (status != null) {
                val ok = when (status) {
                    is Number -> status.toInt() == 200
                    is String -> status.equals("200", ignoreCase = true) ||
                        status.equals("success", ignoreCase = true) ||
                        status.equals("ok", ignoreCase = true)
                    else -> false
                }
                if (!ok) {
                    val errMsg = payload.message?.takeIf { it.isNotBlank() }
                        ?: "Mobile verification did not succeed."
                    throw IllegalStateException(errMsg)
                }
            }

            val countryCodeRaw = (payload.userCountryCode ?: payload.countryCode).orEmpty().trim()
            val phoneRaw = (payload.userPhoneNumber ?: payload.phoneNo).orEmpty().trim()
            val countryDigits = countryCodeRaw.filter(Char::isDigit)
            val phoneDigits = phoneRaw.filter(Char::isDigit)
            require(countryDigits.isNotEmpty() && phoneDigits.isNotEmpty()) {
                "Verification response did not contain a valid mobile number."
            }
            val combined = "+$countryDigits$phoneDigits"
            val normalized = AuthInputValidator.normalizeE164Phone(combined)
                ?: throw IllegalArgumentException("Verified mobile number format is invalid.")
            VerifiedPhoneResult(
                countryCode = "+$countryDigits",
                phoneNumber = phoneDigits,
                e164Phone = normalized,
                firstName = payload.userFirstName?.trim()?.takeIf { it.isNotEmpty() },
                lastName = payload.userLastName?.trim()?.takeIf { it.isNotEmpty() }
            )
        }
    }

    fun extractVerificationPayload(rawInput: String): VerificationCallbackPayload? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        if (isTrustedUserJsonUrl(trimmed)) {
            return VerificationCallbackPayload.UserJsonUrl(trimmed)
        }

        if (trimmed.startsWith("{")) {
            val envelope = runCatching { callbackEnvelopeAdapter.fromJson(trimmed) }.getOrNull()
            if (envelope != null) {
                val jsonUrl = envelope.userJsonUrl?.trim().orEmpty()
                if (isTrustedUserJsonUrl(jsonUrl)) {
                    return VerificationCallbackPayload.UserJsonUrl(jsonUrl)
                }
                val token = (envelope.accessToken ?: envelope.phToken ?: envelope.token)?.trim().orEmpty()
                if (isLikelyAccessToken(token)) {
                    return VerificationCallbackPayload.AccessToken(token)
                }
                val directResult = parseVerifiedUserJson(trimmed).getOrNull()
                if (directResult != null) {
                    return VerificationCallbackPayload.DirectPhone(directResult)
                }
            }
        }

        if (trimmed.contains("://") || trimmed.contains("?")) {
            val params = parseUrlParams(trimmed)
            val jsonUrl = params["user_json_url"]?.trim().orEmpty()
            if (isTrustedUserJsonUrl(jsonUrl)) {
                return VerificationCallbackPayload.UserJsonUrl(jsonUrl)
            }
            val token = (params["access_token"] ?: params["phtoken"] ?: params["token"])?.trim().orEmpty()
            if (isLikelyAccessToken(token)) {
                return VerificationCallbackPayload.AccessToken(token)
            }
        }

        if (isLikelyAccessToken(trimmed) && !trimmed.contains(" ") && !trimmed.contains("://")) {
            return VerificationCallbackPayload.AccessToken(trimmed)
        }

        return null
    }

    private fun isLikelyAccessToken(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.length in 8..2048 &&
            !trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("{")
    }

    private fun parseUrlParams(rawUrl: String): Map<String, String> {
        val parsed = runCatching { URI(rawUrl) }.getOrNull()
        val segments = listOfNotNull(parsed?.rawQuery, parsed?.rawFragment)
        val result = linkedMapOf<String, String>()
        segments.forEach { segment ->
            segment.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val key = urlDecode(pair.substring(0, idx)).trim()
                    val value = urlDecode(pair.substring(idx + 1)).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        result[key] = value
                    }
                }
            }
        }
        return result
    }

    private fun urlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)

    suspend fun fetchVerifiedPhone(userJsonUrl: String): Result<VerifiedPhoneResult> =
        withContext(Dispatchers.IO) {
            if (!isTrustedUserJsonUrl(userJsonUrl)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Untrusted verification URL.")
                )
            }
            try {
                val request = Request.Builder()
                    .url(userJsonUrl.trim())
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Mobile verification check failed (HTTP ${response.code}).")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    parseVerifiedUserJson(body)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchUserByAccessToken(accessToken: String, clientId: String): Result<VerifiedPhoneResult> =
        withContext(Dispatchers.IO) {
            val cleanToken = accessToken.trim()
            val cleanClientId = clientId.trim()
            if (!isLikelyAccessToken(cleanToken) || !isValidClientId(cleanClientId)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid verification token or client configuration.")
                )
            }
            try {
                val formBody = FormBody.Builder()
                    .add("access_token", cleanToken)
                    .add("client_id", cleanClientId)
                    .build()
                val request = Request.Builder()
                    .url(GET_USER_ENDPOINT)
                    .post(formBody)
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Mobile verification lookup failed (HTTP ${response.code}).")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    parseVerifiedUserJson(body)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun resolveVerification(rawInput: String, clientId: String): Result<VerifiedPhoneResult> {
        return when (val payload = extractVerificationPayload(rawInput)) {
            is VerificationCallbackPayload.UserJsonUrl -> fetchVerifiedPhone(payload.url)
            is VerificationCallbackPayload.AccessToken -> fetchUserByAccessToken(payload.token, clientId)
            is VerificationCallbackPayload.DirectPhone -> Result.success(payload.result)
            null -> Result.failure(IllegalArgumentException("Could not read verification token."))
        }
    }
}
