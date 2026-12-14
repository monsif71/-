const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DEAN_UID = "dean_uid_001";
const DEAN_EMAIL = "dr.monsif@gmail.com";
const ORG_UID = "org_uid_002";
const ORG_EMAIL = "organizer.qena@gmail.com";
const ALICE_UID = "alice_uid_003";
const ALICE_EMAIL = "alice.dent@gmail.com";
const BOB_UID = "bob_uid_004";
const BOB_EMAIL = "bob.dent@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function deanDb() {
  return testEnv
    .authenticatedContext(DEAN_UID, {
      email: DEAN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedDeanDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: DEAN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function orgDb() {
  return testEnv
    .authenticatedContext(ORG_UID, {
      email: ORG_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function aliceDb() {
  return testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function bobDb() {
  return testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("sessions").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("checkins").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Hacker",
      email: ALICE_EMAIL,
      ticketCode: "IDC5-HACK",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Attendee profile: owner create/update works; self-approval, immutable fields, cross-user PII, and @DocumentId key are blocked", async () => {
  const ts = new Date(Date.now() - 2000);
  const alice = aliceDb();
  const bob = bobDb();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Dr. Alice Ahmed",
      email: ALICE_EMAIL,
      nationalId: "29805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      affiliation: "Qena University",
      specialty: "Implantology",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest cannot self-approve their own account
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guest cannot self-create with pre-approved status
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Bob",
      email: BOB_EMAIL,
      nationalId: "30101012701234",
      qualification: "STUDENT",
      requestedAccountType: "GUEST",
      approvalStatus: "APPROVED",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest cannot self-create with invalid non-14-digit National ID
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Bob",
      email: BOB_EMAIL,
      nationalId: "12345",
      qualification: "STUDENT",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial profile update succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      fullName: "Dr. Alice M. Ahmed",
      affiliation: "South Valley University",
      specialty: "Oral Surgery",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ticketCode tampering or future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      ticketCode: "IDC5-9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      fullName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user PII read/list denied for regular guests
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      uid: BOB_UID,
      fullName: "Bob",
      email: BOB_EMAIL,
      nationalId: "30101012701234",
      qualification: "STUDENT",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Guest Agenda subcollection: owner read/write/delete succeeds; cross-user fails", async () => {
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("agenda").doc("lec_01").set({
      sessionId: "lec_01",
      savedAt: ts,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("agenda").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("agenda").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("agenda").doc("lec_01").delete()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("agenda").doc("lec_01").delete()
  );
});

test("Dean privilege: verified Dean manages catalog & organizers; spoofed unverified Dean & guests fail", async () => {
  const dean = deanDb();
  const spoof = spoofedDeanDb();
  const alice = aliceDb();
  const ts = new Date(Date.now() - 2000);

  const sessionPayload = {
    title: "Guided Implantology Keynote",
    type: "LECTURE",
    track: "Implantology",
    day: "Day 1",
    startTime: "09:30",
    endTime: "11:00",
    hall: "Main Auditorium",
    speakerName: "Prof. Dr. Tarek El-Gendy",
    capacity: 300,
    checkedInCount: 0,
    cmeHours: 2.0,
    status: "ON_TIME",
    featured: true,
    published: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(dean.collection("sessions").doc("lec_01").set(sessionPayload));
  await assertSucceeds(
    dean.collection("sessions").doc("lec_day2").set({
      ...sessionPayload,
      day: "Day 2",
    })
  );
  await assertFails(
    dean.collection("sessions").doc("lec_day3_invalid").set({
      ...sessionPayload,
      day: "Day 3",
    })
  );
  await assertFails(spoof.collection("sessions").doc("lec_02").set(sessionPayload));
  await assertFails(alice.collection("sessions").doc("lec_03").set(sessionPayload));

  // Guests must query published == true
  await assertSucceeds(alice.collection("sessions").where("published", "==", true).get());
  await assertFails(alice.collection("sessions").get());

  // Dean authorizes an Organizer by email
  await assertSucceeds(
    dean.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Dr. Hany Organizer",
      assignedHall: "Main Auditorium",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );

  // Guest cannot self-promote to organizer
  await assertFails(
    alice.collection("organizers").doc(ALICE_EMAIL).set({
      email: ALICE_EMAIL,
      name: "Self Escalate",
      addedBy: ALICE_UID,
      createdAt: ts,
    })
  );
});

test("Organizer QR check-in: duplicate prevention, guest isolation, and hall alerts work cleanly", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 3000);

  // Setup: Dean adds organizer & session; Alice creates profile
  await assertSucceeds(
    dean.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Floor Organizer",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    dean.collection("sessions").doc("lec_01").set({
      title: "Bioceramics Lecture",
      type: "LECTURE",
      track: "Endodontics",
      day: "Day 1",
      startTime: "11:30",
      endTime: "13:00",
      hall: "Hall A",
      speakerName: "Prof. Nadia",
      capacity: 150,
      checkedInCount: 0,
      cmeHours: 1.5,
      status: "ON_TIME",
      featured: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Dr. Alice",
      email: ALICE_EMAIL,
      nationalId: "29805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unapproved guest cannot be checked in yet
  const checkinDocId = `lec_01_${ALICE_UID}_${Date.now()}`;
  const checkInTime = new Date(Date.now() - 3600000);
  await assertFails(
    org.collection("checkins").doc(checkinDocId).set({
      sessionId: "lec_01",
      sessionTitle: "Bioceramics Lecture",
      sessionType: "LECTURE",
      hall: "Hall A",
      attendeeUid: ALICE_UID,
      attendeeName: "Dr. Alice",
      attendeeEmail: ALICE_EMAIL,
      ticketCode: "IDC5-AL12",
      organizerUid: ORG_UID,
      organizerEmail: ORG_EMAIL,
      checkInMethod: "QR_SCAN",
      checkedInAt: checkInTime,
      visitStatus: "CHECKED_IN",
      durationMinutes: 0,
      durationHours: 0,
    })
  );

  // Organizer approves Guest Alice first
  await assertSucceeds(
    org.collection("users").doc(ALICE_UID).update({
      approvalStatus: "APPROVED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Organizer can list attendees for quick check-in & check in approved Alice
  await assertSucceeds(org.collection("users").where("ticketCode", "==", "IDC5-AL12").get());

  await assertSucceeds(
    org.collection("checkins").doc(checkinDocId).set({
      sessionId: "lec_01",
      sessionTitle: "Bioceramics Lecture",
      sessionType: "LECTURE",
      hall: "Hall A",
      attendeeUid: ALICE_UID,
      attendeeName: "Dr. Alice",
      attendeeEmail: ALICE_EMAIL,
      ticketCode: "IDC5-AL12",
      organizerUid: ORG_UID,
      organizerEmail: ORG_EMAIL,
      checkInMethod: "QR_SCAN",
      checkedInAt: checkInTime,
      visitStatus: "CHECKED_IN",
      durationMinutes: 0,
      durationHours: 0,
    })
  );

  // Organizer updates session checkedInCount (+1 only; jumping +50 is blocked)
  await assertFails(
    org.collection("sessions").doc("lec_01").update({
      checkedInCount: 50,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    org.collection("sessions").doc("lec_01").update({
      checkedInCount: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Tampering check-in method on existing visit is rejected by rules
  await assertFails(
    org.collection("checkins").doc(checkinDocId).update({
      checkInMethod: "MANUAL_ID",
    })
  );

  // Guest Alice can read her own check-ins; Bob cannot read Alice's check-ins
  await assertSucceeds(
    alice.collection("checkins").where("attendeeUid", "==", ALICE_UID).get()
  );
  await assertFails(bob.collection("checkins").doc(checkinDocId).get());
  await assertFails(bob.collection("checkins").get());

  // Organizer can broadcast hall alert; Guest cannot
  await assertSucceeds(
    org.collection("announcements").doc("alert_1").set({
      title: "Hall A Doors Open",
      message: "Please take your seats for Bioceramics Lecture.",
      category: "HALL_ALERT",
      hall: "Hall A",
      authorName: "Floor Organizer",
      authorEmail: ORG_EMAIL,
      authorUid: ORG_UID,
      urgent: false,
      published: true,
      createdAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    alice.collection("announcements").doc("alert_fake").set({
      title: "Fake",
      message: "Fake",
      category: "HALL_ALERT",
      authorName: "Alice",
      authorEmail: ALICE_EMAIL,
      authorUid: ALICE_UID,
      urgent: true,
      published: true,
      createdAt: new Date(Date.now() - 300),
    })
  );
});

test("Approval workflow: Guest notifies Organizers & Organizers approve Guests; Organizer applications approved by Dean ONLY", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 3000);

  // Setup: Dean authorizes existing organizer
  await assertSucceeds(
    dean.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Floor Organizer",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );

  // Alice applies as GUEST -> creates pending user & notification targeting ORGANIZER
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Student Alice",
      email: ALICE_EMAIL,
      nationalId: "30205142701234",
      qualification: "STUDENT",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("staffNotifications").doc(ALICE_UID).set({
      applicantUid: ALICE_UID,
      applicantName: "Student Alice",
      applicantEmail: ALICE_EMAIL,
      nationalId: "30205142701234",
      qualification: "STUDENT",
      requestedAccountType: "GUEST",
      targetApprover: "ORGANIZER",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob applies as ORGANIZER -> creates pending user & notification targeting DEAN
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Dr. Bob Applicant",
      email: BOB_EMAIL,
      nationalId: "29005142701234",
      qualification: "DOCTOR",
      requestedAccountType: "ORGANIZER",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("staffNotifications").doc(BOB_UID).set({
      applicantUid: BOB_UID,
      applicantName: "Dr. Bob Applicant",
      applicantEmail: BOB_EMAIL,
      nationalId: "29005142701234",
      qualification: "DOCTOR",
      requestedAccountType: "ORGANIZER",
      targetApprover: "DEAN",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Organizer can list targetApprover == 'ORGANIZER' notifications, NOT unfiltered or DEAN notifications
  await assertSucceeds(
    org.collection("staffNotifications").where("targetApprover", "==", "ORGANIZER").get()
  );
  await assertFails(org.collection("staffNotifications").get());
  await assertFails(org.collection("staffNotifications").doc(BOB_UID).get());

  // Organizer declines Guest Alice first, CANNOT edit Guest name/role or delete account
  await assertSucceeds(
    org.collection("users").doc(ALICE_UID).update({
      approvalStatus: "REJECTED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(Date.now() - 550),
    })
  );
  await assertSucceeds(
    org.collection("staffNotifications").doc(ALICE_UID).update({
      status: "REJECTED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(Date.now() - 550),
    })
  );
  await assertFails(
    org.collection("users").doc(ALICE_UID).update({
      fullName: "Tampered Name",
      updatedAt: new Date(Date.now() - 540),
    })
  );
  await assertFails(org.collection("users").doc(ALICE_UID).delete());
  await assertFails(org.collection("staffNotifications").doc(ALICE_UID).delete());

  // Dean can view ALL notifications and accept/edit a Guest account declined by Organizer
  await assertSucceeds(dean.collection("staffNotifications").get());
  await assertSucceeds(dean.collection("staffNotifications").doc(ALICE_UID).get());
  await assertSucceeds(
    dean.collection("users").doc(ALICE_UID).update({
      fullName: "Dr. Alice Override",
      qualification: "DOCTOR",
      approvalStatus: "APPROVED",
      reviewedBy: DEAN_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    dean.collection("staffNotifications").doc(ALICE_UID).update({
      applicantName: "Dr. Alice Override",
      qualification: "DOCTOR",
      status: "APPROVED",
      reviewedBy: DEAN_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Organizer CANNOT approve another Organizer (Bob)
  await assertFails(
    org.collection("users").doc(BOB_UID).update({
      approvalStatus: "APPROVED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    org.collection("staffNotifications").doc(BOB_UID).update({
      status: "APPROVED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    org.collection("organizers").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      name: "Dr. Bob Applicant",
      addedBy: ORG_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // ONLY Dean can approve Bob as Organizer and delete accounts
  await assertSucceeds(
    dean.collection("users").doc(BOB_UID).update({
      approvalStatus: "APPROVED",
      reviewedBy: DEAN_EMAIL,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    dean.collection("staffNotifications").doc(BOB_UID).update({
      status: "APPROVED",
      reviewedBy: DEAN_EMAIL,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    dean.collection("organizers").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      name: "Dr. Bob Applicant",
      assignedHall: "General Gate",
      addedBy: DEAN_UID,
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Dean can delete Guest/Organizer account documents cleanly
  await assertSucceeds(dean.collection("staffNotifications").doc(ALICE_UID).delete());
  await assertSucceeds(dean.collection("users").doc(ALICE_UID).delete());
});

test("Speaker compressed portrait upload: Dean saves base64 JPEG portrait; unsafe schemes, oversized payloads, and non-Dean writes fail", async () => {
  const dean = deanDb();
  const alice = aliceDb();
  const ts = new Date(Date.now() - 2000);

  const validDataUri = "data:image/jpeg;base64," + "A".repeat(4096);
  await assertSucceeds(
    dean.collection("speakers").doc("spk_portrait_1").set({
      name: "Prof. Dr. Mona El-Sharif",
      title: "Keynote Speaker",
      affiliation: "Qena University",
      country: "Egypt",
      specialty: "Cosmetic Dentistry",
      bio: "Keynote lecturer at the 5th IDC Qena University.",
      photoUrl: validDataUri,
      featured: true,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject unsafe javascript: URI or insecure http://
  await assertFails(
    dean.collection("speakers").doc("spk_bad_uri").set({
      name: "Prof. Bad",
      title: "Keynote Speaker",
      affiliation: "Qena University",
      country: "Egypt",
      specialty: "Endodontics",
      bio: "Bio",
      photoUrl: "http://example.com/photo.jpg",
      featured: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject oversized base64 payload > 150,000 chars
  await assertFails(
    dean.collection("speakers").doc("spk_huge").set({
      name: "Prof. Huge",
      title: "Keynote Speaker",
      affiliation: "Qena University",
      country: "Egypt",
      specialty: "Endodontics",
      bio: "Bio",
      photoUrl: "data:image/jpeg;base64," + "A".repeat(150500),
      featured: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest cannot create or edit speakers
  await assertFails(
    alice.collection("speakers").doc("spk_alice").set({
      name: "Fake Speaker",
      title: "Keynote",
      affiliation: "Qena",
      country: "Egypt",
      specialty: "Prosthodontics",
      bio: "Bio",
      photoUrl: validDataUri,
      featured: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Hardening: email spoofing on signup and role-mismatch on staffNotifications are blocked", async () => {
  const bob = bobDb();
  const ts = new Date(Date.now() - 2000);

  // Bob cannot register with Dean's email
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Spoof User",
      email: DEAN_EMAIL,
      nationalId: "29005142701234",
      qualification: "DOCTOR",
      requestedAccountType: "ORGANIZER",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob registers validly as ORGANIZER
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Dr. Bob Applicant",
      email: BOB_EMAIL,
      nationalId: "29005142701234",
      qualification: "DOCTOR",
      requestedAccountType: "ORGANIZER",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-BB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot route his ORGANIZER user doc into an ORGANIZER-targeted notification to bypass Dean
  await assertFails(
    bob.collection("staffNotifications").doc(BOB_UID).set({
      applicantUid: BOB_UID,
      applicantName: "Dr. Bob Applicant",
      applicantEmail: BOB_EMAIL,
      nationalId: "29005142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      targetApprover: "ORGANIZER",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Guest Front Page banner settings: Dean publishes valid banner/text; guests read; non-Dean or unsafe URLs fail", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    dean.collection("conferenceSettings").doc("guest_front_page").set({
      backgroundImageUrl: "data:image/jpeg;base64," + "A".repeat(2048),
      boldHeadline: "Welcome to 5th IDC Qena",
      normalWords: "Exploring the future of restorative and implant dentistry.",
      updatedBy: DEAN_EMAIL,
      updatedAt: ts,
    })
  );

  // Guests and organizers can read the live front page configuration
  await assertSucceeds(alice.collection("conferenceSettings").doc("guest_front_page").get());
  await assertSucceeds(org.collection("conferenceSettings").doc("guest_front_page").get());

  // Non-Dean cannot modify front page settings
  await assertFails(
    org.collection("conferenceSettings").doc("guest_front_page").set({
      backgroundImageUrl: "",
      boldHeadline: "Hijacked",
      normalWords: "Unauthorized edit",
      updatedBy: ORG_EMAIL,
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("conferenceSettings").doc("guest_front_page").update({
      boldHeadline: "Guest Edit",
      updatedAt: ts,
    })
  );

  // Unsafe URL schemes (http:// or javascript:) and unknown doc IDs are blocked even for Dean
  await assertFails(
    dean.collection("conferenceSettings").doc("guest_front_page").set({
      backgroundImageUrl: "http://insecure.example.com/banner.jpg",
      boldHeadline: "5th IDC",
      normalWords: "Subtext",
      updatedBy: DEAN_EMAIL,
      updatedAt: ts,
    })
  );
  await assertFails(
    dean.collection("conferenceSettings").doc("other_doc").set({
      backgroundImageUrl: "",
      boldHeadline: "5th IDC",
      normalWords: "Subtext",
      updatedBy: DEAN_EMAIL,
      updatedAt: ts,
    })
  );
});

test("Front page slides: Dean creates/updates/deletes multiple slides; guests list published == true; non-Dean blocked", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const ts = new Date(Date.now() - 2000);

  const slide1 = {
    slideImageUrl: "data:image/jpeg;base64," + "A".repeat(1024),
    boldHeadline: "Slide One Headline",
    normalWords: "Slide one independent description text.",
    sortOrder: 0,
    published: true,
    updatedBy: DEAN_EMAIL,
    createdAt: ts,
    updatedAt: ts,
  };
  const slide2 = {
    slideImageUrl: "https://example.com/slide2.jpg",
    boldHeadline: "Slide Two Headline",
    normalWords: "Slide two independent description text.",
    sortOrder: 1,
    published: true,
    updatedBy: DEAN_EMAIL,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(dean.collection("frontPageSlides").doc("slide_1").set(slide1));
  await assertSucceeds(dean.collection("frontPageSlides").doc("slide_2").set(slide2));

  await assertSucceeds(
    dean.collection("frontPageSlides").doc("slide_1").update({
      boldHeadline: "Updated Slide One",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guests must query published == true; unfiltered list is denied for guests
  await assertSucceeds(alice.collection("frontPageSlides").where("published", "==", true).get());
  await assertFails(alice.collection("frontPageSlides").get());

  // Non-Dean cannot create, edit, or delete slides
  await assertFails(
    org.collection("frontPageSlides").doc("slide_3").set({
      ...slide1,
      updatedBy: ORG_EMAIL,
    })
  );
  await assertFails(alice.collection("frontPageSlides").doc("slide_1").delete());

  // Dean deletes slide 2
  await assertSucceeds(dean.collection("frontPageSlides").doc("slide_2").delete());
});

test("Username claims & private credentials: owner manages salted hash; cross-user, staff, and duplicate username overwrites fail", async () => {
  const dean = deanDb();
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 2000);

  // Alice registers with username and salted PBKDF2 password hash
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Dr. Alice Ahmed",
      email: ALICE_EMAIL,
      username: "dr.alice",
      nationalId: "29805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("usernames").doc("dr.alice").set({
      username: "dr.alice",
      uid: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("credentials").set({
      uid: ALICE_UID,
      passwordHash: "pbkdf2_sha256$120000$abcdefghijklmnop$1234567890abcdef1234567890abcdef",
      updatedAt: ts,
    })
  );

  // Alice can read her own private credentials; Bob and even Dean CANNOT read Alice's password hash
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("private").doc("credentials").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("credentials").get());
  await assertFails(dean.collection("users").doc(ALICE_UID).collection("private").doc("credentials").get());

  // Plaintext password (not matching PBKDF2 format) is rejected
  await assertFails(
    bob.collection("users").doc(BOB_UID).collection("private").doc("credentials").set({
      uid: BOB_UID,
      passwordHash: "plaintextPassword123",
      updatedAt: ts,
    })
  );

  // Signed-in user can check specific username availability, but cannot list all usernames
  await assertSucceeds(bob.collection("usernames").doc("dr.alice").get());
  await assertFails(bob.collection("usernames").get());

  // Bob cannot hijack or overwrite Alice's existing username
  await assertFails(
    bob.collection("usernames").doc("dr.alice").set({
      username: "dr.alice",
      uid: BOB_UID,
      createdAt: ts,
    })
  );
});

test("Dean bootstrap & authorized Dean emails: one-time bootstrap works with any verified email, locks against hijack, and Dean manages Dean emails", async () => {
  const dean = deanDb();
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 2000);

  // Regular user cannot write directly to /deans without bootstrap lock
  await assertFails(
    bob.collection("deans").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      name: "Bob Fake Dean",
      addedBy: BOB_UID,
      createdAt: ts,
    })
  );

  // Alice performs atomic one-time Dean bootstrap claim using any verified Google email
  const batch = alice.batch();
  batch.set(alice.collection("conferenceSettings").doc("dean_bootstrap"), {
    claimedByUid: ALICE_UID,
    claimedByEmail: ALICE_EMAIL,
    createdAt: ts,
  });
  batch.set(alice.collection("deans").doc(ALICE_EMAIL), {
    email: ALICE_EMAIL,
    name: "Dr. Alice Dean",
    addedBy: ALICE_UID,
    createdAt: ts,
  });
  batch.set(alice.collection("users").doc(ALICE_UID), {
    uid: ALICE_UID,
    fullName: "Dr. Alice Dean",
    email: ALICE_EMAIL,
    username: "dean",
    nationalId: "DEAN-ADMIN",
    qualification: "DOCTOR",
    requestedAccountType: "DEAN",
    approvalStatus: "APPROVED",
    ticketCode: "IDC5-DEAN",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(alice.collection("usernames").doc("dean"), {
    username: "dean",
    uid: ALICE_UID,
    createdAt: ts,
  });
  batch.set(alice.collection("users").doc(ALICE_UID).collection("private").doc("credentials"), {
    uid: ALICE_UID,
    passwordHash: "pbkdf2_sha256$120000$abcdefghijklmnop$1234567890abcdef1234567890abcdef",
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Once claimed, Alice can perform Dean operations (e.g. create sessions)
  await assertSucceeds(
    alice.collection("sessions").doc("dean_sec_1").set({
      title: "Dean Bootstrapped Keynote",
      type: "LECTURE",
      track: "Implantology",
      day: "Day 1",
      startTime: "10:00",
      endTime: "11:00",
      hall: "Main Auditorium",
      speakerName: "Prof. Alice",
      capacity: 200,
      checkedInCount: 0,
      cmeHours: 1.5,
      status: "ON_TIME",
      featured: true,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Second user (Bob) CANNOT hijack dean_bootstrap or add themselves to /deans
  await assertFails(
    bob.collection("conferenceSettings").doc("dean_bootstrap").set({
      claimedByUid: BOB_UID,
      claimedByEmail: BOB_EMAIL,
      createdAt: ts,
    })
  );
  await assertFails(
    bob.collection("deans").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      name: "Bob Hijack",
      addedBy: BOB_UID,
      createdAt: ts,
    })
  );

  // Primary Dean (dr.monsif@gmail.com) retains Dean access & can authorize/revoke additional Dean emails
  await assertSucceeds(
    dean.collection("deans").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      name: "Dr. Bob Co-Dean",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(dean.collection("deans").doc(BOB_EMAIL).delete());
});

test("Certificates: Dean issues/updates official certificates; guests read only their own; organizers and cross-guest writes/reads fail", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const bob = bobDb();
  const ts = new Date(Date.now() - 2000);

  // Setup: Dean authorizes organizer and Alice registers
  await assertSucceeds(
    dean.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Floor Organizer",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Dr. Alice Ahmed",
      email: ALICE_EMAIL,
      nationalId: "29805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest can subscribe to their own certificate doc before issuance without permission failure
  await assertSucceeds(alice.collection("certificates").doc(ALICE_UID).get());
  await assertFails(bob.collection("certificates").doc(ALICE_UID).get());

  // Non-Dean (Organizer or Guest) cannot issue certificates
  const certPayload = {
    attendeeUid: ALICE_UID,
    recipientName: "Dr. Alice Ahmed",
    attendeeEmail: ALICE_EMAIL,
    ticketCode: "IDC5-AL12",
    creditHours: 12.0,
    certificateCode: "IDC5-CERT-AL12",
    eventTitle: "5th IDC Qena University — Hurghada, Egypt",
    issuedByUid: DEAN_UID,
    issuedByEmail: DEAN_EMAIL,
    issuedAt: ts,
    updatedAt: ts,
  };

  await assertFails(
    org.collection("certificates").doc(ALICE_UID).set({
      ...certPayload,
      issuedByUid: ORG_UID,
      issuedByEmail: ORG_EMAIL,
    })
  );
  await assertFails(
    alice.collection("certificates").doc(ALICE_UID).set({
      ...certPayload,
      issuedByUid: ALICE_UID,
      issuedByEmail: ALICE_EMAIL,
    })
  );

  // Dean issues certificate to Alice
  await assertSucceeds(dean.collection("certificates").doc(ALICE_UID).set(certPayload));

  // Dean updates credit hours cleanly
  await assertSucceeds(
    dean.collection("certificates").doc(ALICE_UID).update({
      creditHours: 16.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can read & query her own certificate; Bob & Organizer cannot read Alice's or list all
  await assertSucceeds(alice.collection("certificates").doc(ALICE_UID).get());
  await assertSucceeds(alice.collection("certificates").where("attendeeUid", "==", ALICE_UID).get());
  await assertFails(bob.collection("certificates").doc(ALICE_UID).get());
  await assertFails(org.collection("certificates").doc(ALICE_UID).get());
  await assertFails(bob.collection("certificates").get());
  await assertFails(org.collection("certificates").get());

  // Organizer profile & Organizer certificate lifecycle
  await assertSucceeds(
    org.collection("users").doc(ORG_UID).set({
      uid: ORG_UID,
      fullName: "Dr. Floor Organizer",
      email: ORG_EMAIL,
      nationalId: "28805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "ORGANIZER",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-OR02",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Organizer can subscribe to own certificate doc before Dean release without permission failure
  await assertSucceeds(org.collection("certificates").doc(ORG_UID).get());

  // Organizer cannot receive non-24 hours or PARTICIPATION type; Dean issuing ORGANIZER with 24.0 succeeds
  await assertFails(
    dean.collection("certificates").doc(ORG_UID).set({
      attendeeUid: ORG_UID,
      recipientName: "Dr. Floor Organizer",
      attendeeEmail: ORG_EMAIL,
      ticketCode: "IDC5-OR02",
      creditHours: 16.0,
      certificateType: "ORGANIZER",
      certificateCode: "IDC5-CERT-OR02",
      eventTitle: "5th IDC Qena University — Hurghada, Egypt",
      issuedByUid: DEAN_UID,
      issuedByEmail: DEAN_EMAIL,
      issuedAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    dean.collection("certificates").doc(ORG_UID).set({
      attendeeUid: ORG_UID,
      recipientName: "Dr. Floor Organizer",
      attendeeEmail: ORG_EMAIL,
      ticketCode: "IDC5-OR02",
      creditHours: 24.0,
      certificateType: "PARTICIPATION",
      certificateCode: "IDC5-CERT-OR02",
      eventTitle: "5th IDC Qena University — Hurghada, Egypt",
      issuedByUid: DEAN_UID,
      issuedByEmail: DEAN_EMAIL,
      issuedAt: ts,
      updatedAt: ts,
    })
  );
  // Guest Alice cannot be issued an ORGANIZER certificate
  await assertFails(
    dean.collection("certificates").doc(ALICE_UID).update({
      certificateType: "ORGANIZER",
      creditHours: 24.0,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Dean issues valid Organizer Certificate (fixed 24 Hours) to Organizer
  await assertSucceeds(
    dean.collection("certificates").doc(ORG_UID).set({
      attendeeUid: ORG_UID,
      recipientName: "Dr. Floor Organizer",
      attendeeEmail: ORG_EMAIL,
      ticketCode: "IDC5-OR02",
      creditHours: 24.0,
      certificateType: "ORGANIZER",
      certificateCode: "IDC5-CERT-OR02",
      eventTitle: "5th IDC Qena University — Hurghada, Egypt",
      issuedByUid: DEAN_UID,
      issuedByEmail: DEAN_EMAIL,
      issuedAt: ts,
      updatedAt: ts,
    })
  );

  // Organizer cannot self-update their own certificate
  await assertFails(
    org.collection("certificates").doc(ORG_UID).update({
      recipientName: "Tampered Name",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Organizer can read own certificate; Guest Alice cannot read Organizer's certificate
  await assertSucceeds(org.collection("certificates").doc(ORG_UID).get());
  await assertFails(alice.collection("certificates").doc(ORG_UID).get());

  // Dean can list all issued certificates
  await assertSucceeds(dean.collection("certificates").get());
});

test("Multi-visit Check-In & Check-Out: elapsed hours verified, anti-inflation enforced, and double check-out blocked", async () => {
  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const now = Date.now();
  const ts = new Date(now - 7200000); // 2 hours ago

  await assertSucceeds(
    dean.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Floor Organizer",
      addedBy: DEAN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Dr. Alice Ahmed",
      email: ALICE_EMAIL,
      nationalId: "29805142701234",
      qualification: "DOCTOR",
      requestedAccountType: "GUEST",
      approvalStatus: "PENDING",
      ticketCode: "IDC5-AL12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    org.collection("users").doc(ALICE_UID).update({
      approvalStatus: "APPROVED",
      reviewedBy: ORG_EMAIL,
      updatedAt: new Date(now - 7000000),
    })
  );

  // Visit 1 Check-In at Main Gate (cannot fabricate pre-completed hours on create)
  const visit1Id = `gate_main_${ALICE_UID}_${now - 7200000}`;
  await assertFails(
    org.collection("checkins").doc(visit1Id).set({
      sessionId: "gate_main",
      sessionTitle: "General Conference Gate",
      sessionType: "GATE",
      hall: "Main Entrance",
      attendeeUid: ALICE_UID,
      attendeeName: "Dr. Alice Ahmed",
      attendeeEmail: ALICE_EMAIL,
      ticketCode: "IDC5-AL12",
      organizerUid: ORG_UID,
      organizerEmail: ORG_EMAIL,
      checkInMethod: "QR_SCAN",
      checkedInAt: new Date(now - 7200000),
      visitStatus: "CHECKED_OUT",
      durationMinutes: 120,
      durationHours: 2.0,
    })
  );

  await assertSucceeds(
    org.collection("checkins").doc(visit1Id).set({
      sessionId: "gate_main",
      sessionTitle: "General Conference Gate",
      sessionType: "GATE",
      hall: "Main Entrance",
      attendeeUid: ALICE_UID,
      attendeeName: "Dr. Alice Ahmed",
      attendeeEmail: ALICE_EMAIL,
      ticketCode: "IDC5-AL12",
      organizerUid: ORG_UID,
      organizerEmail: ORG_EMAIL,
      checkInMethod: "QR_SCAN",
      checkedInAt: new Date(now - 7200000),
      visitStatus: "CHECKED_IN",
      durationMinutes: 0,
      durationHours: 0,
    })
  );

  // Guest cannot check themselves out
  await assertFails(
    alice.collection("checkins").doc(visit1Id).update({
      visitStatus: "CHECKED_OUT",
      checkedOutAt: new Date(now - 3600000),
      checkedOutByUid: ALICE_UID,
      checkedOutByEmail: ALICE_EMAIL,
      checkOutMethod: "QUICK_LIST",
      durationMinutes: 60,
      durationHours: 1.0,
    })
  );

  // Staff cannot inflate hours (e.g., claiming 20 hours when only 1 hour elapsed)
  await assertFails(
    org.collection("checkins").doc(visit1Id).update({
      visitStatus: "CHECKED_OUT",
      checkedOutAt: new Date(now - 3600000),
      checkedOutByUid: ORG_UID,
      checkedOutByEmail: ORG_EMAIL,
      checkOutMethod: "QR_SCAN",
      durationMinutes: 1200,
      durationHours: 20.0,
    })
  );

  // Valid Check-Out after 1 hour succeeds
  await assertSucceeds(
    org.collection("checkins").doc(visit1Id).update({
      visitStatus: "CHECKED_OUT",
      checkedOutAt: new Date(now - 3600000),
      checkedOutByUid: ORG_UID,
      checkedOutByEmail: ORG_EMAIL,
      checkOutMethod: "QR_SCAN",
      durationMinutes: 60,
      durationHours: 1.0,
    })
  );

  // Double Check-Out on already checked-out visit is blocked
  await assertFails(
    org.collection("checkins").doc(visit1Id).update({
      visitStatus: "CHECKED_OUT",
      checkedOutAt: new Date(now - 1800000),
      checkedOutByUid: ORG_UID,
      checkedOutByEmail: ORG_EMAIL,
      checkOutMethod: "QUICK_LIST",
      durationMinutes: 90,
      durationHours: 1.5,
    })
  );

  // Visit 2 Check-In & Check-Out for the SAME guest succeeds (1.5 hours)
  const visit2Id = `gate_main_${ALICE_UID}_${now - 5400000}`;
  await assertSucceeds(
    org.collection("checkins").doc(visit2Id).set({
      sessionId: "gate_main",
      sessionTitle: "General Conference Gate",
      sessionType: "GATE",
      hall: "Main Entrance",
      attendeeUid: ALICE_UID,
      attendeeName: "Dr. Alice Ahmed",
      attendeeEmail: ALICE_EMAIL,
      ticketCode: "IDC5-AL12",
      organizerUid: ORG_UID,
      organizerEmail: ORG_EMAIL,
      checkInMethod: "QUICK_LIST",
      checkedInAt: new Date(now - 5400000),
      visitStatus: "CHECKED_IN",
      durationMinutes: 0,
      durationHours: 0,
    })
  );
  await assertSucceeds(
    org.collection("checkins").doc(visit2Id).update({
      visitStatus: "CHECKED_OUT",
      checkedOutAt: new Date(now - 1000),
      checkedOutByUid: ORG_UID,
      checkedOutByEmail: ORG_EMAIL,
      checkOutMethod: "QUICK_LIST",
      durationMinutes: 90,
      durationHours: 1.5,
    })
  );
});

test("speakerCertificates: Dean-only CRUD, verified speaker existence, immutable fields, and isolation", async () => {
  const speakerId = "spk_tarek_01";
  const now = Date.now();
  const baseTime = new Date(now - 2000);
  const laterTime = new Date(now);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("organizers").doc(ORG_EMAIL).set({
      email: ORG_EMAIL,
      name: "Organizer Qena",
      addedBy: DEAN_UID,
      createdAt: baseTime,
    });
    await db.collection("speakers").doc(speakerId).set({
      name: "Prof. Tarek Abdelrahman",
      title: "Professor of Prosthodontics",
      affiliation: "Qena University",
      country: "Egypt",
      specialty: "Implantology",
      bio: "Keynote speaker at the 5th IDC.",
      featured: true,
      published: true,
      createdAt: baseTime,
      updatedAt: baseTime,
    });
  });

  const dean = deanDb();
  const org = orgDb();
  const alice = aliceDb();
  const spoofedDean = spoofedDeanDb();
  const unauth = testEnv.unauthenticatedContext().firestore();

  const validSpeakerCert = {
    speakerId,
    speakerName: "Prof. Tarek Abdelrahman",
    speakerTitle: "Professor of Prosthodontics",
    affiliation: "Qena University",
    certificateCode: "IDC5-SPK-SPKTAREK",
    eventTitle: "5th IDC Qena University — Hurghada, Egypt",
    issuedByUid: DEAN_UID,
    issuedByEmail: DEAN_EMAIL,
    issuedAt: baseTime,
    updatedAt: baseTime,
  };

  // Non-existent speaker cannot receive a certificate
  await assertFails(
    dean.collection("speakerCertificates").doc("missing_speaker").set({
      ...validSpeakerCert,
      speakerId: "missing_speaker",
    })
  );

  // Doc ID must match speakerId
  await assertFails(
    dean.collection("speakerCertificates").doc("wrong_doc_id").set(validSpeakerCert)
  );

  // Invalid certificate code prefix is rejected
  await assertFails(
    dean.collection("speakerCertificates").doc(speakerId).set({
      ...validSpeakerCert,
      certificateCode: "IDC5-CERT-1234",
    })
  );

  // Non-deans cannot create speaker certificates
  await assertFails(
    org.collection("speakerCertificates").doc(speakerId).set({
      ...validSpeakerCert,
      issuedByUid: ORG_UID,
      issuedByEmail: ORG_EMAIL,
    })
  );
  await assertFails(
    alice.collection("speakerCertificates").doc(speakerId).set({
      ...validSpeakerCert,
      issuedByUid: ALICE_UID,
      issuedByEmail: ALICE_EMAIL,
    })
  );
  await assertFails(
    spoofedDean.collection("speakerCertificates").doc(speakerId).set({
      ...validSpeakerCert,
      issuedByUid: "spoof_uid",
    })
  );
  await assertFails(
    unauth.collection("speakerCertificates").doc(speakerId).set(validSpeakerCert)
  );

  // Dean creates valid speaker certificate
  await assertSucceeds(
    dean.collection("speakerCertificates").doc(speakerId).set(validSpeakerCert)
  );

  // Only Dean can read or list speakerCertificates
  await assertSucceeds(
    dean.collection("speakerCertificates").doc(speakerId).get()
  );
  await assertSucceeds(dean.collection("speakerCertificates").get());
  await assertFails(
    org.collection("speakerCertificates").doc(speakerId).get()
  );
  await assertFails(org.collection("speakerCertificates").get());
  await assertFails(
    alice.collection("speakerCertificates").doc(speakerId).get()
  );
  await assertFails(alice.collection("speakerCertificates").get());
  await assertFails(
    unauth.collection("speakerCertificates").doc(speakerId).get()
  );
  await assertFails(unauth.collection("speakerCertificates").get());

  // Partial update preserving immutable speakerId & issuedAt succeeds for Dean
  await assertSucceeds(
    dean.collection("speakerCertificates").doc(speakerId).update({
      speakerName: "Prof. Tarek Abdelrahman",
      speakerTitle: "Professor of Prosthodontics",
      affiliation: "Qena University",
      certificateCode: "IDC5-SPK-SPKTAREK",
      eventTitle: "5th IDC Qena University — Hurghada, Egypt",
      issuedByUid: DEAN_UID,
      issuedByEmail: DEAN_EMAIL,
      updatedAt: laterTime,
    })
  );

  // Tampering with immutable issuedAt fails
  await assertFails(
    dean.collection("speakerCertificates").doc(speakerId).update({
      issuedAt: laterTime,
      updatedAt: laterTime,
    })
  );

  // Non-dean cannot delete; Dean can delete
  await assertFails(
    org.collection("speakerCertificates").doc(speakerId).delete()
  );
  await assertSucceeds(
    dean.collection("speakerCertificates").doc(speakerId).delete()
  );
});




