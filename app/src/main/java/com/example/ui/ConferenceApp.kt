package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.model.Announcement
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
import com.example.data.model.CheckInMethod
import com.example.data.model.CheckinRecord
import com.example.data.model.ConferenceSession
import com.example.data.model.DeanAccess
import com.example.data.model.FrontPageSlide
import com.example.data.model.GuestFrontPageConfig
import com.example.data.model.LoginAttempt
import com.example.data.model.LoginVerificationState
import com.example.data.model.Organizer
import com.example.data.model.Partner
import com.example.data.model.PendingRegistration
import com.example.data.model.Speaker
import com.example.data.model.SpeakerCertificateRecord
import com.example.data.model.StaffNotification
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.ConferenceRepository
import com.example.ui.components.IdcTopHeader
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ProfileAndRoleSheet
import com.example.ui.components.idcPatternedBackground
import com.example.ui.screens.AccountApprovalsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeanCertificateScreen
import com.example.ui.screens.DeanManageScreen
import com.example.ui.screens.DeanPdfReportsScreen
import com.example.ui.screens.DeanReportsScreen
import com.example.ui.screens.DeanSettingsSection
import com.example.ui.screens.GuestHomeScreen
import com.example.ui.screens.GuestProgramScreen
import com.example.ui.screens.GuestTicketScreen
import com.example.ui.screens.MyCertificateScreen
import com.example.ui.screens.OrganizerAlertsScreen
import com.example.ui.screens.OrganizerScannerScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.viewmodel.ConferenceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

