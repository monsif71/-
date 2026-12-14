package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String) {
    GUEST("Guest"),
    ORGANIZER("Organizer"),
    DEAN("Dean")
}

enum class Qualification(val label: String) {
    STUDENT("Student"),
    DOCTOR("Doctor");

    companion object {
        fun fromRaw(raw: String): Qualification =
            entries.firstOrNull { it.name == raw } ?: DOCTOR
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Declined");

    companion object {
        fun fromRaw(raw: String): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: APPROVED

        fun canRoleReview(reviewerRole: UserRole, requestedRole: UserRole): Boolean = when (reviewerRole) {
            UserRole.ORGANIZER -> requestedRole == UserRole.GUEST
            UserRole.DEAN -> requestedRole == UserRole.ORGANIZER
            UserRole.GUEST -> false
        }

        fun canRoleManageApprovalAccount(reviewerRole: UserRole, requestedRole: UserRole): Boolean = when (reviewerRole) {
            UserRole.DEAN -> requestedRole == UserRole.ORGANIZER || requestedRole == UserRole.GUEST
            UserRole.ORGANIZER -> requestedRole == UserRole.GUEST
            UserRole.GUEST -> false
        }

        fun canRoleEditOrDeleteAccount(reviewerRole: UserRole): Boolean = reviewerRole == UserRole.DEAN
    }
}

data class PendingRegistration(
    val username: String,
    val password: String,
    val email: String,
    val fullName: String,
    val nationalId: String,
    val qualification: Qualification,
    val accountType: UserRole
)

data class LoginAttempt(
    val identifier: String,
    val password: String
)

sealed interface LoginVerificationState {
    data object Verified : LoginVerificationState
    data object Verifying : LoginVerificationState
    data class NeedsDeanBootstrap(
        val email: String,
        val initialEnteredPassword: String
    ) : LoginVerificationState
    data class Failed(val message: String) : LoginVerificationState
}

enum class SessionType(val label: String) {
    LECTURE("Lecture"),
    WORKSHOP("Hands-on Workshop");

    companion object {
        fun fromRaw(raw: String): SessionType =
            entries.firstOrNull { it.name == raw } ?: LECTURE
    }
}

enum class SessionStatus(val label: String) {
    ON_TIME("On Time"),
    LIVE_NOW("Live Now"),
    DELAYED("Delayed"),
    ROOM_CHANGED("Room Changed"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): SessionStatus =
            entries.firstOrNull { it.name == raw } ?: ON_TIME
    }
}

enum class PartnerTier(val label: String, val sortOrder: Int) {
    DIAMOND("DIAMOND", 0),
    PLATINUM("PLATINUM", 1),
    GOLD("GOLD", 2);

