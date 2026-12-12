const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-baglapar-a47b7217-96ca-4e9b-9edc-e57630501592";
const db = getFirestore(DATABASE_ID);

const BOOTSTRAPPED_ADMIN_EMAIL = "navinbhaichaudhary108@gmail.com";
const GLOBAL_FAMILY_ID = "bagla_parivar_global";

const FAMILY_ID_REGEX = /^BF-\d{4,}$/;
const NEW_MEMBER_ID_REGEX = /^BF-\d{4}-[A-Z]{2}-\d{4,}$/;
const LEGACY_MEMBER_ID_REGEX = /^B-\d{4}-[A-Z]{2}-\d{3,}$/;
const INITIALS_REGEX = /^[A-Z]{2}$/;
const SAFE_KEY_REGEX = /^[a-zA-Z0-9_\-:.]{4,128}$/;

const HONORIFICS = new Set([
  "સ્વ.",
  "સ્વ",
  "late",
  "late.",
  "shri",
  "shree",
  "શ્રી",
  "શ્રીમતી",
  "mr",
  "mr.",
  "mrs",
  "mrs.",
  "ms",
  "ms.",
  "dr",
  "dr.",
  "smt",
  "smt.",
]);

const GUJARATI_INITIALS = {
  "અ": "A", "આ": "A", "ઇ": "I", "ઈ": "I", "ઉ": "U", "ઊ": "U",
  "ઋ": "R", "એ": "E", "ઐ": "A", "ઓ": "O", "ઔ": "A", "ઍ": "E", "ઑ": "O",
  "ક": "K", "ખ": "K", "ગ": "G", "ઘ": "G", "ઙ": "N",
  "ચ": "C", "છ": "C", "જ": "J", "ઝ": "J", "ઞ": "N",
  "ટ": "T", "ઠ": "T", "ડ": "D", "ઢ": "D", "ણ": "N",
  "ત": "T", "થ": "T", "દ": "D", "ધ": "D", "ન": "N",
  "પ": "P", "ફ": "F", "બ": "B", "ભ": "B", "મ": "M",
  "ય": "Y", "ર": "R", "લ": "L", "ળ": "L", "વ": "V",
  "શ": "S", "ષ": "S", "સ": "S", "હ": "H",
};

function isValidFamilyId(code) {
  return typeof code === "string" && FAMILY_ID_REGEX.test(code.trim());
}

function isValidMemberId(code) {
  if (typeof code !== "string") return false;
  const c = code.trim();
  return NEW_MEMBER_ID_REGEX.test(c) || LEGACY_MEMBER_ID_REGEX.test(c);
}

function formatFamilyId(serial) {
  return `BF-${String(Math.max(1, serial)).padStart(4, "0")}`;
}

function formatMemberId(year, initials, serial) {
  return `BF-${year}-${initials}-${String(Math.max(1, serial)).padStart(4, "0")}`;
}

function extractFamilySerial(code) {
  if (!isValidFamilyId(code)) return null;
  const parts = code.trim().split("-");
  const num = Number.parseInt(parts[1], 10);
  return Number.isFinite(num) && num > 0 ? num : null;
}

function extractMemberYearAndSerial(code) {
  if (typeof code !== "string") return null;
  const trimmed = code.trim();
  if (!NEW_MEMBER_ID_REGEX.test(trimmed)) return null;
  const parts = trimmed.split("-");
  const year = Number.parseInt(parts[1], 10);
  const serial = Number.parseInt(parts[3], 10);
  if (!Number.isFinite(year) || !Number.isFinite(serial) || serial <= 0) return null;
  return { year, serial };
}

function extractFirstToken(raw) {
  if (typeof raw !== "string") return "";
  const tokens = raw
    .replace(/સ્વ\./g, " ")
    .replace(/late\./gi, " ")
    .trim()
    .split(/[\s,]+/)
    .filter(Boolean);
  return tokens.find((t) => !HONORIFICS.has(t.toLowerCase())) || tokens[0] || "";
}

function extractFirstInitial(englishName, gujaratiName) {
  const engFirst = extractFirstToken(englishName);
  const engMatch = engFirst.match(/[A-Za-z]/);
  if (engMatch) return engMatch[0].toUpperCase();

  const guFirst = extractFirstToken(gujaratiName);
  if (!guFirst) return null;
  if (guFirst.startsWith("ક્ષ")) return "K";
  if (guFirst.startsWith("જ્ઞ")) return "G";
  for (const ch of guFirst) {
    if (GUJARATI_INITIALS[ch]) return GUJARATI_INITIALS[ch];
  }
  return null;
}

