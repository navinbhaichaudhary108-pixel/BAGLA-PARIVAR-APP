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

test("Shared Family Space: atomic WriteBatch creation, zero-enumeration invite codes, valid join, cross-member sync & outsider denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_outsider").firestore();
  const created = pastTime(10000);
  const familyId = "fam_bagla_01";
  const joinCode = "BGL2026A";

  // Seed user profiles for Alice and Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Bagla",
      preferredLanguage: "gu",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Bagla",
      preferredLanguage: "gu",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice atomically creates FamilySpace + SUPER_ADMIN access + JoinCode + activeFamilyId in one WriteBatch
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("families").doc(familyId), {
    familyName: "Bagla Parivar",
    gujaratiFamilyName: "બગલા પરિવાર",
    joinCode,
    createdBy: ALICE_UID,
    village: "Bagla",
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(
    aliceDb.collection("families").doc(familyId).collection("members_access").doc(ALICE_UID),
    {
      uid: ALICE_UID,
      displayName: "Alice Bagla",
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    }
  );
  createBatch.set(aliceDb.collection("family_join_codes").doc(joinCode), {
    familyId,
    familyName: "Bagla Parivar",
    gujaratiFamilyName: "બગલા પરિવાર",
    createdBy: ALICE_UID,
    active: true,
    createdAt: created,
    updatedAt: created,
  });
  createBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    activeFamilyId: familyId,
    updatedAt: pastTime(2000),
  });
  await assertSucceeds(createBatch.commit());

  // Zero enumeration: listing /families or /family_join_codes MUST FAIL
  await assertFails(bobDb.collection("families").get());
  await assertFails(bobDb.collection("family_join_codes").get());

  // Exact invite code lookup succeeds
  await assertSucceeds(bobDb.collection("family_join_codes").doc(joinCode).get());

  // Wrong invite code join MUST FAIL
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Bagla",
      email: "bob@example.com",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      joinCode: "WRONGCODE",
      joinedAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );

  // Self-escalation to ADMIN on join MUST FAIL even with valid code
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Bagla",
      email: "bob@example.com",
      role: "ADMIN",
      status: "APPROVED",
      joinCode,
      joinedAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );

  // Legitimate join with valid joinCode & FAMILY_MEMBER role succeeds
  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Bagla",
      email: "bob@example.com",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      joinCode,
      joinedAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );

  // Cross-member real-time sync: Alice writes a family member -> Bob reads & updates it -> Outsider Charlie DENIED
  await assertSucceeds(
    aliceDb.collection("families").doc(familyId).collection("family_members").doc("m_shared_1").set({
      fullName: "Kanabhai Chaudhary",
      gujaratiName: "કાનાભાઈ ચૌધરી",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("family_members").get()
  );
  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("family_members").doc("m_shared_1").update({
      city: "Palanpur",
      updatedAt: pastTime(500),
    })
  );

  // Outsider Charlie CANNOT read or write ANY shared family data
  await assertFails(charlieDb.collection("families").doc(familyId).get());
  await assertFails(charlieDb.collection("families").doc(familyId).collection("family_members").get());
  await assertFails(charlieDb.collection("families").doc(familyId).collection("businesses").get());
});

test("Shared Family RBAC: READ_ONLY blocked from writes, non-admin approvalStatus lock, concurrent rsvpByUser, synced prefs & private vault isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);
  const familyId = "fam_rbac_01";
  const joinCode = "BGLRBAC1";

  // Bootstrap family + Alice SUPER_ADMIN + Bob FAMILY_MEMBER
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "gu",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).set({
      familyName: "Bagla Parivar",
      joinCode,
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "SUPER_ADMIN",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("family_members").doc("m_1").set({
      fullName: "Member One",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "A+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "PENDING",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("family_events").doc("e_1").set({
      title: "Sneh Milan",
      category: "EVENT",
      eventDate: "2026-12-25",
      rsvpYes: 0,
      rsvpNo: 0,
      rsvpMaybe: 0,
      myRsvp: "",
      rsvpByUser: {},
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("health_records").doc("hr_priv").set({
      title: "Alice Private ECG",
      recordType: "REPORT",
      createdAt: created,
      updatedAt: created,
    });
  });

  // Non-admin Bob CANNOT tamper with approvalStatus or memberRole or delete family_members
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("family_members").doc("m_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("family_members").doc("m_1").update({
      memberRole: "ADMIN",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("family_members").doc("m_1").delete()
  );

  // Admin Alice CAN approve the member
  await assertSucceeds(
    aliceDb.collection("families").doc(familyId).collection("family_members").doc("m_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // Concurrent per-user RSVP map update by Bob succeeds
  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("family_events").doc("e_1").update({
      rsvpYes: 1,
      myRsvp: "YES",
      rsvpByUser: { [BOB_UID]: "YES" },
      updatedAt: pastTime(400),
    })
  );

  // Admin Alice demotes Bob to READ_ONLY_MEMBER -> Bob can still read, but CANNOT write!
  await assertSucceeds(
    aliceDb.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).update({
      role: "READ_ONLY_MEMBER",
      status: "APPROVED",
      updatedAt: pastTime(300),
    })
  );
  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("family_members").get()
  );
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("family_members").doc("m_1").update({
      city: "Surat",
      updatedAt: pastTime(200),
    })
  );

  // Cloud-synced UserProfile preferences validate bounds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fontScale: 1.2,
      festivalTheme: "DIWALI",
      lowDataMode: true,
      morningReminders: false,
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fontScale: 5.0,
      updatedAt: pastTime(100),
    })
  );

  // Even members of the SAME Shared Family CANNOT read Alice's Private Health Vault!
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("health_records").doc("hr_priv").get()
  );
});

