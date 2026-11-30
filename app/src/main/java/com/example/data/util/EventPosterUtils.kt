package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.theme.DarkObsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object EventPosterUtils {
    private const val MAX_DIMENSION_PX = 720
    private const val FALLBACK_DIMENSION_PX = 520
    private const val TINY_DIMENSION_PX = 380
    private const val TARGET_MAX_BYTES = 200_000
    private const val HARD_MAX_BYTES = 260_000

    suspend fun encodePosterUriToDataUrl(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                try {
                    resolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Photo Picker URIs grant temporary read access without persistable flags
                }

                val decoded = decodeBitmapSafely(context, uri)
                    ?: throw IllegalArgumentException("Unable to decode selected image. Please choose a JPG, PNG, or WEBP file.")

                var working = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
                if (working !== decoded) {
                    decoded.recycle()
                }

                var quality = 78
                var bytes = compressJpeg(working, quality)
                while (bytes.size > TARGET_MAX_BYTES && quality > 38) {
                    quality -= 13
                    bytes = compressJpeg(working, quality)
                }

                if (bytes.size > TARGET_MAX_BYTES) {
                    val smaller = scaleDownIfNeeded(working, FALLBACK_DIMENSION_PX)
                    if (smaller !== working) {
                        working.recycle()
                        working = smaller
                    }
                    quality = 52
                    bytes = compressJpeg(working, quality)
                    while (bytes.size > TARGET_MAX_BYTES && quality > 34) {
                        quality -= 10
                        bytes = compressJpeg(working, quality)
                    }
                }

                if (bytes.size > HARD_MAX_BYTES) {
                    val tiny = scaleDownIfNeeded(working, TINY_DIMENSION_PX)
                    if (tiny !== working) {
                        working.recycle()
                        working = tiny
                    }
                    bytes = compressJpeg(working, 38)
                }

                working.recycle()

                if (bytes.isEmpty()) {
                    throw IllegalArgumentException("Processed image was empty. Please select another image.")
                }

                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/jpeg;base64,$b64"
            }.onFailure { err ->
                Log.w("EventPosterUtils", "Poster encode failed for $uri: ${err.message}", err)
            }
        }

    private fun decodeBitmapSafely(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = max(info.size.width, info.size.height)
                    if (largest > MAX_DIMENSION_PX) {
                        val sample = max(1, largest / MAX_DIMENSION_PX)
                        decoder.setTargetSampleSize(sample)
                    }
                }
            } catch (e: Exception) {
                Log.w("EventPosterUtils", "ImageDecoder fallback for $uri: ${e.message}")
            }
        }

        // Single-read fallback: prevents one-shot ContentProvider streams from failing on a second open
        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            stream.readBytes()
        } ?: return null

        if (rawBytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(
            bounds.outWidth,
            bounds.outHeight,
            MAX_DIMENSION_PX,
            MAX_DIMENSION_PX
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
    }

    fun decodePosterBitmap(posterUrl: String): ImageBitmap? {
        if (posterUrl.isBlank()) return null
        return try {
            val base64Part = if (posterUrl.startsWith("data:image", ignoreCase = true)) {
                val commaIdx = posterUrl.indexOf(',')
                if (commaIdx == -1) return null
                posterUrl.substring(commaIdx + 1)
            } else if (!posterUrl.startsWith("http://", ignoreCase = true) &&
                !posterUrl.startsWith("https://", ignoreCase = true)
            ) {
                posterUrl
            } else {
                return null
            }
            val raw = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / largest.toFloat()
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }
}

@Composable
fun EventPosterImage(
    posterUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (posterUrl.isBlank()) return

    val isHttp = posterUrl.startsWith("http://", ignoreCase = true) ||
        posterUrl.startsWith("https://", ignoreCase = true)

    if (isHttp) {
        AsyncImage(
            model = posterUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
                .fillMaxWidth()
                .background(DarkObsidian)
        )
    } else {
        val bitmap = remember(posterUrl) { EventPosterUtils.decodePosterBitmap(posterUrl) }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
                    .fillMaxWidth()
                    .background(DarkObsidian)
            )
        } else {
            Box(modifier = modifier.background(DarkObsidian))
        }
    }
}
