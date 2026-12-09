const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_navin";
const ADMIN_EMAIL = "navinbhaichaudhary108@gmail.com";
const ALICE_UID = "alice_member";
const BOB_UID = "bob_member";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("family_members").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("family_profiles").get()
  );
  await assertFails(
    unauthDb.collection("app_releases").where("releaseStatus", "==", "PUBLISHED").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("family_members").doc("m1").set({
      fullName: "Hacker",
      branchName: "Main",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      approvalStatus: "APPROVED",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile: owner create, partial update, cross-user denial & ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "NAVINBHAI KANABHAI CHAUDHARY",
      email: "navin@example.com",
      preferredLanguage: "gu",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: pastTime(1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastTime(500),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTime(500),
    })
  );
});

test("Family members: extended profile create, update, list, PII isolation & timestamp checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(15000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_1").set({
      fullName: "NAVINBHAI KANABHAI CHAUDHARY",
      gujaratiName: "નવીનભાઈ કાનાભાઈ ચૌધરી",
      nickname: "નવીન",
      fatherName: "કાનાભાઈ",
      motherName: "ગંગાબેન",
      branchName: "મુખ્ય શાખા",
      generation: 2,
      gender: "MALE",
      birthDate: "1985-05-14",
      deathDate: "",
      maritalStatus: "MARRIED",
      bloodGroup: "B+",
      phone: "+91 9876543210",
      whatsappNumber: "+91 9876543210",
      email: "navin@example.com",
      village: "Bagla",
      city: "Palanpur",
      taluka: "Palanpur",
      district: "Banaskantha",
      state: "Gujarat",
      country: "India",
      pinCode: "385001",
      currentLocation: "Palanpur, Gujarat",
      address: "Banaskantha, Gujarat",
      permanentAddress: "Village Bagla, Banaskantha",
      currentAddress: "Palanpur, Gujarat",
      education: "B.Com",
      profession: "Business",
      businessName: "Chaudhary Traders",
      instagramId: "@navin_bagla",
      profilePhotoUri: "content://media/picker/0/101",
      galleryUris: ["content://media/picker/0/101", "content://media/picker/0/102"],
      contributions: "Digital Family Archive Coordinator",
      memberRole: "SUPER_ADMIN",
      hideSensitiveDates: false,
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").get()
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_1").update({
      city: "Ahmedabad",
      bloodGroup: "O+",
      deathDate: "",
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_1").update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_future").set({
      fullName: "Future Member",
      branchName: "Main",
      generation: 1,
      gender: "MALE",
      bloodGroup: "A+",
      approvalStatus: "APPROVED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_extra").set({
      id: "mem_extra",
      fullName: "Extra ID",
      branchName: "Main",
      generation: 1,
      gender: "MALE",
      bloodGroup: "A+",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // PII isolation: Bob cannot read or write Alice's family members
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("family_members").doc("mem_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("family_members").get()
  );
});

test("Family profiles & activity logs: owner CRUD succeeds, logs are append-only, cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_profiles").doc("fp_1").set({
      familyName: "Bagla Parivar Main Heritage",
      gujaratiFamilyName: "બગલા પરિવાર મુખ્ય વારસો",
      mainVillage: "Palanpur",
      currentLocation: "Banaskantha, Gujarat",
      introduction: "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
      history: "Five generations of unity and service.",
      achievements: "Education and community upliftment.",
      contactInfo: "+91 9876543210",
      branchDetails: "Main Heritage Branch",
      galleryUris: ["content://media/picker/0/201"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_profiles").doc("fp_1").update({
      currentLocation: "Ahmedabad, Gujarat",
      updatedAt: pastTime(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").set({
      action: "MEMBER_SAVED",
      summary: "Added NAVINBHAI KANABHAI CHAUDHARY",
      actorName: "Admin",
      actorRole: "SUPER_ADMIN",
      createdAt: created,
    })
  );

  // Activity logs are immutable (cannot update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").update({
      summary: "Tampered log",
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("family_profiles").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("activity_logs").get()
  );
});

test("Family events & gallery: owner CRUD succeeds, cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_events").doc("evt_1").set({
      title: "Annual Sneh Milan",
      gujaratiTitle: "વાર્ષિક સ્નેહ મિલન",
      category: "EVENT",
      eventDate: "2026-12-25",
      location: "Palanpur Hall",
      description: "Bagla Parivar annual gathering",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery_items").doc("gal_1").set({
      title: "Diwali 2026 Family Photo",
      albumName: "Diwali",
      photoUri: "content://media/picker/0/123",
      capturedDate: "2026-11-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_events").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery_items").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("family_events").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gallery_items").get()
  );
});

