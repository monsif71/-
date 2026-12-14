package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AgendaBookmark
import com.example.data.model.Announcement
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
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
import com.example.data.model.PartnerTier
import com.example.data.model.PendingRegistration
import com.example.data.model.Qualification
import com.example.data.model.Speaker
import com.example.data.model.SpeakerCertificateRecord
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import com.example.data.remote.ConferenceSeedData
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.CertificateUtils
import com.example.util.PasswordUtils
import com.example.util.QrCodeUtils
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.abs

class ConferenceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val DEAN_EMAIL = "dr.monsif@gmail.com"
        const val DEAN_USERNAME = "dean"
        const val DEAN_BOOTSTRAP_DOC = "dean_bootstrap"
        const val DEANS_COLLECTION = "deans"
        const val GATE_MAIN_ID = "gate_main"
        const val GATE_MAIN_TITLE = "General Conference Gate"
        const val GATE_MAIN_HALL = "Main Entrance"
        const val SETTINGS_COLLECTION = "conferenceSettings"
        const val GUEST_FRONT_PAGE_DOC = "guest_front_page"
        const val SLIDES_COLLECTION = "frontPageSlides"
        const val CERTIFICATES_COLLECTION = "certificates"
        const val SPEAKER_CERTIFICATES_COLLECTION = "speakerCertificates"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun deterministicTicketCode(uid: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        var hash = abs(uid.hashCode())
        val sb = StringBuilder("IDC5-")
        repeat(4) {
            sb.append(alphabet[hash % alphabet.length])
            hash = (hash / alphabet.length) + 17
        }
        return sb.toString()
    }

    private suspend fun isOrganizerDocPresent(email: String?): Boolean {
        val cleanEmail = email?.trim()?.lowercase(Locale.US) ?: ""
        if (cleanEmail.isBlank()) return false
        return try {
            db.collection("organizers").document(cleanEmail).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun isDeanDocPresent(email: String?): Boolean {
        val cleanEmail = email?.trim()?.lowercase(Locale.US) ?: ""
        if (cleanEmail.isBlank()) return false
        if (cleanEmail == DEAN_EMAIL) return true
        return try {
            db.collection(DEANS_COLLECTION).document(cleanEmail).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun submitRegistrationApplication(
        uid: String,
        email: String?,
        registration: PendingRegistration,
        isDean: Boolean,
        isPreAuthorizedOrganizer: Boolean
    ): Result<AttendeeProfile> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }

        val effectivePreAuthOrg = isPreAuthorizedOrganizer || (!isDean && isOrganizerDocPresent(email))

        val cleanUsername = PasswordUtils.normalizeUsername(registration.username)
        val cleanName = registration.fullName.trim().take(80)
        val cleanNationalId = registration.nationalId.trim()
        val typedEmail = registration.email.trim().lowercase(Locale.US)
        val authEmail = email?.trim()?.lowercase(Locale.US).orEmpty()

        require(PasswordUtils.isValidUsername(cleanUsername)) {
            "User name must be 3–30 characters (lowercase letters, numbers, . or _)."
        }
        require(registration.password.length >= 8) {
            "Password must be at least 8 characters."
        }
        if (typedEmail.isNotEmpty() && authEmail.isNotEmpty() && typedEmail != authEmail) {
            throw IllegalArgumentException(
                "Entered email ($typedEmail) does not match selected Google account ($authEmail)."
            )
        }
        require(cleanName.isNotEmpty()) { "Full name is required for your certificate." }
        require(cleanNationalId.matches(Regex("^\\d{14}$"))) { "National ID must be exactly 14 numeric digits." }

        val docRef = db.collection("users").document(uid)
        val existingSnap = docRef.get().await()
        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existing != null) {
                return Result.success(existing)
            }
        }

        val usernameRef = db.collection("usernames").document(cleanUsername)
        val usernameSnap = usernameRef.get().await()
        if (usernameSnap.exists() && usernameSnap.getString("uid") != uid) {
            throw IllegalStateException("User name '@$cleanUsername' is already taken. Please choose another user name.")
        }

        val passwordHash = PasswordUtils.hashPassword(registration.password)
        val safeEmail = (authEmail.ifBlank { typedEmail }.ifBlank { "$uid@guest.idc" }).take(120)
        val ticket = deterministicTicketCode(uid)
        val requestedType = when {
            isDean -> UserRole.DEAN.name
            effectivePreAuthOrg -> UserRole.ORGANIZER.name
            registration.accountType == UserRole.ORGANIZER -> UserRole.ORGANIZER.name
            else -> UserRole.GUEST.name
        }
        val initialApproval = if (isDean || effectivePreAuthOrg) {
            ApprovalStatus.APPROVED.name
        } else {
            ApprovalStatus.PENDING.name
        }

        val userPayload = mapOf(
            "uid" to uid,
            "fullName" to cleanName,
            "email" to safeEmail,
            "username" to cleanUsername,
            "nationalId" to cleanNationalId,
            "qualification" to registration.qualification.name,
            "requestedAccountType" to requestedType,
            "approvalStatus" to initialApproval,
            "affiliation" to "Qena University Dental Congress",
            "specialty" to registration.qualification.label,
            "ticketCode" to ticket,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(docRef, userPayload)
        if (!usernameSnap.exists()) {
            batch.set(
                usernameRef,
                mapOf(
                    "username" to cleanUsername,
                    "uid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            docRef.collection("private").document("credentials"),
            mapOf(
                "uid" to uid,
                "passwordHash" to passwordHash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (initialApproval == ApprovalStatus.PENDING.name) {
            val targetApprover = if (requestedType == UserRole.GUEST.name) "ORGANIZER" else "DEAN"
            val notifPayload = mapOf(
                "applicantUid" to uid,
                "applicantName" to cleanName,
                "applicantEmail" to safeEmail,
                "nationalId" to cleanNationalId,
                "qualification" to registration.qualification.name,
                "requestedAccountType" to requestedType,
                "targetApprover" to targetApprover,
                "status" to ApprovalStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("staffNotifications").document(uid), notifPayload)
        }

        batch.commit().await()
        val created = docRef.get().await()
            .toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AttendeeProfile(
                id = uid,
                uid = uid,
                fullName = cleanName,
                email = safeEmail,
                username = cleanUsername,
                nationalId = cleanNationalId,
                qualification = registration.qualification.name,
                requestedAccountType = requestedType,
                approvalStatus = initialApproval,
                ticketCode = ticket
            )
        Result.success(created)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun verifyLoginCredentials(
        uid: String,
        userEmail: String?,
        attempt: LoginAttempt
    ): Result<LoginVerificationState> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }

        val cleanIdentifier = attempt.identifier.trim()
        require(cleanIdentifier.isNotEmpty()) { "Please enter your user name or email." }
        require(attempt.password.isNotEmpty()) { "Please enter your password." }

        val cleanEmailLower = userEmail?.trim()?.lowercase(Locale.US).orEmpty()
        val normalizedAsUsername = PasswordUtils.normalizeUsername(cleanIdentifier)

        if (!cleanIdentifier.contains("@") && normalizedAsUsername == DEAN_USERNAME) {
            if (cleanEmailLower.isBlank()) {
                throw SecurityException("Google email verification is required for Dean login.")
            }
            val isAuthorizedDeanEmail = isDeanDocPresent(cleanEmailLower)
            val bootstrapExists = db.collection(SETTINGS_COLLECTION)
                .document(DEAN_BOOTSTRAP_DOC)
                .get()
                .await()
                .exists()

            if (!isAuthorizedDeanEmail && bootstrapExists) {
                throw SecurityException(
                    "Google email ($cleanEmailLower) is not authorized for Dean access. Sign in with the claimed Dean email (or $DEAN_EMAIL), or ask the Dean to authorize this email."
                )
            }

            val credSnap = db.collection("users").document(uid)
                .collection("private").document("credentials")
                .get()
                .await()
            val storedHash = credSnap.getString("passwordHash")
            if (credSnap.exists() && !storedHash.isNullOrBlank()) {
                if (!PasswordUtils.verifyPassword(attempt.password, storedHash)) {
                    throw SecurityException("Incorrect password for Dean account.")
                }
                claimDeanAccessWithPassword(
                    uid = uid,
                    email = cleanEmailLower,
                    displayName = auth.currentUser?.displayName,
                    rawPassword = attempt.password
                ).getOrThrow()
                return Result.success(LoginVerificationState.Verified)
            }

            return Result.success(
                LoginVerificationState.NeedsDeanBootstrap(
                    email = cleanEmailLower,
                    initialEnteredPassword = attempt.password
                )
            )
        }

        val userDocRef = db.collection("users").document(uid)
        val userSnap = userDocRef.get().await()
        val profile = userSnap.toObject(
            AttendeeProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )

        if (cleanIdentifier.contains("@")) {
            val cleanEmail = cleanIdentifier.lowercase(Locale.US)
            val accountEmail = (userEmail?.takeIf { it.isNotBlank() } ?: profile?.email.orEmpty())
                .trim()
                .lowercase(Locale.US)
            if (accountEmail.isBlank() || cleanEmail != accountEmail) {
                throw SecurityException("Entered email ($cleanEmail) does not match this signed-in account.")
            }
        } else {
            if (!PasswordUtils.isValidUsername(normalizedAsUsername)) {
                throw IllegalArgumentException("Enter a valid user name or email address.")
            }
            val matchesProfile = profile?.username?.lowercase(Locale.US) == normalizedAsUsername
            val matchesClaim = if (matchesProfile) {
                true
            } else {
                val claimSnap = db.collection("usernames").document(normalizedAsUsername).get().await()
                claimSnap.exists() && claimSnap.getString("uid") == uid
            }
            if (!matchesClaim) {
                throw SecurityException("User name '@$normalizedAsUsername' does not match this account.")
            }
        }

        val credSnap = userDocRef.collection("private").document("credentials").get().await()
        val storedHash = credSnap.getString("passwordHash")
        if (!credSnap.exists() || storedHash.isNullOrBlank()) {
            throw IllegalStateException("No username/password is set for this account yet. Use Sign in with Google instead.")
        }
        if (!PasswordUtils.verifyPassword(attempt.password, storedHash)) {
            throw SecurityException("Incorrect password for this account.")
        }

        Result.success(LoginVerificationState.Verified)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/$uid/private/credentials")
        Result.failure(e)
    }

    suspend fun claimDeanAccessWithPassword(
        uid: String,
        email: String,
        displayName: String?,
        rawPassword: String
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }
        val cleanEmail = email.trim().lowercase(Locale.US)
        require(PasswordUtils.isValidEmail(cleanEmail)) { "A verified Google email is required." }
        require(rawPassword.length >= 8) { "Dean password must be at least 8 characters." }

        val passwordHash = PasswordUtils.hashPassword(rawPassword)
        val safeName = (displayName?.takeIf { it.isNotBlank() }
            ?: cleanEmail.substringBefore("@").ifBlank { "Conference Dean" }).take(80)

        val bootstrapRef = db.collection(SETTINGS_COLLECTION).document(DEAN_BOOTSTRAP_DOC)
        val bootstrapExists = bootstrapRef.get().await().exists()
        val deanRef = db.collection(DEANS_COLLECTION).document(cleanEmail)
        val deanExists = deanRef.get().await().exists()
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val usernameRef = db.collection("usernames").document(DEAN_USERNAME)
        val usernameSnap = usernameRef.get().await()

        val batch = db.batch()
        if (!bootstrapExists) {
            batch.set(
                bootstrapRef,
                mapOf(
                    "claimedByUid" to uid,
                    "claimedByEmail" to cleanEmail,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        if (!deanExists) {
            batch.set(
                deanRef,
                mapOf(
                    "email" to cleanEmail,
                    "name" to safeName,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        if (!userSnap.exists()) {
            batch.set(
                userRef,
                mapOf(
                    "uid" to uid,
                    "fullName" to safeName,
                    "email" to cleanEmail.take(120),
                    "username" to DEAN_USERNAME,
                    "nationalId" to "DEAN-ADMIN",
                    "qualification" to Qualification.DOCTOR.name,
                    "requestedAccountType" to UserRole.DEAN.name,
                    "approvalStatus" to ApprovalStatus.APPROVED.name,
                    "affiliation" to "Qena University Dental Congress",
                    "specialty" to "Conference Dean",
                    "ticketCode" to deterministicTicketCode(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            val updates = mutableMapOf<String, Any>(
                "requestedAccountType" to UserRole.DEAN.name,
                "approvalStatus" to ApprovalStatus.APPROVED.name,
                "nationalId" to "DEAN-ADMIN",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!userSnap.contains("username")) {
                updates["username"] = DEAN_USERNAME
            }
            batch.update(userRef, updates)
        }
        if (!usernameSnap.exists()) {
            batch.set(
                usernameRef,
                mapOf(
                    "username" to DEAN_USERNAME,
                    "uid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            userRef.collection("private").document("credentials"),
            mapOf(
                "uid" to uid,
                "passwordHash" to passwordHash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conferenceSettings/$DEAN_BOOTSTRAP_DOC")
        Result.failure(e)
    }

    suspend fun updateDeanPassword(uid: String, newPassword: String): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }
        require(newPassword.length >= 8) { "New Dean password must be at least 8 characters." }

        val passwordHash = PasswordUtils.hashPassword(newPassword)
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val usernameRef = db.collection("usernames").document(DEAN_USERNAME)
        val usernameSnap = usernameRef.get().await()

        val batch = db.batch()
        batch.set(
            userRef.collection("private").document("credentials"),
            mapOf(
                "uid" to uid,
                "passwordHash" to passwordHash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (!usernameSnap.exists()) {
            batch.set(
                usernameRef,
                mapOf(
                    "username" to DEAN_USERNAME,
                    "uid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        if (userSnap.exists() && !userSnap.contains("username")) {
            batch.update(
                userRef,
                mapOf(
                    "username" to DEAN_USERNAME,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/private/credentials")
        Result.failure(e)
    }

    suspend fun ensureAuthorizedStaffProfileIfMissing(
        uid: String,
        displayName: String?,
        email: String?,
        isDean: Boolean,
        isPreAuthorizedOrganizer: Boolean
    ): Result<AttendeeProfile?> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
            Result.success(
                snap.toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } else {
            val effectiveIsDean = isDean || isDeanDocPresent(email)
            val effectivePreAuthOrg = isPreAuthorizedOrganizer || (!effectiveIsDean && isOrganizerDocPresent(email))
            if (effectiveIsDean || effectivePreAuthOrg) {
            val safeName = (displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "Conference Staff").take(80)
            val safeEmail = (email?.takeIf { it.isNotBlank() } ?: "$uid@idc.qena.edu").take(120)
            val ticket = deterministicTicketCode(uid)
            val payload = mapOf(
                "uid" to uid,
                "fullName" to safeName,
                "email" to safeEmail,
                "nationalId" to if (effectiveIsDean) "DEAN-ADMIN" else "ORG-STAFF",
                "qualification" to Qualification.DOCTOR.name,
                "requestedAccountType" to if (effectiveIsDean) UserRole.DEAN.name else UserRole.ORGANIZER.name,
                "approvalStatus" to ApprovalStatus.APPROVED.name,
                "affiliation" to "Qena University Dental Congress",
                "specialty" to if (effectiveIsDean) "Conference Dean" else "Congress Organizer",
                "ticketCode" to ticket,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(created)
            } else {
                Result.success(null)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun updateMyProfile(
        uid: String,
        fullName: String,
        affiliation: String,
        specialty: String
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val cleanName = fullName.trim().take(80)
        require(cleanName.isNotEmpty()) { "Full name is required." }
        val payload = mapOf(
            "fullName" to cleanName,
            "affiliation" to affiliation.trim().take(100),
            "specialty" to specialty.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    fun observeMyProfile(uid: String): Flow<AttendeeProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMyAgendaIds(uid: String): Flow<Set<String>> = flow {
        if (uid.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$uid/agenda"
        emitAll(
            db.collection("users").document(uid).collection("agenda")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AgendaBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.sessionId.ifBlank { it.id } }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun toggleAgenda(uid: String, sessionId: String, currentlySaved: Boolean): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        require(sessionId.isNotBlank())
        val docRef = db.collection("users").document(uid).collection("agenda").document(sessionId)
        if (currentlySaved) {
            docRef.delete().await()
        } else {
            docRef.set(
                mapOf(
                    "sessionId" to sessionId,
                    "savedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/agenda/$sessionId")
        Result.failure(e)
    }

    fun observeMyCheckins(uid: String): Flow<List<CheckinRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "checkins"
        emitAll(
            db.collection(path)
                .whereEqualTo("attendeeUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CheckinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.checkedInAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSessions(uid: String, isStaff: Boolean): Flow<List<ConferenceSession>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "sessions"
        val query = if (isStaff) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ConferenceSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.day }, { it.startTime }, { it.title }))
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSpeakers(uid: String, isStaff: Boolean): Flow<List<Speaker>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "speakers"
        val query = if (isStaff) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Speaker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Speaker> { it.featured }.thenBy { it.name })
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePartners(uid: String, isStaff: Boolean): Flow<List<Partner>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "partners"
        val query = if (isStaff) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Partner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Partner> { it.tierEnum.sortOrder }.thenBy { it.name })
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAnnouncements(uid: String, isStaff: Boolean): Flow<List<Announcement>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "announcements"
        val query = if (isStaff) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGuestFrontPage(uid: String): Flow<GuestFrontPageConfig?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "$SETTINGS_COLLECTION/$GUEST_FRONT_PAGE_DOC"
        emitAll(
            db.collection(SETTINGS_COLLECTION).document(GUEST_FRONT_PAGE_DOC)
                .snapshots()
                .map { it.toObject(GuestFrontPageConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeFrontPageSlides(uid: String, isDean: Boolean): Flow<List<FrontPageSlide>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = SLIDES_COLLECTION
        val query = if (isDean) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FrontPageSlide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<FrontPageSlide> { it.sortOrder }.thenBy { it.createdAt ?: Timestamp(0, 0) })
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeIsOrganizer(uid: String, email: String?): Flow<Boolean> {
        val cleanEmail = email?.trim()?.lowercase(Locale.US) ?: ""
        if (uid.isBlank() || cleanEmail.isBlank()) return flowOf(false)
        val path = "organizers/$cleanEmail"
        return db.collection("organizers").document(cleanEmail)
            .snapshots()
            .map { it.exists() }
            .catch { error ->
                logStreamErrorIfStillSignedIn(uid, error, OperationType.GET, path)
                emit(false)
            }
    }

    fun observeIsDean(uid: String, email: String?): Flow<Boolean> {
        val cleanEmail = email?.trim()?.lowercase(Locale.US) ?: ""
        if (uid.isBlank() || cleanEmail.isBlank()) return flowOf(false)
        if (cleanEmail == DEAN_EMAIL) return flowOf(true)
        val path = "$DEANS_COLLECTION/$cleanEmail"
        return db.collection(DEANS_COLLECTION).document(cleanEmail)
            .snapshots()
            .map { it.exists() }
            .catch { error ->
                logStreamErrorIfStillSignedIn(uid, error, OperationType.GET, path)
                emit(false)
            }
    }

    fun observeAllCheckinsForStaff(uid: String): Flow<List<CheckinRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "checkins"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CheckinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.checkedInAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllAttendeesForStaff(uid: String): Flow<List<AttendeeProfile>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeOrganizersForDean(uid: String): Flow<List<Organizer>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "organizers"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Organizer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.email }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAuthorizedDeans(uid: String): Flow<List<DeanAccess>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = DEANS_COLLECTION
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DeanAccess::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.email }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStaffNotifications(uid: String, isDean: Boolean): Flow<List<StaffNotification>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "staffNotifications"
        val query = if (isDean) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("targetApprover", "ORGANIZER")
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StaffNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StaffNotification> {
                                when (it.status) {
                                    ApprovalStatus.PENDING.name -> 0
                                    ApprovalStatus.REJECTED.name -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun reviewAccountRequest(
        notification: StaffNotification,
        approve: Boolean
    ): Result<Unit> = try {
        val reviewer = auth.currentUser ?: error("Must be signed in")
        val reviewerEmail = (reviewer.email ?: "staff@idc.qena.edu").trim().lowercase(Locale.US)
        val isDeanCaller = isDeanDocPresent(reviewerEmail)
        val requestedRole = notification.requestedRoleEnum
        if (requestedRole == UserRole.ORGANIZER) {
            if (!isDeanCaller) {
                throw SecurityException("Only the Conference Dean can approve organizer accounts.")
            }
        } else if (requestedRole == UserRole.GUEST) {
            val isOrganizerCaller = isOrganizerDocPresent(reviewerEmail)
            if (!isDeanCaller && !isOrganizerCaller) {
                throw SecurityException("Only Conference Staff can approve guest accounts.")
            }
        } else {
            throw SecurityException("Unsupported account request role.")
        }

        val nextStatus = if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
        val batch = db.batch()
        batch.update(
            db.collection("users").document(notification.applicantUid),
            mapOf(
                "approvalStatus" to nextStatus,
                "reviewedBy" to reviewerEmail.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("staffNotifications").document(notification.id),
            mapOf(
                "status" to nextStatus,
                "reviewedBy" to reviewerEmail.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val cleanEmail = notification.applicantEmail.trim().lowercase(Locale.US)
        if (cleanEmail.isNotBlank()) {
            val orgRef = db.collection("organizers").document(cleanEmail)
            if (approve && notification.requestedAccountType == UserRole.ORGANIZER.name) {
                batch.set(
                    orgRef,
                    mapOf(
                        "email" to cleanEmail,
                        "name" to notification.applicantName.take(80),
                        "assignedHall" to "Main Congress Gate",
                        "addedBy" to reviewer.uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (!approve && notification.requestedAccountType == UserRole.ORGANIZER.name) {
                if (orgRef.get().await().exists()) {
                    batch.delete(orgRef)
                }
            }
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "staffNotifications/${notification.id}")
        Result.failure(e)
    }

    suspend fun editApprovalAccount(
        notification: StaffNotification,
        fullName: String,
        nationalId: String,
        qualification: Qualification,
        accountType: UserRole,
        approvalStatus: ApprovalStatus
    ): Result<Unit> = try {
        val reviewer = auth.currentUser ?: error("Must be signed in")
        val reviewerEmail = (reviewer.email ?: "dean@idc.qena.edu").trim().lowercase(Locale.US)
        if (!isDeanDocPresent(reviewerEmail)) {
            throw SecurityException("Only the Conference Dean can edit approval accounts.")
        }
        require(accountType == UserRole.GUEST || accountType == UserRole.ORGANIZER) {
            "Account type must be Guest or Organizer."
        }
        val cleanName = fullName.trim().take(80)
        require(cleanName.isNotEmpty()) { "Full name is required." }
        val cleanNationalId = nationalId.filter { it.isDigit() }
        require(cleanNationalId.matches(Regex("^[0-9]{14}$"))) {
            "National ID must be exactly 14 digits."
        }
        val targetApprover = if (accountType == UserRole.ORGANIZER) "DEAN" else "ORGANIZER"
        val cleanEmail = notification.applicantEmail.trim().lowercase(Locale.US)

        val batch = db.batch()
        batch.update(
            db.collection("users").document(notification.applicantUid),
            mapOf(
                "fullName" to cleanName,
                "nationalId" to cleanNationalId,
                "qualification" to qualification.name,
                "specialty" to qualification.label,
                "requestedAccountType" to accountType.name,
                "approvalStatus" to approvalStatus.name,
                "reviewedBy" to reviewerEmail.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("staffNotifications").document(notification.id),
            mapOf(
                "applicantName" to cleanName,
                "nationalId" to cleanNationalId,
                "qualification" to qualification.name,
                "requestedAccountType" to accountType.name,
                "targetApprover" to targetApprover,
                "status" to approvalStatus.name,
                "reviewedBy" to reviewerEmail.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (cleanEmail.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
            val orgRef = db.collection("organizers").document(cleanEmail)
            if (accountType == UserRole.ORGANIZER && approvalStatus == ApprovalStatus.APPROVED) {
                batch.set(
                    orgRef,
                    mapOf(
                        "email" to cleanEmail,
                        "name" to cleanName,
                        "assignedHall" to "Main Congress Gate",
                        "addedBy" to reviewer.uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (orgRef.get().await().exists()) {
                batch.delete(orgRef)
            }
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${notification.applicantUid}")
        Result.failure(e)
    }

    suspend fun deleteApprovalAccount(notification: StaffNotification): Result<Unit> = try {
        val reviewer = auth.currentUser ?: error("Must be signed in")
        val reviewerEmail = (reviewer.email ?: "dean@idc.qena.edu").trim().lowercase(Locale.US)
        if (!isDeanDocPresent(reviewerEmail)) {
            throw SecurityException("Only the Conference Dean can delete accounts.")
        }
        val targetUid = notification.applicantUid.ifBlank { notification.id }
        require(targetUid.isNotBlank()) { "Invalid account ID." }
        require(targetUid != reviewer.uid) { "You cannot delete your active Dean account." }

        val userRef = db.collection("users").document(targetUid)
        val userSnap = userRef.get().await()
        val username = userSnap.getString("username")?.trim()?.lowercase(Locale.US).orEmpty()
        val emailLower = (userSnap.getString("email") ?: notification.applicantEmail)
            .trim()
            .lowercase(Locale.US)

        val credRef = userRef.collection("private").document("credentials")
        val notifRef = db.collection("staffNotifications").document(notification.id)
        val certRef = db.collection("certificates").document(targetUid)

        val batch = db.batch()
        if (credRef.get().await().exists()) {
            batch.delete(credRef)
        }
        if (notifRef.get().await().exists()) {
            batch.delete(notifRef)
        }
        if (certRef.get().await().exists()) {
            batch.delete(certRef)
        }
        if (userSnap.exists()) {
            batch.delete(userRef)
        }
        if (username.matches(Regex("^[a-z0-9_.]{3,30}$"))) {
            val unameRef = db.collection("usernames").document(username)
            if (unameRef.get().await().exists()) {
                batch.delete(unameRef)
            }
        }
        if (emailLower.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
            val orgRef = db.collection("organizers").document(emailLower)
            if (orgRef.get().await().exists()) {
                batch.delete(orgRef)
            }
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${notification.applicantUid}")
        Result.failure(e)
    }

    // Organizer & Dean Multi-Visit Check-In & Check-Out with active-visit duplicate lock
    suspend fun checkInByTicketCode(
        rawCode: String,
        targetSession: ConferenceSession?,
        method: CheckInMethod
    ): CheckInOutcome {
        val organizer = auth.currentUser ?: return CheckInOutcome.Failure("Not signed in")
        val ticketCode = QrCodeUtils.extractTicketCode(rawCode)
        if (!ticketCode.matches(Regex("^IDC5-[A-Z0-9]{4,10}$"))) {
            return CheckInOutcome.NotFound(ticketCode)
        }
        return try {
            val userSnap = db.collection("users")
                .whereEqualTo("ticketCode", ticketCode)
                .limit(1)
                .get()
                .await()
            val attendee = userSnap.documents.firstOrNull()
                ?.toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return CheckInOutcome.NotFound(ticketCode)

            performCheckInForAttendee(
                attendee = attendee,
                targetSession = targetSession,
                method = method,
                organizerUid = organizer.uid,
                organizerEmail = organizer.email ?: "staff@idc.qena.edu"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            CheckInOutcome.Failure(e.localizedMessage ?: "Lookup failed")
        }
    }

    suspend fun checkInAttendee(
        attendee: AttendeeProfile,
        targetSession: ConferenceSession?,
        method: CheckInMethod
    ): CheckInOutcome {
        val organizer = auth.currentUser ?: return CheckInOutcome.Failure("Not signed in")
        return performCheckInForAttendee(
            attendee = attendee,
            targetSession = targetSession,
            method = method,
            organizerUid = organizer.uid,
            organizerEmail = organizer.email ?: "staff@idc.qena.edu"
        )
    }

    suspend fun checkOutByTicketCode(
        rawCode: String,
        targetSession: ConferenceSession?,
        method: CheckInMethod
    ): CheckInOutcome {
        val organizer = auth.currentUser ?: return CheckInOutcome.Failure("Not signed in")
        val ticketCode = QrCodeUtils.extractTicketCode(rawCode)
        if (!ticketCode.matches(Regex("^IDC5-[A-Z0-9]{4,10}$"))) {
            return CheckInOutcome.NotFound(ticketCode)
        }
        return try {
            val userSnap = db.collection("users")
                .whereEqualTo("ticketCode", ticketCode)
                .limit(1)
                .get()
                .await()
            val attendee = userSnap.documents.firstOrNull()
                ?.toObject(AttendeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return CheckInOutcome.NotFound(ticketCode)

            performCheckOutForAttendee(
                attendee = attendee,
                targetSession = targetSession,
                method = method,
                organizerUid = organizer.uid,
                organizerEmail = organizer.email ?: "staff@idc.qena.edu"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            CheckInOutcome.Failure(e.localizedMessage ?: "Lookup failed")
        }
    }

    suspend fun checkOutAttendee(
        attendee: AttendeeProfile,
        targetSession: ConferenceSession?,
        method: CheckInMethod
    ): CheckInOutcome {
        val organizer = auth.currentUser ?: return CheckInOutcome.Failure("Not signed in")
        return performCheckOutForAttendee(
            attendee = attendee,
            targetSession = targetSession,
            method = method,
            organizerUid = organizer.uid,
            organizerEmail = organizer.email ?: "staff@idc.qena.edu"
        )
    }

    private suspend fun performCheckInForAttendee(
        attendee: AttendeeProfile,
        targetSession: ConferenceSession?,
        method: CheckInMethod,
        organizerUid: String,
        organizerEmail: String
    ): CheckInOutcome {
        val attendeeUid = attendee.uid.ifBlank { attendee.id }.trim()
        val sessionId = targetSession?.id?.takeIf { it.isNotBlank() } ?: GATE_MAIN_ID
        val sessionTitle = (targetSession?.title ?: GATE_MAIN_TITLE).trim().ifBlank { GATE_MAIN_TITLE }.take(140)
        val sessionType = targetSession?.type ?: "GATE"
        val hall = (targetSession?.hall ?: GATE_MAIN_HALL).trim().ifBlank { GATE_MAIN_HALL }.take(60)
        val safeName = attendee.fullName.trim().ifBlank { "Congress Delegate" }.take(80)
        val safeAttendeeEmail = attendee.email.trim().ifBlank { "$attendeeUid@guest.idc" }.take(120)
        val safeOrgEmail = organizerEmail.trim().ifBlank { "staff@idc.qena.edu" }.take(120)

        return try {
            val existingVisitsSnap = db.collection("checkins")
                .whereEqualTo("attendeeUid", attendeeUid)
                .get()
                .await()
            val activeForTarget = existingVisitsSnap.documents
                .mapNotNull { it.toObject(CheckinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .firstOrNull { it.sessionId == sessionId && it.isActiveVisit }
            if (activeForTarget != null) {
                return CheckInOutcome.Duplicate(activeForTarget)
            }

            val checkinId = "${sessionId}_${attendeeUid}_${System.currentTimeMillis()}"
            val checkinRef = db.collection("checkins").document(checkinId)
            val payload = mapOf(
                "sessionId" to sessionId,
                "sessionTitle" to sessionTitle,
                "sessionType" to sessionType,
                "hall" to hall,
                "attendeeUid" to attendeeUid,
                "attendeeName" to safeName,
                "attendeeEmail" to safeAttendeeEmail,
                "ticketCode" to attendee.ticketCode,
                "organizerUid" to organizerUid,
                "organizerEmail" to safeOrgEmail,
                "checkInMethod" to method.name,
                "checkedInAt" to FieldValue.serverTimestamp(),
                "visitStatus" to "CHECKED_IN",
                "durationMinutes" to 0L,
                "durationHours" to 0.0
            )

            checkinRef.set(payload).await()

            CheckInOutcome.Success(
                CheckinRecord(
                    id = checkinId,
                    sessionId = sessionId,
                    sessionTitle = sessionTitle,
                    sessionType = sessionType,
                    hall = hall,
                    attendeeUid = attendeeUid,
                    attendeeName = safeName,
                    attendeeEmail = safeAttendeeEmail,
                    ticketCode = attendee.ticketCode,
                    organizerUid = organizerUid,
                    organizerEmail = safeOrgEmail,
                    checkInMethod = method.name,
                    checkedInAt = Timestamp.now(),
                    visitStatus = "CHECKED_IN",
                    durationMinutes = 0L,
                    durationHours = 0.0
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "checkins/${sessionId}_$attendeeUid")
            CheckInOutcome.Failure(e.localizedMessage ?: "Check-in failed")
        }
    }

    private suspend fun performCheckOutForAttendee(
        attendee: AttendeeProfile,
        targetSession: ConferenceSession?,
        method: CheckInMethod,
        organizerUid: String,
        organizerEmail: String
    ): CheckInOutcome {
        val attendeeUid = attendee.uid.ifBlank { attendee.id }.trim()
        val safeOrgEmail = organizerEmail.trim().ifBlank { "staff@idc.qena.edu" }.take(120)
        return try {
            val visitsSnap = db.collection("checkins")
                .whereEqualTo("attendeeUid", attendeeUid)
                .get()
                .await()
            val allVisits = visitsSnap.documents.mapNotNull { doc ->
                doc.toObject(CheckinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            val activeVisit = QrCodeUtils.activeVisitForAttendee(
                attendeeUid = attendeeUid,
                records = allVisits,
                preferredSessionId = targetSession?.id
            ) ?: return CheckInOutcome.NotCheckedIn(
                attendeeName = attendee.fullName.ifBlank { "Guest" },
                ticketCode = attendee.ticketCode
            )

            val docRef = db.collection("checkins").document(activeVisit.id)
            val nowMillis = System.currentTimeMillis()
            val (durationMinutes, durationHours) = QrCodeUtils.calculateVisitDuration(
                checkedInAt = activeVisit.checkedInAt?.toDate(),
                checkedOutAtMillis = nowMillis
            )

            docRef.update(
                mapOf(
                    "visitStatus" to "CHECKED_OUT",
                    "checkedOutAt" to FieldValue.serverTimestamp(),
                    "checkedOutByUid" to organizerUid,
                    "checkedOutByEmail" to safeOrgEmail,
                    "checkOutMethod" to method.name,
                    "durationMinutes" to durationMinutes,
                    "durationHours" to durationHours
                )
            ).await()

            CheckInOutcome.CheckedOut(
                activeVisit.copy(
                    visitStatus = "CHECKED_OUT",
                    checkedOutAt = Timestamp.now(),
                    checkedOutByUid = organizerUid,
                    checkedOutByEmail = safeOrgEmail,
                    checkOutMethod = method.name,
                    durationMinutes = durationMinutes,
                    durationHours = durationHours
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "checkins/$attendeeUid")
            CheckInOutcome.Failure(e.localizedMessage ?: "Check-out failed")
        }
    }

    // Announcements / Hall Alerts (Organizers & Dean)
    suspend fun postAnnouncement(
        title: String,
        message: String,
        category: String,
        hall: String,
        urgent: Boolean
    ): Result<Unit> = try {
        val user = auth.currentUser ?: error("Must be signed in")
        val docRef = db.collection("announcements").document()
        val cleanHall = hall.trim().take(60)
        val payload = buildMap<String, Any> {
            put("title", title.trim().take(120))
            put("message", message.trim().take(500))
            put("category", category)
            if (cleanHall.isNotEmpty()) put("hall", cleanHall)
            put("authorName", (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Congress Staff").take(80))
            put("authorEmail", (user.email ?: "staff@idc.qena.edu").take(120))
            put("authorUid", user.uid)
            put("urgent", urgent)
            put("published", true)
            put("createdAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "announcements")
        Result.failure(e)
    }

    // Dean CRUD: Sessions
    suspend fun saveSession(
        session: ConferenceSession,
        notifyAttendees: Boolean
    ): Result<Unit> = try {
        requireUserId()
        val isNew = session.id.isBlank()
        val docRef = if (isNew) db.collection("sessions").document() else db.collection("sessions").document(session.id)
        val baseMap = mutableMapOf<String, Any>(
            "title" to session.title.trim().take(140),
            "type" to session.type,
            "track" to session.track.trim().take(60),
            "day" to session.day,
            "startTime" to session.startTime.trim().take(20),
            "endTime" to session.endTime.trim().take(20),
            "hall" to session.hall.trim().take(60),
            "speakerName" to session.speakerName.trim().take(80),
            "description" to session.description.trim().take(600),
            "capacity" to session.capacity.coerceIn(1L, 2000L),
            "checkedInCount" to session.checkedInCount.coerceIn(0L, 5000L),
            "cmeHours" to session.cmeHours.coerceIn(0.0, 20.0),
            "status" to session.status,
            "featured" to session.featured,
            "published" to session.published,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (session.speakerId.isNotBlank()) baseMap["speakerId"] = session.speakerId.take(128)
        if (session.statusNote.isNotBlank()) baseMap["statusNote"] = session.statusNote.trim().take(200)

        if (isNew) {
            baseMap["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(baseMap).await()
        } else {
            docRef.update(baseMap).await()
        }

        if (notifyAttendees) {
            val actionVerb = if (isNew) "New Session Added" else "Schedule Update"
            postAnnouncement(
                title = "$actionVerb: ${session.title.take(80)}",
                message = "${session.day} • ${session.startTime}–${session.endTime} in ${session.hall} (${session.sessionStatusEnum.label}). ${session.statusNote}".trim(),
                category = "SCHEDULE",
                hall = session.hall,
                urgent = session.status == "DELAYED" || session.status == "ROOM_CHANGED"
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "sessions/${session.id}")
        Result.failure(e)
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> = try {
        requireUserId()
        require(sessionId.isNotBlank())
        db.collection("sessions").document(sessionId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "sessions/$sessionId")
        Result.failure(e)
    }

    // Dean CRUD: Speakers
    suspend fun saveSpeaker(speaker: Speaker): Result<Unit> = try {
        requireUserId()
        val isNew = speaker.id.isBlank()
        val docRef = if (isNew) db.collection("speakers").document() else db.collection("speakers").document(speaker.id)
        val cleanPhoto = speaker.photoUrl.trim().take(150_000)
        val map = mutableMapOf<String, Any>(
            "name" to speaker.name.trim().take(80),
            "title" to speaker.title.trim().ifBlank { "Keynote Speaker" }.take(80),
            "affiliation" to speaker.affiliation.trim().ifBlank { "5th IDC Qena University" }.take(120),
            "country" to speaker.country.trim().ifBlank { "Egypt" }.take(60),
            "specialty" to speaker.specialty.trim().ifBlank { "Dentistry" }.take(80),
            "bio" to speaker.bio.trim().ifBlank { "Distinguished speaker at the 5th IDC Qena University." }.take(600),
            "photoUrl" to cleanPhoto,
            "featured" to speaker.featured,
            "published" to speaker.published,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isNew) {
            map["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(map).await()
        } else {
            docRef.update(map).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "speakers/${speaker.id}")
        Result.failure(e)
    }

    suspend fun deleteSpeaker(speakerId: String): Result<Unit> = try {
        requireUserId()
        require(speakerId.isNotBlank())
        db.collection("speakers").document(speakerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "speakers/$speakerId")
        Result.failure(e)
    }

    // Dean CRUD: Partners
    suspend fun savePartner(partner: Partner): Result<Unit> = try {
        requireUserId()
        val isNew = partner.id.isBlank()
        val docRef = if (isNew) db.collection("partners").document() else db.collection("partners").document(partner.id)
        val map = mutableMapOf<String, Any>(
            "name" to partner.name.trim().take(80),
            "tier" to PartnerTier.fromRaw(partner.tier).name,
            "category" to partner.category.trim().take(60),
            "description" to partner.description.trim().take(300),
            "published" to partner.published,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (partner.boothNumber.isNotBlank()) map["boothNumber"] = partner.boothNumber.trim().take(40)
        if (isNew) {
            map["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(map).await()
        } else {
            docRef.update(map).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "partners/${partner.id}")
        Result.failure(e)
    }

    suspend fun deletePartner(partnerId: String): Result<Unit> = try {
        requireUserId()
        require(partnerId.isNotBlank())
        db.collection("partners").document(partnerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "partners/$partnerId")
        Result.failure(e)
    }

    // Dean CRUD: Authorized Organizers
    suspend fun addOrganizer(email: String, name: String, assignedHall: String): Result<Unit> = try {
        val deanUid = requireUserId()
        val cleanEmail = email.trim().lowercase(Locale.US)
        require(cleanEmail.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
            "Enter a valid Google email address."
        }
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }.take(80)
        val docRef = db.collection("organizers").document(cleanEmail)
        val cleanHall = assignedHall.trim().take(60)
        val payload = buildMap<String, Any> {
            put("email", cleanEmail)
            put("name", cleanName)
            if (cleanHall.isNotEmpty()) put("assignedHall", cleanHall)
            put("addedBy", deanUid)
            put("createdAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "organizers/${email.trim().lowercase()}")
        Result.failure(e)
    }

    suspend fun removeOrganizer(emailId: String): Result<Unit> = try {
        requireUserId()
        require(emailId.isNotBlank())
        db.collection("organizers").document(emailId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "organizers/$emailId")
        Result.failure(e)
    }

    // Dean CRUD: Authorized Dean Google Emails
    suspend fun addAuthorizedDeanEmail(email: String, name: String): Result<Unit> = try {
        val deanUid = requireUserId()
        val cleanEmail = email.trim().lowercase(Locale.US)
        require(PasswordUtils.isValidEmail(cleanEmail)) {
            "Enter a valid Google email address."
        }
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }.take(80)
        db.collection(DEANS_COLLECTION).document(cleanEmail).set(
            mapOf(
                "email" to cleanEmail,
                "name" to cleanName,
                "addedBy" to deanUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "$DEANS_COLLECTION/${email.trim().lowercase()}")
        Result.failure(e)
    }

    suspend fun removeAuthorizedDeanEmail(emailId: String): Result<Unit> = try {
        requireUserId()
        val cleanEmail = emailId.trim().lowercase(Locale.US)
        require(cleanEmail.isNotBlank() && cleanEmail != DEAN_EMAIL) {
            "Primary Dean email cannot be removed."
        }
        db.collection(DEANS_COLLECTION).document(cleanEmail).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$DEANS_COLLECTION/$emailId")
        Result.failure(e)
    }

    // Dean CRUD: Guest Front Page Banner
    suspend fun saveGuestFrontPage(
        backgroundImageUrl: String,
        boldHeadline: String,
        normalWords: String
    ): Result<Unit> = try {
        requireUserId()
        val user = auth.currentUser ?: error("Must be signed in")
        val cleanImage = backgroundImageUrl.trim()
        require(
            cleanImage.isEmpty() ||
                cleanImage.startsWith("https://") ||
                cleanImage.matches(Regex("^data:image/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=]+$"))
        ) {
            "Background image must be a valid https:// URL or uploaded image."
        }
        require(cleanImage.length <= 220_000) {
            "Background image exceeds maximum allowed size."
        }
        val cleanBold = boldHeadline.trim().take(120)
        require(cleanBold.isNotEmpty()) { "Bold Word headline is required." }
        val cleanNormal = normalWords.trim().take(400)

        val payload = mapOf(
            "backgroundImageUrl" to cleanImage,
            "boldHeadline" to cleanBold,
            "normalWords" to cleanNormal,
            "updatedBy" to (user.email ?: DEAN_EMAIL).take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(SETTINGS_COLLECTION).document(GUEST_FRONT_PAGE_DOC).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$SETTINGS_COLLECTION/$GUEST_FRONT_PAGE_DOC")
        Result.failure(e)
    }

    // Dean CRUD: Individual Guest Front Page Slides
    suspend fun saveFrontPageSlide(slide: FrontPageSlide): Result<Unit> = try {
        requireUserId()
        val user = auth.currentUser ?: error("Must be signed in")
        val cleanImage = slide.slideImageUrl.trim()
        require(
            cleanImage.isEmpty() ||
                cleanImage.startsWith("https://") ||
                cleanImage.matches(Regex("^data:image/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=]+$"))
        ) {
            "Slide image must be a valid https:// URL or uploaded image."
        }
        require(cleanImage.length <= 220_000) {
            "Slide image exceeds maximum allowed size."
        }
        val cleanBold = slide.boldHeadline.trim().take(120)
        require(cleanBold.isNotEmpty()) { "Bold Word headline is required." }
        val cleanNormal = slide.normalWords.trim().take(400)

        val isNew = slide.id.isBlank()
        val docRef = if (isNew) {
            db.collection(SLIDES_COLLECTION).document()
        } else {
            db.collection(SLIDES_COLLECTION).document(slide.id)
        }

        val map = mutableMapOf<String, Any>(
            "slideImageUrl" to cleanImage,
            "boldHeadline" to cleanBold,
            "normalWords" to cleanNormal,
            "sortOrder" to slide.sortOrder.coerceIn(0L, 1000L),
            "published" to slide.published,
            "updatedBy" to (user.email ?: DEAN_EMAIL).take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isNew) {
            map["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(map).await()
        } else {
            docRef.update(map).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$SLIDES_COLLECTION/${slide.id}")
        Result.failure(e)
    }

    suspend fun deleteFrontPageSlide(slideId: String): Result<Unit> = try {
        requireUserId()
        require(slideId.isNotBlank())
        db.collection(SLIDES_COLLECTION).document(slideId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$SLIDES_COLLECTION/$slideId")
        Result.failure(e)
    }

    // Seed official 5th IDC Qena program into Firestore (Dean only)
    suspend fun seedInitialConferenceDataIfEmpty(): Result<Boolean> = try {
        val user = auth.currentUser ?: error("Not signed in")
        val existingSessions = db.collection("sessions").limit(1).get().await()
        if (!existingSessions.isEmpty) {
            return Result.success(false)
        }
        val batch = db.batch()
        ConferenceSeedData.buildSessions().forEach { (id, data) ->
            batch.set(db.collection("sessions").document(id), data)
        }
        ConferenceSeedData.buildSpeakers().forEach { (id, data) ->
            batch.set(db.collection("speakers").document(id), data)
        }
        ConferenceSeedData.buildPartners().forEach { (id, data) ->
            batch.set(db.collection("partners").document(id), data)
        }
        ConferenceSeedData.buildAnnouncements(
            deanUid = user.uid,
            deanName = user.displayName ?: "Conference Dean",
            deanEmail = user.email ?: DEAN_EMAIL
        ).forEach { (id, data) ->
            batch.set(db.collection("announcements").document(id), data)
        }
        batch.commit().await()
        Result.success(true)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "seed_conference")
        Result.failure(e)
    }

    // Certificates (Dean issues/updates; Guest reads own certificate in real time)
    fun observeMyCertificate(uid: String): Flow<CertificateRecord?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "$CERTIFICATES_COLLECTION/$uid"
        emitAll(
            db.collection(CERTIFICATES_COLLECTION).document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(CertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeAllCertificatesForDean(uid: String): Flow<List<CertificateRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = CERTIFICATES_COLLECTION
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.issuedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun issueCertificate(
        attendee: AttendeeProfile,
        creditHours: Double
    ): Result<CertificateRecord> = try {
        val deanUid = requireUserId()
        val user = auth.currentUser ?: error("Must be signed in")
        val targetUid = attendee.uid.ifBlank { attendee.id }.trim()
        require(targetUid.isNotBlank()) { "Invalid guest record." }
        val cleanName = attendee.fullName.trim().ifBlank { "Congress Participant" }.take(80)
        val cleanEmail = attendee.email.trim().ifBlank { "$targetUid@guest.idc" }.take(120)
        val cleanTicket = attendee.ticketCode.trim().take(20)
        require(cleanTicket.matches(Regex("^IDC5-[A-Z0-9]{4,10}$"))) {
            "Guest pass code is invalid."
        }
        val isOrganizerRecipient = attendee.requestedRoleEnum == UserRole.ORGANIZER ||
            isOrganizerDocPresent(cleanEmail)
        val resolvedType = if (isOrganizerRecipient) {
            CertificateType.ORGANIZER
        } else {
            CertificateType.PARTICIPATION
        }
        val safeHours = if (isOrganizerRecipient) {
            CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
        } else {
            QrCodeUtils.roundHours(creditHours.coerceIn(0.0, 100.0))
        }
        val certSuffix = cleanTicket.removePrefix("IDC5-").ifBlank { "PASS" }
        val certificateCode = "IDC5-CERT-$certSuffix"
        val eventTitle = "5th IDC Qena University — Hurghada, Egypt"
        val deanEmail = (user.email ?: DEAN_EMAIL).trim().lowercase(Locale.US).take(120)

        val docRef = db.collection(CERTIFICATES_COLLECTION).document(targetUid)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "recipientName" to cleanName,
                    "attendeeEmail" to cleanEmail,
                    "ticketCode" to cleanTicket,
                    "creditHours" to safeHours,
                    "certificateType" to resolvedType.name,
                    "certificateCode" to certificateCode,
                    "eventTitle" to eventTitle,
                    "issuedByUid" to deanUid,
                    "issuedByEmail" to deanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "attendeeUid" to targetUid,
                    "recipientName" to cleanName,
                    "attendeeEmail" to cleanEmail,
                    "ticketCode" to cleanTicket,
                    "creditHours" to safeHours,
                    "certificateType" to resolvedType.name,
                    "certificateCode" to certificateCode,
                    "eventTitle" to eventTitle,
                    "issuedByUid" to deanUid,
                    "issuedByEmail" to deanEmail,
                    "issuedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val saved = docRef.get().await()
            .toObject(CertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: CertificateRecord(
                id = targetUid,
                attendeeUid = targetUid,
                recipientName = cleanName,
                attendeeEmail = cleanEmail,
                ticketCode = cleanTicket,
                creditHours = safeHours,
                certificateType = resolvedType.name,
                certificateCode = certificateCode,
                eventTitle = eventTitle,
                issuedByUid = deanUid,
                issuedByEmail = deanEmail
            )
        Result.success(saved)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$CERTIFICATES_COLLECTION/${attendee.uid}")
        Result.failure(e)
    }

    suspend fun revokeCertificate(attendeeUid: String): Result<Unit> = try {
        requireUserId()
        require(attendeeUid.isNotBlank())
        db.collection(CERTIFICATES_COLLECTION).document(attendeeUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$CERTIFICATES_COLLECTION/$attendeeUid")
        Result.failure(e)
    }

    fun observeSpeakerCertificates(uid: String): Flow<List<SpeakerCertificateRecord>> = flow {
        val path = SPEAKER_CERTIFICATES_COLLECTION
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SpeakerCertificateRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.issuedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun issueSpeakerCertificate(speaker: Speaker): Result<SpeakerCertificateRecord> = try {
        val deanUid = requireUserId()
        val user = auth.currentUser ?: error("Must be signed in")
        val targetSpeakerId = speaker.id.trim()
        require(targetSpeakerId.isNotBlank()) { "Invalid speaker record." }

        val cleanName = speaker.name.trim().let { if (it.length < 2) "Congress Speaker" else it }.take(80)
        val cleanTitle = speaker.title.trim().ifBlank { "Conference Speaker" }.take(80)
        val cleanAffiliation = speaker.affiliation.trim().ifBlank { "5th IDC Qena University" }.take(120)
        val codeSuffix = targetSpeakerId.uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(16)
            .ifBlank { "SPEAKER" }
        val certificateCode = "IDC5-SPK-$codeSuffix".take(40)
        val eventTitle = "5th IDC Qena University — Hurghada, Egypt"
        val deanEmail = (user.email ?: DEAN_EMAIL).trim().lowercase(Locale.US).take(120)

        val docRef = db.collection(SPEAKER_CERTIFICATES_COLLECTION).document(targetSpeakerId)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "speakerName" to cleanName,
                    "speakerTitle" to cleanTitle,
                    "affiliation" to cleanAffiliation,
                    "certificateCode" to certificateCode,
                    "eventTitle" to eventTitle,
                    "issuedByUid" to deanUid,
                    "issuedByEmail" to deanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "speakerId" to targetSpeakerId,
                    "speakerName" to cleanName,
                    "speakerTitle" to cleanTitle,
                    "affiliation" to cleanAffiliation,
                    "certificateCode" to certificateCode,
                    "eventTitle" to eventTitle,
                    "issuedByUid" to deanUid,
                    "issuedByEmail" to deanEmail,
                    "issuedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val saved = docRef.get().await()
            .toObject(SpeakerCertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: SpeakerCertificateRecord(
                id = targetSpeakerId,
                speakerId = targetSpeakerId,
                speakerName = cleanName,
                speakerTitle = cleanTitle,
                affiliation = cleanAffiliation,
                certificateCode = certificateCode,
                eventTitle = eventTitle,
                issuedByUid = deanUid,
                issuedByEmail = deanEmail
            )
        Result.success(saved)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$SPEAKER_CERTIFICATES_COLLECTION/${speaker.id}")
        Result.failure(e)
    }

    private fun logStreamErrorIfStillSignedIn(
        uid: String,
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
