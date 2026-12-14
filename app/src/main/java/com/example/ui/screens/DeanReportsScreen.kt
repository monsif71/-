package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CheckinRecord
import com.example.data.model.ConferenceSession
import com.example.data.model.UserRole
import com.example.ui.theme.ClinicalTeal100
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
import com.example.ui.theme.TempleGold600
import com.example.util.QrCodeUtils

@Composable
fun DeanReportsScreen(
    sessions: List<ConferenceSession>,
    attendees: List<AttendeeProfile>,
    allCheckins: List<CheckinRecord>,
    announcements: List<Announcement> = emptyList(),
    pendingRequestCount: Int = 0,
    isCheckInBusy: Boolean = false,
    onQuickActionSettings: (DeanSettingsSection) -> Unit = {},
    onOpenPendingRequests: () -> Unit = {},
    onSendBroadcast: (title: String, message: String, category: String, hall: String, urgent: Boolean) -> Unit = { _, _, _, _, _ -> },
    onCheckInAttendee: (AttendeeProfile) -> Unit = {},
    onCheckOutAttendee: (AttendeeProfile) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var sessionFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showBroadcastDialog by remember { mutableStateOf(false) }

    val filteredCheckins = remember(allCheckins, sessionFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allCheckins.filter { rec ->
            val matchSession = sessionFilter == "ALL" || rec.sessionId == sessionFilter
            val matchQuery = q.isEmpty() ||
                rec.attendeeName.lowercase().contains(q) ||
                rec.ticketCode.lowercase().contains(q) ||
                rec.organizerEmail.lowercase().contains(q) ||
                rec.sessionTitle.lowercase().contains(q)
            matchSession && matchQuery
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                val csvText = QrCodeUtils.buildAttendanceCsv(filteredCheckins)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csvText.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("CSV exported (${filteredCheckins.size} records)")
            } catch (e: Exception) {
                onShowMessage("CSV export failed: ${e.localizedMessage}")
            }
        }
    }

    val activeCheckInsCount = remember(allCheckins) {
        allCheckins.count { it.isActiveVisit }
    }

    val visitsByUid = remember(allCheckins) {
        allCheckins.groupBy { it.attendeeUid }
    }

    val totalLoggedHours = remember(allCheckins) {
        QrCodeUtils.roundHours(
            allCheckins.filter { it.isCheckedOut }.sumOf { it.durationHours.coerceAtLeast(0.0) }
        )
    }

    val filteredGuests = remember(attendees, searchQuery, visitsByUid) {
        val q = searchQuery.trim().lowercase()
        attendees
            .filter {
                it.requestedRoleEnum != UserRole.DEAN &&
                    it.approvalStatusEnum == ApprovalStatus.APPROVED
            }
            .filter { person ->
                q.isEmpty() ||
                    person.fullName.lowercase().contains(q) ||
                    person.ticketCode.lowercase().contains(q) ||
                    person.email.lowercase().contains(q)
            }
            .sortedByDescending { person ->
                val uid = person.uid.ifBlank { person.id }
                val visits = visitsByUid[uid].orEmpty()
                if (visits.any { it.isActiveVisit }) 1000.0
                else QrCodeUtils.sumCompletedAttendanceHours(uid, visits)
            }
            .take(40)
    }

    val sessionFilterOptions = remember(sessions) {
        listOf("ALL" to "All Check-Ins", "gate_main" to "Main Gate") +
            sessions.map { it.id to it.title }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Pending Requests Banner (when items await approval)
        if (pendingRequestCount > 0) {
            item {
                Card(
                    onClick = onOpenPendingRequests,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = TempleGold100),
                    border = BorderStroke(1.dp, TempleGold500),
                    modifier = Modifier.testTag("dean_home_pending_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HowToReg,
                                contentDescription = null,
                                tint = TempleGold400
                            )
                            Column {
                                Text(
                                    text = "$pendingRequestCount Pending Account Request(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap to review & manage Guest or Organizer accounts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TempleGold400
                                )
                            }
                        }
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelLarge,
                            color = TempleGold400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Quick Actions Grid
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dean Quick Actions", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { showBroadcastDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, TempleGold400),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TempleGold400),
                            modifier = Modifier.testTag("dean_quick_send_alert")
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Alert", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeanQuickActionButton(
                            label = "Add Lecture",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            onClick = { onQuickActionSettings(DeanSettingsSection.ADD_LECTURE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dean_qa_add_lecture")
                        )
                        DeanQuickActionButton(
                            label = "Add Speaker",
                            icon = Icons.Default.PersonAdd,
                            onClick = { onQuickActionSettings(DeanSettingsSection.ADD_SPEAKER) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dean_qa_add_speaker")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeanQuickActionButton(
                            label = "Add Sponsor",
                            icon = Icons.Default.Handshake,
                            onClick = { onQuickActionSettings(DeanSettingsSection.ADD_SPONSOR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dean_qa_add_sponsor")
                        )
                        DeanQuickActionButton(
                            label = "Timetable",
                            icon = Icons.Default.CalendarMonth,
                            onClick = { onQuickActionSettings(DeanSettingsSection.MANAGE_TIMETABLE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dean_qa_timetable")
                        )
                    }

                    DeanQuickActionButton(
                        label = "Guest Front Page",
                        icon = Icons.Default.Wallpaper,
                        onClick = { onQuickActionSettings(DeanSettingsSection.GUEST_FRONT_PAGE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dean_qa_guest_front_page")
                    )
                }
            }
        }

        // 3. Live Attendance Overview (KPI Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Attendance Overview", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Registered Delegates",
                        value = attendees.size.toString(),
                        bg = NileNavy100,
                        fg = Color(0xFF93C5FD),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Verified Visits",
                        value = allCheckins.size.toString(),
                        bg = EmeraldContainer,
                        fg = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Total Hours Logged",
                        value = "${QrCodeUtils.formatHoursNumber(totalLoggedHours)}h",
                        bg = ClinicalTeal100,
                        fg = ClinicalTeal600,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Currently Inside",
                        value = activeCheckInsCount.toString(),
                        bg = TempleGold100,
                        fg = TempleGold600,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Live Conference Alerts Feed + Broadcast Button
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Alerts & Broadcasts (${announcements.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = { showBroadcastDialog = true },
                        modifier = Modifier.testTag("dean_new_alert_button")
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Broadcast")
                    }
                }

                if (announcements.isEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "No live alerts posted yet. Tap Broadcast to send a real-time hall or schedule update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    announcements.take(3).forEach { ann ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (ann.urgent) CrimsonContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (ann.urgent) {
                                            Icon(
                                                Icons.Default.Warning,
                                                contentDescription = "Urgent",
                                                tint = CrimsonAlert,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = ann.categoryEnum.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ann.urgent) CrimsonAlert else TempleGold600
                                        )
                                    }
                                    Text(
                                        text = QrCodeUtils.formatTimestamp(ann.createdAt?.toDate()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = ann.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        // 5. Attendance Reports & CSV Export Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Attendance Reports", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            createCsvLauncher.launch("idc5_qena_attendance_report.csv")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_csv_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TempleGold500,
                            contentColor = NileNavy900
                        )
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save CSV (${filteredCheckins.size})")
                    }
                    OutlinedButton(
                        onClick = {
                            val csvText = QrCodeUtils.buildAttendanceCsv(filteredCheckins)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "5th IDC Qena Attendance Report CSV")
                                putExtra(Intent.EXTRA_TEXT, csvText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Attendance CSV"))
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share CSV", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 6. Per-Session Attendance Counts
        item {
            Text("Per-Session Attendance", style = MaterialTheme.typography.titleMedium)
        }

        items(sessions, key = { "kpi_${it.id}" }) { session ->
            val sessionVisits = allCheckins.count { it.sessionId == session.id }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$sessionVisits visits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${session.hall} • ${session.day} ${session.startTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6b. Guest Attendance & Total Hours (with one-tap Check In / Check Out)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Guest Attendance & Total Hours (${filteredGuests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("reports_guest_attendance_header")
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter guests, IDC5 code, or organizer email...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_search_input")
                )
            }
        }

        if (filteredGuests.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = "No approved guests match the current filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(filteredGuests, key = { "guest_hours_${it.uid.ifBlank { it.id }}" }) { guest ->
                val guestUid = guest.uid.ifBlank { guest.id }
                val guestVisits = visitsByUid[guestUid].orEmpty()
                val activeVisit = guestVisits.firstOrNull { it.isActiveVisit }
                val completedVisits = guestVisits.count { it.isCheckedOut }
                val totalHours = QrCodeUtils.sumCompletedAttendanceHours(guestUid, guestVisits)
                val creditHours = QrCodeUtils.calculateCreditHours(totalHours)

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (activeVisit != null) EmeraldSuccess.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("reports_guest_card_$guestUid")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = guest.fullName.ifBlank { "Participant" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (activeVisit != null) {
                                        Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                                            Text(
                                                text = "Inside",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${guest.ticketCode} • $completedVisits visits • ${QrCodeUtils.formatHoursNumber(totalHours)}h attended",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TempleGold100
                            ) {
                                Text(
                                    text = "Credit: ${QrCodeUtils.formatHoursNumber(creditHours)} Hrs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TempleGold400,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCheckInAttendee(guest) },
                                enabled = !isCheckInBusy && activeVisit == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TempleGold500,
                                    contentColor = NileNavy900
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("reports_checkin_$guestUid")
                            ) {
                                Text("Check In")
                            }

                            OutlinedButton(
                                onClick = { onCheckOutAttendee(guest) },
                                enabled = !isCheckInBusy && activeVisit != null,
                                border = BorderStroke(
                                    1.dp,
                                    if (activeVisit != null) ClinicalTeal600
                                    else MaterialTheme.colorScheme.outline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = ClinicalTeal600
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("reports_checkout_$guestUid")
                            ) {
                                Text("Check Out")
                            }
                        }
                    }
                }
            }
        }

        // 7. Filterable Visit Feed from All Organizers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Organizer Visit Feed (${filteredCheckins.size})", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sessionFilterOptions) { (id, label) ->
                        FilterChip(
                            selected = sessionFilter == id,
                            onClick = { sessionFilter = id },
                            label = {
                                Text(
                                    text = label.take(22),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        items(filteredCheckins, key = { it.id }) { rec ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${rec.attendeeName} • ${rec.ticketCode}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (rec.isCheckedOut) {
                            Surface(shape = RoundedCornerShape(50), color = TempleGold100) {
                                Text(
                                    text = "+${QrCodeUtils.formatHoursNumber(rec.durationHours)}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold400,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${rec.sessionTitle} (${rec.hall})",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (rec.isCheckedOut) {
                            "In: ${QrCodeUtils.formatTimestamp(rec.checkedInAt?.toDate())} → Out: ${QrCodeUtils.formatTimestamp(rec.checkedOutAt?.toDate())} • ${rec.organizerEmail}"
                        } else {
                            "In: ${QrCodeUtils.formatTimestamp(rec.checkedInAt?.toDate())} • Scanned by ${rec.organizerEmail} (${rec.methodEnum.label})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showBroadcastDialog) {
        DeanBroadcastAlertDialog(
            onDismiss = { showBroadcastDialog = false },
            onSend = { title, message, category, hall, urgent ->
                onSendBroadcast(title, message, category, hall, urgent)
                showBroadcastDialog = false
            }
        )
    }
}

@Composable
private fun DeanQuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = MaterialTheme.shapes.medium,
        color = NileNavy100.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TempleGold400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeanBroadcastAlertDialog(
    onDismiss: () -> Unit,
    onSend: (title: String, message: String, category: String, hall: String, urgent: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var hall by remember { mutableStateOf("Main Auditorium") }
    var category by remember { mutableStateOf("SCHEDULE") }
    var urgent by remember { mutableStateOf(false) }

    val categories = listOf(
        "SCHEDULE" to "Schedule",
        "HALL_ALERT" to "Hall Alert",
        "HIGHLIGHT" to "Highlight",
        "GENERAL" to "General"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Broadcast Live Alert") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Alert Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dean_alert_title_input")
                )
                OutlinedTextField(
                    value = hall,
                    onValueChange = { hall = it },
                    label = { Text("Target Hall / Lab") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Announcement Message") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dean_alert_message_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark as Urgent Alert", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = urgent, onCheckedChange = { urgent = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 2 && message.trim().length >= 2) {
                        onSend(title, message, category, hall, urgent)
                    }
                },
                enabled = title.trim().length >= 2 && message.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TempleGold500,
                    contentColor = NileNavy900
                ),
                modifier = Modifier.testTag("dean_send_alert_confirm")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Broadcast")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = bg
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = fg,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = fg
            )
        }
    }
}
