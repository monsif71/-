package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CheckinRecord
import com.example.data.model.DeanAccess
import com.example.data.model.Organizer
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold100
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.util.PdfReportExportResult
import com.example.util.QrCodeUtils
import com.example.util.RegistrationReportRow
import com.example.util.ReportPdfUtils
import com.example.util.ReportRoleFilter
import kotlinx.coroutines.launch

@Composable
fun DeanPdfReportsScreen(
    attendees: List<AttendeeProfile>,
    allCheckins: List<CheckinRecord>,
    staffNotifications: List<StaffNotification>,
    organizers: List<Organizer>,
    authorizedDeans: List<DeanAccess>,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedRoleFilter by remember { mutableStateOf(ReportRoleFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    var lastExportResult by remember { mutableStateOf<PdfReportExportResult?>(null) }

    val allRows = remember(attendees, allCheckins, staffNotifications, organizers, authorizedDeans) {
        ReportPdfUtils.buildReportRows(
            attendees = attendees,
            checkins = allCheckins,
            notifications = staffNotifications,
            organizers = organizers,
            authorizedDeans = authorizedDeans
        )
    }

    val filteredRows = remember(allRows, selectedRoleFilter, searchQuery) {
        val byRole = when (selectedRoleFilter) {
            ReportRoleFilter.ALL -> allRows
            ReportRoleFilter.GUESTS -> allRows.filter { it.role == UserRole.GUEST }
            ReportRoleFilter.ORGANIZERS -> allRows.filter { it.role == UserRole.ORGANIZER }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byRole
        else byRole.filter { row ->
            row.fullName.lowercase().contains(q) ||
                row.email.lowercase().contains(q) ||
                row.ticketCode.lowercase().contains(q) ||
                row.approvedByDisplay.lowercase().contains(q)
        }
    }

    val guestTotal = remember(allRows) { allRows.count { it.role == UserRole.GUEST } }
    val organizerTotal = remember(allRows) { allRows.count { it.role == UserRole.ORGANIZER } }
    val cumulativeHours = remember(filteredRows) {
        QrCodeUtils.roundHours(filteredRows.sumOf { it.totalAttendanceHours })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header & Download PDF Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, TempleGold500.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = TempleGold400,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Official Attendance & Approval Reports",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Export PDF with all registered Guests & Organizers, total attendance hours, and who approved each registration.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportMetricTile(
                            label = "Guests",
                            value = guestTotal.toString(),
                            accent = ClinicalTeal600,
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricTile(
                            label = "Organizers",
                            value = organizerTotal.toString(),
                            accent = TempleGold400,
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricTile(
                            label = "Attended Hrs",
                            value = QrCodeUtils.formatHoursNumber(cumulativeHours),
                            accent = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            if (!isExporting) {
                                scope.launch {
                                    isExporting = true
                                    val result = ReportPdfUtils.exportRegistrationReportPdf(
                                        context = context,
                                        rows = filteredRows,
                                        filterLabel = selectedRoleFilter.label
                                    )
                                    isExporting = false
                                    result.onSuccess { exported ->
                                        lastExportResult = exported
                                        onShowMessage("PDF saved to ${exported.displayPath}")
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Failed to export PDF report")
                                    }
                                }
                            }
                        },
                        enabled = !isExporting && filteredRows.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TempleGold500,
                            contentColor = NileNavy900
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dean_download_pdf_report_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = NileNavy900
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Generating PDF Report...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Download PDF Report (${filteredRows.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    lastExportResult?.let { exported ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "PDF Ready (${exported.rowCount} accounts • ${exported.pageCount} page${if (exported.pageCount == 1) "" else "s"})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = exported.displayPath,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                if (exported.contentUri != null) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(exported.contentUri, "application/pdf")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(viewIntent, "Open PDF Report")
                                                )
                                            }.onFailure {
                                                onShowMessage("Saved in ${exported.displayPath}. Open it from your Files app.")
                                            }
                                        },
                                        border = BorderStroke(1.dp, EmeraldSuccess),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldSuccess),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .testTag("dean_open_exported_pdf_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open / Share PDF", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Role Filter Chips & Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportRoleFilter.entries, key = { it.name }) { filter ->
                        val count = when (filter) {
                            ReportRoleFilter.ALL -> allRows.size
                            ReportRoleFilter.GUESTS -> guestTotal
                            ReportRoleFilter.ORGANIZERS -> organizerTotal
                        }
                        FilterChip(
                            selected = selectedRoleFilter == filter,
                            onClick = { selectedRoleFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TempleGold400,
                                selectedLabelColor = NileNavy900
                            ),
                            modifier = Modifier.testTag("dean_report_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, email, ticket ID, or approver...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dean_pdf_report_search_input")
                )
            }
        }

        // 3. Report Preview List
        item {
            Text(
                text = "Registered Accounts Report Preview (${filteredRows.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }

        if (filteredRows.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = TempleGold400,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No matching accounts", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Adjust your filter or search query to preview registered guests and organizers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredRows, key = { "pdf_row_${it.uid}" }) { row ->
                ReportAccountRowCard(row = row)
            }
        }
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = NileNavy900.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportAccountRowCard(row: RegistrationReportRow) {
    val isOrganizer = row.role == UserRole.ORGANIZER
    val (statusBg, statusFg) = when (row.approvalStatus) {
        ApprovalStatus.APPROVED -> EmeraldContainer to EmeraldSuccess
        ApprovalStatus.PENDING -> AmberContainer to AmberWarning
        ApprovalStatus.REJECTED -> CrimsonContainer to CrimsonAlert
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dean_report_row_${row.uid}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isOrganizer) TempleGold500.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOrganizer) TempleGold100 else NileNavy100
                    ) {
                        Text(
                            text = row.role.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOrganizer) TempleGold400 else ClinicalTeal600,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = statusBg) {
                        Text(
                            text = row.approvalStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(shape = RoundedCornerShape(50), color = TempleGold100) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TempleGold400,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${QrCodeUtils.formatHoursNumber(row.totalAttendanceHours)} hrs",
                            style = MaterialTheme.typography.labelMedium,
                            color = TempleGold400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = row.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (row.ticketCode.isNotBlank()) {
                            append(row.ticketCode)
                            if (row.email.isNotBlank()) append(" • ")
                        }
                        append(row.email)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = NileNavy900.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HowToReg,
                        contentDescription = null,
                        tint = TempleGold400,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Approved by: ${row.approvedByDisplay}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
