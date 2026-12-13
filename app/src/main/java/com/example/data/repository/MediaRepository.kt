package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.util.LruCache
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object CloudMediaCache {
    private const val MAX_CACHE_BYTES = 24 * 1024 * 1024

    private val cache = object : LruCache<String, ByteArray>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }

    fun get(mediaId: String): ByteArray? = cache.get(mediaId)

    fun put(mediaId: String, bytes: ByteArray) {
        if (mediaId.isNotBlank() && bytes.isNotEmpty()) {
            cache.put(mediaId, bytes)
        }
    }
}

class MediaRepository(private val db: FirebaseFirestore) {

    suspend fun uploadPickedImages(
        context: Context,
        uris: List<Uri>,
        maxCount: Int
    ): Result<List<String>> {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in before uploading photos."))
        if (uris.isEmpty()) return Result.success(emptyList())

        return withContext(Dispatchers.IO) {
            try {
                val uploadedKeys = mutableListOf<String>()
                for (uri in uris.take(maxCount)) {
                    val encoded = compressImageFromUri(context, uri)
                        ?: throw IllegalStateException("Could not read one of the selected photos.")

                    val storageUrl = tryUploadToCloudStorage(uid, encoded.bytes)
                    if (storageUrl != null && storageUrl.length <= 500) {
                        uploadedKeys.add(storageUrl)
                    } else {
                        val docRef = db.collection("media").document()
                        val payload = mapOf(
                            "ownerId" to uid,
                            "mimeType" to "image/jpeg",
                            "dataUri" to encoded.dataUri,
                            "width" to encoded.width,
                            "height" to encoded.height,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(payload).await()
                        CloudMediaCache.put(docRef.id, encoded.bytes)
                        uploadedKeys.add("$MEDIA_PREFIX${docRef.id}")
                    }
                }
                Result.success(uploadedKeys)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed uploading media", e)
                Result.failure(e)
            }
        }
    }

    private suspend fun tryUploadToCloudStorage(uid: String, bytes: ByteArray): String? {
        return withTimeoutOrNull(8_000L) {
            runCatching {
                val objectRef = Firebase.storage.reference
                    .child("pg_media/$uid/${UUID.randomUUID()}.jpg")
                val metadata = StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .setCacheControl("public,max-age=86400")
                    .build()
                objectRef.putBytes(bytes, metadata).await()
                objectRef.downloadUrl.await().toString()
            }.onFailure { err ->
                Log.d(TAG, "Cloud Storage unavailable, falling back to Firestore media doc: ${err.localizedMessage}")
            }.getOrNull()
        }
    }

    private data class EncodedImage(
        val bytes: ByteArray,
        val dataUri: String,
        val width: Int,
        val height: Int
    )

    private fun compressImageFromUri(context: Context, uri: Uri): EncodedImage? {
        val resolver = context.contentResolver
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > 1400) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val sampled = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val oriented = applyExifOrientation(sampled, orientation)
        if (oriented !== sampled) {
            sampled.recycle()
        }

        var working = scaleToMaxDimension(oriented, 900)
        if (working !== oriented) {
            oriented.recycle()
        }

        return try {
            var bytes = compressJpeg(working, 78)
            if (bytes.size > TARGET_MAX_BYTES) {
                bytes = compressJpeg(working, 62)
            }
            if (bytes.size > TARGET_MAX_BYTES) {
                bytes = compressJpeg(working, 48)
            }
            if (bytes.size > TARGET_MAX_BYTES) {
                val smaller = scaleToMaxDimension(working, 640)
                if (smaller !== working) {
                    working.recycle()
                    working = smaller
                }
                bytes = compressJpeg(working, 56)
            }
            if (bytes.size > TARGET_MAX_BYTES) {
                bytes = compressJpeg(working, 40)
            }

            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val dataUri = "$JPEG_DATA_URI_PREFIX$b64"
            if (dataUri.length > RULE_MAX_DATA_URI_LENGTH) {
                throw IllegalStateException("Selected photo is too large even after compression.")
            }

            EncodedImage(
                bytes = bytes,
                dataUri = dataUri,
                width = working.width.coerceIn(1, 4096),
                height = working.height.coerceIn(1, 4096)
            )
        } finally {
            working.recycle()
        }
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    private fun scaleToMaxDimension(src: Bitmap, maxDim: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxDim || longest <= 0) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val TAG = "MediaRepository"
        const val MEDIA_PREFIX = "media:"
        private const val JPEG_DATA_URI_PREFIX = "data:image/jpeg;base64,"
        private const val TARGET_MAX_BYTES = 165_000
        private const val RULE_MAX_DATA_URI_LENGTH = 260_000

        fun extractMediaId(imageKey: String): String? =
            if (imageKey.startsWith(MEDIA_PREFIX)) {
                imageKey.removePrefix(MEDIA_PREFIX).trim().takeIf { it.isNotEmpty() }
            } else {
                null
            }

        suspend fun loadMediaBytes(db: FirebaseFirestore, mediaId: String): ByteArray? {
            CloudMediaCache.get(mediaId)?.let { return it }
            return withContext(Dispatchers.IO) {
                try {
                    val snap = db.collection("media").document(mediaId).get().await()
                    if (!snap.exists()) return@withContext null
                    val dataUri = snap.getString("dataUri") ?: return@withContext null
                    val commaIdx = dataUri.indexOf(',')
                    val rawBase64 = if (commaIdx >= 0) dataUri.substring(commaIdx + 1) else dataUri
                    val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
                    if (bytes.isNotEmpty()) {
                        CloudMediaCache.put(mediaId, bytes)
                        bytes
                    } else {
                        null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to load media/$mediaId", e)
                    null
                }
            }
        }
    }
}