@Composable
fun ConferenceApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingRegistrationDraft by remember { mutableStateOf<PendingRegistration?>(null) }
    var pendingLoginAttempt by remember { mutableStateOf<LoginAttempt?>(null) }
    var authFlowError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(lifecycleOwner) {
        if (currentUser == null) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (currentUser == null) {
                    withFrameNanos { }
                    delay(450L)
                    if (currentUser == null) {
                        attemptAutoSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            },
                            onUnauthenticated = {},
                            scope = scope
                        )
                    }
                }
                return@repeatOnLifecycle
            }
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            initialErrorMessage = authFlowError,
            onAuthSuccess = { draft, attempt ->
                authFlowError = null
                pendingRegistrationDraft = draft
                pendingLoginAttempt = attempt
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedConferenceShell(
                uid = user.uid,
                email = user.email,
                displayName = user.displayName,
                pendingRegistration = pendingRegistrationDraft,
                pendingLoginAttempt = pendingLoginAttempt,
                onVerificationFailed = { msg ->
                    pendingRegistrationDraft = null
                    pendingLoginAttempt = null
                    authFlowError = msg
                    signOut(credentialManager = credentialManager, scope = scope)
                },
                onSignOut = {
                    pendingRegistrationDraft = null
                    pendingLoginAttempt = null
                    authFlowError = null
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedConferenceShell(
    uid: String,
    email: String?,
    displayName: String?,
    pendingRegistration: PendingRegistration?,
    pendingLoginAttempt: LoginAttempt?,
    onVerificationFailed: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: ConferenceViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ConferenceViewModel(
                    repository = ConferenceRepository(db),
                    currentUserId = uid,
                    userEmail = email,
                    userDisplayName = displayName,
                    initialPendingRegistration = pendingRegistration,
                    initialLoginAttempt = pendingLoginAttempt
                )
            }
        }
    )

    val loginVerificationState by viewModel.loginVerificationState.collectAsStateWithLifecycle()
    val isBootstrappingDean by viewModel.isBootstrappingDean.collectAsStateWithLifecycle()
    val grantedRole by viewModel.grantedRole.collectAsStateWithLifecycle()
    val activeRole by viewModel.activePortalMode.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val isSubmittingRegistration by viewModel.isSubmittingRegistration.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val speakersState by viewModel.speakersState.collectAsStateWithLifecycle()
    val partnersState by viewModel.partnersState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val guestFrontPageState by viewModel.guestFrontPageState.collectAsStateWithLifecycle()
    val frontPageSlidesState by viewModel.frontPageSlidesState.collectAsStateWithLifecycle()
    val agendaIds by viewModel.myAgendaIds.collectAsStateWithLifecycle()
    val myCheckinsState by viewModel.myCheckinsState.collectAsStateWithLifecycle()
    val staffCheckinsState by viewModel.staffCheckinsState.collectAsStateWithLifecycle()
    val staffAttendeesState by viewModel.staffAttendeesState.collectAsStateWithLifecycle()
    val staffNotificationsState by viewModel.staffNotificationsState.collectAsStateWithLifecycle()
    val deanOrganizersState by viewModel.deanOrganizersState.collectAsStateWithLifecycle()
    val authorizedDeansState by viewModel.authorizedDeansState.collectAsStateWithLifecycle()
    val myCertificateState by viewModel.myCertificateState.collectAsStateWithLifecycle()
    val deanCertificatesState by viewModel.deanCertificatesState.collectAsStateWithLifecycle()
    val speakerCertificatesState by viewModel.speakerCertificatesState.collectAsStateWithLifecycle()
    val lastCheckInOutcome by viewModel.lastCheckInOutcome.collectAsStateWithLifecycle()
    val isCheckInBusy by viewModel.isCheckInBusy.collectAsStateWithLifecycle()

    val selectedDay by viewModel.selectedDayFilter.collectAsStateWithLifecycle()
    val selectedTrack by viewModel.selectedTrackFilter.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.programSearchQuery.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profile = (profileState as? UiState.Success<AttendeeProfile?>)?.data
    val sessions = (sessionsState as? UiState.Success<List<ConferenceSession>>)?.data.orEmpty()
    val speakers = (speakersState as? UiState.Success<List<Speaker>>)?.data.orEmpty()
    val partners = (partnersState as? UiState.Success<List<Partner>>)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success<List<Announcement>>)?.data.orEmpty()
    val guestFrontPage = (guestFrontPageState as? UiState.Success<GuestFrontPageConfig?>)?.data
    val frontPageSlides = (frontPageSlidesState as? UiState.Success<List<FrontPageSlide>>)?.data.orEmpty()
    val myCheckins = (myCheckinsState as? UiState.Success<List<CheckinRecord>>)?.data.orEmpty()
    val staffCheckins = (staffCheckinsState as? UiState.Success<List<CheckinRecord>>)?.data.orEmpty()
    val staffAttendees = (staffAttendeesState as? UiState.Success<List<AttendeeProfile>>)?.data.orEmpty()
    val staffNotifications = (staffNotificationsState as? UiState.Success<List<StaffNotification>>)?.data.orEmpty()
    val organizers = (deanOrganizersState as? UiState.Success<List<Organizer>>)?.data.orEmpty()
    val authorizedDeans = (authorizedDeansState as? UiState.Success<List<DeanAccess>>)?.data.orEmpty()
    val myCertificate = (myCertificateState as? UiState.Success<CertificateRecord?>)?.data
    val deanCertificates = (deanCertificatesState as? UiState.Success<List<CertificateRecord>>)?.data.orEmpty()
    val speakerCertificates = (speakerCertificatesState as? UiState.Success<List<SpeakerCertificateRecord>>)?.data.orEmpty()
    val isRegisteredOrganizerAccount = grantedRole == UserRole.ORGANIZER ||
        profile?.requestedRoleEnum == UserRole.ORGANIZER ||
        myCertificate?.certificateTypeEnum == CertificateType.ORGANIZER

    val pendingApprovals = remember(staffNotifications, grantedRole) {
        staffNotifications.filter {
            it.approvalStatusEnum == ApprovalStatus.PENDING &&
                ApprovalStatus.canRoleReview(grantedRole, it.requestedRoleEnum)
        }
    }

    when (val verification = loginVerificationState) {
        LoginVerificationState.Verifying -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .idcPatternedBackground(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = TempleGold400)
                    Text(
                        text = "Verifying user name & password...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            return
        }
        is LoginVerificationState.NeedsDeanBootstrap -> {
            Box(modifier = Modifier.fillMaxSize()) {
                DeanBootstrapClaimScreen(
                    verifiedEmail = verification.email,
                    initialEnteredPassword = verification.initialEnteredPassword,
                    isBusy = isBootstrappingDean,
                    onClaimDeanAccess = viewModel::claimDeanAccessWithPassword,
                    onCancelSignOut = onSignOut
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }
            return
        }
        is LoginVerificationState.Failed -> {
            LaunchedEffect(verification.message) {
                onVerificationFailed(verification.message)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .idcPatternedBackground()
            )
            return
        }
        LoginVerificationState.Verified -> Unit
    }

    val isDeanUser = grantedRole == UserRole.DEAN
    val isAccountApproved =
        isDeanUser ||
            grantedRole == UserRole.ORGANIZER ||
            profile?.approvalStatusEnum == ApprovalStatus.APPROVED

    if (!isAccountApproved) {
        Box(modifier = Modifier.fillMaxSize()) {
            PendingApprovalScreen(
                profile = profile,
                userEmail = email,
                defaultDisplayName = displayName,
                isLoading = profileState is UiState.Loading || isSubmittingRegistration,
                onSubmitRegistration = viewModel::submitPendingRegistration,
                onSignOut = onSignOut
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
        return
    }

    var previousPendingCount by remember { mutableIntStateOf(-1) }
    LaunchedEffect(pendingApprovals.size, grantedRole) {
        if (grantedRole != UserRole.GUEST) {
            if (previousPendingCount in 0 until pendingApprovals.size) {
                val newest = pendingApprovals.firstOrNull()
                if (newest != null) {
                    snackbarHostState.showSnackbar(
                        "New ${newest.requestedRoleEnum.label} approval request: ${newest.applicantName}"
                    )
                }
            }
            previousPendingCount = pendingApprovals.size
        }
    }

    var selectedTab by remember(activeRole) { mutableIntStateOf(0) }
    var deanSettingsSection by remember { mutableStateOf(DeanSettingsSection.ADD_LECTURE) }
    var showNotifications by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val navTabs = remember(activeRole, pendingApprovals.size) {
        when (activeRole) {
            UserRole.GUEST -> listOf(
                NavTab("Home", Icons.Default.Home, "nav_guest_home"),
                NavTab("Program", Icons.Default.CalendarMonth, "nav_guest_program"),
                NavTab("My Ticket", Icons.Default.QrCode2, "nav_guest_ticket"),
                NavTab("My Certificate", Icons.Default.WorkspacePremium, "nav_guest_certificate")
            )
            UserRole.ORGANIZER -> listOf(
                NavTab("Scanner", Icons.Default.QrCodeScanner, "nav_org_scanner"),
                NavTab("Approvals", Icons.Default.HowToReg, "nav_org_approvals", pendingApprovals.size),
                NavTab("Hall Alerts", Icons.Default.Campaign, "nav_org_alerts"),
                NavTab("My Certificate", Icons.Default.WorkspacePremium, "nav_org_certificate")
            )
            UserRole.DEAN -> listOf(
                NavTab("Home", Icons.Default.Home, "nav_dean_home"),
                NavTab("Pending Request", Icons.Default.HowToReg, "nav_dean_pending_requests", pendingApprovals.size),
                NavTab("Settings", Icons.Default.Settings, "nav_dean_settings"),
                NavTab("Certificate", Icons.Default.WorkspacePremium, "nav_dean_certificate"),
                NavTab("Reports", Icons.Default.Assessment, "nav_dean_reports")
            )
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val headerBadgeCount = if (activeRole == UserRole.GUEST) {
        announcements.size
    } else {
        announcements.size + pendingApprovals.size
    }
    val headerUrgentCount = if (activeRole == UserRole.GUEST) {
        announcements.count { it.urgent }
    } else {
        announcements.count { it.urgent } + pendingApprovals.size
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .idcPatternedBackground()
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Box(modifier = Modifier.statusBarsPadding()) {
                    IdcTopHeader(
                        activeRole = activeRole,
                        grantedRole = grantedRole,
                        announcementCount = headerBadgeCount,
                        urgentCount = headerUrgentCount,
                        onOpenNotifications = { showNotifications = true },
                        onOpenProfileRoleSheet = { showProfileSheet = true }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = TempleGold500.copy(alpha = 0.22f), thickness = 0.75.dp)
                        NavigationBar(containerColor = NileNavy900.copy(alpha = 0.96f)) {
                            navTabs.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        if (tab.badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = CrimsonAlert,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(tab.badgeCount.coerceAtMost(99).toString())
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = if (navTabs.size >= 5) 10.sp else 11.5.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TempleGold400,
                                        selectedTextColor = TempleGold400,
                                        indicatorColor = TempleGold500.copy(alpha = 0.18f),
                                        unselectedIconColor = Color(0xFF94A3B8),
                                        unselectedTextColor = Color(0xFF94A3B8)
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = NileNavy900.copy(alpha = 0.96f)
                    ) {
                        navTabs.forEachIndexed { index, tab ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = CrimsonAlert,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(tab.badgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TempleGold400,
                                    selectedTextColor = TempleGold400,
                                    indicatorColor = TempleGold500.copy(alpha = 0.18f),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    val streamError = listOfNotNull(
                        (sessionsState as? UiState.Error)?.message,
                        (profileState as? UiState.Error)?.message
                    ).firstOrNull()
                    if (!streamError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = streamError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    when (activeRole) {
                        UserRole.GUEST -> {
                            when (selectedTab) {
                                0 -> GuestHomeScreen(
                                    profile = profile,
                                    frontPageConfig = guestFrontPage,
                                    frontPageSlides = frontPageSlides,
                                    myCertificate = myCertificate,
                                    sessions = sessions,
                                    speakers = speakers,
                                    partners = partners,
                                    announcements = announcements,
                                    agendaIds = agendaIds,
                                    myCheckins = myCheckins,
                                    onNavigateProgram = { typeFilter ->
                                        viewModel.setProgramTypeFilter(typeFilter)
                                        selectedTab = 1
                                    },
                                    onNavigateTicket = { selectedTab = 2 },
                                    onNavigateCertificate = { selectedTab = 3 },
                                    onToggleAgenda = viewModel::toggleAgenda
                                )
                                1 -> GuestProgramScreen(
                                    sessions = sessions,
                                    agendaIds = agendaIds,
                                    selectedDay = selectedDay,
                                    selectedTrack = selectedTrack,
                                    selectedType = selectedType,
                                    searchQuery = searchQuery,
                                    onSelectDay = viewModel::setProgramDayFilter,
                                    onSelectTrack = viewModel::setProgramTrackFilter,
                                    onSelectType = viewModel::setProgramTypeFilter,
                                    onSearchChange = viewModel::setProgramSearchQuery,
                                    onToggleAgenda = viewModel::toggleAgenda
                                )
                                2 -> GuestTicketScreen(
                                    profile = profile,
                                    myCertificate = myCertificate,
                                    myCheckins = myCheckins,
                                    isOrganizerAccount = isRegisteredOrganizerAccount,
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                                else -> MyCertificateScreen(
                                    profile = profile,
                                    myCertificate = myCertificate,
                                    myCheckins = myCheckins,
                                    isOrganizerAccount = isRegisteredOrganizerAccount,
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }

                        UserRole.ORGANIZER -> {
                            when (selectedTab) {
                                0 -> OrganizerScannerScreen(
                                    sessions = sessions,
                                    attendees = staffAttendees,
                                    recentCheckins = staffCheckins,
                                    lastOutcome = lastCheckInOutcome,
                                    outcomeEvents = viewModel.checkInOutcomeEvents,
                                    isBusy = isCheckInBusy,
                                    onDismissOutcome = viewModel::clearCheckInOutcome,
                                    onCheckInTicketCode = viewModel::checkInByTicketCode,
                                    onCheckOutTicketCode = viewModel::checkOutByTicketCode
                                )
                                1 -> AccountApprovalsScreen(
                                    notifications = staffNotifications,
                                    isDean = false,
                                    onApprove = { viewModel.reviewAccountRequest(it, approve = true) },
                                    onDecline = { viewModel.reviewAccountRequest(it, approve = false) }
                                )
                                2 -> OrganizerAlertsScreen(
                                    announcements = announcements,
                                    defaultCategory = "HALL_ALERT",
                                    headingTitle = "Broadcast Hall Alert",
                                    onSendBroadcast = viewModel::postAnnouncement
                                )
                                else -> MyCertificateScreen(
                                    profile = profile,
                                    myCertificate = myCertificate,
                                    myCheckins = myCheckins,
                                    isOrganizerAccount = isRegisteredOrganizerAccount || activeRole == UserRole.ORGANIZER,
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }

                        UserRole.DEAN -> {
                            when (selectedTab) {
                                0 -> DeanReportsScreen(
                                    sessions = sessions,
                                    attendees = staffAttendees,
                                    allCheckins = staffCheckins,
                                    announcements = announcements,
                                    pendingRequestCount = pendingApprovals.size,
                                    isCheckInBusy = isCheckInBusy,
                                    onQuickActionSettings = { section ->
                                        deanSettingsSection = section
                                        selectedTab = 2
                                    },
                                    onOpenPendingRequests = { selectedTab = 1 },
                                    onSendBroadcast = viewModel::postAnnouncement,
                                    onCheckInAttendee = { attendee ->
                                        viewModel.checkInAttendee(attendee, null, CheckInMethod.QUICK_LIST)
                                    },
                                    onCheckOutAttendee = { attendee ->
                                        viewModel.checkOutAttendee(attendee, null, CheckInMethod.QUICK_LIST)
                                    },
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                                1 -> AccountApprovalsScreen(
                                    notifications = staffNotifications,
                                    isDean = isDeanUser,
                                    onApprove = { viewModel.reviewAccountRequest(it, approve = true) },
                                    onDecline = { viewModel.reviewAccountRequest(it, approve = false) },
                                    onEditAccount = viewModel::editApprovalAccount,
                                    onDeleteAccount = viewModel::deleteApprovalAccount
                                )
                                2 -> DeanManageScreen(
                                    sessions = sessions,
                                    speakers = speakers,
                                    partners = partners,
                                    organizers = organizers,
                                    authorizedDeans = authorizedDeans,
                                    guestFrontPage = guestFrontPage,
                                    frontPageSlides = frontPageSlides,
                                    speakerCertificates = speakerCertificates,
                                    selectedSection = deanSettingsSection,
                                    onSelectSection = { deanSettingsSection = it },
                                    onSaveSession = viewModel::saveSession,
                                    onDeleteSession = viewModel::deleteSession,
                                    onSaveSpeaker = viewModel::saveSpeaker,
                                    onDeleteSpeaker = viewModel::deleteSpeaker,
                                    onIssueSpeakerCertificate = viewModel::issueSpeakerCertificate,
                                    onSavePartner = viewModel::savePartner,
                                    onDeletePartner = viewModel::deletePartner,
                                    onAddOrganizer = viewModel::addOrganizer,
                                    onRemoveOrganizer = viewModel::removeOrganizer,
                                    onUpdateDeanPassword = viewModel::updateDeanPassword,
                                    onAddDeanEmail = viewModel::addAuthorizedDeanEmail,
                                    onRemoveDeanEmail = viewModel::removeAuthorizedDeanEmail,
                                    onSaveGuestFrontPage = viewModel::saveGuestFrontPage,
                                    onSaveFrontPageSlide = viewModel::saveFrontPageSlide,
                                    onDeleteFrontPageSlide = viewModel::deleteFrontPageSlide,
                                    onPopulateSampleProgram = viewModel::populateSampleProgram,
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                                3 -> DeanCertificateScreen(
                                    attendees = staffAttendees,
                                    issuedCertificates = deanCertificates,
                                    allCheckins = staffCheckins,
                                    organizerEmails = organizers.map { it.email.trim().lowercase() }.toSet(),
                                    onIssueCertificate = viewModel::issueCertificate
                                )
                                else -> DeanPdfReportsScreen(
                                    attendees = staffAttendees,
                                    allCheckins = staffCheckins,
                                    staffNotifications = staffNotifications,
                                    organizers = organizers,
                                    authorizedDeans = authorizedDeans,
                                    onShowMessage = { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            announcements = announcements,
            pendingStaffNotifications = if (activeRole != UserRole.GUEST) pendingApprovals else emptyList(),
            isDean = isDeanUser,
            onApproveAccount = { viewModel.reviewAccountRequest(it, approve = true) },
            onDeclineAccount = { viewModel.reviewAccountRequest(it, approve = false) },
            onDismiss = { showNotifications = false }
        )
    }

    if (showProfileSheet) {
        ProfileAndRoleSheet(
            profile = profile,
            grantedRole = grantedRole,
            activeRole = activeRole,
            onSwitchRole = { role ->
                viewModel.switchPortalMode(role)
                selectedTab = 0
                showProfileSheet = false
            },
            onUpdateProfile = viewModel::updateProfile,
            onSignOut = onSignOut,
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun DeanBootstrapClaimScreen(
    verifiedEmail: String,
    initialEnteredPassword: String,
    isBusy: Boolean,
    onClaimDeanAccess: (String) -> Unit,
    onCancelSignOut: () -> Unit
) {
    val needBothFields = initialEnteredPassword.length < 8
    var newPassword by remember { mutableStateOf(if (needBothFields) "" else initialEnteredPassword) }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .idcPatternedBackground()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, TempleGold400.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = TempleGold400,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "First-Run Dean Access Setup",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "User Name: dean",
                                style = MaterialTheme.typography.labelMedium,
                                color = TempleGold400
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = TempleGold500.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TempleGold400.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = TempleGold400,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Verified Email: $verifiedEmail",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = if (needBothFields) {
                            "Set and confirm your Dean password (min 8 characters) to lock Dean access to this verified email."
                        } else {
                            "Confirm your initial Dean password once to lock Dean access to this verified email. You can change it anytime in Dean Settings."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )

                    if (needBothFields) {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                validationError = null
                            },
                            label = { Text("Initial Dean Password *") },
                            placeholder = { Text("Minimum 8 characters") },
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
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dean_bootstrap_password_input")
                        )
                    }

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            validationError = null
                        },
                        label = { Text("Confirm Dean Password *") },
                        placeholder = { Text("Re-enter your Dean password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            if (!needBothFields) {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dean_bootstrap_confirm_input")
                    )

                    if (!validationError.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = validationError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAlert,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            when {
                                newPassword.length < 8 -> {
                                    validationError = "Dean password must be at least 8 characters."
                                }
                                confirmPassword != newPassword -> {
                                    validationError = "Confirmation password does not match."
                                }
                                else -> onClaimDeanAccess(newPassword)
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("claim_dean_access_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TempleGold500,
                            contentColor = NileNavy900
                        )
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = NileNavy900,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying Dean Access...", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Confirm & Open Dean Console", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onCancelSignOut,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("cancel_dean_claim_button"),
                        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Back to Login")
                    }

                    Text(
                        text = "Your Dean password is salted & hashed (PBKDF2) in private storage and never stored in plaintext.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