async function assertAuthorizedCaller(request, requireAdminOnly = false) {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const uid = request.auth.uid;
  const token = request.auth.token || {};
  const isBootAdmin =
    token.email === BOOTSTRAPPED_ADMIN_EMAIL && token.email_verified === true;
  if (isBootAdmin) {
    return { uid, isAdmin: true, actorName: token.name || token.email || uid };
  }

  const [adminSnap, accessSnap] = await Promise.all([
    db.collection("admins").doc(uid).get(),
    db
      .collection("families")
      .doc(GLOBAL_FAMILY_ID)
      .collection("members_access")
      .doc(uid)
      .get(),
  ]);

  const accessData = accessSnap.exists ? accessSnap.data() : null;
  const isAdmin =
    adminSnap.exists ||
    (accessData &&
      accessData.status === "APPROVED" &&
      ["SUPER_ADMIN", "ADMIN", "BRANCH_ADMIN"].includes(accessData.role));

  if (requireAdminOnly && !isAdmin) {
    throw new HttpsError("permission-denied", "Admin authorization required.");
  }

  const canWrite =
    isAdmin ||
    !accessSnap.exists ||
    (accessData &&
      accessData.status === "APPROVED" &&
      accessData.role === "FAMILY_MEMBER");

  if (!canWrite) {
    throw new HttpsError("permission-denied", "Write permission denied.");
  }

  return {
    uid,
    isAdmin,
    actorName: (accessData && accessData.displayName) || token.name || token.email || uid,
  };
}

/**
 * 1. allocateFamilyId
 * Atomically allocates a permanent sequential Family ID (`BF-0001`, `BF-0002`, ...)
 * using a single global Firestore counter transaction.
 * - Never resets on new year.
 * - Never overwrites an already-assigned Family ID.
 * - Never reuses deleted/inactive Family IDs.
 * - Idempotent via `requestId` so duplicate network retries never increment twice.
 */
