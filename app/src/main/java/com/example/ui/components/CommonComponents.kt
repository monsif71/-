package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.util.ImageUtils
import com.example.data.model.Announcement
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.PartnerTier
import com.example.data.model.SessionStatus
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DiamondBg
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBg
import com.example.ui.theme.GoldTier
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.PlatinumBg
import com.example.ui.theme.PlatinumSlate
import com.example.ui.theme.TempleGold100
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600
import com.example.util.QrCodeUtils

fun Modifier.idcPatternedBackground(): Modifier = this.drawWithCache {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(DarkBackground, Color(0xFF062344), DarkBackground)
    )
    val oceanStroke = Color(0xFF2CB5D4).copy(alpha = 0.065f)
    val goldStroke = Color(0xFFD6B15E).copy(alpha = 0.045f)
    val gridColor = Color(0xFF1C4673).copy(alpha = 0.18f)
    val strokeThin = Stroke(width = 1.2.dp.toPx())
    val gridStrokePx = 0.6.dp.toPx()
    val step = 64.dp.toPx()

    onDrawBehind {
        drawRect(brush = backgroundBrush)
        drawCircle(
            color = oceanStroke,
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.92f, size.height * 0.14f),
            style = strokeThin
        )
        drawCircle(
            color = goldStroke,
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.92f, size.height * 0.14f),
            style = strokeThin
        )
        drawCircle(
            color = oceanStroke,
            radius = size.minDimension * 0.36f,
            center = Offset(size.width * 0.06f, size.height * 0.62f),
            style = strokeThin
        )
        drawCircle(
            color = goldStroke,
            radius = size.minDimension * 0.22f,
            center = Offset(size.width * 0.06f, size.height * 0.62f),
            style = strokeThin
        )
        var y = step
        while (y < size.height) {
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = gridStrokePx
            )
            y += step
        }
    }
}

@Composable
fun IdcTopHeader(
    activeRole: UserRole,
    grantedRole: UserRole,
    announcementCount: Int,
    urgentCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenProfileRoleSheet: () -> Unit
) {
    Surface(
        color = NileNavy900,
        contentColor = Color.White,
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_idc_emblem_1797074230962),
                    contentDescription = "5th IDC Qena Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, TempleGold500, CircleShape)
                )
                Column {
                    Text(
                        text = "5th IDC Qena",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeRole.label} Portal",
                        style = MaterialTheme.typography.labelSmall,
                        color = TempleGold500,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (grantedRole != UserRole.GUEST) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TempleGold500.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold500.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenProfileRoleSheet)
                            .testTag("role_switcher_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when (activeRole) {
                                    UserRole.DEAN -> Icons.Default.AdminPanelSettings
                                    UserRole.ORGANIZER -> Icons.Default.QrCodeScanner
                                    UserRole.GUEST -> Icons.Default.Person
                                },
                                contentDescription = "Switch role",
                                tint = TempleGold500,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeRole.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (announcementCount > 0) {
                                Badge(
                                    containerColor = if (urgentCount > 0) CrimsonAlert else TempleGold500,
                                    contentColor = if (urgentCount > 0) Color.White else NileNavy900
                                ) {
                                    Text(announcementCount.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Conference notifications",
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onOpenProfileRoleSheet,
                    modifier = Modifier.testTag("profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile and settings",
                        tint = Color.White
                    )
                }
            }
            }
            HorizontalDivider(
                color = TempleGold500.copy(alpha = 0.28f),
                thickness = 0.75.dp
            )
        }
    }
}

