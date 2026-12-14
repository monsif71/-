package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CertificateType
import com.example.data.model.ConferenceSession
import com.example.data.model.DeanAccess
import com.example.data.model.FrontPageSlide
import com.example.data.model.GuestFrontPageConfig
import com.example.data.model.Organizer
import com.example.data.model.Partner
import com.example.data.model.PartnerTier
import com.example.data.model.SessionStatus
import com.example.data.model.SessionType
import com.example.data.model.Speaker
import com.example.data.model.SpeakerCertificateRecord
import com.example.data.repository.ConferenceRepository
import com.example.ui.components.GuestFrontPageBanner
import com.example.ui.components.OfficialCertificatePreview
import com.example.ui.components.PartnerTierBadge
import com.example.ui.components.SessionStatusPill
import com.example.ui.components.SpeakerAvatar
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold100
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600
import com.example.ui.theme.WarmParchment
import com.example.util.CertificateUtils
import com.example.util.ImageUtils
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import java.util.Locale
import kotlinx.coroutines.launch

enum class DeanSettingsSection(val label: String) {
    ADD_LECTURE("Add Lecture"),
    ADD_SPEAKER("Add Speaker"),
    ADD_SPONSOR("Add Sponsor"),
    MANAGE_TIMETABLE("Manage Timetable"),
    GUEST_FRONT_PAGE("Guest Front Page"),
    ORGANIZERS("Organizers")
}

