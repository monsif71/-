package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.PendingRegistration
import com.example.data.model.Qualification
import com.example.data.model.UserRole
import com.example.util.PasswordUtils
import java.util.Locale
import com.example.ui.components.idcPatternedBackground
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ClinicalTeal100
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500

@Composable
fun PendingApprovalScreen(
    profile: AttendeeProfile?,
    userEmail: String?,
    defaultDisplayName: String?,
    isLoading: Boolean,
    onSubmitRegistration: (PendingRegistration) -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .idcPatternedBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(color = TempleGold400)
                Text(
                    text = "Syncing registration status...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_idc_emblem_1797074230962),
                    contentDescription = "5th IDC Circular Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .border(2.dp, TempleGold400, CircleShape)
                )

                if (profile == null) {
                    CompleteRegistrationCard(
                        defaultName = defaultDisplayName ?: "",
                        userEmail = userEmail ?: "",
                        onSubmit = onSubmitRegistration,
                        onSignOut = onSignOut
                    )
                } else {
                    ApprovalStatusCard(
                        profile = profile,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun CompleteRegistrationCard(
    defaultName: String,
    userEmail: String,
    onSubmit: (PendingRegistration) -> Unit,
    onSignOut: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf(defaultName) }
    var nationalId by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf(Qualification.DOCTOR) }
    var accountType by remember { mutableStateOf(UserRole.GUEST) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Text(
        text = "Complete Congress Registration",
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Signed in as $userEmail. Set your User Name, Password, and delegate details below.",
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.78f),
        textAlign = TextAlign.Center
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = { input ->
                    username = input.lowercase(Locale.US)
                        .filter { it.isLetterOrDigit() || it == '.' || it == '_' }
                        .take(30)
                    validationError = null
                },
                label = { Text("User Name *") },
                placeholder = { Text("e.g. dr.ahmed") },
                leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_reg_username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    validationError = null
                },
                label = { Text("Password (min 8 chars) *") },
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
                    .testTag("complete_reg_password_input")
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    validationError = null
                },
                label = { Text("Confirm Password *") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_reg_confirm_password_input")
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    validationError = null
                },
                label = { Text("Full Name (Printed on Certificate)") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_reg_name_input")
            )

            OutlinedTextField(
                value = nationalId,
                onValueChange = { input ->
                    nationalId = input.filter { it.isDigit() }.take(14)
                    validationError = null
                },
                label = { Text("National ID No. (14 digits)") },
                supportingText = {
                    Text(
                        text = "${nationalId.length}/14 digits",
                        color = Color.White.copy(alpha = 0.65f)
                    )
                },
                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_reg_national_id_input")
            )

            Text("Qualification", style = MaterialTheme.typography.labelLarge, color = TempleGold400)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QualificationChoicePill(
                    label = "Student",
                    icon = Icons.Default.School,
                    selected = qualification == Qualification.STUDENT,
                    onClick = { qualification = Qualification.STUDENT },
                    modifier = Modifier.weight(1f)
                )
                QualificationChoicePill(
                    label = "Doctor",
                    icon = Icons.Default.MedicalServices,
                    selected = qualification == Qualification.DOCTOR,
                    onClick = { qualification = Qualification.DOCTOR },
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Account Type", style = MaterialTheme.typography.labelLarge, color = TempleGold400)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QualificationChoicePill(
                    label = "Guest",
                    icon = Icons.Default.Person,
                    selected = accountType == UserRole.GUEST,
                    onClick = { accountType = UserRole.GUEST },
                    modifier = Modifier.weight(1f)
                )
                QualificationChoicePill(
                    label = "Organizer",
                    icon = Icons.Default.AdminPanelSettings,
                    selected = accountType == UserRole.ORGANIZER,
                    onClick = { accountType = UserRole.ORGANIZER },
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = if (accountType == UserRole.GUEST) {
                    "Guest accounts send an instant notification to Conference Organizers for approval."
                } else {
                    "Organizer accounts can only be approved by the Conference Dean."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    val cleanUsername = PasswordUtils.normalizeUsername(username)
                    val cleanName = fullName.trim()
                    val cleanId = nationalId.trim()
                    when {
                        !PasswordUtils.isValidUsername(cleanUsername) -> validationError = "User Name must be 3–30 characters (letters, numbers, . or _)."
                        password.length < 8 -> validationError = "Password must be at least 8 characters."
                        password != confirmPassword -> validationError = "Password and Confirm Password do not match."
                        cleanName.length < 3 -> validationError = "Enter your full name as it should appear on your certificate."
                        !cleanId.matches(Regex("^\\d{14}$")) -> validationError = "National ID must be exactly 14 numeric digits."
                        else -> onSubmit(
                            PendingRegistration(
                                username = cleanUsername,
                                password = password,
                                email = userEmail,
                                fullName = cleanName,
                                nationalId = cleanId,
                                qualification = qualification,
                                accountType = accountType
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_registration_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TempleGold500,
                    contentColor = NileNavy900
                )
            ) {
                Text("Submit Registration", fontWeight = FontWeight.Bold)
            }
        }
    }

    OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("pending_sign_out_button"),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert)
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign Out")
    }
}

