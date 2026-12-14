package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.CheckinRecord
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

object QrCodeUtils {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val navy = Color.rgb(11, 31, 56)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) navy else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractTicketCode(rawQr: String): String {
        val trimmed = rawQr.trim()
        val regex = Regex("IDC5-[A-Z0-9]{4,10}", RegexOption.IGNORE_CASE)
        return regex.find(trimmed)?.value?.uppercase(Locale.US) ?: trimmed.uppercase(Locale.US)
    }

    fun formatTimestamp(date: Date?): String {
        if (date == null) return "Just now"
        return SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(date)
    }

    fun calculateVisitDuration(
        checkedInAt: Date?,
        checkedOutAtMillis: Long = System.currentTimeMillis()
    ): Pair<Long, Double> {
        val startMillis = checkedInAt?.time ?: checkedOutAtMillis
        val elapsedMillis = (checkedOutAtMillis - startMillis).coerceAtLeast(0L)
        val durationMinutes = (elapsedMillis / 60_000L).coerceIn(0L, 4320L)
        val rawHours = ((elapsedMillis.toDouble() / 3_600_000.0) * 100.0).roundToInt() / 100.0
        val durationHours = rawHours.coerceIn(0.0, 72.0)
        return durationMinutes to durationHours
    }

    fun roundHours(hours: Double): Double =
        ((hours.coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0).coerceIn(0.0, 100.0)

    fun formatHoursNumber(hours: Double): String {
        val rounded = (hours.coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0
        if (rounded <= 0.0) return "0"
        val formatted = String.format(Locale.US, "%.2f", rounded)
            .trimEnd('0')
            .trimEnd('.')
        return if (formatted.isBlank()) "0" else formatted
    }

    fun formatDurationCompact(minutes: Long, hours: Double): String {
        return if (minutes < 60L) {
            "${minutes}m (${formatHoursNumber(hours)}h)"
        } else {
            val wholeHrs = minutes / 60L
            val remMins = minutes % 60L
            if (remMins == 0L) "${wholeHrs}h (${formatHoursNumber(hours)} hrs)"
            else "${wholeHrs}h ${remMins}m (${formatHoursNumber(hours)} hrs)"
        }
    }

    fun sumCompletedAttendanceHours(
        attendeeUid: String,
        records: List<CheckinRecord>
    ): Double {
        if (attendeeUid.isBlank()) return 0.0
        val total = records
            .filter { it.attendeeUid == attendeeUid && it.isCheckedOut }
            .sumOf { it.durationHours.coerceAtLeast(0.0) }
        return roundHours(total)
    }

    /**
     * Rounds total attended hours up to the next whole number and multiplies by 2.
     * Example: 2.5 attended hours -> ceil(2.5) = 3 -> 3 * 2 = 6 Hrs.
     */
    fun calculateCreditHours(attendedHours: Double): Double {
        val cleanAttended = roundHours(attendedHours)
        if (cleanAttended <= 0.0) return 0.0
        val roundedUpWhole = ceil(cleanAttended).toInt()
        return (roundedUpWhole * 2).toDouble().coerceIn(0.0, 100.0)
    }

    fun activeVisitForAttendee(
        attendeeUid: String,
        records: List<CheckinRecord>,
        preferredSessionId: String? = null
    ): CheckinRecord? {
        if (attendeeUid.isBlank()) return null
        val activeVisits = records
            .filter { it.attendeeUid == attendeeUid && it.isActiveVisit }
            .sortedByDescending { it.checkedInAt?.toDate()?.time ?: 0L }
        if (activeVisits.isEmpty()) return null
        val cleanPreferred = preferredSessionId?.takeIf { it.isNotBlank() }
        return if (cleanPreferred != null) {
            activeVisits.firstOrNull { it.sessionId == cleanPreferred } ?: activeVisits.firstOrNull()
        } else {
            activeVisits.firstOrNull()
        }
    }

    fun buildAttendanceCsv(records: List<CheckinRecord>): String {
        val header = "TicketCode,AttendeeName,AttendeeEmail,SessionType,SessionTitle,Hall,VisitStatus,Method,OrganizerEmail,CheckedInAt,CheckedOutAt,DurationMinutes,DurationHours,CheckedOutByEmail"
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val rows = records.map { rec ->
            val inStr = rec.checkedInAt?.toDate()?.let { dateFormat.format(it) } ?: ""
            val outStr = rec.checkedOutAt?.toDate()?.let { dateFormat.format(it) } ?: ""
            listOf(
                rec.ticketCode,
                rec.attendeeName,
                rec.attendeeEmail,
                rec.sessionType,
                rec.sessionTitle,
                rec.hall,
                rec.visitStatus,
                rec.checkInMethod,
                rec.organizerEmail,
                inStr,
                outStr,
                rec.durationMinutes.toString(),
                formatHoursNumber(rec.durationHours),
                rec.checkedOutByEmail
            ).joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