@Composable
fun DeanManageScreen(
    sessions: List<ConferenceSession>,
    speakers: List<Speaker>,
    partners: List<Partner>,
    organizers: List<Organizer>,
    authorizedDeans: List<DeanAccess>,
    guestFrontPage: GuestFrontPageConfig?,
    frontPageSlides: List<FrontPageSlide>,
    speakerCertificates: List<SpeakerCertificateRecord> = emptyList(),
    selectedSection: DeanSettingsSection,
    onSelectSection: (DeanSettingsSection) -> Unit,
    onSaveSession: (ConferenceSession, notifyAttendees: Boolean) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveSpeaker: (Speaker) -> Unit,
    onDeleteSpeaker: (String) -> Unit,
    onIssueSpeakerCertificate: (Speaker) -> Unit = {},
    onSavePartner: (Partner) -> Unit,
    onDeletePartner: (String) -> Unit,
    onAddOrganizer: (email: String, name: String, hall: String) -> Unit,
    onRemoveOrganizer: (String) -> Unit,
    onUpdateDeanPassword: (String) -> Unit,
    onAddDeanEmail: (email: String, name: String) -> Unit,
    onRemoveDeanEmail: (String) -> Unit,
    onSaveGuestFrontPage: (backgroundImageUrl: String, boldHeadline: String, normalWords: String) -> Unit,
    onSaveFrontPageSlide: (FrontPageSlide) -> Unit,
    onDeleteFrontPageSlide: (String) -> Unit,
    onPopulateSampleProgram: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var editingSession by remember { mutableStateOf<ConferenceSession?>(null) }
    var editingSpeaker by remember { mutableStateOf<Speaker?>(null) }
    var previewCertificateSpeaker by remember { mutableStateOf<Speaker?>(null) }
    var editingPartner by remember { mutableStateOf<Partner?>(null) }
    var editingSlide by remember { mutableStateOf<FrontPageSlide?>(null) }
    var showAddOrganizerDialog by remember { mutableStateOf(false) }
    var showChangeDeanPasswordDialog by remember { mutableStateOf(false) }
    var showAddDeanEmailDialog by remember { mutableStateOf(false) }

    val speakerCertBySpeakerId = remember(speakerCertificates) {
        speakerCertificates.associateBy { it.speakerId.ifBlank { it.id } }
    }

    // Manage Timetable sub-filters: Lectures by day vs Hands-on Courses
    var timetableMode by remember { mutableStateOf(SessionType.LECTURE) }
    var selectedTimetableDay by remember { mutableStateOf("All") }

    val filteredTimetableSessions = remember(sessions, timetableMode, selectedTimetableDay) {
        sessions.filter { session ->
            val matchesType = session.sessionTypeEnum == timetableMode
            val matchesDay = timetableMode != SessionType.LECTURE ||
                selectedTimetableDay == "All" ||
                session.day == selectedTimetableDay
            matchesType && matchesDay
        }.sortedWith(compareBy({ it.day }, { it.startTime }))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dean Settings", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (sessions.isEmpty()) {
                            OutlinedButton(
                                onClick = onPopulateSampleProgram,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Seed", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        FilterChip(
                            selected = selectedSection == DeanSettingsSection.ORGANIZERS,
                            onClick = { onSelectSection(DeanSettingsSection.ORGANIZERS) },
                            leadingIcon = {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text("Staff & Dean", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TempleGold400,
                                selectedLabelColor = NileNavy900,
                                selectedLeadingIconColor = NileNavy900
                            ),
                            modifier = Modifier.testTag("dean_tab_organizers")
                        )
                    }
                }

                // 4 primary Settings tiles matching Add Lecture, Add Speaker, Add Sponsor, Manage Timetable
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsSwitchTile(
                        label = "Add Lecture",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        selected = selectedSection == DeanSettingsSection.ADD_LECTURE,
                        onClick = { onSelectSection(DeanSettingsSection.ADD_LECTURE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dean_tab_add_lecture")
                    )
                    SettingsSwitchTile(
                        label = "Add Speaker",
                        icon = Icons.Default.PersonAdd,
                        selected = selectedSection == DeanSettingsSection.ADD_SPEAKER,
                        onClick = { onSelectSection(DeanSettingsSection.ADD_SPEAKER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dean_tab_add_speaker")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsSwitchTile(
                        label = "Add Sponsor",
                        icon = Icons.Default.Handshake,
                        selected = selectedSection == DeanSettingsSection.ADD_SPONSOR,
                        onClick = { onSelectSection(DeanSettingsSection.ADD_SPONSOR) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dean_tab_add_sponsor")
                    )
                    SettingsSwitchTile(
                        label = "Manage Timetable",
                        icon = Icons.Default.CalendarMonth,
                        selected = selectedSection == DeanSettingsSection.MANAGE_TIMETABLE,
                        onClick = { onSelectSection(DeanSettingsSection.MANAGE_TIMETABLE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dean_tab_manage_timetable")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsSwitchTile(
                        label = "Guest Front Page",
                        icon = Icons.Default.Wallpaper,
                        selected = selectedSection == DeanSettingsSection.GUEST_FRONT_PAGE,
                        onClick = { onSelectSection(DeanSettingsSection.GUEST_FRONT_PAGE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dean_tab_guest_front_page")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSection) {
                DeanSettingsSection.ADD_LECTURE -> {
                    item {
                        InlineAddLectureCard(onSaveLecture = onSaveSession)
                    }
                    val existingLectures = sessions.filter { it.sessionTypeEnum == SessionType.LECTURE }
                    item {
                        Text(
                            text = "Published Lectures (${existingLectures.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (existingLectures.isEmpty()) {
                        item { EmptyManageNotice("No scientific lectures added yet.") }
                    } else {
                        items(existingLectures, key = { it.id }) { session ->
                            SessionManageCard(
                                session = session,
                                onEdit = { editingSession = session },
                                onDelete = { onDeleteSession(session.id) }
                            )
                        }
                    }
                }

                DeanSettingsSection.ADD_SPEAKER -> {
                    item {
                        InlineAddSpeakerCard(onSaveSpeaker = onSaveSpeaker)
                    }
                    item {
                        Text(
                            text = "Congress Speakers (${speakers.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (speakers.isEmpty()) {
                        item { EmptyManageNotice("No speakers added yet.") }
                    } else {
                        items(speakers, key = { it.id }) { speaker ->
                            SpeakerManageCard(
                                speaker = speaker,
                                hasCertificate = speakerCertBySpeakerId[speaker.id] != null,
                                onCertificate = {
                                    onIssueSpeakerCertificate(speaker)
                                    previewCertificateSpeaker = speaker
                                },
                                onEdit = { editingSpeaker = speaker },
                                onDelete = { onDeleteSpeaker(speaker.id) }
                            )
                        }
                    }
                }

                DeanSettingsSection.ADD_SPONSOR -> {
                    item {
                        InlineAddSponsorCard(onSavePartner = onSavePartner)
                    }
                    item {
                        Text(
                            text = "Conference Sponsors & Partners (${partners.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (partners.isEmpty()) {
                        item { EmptyManageNotice("No sponsors or partners added yet.") }
                    } else {
                        items(partners, key = { it.id }) { partner ->
                            PartnerManageCard(
                                partner = partner,
                                onEdit = { editingPartner = partner },
                                onDelete = { onDeletePartner(partner.id) }
                            )
                        }
                    }
                }

                DeanSettingsSection.MANAGE_TIMETABLE -> {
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
                                Text("Timetable Sections", style = MaterialTheme.typography.titleMedium)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = timetableMode == SessionType.LECTURE,
                                        onClick = { timetableMode = SessionType.LECTURE },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = {
                                            Text("Lectures by Day", fontWeight = FontWeight.SemiBold)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TempleGold400,
                                            selectedLabelColor = NileNavy900,
                                            selectedLeadingIconColor = NileNavy900
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("timetable_toggle_lectures")
                                    )
                                    FilterChip(
                                        selected = timetableMode == SessionType.WORKSHOP,
                                        onClick = { timetableMode = SessionType.WORKSHOP },
                                        leadingIcon = {
                                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = {
                                            Text("Hands-on Courses", fontWeight = FontWeight.SemiBold)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TempleGold400,
                                            selectedLabelColor = NileNavy900,
                                            selectedLeadingIconColor = NileNavy900
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("timetable_toggle_courses")
                                    )
                                }

                                if (timetableMode == SessionType.LECTURE) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("All", "Day 1", "Day 2")) { dayOption ->
                                            FilterChip(
                                                selected = selectedTimetableDay == dayOption,
                                                onClick = { selectedTimetableDay = dayOption },
                                                label = { Text(if (dayOption == "All") "All Days" else dayOption) },
                                                modifier = Modifier.testTag("timetable_day_${dayOption.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        editingSession = if (timetableMode == SessionType.LECTURE) {
                                            ConferenceSession(
                                                type = SessionType.LECTURE.name,
                                                day = if (selectedTimetableDay == "All") "Day 1" else selectedTimetableDay
                                            )
                                        } else {
                                            ConferenceSession(
                                                type = SessionType.WORKSHOP.name,
                                                capacity = 30L
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("timetable_add_session_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TempleGold500,
                                        contentColor = NileNavy900
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (timetableMode == SessionType.LECTURE) {
                                            "Add Scientific Lecture"
                                        } else {
                                            "Add Hands-on Course"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (filteredTimetableSessions.isEmpty()) {
                        item {
                            EmptyManageNotice(
                                if (timetableMode == SessionType.LECTURE) {
                                    "No lectures scheduled for $selectedTimetableDay yet."
                                } else {
                                    "No hands-on courses added yet."
                                }
                            )
                        }
                    } else {
                        items(filteredTimetableSessions, key = { it.id }) { session ->
                            SessionManageCard(
                                session = session,
                                onEdit = { editingSession = session },
                                onDelete = { onDeleteSession(session.id) }
                            )
                        }
                    }
                }

                DeanSettingsSection.ORGANIZERS -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Dean Credentials & Verified Emails",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TempleGold400
                                )
                                Text(
                                    text = "Dean login uses User Name 'dean' with your password and Google email verification. Manage your password or authorize additional Google emails below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showChangeDeanPasswordDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dean_change_password_button")
                                    ) {
                                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Change Password")
                                    }
                                    Button(
                                        onClick = { showAddDeanEmailDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dean_add_email_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TempleGold500,
                                            contentColor = NileNavy900
                                        )
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Dean Email", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Primary Dean Account", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = ConferenceRepository.DEAN_EMAIL,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TempleGold400
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = authorizedDeans.filter { it.email != ConferenceRepository.DEAN_EMAIL },
                        key = { "dean_${it.id}" }
                    ) { deanEntry ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(deanEntry.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = deanEntry.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TempleGold400
                                    )
                                }
                                if (deanEntry.email != ConferenceRepository.DEAN_EMAIL) {
                                    IconButton(onClick = { onRemoveDeanEmail(deanEntry.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Revoke Dean email",
                                            tint = CrimsonAlert
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { showAddOrganizerDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dean_add_organizer_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TempleGold500,
                                contentColor = NileNavy900
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Authorize Organizer by Google Email", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (organizers.isEmpty()) {
                        item {
                            EmptyManageNotice("No external organizers authorized yet. Add any Google email above to grant QR Scanner & Hall Alerts access.")
                        }
                    } else {
                        items(organizers, key = { it.id }) { org ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(org.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = org.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (org.assignedHall.isNotBlank()) {
                                            Text(
                                                text = "Assigned: ${org.assignedHall}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TempleGold600
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onRemoveOrganizer(org.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Revoke organizer", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }

                DeanSettingsSection.GUEST_FRONT_PAGE -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Guest Front Page Slides (${frontPageSlides.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TempleGold400
                                )
                                Text(
                                    text = "Create and manage multiple slides for the Guest Home page. Each slide uses its own image, Bold Word headline, and Normal Words description.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingSlide = FrontPageSlide(
                                            boldHeadline = GuestFrontPageConfig.DEFAULT_BOLD_HEADLINE,
                                            normalWords = GuestFrontPageConfig.DEFAULT_NORMAL_WORDS,
                                            sortOrder = (frontPageSlides.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
                                            published = true
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("add_front_page_slide_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TempleGold500,
                                        contentColor = NileNavy900
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Slide", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (frontPageSlides.isEmpty()) {
                        item {
                            EmptyManageNotice("No Guest Front Page slides created yet. Tap Add Slide above to publish your first slide.")
                        }
                    } else {
                        itemsIndexed(frontPageSlides, key = { _, slide -> slide.id }) { index, slide ->
                            FrontPageSlideManageCard(
                                slideNumber = index + 1,
                                slide = slide,
                                onEdit = { editingSlide = slide },
                                onDelete = { onDeleteFrontPageSlide(slide.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingSession?.let { initial ->
        SessionEditorDialog(
            initial = initial,
            onDismiss = { editingSession = null },
            onSave = { updated, notify ->
                onSaveSession(updated, notify)
                editingSession = null
            }
        )
    }

    editingSpeaker?.let { initial ->
        SpeakerEditorDialog(
            initial = initial,
            onDismiss = { editingSpeaker = null },
            onSave = { updated ->
                onSaveSpeaker(updated)
                editingSpeaker = null
            }
        )
    }

    editingPartner?.let { initial ->
        PartnerEditorDialog(
            initial = initial,
            onDismiss = { editingPartner = null },
            onSave = { updated ->
                onSavePartner(updated)
                editingPartner = null
            }
        )
    }

    editingSlide?.let { initial ->
        FrontPageSlideEditorDialog(
            initial = initial,
            onDismiss = { editingSlide = null },
            onSave = { updated ->
                onSaveFrontPageSlide(updated)
                editingSlide = null
            }
        )
    }

    if (showAddOrganizerDialog) {
        AddOrganizerDialog(
            onDismiss = { showAddOrganizerDialog = false },
            onSave = { email, name, hall ->
                onAddOrganizer(email, name, hall)
                showAddOrganizerDialog = false
            }
        )
    }

    if (showChangeDeanPasswordDialog) {
        ChangeDeanPasswordDialog(
            onDismiss = { showChangeDeanPasswordDialog = false },
            onSave = { newPassword ->
                onUpdateDeanPassword(newPassword)
                showChangeDeanPasswordDialog = false
            }
        )
    }

    if (showAddDeanEmailDialog) {
        AddDeanEmailDialog(
            onDismiss = { showAddDeanEmailDialog = false },
            onSave = { email, name ->
                onAddDeanEmail(email, name)
                showAddDeanEmailDialog = false
            }
        )
    }

    previewCertificateSpeaker?.let { speaker ->
        SpeakerCertificatePreviewDialog(
            speaker = speaker,
            issuedRecord = speakerCertBySpeakerId[speaker.id],
            onShowMessage = onShowMessage,
            onDismiss = { previewCertificateSpeaker = null }
        )
    }
}

@Composable
private fun FrontPageSlideManageCard(
    slideNumber: Int,
    slide: FrontPageSlide,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NileNavy100
                ) {
                    Text(
                        text = "Slide $slideNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = TempleGold400,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_slide_${slide.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit slide")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_slide_${slide.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete slide", tint = CrimsonAlert)
                    }
                }
            }

            GuestFrontPageBanner(
                backgroundImageUrl = slide.slideImageUrl,
                boldHeadline = slide.boldHeadline,
                normalWords = slide.normalWords,
                welcomeName = null,
                modifier = Modifier.testTag("manage_slide_preview_${slide.id}")
            )
        }
    }
}

@Composable
private fun FrontPageSlideEditorDialog(
    initial: FrontPageSlide,
    onDismiss: () -> Unit,
    onSave: (FrontPageSlide) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var slideImageUrl by remember { mutableStateOf(initial.slideImageUrl) }
    var boldHeadline by remember { mutableStateOf(initial.boldHeadline) }
    var normalWords by remember { mutableStateOf(initial.normalWords) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            statusError = null
            scope.launch {
                ImageUtils.processBannerToDataUri(context, uri)
                    .onSuccess { compressedUri ->
                        slideImageUrl = compressedUri
                    }
                    .onFailure { err ->
                        statusError = err.localizedMessage ?: "Failed to process slide image."
                    }
                isProcessingImage = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial.id.isBlank()) "Add Slide" else "Edit Slide")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Live Slide Preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = TempleGold400
                )

                GuestFrontPageBanner(
                    backgroundImageUrl = slideImageUrl,
                    boldHeadline = boldHeadline,
                    normalWords = normalWords,
                    welcomeName = "Dr. Guest Delegate",
                    modifier = Modifier.testTag("slide_editor_live_preview")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingImage,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_slide_image_button")
                    ) {
                        if (isProcessingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compressing...")
                        } else {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (slideImageUrl.isBlank()) "Upload Slide Image" else "Change Image")
                        }
                    }

                    if (slideImageUrl.isNotBlank() && !isProcessingImage) {
                        TextButton(
                            onClick = {
                                slideImageUrl = ""
                                statusError = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert),
                            modifier = Modifier.testTag("clear_slide_image_button")
                        ) {
                            Text("Remove")
                        }
                    }
                }

                if (slideImageUrl.startsWith("data:image/")) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = NileNavy100.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Slide image attached & compressed for real-time sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TempleGold400,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = slideImageUrl,
                        onValueChange = {
                            slideImageUrl = it
                            statusError = null
                        },
                        label = { Text("Or Link Slide Image (https://...)") },
                        placeholder = { Text("https://example.com/slide.jpg") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slide_image_url_input")
                    )
                }

                OutlinedTextField(
                    value = boldHeadline,
                    onValueChange = {
                        boldHeadline = it
                        statusError = null
                    },
                    label = { Text("Bold Word (Main Headline) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slide_bold_input")
                )

                OutlinedTextField(
                    value = normalWords,
                    onValueChange = {
                        normalWords = it
                        statusError = null
                    },
                    label = { Text("Normal Words (Description Text)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slide_normal_input")
                )

                if (!statusError.isNullOrBlank()) {
                    Text(
                        text = statusError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessingImage,
                onClick = {
                    val cleanImage = slideImageUrl.trim()
                    val cleanBold = boldHeadline.trim()
                    when {
                        cleanBold.isEmpty() -> {
                            statusError = "Please enter a Bold Word headline for this slide."
                        }
                        cleanImage.isNotEmpty() &&
                            !cleanImage.startsWith("https://") &&
                            !cleanImage.startsWith("data:image/") -> {
                            statusError = "Slide image link must start with https:// or be uploaded."
                        }
                        else -> {
                            onSave(
                                initial.copy(
                                    slideImageUrl = cleanImage,
                                    boldHeadline = cleanBold,
                                    normalWords = normalWords.trim(),
                                    published = true
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_slide_button")
            ) {
                Text("Save Slide")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingsSwitchTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) TempleGold400 else NileNavy100.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) TempleGold400 else TempleGold500.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NileNavy900 else TempleGold400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) NileNavy900 else Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InlineAddLectureCard(
    onSaveLecture: (ConferenceSession, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var speakerName by remember { mutableStateOf("") }
    var track by remember { mutableStateOf("Implantology") }
    var day by remember { mutableStateOf("Day 1") }
    var startTime by remember { mutableStateOf("10:00") }
    var endTime by remember { mutableStateOf("11:30") }
    var hall by remember { mutableStateOf("Main Auditorium") }
    var capacityStr by remember { mutableStateOf("180") }
    var cmeStr by remember { mutableStateOf("1.5") }
    var description by remember { mutableStateOf("") }
    var notifyAttendees by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Scientific Lecture", style = MaterialTheme.typography.titleMedium, color = TempleGold400)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Lecture Title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_lecture_title_input")
            )
            OutlinedTextField(
                value = speakerName,
                onValueChange = { speakerName = it; validationError = null },
                label = { Text("Speaker / Lecturer *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_lecture_speaker_input")
            )
            OutlinedTextField(
                value = track,
                onValueChange = { track = it },
                label = { Text("Track / Specialty") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Day 1", "Day 2").forEach { d ->
                    FilterChip(
                        selected = day == d,
                        onClick = { day = d },
                        label = { Text(d) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Start") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { endTime = it },
                    label = { Text("End") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = hall,
                onValueChange = { hall = it },
                label = { Text("Hall") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = capacityStr,
                    onValueChange = { capacityStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Capacity") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cmeStr,
                    onValueChange = { cmeStr = it },
                    label = { Text("CME Hrs") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Abstract / Notes (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notify attendees instantly", style = MaterialTheme.typography.bodySmall)
                Switch(checked = notifyAttendees, onCheckedChange = { notifyAttendees = it })
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanSpeaker = speakerName.trim()
                    when {
                        cleanTitle.length < 2 -> validationError = "Please enter a lecture title (at least 2 characters)."
                        cleanSpeaker.isEmpty() -> validationError = "Please enter the speaker name."
                        else -> {
                            onSaveLecture(
                                ConferenceSession(
                                    title = cleanTitle,
                                    type = SessionType.LECTURE.name,
                                    track = track.trim().ifBlank { "General Dentistry" },
                                    day = day,
                                    startTime = startTime.trim().ifBlank { "09:00" },
                                    endTime = endTime.trim().ifBlank { "10:30" },
                                    hall = hall.trim().ifBlank { "Main Auditorium" },
                                    speakerName = cleanSpeaker,
                                    description = description.trim(),
                                    capacity = capacityStr.toLongOrNull()?.coerceIn(1L, 2000L) ?: 150L,
                                    cmeHours = cmeStr.toDoubleOrNull()?.coerceIn(0.0, 20.0) ?: 1.5,
                                    status = SessionStatus.ON_TIME.name,
                                    published = true
                                ),
                                notifyAttendees
                            )
                            title = ""
                            speakerName = ""
                            description = ""
                            validationError = null
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("inline_save_lecture_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TempleGold500,
                    contentColor = NileNavy900
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publish Lecture", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InlineAddSpeakerCard(
    onSaveSpeaker: (Speaker) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var affiliation by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Egypt") }
    var bio by remember { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            validationError = null
            scope.launch {
                ImageUtils.processPortraitToDataUri(context, uri)
                    .onSuccess { compressed -> photoUrl = compressed }
                    .onFailure { err -> validationError = err.localizedMessage ?: "Failed to process image." }
                isProcessingPhoto = false
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("Add Keynote Speaker", style = MaterialTheme.typography.titleMedium, color = TempleGold400)
            }

            SpeakerAvatar(
                name = name.ifBlank { "DR" },
                photoUrl = photoUrl,
                size = 88.dp,
                borderWidth = 2.dp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingPhoto,
                    modifier = Modifier.testTag("inline_upload_speaker_photo")
                ) {
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compressing...")
                    } else {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUrl.isBlank()) "Upload Photo" else "Change Photo")
                    }
                }
                if (photoUrl.isNotBlank() && !isProcessingPhoto) {
                    TextButton(
                        onClick = { photoUrl = "" },
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert)
                    ) {
                        Text("Remove")
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text("Speaker Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_speaker_name_input")
            )
            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it; validationError = null },
                label = { Text("Specialty *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_speaker_specialty_input")
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Academic Title (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = affiliation,
                onValueChange = { affiliation = it },
                label = { Text("University / Hospital (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("Country") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Short Biography (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Button(
                enabled = !isProcessingPhoto,
                onClick = {
                    val cleanName = name.trim()
                    val cleanSpecialty = specialty.trim()
                    when {
                        cleanName.length < 2 -> validationError = "Please enter the speaker's name (at least 2 characters)."
                        cleanSpecialty.isEmpty() -> validationError = "Please enter the speaker's specialty."
                        else -> {
                            onSaveSpeaker(
                                Speaker(
                                    name = cleanName,
                                    specialty = cleanSpecialty,
                                    photoUrl = photoUrl,
                                    title = title.trim().ifBlank { "Keynote Speaker" },
                                    affiliation = affiliation.trim().ifBlank { "5th IDC Qena University" },
                                    country = country.trim().ifBlank { "Egypt" },
                                    bio = bio.trim().ifBlank { "Keynote lecturer at the 5th IDC Qena University." },
                                    published = true
                                )
                            )
                            name = ""
                            specialty = ""
                            photoUrl = ""
                            title = ""
                            affiliation = ""
                            bio = ""
                            validationError = null
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("inline_save_speaker_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TempleGold500,
                    contentColor = NileNavy900
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Speaker", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InlineAddSponsorCard(
    onSavePartner: (Partner) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf(PartnerTier.GOLD.name) }
    var category by remember { mutableStateOf("") }
    var booth by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Conference Sponsor", style = MaterialTheme.typography.titleMedium, color = TempleGold400)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text("Sponsor / Company Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_sponsor_name_input")
            )

            Text("Sponsorship Tier", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PartnerTier.entries.forEach { t ->
                    FilterChip(
                        selected = tier == t.name,
                        onClick = { tier = t.name },
                        label = { Text(t.label) }
                    )
                }
            }

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category (e.g. Implant Systems)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = booth,
                onValueChange = { booth = it },
                label = { Text("Booth Number (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.length < 2) {
                        validationError = "Please enter the sponsor name (at least 2 characters)."
                    } else {
                        onSavePartner(
                            Partner(
                                name = cleanName,
                                tier = tier,
                                category = category.trim().ifBlank { "Dental Industry Partner" },
                                boothNumber = booth.trim(),
                                description = description.trim().ifBlank { "Official sponsor of the 5th IDC Qena University." },
                                published = true
                            )
                        )
                        name = ""
                        category = ""
                        booth = ""
                        description = ""
                        validationError = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("inline_save_sponsor_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TempleGold500,
                    contentColor = NileNavy900
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Sponsor", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SessionManageCard(
    session: ConferenceSession,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SessionStatusPill(session.sessionStatusEnum)
                Text(session.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${session.day} • ${session.startTime}–${session.endTime} • ${session.hall}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = session.speakerName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TempleGold600
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit session")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete session", tint = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun SpeakerManageCard(
    speaker: Speaker,
    hasCertificate: Boolean,
    onCertificate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeakerAvatar(
                name = speaker.name,
                photoUrl = speaker.photoUrl,
                size = 48.dp,
                borderWidth = 1.5.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = speaker.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        onClick = onCertificate,
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasCertificate) TempleGold100 else TempleGold500,
                        border = if (hasCertificate) {
                            BorderStroke(1.dp, TempleGold400.copy(alpha = 0.75f))
                        } else null,
                        modifier = Modifier.testTag("speaker_certificate_button_${speaker.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = "Release speaker certificate",
                                tint = if (hasCertificate) TempleGold400 else NileNavy900,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Certificate",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasCertificate) TempleGold400 else NileNavy900,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = "${speaker.title} • ${speaker.affiliation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${speaker.specialty} (${speaker.country})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TempleGold600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit speaker")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete speaker", tint = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun SpeakerCertificatePreviewDialog(
    speaker: Speaker,
    issuedRecord: SpeakerCertificateRecord?,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloadingPng by remember { mutableStateOf(false) }
    var lastSavedPngPath by remember { mutableStateOf<String?>(null) }

    val speakerName = (issuedRecord?.speakerName?.takeIf { it.isNotBlank() } ?: speaker.name).trim()
    val certCode = issuedRecord?.certificateCode?.takeIf { it.isNotBlank() }
        ?: ("IDC5-SPK-" + speaker.id.uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(16)
            .ifBlank { "SPEAKER" })

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("speaker_certificate_preview_dialog"),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = WarmParchment),
                border = BorderStroke(1.5.dp, TempleGold500.copy(alpha = 0.9f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = TempleGold600,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Certificate of Speaker",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NileNavy900,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$speakerName • ${speaker.affiliation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NileNavy800,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (issuedRecord != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldContainer
                            ) {
                                Text(
                                    text = "Released",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("speaker_certificate_close_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close certificate preview",
                                tint = NileNavy900
                            )
                        }
                    }

                    OfficialCertificatePreview(
                        recipientName = speakerName,
                        creditHours = 0.0,
                        certificateType = CertificateType.SPEAKER,
                        modifier = Modifier.testTag("speaker_certificate_preview")
                    )

                    if (!lastSavedPngPath.isNullOrBlank()) {
                        Text(
                            text = "Saved PNG: $lastSavedPngPath",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0F6B48)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!isDownloadingPng) {
                                    isDownloadingPng = true
                                    scope.launch {
                                        CertificateUtils.saveCertificatePng(
                                            context = context,
                                            recipientName = speakerName,
                                            creditHours = 0.0,
                                            certificateCode = certCode,
                                            certificateType = CertificateType.SPEAKER
                                        ).onSuccess { result ->
                                            lastSavedPngPath = result.displayPath
                                            onShowMessage("Speaker certificate PNG saved to ${result.displayPath}")
                                        }.onFailure { err ->
                                            onShowMessage(err.localizedMessage ?: "Failed to save PNG")
                                        }
                                        isDownloadingPng = false
                                    }
                                }
                            },
                            enabled = !isDownloadingPng,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("speaker_certificate_download_png"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NileNavy800,
                                contentColor = Color.White
                            )
                        ) {
                            if (isDownloadingPng) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isDownloadingPng) "Saving..." else "Download PNG")
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("speaker_certificate_close_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NileNavy800),
                            border = BorderStroke(1.dp, NileNavy800.copy(alpha = 0.5f))
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerManageCard(
    partner: Partner,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PartnerTierBadge(partner.tierEnum)
                Text(partner.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${partner.category} ${if (partner.boothNumber.isNotBlank()) "• ${partner.boothNumber}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit partner")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete partner", tint = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun EmptyManageNotice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 20.dp)
    )
}

@Composable
private fun SessionEditorDialog(
    initial: ConferenceSession,
    onDismiss: () -> Unit,
    onSave: (ConferenceSession, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var track by remember { mutableStateOf(initial.track.ifBlank { "Implantology" }) }
    var day by remember {
        mutableStateOf(
            when (initial.day) {
                "Day 1", "Day 2" -> initial.day
                "Day 3" -> "Day 2"
                else -> "Day 1"
            }
        )
    }
    var startTime by remember { mutableStateOf(initial.startTime.ifBlank { "10:00" }) }
    var endTime by remember { mutableStateOf(initial.endTime.ifBlank { "11:30" }) }
    var hall by remember { mutableStateOf(initial.hall.ifBlank { "Main Auditorium" }) }
    var speakerName by remember { mutableStateOf(initial.speakerName) }
    var description by remember { mutableStateOf(initial.description) }
    var capacityStr by remember { mutableStateOf(initial.capacity.toString()) }
    var cmeStr by remember { mutableStateOf(initial.cmeHours.toString()) }
    var status by remember { mutableStateOf(initial.status) }
    var statusNote by remember { mutableStateOf(initial.statusNote) }
    var notifyAttendees by remember { mutableStateOf(initial.id.isNotBlank()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id.isBlank()) "New ${initial.sessionTypeEnum.label}"
                else "Edit ${initial.sessionTypeEnum.label}"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = speakerName, onValueChange = { speakerName = it }, label = { Text("Speaker / Instructor") })
                OutlinedTextField(value = track, onValueChange = { track = it }, label = { Text("Track") })

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Day 1", "Day 2").forEach { d ->
                        FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = hall, onValueChange = { hall = it }, label = { Text("Hall / Lab") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = capacityStr, onValueChange = { capacityStr = it }, label = { Text("Capacity") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cmeStr, onValueChange = { cmeStr = it }, label = { Text("CME Hrs") }, modifier = Modifier.weight(1f))
                }

                Text("Live Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SessionStatus.entries) { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(value = statusNote, onValueChange = { statusNote = it }, label = { Text("Schedule Status Note (Optional)") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Abstract / Description") }, minLines = 2)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Send instant schedule notification", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = notifyAttendees, onCheckedChange = { notifyAttendees = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 2 && speakerName.isNotBlank()) {
                        onSave(
                            initial.copy(
                                title = title.trim(),
                                track = track.trim().ifBlank { "General Dentistry" },
                                day = day,
                                startTime = startTime.trim().ifBlank { "09:00" },
                                endTime = endTime.trim().ifBlank { "10:30" },
                                hall = hall.trim().ifBlank { "Main Auditorium" },
                                speakerName = speakerName.trim(),
                                description = description.trim(),
                                capacity = capacityStr.toLongOrNull()?.coerceIn(1L, 2000L) ?: 100L,
                                cmeHours = cmeStr.toDoubleOrNull()?.coerceIn(0.0, 20.0) ?: 1.5,
                                status = status,
                                statusNote = statusNote.trim(),
                                published = true
                            ),
                            notifyAttendees
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SpeakerEditorDialog(
    initial: Speaker,
    onDismiss: () -> Unit,
    onSave: (Speaker) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial.name) }
    var specialty by remember { mutableStateOf(initial.specialty) }
    var photoUrl by remember { mutableStateOf(initial.photoUrl) }
    var title by remember { mutableStateOf(initial.title) }
    var affiliation by remember { mutableStateOf(initial.affiliation) }
    var country by remember { mutableStateOf(initial.country.ifBlank { "Egypt" }) }
    var bio by remember { mutableStateOf(initial.bio) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var photoStatusError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            photoStatusError = null
            scope.launch {
                ImageUtils.processPortraitToDataUri(context, uri)
                    .onSuccess { compressedUri ->
                        photoUrl = compressedUri
                    }
                    .onFailure { err ->
                        photoStatusError = err.localizedMessage ?: "Unable to process portrait image."
                    }
                isProcessingPhoto = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Speaker" else "Edit Speaker") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SpeakerAvatar(
                    name = name.ifBlank { "DR" },
                    photoUrl = photoUrl,
                    size = 96.dp,
                    borderWidth = 2.5.dp,
                    modifier = Modifier.testTag("speaker_portrait_preview")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingPhoto,
                        modifier = Modifier.testTag("upload_speaker_photo_button")
                    ) {
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compressing...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "Upload speaker photo",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoUrl.isBlank()) "Upload Photo" else "Change Photo")
                        }
                    }

                    if (photoUrl.isNotBlank() && !isProcessingPhoto) {
                        TextButton(
                            onClick = { photoUrl = "" },
                            colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert),
                            modifier = Modifier.testTag("remove_speaker_photo_button")
                        ) {
                            Text("Remove")
                        }
                    }
                }

                Text(
                    text = "Automatically center-cropped & compressed for Guest display.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!photoStatusError.isNullOrBlank()) {
                    Text(
                        text = photoStatusError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        photoStatusError = null
                    },
                    label = { Text("Speaker Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speaker_name_input")
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = {
                        specialty = it
                        photoStatusError = null
                    },
                    label = { Text("Specialty *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speaker_specialty_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Academic Title (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = affiliation,
                    onValueChange = { affiliation = it },
                    label = { Text("University / Hospital (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Short Biography (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessingPhoto,
                onClick = {
                    val cleanName = name.trim()
                    val cleanSpecialty = specialty.trim()
                    when {
                        cleanName.length < 2 -> {
                            photoStatusError = "Please enter the speaker's name (at least 2 characters)."
                        }
                        cleanSpecialty.isEmpty() -> {
                            photoStatusError = "Please enter the speaker's specialty."
                        }
                        else -> {
                            onSave(
                                initial.copy(
                                    name = cleanName,
                                    specialty = cleanSpecialty,
                                    photoUrl = photoUrl,
                                    title = title.trim().ifBlank { "Keynote Speaker" },
                                    affiliation = affiliation.trim().ifBlank { "5th IDC Qena University" },
                                    country = country.trim().ifBlank { "Egypt" },
                                    bio = bio.trim().ifBlank { "Keynote lecturer at the 5th IDC Qena University." },
                                    published = true
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_speaker_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PartnerEditorDialog(
    initial: Partner,
    onDismiss: () -> Unit,
    onSave: (Partner) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var tier by remember { mutableStateOf(initial.tier) }
    var category by remember { mutableStateOf(initial.category) }
    var booth by remember { mutableStateOf(initial.boothNumber) }
    var description by remember { mutableStateOf(initial.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Partner" else "Edit Partner") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company / Partner Name") })
                Text("Sponsorship Tier", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PartnerTier.entries.forEach { t ->
                        FilterChip(selected = tier == t.name, onClick = { tier = t.name }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                OutlinedTextField(value = booth, onValueChange = { booth = it }, label = { Text("Booth Number (Optional)") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                tier = tier,
                                category = category.trim().ifBlank { "Dental Industry Partner" },
                                boothNumber = booth.trim(),
                                description = description.trim().ifBlank { "Official sponsor of the 5th IDC Qena University." },
                                published = true
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddOrganizerDialog(
    onDismiss: () -> Unit,
    onSave: (email: String, name: String, hall: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var hall by remember { mutableStateOf("Main Auditorium") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Authorize Organizer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Grant QR Scanner & Hall Alerts permissions to a team member's Google account.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email Address") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Organizer Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = hall,
                    onValueChange = { hall = it },
                    label = { Text("Assigned Hall / Gate") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (email.contains("@") && email.contains(".")) {
                        onSave(email, name, hall)
                    }
                }
            ) { Text("Authorize") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChangeDeanPasswordDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Dean Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Updates the salted password hash for User Name 'dean' on this verified Google account.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMsg = null
                    },
                    label = { Text("New Dean Password (min 8 chars)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_dean_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMsg = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_dean_password_input")
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPassword.length < 8 -> {
                            errorMsg = "Password must be at least 8 characters."
                        }
                        newPassword != confirmPassword -> {
                            errorMsg = "Passwords do not match."
                        }
                        else -> onSave(newPassword)
                    }
                },
                modifier = Modifier.testTag("save_dean_password_button")
            ) {
                Text("Save Password")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDeanEmailDialog(
    onDismiss: () -> Unit,
    onSave: (email: String, name: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Authorize Dean Google Email") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Allow an additional verified Google email to sign in as 'dean' and access the Dean Console.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it.trim()
                        errorMsg = null
                    },
                    label = { Text("Google Email Address *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_dean_email_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dean / Co-Dean Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!email.contains("@") || !email.contains(".")) {
                        errorMsg = "Enter a valid Google email address."
                    } else {
                        onSave(email, name)
                    }
                },
                modifier = Modifier.testTag("save_dean_email_button")
            ) {
                Text("Authorize")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
