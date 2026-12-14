package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.Qualification
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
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
import com.example.util.QrCodeUtils

@Composable
fun AccountApprovalsScreen(
    notifications: List<StaffNotification>,
    isDean: Boolean,
    onApprove: (StaffNotification) -> Unit,
    onDecline: (StaffNotification) -> Unit,
    onEditAccount: (
        notification: StaffNotification,
        fullName: String,
        nationalId: String,
        qualification: Qualification,
        accountType: UserRole,
        approvalStatus: ApprovalStatus
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteAccount: (StaffNotification) -> Unit = {}
) {
    val reviewerRole = if (isDean) UserRole.DEAN else UserRole.ORGANIZER
    var deanFilter by remember { mutableStateOf("ALL") } // ALL, PENDING, REJECTED, ORGANIZER, GUEST
    var editingNotification by remember { mutableStateOf<StaffNotification?>(null) }
    var deletingNotification by remember { mutableStateOf<StaffNotification?>(null) }

    val scopedNotifications = remember(notifications, isDean, deanFilter) {
        if (!isDean) {
            notifications.filter { it.requestedRoleEnum == UserRole.GUEST }
        } else {
            when (deanFilter) {
                "PENDING" -> notifications.filter { it.approvalStatusEnum == ApprovalStatus.PENDING }
                "REJECTED" -> notifications.filter { it.approvalStatusEnum == ApprovalStatus.REJECTED }
                "ORGANIZER" -> notifications.filter { it.requestedRoleEnum == UserRole.ORGANIZER }
                "GUEST" -> notifications.filter { it.requestedRoleEnum == UserRole.GUEST }
                else -> notifications
            }
        }
    }

    val pendingList = remember(scopedNotifications) {
        scopedNotifications.filter { it.approvalStatusEnum == ApprovalStatus.PENDING }
    }
    val declinedList = remember(scopedNotifications) {
        scopedNotifications.filter { it.approvalStatusEnum == ApprovalStatus.REJECTED }
    }
    val approvedList = remember(scopedNotifications) {
        scopedNotifications.filter { it.approvalStatusEnum == ApprovalStatus.APPROVED }
    }
    val reviewedList = remember(scopedNotifications) {
        scopedNotifications.filter { it.approvalStatusEnum != ApprovalStatus.PENDING }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isDean) Icons.Default.AdminPanelSettings else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = TempleGold400
                        )
                        Text(
                            text = if (isDean) "Dean Account Approvals" else "Guest Approval Notifications",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Text(
                        text = if (isDean) {
                            "${notifications.count { it.approvalStatusEnum == ApprovalStatus.PENDING }} pending • ${notifications.count { it.approvalStatusEnum == ApprovalStatus.REJECTED }} declined. Dean can approve, accept declined accounts, edit details, or delete any Guest or Organizer account."
                        } else {
                            "${pendingList.size} pending guest registration(s). Organizer account requests and account overrides are managed by the Conference Dean."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isDean) {
                        val filters = listOf(
                            "ALL" to "All (${notifications.size})",
                            "PENDING" to "Pending (${notifications.count { it.approvalStatusEnum == ApprovalStatus.PENDING }})",
                            "REJECTED" to "Declined (${notifications.count { it.approvalStatusEnum == ApprovalStatus.REJECTED }})",
                            "ORGANIZER" to "Organizer (${notifications.count { it.requestedRoleEnum == UserRole.ORGANIZER }})",
                            "GUEST" to "Guest (${notifications.count { it.requestedRoleEnum == UserRole.GUEST }})"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filters, key = { it.first }) { (key, label) ->
                                FilterChip(
                                    selected = deanFilter == key,
                                    onClick = { deanFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TempleGold400,
                                        selectedLabelColor = NileNavy900
                                    ),
                                    modifier = Modifier.testTag("dean_approval_filter_${key.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (scopedNotifications.isEmpty() || (!isDean && pendingList.isEmpty())) {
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
                            imageVector = Icons.Default.HowToReg,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("All caught up!", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isDean) {
                                "No account registrations match this filter right now."
                            } else {
                                "No pending Guest registrations right now. New guest sign-ups appear here instantly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (pendingList.isNotEmpty()) {
            item {
                Text(
                    text = if (isDean) {
                        "Pending Requests (${pendingList.size})"
                    } else {
                        "Pending Guest Requests (${pendingList.size})"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(pendingList, key = { "pending_${it.id}" }) { notif ->
                ApprovalNotificationCard(
                    notification = notif,
                    canAct = ApprovalStatus.canRoleManageApprovalAccount(reviewerRole, notif.requestedRoleEnum),
                    canEditOrDelete = isDean,
                    onApprove = { onApprove(notif) },
                    onDecline = { onDecline(notif) },
                    onEdit = { editingNotification = notif },
                    onDelete = { deletingNotification = notif }
                )
            }
        }

        if (isDean) {
            if (declinedList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Declined Accounts — Can Accept or Delete (${declinedList.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberWarning
                    )
                }
                items(declinedList, key = { "declined_${it.id}" }) { notif ->
                    ApprovalNotificationCard(
                        notification = notif,
                        canAct = true,
                        canEditOrDelete = true,
                        onApprove = { onApprove(notif) },
                        onDecline = {},
                        onEdit = { editingNotification = notif },
                        onDelete = { deletingNotification = notif }
                    )
                }
            }

            if (approvedList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Approved Accounts (${approvedList.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(approvedList, key = { "approved_${it.id}" }) { notif ->
                    ApprovalNotificationCard(
                        notification = notif,
                        canAct = false,
                        canEditOrDelete = true,
                        onApprove = {},
                        onDecline = {},
                        onEdit = { editingNotification = notif },
                        onDelete = { deletingNotification = notif }
                    )
                }
            }
        } else if (reviewedList.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Reviewed History (${reviewedList.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(reviewedList, key = { "hist_${it.id}" }) { notif ->
                ApprovalNotificationCard(
                    notification = notif,
                    canAct = false,
                    canEditOrDelete = false,
                    onApprove = {},
                    onDecline = {}
                )
            }
        }
    }

    editingNotification?.let { target ->
        EditApprovalAccountDialog(
            notification = target,
            onDismiss = { editingNotification = null },
            onSave = { name, natId, qual, role, status ->
                onEditAccount(target, name, natId, qual, role, status)
                editingNotification = null
            }
        )
    }

    deletingNotification?.let { target ->
        DeleteApprovalAccountDialog(
            notification = target,
            onDismiss = { deletingNotification = null },
            onConfirmDelete = {
                onDeleteAccount(target)
                deletingNotification = null
            }
        )
    }
}

@Composable
fun ApprovalNotificationCard(
    notification: StaffNotification,
    canAct: Boolean,
    canEditOrDelete: Boolean = false,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val isOrganizerReq = notification.requestedRoleEnum == UserRole.ORGANIZER
    val status = notification.approvalStatusEnum
    val (statusBg, statusFg) = when (status) {
        ApprovalStatus.PENDING -> AmberContainer to AmberWarning
        ApprovalStatus.APPROVED -> EmeraldContainer to EmeraldSuccess
        ApprovalStatus.REJECTED -> CrimsonContainer to CrimsonAlert
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                status == ApprovalStatus.REJECTED && canEditOrDelete -> AmberWarning.copy(alpha = 0.7f)
                status == ApprovalStatus.PENDING && isOrganizerReq -> TempleGold500
                else -> MaterialTheme.colorScheme.outline
            }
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
                        color = if (isOrganizerReq) TempleGold100 else NileNavy100
                    ) {
                        Text(
                            text = if (isOrganizerReq) "ORGANIZER" else "GUEST",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOrganizerReq) TempleGold400 else ClinicalTeal600,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ClinicalTeal100
                    ) {
                        Text(
                            text = notification.qualificationEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ClinicalTeal600,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = statusBg) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = notification.applicantName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Badge,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = TempleGold400
                )
                Text(
                    text = "National ID: ${notification.nationalId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TempleGold400,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = notification.applicantEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = QrCodeUtils.formatTimestamp(notification.createdAt?.toDate()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (notification.reviewedBy.isNotBlank() && status != ApprovalStatus.PENDING) {
                Text(
                    text = if (status == ApprovalStatus.REJECTED) {
                        "Declined by ${notification.reviewedBy}"
                    } else {
                        "Reviewed by ${notification.reviewedBy}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status == ApprovalStatus.REJECTED) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canAct && status == ApprovalStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("approve_account_${notification.applicantUid}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = NileNavy900
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOrganizerReq) "Approve Organizer" else "Approve Guest",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("decline_account_${notification.applicantUid}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Decline", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Decline")
                    }
                }
            } else if (canAct && canEditOrDelete && status == ApprovalStatus.REJECTED) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("approve_account_${notification.applicantUid}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = NileNavy900
                    )
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Accept Declined ${if (isOrganizerReq) "Organizer" else "Guest"}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (canEditOrDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("edit_account_${notification.applicantUid}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TempleGold400),
                        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Account")
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("delete_account_${notification.applicantUid}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account")
                    }
                }
            }
        }
    }
}

@Composable
private fun EditApprovalAccountDialog(
    notification: StaffNotification,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        nationalId: String,
        qualification: Qualification,
        accountType: UserRole,
        approvalStatus: ApprovalStatus
    ) -> Unit
) {
    var fullName by remember(notification.id) { mutableStateOf(notification.applicantName) }
    var nationalId by remember(notification.id) { mutableStateOf(notification.nationalId) }
    var qualification by remember(notification.id) { mutableStateOf(notification.qualificationEnum) }
    var accountType by remember(notification.id) {
        mutableStateOf(
            if (notification.requestedRoleEnum == UserRole.ORGANIZER) UserRole.ORGANIZER else UserRole.GUEST
        )
    }
    var approvalStatus by remember(notification.id) { mutableStateOf(notification.approvalStatusEnum) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Approval Account",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = notification.applicantEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = TempleGold400
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorText = null
                    },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_account_name_input")
                )

                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { input ->
                        nationalId = input.filter { it.isDigit() }.take(14)
                        errorText = null
                    },
                    label = { Text("National ID (14 digits)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_account_national_id_input")
                )

                Text("Qualification", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Qualification.entries.forEach { qual ->
                        FilterChip(
                            selected = qualification == qual,
                            onClick = { qualification = qual },
                            label = { Text(qual.label) },
                            modifier = Modifier.testTag("edit_account_qual_${qual.name.lowercase()}")
                        )
                    }
                }

                Text("Account Role", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(UserRole.GUEST, UserRole.ORGANIZER).forEach { role ->
                        FilterChip(
                            selected = accountType == role,
                            onClick = { accountType = role },
                            label = { Text(role.label) },
                            modifier = Modifier.testTag("edit_account_role_${role.name.lowercase()}")
                        )
                    }
                }

                Text("Approval Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ApprovalStatus.entries, key = { it.name }) { status ->
                        FilterChip(
                            selected = approvalStatus == status,
                            onClick = { approvalStatus = status },
                            label = { Text(status.label) },
                            modifier = Modifier.testTag("edit_account_status_${status.name.lowercase()}")
                        )
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanId = nationalId.filter { it.isDigit() }
                    when {
                        cleanName.isEmpty() -> errorText = "Full name is required."
                        !cleanId.matches(Regex("^[0-9]{14}$")) ->
                            errorText = "National ID must be exactly 14 digits."
                        else -> onSave(cleanName, cleanId, qualification, accountType, approvalStatus)
                    }
                },
                modifier = Modifier.testTag("edit_account_save_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DeleteApprovalAccountDialog(
    notification: StaffNotification,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Delete Account?",
                style = MaterialTheme.typography.titleLarge,
                color = CrimsonAlert
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Remove ${notification.applicantName} (${notification.requestedRoleEnum.label}) from the congress database?",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${notification.applicantEmail} • National ID ${notification.nationalId}. This deletes their user profile, login credentials, approval record, and any issued certificate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAlert,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                Text("Delete Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
