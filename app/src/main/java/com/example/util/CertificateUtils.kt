package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.model.CertificateType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class CertificateExportResult(
    val displayPath: String,
    val contentUri: Uri?
)

data class CertificateSponsorSpec(
    val label: String,
    @param:DrawableRes val drawableRes: Int,
    val isCenterMain: Boolean,
    val isCircularEmblem: Boolean,
    val xOffsetRatioFromBandCenter: Float
)

data class TrimBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left + 1).coerceAtLeast(1)
    val height: Int get() = (bottom - top + 1).coerceAtLeast(1)
}

data class FittedLogoDimensions(
    val width: Float,
    val height: Float
)

object CertificateUtils {

    const val ORGANIZER_FIXED_CREDIT_HOURS = 24.0
    const val ORGANIZER_CREDIT_LABEL = "24 Hours"
    private const val EXPORT_WIDTH = 2480
    private const val EXPORT_HEIGHT = 1630
    private const val NAME_CENTER_X_RATIO = 0.6262f
    private const val NAME_BASELINE_Y_RATIO = 0.470f
    private const val NAME_MAX_WIDTH_RATIO = 0.485f
    private const val CREDIT_CENTER_X_RATIO = 0.1585f
    private const val CREDIT_CENTER_Y_RATIO = 0.7767f
    private const val CREDIT_MAX_WIDTH_RATIO = 0.155f

    const val SPONSOR_BAND_LEFT_RATIO = 0.405f
    const val SPONSOR_BAND_TOP_RATIO = 0.878f
    const val SPONSOR_BAND_RIGHT_RATIO = 0.953f
    const val SPONSOR_BAND_BOTTOM_RATIO = 0.974f
    const val SPONSOR_BAND_CORNER_RADIUS_RATIO = 0.011f
    const val SPONSOR_FLANK_DIAMETER_RATIO = 0.076f
    const val SPONSOR_CENTER_DIAMETER_RATIO = 0.108f

    val certificateSponsors: List<CertificateSponsorSpec> = listOf(
        CertificateSponsorSpec(
            label = "Lama Medical",
            drawableRes = R.drawable.sponsor_lama_medical,
            isCenterMain = false,
            isCircularEmblem = false,
            xOffsetRatioFromBandCenter = -0.395f
        ),
        CertificateSponsorSpec(
            label = "OOMED Pathology Lab",
            drawableRes = R.drawable.sponsor_oomed_pathology,
            isCenterMain = false,
            isCircularEmblem = true,
            xOffsetRatioFromBandCenter = -0.205f
        ),
        CertificateSponsorSpec(
            label = "Arab Engineers",
            drawableRes = R.drawable.sponsor_arab_engineers,
            isCenterMain = true,
            isCircularEmblem = false,
            xOffsetRatioFromBandCenter = 0.0f
        ),
        CertificateSponsorSpec(
            label = "Dual Implant",
            drawableRes = R.drawable.sponsor_dual_implant,
            isCenterMain = false,
            isCircularEmblem = false,
            xOffsetRatioFromBandCenter = 0.205f
        ),
        CertificateSponsorSpec(
            label = "Ancorage Dental",
            drawableRes = R.drawable.sponsor_ancorage_dental,
            isCenterMain = false,
            isCircularEmblem = false,
            xOffsetRatioFromBandCenter = 0.395f
        )
    )

    fun formatCreditHoursLabel(
        creditHours: Double,
        certificateType: CertificateType = CertificateType.PARTICIPATION
    ): String {
        return when (certificateType) {
            CertificateType.SPEAKER -> ""
            CertificateType.ORGANIZER -> ORGANIZER_CREDIT_LABEL
            CertificateType.PARTICIPATION -> {
                if (creditHours <= 0.0) ""
                else {
                    val clean = QrCodeUtils.formatHoursNumber(creditHours)
                    if (clean == "0") "" else "$clean Hrs"
                }
            }
        }
    }

