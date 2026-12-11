const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function sampleDoctorPayload(uid) {
  const now = new Date(Date.now() - 5000);
  return {
    createdByUid: uid,
    name: "Dr. Ananya Krishnan",
    specialty: "General Physician",
    qualification: "MBBS, MD (General Medicine)",
    experienceYears: 12,
    registrationNumber: "TNMC-84921",
    clinicName: "Arogya Care Clinic",
    clinicAddress: "42 Cathedral Road, Gopalapuram",
    city: "Chennai",
    timings: "Mon-Sat, 9:00 AM - 1:30 PM",
    consultationFee: 500,
    latitude: 13.0475,
    longitude: 80.2546,
    verified: true,
    active: true,
    ratingSum: 48.0,
    reviewCount: 10,
    languagesSpoken: ["Tamil", "English", "Hindi"],
    availableSlots: ["09:30 AM", "10:30 AM", "05:30 PM"],
    createdAt: now,
    updatedAt: now,
  };
}

test("Patients collection: owner can create/read/update, other user & unauth fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("patients").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("patients").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Kumar",
      email: "alice@example.com",
      phone: "+919876543210",
      preferredLanguage: "ta",
      city: "Chennai",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("patients").doc(ALICE_UID).update({
      preferredLanguage: "hi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("patients").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("patients").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Doctors collection: filtered active query succeeds, unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("doctors").doc("doc_ananya").set(sampleDoctorPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("doctors").where("active", "==", true).get()
  );

  // Unfiltered list must be rejected
  await assertFails(aliceDb.collection("doctors").get());
});

test("Atomic appointment booking & double-booking prevention via slot_locks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("doctors").doc("doc_ananya").set(sampleDoctorPayload(ALICE_UID))
  );

  const lockId = "doc_ananya_2026-12-11_0930AM";
  const apptId = "appt_alice_1";

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("appointments").doc(apptId), {
    patientId: ALICE_UID,
    patientName: "Alice",
    doctorId: "doc_ananya",
    doctorName: "Dr. Ananya Krishnan",
    specialty: "General Physician",
    clinicName: "Arogya Care Clinic",
    clinicAddress: "42 Cathedral Road, Gopalapuram",
    dateKey: "2026-12-11",
    timeSlot: "09:30 AM",
    slotLockId: lockId,
    consultationFee: 500,
    symptomNote: "Fever",
    status: "CONFIRMED",
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("slot_locks").doc(lockId), {
    doctorId: "doc_ananya",
    dateKey: "2026-12-11",
    slotKey: "0930AM",
    timeSlot: "09:30 AM",
    patientId: ALICE_UID,
    appointmentId: apptId,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Bob cannot double-book the exact same slotLockId
  const bobBatch = bobDb.batch();
  bobBatch.set(bobDb.collection("appointments").doc("appt_bob_1"), {
    patientId: BOB_UID,
    patientName: "Bob",
    doctorId: "doc_ananya",
    doctorName: "Dr. Ananya Krishnan",
    specialty: "General Physician",
    clinicName: "Arogya Care Clinic",
    clinicAddress: "42 Cathedral Road, Gopalapuram",
    dateKey: "2026-12-11",
    timeSlot: "09:30 AM",
    slotLockId: lockId,
    consultationFee: 500,
    status: "CONFIRMED",
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  });
  bobBatch.set(bobDb.collection("slot_locks").doc(lockId), {
    doctorId: "doc_ananya",
    dateKey: "2026-12-11",
    slotKey: "0930AM",
    timeSlot: "09:30 AM",
    patientId: BOB_UID,
    appointmentId: "appt_bob_1",
    createdAt: now,
  });
  await assertFails(bobBatch.commit());
});

test("Verified reviews: only completed appointment owner can post verified feedback", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("doctors").doc("doc_ananya").set(sampleDoctorPayload(ALICE_UID))
  );

  const lockId = "doc_ananya_2026-12-11_1030AM";
  const apptId = "appt_alice_2";
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("appointments").doc(apptId), {
    patientId: ALICE_UID,
    patientName: "Alice",
    doctorId: "doc_ananya",
    doctorName: "Dr. Ananya Krishnan",
    specialty: "General Physician",
    clinicName: "Arogya Care Clinic",
    clinicAddress: "42 Cathedral Road, Gopalapuram",
    dateKey: "2026-12-11",
    timeSlot: "10:30 AM",
    slotLockId: lockId,
    consultationFee: 500,
    status: "CONFIRMED",
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("slot_locks").doc(lockId), {
    doctorId: "doc_ananya",
    dateKey: "2026-12-11",
    slotKey: "1030AM",
    timeSlot: "10:30 AM",
    patientId: ALICE_UID,
    appointmentId: apptId,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Review must FAIL while appointment is still CONFIRMED (not COMPLETED)
  await assertFails(
    aliceDb.collection("reviews").doc(apptId).set({
      appointmentId: apptId,
      doctorId: "doc_ananya",
      patientId: ALICE_UID,
      patientName: "Alice",
      rating: 5,
      comment: "Great doctor!",
      verifiedBooking: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Mark appointment COMPLETED
  await assertSucceeds(
    aliceDb.collection("appointments").doc(apptId).update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot submit a review for Alice's appointment
  await assertFails(
    bobDb.collection("reviews").doc(apptId).set({
      appointmentId: apptId,
      doctorId: "doc_ananya",
      patientId: BOB_UID,
      patientName: "Bob",
      rating: 1,
      comment: "Fake review",
      verifiedBooking: true,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Alice's verified review + appointment flag + doctor rating update succeed
  const reviewBatch = aliceDb.batch();
  reviewBatch.set(aliceDb.collection("reviews").doc(apptId), {
    appointmentId: apptId,
    doctorId: "doc_ananya",
    patientId: ALICE_UID,
    patientName: "Alice",
    rating: 5,
    comment: "Very thorough consultation and clear explanation.",
    verifiedBooking: true,
    createdAt: new Date(Date.now() - 500),
  });
  reviewBatch.update(aliceDb.collection("appointments").doc(apptId), {
    reviewed: true,
    updatedAt: new Date(Date.now() - 500),
  });
  reviewBatch.update(aliceDb.collection("doctors").doc("doc_ananya"), {
    ratingSum: 53.0,
    reviewCount: 11,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(reviewBatch.commit());
});
