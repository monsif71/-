package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CheckinRecord
import com.example.data.model.DeanAccess
import com.example.data.model.Organizer
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ReportRoleFilter(val label: String) {
    ALL("All Accounts"),
    GUESTS("Guests Only"),
    ORGANIZERS("Organizers Only")
}

data class RegistrationReportRow(
    val uid: String,
    val fullName: String,
    val email: String,
    val ticketCode: String,
    val role: UserRole,
    val approvalStatus: ApprovalStatus,
    val completedVisits: Int,
    val totalAttendanceHours: Double,
    val creditHours: Double,
    val approvedByDisplay: String
)

data class PdfReportExportResult(
    val fileName: String,
    val displayPath: String,
    val contentUri: Uri?,
    val rowCount: Int,
    val pageCount: Int
)

object ReportPdfUtils {

    private const val PAGE_WIDTH = 842  // A4 Landscape (points)
    private const val PAGE_HEIGHT = 595
    private const val MARGIN_X = 32f
    private const val HEADER_TOP_Y = 26f
    private const val FOOTER_Y = 574f

    fun buildReportRows(
        attendees: List<AttendeeProfile>,
        checkins: List<CheckinRecord>,
        notifications: List<StaffNotification>,
        organizers: List<Organizer>,
        authorizedDeans: List<DeanAccess> = emptyList()
    ): List<RegistrationReportRow> {
        val notifByUid = notifications.associateBy { it.applicantUid.ifBlank { it.id } }
        val organizerEmails = organizers.map { it.email.trim().lowercase(Locale.US) }.toSet()
        val deanEmails = authorizedDeans.map { it.email.trim().lowercase(Locale.US) }.toSet() +
            setOf("dr.monsif@gmail.com")

        // Map email -> display name so "Approved By" shows human names alongside emails
        val emailToName = mutableMapOf<String, String>()
        attendees.forEach { profile ->
            val key = profile.email.trim().lowercase(Locale.US)
            if (key.isNotBlank() && profile.fullName.isNotBlank()) {
                emailToName[key] = profile.fullName.trim()
            }
        }
        organizers.forEach { org ->
            val key = org.email.trim().lowercase(Locale.US)
            if (key.isNotBlank() && org.name.isNotBlank()) {
                emailToName.putIfAbsent(key, org.name.trim())
            }
        }

        val visitsByUid = checkins.groupBy { it.attendeeUid }
        val rows = mutableListOf<RegistrationReportRow>()
        val seenUids = mutableSetOf<String>()

        attendees.forEach { profile ->
            val uid = profile.uid.ifBlank { profile.id }
            val emailLower = profile.email.trim().lowercase(Locale.US)
            val isDeanAccount = profile.requestedRoleEnum == UserRole.DEAN ||
                emailLower in deanEmails ||
                profile.nationalId == "DEAN-ADMIN"
            if (isDeanAccount) return@forEach

            seenUids.add(uid)
            val notif = notifByUid[uid]
            val isOrganizer = profile.requestedRoleEnum == UserRole.ORGANIZER ||
                notif?.requestedRoleEnum == UserRole.ORGANIZER ||
                emailLower in organizerEmails
            val role = if (isOrganizer) UserRole.ORGANIZER else UserRole.GUEST

            val attendeeVisits = visitsByUid[uid].orEmpty()
            val completedVisits = attendeeVisits.count { it.isCheckedOut }
            val totalAttendance = QrCodeUtils.sumCompletedAttendanceHours(uid, attendeeVisits)
            val creditHours = if (isOrganizer) {
                CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
            } else {
                QrCodeUtils.calculateCreditHours(totalAttendance)
            }

            val status = profile.approvalStatusEnum
            val rawReviewer = profile.reviewedBy.trim()
                .ifBlank { notif?.reviewedBy?.trim().orEmpty() }
            val approvedBy = formatApproverLabel(
                rawReviewer = rawReviewer,
                status = status,
                isPreAuthorizedOrganizer = isOrganizer && emailLower in organizerEmails,
                emailToName = emailToName,
                deanEmails = deanEmails
            )

            rows.add(
                RegistrationReportRow(
                    uid = uid,
                    fullName = profile.fullName.ifBlank { notif?.applicantName.orEmpty().ifBlank { "Unnamed Delegate" } },
                    email = profile.email,
                    ticketCode = profile.ticketCode,
                    role = role,
                    approvalStatus = status,
                    completedVisits = completedVisits,
                    totalAttendanceHours = totalAttendance,
                    creditHours = creditHours,
                    approvedByDisplay = approvedBy
                )
            )
        }

        // Include any registration requests present in staffNotifications not yet in users list
        notifications.forEach { notif ->
            val uid = notif.applicantUid.ifBlank { notif.id }
            if (uid in seenUids) return@forEach
            val emailLower = notif.applicantEmail.trim().lowercase(Locale.US)
            if (emailLower in deanEmails) return@forEach

            val isOrganizer = notif.requestedRoleEnum == UserRole.ORGANIZER || emailLower in organizerEmails
            val role = if (isOrganizer) UserRole.ORGANIZER else UserRole.GUEST
            val attendeeVisits = visitsByUid[uid].orEmpty()
            val completedVisits = attendeeVisits.count { it.isCheckedOut }
            val totalAttendance = QrCodeUtils.sumCompletedAttendanceHours(uid, attendeeVisits)
            val creditHours = if (isOrganizer) {
                CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
            } else {
                QrCodeUtils.calculateCreditHours(totalAttendance)
            }
            val approvedBy = formatApproverLabel(
                rawReviewer = notif.reviewedBy.trim(),
                status = notif.approvalStatusEnum,
                isPreAuthorizedOrganizer = isOrganizer && emailLower in organizerEmails,
                emailToName = emailToName,
                deanEmails = deanEmails
            )

            rows.add(
                RegistrationReportRow(
                    uid = uid,
                    fullName = notif.applicantName.ifBlank { "Unnamed Applicant" },
                    email = notif.applicantEmail,
                    ticketCode = "",
                    role = role,
                    approvalStatus = notif.approvalStatusEnum,
                    completedVisits = completedVisits,
                    totalAttendanceHours = totalAttendance,
                    creditHours = creditHours,
                    approvedByDisplay = approvedBy
                )
            )
        }

        return rows.sortedWith(
            compareBy<RegistrationReportRow> { if (it.role == UserRole.ORGANIZER) 0 else 1 }
                .thenBy { it.fullName.lowercase(Locale.US) }
        )
    }

