package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.LoginAttempt
import com.example.data.model.PendingRegistration
import com.example.data.model.Qualification
import com.example.data.model.UserRole
import com.example.ui.components.idcPatternedBackground
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.util.PasswordUtils
import java.util.Locale

@Composable
fun AuthScreen(
    initialErrorMessage: String? = null,
    onAuthSuccess: (PendingRegistration?, LoginAttempt?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showRegistrationScreen by remember { mutableStateOf(false) }

    // Login state (User Name or Email + Password)
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Registration state (User Name, Password, Email, Full Name, National ID, Qualification, Role)
    var regUsername by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var showRegPassword by remember { mutableStateOf(false) }
    var regEmail by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf(Qualification.DOCTOR) }
    var accountType by remember { mutableStateOf(UserRole.GUEST) }

    var isLoading by remember { mutableStateOf(false) }
    var activeSignInMode by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }

    BackHandler(enabled = showRegistrationScreen && !isLoading) {
        showRegistrationScreen = false
        errorMessage = null
    }

    fun launchGoogleSignIn(
        registrationDraft: PendingRegistration?,
        loginAttempt: LoginAttempt?,
        mode: String
    ) {
        errorMessage = null
        isLoading = true
        activeSignInMode = mode
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                activeSignInMode = null
                onAuthSuccess(registrationDraft, loginAttempt)
            },
            onAuthError = { msg ->
                isLoading = false
                activeSignInMode = null
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                activeSignInMode = null
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .idcPatternedBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (showRegistrationScreen) Arrangement.Top else Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showRegistrationScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (!isLoading) {
                                    showRegistrationScreen = false
                                    errorMessage = null
                                }
                            },
                            modifier = Modifier.testTag("back_to_login_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to sign in",
                                tint = TempleGold400
                            )
                        }
                        Text(
                            text = "Back to Sign In",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TempleGold500.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, TempleGold400.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "QENA UNIVERSITY • FACULTY OF DENTISTRY",
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold400,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Box(
                    modifier = Modifier
                        .size(if (showRegistrationScreen) 84.dp else 118.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, TempleGold400, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_idc_emblem_1797074230962),
                        contentDescription = "5th IDC Qena University winged emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (showRegistrationScreen) "Register New Account" else "5th International\nDental Congress",
                    style = if (showRegistrationScreen) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (showRegistrationScreen) {
                        "Choose your User Name & Password along with your Email, certificate name, 14-digit National ID, qualification, and role."
                    } else {
                        "Sign in directly with Google, or use your User Name (including 'dean') or Email & Password."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (!showRegistrationScreen) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.48f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "CONGRESS PORTAL LOGIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleGold400
                            )

                            Button(
                                onClick = {
                                    launchGoogleSignIn(
                                        registrationDraft = null,
                                        loginAttempt = null,
                                        mode = "EXISTING"
                                    )
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TempleGold500,
                                    contentColor = NileNavy900
                                )
                            ) {
                                if (isLoading && activeSignInMode == "EXISTING") {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = NileNavy900,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Connecting Google...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = "Sign in with Google",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sign in with Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = TempleGold500.copy(alpha = 0.22f)
                                )
                                Text(
                                    text = "OR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = TempleGold500.copy(alpha = 0.22f)
                                )
                            }

                            OutlinedTextField(
                                value = loginIdentifier,
                                onValueChange = {
                                    loginIdentifier = it
                                    errorMessage = null
                                },
                                label = { Text("User Name or Email") },
                                placeholder = { Text("e.g. dean, dr.ahmed, or name@gmail.com") },
                                leadingIcon = {
                                    Icon(Icons.Default.AlternateEmail, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_identifier_input")
                            )

                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = {
                                    loginPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Password") },
                                placeholder = { Text("Enter your password") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null)
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showLoginPassword = !showLoginPassword }
                                    ) {
                                        Icon(
                                            imageVector = if (showLoginPassword) {
                                                Icons.Default.VisibilityOff
                                            } else {
                                                Icons.Default.Visibility
                                            },
                                            contentDescription = if (showLoginPassword) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                visualTransformation = if (showLoginPassword) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )

                            if (!errorMessage.isNullOrBlank()) {
                                AuthErrorBanner(errorMessage ?: "")
                            }

                            OutlinedButton(
                                onClick = {
                                    val cleanId = loginIdentifier.trim()
                                    val validIdentifier = if (cleanId.contains("@")) {
                                        PasswordUtils.isValidEmail(cleanId)
                                    } else {
                                        PasswordUtils.isValidUsername(PasswordUtils.normalizeUsername(cleanId))
                                    }
                                    when {
                                        cleanId.isEmpty() -> {
                                            errorMessage = "Please enter your User Name or Email."
                                        }
                                        !validIdentifier -> {
                                            errorMessage = "Enter a valid User Name (3–30 chars) or Email address."
                                        }
                                        loginPassword.isEmpty() -> {
                                            errorMessage = "Please enter your password."
                                        }
                                        else -> {
                                            launchGoogleSignIn(
                                                registrationDraft = null,
                                                loginAttempt = LoginAttempt(
                                                    identifier = cleanId,
                                                    password = loginPassword
                                                ),
                                                mode = "CREDENTIALS"
                                            )
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("credential_login_button"),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                if (isLoading && activeSignInMode == "CREDENTIALS") {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = TempleGold400,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Signing in...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = "Log in",
                                        tint = TempleGold400,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Log In (User Name / Email)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = "Dean login: enter User Name 'dean', your password, and verify with any Google email.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.68f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(color = TempleGold500.copy(alpha = 0.16f))

                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    showRegistrationScreen = true
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("open_register_button"),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.2.dp, TempleGold400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TempleGold400)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Register New Account",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.48f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ACCOUNT CREDENTIALS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleGold400
                            )

                            OutlinedTextField(
                                value = regUsername,
                                onValueChange = { input ->
                                    regUsername = input.lowercase(Locale.US)
                                        .filter { it.isLetterOrDigit() || it == '.' || it == '_' }
                                        .take(30)
                                    errorMessage = null
                                },
                                label = { Text("User Name *") },
                                placeholder = { Text("e.g. dr.ahmed") },
                                supportingText = {
                                    Text(
                                        text = "3–30 characters: letters, numbers, . or _ (used for User Name login)",
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_username_input")
                            )

                            OutlinedTextField(
                                value = regPassword,
                                onValueChange = {
                                    regPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Password *") },
                                placeholder = { Text("Minimum 8 characters") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showRegPassword = !showRegPassword }) {
                                        Icon(
                                            imageVector = if (showRegPassword) {
                                                Icons.Default.VisibilityOff
                                            } else {
                                                Icons.Default.Visibility
                                            },
                                            contentDescription = if (showRegPassword) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                visualTransformation = if (showRegPassword) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_password_input")
                            )

                            OutlinedTextField(
                                value = regConfirmPassword,
                                onValueChange = {
                                    regConfirmPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Confirm Password *") },
                                placeholder = { Text("Re-enter password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                visualTransformation = if (showRegPassword) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_confirm_password_input")
                            )

                            OutlinedTextField(
                                value = regEmail,
                                onValueChange = {
                                    regEmail = it.trim()
                                    errorMessage = null
                                },
                                label = { Text("Email Address *") },
                                placeholder = { Text("your.email@gmail.com") },
                                supportingText = {
                                    Text(
                                        text = "Used for Email login and Google verification",
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_email_input")
                            )

                            HorizontalDivider(color = TempleGold500.copy(alpha = 0.22f))

                            Text(
                                text = "DELEGATE PROFILE & CERTIFICATE DETAILS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleGold400
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    errorMessage = null
                                },
                                label = { Text("Full Name (as printed on certificate) *") },
                                placeholder = { Text("e.g. Dr. Ahmed Mahmoud") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_full_name_input")
                            )

                            OutlinedTextField(
                                value = nationalId,
                                onValueChange = { input ->
                                    nationalId = input.filter { it.isDigit() }.take(14)
                                    errorMessage = null
                                },
                                label = { Text("National ID No. (14 digits) *") },
                                placeholder = { Text("14-digit National ID") },
                                supportingText = {
                                    Text(
                                        text = "${nationalId.length}/14 numeric digits",
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_national_id_input")
                            )

                            Text(
                                text = "Qualification",
                                style = MaterialTheme.typography.labelLarge,
                                color = TempleGold400
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QualificationChoicePill(
                                    label = "Student",
                                    icon = Icons.Default.School,
                                    selected = qualification == Qualification.STUDENT,
                                    onClick = { if (!isLoading) qualification = Qualification.STUDENT },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reg_qual_student")
                                )
                                QualificationChoicePill(
                                    label = "Doctor",
                                    icon = Icons.Default.MedicalServices,
                                    selected = qualification == Qualification.DOCTOR,
                                    onClick = { if (!isLoading) qualification = Qualification.DOCTOR },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reg_qual_doctor")
                                )
                            }

                            Text(
                                text = "Account Type",
                                style = MaterialTheme.typography.labelLarge,
                                color = TempleGold400
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QualificationChoicePill(
                                    label = "Guest",
                                    icon = Icons.Default.Person,
                                    selected = accountType == UserRole.GUEST,
                                    onClick = { if (!isLoading) accountType = UserRole.GUEST },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reg_type_guest")
                                )
                                QualificationChoicePill(
                                    label = "Organizer",
                                    icon = Icons.Default.AdminPanelSettings,
                                    selected = accountType == UserRole.ORGANIZER,
                                    onClick = { if (!isLoading) accountType = UserRole.ORGANIZER },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reg_type_organizer")
                                )
                            }

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = TempleGold500.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (accountType == UserRole.GUEST) {
                                        "Guest requests send a live notification to Conference Organizers for approval."
                                    } else {
                                        "Organizer requests are sent exclusively to the Conference Dean for approval."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TempleGold400,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                AuthErrorBanner(errorMessage ?: "")
                            }

                            Button(
                                onClick = {
                                    val cleanUsername = PasswordUtils.normalizeUsername(regUsername)
                                    val cleanEmail = regEmail.trim()
                                    val cleanName = fullName.trim()
                                    val cleanId = nationalId.trim()
                                    when {
                                        !PasswordUtils.isValidUsername(cleanUsername) -> {
                                            errorMessage = "User Name must be 3–30 characters (letters, numbers, . or _)."
                                        }
                                        regPassword.length < 8 -> {
                                            errorMessage = "Password must be at least 8 characters."
                                        }
                                        regPassword != regConfirmPassword -> {
                                            errorMessage = "Password and Confirm Password do not match."
                                        }
                                        !PasswordUtils.isValidEmail(cleanEmail) -> {
                                            errorMessage = "Please enter a valid Email Address."
                                        }
                                        cleanName.length < 3 -> {
                                            errorMessage = "Please enter your full name (as printed on your certificate)."
                                        }
                                        !cleanId.matches(Regex("^\\d{14}$")) -> {
                                            errorMessage = "National ID must be exactly 14 numeric digits."
                                        }
                                        else -> {
                                            launchGoogleSignIn(
                                                registrationDraft = PendingRegistration(
                                                    username = cleanUsername,
                                                    password = regPassword,
                                                    email = cleanEmail,
                                                    fullName = cleanName,
                                                    nationalId = cleanId,
                                                    qualification = qualification,
                                                    accountType = accountType
                                                ),
                                                loginAttempt = null,
                                                mode = "REGISTER"
                                            )
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("send_registration_request_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TempleGold500,
                                    contentColor = NileNavy900
                                )
                            ) {
                                if (isLoading && activeSignInMode == "REGISTER") {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = NileNavy900,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Submitting Request...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Send Request",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!showRegistrationScreen) {
                Text(
                    text = "Protected by Google Sign-In, PBKDF2 Credential Verification & Role-Verified Congress Access",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = CrimsonAlert,
            modifier = Modifier.padding(12.dp)
        )
    }
}