exports.allocateFamilyId = onCall({ region: "us-central1" }, async (request) => {
  const caller = await assertAuthorizedCaller(request, false);
  const data = request.data || {};
  const requestId = String(data.requestId || "").trim();
  const familyDocId = String(data.familyDocId || "").trim();
  const familyName = String(data.familyName || "").trim().slice(0, 140);
  const existingFamilyCode = String(data.existingFamilyCode || "").trim();

  if (!SAFE_KEY_REGEX.test(requestId)) {
    throw new HttpsError("invalid-argument", "Valid idempotency requestId is required.");
  }

  const counterRef = db.collection("id_counters").doc("families");
  const idempRef = db.collection("id_idempotency_keys").doc(`fam_${requestId}`);

  const allocatedCode = await db.runTransaction(async (tx) => {
    const idempSnap = await tx.get(idempRef);
    if (idempSnap.exists && isValidFamilyId(idempSnap.data().allocatedId)) {
      return idempSnap.data().allocatedId;
    }

    // Never overwrite an already-assigned valid Family ID; also register it & keep counter floor safe
    if (isValidFamilyId(existingFamilyCode)) {
      const existingSerial = extractFamilySerial(existingFamilyCode);
      const counterSnap = await tx.get(counterRef);
      const currentLast = counterSnap.exists ? Number(counterSnap.data().lastSerial || 0) : 0;
      const existingRegRef = db.collection("id_registry_families").doc(existingFamilyCode);
      const existingRegSnap = await tx.get(existingRegRef);
      if (!existingRegSnap.exists) {
        tx.set(
          existingRegRef,
          {
            familyIdCode: existingFamilyCode,
            familyDocId,
            familyName,
            serial: existingSerial || 0,
            status: "ACTIVE",
            preservedExisting: true,
            createdBy: caller.uid,
            requestId,
            createdAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      }
      if (existingSerial && existingSerial > currentLast) {
        tx.set(
          counterRef,
          {
            lastSerial: existingSerial,
            lastGeneratedId: existingFamilyCode,
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      }
      tx.set(idempRef, {
        type: "FAMILY",
        allocatedId: existingFamilyCode,
        createdBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
      });
      return existingFamilyCode;
    }

    const counterSnap = await tx.get(counterRef);
    let nextSerial = (counterSnap.exists ? Number(counterSnap.data().lastSerial || 0) : 0) + 1;
    let candidate = formatFamilyId(nextSerial);
    let registryRef = db.collection("id_registry_families").doc(candidate);
    let registrySnap = await tx.get(registryRef);

    while (registrySnap.exists) {
      nextSerial += 1;
      candidate = formatFamilyId(nextSerial);
      registryRef = db.collection("id_registry_families").doc(candidate);
      registrySnap = await tx.get(registryRef);
    }

    tx.set(
      counterRef,
      {
        lastSerial: nextSerial,
        lastGeneratedId: candidate,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    tx.create(registryRef, {
      familyIdCode: candidate,
      familyDocId,
      familyName,
      serial: nextSerial,
      status: "ACTIVE",
      createdBy: caller.uid,
      requestId,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.create(idempRef, {
      type: "FAMILY",
      allocatedId: candidate,
      createdBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    const histRef = db.collection("id_generation_history").doc();
    tx.create(histRef, {
      type: "FAMILY",
      allocatedId: candidate,
      targetDocId: familyDocId,
      displayName: familyName || candidate,
      actorUid: caller.uid,
      actorName: caller.actorName,
      createdAt: FieldValue.serverTimestamp(),
    });

    return candidate;
  });

  return { familyCode: allocatedCode };
});

/**
 * 2. allocateMemberId
 * Atomically allocates a permanent sequential Member ID (`BF-YYYY-NK-0001`)
 * using a single global per-year Firestore counter transaction.
 * - Resets serial to `0001` automatically every Jan 1 for each new year.
 * - Single global counter per year (NOT per initials).
 * - Preserves existing permanent Member IDs (`BF-...` or legacy `B-...`).
 * - Requires Admin confirmation when father's name is missing.
 * - Idempotent via `requestId` and strictly duplicate-free under concurrency.
 */
exports.allocateMemberId = onCall({ region: "us-central1" }, async (request) => {
  const caller = await assertAuthorizedCaller(request, false);
  const data = request.data || {};
  const requestId = String(data.requestId || "").trim();
  const memberDocId = String(data.memberDocId || "").trim();
  const familyCode = String(data.familyCode || "").trim();
  const fullName = String(data.fullName || "").trim();
  const gujaratiName = String(data.gujaratiName || "").trim();
  const fatherName = String(data.fatherName || "").trim();
  const confirmedInitials = String(data.confirmedInitials || "").trim().toUpperCase();
  const existingMemberCode = String(data.existingMemberCode || "").trim();

  if (!SAFE_KEY_REGEX.test(requestId)) {
    throw new HttpsError("invalid-argument", "Valid idempotency requestId is required.");
  }

  // Server clock determines registration year by default (IST UTC+5:30)
  const nowIst = new Date(Date.now() + 5.5 * 60 * 60 * 1000);
  const registrationYear =
    Number.isInteger(data.registrationYear) &&
    data.registrationYear >= 2000 &&
    data.registrationYear <= 2999
      ? data.registrationYear
      : nowIst.getUTCFullYear();

  let initials = "";
  if (INITIALS_REGEX.test(confirmedInitials)) {
    initials = confirmedInitials;
  } else {
    const memberInit = extractFirstInitial(fullName, gujaratiName);
    const fatherInit = extractFirstInitial(fatherName, fatherName);
    if (!memberInit || !fatherInit) {
      throw new HttpsError(
        "failed-precondition",
        "Father's name or English initial is missing. Admin must confirm 2-letter initials."
      );
    }
    initials = `${memberInit}${fatherInit}`;
  }

  const counterRef = db.collection("id_counters").doc(`members_${registrationYear}`);
  const idempRef = db.collection("id_idempotency_keys").doc(`mem_${requestId}`);

  const allocatedCode = await db.runTransaction(async (tx) => {
    const idempSnap = await tx.get(idempRef);
    if (idempSnap.exists && isValidMemberId(idempSnap.data().allocatedId)) {
      return idempSnap.data().allocatedId;
    }

    // Never overwrite an already-assigned valid Member ID (new or legacy); reserve it so it can never be reused
    if (isValidMemberId(existingMemberCode)) {
      const parsed = extractMemberYearAndSerial(existingMemberCode);
      const existingRegRef = db.collection("id_registry_members").doc(existingMemberCode);
      const existingRegSnap = await tx.get(existingRegRef);
      if (parsed) {
        const existingCounterRef = db.collection("id_counters").doc(`members_${parsed.year}`);
        const existingCounterSnap = await tx.get(existingCounterRef);
        const currentLast = existingCounterSnap.exists
          ? Number(existingCounterSnap.data().lastSerial || 0)
          : 0;
        const serialLockRef = db
          .collection("id_registry_member_serials")
          .doc(`${parsed.year}_${parsed.serial}`);
        tx.set(
          serialLockRef,
          {
            year: parsed.year,
            serial: parsed.serial,
            memberIdCode: existingMemberCode,
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
        if (parsed.serial > currentLast) {
          tx.set(
            existingCounterRef,
            {
              year: parsed.year,
              lastSerial: parsed.serial,
              lastGeneratedId: existingMemberCode,
              updatedAt: FieldValue.serverTimestamp(),
            },
            { merge: true }
          );
        }
      }
      if (!existingRegSnap.exists) {
        tx.set(
          existingRegRef,
          {
            memberIdCode: existingMemberCode,
            memberDocId,
            familyIdCode: isValidFamilyId(familyCode) ? familyCode : "",
            year: parsed ? parsed.year : 0,
            serial: parsed ? parsed.serial : 0,
            status: "ACTIVE",
            preservedExisting: true,
            createdBy: caller.uid,
            requestId,
            createdAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      }
      tx.set(idempRef, {
        type: "MEMBER",
        allocatedId: existingMemberCode,
        createdBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
      });
      return existingMemberCode;
    }

    const counterSnap = await tx.get(counterRef);
    let nextSerial = (counterSnap.exists ? Number(counterSnap.data().lastSerial || 0) : 0) + 1;
    let candidate = formatMemberId(registrationYear, initials, nextSerial);
    let registryRef = db.collection("id_registry_members").doc(candidate);
    let serialLockRef = db
      .collection("id_registry_member_serials")
      .doc(`${registrationYear}_${nextSerial}`);
    let [registrySnap, serialLockSnap] = await Promise.all([
      tx.get(registryRef),
      tx.get(serialLockRef),
    ]);

    while (registrySnap.exists || serialLockSnap.exists) {
      nextSerial += 1;
      candidate = formatMemberId(registrationYear, initials, nextSerial);
      registryRef = db.collection("id_registry_members").doc(candidate);
      serialLockRef = db
        .collection("id_registry_member_serials")
        .doc(`${registrationYear}_${nextSerial}`);
      [registrySnap, serialLockSnap] = await Promise.all([
        tx.get(registryRef),
        tx.get(serialLockRef),
      ]);
    }

    tx.set(
      counterRef,
      {
        year: registrationYear,
        lastSerial: nextSerial,
        lastGeneratedId: candidate,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    tx.create(registryRef, {
      memberIdCode: candidate,
      memberDocId,
      familyIdCode: isValidFamilyId(familyCode) ? familyCode : "",
      year: registrationYear,
      initials,
      serial: nextSerial,
      status: "ACTIVE",
      createdBy: caller.uid,
      requestId,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.create(serialLockRef, {
      year: registrationYear,
      serial: nextSerial,
      memberIdCode: candidate,
      createdBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.create(idempRef, {
      type: "MEMBER",
      allocatedId: candidate,
      createdBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    const histRef = db.collection("id_generation_history").doc();
    tx.create(histRef, {
      type: "MEMBER",
      allocatedId: candidate,
      targetDocId: memberDocId,
      displayName: gujaratiName || fullName || candidate,
      year: registrationYear,
      actorUid: caller.uid,
      actorName: caller.actorName,
      createdAt: FieldValue.serverTimestamp(),
    });

    return candidate;
  });

  return { memberCode: allocatedCode, year: registrationYear, initials };
});

/**
 * 3. markIdRecordDeleted
 * Marks a Family ID or Member ID as DELETED in the permanent registry without deleting
 * the registry document or decrementing counters, guaranteeing deleted IDs are NEVER reused.
 */
exports.markIdRecordDeleted = onCall({ region: "us-central1" }, async (request) => {
  const caller = await assertAuthorizedCaller(request, true);
  const data = request.data || {};
  const recordType = String(data.recordType || "").toUpperCase();
  const allocatedId = String(data.allocatedId || "").trim();

  if (recordType === "FAMILY" && isValidFamilyId(allocatedId)) {
    await db
      .collection("id_registry_families")
      .doc(allocatedId)
      .set(
        {
          familyIdCode: allocatedId,
          status: "DELETED",
          deletedBy: caller.uid,
          deletedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    return { reserved: true, allocatedId };
  }

  if (recordType === "MEMBER" && isValidMemberId(allocatedId)) {
    await db
      .collection("id_registry_members")
      .doc(allocatedId)
      .set(
        {
          memberIdCode: allocatedId,
          status: "DELETED",
          deletedBy: caller.uid,
          deletedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    return { reserved: true, allocatedId };
  }

  throw new HttpsError("invalid-argument", "Invalid recordType or allocatedId.");
});

/**
 * 4. validateIdRegistry
 * Admin-only audit function returning live counter stats, duplicate checks, and recent history.
 */
exports.validateIdRegistry = onCall({ region: "us-central1" }, async (request) => {
  await assertAuthorizedCaller(request, true);
  const nowIst = new Date(Date.now() + 5.5 * 60 * 60 * 1000);
  const currentYear = nowIst.getUTCFullYear();

  const globalRef = db.collection("families").doc(GLOBAL_FAMILY_ID);
  const [
    famCounterSnap,
    memCounterSnap,
    famRegSnap,
    memRegSnap,
    histSnap,
    liveFamiliesSnap,
    liveMembersSnap,
  ] = await Promise.all([
    db.collection("id_counters").doc("families").get(),
    db.collection("id_counters").doc(`members_${currentYear}`).get(),
    db.collection("id_registry_families").get(),
    db.collection("id_registry_members").get(),
    db.collection("id_generation_history").orderBy("createdAt", "desc").limit(50).get(),
    globalRef.collection("family_profiles").get(),
    globalRef.collection("members").get(),
  ]);

  const seenFamilyCodes = new Set();
  const duplicateFamilyIds = new Set();
  liveFamiliesSnap.docs.forEach((doc) => {
    const code = String(doc.data().familyCode || "").trim();
    if (!code) return;
    if (seenFamilyCodes.has(code)) duplicateFamilyIds.add(code);
    seenFamilyCodes.add(code);
  });

  const seenMemberCodes = new Set();
  const duplicateMemberIds = new Set();
  let currentYearLiveCount = 0;
  liveMembersSnap.docs.forEach((doc) => {
    const code = String(doc.data().memberCode || "").trim();
    if (!code) return;
    if (seenMemberCodes.has(code)) duplicateMemberIds.add(code);
    seenMemberCodes.add(code);
    const parsed = extractMemberYearAndSerial(code);
    if (parsed && parsed.year === currentYear) {
      currentYearLiveCount += 1;
    }
  });

  const deletedFamiliesReserved = famRegSnap.docs.filter(
    (d) => d.data().status === "DELETED"
  ).length;
  const deletedMembersReserved = memRegSnap.docs.filter(
    (d) => d.data().status === "DELETED"
  ).length;

  const dupFams = Array.from(duplicateFamilyIds).sort();
  const dupMems = Array.from(duplicateMemberIds).sort();

  return {
    currentYear,
    totalFamiliesRegistered: Math.max(famRegSnap.size, liveFamiliesSnap.size),
    totalMembersRegistered: Math.max(memRegSnap.size, liveMembersSnap.size),
    currentYearMembersRegistered: Math.max(
      memCounterSnap.exists ? Number(memCounterSnap.data().lastSerial || 0) : 0,
      currentYearLiveCount
    ),
    lastGeneratedFamilyId: famCounterSnap.exists
      ? String(famCounterSnap.data().lastGeneratedId || "")
      : "",
    lastGeneratedMemberId: memCounterSnap.exists
      ? String(memCounterSnap.data().lastGeneratedId || "")
      : "",
    deletedFamiliesReserved,
    deletedMembersReserved,
    duplicateFamilyIds: dupFams,
    duplicateMemberIds: dupMems,
    isHealthy: dupFams.length === 0 && dupMems.length === 0,
    history: histSnap.docs.map((d) => {
      const data = d.data();
      const createdAtMs =
        data.createdAt && typeof data.createdAt.toMillis === "function"
          ? data.createdAt.toMillis()
          : 0;
      return {
        id: d.id,
        type: String(data.type || "MEMBER"),
        allocatedId: String(data.allocatedId || ""),
        targetDocId: String(data.targetDocId || ""),
        displayName: String(data.displayName || ""),
        actorUid: String(data.actorUid || ""),
        actorName: String(data.actorName || ""),
        createdAtMillis: createdAtMs,
      };
    }),
  };
});