test("Hardened Shared Family Rules: deactivated invite code blocked, regular ADMIN cannot escalate to SUPER_ADMIN, non-admin cannot spoof memberRole", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_member";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const daveUid = "dave_joiner";
  const daveDb = testEnv.authenticatedContext(daveUid).firestore();
  const created = pastTime(10000);
  const familyId = "fam_hardened_01";
  const joinCode = "BGLHARD1";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc(familyId).set({
      familyName: "Bagla Hardened",
      joinCode,
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("family_join_codes").doc(joinCode).set({
      familyId,
      familyName: "Bagla Hardened",
      createdBy: ALICE_UID,
      active: false, // Deactivated invite code!
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Super",
      role: "SUPER_ADMIN",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Admin",
      role: "ADMIN",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    });
    await db.collection("families").doc(familyId).collection("members_access").doc(charlieUid).set({
      uid: charlieUid,
      displayName: "Charlie Member",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      joinCode,
      joinedAt: created,
      updatedAt: created,
    });
  });

  // 1. Deactivated join code MUST fail even if joinCode string matches family doc
  await assertFails(
    daveDb.collection("families").doc(familyId).collection("members_access").doc(daveUid).set({
      uid: daveUid,
      displayName: "Dave",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      joinCode,
      joinedAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // 2. Regular ADMIN (Bob) CANNOT promote Charlie to SUPER_ADMIN
  await assertFails(
    bobDb.collection("families").doc(familyId).collection("members_access").doc(charlieUid).update({
      role: "SUPER_ADMIN",
      updatedAt: pastTime(400),
    })
  );
  // Regular ADMIN (Bob) CAN promote Charlie to BRANCH_ADMIN
  await assertSucceeds(
    bobDb.collection("families").doc(familyId).collection("members_access").doc(charlieUid).update({
      role: "BRANCH_ADMIN",
      updatedAt: pastTime(350),
    })
  );
  // Demote Charlie back to FAMILY_MEMBER for check #3
  await assertSucceeds(
    aliceDb.collection("families").doc(familyId).collection("members_access").doc(charlieUid).update({
      role: "FAMILY_MEMBER",
      updatedAt: pastTime(300),
    })
  );

  // 3. Non-admin Charlie CANNOT spoof memberRole: "SUPER_ADMIN" when creating a family_member doc
  await assertFails(
    charlieDb.collection("families").doc(familyId).collection("family_members").doc("m_spoof").set({
      fullName: "Spoofed Elder",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "SUPER_ADMIN",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Non-admin Charlie CAN create a normal FAMILY_MEMBER doc
  await assertSucceeds(
    charlieDb.collection("families").doc(familyId).collection("family_members").doc("m_valid").set({
      fullName: "Valid Family Member",
      branchName: "મુખ્ય શાખા",
      generation: 2,
      gender: "MALE",
      bloodGroup: "B+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Global Bagla Parivar Shared Database: Admin Approval gate, safe pending registration, Owner/Admin-only deletes, createdBy immutability & unauthenticated denial", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const created = pastTime(5000);

  // 1. Unauthenticated access is strictly denied on all global collections
  await assertFails(anonDb.collection("families").doc(globalId).collection("members").get());
  await assertFails(anonDb.collection("families").doc(globalId).collection("events").get());
  await assertFails(anonDb.collection("families").doc(globalId).collection("businesses").get());
  await assertFails(anonDb.collection("families").doc(globalId).collection("bulletins").get());
  await assertFails(anonDb.collection("families").doc(globalId).collection("gallery_items").get());
  await assertFails(anonDb.collection("families").doc(globalId).collection("releases").where("releaseStatus", "==", "PUBLISHED").get());

  // 2. Global space doc creation + Bootstrapped Admin auto-approves as SUPER_ADMIN
  await assertSucceeds(
    adminDb.collection("families").doc(globalId).set({
      familyName: "Global Bagla Parivar",
      gujaratiFamilyName: "ગ્લોબલ બગલા પરિવાર",
      joinCode: "GLOBAL",
      createdBy: ADMIN_UID,
      village: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("families").doc(globalId).collection("members_access").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      displayName: "Navin Admin",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      status: "APPROVED",
      isApproved: true,
      joinCode: "GLOBAL",
      joinedAt: created,
      updatedAt: created,
    })
  );

  // 3. New non-admin user Alice CANNOT self-approve or self-promote to ADMIN/SUPER_ADMIN
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Bagla",
      email: "alice@example.com",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinCode: "GLOBAL",
      joinedAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Bagla",
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      status: "APPROVED",
      isApproved: true,
      joinCode: "GLOBAL",
      joinedAt: created,
      updatedAt: created,
    })
  );

  // Alice CAN register as PENDING (isApproved: false)
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Bagla",
      email: "alice@example.com",
      role: "FAMILY_MEMBER",
      status: "PENDING",
      isApproved: false,
      joinCode: "GLOBAL",
      joinedAt: created,
      updatedAt: created,
    })
  );

  // 4. While PENDING, Alice CANNOT list global collections or write events/businesses,
  //    but CAN submit her initial PENDING registration profile with createdBy == ALICE_UID
  await assertFails(aliceDb.collection("families").doc(globalId).collection("members").get());
  await assertFails(aliceDb.collection("families").doc(globalId).collection("events").get());
  await assertFails(aliceDb.collection("families").doc(globalId).collection("businesses").get());
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("events").doc("evt_pending").set({
      title: "Unauthorized Event",
      category: "GATHERING",
      eventDate: "2026-11-15",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Pending user cannot submit pre-APPROVED profile
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_alice_reg_bad").set({
      fullName: "Alice Bagla",
      branchName: "મુખ્ય શાખા",
      generation: 3,
      gender: "FEMALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Pending user CAN submit PENDING registration profile & read back their own doc
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_alice_reg").set({
      fullName: "Alice Bagla",
      branchName: "મુખ્ય શાખા",
      generation: 3,
      gender: "FEMALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "PENDING",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_alice_reg").get()
  );

  // Alice cannot self-approve via members_access update
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).update({
      status: "APPROVED",
      isApproved: true,
      updatedAt: pastTime(3000),
    })
  );

  // 5. Verified Admin approves Alice and Bob -> unlocks full global access
  await assertSucceeds(
    adminDb.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).update({
      status: "APPROVED",
      isApproved: true,
      updatedAt: pastTime(3000),
    })
  );
  await assertSucceeds(
    bobDb.collection("families").doc(globalId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Bagla",
      email: "bob@example.com",
      role: "FAMILY_MEMBER",
      status: "PENDING",
      isApproved: false,
      joinCode: "GLOBAL",
      joinedAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("families").doc(globalId).collection("members_access").doc(BOB_UID).update({
      status: "APPROVED",
      isApproved: true,
      updatedAt: pastTime(3000),
    })
  );

  // 6. Approved Alice creates records stamped with createdBy: ALICE_UID
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_1").set({
      fullName: "Rameshbhai Bagla",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Forging another user's UID in createdBy MUST FAIL
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_forged").set({
      fullName: "Forged Creator",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdBy: BOB_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("events").doc("evt_1").set({
      title: "Snehmilan 2026",
      category: "GATHERING",
      eventDate: "2026-11-15",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("businesses").doc("biz_1").set({
      businessName: "Bagla Agro",
      category: "Farming",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("bulletins").doc("bul_1").set({
      moduleType: "HERITAGE_STORY",
      title: "Parivar Itihas",
      status: "ACTIVE",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("gallery_items").doc("gal_1").set({
      title: "Parivar Photo",
      albumName: "Snehmilan",
      photoUri: "content://media/picker/0/101",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 7. Approved Bob reads & collaborates on updates, CANNOT tamper createdBy, and CANNOT delete Alice's records!
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("members").get());
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("events").get());
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("businesses").get());
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("bulletins").get());
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("gallery_items").get());

  await assertSucceeds(
    bobDb.collection("families").doc(globalId).collection("members").doc("mem_1").update({
      city: "Ahmedabad",
      updatedAt: pastTime(2000),
    })
  );
  // Tampering with createdBy on update MUST FAIL
  await assertFails(
    bobDb.collection("families").doc(globalId).collection("members").doc("mem_1").update({
      createdBy: BOB_UID,
      updatedAt: pastTime(1500),
    })
  );

  // Regular approved member Bob CANNOT delete Alice's records across any shared collection
  await assertFails(bobDb.collection("families").doc(globalId).collection("members").doc("mem_1").delete());
  await assertFails(bobDb.collection("families").doc(globalId).collection("events").doc("evt_1").delete());
  await assertFails(bobDb.collection("families").doc(globalId).collection("businesses").doc("biz_1").delete());
  await assertFails(bobDb.collection("families").doc(globalId).collection("bulletins").doc("bul_1").delete());
  await assertFails(bobDb.collection("families").doc(globalId).collection("gallery_items").doc("gal_1").delete());

  // 8. Creator (Alice) CAN delete her own records, and Admin CAN delete any record
  await assertSucceeds(aliceDb.collection("families").doc(globalId).collection("events").doc("evt_1").delete());
  await assertSucceeds(aliceDb.collection("families").doc(globalId).collection("gallery_items").doc("gal_1").delete());
  await assertSucceeds(adminDb.collection("families").doc(globalId).collection("members").doc("mem_1").delete());
  await assertSucceeds(adminDb.collection("families").doc(globalId).collection("businesses").doc("biz_1").delete());
  await assertSucceeds(adminDb.collection("families").doc(globalId).collection("bulletins").doc("bul_1").delete());

  // 9. Releases under families/bagla_parivar_global/releases: only admin can publish; signed-in member can read PUBLISHED
  const releasePayload = {
    versionName: "1.3.0",
    versionCode: 4,
    buildNumber: 4,
    buildType: "RELEASE",
    apkUrl: "https://example.com/bagla-1.3.0.apk",
    apkSizeMb: 28.5,
    sha256Checksum: "abc123",
    releaseNotes: "Global live sync release",
    releaseStatus: "PUBLISHED",
    latestRelease: true,
    minimumSupportedVersionCode: 1,
    createdBy: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  };
  await assertFails(
    bobDb.collection("families").doc(globalId).collection("releases").doc("rel_1").set({
      ...releasePayload,
      createdBy: BOB_UID,
    })
  );
  await assertSucceeds(
    adminDb.collection("families").doc(globalId).collection("releases").doc("rel_1").set(releasePayload)
  );
  await assertSucceeds(
    bobDb.collection("families").doc(globalId).collection("releases").where("releaseStatus", "==", "PUBLISHED").get()
  );
});

test("BAGLA PARIVAR Family ID & Member ID System: immutable IDs, legacy preservation, family transfer allowed, and backend-only counter/registry locks", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastTime(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("family_profiles").doc("fp_0001").set({
      familyCode: "BF-0001",
      familyName: "Govdabhai Branch",
      gujaratiFamilyName: "ગોવદાભાઈ શાખા",
      mainVillage: "Ranesari",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_nk_1").set({
      memberCode: "BF-2026-NK-0001",
      familyCode: "BF-0001",
      fullName: "Navin Kana Chaudhary",
      gujaratiName: "નવીન કાના ચૌધરી",
      branchName: "ગોવદાભાઈ શાખા",
      generation: 3,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_legacy_1").set({
      memberCode: "B-1508-NK-001",
      familyCode: "BF-0001",
      fullName: "Legacy Member",
      branchName: "મુખ્ય શાખા",
      generation: 2,
      gender: "MALE",
      bloodGroup: "A+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rename, deathDate, and Family Transfer (BF-0001 -> BF-0002) SUCCEED when memberCode is UNCHANGED
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_nk_1").update({
      fullName: "Navinbhai Kanabhai Chaudhary",
      familyCode: "BF-0002",
      deathDate: "",
      memberCode: "BF-2026-NK-0001",
      updatedAt: pastTime(2000),
    })
  );

  // Mutating an existing permanent memberCode MUST FAIL (even for Super Admin)
  await assertFails(
    adminDb.collection("families").doc(globalId).collection("members").doc("mem_nk_1").update({
      memberCode: "BF-2026-NK-9999",
      updatedAt: pastTime(1500),
    })
  );
  await assertFails(
    adminDb.collection("families").doc(globalId).collection("members").doc("mem_legacy_1").update({
      memberCode: "BF-2026-LM-0002",
      updatedAt: pastTime(1500),
    })
  );

  // Mutating an existing permanent familyCode on family_profiles MUST FAIL (even for Super Admin)
  await assertFails(
    adminDb.collection("families").doc(globalId).collection("family_profiles").doc("fp_0001").update({
      familyCode: "BF-0099",
      updatedAt: pastTime(1500),
    })
  );

  // Reject malformed memberCode
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_bad").set({
      memberCode: "BAD-ID-123",
      fullName: "Bad ID Member",
      branchName: "મુખ્ય શાખા",
      generation: 1,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Seed backend-managed ID registries & counters and verify strict lockouts
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("id_counters").doc("families").set({ current: 1 });
    await db.collection("id_registry_families").doc("BF-0001").set({ familyIdCode: "BF-0001", status: "ACTIVE" });
    await db.collection("id_registry_members").doc("BF-2026-NK-0001").set({ memberIdCode: "BF-2026-NK-0001", status: "ACTIVE" });
    await db.collection("id_generation_history").doc("h1").set({ type: "FAMILY", allocatedId: "BF-0001" });
    await db.collection("id_idempotency_keys").doc("req_1").set({ allocatedId: "BF-0001" });
  });

  // Regular users CANNOT read or write counters, registries, history, or idempotency keys
  await assertFails(aliceDb.collection("id_counters").doc("families").get());
  await assertFails(aliceDb.collection("id_registry_families").get());
  await assertFails(aliceDb.collection("id_registry_members").get());
  await assertFails(aliceDb.collection("id_generation_history").get());
  await assertFails(aliceDb.collection("id_idempotency_keys").doc("req_1").get());

  // Bootstrapped Admin CAN read counters, registries, and history — but CANNOT write/tamper/delete directly
  await assertSucceeds(adminDb.collection("id_counters").doc("families").get());
  await assertSucceeds(adminDb.collection("id_registry_families").get());
  await assertSucceeds(adminDb.collection("id_registry_members").get());
  await assertSucceeds(adminDb.collection("id_generation_history").get());

  await assertFails(adminDb.collection("id_counters").doc("families").update({ current: 0 }));
  await assertFails(adminDb.collection("id_registry_families").doc("BF-0001").delete());
  await assertFails(adminDb.collection("id_registry_members").doc("BF-2026-NK-0001").delete());
  await assertFails(adminDb.collection("id_generation_history").doc("h1").delete());
  await assertFails(adminDb.collection("id_idempotency_keys").doc("req_1").get());
});

