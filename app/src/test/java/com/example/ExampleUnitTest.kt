package com.example

import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
import com.example.data.model.CheckInOutcome
import com.example.data.model.CheckinRecord
import com.example.data.model.Organizer
import com.example.data.model.SpeakerCertificateRecord
import com.example.data.model.StaffNotification
import com.example.data.model.UserRole
import com.example.util.CertificateUtils
import com.example.util.QrCodeUtils
import com.example.util.ReportPdfUtils
import com.example.util.ScanSoundPlayer
import com.example.util.ScanSoundType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Unit tests for credit hours calculation, certificate formatting, and scan sound mapping.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun calculateCreditHours_roundsUpToNextWholeAndMultipliesByTwo() {
    assertEquals(0.0, QrCodeUtils.calculateCreditHours(0.0), 0.001)
    assertEquals(2.0, QrCodeUtils.calculateCreditHours(0.25), 0.001)
    assertEquals(2.0, QrCodeUtils.calculateCreditHours(1.0), 0.001)
    assertEquals(4.0, QrCodeUtils.calculateCreditHours(1.05), 0.001)
    assertEquals(4.0, QrCodeUtils.calculateCreditHours(2.0), 0.001)
    assertEquals(6.0, QrCodeUtils.calculateCreditHours(2.5), 0.001)
    assertEquals(6.0, QrCodeUtils.calculateCreditHours(3.0), 0.001)
    assertEquals(8.0, QrCodeUtils.calculateCreditHours(3.01), 0.001)
  }

  @Test
  fun sumVisitsAndCalculateCreditHours_worksAcrossMultipleVisits() {
    val visits = listOf(
      CheckinRecord(
        id = "v1",
        attendeeUid = "guest_1",
        visitStatus = "CHECKED_OUT",
        durationHours = 1.25
      ),
      CheckinRecord(
        id = "v2",
        attendeeUid = "guest_1",
        visitStatus = "CHECKED_OUT",
        durationHours = 1.25
      ),
      CheckinRecord(
        id = "v3",
        attendeeUid = "guest_1",
        visitStatus = "CHECKED_IN",
        durationHours = 0.0
      )
    )
    val totalAttended = QrCodeUtils.sumCompletedAttendanceHours("guest_1", visits)
    assertEquals(2.5, totalAttended, 0.001)
    val creditHours = QrCodeUtils.calculateCreditHours(totalAttended)
    assertEquals(6.0, creditHours, 0.001)
    assertEquals("6 Hrs", CertificateUtils.formatCreditHoursLabel(creditHours))
    assertEquals("", CertificateUtils.formatCreditHoursLabel(0.0))
  }

  @Test
  fun scanSoundTypeMapping_matchesExpectedOutcomes() {
    val sampleRecord = CheckinRecord(id = "r1", attendeeUid = "u1", attendeeName = "Dr. Sara")
    assertEquals(ScanSoundType.CHECK_IN_BEEP, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.Success(sampleRecord)))
    assertEquals(ScanSoundType.CHECK_OUT_BEEP, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.CheckedOut(sampleRecord)))
    assertEquals(ScanSoundType.ALERT_TONE, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.Duplicate(sampleRecord)))
    assertEquals(ScanSoundType.ALERT_TONE, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.NotCheckedIn("Dr. Sara", "IDC5-1234")))
    assertEquals(ScanSoundType.ALERT_TONE, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.NotFound("IDC5-9999")))
    assertEquals(ScanSoundType.ALERT_TONE, ScanSoundPlayer.soundTypeForOutcome(CheckInOutcome.Failure("Network error")))
    assertEquals(R.raw.scan_check_in, ScanSoundPlayer.rawResForSoundType(ScanSoundType.CHECK_IN_BEEP))
    assertEquals(R.raw.scan_check_out, ScanSoundPlayer.rawResForSoundType(ScanSoundType.CHECK_OUT_BEEP))
    assertEquals(null, ScanSoundPlayer.rawResForSoundType(ScanSoundType.ALERT_TONE))
  }

  @Test
  fun scanSoundWaveforms_haveExpectedShapeAndLevels() {
    val checkIn = ScanSoundPlayer.buildCheckInBeepSamples()
    val checkOut = ScanSoundPlayer.buildCheckOutBeepSamples()
    val alert = ScanSoundPlayer.buildAlertToneSamples()

    assertTrue(checkIn.isNotEmpty())
    assertTrue(checkOut.size > checkIn.size)
    assertTrue(alert.isNotEmpty())

    val checkInPeak = checkIn.maxOf { abs(it.toInt()) }
    val alertPeak = alert.maxOf { abs(it.toInt()) }
    assertTrue("Check-in beep should be audible", checkInPeak > 10_000)
    assertTrue("Alert tone should be softer than crisp check-in beep", alertPeak in 5_000 until checkInPeak)

    // Verify silence gap inside two-tone check-out beep (around 85ms..100ms)
    val gapStart = (ScanSoundPlayer.SAMPLE_RATE_HZ * 82) / 1000
    val gapEnd = (ScanSoundPlayer.SAMPLE_RATE_HZ * 102) / 1000
    val gapMax = (gapStart until gapEnd).maxOf { abs(checkOut[it].toInt()) }
    assertEquals(0, gapMax)
  }

  @Test
  fun speakerCertificate_modelDefaultsAndTypeVerification() {
    val record = SpeakerCertificateRecord(
      id = "spk_1",
      speakerId = "spk_1",
      speakerName = "Prof. Tarek Abdelrahman",
      speakerTitle = "Professor of Prosthodontics",
      affiliation = "Qena University",
      certificateCode = "IDC5-SPK-SPK1",
      eventTitle = "5th IDC Qena University — Hurghada, Egypt"
    )
    assertEquals(3, CertificateType.entries.size)
    assertTrue(CertificateType.SPEAKER != CertificateType.PARTICIPATION)
    assertTrue(CertificateType.ORGANIZER != CertificateType.PARTICIPATION)
    assertTrue(record.certificateCode.matches(Regex("^IDC5-SPK-[A-Z0-9]+$")))
  }

  @Test
  fun organizerCertificate_usesFixedTwentyFourHoursAndTypeParsing() {
    assertEquals("24 Hours", CertificateUtils.formatCreditHoursLabel(0.0, CertificateType.ORGANIZER))
    assertEquals("24 Hours", CertificateUtils.formatCreditHoursLabel(6.0, CertificateType.ORGANIZER))
    assertEquals("24 Hours", CertificateUtils.formatCreditHoursLabel(24.0, CertificateType.ORGANIZER))
    assertEquals("", CertificateUtils.formatCreditHoursLabel(24.0, CertificateType.SPEAKER))
    assertEquals("6 Hrs", CertificateUtils.formatCreditHoursLabel(6.0, CertificateType.PARTICIPATION))

    val orgCert = CertificateRecord(
      attendeeUid = "org_1",
      recipientName = "Dr. Floor Organizer",
      creditHours = CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS,
      certificateType = CertificateType.ORGANIZER.name
    )
    assertEquals(CertificateType.ORGANIZER, orgCert.certificateTypeEnum)
    assertEquals(24.0, orgCert.creditHours, 0.001)
    assertEquals(CertificateType.PARTICIPATION, CertificateType.fromRaw(null))
  }

  @Test
  fun certificateSponsors_orderAndCenterDiameterAndTrimBoundsWorkCorrectly() {
    val sponsors = CertificateUtils.certificateSponsors
    assertEquals(5, sponsors.size)
    assertEquals("Lama Medical", sponsors[0].label)
    assertEquals("OOMED Pathology Lab", sponsors[1].label)
    assertEquals("Arab Engineers", sponsors[2].label)
    assertTrue(sponsors[2].isCenterMain)
    assertEquals("Dual Implant", sponsors[3].label)
    assertEquals("Ancorage Dental", sponsors[4].label)

    // Center logo diameter must be noticeably larger than flanking logos
    assertTrue(
      CertificateUtils.SPONSOR_CENTER_DIAMETER_RATIO >
        CertificateUtils.SPONSOR_FLANK_DIAMETER_RATIO * 1.35f
    )

    // Whitespace trim bounds detect colored rectangle inside white canvas
    val w = 20
    val h = 10
    val white = -0x1 // 0xFFFFFFFF
    val navy = -0xf5dabc // opaque dark blue
    val pixels = IntArray(w * h) { white }
    for (y in 3..6) {
      for (x in 5..14) {
        pixels[y * w + x] = navy
      }
    }
    val bounds = CertificateUtils.computeTrimBounds(pixels, w, h)
    assertEquals(5, bounds.left)
    assertEquals(3, bounds.top)
    assertEquals(14, bounds.right)
    assertEquals(6, bounds.bottom)
    assertEquals(10, bounds.width)
    assertEquals(4, bounds.height)

    // Wide logo fits cleanly within circle chord without clipping
    val fittedWide = CertificateUtils.computeFittedLogoSize(
      logoWidth = 1153,
      logoHeight = 322,
      circleDiameter = 120f,
      isCircularEmblem = false
    )
    val diagonalSq = (fittedWide.width / 2f) * (fittedWide.width / 2f) +
      (fittedWide.height / 2f) * (fittedWide.height / 2f)
    assertTrue(diagonalSq <= (60f * 0.85f) * (60f * 0.85f) + 0.1f)
  }

  @Test
  fun approvalRoleSeparation_enforcesStrictOrganizerAndDeanScopes() {
    // Organizer can only approve new Guest registrations
    assertTrue(ApprovalStatus.canRoleReview(UserRole.ORGANIZER, UserRole.GUEST))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.ORGANIZER, UserRole.ORGANIZER))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.ORGANIZER, UserRole.DEAN))

    // Dean can only approve new Organizer registrations
    assertTrue(ApprovalStatus.canRoleReview(UserRole.DEAN, UserRole.ORGANIZER))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.DEAN, UserRole.GUEST))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.DEAN, UserRole.DEAN))

    // Guests can never approve registrations
    assertFalse(ApprovalStatus.canRoleReview(UserRole.GUEST, UserRole.GUEST))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.GUEST, UserRole.ORGANIZER))
    assertFalse(ApprovalStatus.canRoleReview(UserRole.GUEST, UserRole.DEAN))

    // Dean can manage/override/edit/delete both Guest & Organizer approval accounts
    assertTrue(ApprovalStatus.canRoleManageApprovalAccount(UserRole.DEAN, UserRole.ORGANIZER))
    assertTrue(ApprovalStatus.canRoleManageApprovalAccount(UserRole.DEAN, UserRole.GUEST))
    assertTrue(ApprovalStatus.canRoleManageApprovalAccount(UserRole.ORGANIZER, UserRole.GUEST))
    assertFalse(ApprovalStatus.canRoleManageApprovalAccount(UserRole.ORGANIZER, UserRole.ORGANIZER))
    assertTrue(ApprovalStatus.canRoleEditOrDeleteAccount(UserRole.DEAN))
    assertFalse(ApprovalStatus.canRoleEditOrDeleteAccount(UserRole.ORGANIZER))
    assertFalse(ApprovalStatus.canRoleEditOrDeleteAccount(UserRole.GUEST))
  }

  @Test
  fun reportPdfUtils_buildsRowsWithAttendanceHoursAndApproversExcludingDean() {
    val dean = AttendeeProfile(
      id = "dean_1",
      uid = "dean_1",
      fullName = "Prof. Dean",
      email = "dr.monsif@gmail.com",
      requestedAccountType = UserRole.DEAN.name,
      approvalStatus = ApprovalStatus.APPROVED.name
    )
    val organizer = AttendeeProfile(
      id = "org_1",
      uid = "org_1",
      fullName = "Dr. Sara Organizer",
      email = "sara.org@idc.edu",
      requestedAccountType = UserRole.ORGANIZER.name,
      approvalStatus = ApprovalStatus.APPROVED.name,
      reviewedBy = "dr.monsif@gmail.com",
      ticketCode = "IDC5-ORG1"
    )
    val guest = AttendeeProfile(
      id = "guest_1",
      uid = "guest_1",
      fullName = "Dr. Omar Guest",
      email = "omar@idc.edu",
      requestedAccountType = UserRole.GUEST.name,
      approvalStatus = ApprovalStatus.APPROVED.name,
      reviewedBy = "sara.org@idc.edu",
      ticketCode = "IDC5-GST1"
    )
    val checkins = listOf(
      CheckinRecord(id = "c1", attendeeUid = "guest_1", visitStatus = "CHECKED_OUT", durationHours = 1.5),
      CheckinRecord(id = "c2", attendeeUid = "guest_1", visitStatus = "CHECKED_OUT", durationHours = 1.0),
      CheckinRecord(id = "c3", attendeeUid = "org_1", visitStatus = "CHECKED_OUT", durationHours = 4.0)
    )
    val organizersList = listOf(
      Organizer(id = "sara.org@idc.edu", email = "sara.org@idc.edu", name = "Dr. Sara Organizer")
    )
    val rows = ReportPdfUtils.buildReportRows(
      attendees = listOf(dean, guest, organizer),
      checkins = checkins,
      notifications = listOf(
        StaffNotification(
          id = "guest_1",
          applicantUid = "guest_1",
          applicantName = "Dr. Omar Guest",
          applicantEmail = "omar@idc.edu",
          requestedAccountType = UserRole.GUEST.name,
          status = ApprovalStatus.APPROVED.name,
          reviewedBy = "sara.org@idc.edu"
        )
      ),
      organizers = organizersList
    )

    assertEquals(2, rows.size)
    // Organizers sorted first, then Guests
    assertEquals(UserRole.ORGANIZER, rows[0].role)
    assertEquals("Dr. Sara Organizer", rows[0].fullName)
    assertEquals(4.0, rows[0].totalAttendanceHours, 0.001)
    assertEquals(24.0, rows[0].creditHours, 0.001)
    assertTrue(rows[0].approvedByDisplay.contains("dr.monsif@gmail.com"))
    assertTrue(rows[0].approvedByDisplay.contains("(Dean)"))

    assertEquals(UserRole.GUEST, rows[1].role)
    assertEquals("Dr. Omar Guest", rows[1].fullName)
    assertEquals(2.5, rows[1].totalAttendanceHours, 0.001)
    assertEquals(6.0, rows[1].creditHours, 0.001)
    assertTrue(rows[1].approvedByDisplay.contains("Dr. Sara Organizer"))
    assertTrue(rows[1].approvedByDisplay.contains("sara.org@idc.edu"))
  }
}
