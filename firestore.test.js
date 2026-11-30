const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_uid_1";
const ADMIN_UID = "admin_uid_1";
const SUPER_ADMIN_EMAIL = "atharalam15771@gmail.com";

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

test("User can submit personal details once, then locked fields cannot be modified by user", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "student@example.com" }).firestore();
  const userRef = studentDb.collection("users").doc(STUDENT_UID);

  // Initial create starts unlocked & PENDING
  await assertSucceeds(
    userRef.set({
      userId: STUDENT_UID,
      fullName: "Rohan Das",
      email: "student@example.com",
      phone: "",
      collegeName: "CADUCEUS 2026",
      department: "Cultural Delegate",
      designation: "",
      studentId: "",
      batch: "",
      rollNumber: "",
      isStudent: true,
      profileCompleted: false,
      personalDetailsLocked: false,
      role: "STUDENT",
      approvalStatus: "PENDING",
      festPassId: "CAD26-TEST-1111",
      zodiacSign: "Scorpio",
      checkedIn: false,
      checkedInBy: "",
    })
  );

  // First-time submission locks profileCompleted + personalDetailsLocked
  await assertSucceeds(
    userRef.update({
      fullName: "Rohan Das",
      collegeName: "DMGMCH",
      designation: "MBBS Student",
      batch: "2023",
      rollNumber: "42",
      studentId: "42",
      phone: "9876543210",
      department: "MBBS Student • Batch 2023 • Roll 42",
      profileCompleted: true,
      personalDetailsLocked: true,
    })
  );

  // Subsequent personal detail edit by the user must FAIL
  await assertFails(
    userRef.update({
      fullName: "Tampered Name",
    })
  );
  await assertFails(
    userRef.update({
      batch: "2024",
    })
  );
  await assertFails(
    userRef.update({
      personalDetailsLocked: false,
    })
  );

  // Non-personal field (e.g. zodiacSign or lastLoginAt) update by user still succeeds
  await assertSucceeds(
    userRef.update({
      zodiacSign: "Aries",
    })
  );
});

test("Admin can approve user, override locked personal details, create per-user notification, and manage events with poster", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      fullName: "Rohan Das",
      email: "student@example.com",
      phone: "9876543210",
      collegeName: "DMGMCH",
      designation: "MBBS Student",
      batch: "2023",
      rollNumber: "42",
      studentId: "42",
      profileCompleted: true,
      personalDetailsLocked: true,
      role: "STUDENT",
      approvalStatus: "PENDING",
      festPassId: "CAD26-TEST-1111",
      checkedIn: false,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Admin can override locked personal details
  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_UID).update({
      collegeName: "Deben Mahata Govt Medical College",
      batch: "2022",
    })
  );

  // Admin approves user and triggers private user notification
  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_UID).update({
      approvalStatus: "APPROVED",
    })
  );
  await assertSucceeds(
    adminDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("notifications")
      .doc("registration_approved")
      .set({
        title: "Registration Approved",
        message: "Your registration has been approved! You now have full access to the app.",
        category: "ACCOUNT_APPROVED",
        read: false,
        bannerDismissed: false,
      })
  );

  // Student can read & dismiss their own approval banner, but cannot forge message/create personal notifications
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "student@example.com" }).firestore();
  const notifRef = studentDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("registration_approved");
  await assertSucceeds(notifRef.get());
  await assertSucceeds(notifRef.update({ read: true, bannerDismissed: true }));
  await assertFails(notifRef.update({ message: "Tampered" }));
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("fake").set({
      title: "Fake",
      message: "Fake",
    })
  );

  // Admin can create event with optional posterUrl & registrationLink; approved user can read, cannot write
  const evRef = adminDb.collection("events").doc("ev_1");
  await assertSucceeds(
    evRef.set({
      title: "Battle of Bands",
      category: "Music",
      description: "Live rock showdown",
      venueName: "Main Auditorium",
      startTime: "2026-12-18T19:00:00+05:30",
      endTime: "2026-12-18T22:00:00+05:30",
      status: "UPCOMING",
      rules: "Max 5 members",
      registrationLink: "https://caduceus.example/register",
      posterUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      isFeatured: true,
    })
  );
  await assertSucceeds(studentDb.collection("events").get());
  await assertFails(studentDb.collection("events").doc("ev_2").set({ title: "Hack" }));
});
