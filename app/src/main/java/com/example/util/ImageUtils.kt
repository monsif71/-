package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

object ImageUtils {

    private const val TARGET_SIZE_PX = 256
    private const val MAX_BASE64_CHARS = 140_000
    private const val BANNER_MAX_WIDTH = 720
    private const val BANNER_MAX_BASE64_CHARS = 200_000

    suspend fun processBannerToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val orientation = resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Unable to read selected background image."))
                }

                var sampleSize = 1
                while (bounds.outWidth / (sampleSize * 2) >= BANNER_MAX_WIDTH) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode background image."))

                val oriented = applyExifOrientation(decoded, orientation)
                if (oriented !== decoded) {
                    decoded.recycle()
                }

                val targetW = min(oriented.width, BANNER_MAX_WIDTH)
                val targetH = ((oriented.height.toFloat() / oriented.width.toFloat()) * targetW.toFloat())
                    .toInt()
                    .coerceAtLeast(1)

                val scaled = if (oriented.width != targetW || oriented.height != targetH) {
                    Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                        if (it !== oriented) oriented.recycle()
                    }
                } else {
                    oriented
                }

                var encodedDataUri = ""
                val qualities = intArrayOf(80, 68, 56, 44, 34, 24)
                val out = ByteArrayOutputStream()
                for (q in qualities) {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/jpeg;base64,$b64"
                    encodedDataUri = candidate
                    if (candidate.length <= BANNER_MAX_BASE64_CHARS) {
                        break
                    }
                }
                scaled.recycle()

                if (encodedDataUri.length > BANNER_MAX_BASE64_CHARS) {
                    return@withContext Result.failure(IllegalArgumentException("Background image is too large; please pick a smaller image or HTTPS link."))
                }
                Result.success(encodedDataUri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun processPortraitToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver

                val orientation = resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))
                }

                var sampleSize = 1
                val minSide = min(bounds.outWidth, bounds.outHeight)
                while (minSide / (sampleSize * 2) >= TARGET_SIZE_PX) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode selected image."))

                val oriented = applyExifOrientation(decoded, orientation)
                if (oriented !== decoded) {
                    decoded.recycle()
                }

                val cropSize = min(oriented.width, oriented.height)
                val cropX = ((oriented.width - cropSize) / 2).coerceAtLeast(0)
                val cropY = ((oriented.height - cropSize) / 2).coerceAtLeast(0)
                val squared = Bitmap.createBitmap(oriented, cropX, cropY, cropSize, cropSize)
                if (squared !== oriented) {
                    oriented.recycle()
                }

                val scaled = if (squared.width != TARGET_SIZE_PX || squared.height != TARGET_SIZE_PX) {
                    Bitmap.createScaledBitmap(squared, TARGET_SIZE_PX, TARGET_SIZE_PX, true).also {
                        if (it !== squared) squared.recycle()
                    }
                } else {
                    squared
                }

                var encodedDataUri = ""
                val qualities = intArrayOf(82, 70, 58, 45, 34)
                val out = ByteArrayOutputStream()
                for (q in qualities) {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/jpeg;base64,$b64"
                    encodedDataUri = candidate
                    if (candidate.length <= MAX_BASE64_CHARS) {
                        break
                    }
                }
                scaled.recycle()

                if (encodedDataUri.length > MAX_BASE64_CHARS) {
                    return@withContext Result.failure(IllegalArgumentException("Compressed image exceeded size limit."))
                }
                Result.success(encodedDataUri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun decodeDataUriToImageBitmap(dataUri: String): ImageBitmap? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex <= 0 || commaIndex >= dataUri.lastIndex) return null
        return try {
            val base64Part = dataUri.substring(commaIndex + 1)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
