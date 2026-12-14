package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CheckInMethod
import com.example.data.model.CheckInOutcome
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
import com.example.data.model.Qualification
import com.example.data.model.Speaker
import com.example.data.model.SpeakerCertificateRecord
import com.example.data.model.StaffNotification
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.ConferenceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class ConferenceViewModel(
    private val repository: ConferenceRepository,
    val currentUserId: String,
    private val userEmail: String?,
    private val userDisplayName: String?,
    private val initialPendingRegistration: PendingRegistration? = null,
    private val initialLoginAttempt: LoginAttempt? = null
) : ViewModel() {

    private companion object {
        const val TAG = "ConferenceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val isPrimaryDeanEmail: Boolean =
        userEmail?.trim()?.lowercase(Locale.US) == ConferenceRepository.DEAN_EMAIL

    private val isDeanFlow: Flow<Boolean> = if (isPrimaryDeanEmail) {
        flowOf(true)
    } else {
        repository.observeIsDean(currentUserId, userEmail)
    }

    private val isPreAuthorizedOrganizerFlow: Flow<Boolean> = if (isPrimaryDeanEmail) {
        flowOf(false)
    } else {
        repository.observeIsOrganizer(currentUserId, userEmail)
    }

    val grantedRole: StateFlow<UserRole> = combine(isDeanFlow, isPreAuthorizedOrganizerFlow) { isDean, isOrg ->
        when {
            isDean -> UserRole.DEAN
            isOrg -> UserRole.ORGANIZER
            else -> UserRole.GUEST
        }
    }
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "grantedRole")
            emit(if (isPrimaryDeanEmail) UserRole.DEAN else UserRole.GUEST)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = if (isPrimaryDeanEmail) UserRole.DEAN else UserRole.GUEST
        )

    private val _activePortalMode = MutableStateFlow(
        if (isPrimaryDeanEmail) UserRole.DEAN else UserRole.GUEST
    )
    val activePortalMode: StateFlow<UserRole> = _activePortalMode.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _isSubmittingRegistration = MutableStateFlow(false)
    val isSubmittingRegistration: StateFlow<Boolean> = _isSubmittingRegistration.asStateFlow()

    private val _loginVerificationState = MutableStateFlow<LoginVerificationState>(
        if (initialLoginAttempt != null) LoginVerificationState.Verifying else LoginVerificationState.Verified
    )
    val loginVerificationState: StateFlow<LoginVerificationState> = _loginVerificationState.asStateFlow()

    private val _isBootstrappingDean = MutableStateFlow(false)
    val isBootstrappingDean: StateFlow<Boolean> = _isBootstrappingDean.asStateFlow()

    private val _lastCheckInOutcome = MutableStateFlow<CheckInOutcome?>(null)
    val lastCheckInOutcome: StateFlow<CheckInOutcome?> = _lastCheckInOutcome.asStateFlow()

    private val _checkInOutcomeEvents = MutableSharedFlow<CheckInOutcome>(extraBufferCapacity = 8)
    val checkInOutcomeEvents: SharedFlow<CheckInOutcome> = _checkInOutcomeEvents.asSharedFlow()

    private val _isCheckInBusy = MutableStateFlow(false)
    val isCheckInBusy: StateFlow<Boolean> = _isCheckInBusy.asStateFlow()

    // Guest UI Filters
    private val _selectedDayFilter = MutableStateFlow("All Days")
    val selectedDayFilter: StateFlow<String> = _selectedDayFilter.asStateFlow()

    private val _selectedTrackFilter = MutableStateFlow("All Tracks")
    val selectedTrackFilter: StateFlow<String> = _selectedTrackFilter.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow("ALL") // ALL, LECTURE, WORKSHOP, AGENDA
    val selectedTypeFilter: StateFlow<String> = _selectedTypeFilter.asStateFlow()

    private val _programSearchQuery = MutableStateFlow("")
    val programSearchQuery: StateFlow<String> = _programSearchQuery.asStateFlow()

    val profileState: StateFlow<UiState<AttendeeProfile?>> =
        repository.observeMyProfile(currentUserId)
            .toUiStateFlow("profile")

    private val isStaffFlow: Flow<Boolean> = grantedRole.map { it != UserRole.GUEST }

    private val isApprovedFlow: Flow<Boolean> = combine(grantedRole, profileState) { role, profState ->
        role == UserRole.DEAN ||
            role == UserRole.ORGANIZER ||
            ((profState as? UiState.Success)?.data?.approvalStatusEnum == ApprovalStatus.APPROVED)
    }

    val sessionsState: StateFlow<UiState<List<ConferenceSession>>> =
        combine(isApprovedFlow, isStaffFlow) { approved, isStaff -> approved to isStaff }
            .flatMapLatest { (approved, isStaff) ->
                if (!approved) flowOf(emptyList())
                else repository.observeSessions(currentUserId, isStaff)
            }.toUiStateFlow("sessions")

    val speakersState: StateFlow<UiState<List<Speaker>>> =
        combine(isApprovedFlow, isStaffFlow) { approved, isStaff -> approved to isStaff }
            .flatMapLatest { (approved, isStaff) ->
                if (!approved) flowOf(emptyList())
                else repository.observeSpeakers(currentUserId, isStaff)
            }.toUiStateFlow("speakers")

    val partnersState: StateFlow<UiState<List<Partner>>> =
        combine(isApprovedFlow, isStaffFlow) { approved, isStaff -> approved to isStaff }
            .flatMapLatest { (approved, isStaff) ->
                if (!approved) flowOf(emptyList())
                else repository.observePartners(currentUserId, isStaff)
            }.toUiStateFlow("partners")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        combine(isApprovedFlow, isStaffFlow) { approved, isStaff -> approved to isStaff }
            .flatMapLatest { (approved, isStaff) ->
                if (!approved) flowOf(emptyList())
                else repository.observeAnnouncements(currentUserId, isStaff)
            }.toUiStateFlow("announcements")

    val guestFrontPageState: StateFlow<UiState<GuestFrontPageConfig?>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) flowOf(null)
            else repository.observeGuestFrontPage(currentUserId)
        }.toUiStateFlow("guestFrontPage")

    val frontPageSlidesState: StateFlow<UiState<List<FrontPageSlide>>> =
        combine(isApprovedFlow, grantedRole) { approved, role -> approved to (role == UserRole.DEAN) }
            .flatMapLatest { (approved, isDean) ->
                if (!approved) flowOf(emptyList())
                else repository.observeFrontPageSlides(currentUserId, isDean)
            }.toUiStateFlow("frontPageSlides")

    val myAgendaIds: StateFlow<Set<String>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) flowOf(emptySet())
            else repository.observeMyAgendaIds(currentUserId)
        }
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "agenda")
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val myCheckinsState: StateFlow<UiState<List<CheckinRecord>>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) flowOf(emptyList())
            else repository.observeMyCheckins(currentUserId)
        }.toUiStateFlow("myCheckins")

    val staffCheckinsState: StateFlow<UiState<List<CheckinRecord>>> =
        grantedRole.flatMapLatest { role ->
            if (role == UserRole.GUEST) flowOf(emptyList())
            else repository.observeAllCheckinsForStaff(currentUserId)
        }.toUiStateFlow("staffCheckins")

    val staffAttendeesState: StateFlow<UiState<List<AttendeeProfile>>> =
        grantedRole.flatMapLatest { role ->
            if (role == UserRole.GUEST) flowOf(emptyList())
            else repository.observeAllAttendeesForStaff(currentUserId)
        }.toUiStateFlow("staffAttendees")

    val staffNotificationsState: StateFlow<UiState<List<StaffNotification>>> =
        grantedRole.flatMapLatest { role ->
            when (role) {
                UserRole.DEAN -> repository.observeStaffNotifications(currentUserId, isDean = true)
                UserRole.ORGANIZER -> repository.observeStaffNotifications(currentUserId, isDean = false)
                UserRole.GUEST -> flowOf(emptyList())
            }
        }.toUiStateFlow("staffNotifications")

    val deanOrganizersState: StateFlow<UiState<List<Organizer>>> =
        grantedRole.flatMapLatest { role ->
            if (role != UserRole.DEAN) flowOf(emptyList())
            else repository.observeOrganizersForDean(currentUserId)
        }.toUiStateFlow("organizers")

    val authorizedDeansState: StateFlow<UiState<List<DeanAccess>>> =
        grantedRole.flatMapLatest { role ->
            if (role != UserRole.DEAN) flowOf(emptyList())
            else repository.observeAuthorizedDeans(currentUserId)
        }.toUiStateFlow("deans")

    val myCertificateState: StateFlow<UiState<CertificateRecord?>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) flowOf(null)
            else repository.observeMyCertificate(currentUserId)
        }.toUiStateFlow("myCertificate")

    val deanCertificatesState: StateFlow<UiState<List<CertificateRecord>>> =
        grantedRole.flatMapLatest { role ->
            if (role != UserRole.DEAN) flowOf(emptyList())
            else repository.observeAllCertificatesForDean(currentUserId)
        }.toUiStateFlow("deanCertificates")

    val speakerCertificatesState: StateFlow<UiState<List<SpeakerCertificateRecord>>> =
        grantedRole.flatMapLatest { role ->
            if (role != UserRole.DEAN) flowOf(emptyList())
            else repository.observeSpeakerCertificates(currentUserId)
        }.toUiStateFlow("speakerCertificates")

    init {
        viewModelScope.launch {
            if (initialLoginAttempt != null) {
                val verificationResult = repository.verifyLoginCredentials(
                    uid = currentUserId,
                    userEmail = userEmail,
                    attempt = initialLoginAttempt
                )
                verificationResult.onSuccess { state ->
                    _loginVerificationState.value = state
                    if (state is LoginVerificationState.NeedsDeanBootstrap) {
                        return@launch
                    }
                }.onFailure { err ->
                    _loginVerificationState.value = LoginVerificationState.Failed(
                        err.localizedMessage ?: "Username or password verification failed."
                    )
                    return@launch
                }
            }

            finishInitialProfileAndSeed()
        }
        viewModelScope.launch {
            var lastPromotedRole: UserRole? = null
            grantedRole.collect { role ->
                if (role == UserRole.DEAN && lastPromotedRole != UserRole.DEAN) {
                    _activePortalMode.value = UserRole.DEAN
                    lastPromotedRole = UserRole.DEAN
                    repository.seedInitialConferenceDataIfEmpty()
                } else if (role == UserRole.ORGANIZER && lastPromotedRole == null) {
                    _activePortalMode.value = UserRole.ORGANIZER
                    lastPromotedRole = UserRole.ORGANIZER
                } else if (role == UserRole.GUEST && _activePortalMode.value != UserRole.GUEST) {
                    _activePortalMode.value = UserRole.GUEST
                    lastPromotedRole = UserRole.GUEST
                }
            }
        }
    }

    private suspend fun finishInitialProfileAndSeed() {
        val isDeanNow = isPrimaryDeanEmail || grantedRole.value == UserRole.DEAN
        val existingOrAuthorized = repository.ensureAuthorizedStaffProfileIfMissing(
            uid = currentUserId,
            displayName = userDisplayName,
            email = userEmail,
            isDean = isDeanNow,
            isPreAuthorizedOrganizer = grantedRole.value == UserRole.ORGANIZER
        )
        val existingProfile = existingOrAuthorized.getOrNull()
        if (existingProfile == null && initialPendingRegistration != null) {
            _isSubmittingRegistration.value = true
            repository.submitRegistrationApplication(
                uid = currentUserId,
                email = userEmail,
                registration = initialPendingRegistration,
                isDean = isDeanNow,
                isPreAuthorizedOrganizer = grantedRole.value == UserRole.ORGANIZER
            ).onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to submit registration")
            }
            _isSubmittingRegistration.value = false
        } else if (existingOrAuthorized.isFailure) {
            _snackbarMessages.tryEmit(existingOrAuthorized.exceptionOrNull()?.localizedMessage ?: "Failed to load profile")
        }

        if (isDeanNow) {
            repository.seedInitialConferenceDataIfEmpty()
        }
    }

    fun claimDeanAccessWithPassword(password: String) {
        if (_isBootstrappingDean.value) return
        val email = userEmail?.trim()?.lowercase(Locale.US).orEmpty()
        viewModelScope.launch {
            _isBootstrappingDean.value = true
            repository.claimDeanAccessWithPassword(
                uid = currentUserId,
                email = email,
                displayName = userDisplayName,
                rawPassword = password
            ).onSuccess {
                _activePortalMode.value = UserRole.DEAN
                _loginVerificationState.value = LoginVerificationState.Verified
                repository.seedInitialConferenceDataIfEmpty()
                _snackbarMessages.tryEmit("Dean access verified and password locked for $email")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to verify Dean access")
            }
            _isBootstrappingDean.value = false
        }
    }

    fun updateDeanPassword(newPassword: String) {
        viewModelScope.launch {
            repository.updateDeanPassword(currentUserId, newPassword)
                .onSuccess { _snackbarMessages.tryEmit("Dean password updated") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to update Dean password") }
        }
    }

    fun addAuthorizedDeanEmail(email: String, name: String) {
        viewModelScope.launch {
            repository.addAuthorizedDeanEmail(email, name)
                .onSuccess { _snackbarMessages.tryEmit("Authorized Dean email: ${email.trim().lowercase()}") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to authorize Dean email") }
        }
    }

    fun removeAuthorizedDeanEmail(emailId: String) {
        viewModelScope.launch {
            repository.removeAuthorizedDeanEmail(emailId)
                .onSuccess { _snackbarMessages.tryEmit("Dean email access revoked") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to remove Dean email") }
        }
    }

    fun submitPendingRegistration(registration: PendingRegistration) {
        if (_isSubmittingRegistration.value) return
        viewModelScope.launch {
            _isSubmittingRegistration.value = true
            val isDeanNow = isPrimaryDeanEmail || grantedRole.value == UserRole.DEAN
            repository.submitRegistrationApplication(
                uid = currentUserId,
                email = userEmail,
                registration = registration,
                isDean = isDeanNow,
                isPreAuthorizedOrganizer = grantedRole.value == UserRole.ORGANIZER
            ).onSuccess { created ->
                if (created.approvalStatusEnum == ApprovalStatus.PENDING) {
                    val target = if (created.requestedRoleEnum == UserRole.GUEST) "organizers" else "the Conference Dean"
                    _snackbarMessages.tryEmit("Registration submitted — notification sent to $target")
                }
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Registration failed")
            }
            _isSubmittingRegistration.value = false
        }
    }

    fun reviewAccountRequest(notification: StaffNotification, approve: Boolean) {
        viewModelScope.launch {
            repository.reviewAccountRequest(notification, approve)
                .onSuccess {
                    val actionWord = if (approve) "approved" else "declined"
                    _snackbarMessages.tryEmit("${notification.applicantName} (${notification.requestedRoleEnum.label}) $actionWord")
                }
                .onFailure { err ->
                    _snackbarMessages.tryEmit(err.localizedMessage ?: "Unable to process approval")
                }
        }
    }

    fun editApprovalAccount(
        notification: StaffNotification,
        fullName: String,
        nationalId: String,
        qualification: Qualification,
        accountType: UserRole,
        approvalStatus: ApprovalStatus
    ) {
        viewModelScope.launch {
            repository.editApprovalAccount(
                notification = notification,
                fullName = fullName,
                nationalId = nationalId,
                qualification = qualification,
                accountType = accountType,
                approvalStatus = approvalStatus
            )
                .onSuccess {
                    _snackbarMessages.tryEmit("Updated ${fullName.trim()} (${accountType.label} • ${approvalStatus.label})")
                }
                .onFailure { err ->
                    _snackbarMessages.tryEmit(err.localizedMessage ?: "Unable to update account")
                }
        }
    }

    fun deleteApprovalAccount(notification: StaffNotification) {
        viewModelScope.launch {
            repository.deleteApprovalAccount(notification)
                .onSuccess {
                    _snackbarMessages.tryEmit("Deleted account for ${notification.applicantName}")
                }
                .onFailure { err ->
                    _snackbarMessages.tryEmit(err.localizedMessage ?: "Unable to delete account")
                }
        }
    }

    fun switchPortalMode(targetRole: UserRole) {
        val allowed = when (grantedRole.value) {
            UserRole.DEAN -> true
            UserRole.ORGANIZER -> targetRole != UserRole.DEAN
            UserRole.GUEST -> targetRole == UserRole.GUEST
        }
        if (allowed) {
            _activePortalMode.value = targetRole
        } else {
            _snackbarMessages.tryEmit("Authorized staff access required.")
        }
    }

    fun setProgramDayFilter(day: String) {
        _selectedDayFilter.value = day
    }

    fun setProgramTrackFilter(track: String) {
        _selectedTrackFilter.value = track
    }

    fun setProgramTypeFilter(type: String) {
        _selectedTypeFilter.value = type
    }

    fun setProgramSearchQuery(query: String) {
        _programSearchQuery.value = query
    }

    fun toggleAgenda(sessionId: String, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleAgenda(currentUserId, sessionId, currentlySaved)
                .onSuccess {
                    _snackbarMessages.tryEmit(if (currentlySaved) "Removed from My Agenda" else "Saved to My Agenda")
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Unable to update agenda")
                }
        }
    }

    fun updateProfile(fullName: String, affiliation: String, specialty: String) {
        viewModelScope.launch {
            repository.updateMyProfile(currentUserId, fullName, affiliation, specialty)
                .onSuccess { _snackbarMessages.tryEmit("Pass profile updated") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun clearCheckInOutcome() {
        _lastCheckInOutcome.value = null
    }

    private fun publishCheckInOutcome(outcome: CheckInOutcome) {
        _lastCheckInOutcome.value = outcome
        _checkInOutcomeEvents.tryEmit(outcome)
    }

    fun checkInByTicketCode(rawCode: String, targetSession: ConferenceSession?, method: CheckInMethod) {
        if (_isCheckInBusy.value) return
        viewModelScope.launch {
            _isCheckInBusy.value = true
            val outcome = repository.checkInByTicketCode(rawCode, targetSession, method)
            publishCheckInOutcome(outcome)
            _isCheckInBusy.value = false
        }
    }

    fun checkInAttendee(attendee: AttendeeProfile, targetSession: ConferenceSession?, method: CheckInMethod) {
        if (_isCheckInBusy.value) return
        viewModelScope.launch {
            _isCheckInBusy.value = true
            val outcome = repository.checkInAttendee(attendee, targetSession, method)
            publishCheckInOutcome(outcome)
            _isCheckInBusy.value = false
        }
    }

    fun checkOutByTicketCode(rawCode: String, targetSession: ConferenceSession?, method: CheckInMethod) {
        if (_isCheckInBusy.value) return
        viewModelScope.launch {
            _isCheckInBusy.value = true
            val outcome = repository.checkOutByTicketCode(rawCode, targetSession, method)
            publishCheckInOutcome(outcome)
            if (outcome is CheckInOutcome.CheckedOut) {
                val hrs = com.example.util.QrCodeUtils.formatHoursNumber(outcome.record.durationHours)
                _snackbarMessages.tryEmit("${outcome.record.attendeeName} checked out (+$hrs hrs)")
            } else if (outcome is CheckInOutcome.NotCheckedIn) {
                _snackbarMessages.tryEmit("${outcome.attendeeName} has no active check-in")
            }
            _isCheckInBusy.value = false
        }
    }

    fun checkOutAttendee(attendee: AttendeeProfile, targetSession: ConferenceSession?, method: CheckInMethod) {
        if (_isCheckInBusy.value) return
        viewModelScope.launch {
            _isCheckInBusy.value = true
            val outcome = repository.checkOutAttendee(attendee, targetSession, method)
            publishCheckInOutcome(outcome)
            if (outcome is CheckInOutcome.CheckedOut) {
                val hrs = com.example.util.QrCodeUtils.formatHoursNumber(outcome.record.durationHours)
                _snackbarMessages.tryEmit("${outcome.record.attendeeName} checked out (+$hrs hrs)")
            } else if (outcome is CheckInOutcome.NotCheckedIn) {
                _snackbarMessages.tryEmit("${outcome.attendeeName} has no active check-in")
            }
            _isCheckInBusy.value = false
        }
    }

    fun postAnnouncement(
        title: String,
        message: String,
        category: String,
        hall: String,
        urgent: Boolean
    ) {
        viewModelScope.launch {
            repository.postAnnouncement(title, message, category, hall, urgent)
                .onSuccess { _snackbarMessages.tryEmit("Broadcast sent to all attendees") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to send broadcast") }
        }
    }

    fun saveSession(session: ConferenceSession, notifyAttendees: Boolean) {
        viewModelScope.launch {
            repository.saveSession(session, notifyAttendees)
                .onSuccess {
                    _snackbarMessages.tryEmit(
                        if (notifyAttendees) "Session saved & attendees notified" else "Session saved"
                    )
                }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save session") }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
                .onSuccess { _snackbarMessages.tryEmit("Session removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun saveSpeaker(speaker: Speaker) {
        viewModelScope.launch {
            repository.saveSpeaker(speaker)
                .onSuccess { _snackbarMessages.tryEmit("Speaker saved") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save speaker") }
        }
    }

    fun deleteSpeaker(speakerId: String) {
        viewModelScope.launch {
            repository.deleteSpeaker(speakerId)
                .onSuccess { _snackbarMessages.tryEmit("Speaker removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun savePartner(partner: Partner) {
        viewModelScope.launch {
            repository.savePartner(partner)
                .onSuccess { _snackbarMessages.tryEmit("Partner saved") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save partner") }
        }
    }

    fun deletePartner(partnerId: String) {
        viewModelScope.launch {
            repository.deletePartner(partnerId)
                .onSuccess { _snackbarMessages.tryEmit("Partner removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun addOrganizer(email: String, name: String, assignedHall: String) {
        viewModelScope.launch {
            repository.addOrganizer(email, name, assignedHall)
                .onSuccess { _snackbarMessages.tryEmit("Organizer authorized: ${email.trim().lowercase()}") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to authorize organizer") }
        }
    }

    fun removeOrganizer(emailId: String) {
        viewModelScope.launch {
            repository.removeOrganizer(emailId)
                .onSuccess { _snackbarMessages.tryEmit("Organizer access revoked") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to remove organizer") }
        }
    }

    fun saveGuestFrontPage(
        backgroundImageUrl: String,
        boldHeadline: String,
        normalWords: String
    ) {
        viewModelScope.launch {
            repository.saveGuestFrontPage(backgroundImageUrl, boldHeadline, normalWords)
                .onSuccess { _snackbarMessages.tryEmit("Guest Front Page published live") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to update Guest Front Page") }
        }
    }

    fun saveFrontPageSlide(slide: FrontPageSlide) {
        viewModelScope.launch {
            repository.saveFrontPageSlide(slide)
                .onSuccess { _snackbarMessages.tryEmit("Slide published to Guest Home") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save slide") }
        }
    }

    fun deleteFrontPageSlide(slideId: String) {
        viewModelScope.launch {
            repository.deleteFrontPageSlide(slideId)
                .onSuccess { _snackbarMessages.tryEmit("Slide removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to delete slide") }
        }
    }

    fun populateSampleProgram() {
        viewModelScope.launch {
            repository.seedInitialConferenceDataIfEmpty()
                .onSuccess { seeded ->
                    _snackbarMessages.tryEmit(
                        if (seeded) "5th IDC Qena program populated" else "Program already populated"
                    )
                }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Seed failed") }
        }
    }

    fun issueCertificate(attendee: AttendeeProfile, creditHours: Double) {
        viewModelScope.launch {
            repository.issueCertificate(attendee, creditHours)
                .onSuccess { cert ->
                    _snackbarMessages.tryEmit(
                        "Certificate sent to ${cert.recipientName}"
                    )
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to issue certificate")
                }
        }
    }

    fun revokeCertificate(attendeeUid: String) {
        viewModelScope.launch {
            repository.revokeCertificate(attendeeUid)
                .onSuccess { _snackbarMessages.tryEmit("Certificate removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to remove certificate") }
        }
    }

    fun issueSpeakerCertificate(speaker: Speaker) {
        viewModelScope.launch {
            repository.issueSpeakerCertificate(speaker)
                .onSuccess { cert ->
                    _snackbarMessages.tryEmit(
                        "Speaker certificate ready for ${cert.speakerName}"
                    )
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to prepare speaker certificate")
                }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapAndRethrowIfPureCancellation(error, label)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun unwrapAndRethrowIfPureCancellation(error: Throwable, label: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return rootError
    }
}