    fun computeTrimBounds(pixels: IntArray, width: Int, height: Int): TrimBounds {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return TrimBounds(0, 0, max(0, width - 1), max(0, height - 1))
        }
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val argb = pixels[rowOffset + x]
                val alpha = (argb ushr 24) and 0xFF
                if (alpha <= 20) continue
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                if (r < 240 || g < 240 || b < 240) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return TrimBounds(0, 0, width - 1, height - 1)
        }

        val pad = if (min(width, height) >= 64) 2 else 0
        return TrimBounds(
            left = (minX - pad).coerceAtLeast(0),
            top = (minY - pad).coerceAtLeast(0),
            right = (maxX + pad).coerceAtMost(width - 1),
            bottom = (maxY + pad).coerceAtMost(height - 1)
        )
    }

    fun trimExcessWhitespace(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 1 || h <= 1) return source
        val argbSource = if (source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val pixels = IntArray(w * h)
        argbSource.getPixels(pixels, 0, w, 0, 0, w, h)
        val bounds = computeTrimBounds(pixels, w, h)
        val trimmed = Bitmap.createBitmap(
            argbSource,
            bounds.left,
            bounds.top,
            bounds.width,
            bounds.height
        )
        if (argbSource !== source && !argbSource.isRecycled) {
            argbSource.recycle()
        }
        return trimmed
    }

    fun loadTrimmedSponsorLogos(
        context: Context,
        maxSampleDim: Int = 0
    ): List<Pair<CertificateSponsorSpec, Bitmap>> {
        return certificateSponsors.mapNotNull { spec ->
            val raw = decodeSponsorBitmap(context, spec.drawableRes, maxSampleDim) ?: return@mapNotNull null
            val trimmed = trimExcessWhitespace(raw)
            if (trimmed !== raw && !raw.isRecycled) {
                raw.recycle()
            }
            spec to trimmed
        }
    }

    private fun decodeSponsorBitmap(
        context: Context,
        @DrawableRes drawableRes: Int,
        maxSampleDim: Int
    ): Bitmap? {
        if (maxSampleDim <= 0) {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            return BitmapFactory.decodeResource(context.resources, drawableRes, opts)
        }
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
        var sampleSize = 1
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxDim / (sampleSize * 2) >= maxSampleDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = sampleSize
        }
        return BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
    }

    fun computeFittedLogoSize(
        logoWidth: Int,
        logoHeight: Int,
        circleDiameter: Float,
        isCircularEmblem: Boolean
    ): FittedLogoDimensions {
        if (logoWidth <= 0 || logoHeight <= 0 || circleDiameter <= 0f) {
            val fallback = (circleDiameter * 0.72f).coerceAtLeast(1f)
            return FittedLogoDimensions(fallback, fallback)
        }
        val aspect = logoWidth.toFloat() / logoHeight.toFloat()
        if (isCircularEmblem) {
            val maxDim = circleDiameter * 0.80f
            return if (aspect >= 1f) {
                FittedLogoDimensions(maxDim, maxDim / aspect)
            } else {
                FittedLogoDimensions(maxDim * aspect, maxDim)
            }
        }
        val usableRadius = (circleDiameter * 0.5f) * 0.84f
        val targetWidth = (2f * usableRadius) / sqrt(1f + 1f / (aspect * aspect))
        val targetHeight = targetWidth / aspect
        return FittedLogoDimensions(targetWidth, targetHeight)
    }

    fun renderCertificateBitmap(
        context: Context,
        recipientName: String,
        creditHours: Double,
        certificateType: CertificateType = CertificateType.PARTICIPATION
    ): Bitmap {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
        }
        val rawTemplate = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_certificate_template_5th_idc,
            opts
        )
        val output = Bitmap.createBitmap(EXPORT_WIDTH, EXPORT_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (rawTemplate != null) {
            val destRect = Rect(0, 0, EXPORT_WIDTH, EXPORT_HEIGHT)
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(rawTemplate, null, destRect, bitmapPaint)
            if (!rawTemplate.isRecycled) {
                rawTemplate.recycle()
            }
        } else {
            canvas.drawColor(android.graphics.Color.WHITE)
        }

        val navyInk = android.graphics.Color.rgb(10, 36, 68)
        val isSpeakerCertificate = certificateType == CertificateType.SPEAKER
        val isOrganizerCertificate = certificateType == CertificateType.ORGANIZER

        if (isSpeakerCertificate) {
            // 1. Cover "Certificate of Participation" heading and draw "Certificate of Speaker"
            val headingLeft = EXPORT_WIDTH * 0.3266f
            val headingTop = EXPORT_HEIGHT * 0.2528f
            val headingRight = EXPORT_WIDTH * 0.9274f
            val headingBottom = EXPORT_HEIGHT * 0.3399f
            val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(254, 254, 254)
                style = Paint.Style.FILL
            }
            canvas.drawRect(headingLeft, headingTop, headingRight, headingBottom, paperPaint)

            val headingText = "Certificate of Speaker"
            val maxHeadingWidth = (headingRight - headingLeft) * 0.94f
            var headingSizePx = EXPORT_HEIGHT * 0.062f
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = navyInk
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = headingSizePx
            }
            while (headingPaint.measureText(headingText) > maxHeadingWidth && headingSizePx > EXPORT_HEIGHT * 0.03f) {
                headingSizePx -= 2f
                headingPaint.textSize = headingSizePx
            }
            val hFm = headingPaint.fontMetrics
            val headingCenterY = (headingTop + headingBottom) / 2f
            val headingBaselineY = headingCenterY - (hFm.ascent + hFm.descent) / 2f
            canvas.drawText(
                headingText,
                EXPORT_WIDTH * NAME_CENTER_X_RATIO,
                headingBaselineY,
                headingPaint
            )

            // 2. Mask out the CREDIT HOURS gold-bordered white box on the left navy sidebar
            val maskLeft = EXPORT_WIDTH * 0.0637f
            val maskTop = EXPORT_HEIGHT * 0.7141f
            val maskRight = EXPORT_WIDTH * 0.2524f
            val maskBottom = EXPORT_HEIGHT * 0.8294f
            val sidebarMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    maskLeft,
                    0f,
                    maskRight,
                    0f,
                    intArrayOf(
                        android.graphics.Color.rgb(1, 31, 61),
                        android.graphics.Color.rgb(1, 29, 58),
                        android.graphics.Color.rgb(1, 50, 84)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val maskRadius = EXPORT_WIDTH * 0.012f
            canvas.drawRoundRect(
                RectF(maskLeft, maskTop, maskRight, maskBottom),
                maskRadius,
                maskRadius,
                sidebarMaskPaint
            )
        } else if (isOrganizerCertificate) {
            // Cover "has participated in the" and draw "organizer in the"
            val phraseLeft = EXPORT_WIDTH * 0.4677f
            val phraseTop = EXPORT_HEIGHT * 0.5031f
            val phraseRight = EXPORT_WIDTH * 0.7839f
            val phraseBottom = EXPORT_HEIGHT * 0.5497f
            val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(254, 254, 254)
                style = Paint.Style.FILL
            }
            canvas.drawRect(phraseLeft, phraseTop, phraseRight, phraseBottom, paperPaint)

            val phraseText = "organizer in the"
            val phraseSizePx = EXPORT_HEIGHT * 0.0255f
            val phrasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = navyInk
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                textSize = phraseSizePx
            }
            val pFm = phrasePaint.fontMetrics
            val phraseCenterY = EXPORT_HEIGHT * 0.5280f
            val phraseBaselineY = phraseCenterY - (pFm.ascent + pFm.descent) / 2f
            canvas.drawText(
                phraseText,
                EXPORT_WIDTH * NAME_CENTER_X_RATIO,
                phraseBaselineY,
                phrasePaint
            )
        }

        val defaultFallbackName = when (certificateType) {
            CertificateType.SPEAKER -> "Conference Speaker"
            CertificateType.ORGANIZER -> "Conference Organizer"
            CertificateType.PARTICIPATION -> "Congress Participant"
        }
        val safeName = recipientName.trim().ifBlank { defaultFallbackName }
        val maxNameWidth = EXPORT_WIDTH * NAME_MAX_WIDTH_RATIO
        var nameSizePx = EXPORT_HEIGHT * 0.043f
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyInk
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = nameSizePx
        }
        while (namePaint.measureText(safeName) > maxNameWidth && nameSizePx > EXPORT_HEIGHT * 0.022f) {
            nameSizePx -= 2f
            namePaint.textSize = nameSizePx
        }
        canvas.drawText(
            safeName,
            EXPORT_WIDTH * NAME_CENTER_X_RATIO,
            EXPORT_HEIGHT * NAME_BASELINE_Y_RATIO,
            namePaint
        )

        if (!isSpeakerCertificate) {
            val creditLabel = formatCreditHoursLabel(creditHours, certificateType)
            if (creditLabel.isNotBlank()) {
                val maxCreditWidth = EXPORT_WIDTH * CREDIT_MAX_WIDTH_RATIO
                var creditSizePx = if (isOrganizerCertificate) EXPORT_HEIGHT * 0.0265f else EXPORT_HEIGHT * 0.029f
                val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = navyInk
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    textSize = creditSizePx
                }
                while (creditPaint.measureText(creditLabel) > maxCreditWidth && creditSizePx > EXPORT_HEIGHT * 0.017f) {
                    creditSizePx -= 1.5f
                    creditPaint.textSize = creditSizePx
                }
                val fm = creditPaint.fontMetrics
                val creditCenterY = EXPORT_HEIGHT * CREDIT_CENTER_Y_RATIO
                val baselineY = creditCenterY - (fm.ascent + fm.descent) / 2f
                canvas.drawText(
                    creditLabel,
                    EXPORT_WIDTH * CREDIT_CENTER_X_RATIO,
                    baselineY,
                    creditPaint
                )
            }
        }

        drawSponsorBand(context, canvas)

        return output
    }

    private fun drawSponsorBand(context: Context, canvas: Canvas) {
        val bandRect = RectF(
            EXPORT_WIDTH * SPONSOR_BAND_LEFT_RATIO,
            EXPORT_HEIGHT * SPONSOR_BAND_TOP_RATIO,
            EXPORT_WIDTH * SPONSOR_BAND_RIGHT_RATIO,
            EXPORT_HEIGHT * SPONSOR_BAND_BOTTOM_RATIO
        )
        val bandCorner = EXPORT_WIDTH * SPONSOR_BAND_CORNER_RADIUS_RATIO

        val bandFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(255, 253, 249)
            style = Paint.Style.FILL
        }
        val bandStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            shader = LinearGradient(
                bandRect.left,
                bandRect.top,
                bandRect.right,
                bandRect.bottom,
                intArrayOf(
                    android.graphics.Color.rgb(184, 134, 42),
                    android.graphics.Color.rgb(218, 178, 86),
                    android.graphics.Color.rgb(184, 134, 42)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bandRect, bandCorner, bandCorner, bandFillPaint)
        canvas.drawRoundRect(bandRect, bandCorner, bandCorner, bandStrokePaint)

        val bandCenterX = bandRect.centerX()
        val bandCenterY = bandRect.centerY()
        val bandWidth = bandRect.width()

        val circleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val sponsorBitmaps = loadTrimmedSponsorLogos(context, maxSampleDim = 0)
        try {
            // Draw flanking medallions first, then center main sponsor medallion on top
            val ordered = sponsorBitmaps.sortedBy { it.first.isCenterMain }
            for ((spec, bitmap) in ordered) {
                val diameter = EXPORT_HEIGHT * if (spec.isCenterMain) {
                    SPONSOR_CENTER_DIAMETER_RATIO
                } else {
                    SPONSOR_FLANK_DIAMETER_RATIO
                }
                val radius = diameter / 2f
                val cx = bandCenterX + bandWidth * spec.xOffsetRatioFromBandCenter

                if (spec.isCenterMain) {
                    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(32, 181, 133, 42)
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(cx, bandCenterY + 2f, radius + 4f, haloPaint)
                }

                canvas.drawCircle(cx, bandCenterY, radius, circleFillPaint)

                val fitted = computeFittedLogoSize(
                    logoWidth = bitmap.width,
                    logoHeight = bitmap.height,
                    circleDiameter = diameter,
                    isCircularEmblem = spec.isCircularEmblem
                )
                val destRect = RectF(
                    cx - fitted.width / 2f,
                    bandCenterY - fitted.height / 2f,
                    cx + fitted.width / 2f,
                    bandCenterY + fitted.height / 2f
                )

                val saveCount = canvas.save()
                val clipPath = Path().apply {
                    addCircle(cx, bandCenterY, radius * 0.94f, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(bitmap, null, destRect, bitmapPaint)
                canvas.restoreToCount(saveCount)

                val circleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (spec.isCenterMain) 4.2f else 2.6f
                    color = if (spec.isCenterMain) {
                        android.graphics.Color.rgb(181, 133, 42)
                    } else {
                        android.graphics.Color.rgb(212, 175, 55)
                    }
                }
                canvas.drawCircle(cx, bandCenterY, radius, circleStrokePaint)
            }
        } finally {
            for ((_, bmp) in sponsorBitmaps) {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    suspend fun saveCertificatePng(
        context: Context,
        recipientName: String,
        creditHours: Double,
        certificateCode: String,
        certificateType: CertificateType = CertificateType.PARTICIPATION
    ): Result<CertificateExportResult> = withContext(Dispatchers.IO) {
        var rendered: Bitmap? = null
        try {
            rendered = renderCertificateBitmap(context, recipientName, creditHours, certificateType)
            val safeSlug = recipientName
                .trim()
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "participant" }
                .take(36)
            val codeSlug = certificateCode
                .trim()
                .replace(Regex("[^A-Za-z0-9_-]"), "")
                .ifBlank { "IDC5" }
            val fileName = "5th_IDC_Hurghada_${safeSlug}_${codeSlug}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/5th-IDC-Hurghada"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create PNG in Pictures."))

                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        check(rendered.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            "Failed to encode certificate PNG."
                        }
                    } ?: error("Unable to open image output stream.")

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                Result.success(
                    CertificateExportResult(
                        displayPath = "Pictures/5th-IDC-Hurghada/$fileName",
                        contentUri = uri
                    )
                )
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val outDir = File(baseDir, "5th-IDC-Hurghada").apply { mkdirs() }
                val outFile = File(outDir, fileName)
                FileOutputStream(outFile).use { stream ->
                    check(rendered.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        "Failed to encode certificate PNG."
                    }
                }
                Result.success(
                    CertificateExportResult(
                        displayPath = outFile.absolutePath,
                        contentUri = null
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            rendered?.let {
                if (!it.isRecycled) it.recycle()
            }
        }
    }
}