    companion object {
        fun fromRaw(raw: String): PartnerTier =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class AnnouncementCategory(val label: String) {
    SCHEDULE("Schedule Update"),
    HALL_ALERT("Hall Alert"),
    HIGHLIGHT("Congress Highlight"),
    GENERAL("Announcement");

    companion object {
        fun fromRaw(raw: String): AnnouncementCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class CheckInMethod(val label: String) {
    QR_SCAN("QR Scan"),
    MANUAL_ID("Manual Ticket ID"),
    QUICK_LIST("Quick Check-In");

    companion object {
        fun fromRaw(raw: String): CheckInMethod =
            entries.firstOrNull { it.name == raw } ?: QR_SCAN
    }
}

enum class ScanActionMode(val label: String) {
    CHECK_IN("Check-In Scan"),
    CHECK_OUT("Check-Out Scan")
}

@Keep
@IgnoreExtraProperties
data class AttendeeProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val nationalId: String = "",
    val qualification: String = Qualification.DOCTOR.name,
    val requestedAccountType: String = UserRole.GUEST.name,
    val approvalStatus: String = ApprovalStatus.APPROVED.name,
    val reviewedBy: String = "",
    val affiliation: String = "",
    val specialty: String = "",
    val ticketCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val qualificationEnum: Qualification get() = Qualification.fromRaw(qualification)
    val requestedRoleEnum: UserRole
        get() = UserRole.entries.firstOrNull { it.name == requestedAccountType } ?: UserRole.GUEST
    val approvalStatusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class StaffNotification(
    @DocumentId val id: String = "",
    val applicantUid: String = "",
    val applicantName: String = "",
    val applicantEmail: String = "",
    val nationalId: String = "",
    val qualification: String = Qualification.DOCTOR.name,
    val requestedAccountType: String = UserRole.GUEST.name,
    val targetApprover: String = "ORGANIZER",
    val status: String = ApprovalStatus.PENDING.name,
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val qualificationEnum: Qualification get() = Qualification.fromRaw(qualification)
    val requestedRoleEnum: UserRole
        get() = UserRole.entries.firstOrNull { it.name == requestedAccountType } ?: UserRole.GUEST
    val approvalStatusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AgendaBookmark(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConferenceSession(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = SessionType.LECTURE.name,
    val track: String = "",
    val day: String = "Day 1",
    val startTime: String = "",
    val endTime: String = "",
    val hall: String = "",
    val speakerName: String = "",
    val speakerId: String = "",
    val description: String = "",
    val capacity: Long = 100L,
    val checkedInCount: Long = 0L,
    val cmeHours: Double = 1.5,
    val status: String = SessionStatus.ON_TIME.name,
    val statusNote: String = "",
    val featured: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sessionTypeEnum: SessionType get() = SessionType.fromRaw(type)
    val sessionStatusEnum: SessionStatus get() = SessionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Speaker(
    @DocumentId val id: String = "",
    val name: String = "",
    val title: String = "",
    val affiliation: String = "",
    val country: String = "",
    val specialty: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val featured: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Partner(
    @DocumentId val id: String = "",
    val name: String = "",
    val tier: String = PartnerTier.GOLD.name,
    val category: String = "",
    val description: String = "",
    val boothNumber: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tierEnum: PartnerTier get() = PartnerTier.fromRaw(tier)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = AnnouncementCategory.GENERAL.name,
    val hall: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val authorUid: String = "",
    val urgent: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val categoryEnum: AnnouncementCategory get() = AnnouncementCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Organizer(
    @DocumentId val id: String = "",
    val email: String = "",
    val name: String = "",
    val assignedHall: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeanAccess(
    @DocumentId val id: String = "",
    val email: String = "",
    val name: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CheckinRecord(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val sessionTitle: String = "",
    val sessionType: String = "GATE",
    val hall: String = "",
    val attendeeUid: String = "",
    val attendeeName: String = "",
    val attendeeEmail: String = "",
    val ticketCode: String = "",
    val organizerUid: String = "",
    val organizerEmail: String = "",
    val checkInMethod: String = CheckInMethod.QR_SCAN.name,
    @ServerTimestamp val checkedInAt: Timestamp? = null,
    val visitStatus: String = "CHECKED_IN",
    @ServerTimestamp val checkedOutAt: Timestamp? = null,
    val checkedOutByUid: String = "",
    val checkedOutByEmail: String = "",
    val checkOutMethod: String = "",
    val durationMinutes: Long = 0L,
    val durationHours: Double = 0.0
) {
    val methodEnum: CheckInMethod get() = CheckInMethod.fromRaw(checkInMethod)
    val checkOutMethodEnum: CheckInMethod get() = CheckInMethod.fromRaw(checkOutMethod)
    val isCheckedOut: Boolean get() = visitStatus == "CHECKED_OUT"
    val isActiveVisit: Boolean get() = visitStatus != "CHECKED_OUT"
}

@Keep
@IgnoreExtraProperties
data class GuestFrontPageConfig(
    @DocumentId val id: String = "",
    val backgroundImageUrl: String = "",
    val boldHeadline: String = DEFAULT_BOLD_HEADLINE,
    val normalWords: String = DEFAULT_NORMAL_WORDS,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_BOLD_HEADLINE = "International Dental Congress"
        const val DEFAULT_NORMAL_WORDS = "5th IDC Qena University • Official scientific program, clinical workshops & digital CME pass."
    }
}

@Keep
@IgnoreExtraProperties
data class FrontPageSlide(
    @DocumentId val id: String = "",
    val slideImageUrl: String = "",
    val boldHeadline: String = "",
    val normalWords: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class CertificateType {
    PARTICIPATION,
    ORGANIZER,
    SPEAKER;

    companion object {
        fun fromRaw(raw: String?): CertificateType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PARTICIPATION
    }
}

@Keep
@IgnoreExtraProperties
data class CertificateRecord(
    @DocumentId val id: String = "",
    val attendeeUid: String = "",
    val recipientName: String = "",
    val attendeeEmail: String = "",
    val ticketCode: String = "",
    val creditHours: Double = 0.0,
    val certificateType: String = CertificateType.PARTICIPATION.name,
    val certificateCode: String = "",
    val eventTitle: String = "5th IDC Qena University — Hurghada, Egypt",
    val issuedByUid: String = "",
    val issuedByEmail: String = "",
    @ServerTimestamp val issuedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val certificateTypeEnum: CertificateType
        get() = CertificateType.fromRaw(certificateType)
}

@Keep
@IgnoreExtraProperties
data class SpeakerCertificateRecord(
    @DocumentId val id: String = "",
    val speakerId: String = "",
    val speakerName: String = "",
    val speakerTitle: String = "",
    val affiliation: String = "",
    val certificateCode: String = "",
    val eventTitle: String = "5th IDC Qena University — Hurghada, Egypt",
    val issuedByUid: String = "",
    val issuedByEmail: String = "",
    @ServerTimestamp val issuedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CheckInOutcome {
    data class Success(val record: CheckinRecord) : CheckInOutcome
    data class CheckedOut(val record: CheckinRecord) : CheckInOutcome
    data class Duplicate(val existingRecord: CheckinRecord) : CheckInOutcome
    data class NotCheckedIn(val attendeeName: String, val ticketCode: String) : CheckInOutcome
    data class NotFound(val ticketCode: String) : CheckInOutcome
    data class Failure(val message: String) : CheckInOutcome
}