test("FamilyBusiness: editable subtitle, experienceYears, category tag & dynamic per-user rating updates succeed while invalid bounds fail", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
    await db.collection("families").doc(globalId).collection("members_access").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  const bizRef = aliceDb.collection("families").doc(globalId).collection("businesses").doc("biz_lic_1");

  // Create with all editable fields and initial dynamic rating map
  await assertSucceeds(
    bizRef.set({
      businessName: "Okhabhai LIC Office",
      subtitle: "નવીન ચૌધરી — LIC એડવાઇઝર & ફાઇનાન્સિયલ કન્સલ્ટન્ટ",
      ownerName: "નવીનભાઈ કાનાભાઈ ચૌધરી",
      category: "વીમા, ફાઇનાન્સ & બચત આયોજન (Insurance & Savings)",
      description: "LIC જીવન વીમો, ટર્મ પ્લાન અને બચત આયોજનની તમામ કામગીરી.",
      phone: "9825012345",
      whatsappNumber: "9825012345",
      address: "રાણેસરી, થરાદ (બનાસકાંઠા)",
      city: "થરાદ",
      mapsUrl: "https://www.google.com/maps/search/?api=1&query=24.391200,71.628400",
      openingHours: "સવારે ૯ થી રાત્રે ૮ | રવિવાર રજા",
      website: "bagla_uid:" + ALICE_UID,
      familyDiscount: "",
      logoUri: "",
      verified: true,
      experienceYears: 10,
      recommendations: 0,
      ratingSum: 0,
      ratingCount: 0,
      ratingsByUser: {},
      createdAt: created,
      updatedAt: created,
    })
  );

  // Edit all business card fields without overwriting ratings
  await assertSucceeds(
    bizRef.update({
      businessName: "Okhabhai LIC & Savings Office",
      subtitle: "ઓખાભાઈ — સિનિયર LIC એડવાઇઝર",
      experienceYears: 15,
      updatedAt: pastTime(3000),
    })
  );

  // Dynamic rating update by another approved member (Bob rates 5 stars)
  await assertSucceeds(
    bobDb.collection("families").doc(globalId).collection("businesses").doc("biz_lic_1").update({
      ratingsByUser: { [BOB_UID]: 5 },
      ratingCount: 1,
      ratingSum: 5,
      recommendations: 1,
      updatedAt: pastTime(2000),
    })
  );

  // Reject out-of-bounds experienceYears (> 100)
  await assertFails(
    bizRef.update({
      experienceYears: 150,
      updatedAt: pastTime(1000),
    })
  );

  // Reject negative ratingSum
  await assertFails(
    bizRef.update({
      ratingSum: -5,
      updatedAt: pastTime(1000),
    })
  );
});