@Composable
private fun ApprovalStatusCard(
    profile: AttendeeProfile,
    onSignOut: () -> Unit
) {
    val isRejected = profile.approvalStatusEnum == ApprovalStatus.REJECTED
    val isOrganizerRequest = profile.requestedRoleEnum == UserRole.ORGANIZER

    Surface(
        shape = RoundedCornerShape(50),
        color = if (isRejected) CrimsonContainer else AmberContainer,
        border = BorderStroke(1.dp, if (isRejected) CrimsonAlert else AmberWarning)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isRejected) Icons.Default.Cancel else Icons.Default.HourglassTop,
                contentDescription = null,
                tint = if (isRejected) CrimsonAlert else AmberWarning,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = when {
                    isRejected -> "REGISTRATION DECLINED"
                    isOrganizerRequest -> "AWAITING DEAN APPROVAL"
                    else -> "AWAITING ORGANIZER APPROVAL"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isRejected) CrimsonAlert else AmberWarning,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Text(
        text = when {
            isRejected -> "Account Request Declined"
            isOrganizerRequest -> "Organizer Request Pending Dean Approval"
            else -> "Guest Account Pending Organizer Approval"
        },
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
        textAlign = TextAlign.Center
    )

    Text(
        text = when {
            isRejected -> "Your registration request was declined${if (profile.reviewedBy.isNotBlank()) " by ${profile.reviewedBy}" else ""}. Please contact congress administration."
            isOrganizerRequest -> "Only the Conference Dean account can approve Organizer requests. Your Organizer portal will unlock automatically once approved."
            else -> "A registration notification has been sent to Conference Organizers. Once approved by an Organizer, your Guest Portal, QR pass, and certificate will unlock automatically."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.8f),
        textAlign = TextAlign.Center
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "SUBMITTED REGISTRATION DETAILS",
                style = MaterialTheme.typography.labelSmall,
                color = TempleGold400
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            if (profile.username.isNotBlank()) {
                SummaryDetailRow("User Name", "@${profile.username}")
            }
            SummaryDetailRow("Certificate Name", profile.fullName)
            SummaryDetailRow("National ID No.", profile.nationalId.ifBlank { "—" })
            SummaryDetailRow("Qualification", profile.qualificationEnum.label)
            SummaryDetailRow("Account Type", profile.requestedRoleEnum.label)
            SummaryDetailRow("Email", profile.email)
        }
    }

    OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("pending_sign_out_button"),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert)
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign Out / Switch Account")
    }
}

@Composable
private fun SummaryDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun QualificationChoicePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) TempleGold500 else DarkSurfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) TempleGold400 else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NileNavy900 else ClinicalTeal600,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) NileNavy900 else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