@Composable
fun SessionStatusPill(status: SessionStatus) {
    val (bg, fg) = when (status) {
        SessionStatus.LIVE_NOW -> EmeraldContainer to EmeraldSuccess
        SessionStatus.ON_TIME -> NileNavy100 to Color(0xFF93C5FD)
        SessionStatus.DELAYED -> AmberContainer to AmberWarning
        SessionStatus.ROOM_CHANGED -> CrimsonContainer to CrimsonAlert
        SessionStatus.COMPLETED -> Color(0xFF1E293B) to Color(0xFFCBD5E1)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PartnerTierBadge(tier: PartnerTier) {
    val (bg, fg) = when (tier) {
        PartnerTier.DIAMOND -> DiamondBg to DiamondBlue
        PartnerTier.PLATINUM -> PlatinumBg to PlatinumSlate
        PartnerTier.GOLD -> GoldBg to GoldTier
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    announcements: List<Announcement>,
    pendingStaffNotifications: List<StaffNotification> = emptyList(),
    isDean: Boolean = false,
    onApproveAccount: (StaffNotification) -> Unit = {},
    onDeclineAccount: (StaffNotification) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        contentColor = Color(0xFFF8FAFC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = TempleGold600)
                    Column {
                        Text("Live Congress Alerts", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Real-time announcements & approval alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (announcements.isEmpty() && pendingStaffNotifications.isEmpty()) {
                Text(
                    text = "No live announcements yet. Updates from the Dean & Hall Organizers will appear here instantly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pendingStaffNotifications.isNotEmpty()) {
                        item {
                            Text(
                                text = "PENDING ACCOUNT APPROVALS (${pendingStaffNotifications.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleGold600
                            )
                        }
                        items(pendingStaffNotifications, key = { "notif_${it.id}" }) { req ->
                            com.example.ui.screens.ApprovalNotificationCard(
                                notification = req,
                                canAct = ApprovalStatus.canRoleManageApprovalAccount(
                                    reviewerRole = if (isDean) UserRole.DEAN else UserRole.ORGANIZER,
                                    requestedRole = req.requestedRoleEnum
                                ),
                                onApprove = { onApproveAccount(req) },
                                onDecline = { onDeclineAccount(req) }
                            )
                        }
                    }
                    items(announcements, key = { it.id }) { ann ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (ann.urgent) CrimsonContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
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
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = "Urgent",
                                                tint = CrimsonAlert,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = ann.categoryEnum.label.uppercase(),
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
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = ann.title, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = ann.message, style = MaterialTheme.typography.bodyMedium)
                                if (ann.hall.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Hall: ${ann.hall} • By ${ann.authorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAndRoleSheet(
    profile: AttendeeProfile?,
    grantedRole: UserRole,
    activeRole: UserRole,
    onSwitchRole: (UserRole) -> Unit,
    onUpdateProfile: (fullName: String, affiliation: String, specialty: String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember(profile?.fullName) { mutableStateOf(profile?.fullName ?: "") }
    var affiliation by remember(profile?.affiliation) { mutableStateOf(profile?.affiliation ?: "") }
    var specialty by remember(profile?.specialty) { mutableStateOf(profile?.specialty ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        contentColor = Color(0xFFF8FAFC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Delegate Profile & Portal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = profile?.email ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (profile != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TempleGold100
                    ) {
                        Text(
                            text = profile.ticketCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold600,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (grantedRole != UserRole.GUEST) {
                Text("Active Portal Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val availableRoles = when (grantedRole) {
                        UserRole.DEAN -> listOf(UserRole.GUEST, UserRole.ORGANIZER, UserRole.DEAN)
                        UserRole.ORGANIZER -> listOf(UserRole.GUEST, UserRole.ORGANIZER)
                        UserRole.GUEST -> listOf(UserRole.GUEST)
                    }
                    availableRoles.forEach { role ->
                        FilterChip(
                            selected = activeRole == role,
                            onClick = { onSwitchRole(role) },
                            label = { Text(role.label) },
                            leadingIcon = if (activeRole == role) {
                                { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NileNavy800,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = TempleGold500
                            ),
                            modifier = Modifier.testTag("switch_role_${role.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider()
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Certificate Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = affiliation,
                onValueChange = { affiliation = it },
                label = { Text("University / Clinic Affiliation") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it },
                label = { Text("Dental Specialty") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (fullName.isNotBlank()) {
                            onUpdateProfile(fullName, affiliation, specialty)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_profile_button")
                ) {
                    Text("Save Profile")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sign_out_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun SpeakerAvatar(
    name: String,
    photoUrl: String,
    size: Dp = 58.dp,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(photoUrl) {
        if (photoUrl.startsWith("data:image/")) {
            ImageUtils.decodeDataUriToImageBitmap(photoUrl)
        } else {
            null
        }
    }
    val initials = remember(name) {
        name.split(" ")
            .filter { it.isNotBlank() && !it.endsWith(".") }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "DR" }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NileNavy800)
            .border(borderWidth, TempleGold500, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "$name portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            photoUrl.startsWith("https://") -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = if (size >= 80.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    color = TempleGold400,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GuestFrontPageBanner(
    backgroundImageUrl: String,
    boldHeadline: String,
    normalWords: String,
    welcomeName: String? = null,
    modifier: Modifier = Modifier
) {
    val decodedBackground = remember(backgroundImageUrl) {
        if (backgroundImageUrl.startsWith("data:image/")) {
            ImageUtils.decodeDataUriToImageBitmap(backgroundImageUrl)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(NileNavy900, NileNavy800)
                )
            )
            .border(1.dp, TempleGold500.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
    ) {
        when {
            decodedBackground != null -> {
                Image(
                    bitmap = decodedBackground,
                    contentDescription = "Guest front page background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            backgroundImageUrl.startsWith("https://") -> {
                AsyncImage(
                    model = backgroundImageUrl,
                    contentDescription = "Guest front page background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }

        // Dark contrast overlay ensures readable headline & normal copy over any background image
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB8031428),
                            Color(0xD9041B35)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_idc_emblem_1797074230962),
                    contentDescription = "5th IDC Qena University Winged Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(2.dp, TempleGold400, CircleShape)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "5th IDC QENA UNIVERSITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TempleGold400
                    )
                    Text(
                        text = boldHeadline.ifBlank { "International Dental Congress" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    if (!welcomeName.isNullOrBlank()) {
                        Text(
                            text = "Welcome, $welcomeName",
                            style = MaterialTheme.typography.labelMedium,
                            color = TempleGold400
                        )
                    }
                }
            }

            if (normalWords.isNotBlank()) {
                Text(
                    text = normalWords,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}