test("3-Level FamilyProfile Hierarchy & Unlinked Village Branch Discovery: valid writes succeed, invalid enum rejected", async () => {
  const globalId = "bagla_parivar_global";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "ADMIN",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(8000);
  const profilesCol = aliceDb.collection("families").doc(globalId).collection("family_profiles");

  // Level 2 Main Branch Profile (ગોવદાભાઈ શાખા)
  await assertSucceeds(
    profilesCol.doc("fp_main_govda").set({
      familyCode: "BF-0010",
      familyName: "Govdabhai Branch",
      gujaratiFamilyName: "ગોવદાભાઈ શાખા",
      mainVillage: "રાણેસરી",
      profileLevel: "MAIN_BRANCH",
      mainBranchName: "ગોવદાભાઈ શાખા",
      linkStatus: "LINKED",
      parentAncestorMemberId: "mem_govda",
      parentAncestorName: "સ્વ. ગોવદાભાઈ",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Level 3 Independent Sub-Family Profile under Main Branch (જગશીભાઈ ગોવદાભાઈ પરિવાર)
  await assertSucceeds(
    profilesCol.doc("fp_sub_jagshi").set({
      familyCode: "BF-0011",
      subFamilyCode: "BF-0010-01",
      familyName: "Jagshibhai Govdabhai Family",
      gujaratiFamilyName: "જગશીભાઈ ગોવદાભાઈ પરિવાર",
      mainVillage: "રાણેસરી",
      profileLevel: "SUB_FAMILY",
      mainBranchName: "ગોવદાભાઈ શાખા",
      parentProfileId: "fp_main_govda",
      linkStatus: "LINKED",
      parentAncestorMemberId: "mem_govda",
      parentAncestorName: "સ્વ. ગોવદાભાઈ",
      headMemberId: "mem_jagshi",
      headMemberName: "જગશીભાઈ",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unlinked Village Branch (દૈયપ) with oral history clues
  await assertSucceeds(
    profilesCol.doc("fp_unlinked_daiyap").set({
      familyCode: "BF-0012",
      familyName: "Daiyap Bagla Branch",
      gujaratiFamilyName: "દૈયપ બગલા શાખા",
      mainVillage: "દૈયપ",
      profileLevel: "MAIN_BRANCH",
      mainBranchName: "દૈયપ બગલા શાખા",
      linkStatus: "UNLINKED_UNKNOWN_ANCESTOR",
      ancestorClues: "વડીલો મુજબ ૩ પેઢી પહેલા રાણેસરીથી દૈયપ સ્થળાંતર થયેલ.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin links the Unlinked Village Branch to an existing ancestor later without changing familyCode
  await assertSucceeds(
    profilesCol.doc("fp_unlinked_daiyap").update({
      linkStatus: "LINKED",
      parentAncestorMemberId: "mem_govda",
      parentAncestorName: "સ્વ. ગોવદાભાઈ",
      mainBranchName: "ગોવદાભાઈ શાખા",
      subFamilyCode: "BF-0010-02",
      updatedAt: pastTime(2000),
    })
  );

  // Reject invalid linkStatus enum
  await assertFails(
    profilesCol.doc("fp_invalid_status").set({
      familyName: "Bad Status Branch",
      linkStatus: "RANDOM_STATUS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid profileLevel enum
  await assertFails(
    profilesCol.doc("fp_invalid_level").set({
      familyName: "Bad Level Branch",
      profileLevel: "UNKNOWN_LEVEL",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Final ID System (BF-0001 & BPM-YYYY-ABC-0001) on Spark Plan: valid formats, legacy preservation, immutability, and Spark-safe atomic transaction rules", async () => {
  const globalId = "bagla_parivar_global";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Admin",
      role: "ADMIN",
      status: "APPROVED",
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(8000);
  const membersCol = aliceDb.collection("families").doc(globalId).collection("members");

  const baseMember = {
    fullName: "Navin Kana Patel",
    gujaratiName: "નવીન કાના પટેલ",
    branchName: "મુખ્ય શાખા",
    generation: 3,
    gender: "MALE",
    bloodGroup: "O+",
    approvalStatus: "APPROVED",
    createdAt: created,
    updatedAt: created,
  };

  // 1. Final BPM-YYYY-ABC-0001 format succeeds
  await assertSucceeds(
    membersCol.doc("mem_bpm_1").set({
      ...baseMember,
      familyCode: "BF-0001",
      memberCode: "BPM-2026-NKP-0001",
    })
  );

  // 2. Preserved legacy BF-YYYY-XX-NNNN, BPM-YY-ABC-NNNN, and B-DDMM-XX-NNN formats still succeed,
  // and upgrading BPM-26-GLP-0006 -> BPM-2026-GLP-0006 succeeds while tampering fails
  await assertSucceeds(
    membersCol.doc("mem_legacy_bf").set({
      ...baseMember,
      familyCode: "BF-0001",
      memberCode: "BF-2026-NK-0001",
    })
  );
  await assertSucceeds(
    membersCol.doc("mem_legacy_b").set({
      ...baseMember,
      familyCode: "BF-0001",
      memberCode: "B-1508-NK-001",
    })
  );
  await assertSucceeds(
    membersCol.doc("mem_legacy_bpm2").set({
      ...baseMember,
      familyCode: "BF-0001",
      memberCode: "BPM-26-GLP-0006",
    })
  );
  await assertSucceeds(
    membersCol.doc("mem_legacy_bpm2").update({
      memberCode: "BPM-2026-GLP-0006",
      updatedAt: pastTime(2000),
    })
  );

  // 3. Invalid Member ID format rejected (e.g. only 2 letters in BPM or bad prefix)
  await assertFails(
    membersCol.doc("mem_invalid_code").set({
      ...baseMember,
      familyCode: "BF-0001",
      memberCode: "BPM-2026-NK-0001",
    })
  );

  // 4. Member ID is strictly immutable on update (even for Admin!)
  await assertFails(
    membersCol.doc("mem_bpm_1").update({
      memberCode: "BPM-2026-NKP-0002",
      updatedAt: pastTime(2000),
    })
  );

  // 5. Updating name & transferring familyCode while preserving memberCode succeeds
  await assertSucceeds(
    membersCol.doc("mem_bpm_1").update({
      fullName: "Prakashbhai Desai",
      familyCode: "BF-0002",
      updatedAt: pastTime(2000),
    })
  );

  // 6. Spark-Plan Direct Client Firestore Atomic Transaction rules under /families/{familyId}/*
  const rootDoc = aliceDb.collection("families").doc(globalId);

  // 6a. Counters: valid create & strictly monotonic increment SUCCEED; decrement/reset/delete FAIL
  await assertSucceeds(
    rootDoc.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 1,
      lastGeneratedId: "BF-0001",
      updatedAt: created,
    })
  );
  await assertSucceeds(
    rootDoc.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 2,
      lastGeneratedId: "BF-0002",
      updatedAt: pastTime(2000),
    })
  );
  await assertFails(
    rootDoc.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 1, // Decrement blocked!
      lastGeneratedId: "BF-0001",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    rootDoc.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 0, // Reset blocked!
      lastGeneratedId: "BF-0000",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(rootDoc.collection("id_counters").doc("families").delete());

  await assertSucceeds(
    rootDoc.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 1,
      lastGeneratedId: "BPM-2026-NKP-0001",
      updatedAt: created,
    })
  );
  await assertFails(rootDoc.collection("id_counters").doc("members_2026").delete());

  // 6b. Family & Member ID Registries: create-once + ACTIVE->DELETED transition SUCCEEDS; un-delete / tamper / delete FAIL
  await assertSucceeds(
    rootDoc.collection("id_registry_families").doc("BF-0001").set({
      familyCode: "BF-0001",
      serial: 1,
      familyDocId: "fp_1",
      familyName: "Bagla Family 1",
      status: "ACTIVE",
      createdByUid: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    rootDoc.collection("id_registry_families").doc("BF-0001").update({
      status: "DELETED",
      deletedByUid: ALICE_UID,
      updatedAt: pastTime(1500),
    })
  );
  await assertFails(
    rootDoc.collection("id_registry_families").doc("BF-0001").update({
      status: "ACTIVE", // Un-deleting blocked!
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(rootDoc.collection("id_registry_families").doc("BF-0001").delete());

  await assertSucceeds(
    rootDoc.collection("id_registry_members").doc("BPM-2026-NKP-0001").set({
      memberCode: "BPM-2026-NKP-0001",
      year: 2026,
      initials: "NKP",
      serial: 1,
      memberDocId: "mem_bpm_1",
      displayName: "Navin Kana Patel",
      status: "ACTIVE",
      createdByUid: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    rootDoc.collection("id_registry_members").doc("BPM-2026-NKP-0001").update({
      serial: 99, // Mutating serial blocked!
      status: "DELETED",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    rootDoc.collection("id_registry_members").doc("BPM-2026-NKP-0001").update({
      status: "DELETED",
      deletedByUid: ALICE_UID,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(rootDoc.collection("id_registry_members").doc("BPM-2026-NKP-0001").delete());

  // 6c. Serial locks, Idempotency keys, and Generation History: create SUCCEEDS; update & delete FAIL
  await assertSucceeds(
    rootDoc.collection("id_registry_member_serials").doc("2026_0001").set({
      year: 2026,
      serial: 1,
      memberCode: "BPM-2026-NKP-0001",
      createdByUid: ALICE_UID,
      createdAt: created,
    })
  );
  await assertFails(
    rootDoc.collection("id_registry_member_serials").doc("2026_0001").update({
      memberCode: "BPM-2026-XYZ-0001",
    })
  );
  await assertFails(rootDoc.collection("id_registry_member_serials").doc("2026_0001").delete());

  await assertSucceeds(
    rootDoc.collection("id_idempotency_keys").doc("mem_req_1").set({
      type: "MEMBER",
      allocatedId: "BPM-2026-NKP-0001",
      year: 2026,
      initials: "NKP",
      createdByUid: ALICE_UID,
      createdAt: created,
    })
  );
  await assertFails(rootDoc.collection("id_idempotency_keys").doc("mem_req_1").delete());
  await assertFails(rootDoc.collection("id_idempotency_keys").get()); // list blocked

  await assertSucceeds(
    rootDoc.collection("id_generation_history").doc("hist_1").set({
      type: "MEMBER",
      allocatedId: "BPM-2026-NKP-0001",
      year: 2026,
      serial: 1,
      entityDocId: "mem_bpm_1",
      displayName: "Navin Kana Patel",
      createdByUid: ALICE_UID,
      createdAt: created,
    })
  );
  await assertFails(
    rootDoc.collection("id_generation_history").doc("hist_1").update({
      displayName: "Tampered",
    })
  );
  await assertFails(rootDoc.collection("id_generation_history").doc("hist_1").delete());

  // 7. Legacy top-level /id_* collections remain locked against direct writes
  await assertFails(aliceDb.collection("id_counters").doc("families").set({ lastSerial: 1 }));
  await assertFails(aliceDb.collection("id_registry_member_serials").doc("2026_0001").set({ serial: 1 }));
});

test("Spark-Free Admin Member ID Counter Reset (Start from 0001): admin-only reset, epoch-scoped serial locks, and non-admin protection", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastTime(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  const aliceRoot = aliceDb.collection("families").doc(globalId);
  const adminRoot = adminDb.collection("families").doc(globalId);

  // 1. Admin can initialize a fresh members_2026 counter directly at 0 (resetEpoch: 1) when missing
  await assertSucceeds(
    adminRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 0,
      lastGeneratedId: "",
      resetEpoch: 1,
      resetByUid: ADMIN_UID,
      updatedAt: created,
    })
  );

  // 2. Normal member increments counter 0 -> 14 while preserving resetEpoch: 1
  await assertSucceeds(
    aliceRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 14,
      lastGeneratedId: "BPM-2026-NKP-0014",
      resetEpoch: 1,
      updatedAt: pastTime(6000),
    })
  );

  // 3. Normal member CANNOT reset counter to 0 or bump resetEpoch
  await assertFails(
    aliceRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 0,
      lastGeneratedId: "",
      resetEpoch: 2,
      resetByUid: ALICE_UID,
      updatedAt: pastTime(5000),
    })
  );

  // 4. Even Admin CANNOT reset the families counter to 0
  await assertSucceeds(
    adminRoot.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 3,
      lastGeneratedId: "BF-0003",
      updatedAt: pastTime(5500),
    })
  );
  await assertFails(
    adminRoot.collection("id_counters").doc("families").set({
      scope: "FAMILIES",
      lastSerial: 0,
      lastGeneratedId: "",
      resetEpoch: 1,
      resetByUid: ADMIN_UID,
      updatedAt: pastTime(5000),
    })
  );

  // 5. Seed a DELETED legacy member registry entry at resetEpoch 0 and verify un-delete without reset FAILS
  await assertSucceeds(
    aliceRoot.collection("id_registry_members").doc("BPM-2026-NKP-0001").set({
      memberCode: "BPM-2026-NKP-0001",
      year: 2026,
      initials: "NKP",
      serial: 1,
      memberDocId: "mem_old_1",
      displayName: "Old Member",
      status: "ACTIVE",
      resetEpoch: 1,
      createdByUid: ALICE_UID,
      createdAt: pastTime(7000),
      updatedAt: pastTime(7000),
    })
  );
  await assertSucceeds(
    aliceRoot.collection("id_registry_members").doc("BPM-2026-NKP-0001").update({
      status: "DELETED",
      deletedByUid: ALICE_UID,
      updatedAt: pastTime(6500),
    })
  );
  // Attempting to re-activate in the SAME epoch (without an Admin reset) MUST FAIL
  await assertFails(
    aliceRoot.collection("id_registry_members").doc("BPM-2026-NKP-0001").update({
      status: "ACTIVE",
      memberDocId: "mem_hijack",
      displayName: "Hijack",
      resetEpoch: 1,
      updatedAt: pastTime(6000),
    })
  );

  // 6. Admin performs atomic counter reset: 14 -> 0, resetEpoch 1 -> 2
  await assertSucceeds(
    adminRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 0,
      lastGeneratedId: "",
      resetEpoch: 2,
      resetByUid: ADMIN_UID,
      updatedAt: pastTime(4000),
    })
  );

  // 7. Post-reset sequential allocation (0 -> 1 -> 2) with resetEpoch: 2 SUCCEEDS
  await assertSucceeds(
    aliceRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 1,
      lastGeneratedId: "BPM-2026-NKP-0001",
      resetEpoch: 2,
      updatedAt: pastTime(3000),
    })
  );
  await assertSucceeds(
    aliceRoot.collection("id_registry_member_serials").doc("2026_r2_0001").set({
      year: 2026,
      serial: 1,
      memberCode: "BPM-2026-NKP-0001",
      resetEpoch: 2,
      createdByUid: ALICE_UID,
      createdAt: pastTime(3000),
    })
  );
  // Epoch-scoped serial lock remains strictly immutable and non-deletable
  await assertFails(
    aliceRoot.collection("id_registry_member_serials").doc("2026_r2_0001").delete()
  );
  // Re-allocating a previously DELETED memberCode AFTER Admin reset (with matching resetEpoch: 2) SUCCEEDS
  await assertSucceeds(
    aliceRoot.collection("id_registry_members").doc("BPM-2026-NKP-0001").update({
      status: "ACTIVE",
      memberDocId: "mem_fresh_1",
      displayName: "Fresh Member One",
      resetEpoch: 2,
      updatedAt: pastTime(3000),
    })
  );
  // Next sequential increment 1 -> 2 succeeds
  await assertSucceeds(
    aliceRoot.collection("id_counters").doc("members_2026").set({
      scope: "MEMBERS",
      year: 2026,
      lastSerial: 2,
      lastGeneratedId: "BPM-2026-RKC-0002",
      resetEpoch: 2,
      updatedAt: pastTime(2000),
    })
  );
});

test("AI Agent Smart Notes (/users/{uid}/notes): strict owner-only CRUD, allowlist, createdAt immutability & cross-user/admin denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastTime(8000);

  // 1. Unauthenticated read/write fails
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set({
      title: "Hack",
      content: "Hack",
      category: "PERSONAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Owner create succeeds (mirrors EcosystemRepository.buildSmartNoteFields)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      title: "પ્રસંગ ખરીદી યાદી",
      content: "કંકોત્રી અને પૂજા સામગ્રી લાવવી",
      category: "FAMILY",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 3. Owner list & partial update succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      content: "કંકોત્રી, પૂજા સામગ્રી અને મીઠાઈ",
      pinned: false,
      updatedAt: pastTime(1000),
    })
  );

  // 4. Reject createdAt tamper, invalid category, or extra ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad_cat").set({
      title: "Bad Category",
      content: "Test",
      category: "INVALID_CAT",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_extra").set({
      id: "note_extra",
      title: "Extra ID",
      content: "Test",
      category: "PERSONAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 5. Strict owner-only isolation: neither Bob nor Bootstrapped Admin can read or delete Alice's notes
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());

  // 6. Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());
});

test("Global AI settings (/app_config/ai_settings): admin writes, approved members read, unapproved/non-admin/ghost fields fail", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastTime(2000);

  // Seed Alice as APPROVED global family member; Bob remains unapproved
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("families").doc("bagla_parivar_global")
      .collection("members_access").doc(ALICE_UID)
      .set({
        uid: ALICE_UID,
        displayName: "Alice Approved",
        role: "FAMILY_MEMBER",
        status: "APPROVED",
        joinedAt: pastTime(20000),
        updatedAt: pastTime(20000),
      });
  });

  // Unauthenticated & non-admin cannot write
  await assertFails(
    unauthDb.collection("app_config").doc("ai_settings").set({
      geminiApiKey: "AIzaSyFakeKey1234567890",
      preferredModel: "gemini-2.5-flash",
      updatedBy: "anon",
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("ai_settings").set({
      geminiApiKey: "AIzaSyFakeKey1234567890",
      preferredModel: "gemini-2.5-flash",
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );

  // Admin write with ghost field or short key fails
  await assertFails(
    adminDb.collection("app_config").doc("ai_settings").set({
      geminiApiKey: "short",
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("ai_settings").set({
      geminiApiKey: "AIzaSyAdminKey1234567890",
      ghostField: true,
      updatedAt: now,
    })
  );

  // Admin valid write succeeds
  await assertSucceeds(
    adminDb.collection("app_config").doc("ai_settings").set({
      geminiApiKey: "AIzaSyAdminKey1234567890",
      preferredModel: "gemini-2.5-flash",
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  // Approved member can read exact document (get), cannot list collection
  await assertSucceeds(aliceDb.collection("app_config").doc("ai_settings").get());
  await assertFails(aliceDb.collection("app_config").get());

  // Unapproved & unauthenticated users cannot read
  await assertFails(bobDb.collection("app_config").doc("ai_settings").get());
  await assertFails(unauthDb.collection("app_config").doc("ai_settings").get());
});

test("Bal Gopal & bulletins under /families/{familyId}/bulletins allow any signed-in user to read/write while denying unauthenticated access", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastTime(5000);

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("families").doc(globalId).collection("bulletins").get());
  await assertFails(
    unauthDb.collection("families").doc(globalId).collection("bulletins").doc("bg_unauth").set({
      moduleType: "BAL_GOKUL",
      title: "Anon Post",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in user (even without members_access doc) can create & read BAL_GOKUL post
  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("bulletins").doc("bg_1").set({
      moduleType: "BAL_GOKUL",
      category: "ART",
      title: "Drawing Winner",
      gujaratiTitle: "ચિત્રકલા વિજેતા",
      subtitle: "Aarav (Age 8)",
      details: "First prize at school",
      location: "Std 3 • Ranesari",
      eventDate: "2026-12-17",
      publicContact: "",
      whatsappNumber: "",
      amountOrSeats: "0",
      upiId: "",
      photoUri: "",
      status: "ACTIVE",
      verified: true,
      consentGiven: true,
      blessedBy: [],
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("families").doc(globalId).collection("bulletins").get());

  // Another signed-in user can update (e.g. add blessing) without touching createdBy
  await assertSucceeds(
    bobDb.collection("families").doc(globalId).collection("bulletins").doc("bg_1").update({
      blessedBy: ["Bob"],
      updatedAt: pastTime(1000),
    })
  );

  // Non-creator cannot delete someone else's Bal Gopal post; creator can delete own post
  await assertFails(bobDb.collection("families").doc(globalId).collection("bulletins").doc("bg_1").delete());
  await assertSucceeds(aliceDb.collection("families").doc(globalId).collection("bulletins").doc("bg_1").delete());
});

test("Fundraising (/fund_campaigns, /contributions, /expenses): strict auth, admin vs contributor bounds & totals recalculation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastTime(5000);

  // 1. Unauthenticated denied
  await assertFails(unauthDb.collection("fund_campaigns").get());
  await assertFails(
    unauthDb.collection("fund_campaigns").doc("fc_1").set({
      title: "Anon Campaign",
      targetAmount: 10000,
      status: "ACTIVE",
      createdBy: "anon",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Non-admin cannot create or delete campaign
  await assertFails(
    aliceDb.collection("fund_campaigns").doc("fc_1").set({
      title: "Unauthorized Campaign",
      targetAmount: 50000,
      collectedAmount: 0,
      spentAmount: 0,
      donorCount: 0,
      status: "ACTIVE",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Admin creates campaign
  await assertSucceeds(
    adminDb.collection("fund_campaigns").doc("fc_1").set({
      title: "શ્રી રામદેવજી મંદિર નિર્માણ ફાળો",
      category: "મંદિર નિર્માણ",
      purpose: "મંદિરના નવીનીકરણ અને પ્રાંગણ માટે",
      targetAmount: 500000,
      collectedAmount: 0,
      spentAmount: 0,
      donorCount: 0,
      endDate: "2026-12-31",
      upiId: "baglaparivar@okaxis",
      qrCodeUri: "",
      status: "ACTIVE",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in family members can read campaigns
  await assertSucceeds(aliceDb.collection("fund_campaigns").get());

  // 4. Non-admin cannot directly forge VERIFIED contribution or create for another uid
  await assertFails(
    aliceDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_forged").set({
      campaignId: "fc_1",
      campaignTitle: "મંદિર નિર્માણ",
      donorName: "Alice Bagla",
      amount: 1100,
      verificationStatus: "VERIFIED",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Signed-in user submits valid PENDING contribution
  await assertSucceeds(
    aliceDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_1").set({
      campaignId: "fc_1",
      campaignTitle: "મંદિર નિર્માણ",
      donorName: "Alice Bagla",
      villageOrCity: "Ranesari",
      amount: 1100,
      mobileNumber: "+91 9876543210",
      note: "દાદાની સ્મૃતિમાં",
      receiptImageUri: "",
      anonymous: false,
      verificationStatus: "PENDING",
      receiptNumber: "BP-FC1-0001",
      contributionDate: "2026-12-18",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in contributor can update ONLY collectedAmount/donorCount/status/updatedAt
  await assertSucceeds(
    aliceDb.collection("fund_campaigns").doc("fc_1").update({
      collectedAmount: 1100,
      donorCount: 1,
      status: "ACTIVE",
      updatedAt: pastTime(1000),
    })
  );

  // Signed-in non-admin CANNOT tamper with campaign targetAmount or spentAmount or upiId
  await assertFails(
    bobDb.collection("fund_campaigns").doc("fc_1").update({
      upiId: "attacker@upi",
      updatedAt: pastTime(500),
    })
  );

  // Bob cannot verify Alice's contribution or delete it
  await assertFails(
    bobDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    bobDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_1").delete()
  );

  // Admin can verify contribution
  await assertSucceeds(
    adminDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastTime(400),
    })
  );

  // 6. Expenses: non-admin cannot create/delete, admin can create/update/delete, signed-in can read
  await assertFails(
    aliceDb.collection("fund_campaigns").doc("fc_1").collection("expenses").doc("fe_1").set({
      campaignId: "fc_1",
      title: "Fake Expense",
      amount: 500,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("fund_campaigns").doc("fc_1").collection("expenses").doc("fe_1").set({
      campaignId: "fc_1",
      title: "સિમેન્ટ અને ઈંટ ખરીદી",
      description: "મંદિર ઓટલા માટે",
      amount: 5000,
      expenseDate: "2026-12-18",
      billPhotoUri: "",
      recordedByName: "Navinbhai",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("fund_campaigns").doc("fc_1").collection("expenses").get()
  );
  await assertSucceeds(
    adminDb.collection("fund_campaigns").doc("fc_1").collection("expenses").doc("fe_1").delete()
  );
  await assertSucceeds(
    adminDb.collection("fund_campaigns").doc("fc_1").collection("contributions").doc("fd_1").delete()
  );
  // 7. Users-collection role admin, mixed-case bootstrapped email, and missing-status members_access admin succeed
  const userRoleAdminUid = "user_role_admin";
  const userRoleAdminDb = testEnv.authenticatedContext(userRoleAdminUid).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(userRoleAdminUid).set({
      userId: userRoleAdminUid,
      displayName: "Role Admin",
      role: "ADMIN",
      preferredLanguage: "gu",
      createdAt: now,
      updatedAt: now,
    });
  });
  await assertSucceeds(
    userRoleAdminDb.collection("fund_campaigns").doc("fc_role_admin").set({
      title: "શૈક્ષણિક સહાય ફાળો",
      targetAmount: 100000,
      collectedAmount: 0,
      spentAmount: 0,
      donorCount: 0,
      status: "ACTIVE",
      createdBy: userRoleAdminUid,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    userRoleAdminDb.collection("fund_campaigns").doc("fc_role_admin").update({
      title: "શૈક્ષણિક સહાય ફાળો ૨૦૨૬",
      targetAmount: 125000,
      collectedAmount: 0,
      spentAmount: 0,
      donorCount: 0,
      status: "ACTIVE",
      createdBy: userRoleAdminUid,
      createdAt: now,
      updatedAt: pastTime(200),
    })
  );
  await assertSucceeds(userRoleAdminDb.collection("fund_campaigns").doc("fc_role_admin").delete());

  const mixedCaseAdminDb = testEnv.authenticatedContext("mixed_case_admin", {
    email: "NavinbhaiChaudhary108@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    mixedCaseAdminDb.collection("fund_campaigns").doc("fc_mixed_case").set({
      title: "મિશ્ર કેસ એડમિન ટેસ્ટ",
      targetAmount: 25000,
      status: "ACTIVE",
      createdBy: "mixed_case_admin",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(mixedCaseAdminDb.collection("fund_campaigns").doc("fc_mixed_case").delete());

  await assertFails(aliceDb.collection("fund_campaigns").doc("fc_1").delete());
  await assertSucceeds(adminDb.collection("fund_campaigns").doc("fc_1").delete());
});

test("Family members dynamic siblings array: valid multi-sibling persistence and oversized (>40) rejection", async () => {
  const globalId = "bagla_parivar_global";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("families").doc(globalId).collection("members_access").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "FAMILY_MEMBER",
      status: "APPROVED",
      isApproved: true,
      joinedAt: pastTime(60000),
      updatedAt: pastTime(60000),
    });
  });

  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_sib_1").set({
      fullName: "Navinbhai Kanabhai Chaudhary",
      gujaratiName: "નવીનભાઈ કાનાભાઈ ચૌધરી",
      branchName: "મુખ્ય શાખા",
      generation: 3,
      gender: "MALE",
      bloodGroup: "B+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      siblings: [
        { relation: "elder_brother", mode: "tree", memberId: "mem_eb_1", name: "મોહનભાઈ", orderIndex: 0 },
        { relation: "elder_sister", mode: "manual", memberId: "", name: "જયાબેન", orderIndex: 1 },
        { relation: "younger_brother", mode: "tree", memberId: "mem_yb_1", name: "રાજુભાઈ", orderIndex: 2 },
        { relation: "younger_sister", mode: "manual", memberId: "", name: "મીરાબેન", orderIndex: 3 }
      ],
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_sib_1").update({
      siblings: [
        { relation: "elder_brother", mode: "tree", memberId: "mem_eb_1", name: "મોહનભાઈ", orderIndex: 0 },
        { relation: "elder_brother", mode: "manual", memberId: "", name: "કિશનભાઈ", orderIndex: 1 }
      ],
      updatedAt: pastTime(1000),
    })
  );

  const tooManySiblings = Array.from({ length: 41 }, (_, i) => ({
    relation: "younger_brother",
    mode: "manual",
    memberId: "",
    name: `Brother ${i + 1}`,
    orderIndex: i,
  }));
  await assertFails(
    aliceDb.collection("families").doc(globalId).collection("members").doc("mem_sib_too_many").set({
      fullName: "Overflow Siblings",
      branchName: "મુખ્ય શાખા",
      generation: 3,
      gender: "MALE",
      bloodGroup: "O+",
      memberRole: "FAMILY_MEMBER",
      approvalStatus: "APPROVED",
      siblings: tooManySiblings,
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
});