    internal fun formatApproverLabel(
        rawReviewer: String,
        status: ApprovalStatus,
        isPreAuthorizedOrganizer: Boolean,
        emailToName: Map<String, String>,
        deanEmails: Set<String>
    ): String {
        val clean = rawReviewer.trim()
        if (clean.isNotBlank()) {
            val lower = clean.lowercase(Locale.US)
            val name = emailToName[lower]
            val roleSuffix = if (lower in deanEmails) " (Dean)" else ""
            val resolved = when {
                !name.isNullOrBlank() && !name.equals(clean, ignoreCase = true) ->
                    "$name ($clean)$roleSuffix"
                else -> "$clean$roleSuffix"
            }
            return when (status) {
                ApprovalStatus.REJECTED -> "Declined by $resolved"
                ApprovalStatus.APPROVED -> resolved
                ApprovalStatus.PENDING -> "Pending ($resolved)"
            }
        }
        return when (status) {
            ApprovalStatus.PENDING -> "Pending Approval"
            ApprovalStatus.REJECTED -> "Declined"
            ApprovalStatus.APPROVED -> if (isPreAuthorizedOrganizer) {
                "Authorized by Dean"
            } else {
                "Pre-Authorized"
            }
        }
    }

    suspend fun exportRegistrationReportPdf(
        context: Context,
        rows: List<RegistrationReportRow>,
        filterLabel: String
    ): Result<PdfReportExportResult> = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val filterSlug = filterLabel
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "all" }
            val fileName = "5th_IDC_Qena_Report_${filterSlug}_$fileStamp.pdf"

            val pageCount = renderReportPages(
                document = document,
                rows = rows,
                filterLabel = filterLabel,
                generatedAt = timestamp
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/5th-IDC-Reports"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Could not create PDF file in Downloads.")
                    )

                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        document.writeTo(stream)
                    } ?: error("Unable to open PDF output stream.")

                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }

                Result.success(
                    PdfReportExportResult(
                        fileName = fileName,
                        displayPath = "Downloads/5th-IDC-Reports/$fileName",
                        contentUri = uri,
                        rowCount = rows.size,
                        pageCount = pageCount
                    )
                )
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                    ?: context.filesDir
                val outDir = File(baseDir, "5th-IDC-Reports").apply { mkdirs() }
                val outFile = File(outDir, fileName)
                FileOutputStream(outFile).use { stream ->
                    document.writeTo(stream)
                }
                Result.success(
                    PdfReportExportResult(
                        fileName = fileName,
                        displayPath = outFile.absolutePath,
                        contentUri = null,
                        rowCount = rows.size,
                        pageCount = pageCount
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            document.close()
        }
    }

    private fun renderReportPages(
        document: PdfDocument,
        rows: List<RegistrationReportRow>,
        filterLabel: String,
        generatedAt: String
    ): Int {
        val navyColor = Color.rgb(8, 27, 51)
        val goldColor = Color.rgb(200, 162, 74)
        val slateText = Color.rgb(30, 41, 59)
        val mutedText = Color.rgb(100, 116, 139)
        val zebraBg = Color.rgb(248, 250, 252)
        val borderColor = Color.rgb(226, 232, 240)
        val emeraldText = Color.rgb(5, 150, 105)
        val amberText = Color.rgb(180, 83, 9)
        val crimsonText = Color.rgb(185, 28, 28)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = borderColor
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val subCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 7.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        // Column X positions across 778pt usable width (32..810)
        val colNo = MARGIN_X + 6f
        val colName = MARGIN_X + 34f
        val colRole = MARGIN_X + 240f
        val colStatus = MARGIN_X + 314f
        val colHours = MARGIN_X + 394f
        val colApprover = MARGIN_X + 498f
        val tableRight = PAGE_WIDTH - MARGIN_X

        val rowHeight = 32f
        val firstPageTableTop = 148f
        val nextPageTableTop = 82f
        val maxContentBottom = FOOTER_Y - 16f

        val firstPageCapacity = ((maxContentBottom - (firstPageTableTop + 26f)) / rowHeight).toInt().coerceAtLeast(1)
        val nextPageCapacity = ((maxContentBottom - (nextPageTableTop + 26f)) / rowHeight).toInt().coerceAtLeast(1)

        val chunks = mutableListOf<List<RegistrationReportRow>>()
        if (rows.isEmpty()) {
            chunks.add(emptyList())
        } else {
            var idx = 0
            while (idx < rows.size) {
                val cap = if (chunks.isEmpty()) firstPageCapacity else nextPageCapacity
                val end = (idx + cap).coerceAtMost(rows.size)
                chunks.add(rows.subList(idx, end))
                idx = end
            }
        }

        val totalPages = chunks.size
        val guestCount = rows.count { it.role == UserRole.GUEST }
        val organizerCount = rows.count { it.role == UserRole.ORGANIZER }
        val approvedCount = rows.count { it.approvalStatus == ApprovalStatus.APPROVED }
        val totalHoursSum = QrCodeUtils.roundHours(rows.sumOf { it.totalAttendanceHours })

        var globalRowIndex = 0
        chunks.forEachIndexed { pageIndex, pageRows ->
            val pageNumber = pageIndex + 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Page background
            canvas.drawColor(Color.WHITE)

            // Header banner
            val bannerHeight = if (pageIndex == 0) 64f else 42f
            fillPaint.color = navyColor
            canvas.drawRoundRect(
                RectF(MARGIN_X, HEADER_TOP_Y, tableRight, HEADER_TOP_Y + bannerHeight),
                8f,
                8f,
                fillPaint
            )
            // Gold accent strip
            fillPaint.color = goldColor
            canvas.drawRect(
                MARGIN_X,
                HEADER_TOP_Y + bannerHeight - 3f,
                tableRight,
                HEADER_TOP_Y + bannerHeight,
                fillPaint
            )

            canvas.drawText(
                "5th International Dental Congress — Qena University",
                MARGIN_X + 14f,
                HEADER_TOP_Y + 23f,
                titlePaint
            )
            if (pageIndex == 0) {
                canvas.drawText(
                    "REGISTERED GUESTS & ORGANIZERS ATTENDANCE AND APPROVAL REPORT",
                    MARGIN_X + 14f,
                    HEADER_TOP_Y + 41f,
                    subtitlePaint
                )
                canvas.drawText(
                    "Scope: $filterLabel  •  Generated: $generatedAt",
                    MARGIN_X + 14f,
                    HEADER_TOP_Y + 55f,
                    metaPaint
                )

                // Summary Strip on Page 1
                val stripTop = HEADER_TOP_Y + bannerHeight + 10f
                val stripBottom = stripTop + 38f
                val boxGap = 10f
                val boxW = ((tableRight - MARGIN_X) - boxGap * 3) / 4f
                val summaryItems = listOf(
                    "TOTAL REGISTERED" to "${rows.size} ($guestCount Guests / $organizerCount Organizers)",
                    "APPROVED ACCOUNTS" to "$approvedCount of ${rows.size}",
                    "TOTAL ATTENDANCE" to "${QrCodeUtils.formatHoursNumber(totalHoursSum)} Hours",
                    "REPORT DATE" to generatedAt
                )
                summaryItems.forEachIndexed { i, (label, value) ->
                    val left = MARGIN_X + i * (boxW + boxGap)
                    val rect = RectF(left, stripTop, left + boxW, stripBottom)
                    fillPaint.color = zebraBg
                    canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
                    canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
                    val lblPaint = Paint(subCellPaint).apply {
                        color = mutedText
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textSize = 7.2f
                    }
                    canvas.drawText(label, left + 9f, stripTop + 13f, lblPaint)
                    canvas.drawText(
                        ellipsizeText(value, cellBoldPaint, boxW - 18f),
                        left + 9f,
                        stripTop + 29f,
                        cellBoldPaint
                    )
                }
            } else {
                canvas.drawText(
                    "Attendance & Approval Report ($filterLabel)  •  Continued",
                    MARGIN_X + 14f,
                    HEADER_TOP_Y + 35f,
                    metaPaint
                )
            }

            // Table header bar
            val tableTop = if (pageIndex == 0) firstPageTableTop else nextPageTableTop
            val tableHeaderHeight = 24f
            fillPaint.color = navyColor
            canvas.drawRoundRect(
                RectF(MARGIN_X, tableTop, tableRight, tableTop + tableHeaderHeight),
                5f,
                5f,
                fillPaint
            )
            val headerBaseline = tableTop + 15.5f
            canvas.drawText("#", colNo, headerBaseline, tableHeaderPaint)
            canvas.drawText("Name & Email", colName, headerBaseline, tableHeaderPaint)
            canvas.drawText("Role", colRole, headerBaseline, tableHeaderPaint)
            canvas.drawText("Status", colStatus, headerBaseline, tableHeaderPaint)
            canvas.drawText("Attendance Hrs", colHours, headerBaseline, tableHeaderPaint)
            canvas.drawText("Approved By", colApprover, headerBaseline, tableHeaderPaint)

            var currentY = tableTop + tableHeaderHeight
            if (pageRows.isEmpty()) {
                canvas.drawText(
                    "No registered guest or organizer accounts match this report filter.",
                    MARGIN_X + 14f,
                    currentY + 26f,
                    cellPaint
                )
            } else {
                pageRows.forEachIndexed { localIdx, row ->
                    globalRowIndex += 1
                    val rowBottom = currentY + rowHeight
                    if (localIdx % 2 == 1) {
                        fillPaint.color = zebraBg
                        canvas.drawRect(MARGIN_X, currentY, tableRight, rowBottom, fillPaint)
                    }
                    canvas.drawLine(MARGIN_X, rowBottom, tableRight, rowBottom, strokePaint)

                    val primaryY = currentY + 13f
                    val secondaryY = currentY + 24.5f

                    canvas.drawText(globalRowIndex.toString(), colNo, primaryY, cellPaint)

                    canvas.drawText(
                        ellipsizeText(row.fullName, cellBoldPaint, (colRole - colName) - 10f),
                        colName,
                        primaryY,
                        cellBoldPaint
                    )
                    val emailLine = buildString {
                        if (row.ticketCode.isNotBlank()) {
                            append(row.ticketCode)
                            if (row.email.isNotBlank()) append(" • ")
                        }
                        append(row.email)
                    }
                    canvas.drawText(
                        ellipsizeText(emailLine, subCellPaint, (colRole - colName) - 10f),
                        colName,
                        secondaryY,
                        subCellPaint
                    )

                    val rolePaint = Paint(cellBoldPaint).apply {
                        color = if (row.role == UserRole.ORGANIZER) amberText else navyColor
                    }
                    canvas.drawText(row.role.label, colRole, primaryY, rolePaint)

                    val statusPaint = Paint(cellBoldPaint).apply {
                        color = when (row.approvalStatus) {
                            ApprovalStatus.APPROVED -> emeraldText
                            ApprovalStatus.PENDING -> amberText
                            ApprovalStatus.REJECTED -> crimsonText
                        }
                    }
                    canvas.drawText(row.approvalStatus.label, colStatus, primaryY, statusPaint)

                    val attendedText = "${QrCodeUtils.formatHoursNumber(row.totalAttendanceHours)} hrs"
                    val creditText = if (row.role == UserRole.ORGANIZER) {
                        "Credit: 24 Hrs"
                    } else {
                        "${row.completedVisits} visits • Credit: ${QrCodeUtils.formatHoursNumber(row.creditHours)}h"
                    }
                    canvas.drawText(attendedText, colHours, primaryY, cellBoldPaint)
                    canvas.drawText(
                        ellipsizeText(creditText, subCellPaint, (colApprover - colHours) - 8f),
                        colHours,
                        secondaryY,
                        subCellPaint
                    )

                    val approverMaxWidth = (tableRight - colApprover) - 8f
                    val approverLines = wrapTwoLines(row.approvedByDisplay, cellPaint, approverMaxWidth)
                    canvas.drawText(approverLines.first, colApprover, primaryY, cellPaint)
                    if (approverLines.second.isNotBlank()) {
                        canvas.drawText(approverLines.second, colApprover, secondaryY, subCellPaint)
                    }

                    currentY = rowBottom
                }
            }

            // Footer
            canvas.drawLine(MARGIN_X, FOOTER_Y - 10f, tableRight, FOOTER_Y - 10f, strokePaint)
            canvas.drawText(
                "5th IDC Qena University • Official Dean Attendance & Approval Report",
                MARGIN_X,
                FOOTER_Y + 2f,
                footerPaint
            )
            val pageText = "Page $pageNumber of $totalPages"
            val pageTextW = footerPaint.measureText(pageText)
            canvas.drawText(pageText, tableRight - pageTextW, FOOTER_Y + 2f, footerPaint)

            document.finishPage(page)
        }
        return totalPages
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }

    private fun wrapTwoLines(text: String, paint: Paint, maxWidth: Float): Pair<String, String> {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text to ""
        var splitIdx = text.length
        while (splitIdx > 1 && paint.measureText(text.substring(0, splitIdx)) > maxWidth) {
            splitIdx--
        }
        // Prefer breaking at a space if reasonable
        val spaceIdx = text.lastIndexOf(' ', splitIdx)
        val cut = if (spaceIdx > splitIdx / 2) spaceIdx else splitIdx
        val line1 = text.substring(0, cut).trimEnd()
        val remaining = text.substring(cut).trimStart()
        val line2 = ellipsizeText(remaining, paint, maxWidth)
        return line1 to line2
    }
}
