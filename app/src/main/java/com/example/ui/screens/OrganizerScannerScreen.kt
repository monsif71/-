package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CheckInMethod
import com.example.data.model.CheckInOutcome
import com.example.data.model.CheckinRecord
import com.example.data.model.ConferenceSession
import com.example.data.model.ScanActionMode
import com.example.data.repository.ConferenceRepository
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ClinicalTeal100
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold100
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600
import com.example.util.QrCodeUtils
import com.example.util.ScanSoundPlayer
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun OrganizerScannerScreen(
    sessions: List<ConferenceSession>,
    attendees: List<AttendeeProfile>,
    recentCheckins: List<CheckinRecord>,
    lastOutcome: CheckInOutcome?,
    outcomeEvents: Flow<CheckInOutcome> = emptyFlow(),
    isBusy: Boolean,
    onDismissOutcome: () -> Unit,
    onCheckInTicketCode: (String, ConferenceSession?, CheckInMethod) -> Unit,
    onCheckOutTicketCode: (String, ConferenceSession?, CheckInMethod) -> Unit
) {
    val context = LocalContext.current
    val soundPlayer = remember(context) { ScanSoundPlayer(context) }
    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }
    LaunchedEffect(outcomeEvents, soundPlayer) {
        outcomeEvents.collect { outcome ->
            soundPlayer.playForOutcome(outcome)
        }
    }
    var selectedSessionId by remember { mutableStateOf(ConferenceRepository.GATE_MAIN_ID) }
    var sessionMenuExpanded by remember { mutableStateOf(false) }
    var scanActionMode by remember { mutableStateOf(ScanActionMode.CHECK_IN) }
    var scannerMode by remember { mutableStateOf("CAMERA") } // CAMERA, MANUAL, DIRECTORY
    var manualTicketInput by remember { mutableStateOf("") }
    var attendeeQuery by remember { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    val selectedSession = remember(sessions, selectedSessionId) {
        if (selectedSessionId == ConferenceRepository.GATE_MAIN_ID) null
        else sessions.firstOrNull { it.id == selectedSessionId }
    }

    val filteredAttendees = remember(attendees, attendeeQuery) {
        val approved = attendees.filter {
            it.approvalStatusEnum == ApprovalStatus.APPROVED
        }
        val q = attendeeQuery.trim().lowercase()
        if (q.isEmpty()) approved.take(25)
        else approved.filter {
            it.fullName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.ticketCode.lowercase().contains(q)
        }.take(30)
    }

    val visitsByUid = remember(recentCheckins) {
        recentCheckins.groupBy { it.attendeeUid }
    }

    val isCheckOutMode = scanActionMode == ScanActionMode.CHECK_OUT

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Target Gate / Session Selector + Check-In / Check-Out Scan Mode Switcher
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = NileNavy900),
                border = BorderStroke(
                    1.2.dp,
                    if (isCheckOutMode) ClinicalTeal600.copy(alpha = 0.8f) else TempleGold500.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isCheckOutMode) "CHECK-OUT STATION" else "CHECK-IN STATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCheckOutMode) ClinicalTeal600 else TempleGold400
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { scanActionMode = ScanActionMode.CHECK_IN },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isCheckOutMode) TempleGold500 else Color.White.copy(alpha = 0.08f),
                                contentColor = if (!isCheckOutMode) NileNavy900 else Color.White
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_action_check_in")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Check-In Scan",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { scanActionMode = ScanActionMode.CHECK_OUT },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCheckOutMode) ClinicalTeal600 else Color.White.copy(alpha = 0.08f),
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_action_check_out")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Check-Out Scan",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sessionMenuExpanded = true }
                                .testTag("target_session_selector")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedSession?.title ?: ConferenceRepository.GATE_MAIN_TITLE,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = selectedSession?.let { "${it.day} • ${it.hall}" }
                                            ?: "Main Entrance • Multi-visit gate tracking enabled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TempleGold400
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select check-in target",
                                    tint = Color.White
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = sessionMenuExpanded,
                            onDismissRequest = { sessionMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("General Conference Gate (Main Entrance)") },
                                onClick = {
                                    selectedSessionId = ConferenceRepository.GATE_MAIN_ID
                                    sessionMenuExpanded = false
                                }
                            )
                            sessions.forEach { session ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${session.type.take(3)}: ${session.title} (${session.hall})")
                                    },
                                    onClick = {
                                        selectedSessionId = session.id
                                        sessionMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Check-In / Check-Out Outcome Banner
        if (lastOutcome != null) {
            item {
                CheckInOutcomeBanner(outcome = lastOutcome, onDismiss = onDismissOutcome)
            }
        }

        // 3. Input Mode Tabs (Camera QR / Ticket ID / Reports)
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf(
                        Triple("CAMERA", "QR Camera", Icons.Default.QrCodeScanner),
                        Triple("MANUAL", "Ticket ID", Icons.Default.Search),
                        Triple("REPORTS", "Reports", Icons.Default.Assessment)
                    )
                ) { (key, label, icon) ->
                    FilterChip(
                        selected = scannerMode == key,
                        onClick = { scannerMode = key },
                        label = { Text(label) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isCheckOutMode) ClinicalTeal600 else TempleGold400,
                            selectedLabelColor = if (isCheckOutMode) Color.White else NileNavy900,
                            selectedLeadingIconColor = if (isCheckOutMode) Color.White else NileNavy900
                        ),
                        modifier = Modifier.testTag("scanner_mode_${key.lowercase()}")
                    )
                }
            }
        }

        // 4. Active Scanner Mode UI
        when (scannerMode) {
            "CAMERA" -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        if (!hasCameraPermission) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Camera Permission Needed",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Enable camera access to scan delegate IDC5 QR passes directly for ${scanActionMode.label}, or switch to Ticket ID above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("request_camera_button")
                                ) {
                                    Text("Enable QR Camera")
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .clip(MaterialTheme.shapes.large)
                            ) {
                                CameraQrPreview(
                                    isBusy = isBusy,
                                    scanActionKey = scanActionMode.name,
                                    onQrDetected = { code ->
                                        if (isCheckOutMode) {
                                            onCheckOutTicketCode(code, selectedSession, CheckInMethod.QR_SCAN)
                                        } else {
                                            onCheckInTicketCode(code, selectedSession, CheckInMethod.QR_SCAN)
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(180.dp)
                                        .border(
                                            2.5.dp,
                                            if (isCheckOutMode) ClinicalTeal600 else TempleGold400,
                                            RoundedCornerShape(18.dp)
                                        )
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(12.dp),
                                    shape = RoundedCornerShape(50),
                                    color = NileNavy900.copy(alpha = 0.86f)
                                ) {
                                    Text(
                                        text = when {
                                            isBusy -> "Processing ${scanActionMode.label}..."
                                            isCheckOutMode -> "Check-Out Scan: Align delegate IDC5 QR code"
                                            else -> "Check-In Scan: Align delegate IDC5 QR code"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "MANUAL" -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isCheckOutMode) "Manual Ticket ID Check-Out" else "Manual Ticket ID Check-In",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = manualTicketInput,
                                onValueChange = { manualTicketInput = it.uppercase() },
                                label = { Text("Enter Ticket Code (e.g. IDC5-AB12)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_ticket_input")
                            )
                            Button(
                                onClick = {
                                    if (manualTicketInput.isNotBlank()) {
                                        if (isCheckOutMode) {
                                            onCheckOutTicketCode(
                                                manualTicketInput,
                                                selectedSession,
                                                CheckInMethod.MANUAL_ID
                                            )
                                        } else {
                                            onCheckInTicketCode(
                                                manualTicketInput,
                                                selectedSession,
                                                CheckInMethod.MANUAL_ID
                                            )
                                        }
                                    }
                                },
                                enabled = !isBusy && manualTicketInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCheckOutMode) ClinicalTeal600 else TempleGold500,
                                    contentColor = if (isCheckOutMode) Color.White else NileNavy900
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("manual_checkin_submit")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(if (isCheckOutMode) "Verify & Check Out" else "Verify & Check In")
                                }
                            }
                        }
                    }
                }
            }

            "REPORTS" -> {
                item {
                    val totalAllHours = QrCodeUtils.roundHours(
                        recentCheckins.filter { it.isCheckedOut }.sumOf { it.durationHours.coerceAtLeast(0.0) }
                    )
                    val activeInsideCount = recentCheckins.count { it.isActiveVisit }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Attendance Hours Reports",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${recentCheckins.size} visits • $activeInsideCount currently inside",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = TempleGold100) {
                                    Text(
                                        text = "${QrCodeUtils.formatHoursNumber(totalAllHours)} hrs",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TempleGold400,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = attendeeQuery,
                            onValueChange = { attendeeQuery = it },
                            placeholder = { Text("Search attendee in Reports...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Reports") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("org_reports_search_input")
                        )
                    }
                }

                if (filteredAttendees.isEmpty()) {
                    item {
                        Text(
                            text = "No matching registered guests found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(filteredAttendees, key = { "org_report_${it.uid.ifBlank { it.id }}" }) { attendee ->
                        val attendeeUid = attendee.uid.ifBlank { attendee.id }
                        val attendeeVisits = visitsByUid[attendeeUid].orEmpty()
                        val activeAnywhere = attendeeVisits.firstOrNull { it.isActiveVisit }
                        val completedCount = attendeeVisits.count { it.isCheckedOut }
                        val totalHours = QrCodeUtils.sumCompletedAttendanceHours(attendeeUid, attendeeVisits)
                        val creditHours = QrCodeUtils.calculateCreditHours(totalHours)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("org_reports_guest_$attendeeUid"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (activeAnywhere != null) EmeraldSuccess.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline
                            )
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
                                        Text(
                                            text = attendee.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${attendee.ticketCode} • $completedCount visits • ${QrCodeUtils.formatHoursNumber(totalHours)}h attended",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = TempleGold100) {
                                        Text(
                                            text = "Credit: ${QrCodeUtils.formatHoursNumber(creditHours)} Hrs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TempleGold400,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Live Verified Scans
        item {
            Text(
                text = "Recent Verified Visits (${recentCheckins.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(recentCheckins.take(15), key = { it.id }) { rec ->
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${rec.attendeeName} (${rec.ticketCode})",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (rec.isCheckedOut) {
                            Surface(shape = RoundedCornerShape(50), color = TempleGold100) {
                                Text(
                                    text = "Out • +${QrCodeUtils.formatHoursNumber(rec.durationHours)}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold400,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                                Text(
                                    text = "Checked In",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${rec.sessionTitle} • ${rec.hall}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TempleGold600,
                            modifier = Modifier.size(13.dp)
                        )
                        val timelineText = if (rec.isCheckedOut) {
                            "In: ${QrCodeUtils.formatTimestamp(rec.checkedInAt?.toDate())} → Out: ${QrCodeUtils.formatTimestamp(rec.checkedOutAt?.toDate())}"
                        } else {
                            "Checked in at ${QrCodeUtils.formatTimestamp(rec.checkedInAt?.toDate())}"
                        }
                        Text(
                            text = timelineText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold600
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckInOutcomeBanner(
    outcome: CheckInOutcome,
    onDismiss: () -> Unit
) {
    val style = when (outcome) {
        is CheckInOutcome.Success -> OutcomeStyle(
            EmeraldContainer,
            EmeraldSuccess,
            Icons.Default.CheckCircle,
            "Checked In: ${outcome.record.attendeeName}",
            "${outcome.record.ticketCode} entered ${outcome.record.sessionTitle}"
        )
        is CheckInOutcome.CheckedOut -> OutcomeStyle(
            ClinicalTeal100,
            ClinicalTeal600,
            Icons.AutoMirrored.Filled.Logout,
            "Checked Out: ${outcome.record.attendeeName}",
            "${outcome.record.sessionTitle} • Elapsed: ${QrCodeUtils.formatDurationCompact(outcome.record.durationMinutes, outcome.record.durationHours)}"
        )
        is CheckInOutcome.Duplicate -> OutcomeStyle(
            AmberContainer,
            AmberWarning,
            Icons.Default.Warning,
            "Already Checked In (Active Visit)",
            "${outcome.existingRecord.attendeeName} is currently checked in to ${outcome.existingRecord.sessionTitle} since ${QrCodeUtils.formatTimestamp(outcome.existingRecord.checkedInAt?.toDate())}. Use Check-Out Scan when leaving."
        )
        is CheckInOutcome.NotCheckedIn -> OutcomeStyle(
            AmberContainer,
            AmberWarning,
            Icons.Default.Warning,
            "No Active Check-In Found",
            "${outcome.attendeeName} (${outcome.ticketCode}) has no open check-in to close. Switch to Check-In Scan first."
        )
        is CheckInOutcome.NotFound -> OutcomeStyle(
            CrimsonContainer,
            CrimsonAlert,
            Icons.Default.ErrorOutline,
            "Pass Not Found",
            "No registered attendee matched code \"${outcome.ticketCode}\""
        )
        is CheckInOutcome.Failure -> OutcomeStyle(
            CrimsonContainer,
            CrimsonAlert,
            Icons.Default.ErrorOutline,
            "Scan Failed",
            outcome.message
        )
    }
    val (bg, fg, icon, title, subtitle) = style

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("checkin_outcome_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = fg)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = fg)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = fg)
            }
        }
    }
}

private data class OutcomeStyle(
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String
)

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraQrPreview(
    isBusy: Boolean,
    scanActionKey: String,
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val latestIsBusy by rememberUpdatedState(isBusy)
    val latestScanActionKey by rememberUpdatedState(scanActionKey)
    val latestOnQrDetected by rememberUpdatedState(onQrDetected)
    var lastScanKeyAndCode by remember { mutableStateOf("") }
    var lastScanTimeMs by remember { mutableLongStateOf(0L) }

    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            scanner.close()
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage == null || latestIsBusy) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val inputImage = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        scanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                if (!raw.isNullOrBlank()) {
                                    val now = System.currentTimeMillis()
                                    val compoundKey = "$latestScanActionKey::$raw"
                                    if (compoundKey != lastScanKeyAndCode || (now - lastScanTimeMs) > 3500L) {
                                        lastScanKeyAndCode = compoundKey
                                        lastScanTimeMs = now
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            latestOnQrDetected(raw)
                                        }
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e("QrCamera", "Failed to bind camera use cases", e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}
