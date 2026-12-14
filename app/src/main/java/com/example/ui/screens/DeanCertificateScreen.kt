package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
import com.example.data.model.CheckinRecord
import com.example.data.model.UserRole
import com.example.ui.components.OfficialCertificatePreview
import com.example.ui.theme.ClinicalTeal100
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold100
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600
import com.example.util.CertificateUtils
import com.example.util.QrCodeUtils

private enum class CertificateRoleFilter(val label: String) {
    ALL("All"),
    GUESTS("Guests"),
    ORGANIZERS("Organizers")
}

@Composable
fun DeanCertificateScreen(
    attendees: List<AttendeeProfile>,
    issuedCertificates: List<CertificateRecord>,
    allCheckins: List<CheckinRecord> = emptyList(),
    organizerEmails: Set<String> = emptySet(),
    onIssueCertificate: (attendee: AttendeeProfile, creditHours: Double) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var creditHoursInput by remember { mutableStateOf("") }
    var isManualCreditOverride by remember { mutableStateOf(false) }
    var lastSyncedRecipientUid by remember { mutableStateOf<String?>(null) }
    var selectedRoleFilter by remember { mutableStateOf(CertificateRoleFilter.ALL) }
    var selectedRecipientUid by remember { mutableStateOf<String?>(null) }

    val normalizedOrgEmails = remember(organizerEmails) {
        organizerEmails.map { it.trim().lowercase() }.toSet()
    }

    fun effectiveRole(profile: AttendeeProfile): UserRole {
        val emailLower = profile.email.trim().lowercase()
        return if (profile.requestedRoleEnum == UserRole.ORGANIZER || emailLower in normalizedOrgEmails) {
            UserRole.ORGANIZER
        } else {
            profile.requestedRoleEnum
        }
    }

    val eligibleRecipients = remember(attendees, normalizedOrgEmails) {
        attendees
            .filter {
                val role = effectiveRole(it)
                role == UserRole.GUEST || role == UserRole.ORGANIZER
            }
            .sortedWith(
                compareBy<AttendeeProfile> {
                    when (it.approvalStatusEnum) {
                        ApprovalStatus.APPROVED -> 0
                        ApprovalStatus.PENDING -> 1
                        ApprovalStatus.REJECTED -> 2
                    }
                }
                    .thenBy { if (effectiveRole(it) == UserRole.ORGANIZER) 0 else 1 }
                    .thenBy { it.fullName.lowercase() }
            )
    }

    val certByUid = remember(issuedCertificates) {
        issuedCertificates.associateBy { it.attendeeUid.ifBlank { it.id } }
    }

    val attendanceStatsByUid = remember(allCheckins) {
        allCheckins
            .groupBy { it.attendeeUid }
            .mapValues { (uid, visits) ->
                val attendedHours = QrCodeUtils.sumCompletedAttendanceHours(uid, visits)
                val creditHours = QrCodeUtils.calculateCreditHours(attendedHours)
                val completedCount = visits.count { it.isCheckedOut }
                Triple(attendedHours, creditHours, completedCount)
            }
    }

    val filteredRecipients = remember(eligibleRecipients, selectedRoleFilter, searchQuery, normalizedOrgEmails) {
        val roleFiltered = when (selectedRoleFilter) {
            CertificateRoleFilter.ALL -> eligibleRecipients
            CertificateRoleFilter.GUESTS -> eligibleRecipients.filter { effectiveRole(it) == UserRole.GUEST }
            CertificateRoleFilter.ORGANIZERS -> eligibleRecipients.filter { effectiveRole(it) == UserRole.ORGANIZER }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            roleFiltered
        } else {
            roleFiltered.filter { person ->
                person.fullName.lowercase().contains(q) ||
                    person.email.lowercase().contains(q) ||
                    person.ticketCode.lowercase().contains(q) ||
                    person.username.lowercase().contains(q) ||
                    person.nationalId.lowercase().contains(q) ||
                    effectiveRole(person).label.lowercase().contains(q)
            }
        }
    }

    val previewRecipient = remember(selectedRecipientUid, filteredRecipients, eligibleRecipients) {
        filteredRecipients.firstOrNull { (it.uid.ifBlank { it.id }) == selectedRecipientUid }
            ?: eligibleRecipients.firstOrNull { (it.uid.ifBlank { it.id }) == selectedRecipientUid }
            ?: filteredRecipients.firstOrNull()
            ?: eligibleRecipients.firstOrNull()
    }

    val previewUid = previewRecipient?.let { it.uid.ifBlank { it.id } }
    val previewIsOrganizer = previewRecipient != null && effectiveRole(previewRecipient) == UserRole.ORGANIZER
    val previewCertificateType = if (previewIsOrganizer) {
        CertificateType.ORGANIZER
    } else {
        CertificateType.PARTICIPATION
    }
    val previewAttendance = previewUid?.let { attendanceStatsByUid[it] } ?: Triple(0.0, 0.0, 0)
    val previewAttendedHours = previewAttendance.first
    val previewCalculatedCredit = if (previewIsOrganizer) {
        CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
    } else {
        previewAttendance.second
    }
    val previewCompletedVisits = previewAttendance.third

    LaunchedEffect(previewUid, previewCalculatedCredit, previewIsOrganizer) {
        if (previewUid != lastSyncedRecipientUid || previewIsOrganizer) {
            lastSyncedRecipientUid = previewUid
            isManualCreditOverride = false
            creditHoursInput = if (previewCalculatedCredit > 0.0) {
                QrCodeUtils.formatHoursNumber(previewCalculatedCredit)
            } else {
                ""
            }
        } else if (!isManualCreditOverride) {
            creditHoursInput = if (previewCalculatedCredit > 0.0) {
                QrCodeUtils.formatHoursNumber(previewCalculatedCredit)
            } else {
                ""
            }
        }
    }

    val parsedCreditHours = remember(creditHoursInput, previewIsOrganizer) {
        if (previewIsOrganizer) {
            CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
        } else {
            QrCodeUtils.roundHours(creditHoursInput.trim().toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.48f))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = TempleGold400
                            )
                            Column {
                                Text(
                                    text = "Official Certificate Preview",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "5th IDC Hurghada • 16–17 December 2026",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = "${issuedCertificates.size} Issued",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OfficialCertificatePreview(
                        recipientName = previewRecipient?.fullName ?: "Participant Full Name",
                        creditHours = parsedCreditHours,
                        certificateType = previewCertificateType,
                        modifier = Modifier.testTag("dean_certificate_live_preview")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = creditHoursInput,
                            onValueChange = { raw ->
                                if (!previewIsOrganizer) {
                                    val filtered = raw.filter { it.isDigit() || it == '.' }.take(6)
                                    isManualCreditOverride = true
                                    creditHoursInput = filtered
                                }
                            },
                            readOnly = previewIsOrganizer,
                            label = {
                                Text(
                                    if (previewIsOrganizer) {
                                        "Credit Hours (Fixed for Organizers: 24 Hours)"
                                    } else {
                                        "Credit Hours (Auto: ⌈Attended⌉ × 2)"
                                    }
                                )
                            },
                            placeholder = { Text(if (previewIsOrganizer) "24" else "e.g. 6") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            trailingIcon = {
                                if (!previewIsOrganizer && creditHoursInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            isManualCreditOverride = true
                                            creditHoursInput = ""
                                        }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear credit hours")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dean_certificate_credit_hours_input")
                        )
                    }

                    if (previewRecipient != null) {
                        val autoSummary = when {
                            previewIsOrganizer -> "Organizer Certificate • Fixed ${CertificateUtils.ORGANIZER_CREDIT_LABEL}"
                            previewCompletedVisits > 0 || previewAttendedHours > 0.0 ->
                                "Attended: ${QrCodeUtils.formatHoursNumber(previewAttendedHours)} hrs ($previewCompletedVisits visits) → ${QrCodeUtils.formatHoursNumber(previewCalculatedCredit)} Hrs"
                            else -> "No checked-out visits logged yet"
                        }
                        Text(
                            text = "Previewing (${effectiveRole(previewRecipient).label}): ${previewRecipient.fullName} • $autoSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = TempleGold400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Guests & Organizers (${filteredRecipients.size})",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val guestsCount = eligibleRecipients.count { effectiveRole(it) == UserRole.GUEST }
                    val organizersCount = eligibleRecipients.count { effectiveRole(it) == UserRole.ORGANIZER }
                    CertificateRoleFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            CertificateRoleFilter.ALL -> eligibleRecipients.size
                            CertificateRoleFilter.GUESTS -> guestsCount
                            CertificateRoleFilter.ORGANIZERS -> organizersCount
                        }
                        val selected = selectedRoleFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRoleFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TempleGold500.copy(alpha = 0.22f),
                                selectedLabelColor = TempleGold400
                            ),
                            modifier = Modifier.testTag("dean_certificate_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search guest or organizer by name, email, or IDC5 code...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dean_certificate_search_input")
                )
            }
        }

        if (filteredRecipients.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = if (eligibleRecipients.isEmpty()) {
                            "No registered guests or organizers found yet. They will appear here as soon as they sign in or register."
                        } else {
                            "No ${selectedRoleFilter.label.lowercase()} match \"$searchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredRecipients, key = { it.uid.ifBlank { it.id } }) { recipient ->
                val recipientUid = recipient.uid.ifBlank { recipient.id }
                val existingCert = certByUid[recipientUid]
                val isSelected = previewRecipient?.let { (it.uid.ifBlank { it.id }) == recipientUid } == true
                val recipientRole = effectiveRole(recipient)
                val isOrganizer = recipientRole == UserRole.ORGANIZER
                val (loggedHours, autoCreditHours, completedVisits) = attendanceStatsByUid[recipientUid] ?: Triple(0.0, 0.0, 0)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedRecipientUid = recipientUid
                            isManualCreditOverride = false
                        }
                        .testTag("dean_certificate_guest_row_$recipientUid"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) NileNavy800 else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) TempleGold400 else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = recipient.fullName.ifBlank { "Unnamed Participant" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isOrganizer) ClinicalTeal100 else NileNavy100
                                ) {
                                    Text(
                                        text = recipientRole.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOrganizer) ClinicalTeal600 else Color(0xFF93C5FD),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (existingCert != null) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Certificate issued",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = listOfNotNull(
                                    recipient.qualificationEnum.label,
                                    recipient.ticketCode.takeIf { it.isNotBlank() },
                                    recipient.email.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isOrganizer) {
                                Text(
                                    text = "Organizer Certificate • Fixed Credit: ${CertificateUtils.ORGANIZER_CREDIT_LABEL}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold400
                                )
                            } else if (completedVisits > 0 || loggedHours > 0.0) {
                                Text(
                                    text = "Attended: ${QrCodeUtils.formatHoursNumber(loggedHours)} hrs ($completedVisits visits) • Credit: ${QrCodeUtils.formatHoursNumber(autoCreditHours)} Hrs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold400
                                )
                            }
                            if (existingCert != null) {
                                val hrsLabel = if (isOrganizer) {
                                    CertificateUtils.ORGANIZER_CREDIT_LABEL
                                } else {
                                    CertificateUtils.formatCreditHoursLabel(existingCert.creditHours)
                                }
                                val hrsText = if (hrsLabel.isNotBlank()) " • $hrsLabel" else ""
                                Text(
                                    text = "Released to My Certificate$hrsText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                            } else if (recipient.approvalStatusEnum != ApprovalStatus.APPROVED) {
                                Text(
                                    text = "Status: ${recipient.approvalStatusEnum.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold600
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val hoursToIssue = if (isOrganizer) {
                                    CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
                                } else if (isSelected && isManualCreditOverride) {
                                    parsedCreditHours
                                } else {
                                    autoCreditHours
                                }
                                selectedRecipientUid = recipientUid
                                isManualCreditOverride = false
                                creditHoursInput = if (hoursToIssue > 0.0) {
                                    QrCodeUtils.formatHoursNumber(hoursToIssue)
                                } else {
                                    ""
                                }
                                onIssueCertificate(recipient, hoursToIssue)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (existingCert != null) TempleGold100 else TempleGold500,
                                contentColor = if (existingCert != null) TempleGold400 else NileNavy900
                            ),
                            border = if (existingCert != null) {
                                BorderStroke(1.dp, TempleGold400.copy(alpha = 0.7f))
                            } else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .testTag("issue_certificate_button_$recipientUid")
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Certificate",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