test("APK releases & builds: verified admin CRUD, member published-only query, email spoof blocked", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const memberDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    adminDb.collection("app_releases").doc("rel_110").set({
      versionName: "1.1.0",
      versionCode: 3,
      buildNumber: 3,
      buildType: "RELEASE",
      apkUrl: "https://github.com/baglaparivar/android/releases/download/v1.1.0/bagla-parivar-v1.1.0.apk",
      apkSizeMb: 15.1,
      sha256Checksum: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
      releaseNotes: "SARTHI AI અપગ્રેડ, વંશવૃક્ષ અને સભ્ય/પરિવાર પ્રોફાઇલ સિસ્ટમ.",
      releaseStatus: "PUBLISHED",
      latestRelease: true,
      minimumSupportedVersionCode: 1,
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
      publishedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_releases").doc("rel_draft").set({
      versionName: "1.2.0-beta",
      versionCode: 4,
      buildNumber: 4,
      buildType: "DEBUG",
      apkUrl: "https://github.com/baglaparivar/android/releases/download/v1.2.0-beta/app-debug.apk",
      apkSizeMb: 15.2,
      sha256Checksum: "",
      releaseNotes: "Internal testing build",
      releaseStatus: "DRAFT",
      latestRelease: false,
      minimumSupportedVersionCode: 1,
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_builds").doc("build_1").set({
      versionName: "1.1.0",
      versionCode: 3,
      buildType: "RELEASE",
      buildStatus: "SUCCESS",
      logSummary: "Gradle assembleRelease succeeded via GitHub Actions.",
      artifactUrl: "https://github.com/baglaparivar/android/releases/download/v1.1.0/bagla-parivar-v1.1.0.apk",
      sha256Checksum: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
      triggeredBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(adminDb.collection("app_releases").get());
  await assertSucceeds(adminDb.collection("app_builds").get());

  await assertSucceeds(
    memberDb.collection("app_releases").where("releaseStatus", "==", "PUBLISHED").get()
  );

  await assertFails(memberDb.collection("app_releases").get());
  await assertFails(memberDb.collection("app_releases").doc("rel_draft").get());
  await assertFails(
    memberDb.collection("app_releases").doc("rel_110").update({
      releaseStatus: "ARCHIVED",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(memberDb.collection("app_builds").get());

  await assertFails(spoofAdminDb.collection("app_releases").get());
  await assertFails(
    spoofAdminDb.collection("app_releases").doc("rel_spoof").set({
      versionName: "9.9.9",
      versionCode: 99,
      buildNumber: 99,
      buildType: "RELEASE",
      apkUrl: "https://evil.example/app.apk",
      apkSizeMb: 10.0,
      sha256Checksum: "",
      releaseNotes: "Spoof",
      releaseStatus: "PUBLISHED",
      latestRelease: true,
      minimumSupportedVersionCode: 1,
      createdBy: "spoof_uid",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Ecosystem modules: Business Hub, Community Records, RSVP, and STRICT owner-only Health Vault & Vyavahar Diary", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastTime(10000);

  // Business Hub CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("businesses").doc("biz_1").set({
      businessName: "Bagla Agro Kendra",
      ownerName: "Navinbhai",
      category: "Agriculture",
      phone: "+919876543210",
      whatsappNumber: "+919876543210",
      city: "Palanpur",
      familyDiscount: "10% Family Discount",
      verified: true,
      recommendations: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("businesses").get());

  // Community Record (Family Pride / Ride Share / SOS)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("community_records").doc("com_1").set({
      moduleType: "RIDE_SHARE",
      category: "Junagadh",
      title: "Ranesari -> Junagadh",
      gujaratiTitle: "રાણેસરી → જૂનાગઢ",
      amountOrSeats: "3 Seats",
      publicContact: "+919876543210",
      status: "ACTIVE",
      verified: true,
      consentGiven: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("community_records").get());

  // Event RSVP update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_events").doc("evt_rsvp").set({
      title: "Wedding Celebration",
      category: "WEDDING",
      eventDate: "2026-12-28",
      rsvpYes: 1,
      rsvpNo: 0,
      rsvpMaybe: 0,
      myRsvp: "YES",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_events").doc("evt_rsvp").update({
      rsvpYes: 0,
      rsvpMaybe: 1,
      myRsvp: "MAYBE",
      updatedAt: pastTime(1000),
    })
  );

  // STRICT OWNER-ONLY Private Health Vault (even Bootstrapped Admin MUST be denied!)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_records").doc("hr_1").set({
      memberName: "Alice",
      recordType: "REPORT",
      title: "Blood Checkup Report",
      bloodGroup: "O+",
      notes: "Private report",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("health_records").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("health_records").get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("health_records").doc("hr_1").get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("health_records").get());

  // STRICT OWNER-ONLY Private Vyavahar Diary (even Bootstrapped Admin MUST be denied!)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vyavahar_entries").doc("vy_1").set({
      eventName: "Rameshbhai Son Wedding",
      personName: "Rameshbhai",
      entryDate: "2026-12-01",
      amount: 1100,
      transactionType: "GIVEN",
      notes: "Wedding gift",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("vyavahar_entries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vyavahar_entries").get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("vyavahar_entries").doc("vy_1").get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("vyavahar_entries").get());
});

