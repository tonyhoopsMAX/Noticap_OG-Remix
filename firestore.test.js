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
const DAY_KEY = "2026-12-25";
const MONTH_KEY = "2026-12";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validEntry(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "CalmChamp",
    countryCode: "BD",
    periodType: "DAY",
    periodKey: DAY_KEY,
    heldCount: 42,
    allowedCount: 6,
    focusMinutes: 60,
    streakDays: 4,
    publicEntry: true,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validBackup(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    jsonPayload: '{"version":3,"rules":[]}',
    appCount: 10,
    deviceLabel: "Pixel 9",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write leaderboard entries or backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("leaderboard_entries").where("publicEntry", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${ALICE_UID}`).set(validEntry(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").set(validBackup(ALICE_UID))
  );
});

test("Owner can create, update mutable fields, and query Daily & Monthly leaderboard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entryId = `${DAY_KEY}_${ALICE_UID}`;
  const monthEntryId = `${MONTH_KEY}_${ALICE_UID}`;

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).get()
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(entryId).get()
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).set(validEntry(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(monthEntryId).set(
      validEntry(ALICE_UID, { periodType: "MONTH", periodKey: MONTH_KEY })
    )
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).update({
      displayName: "CalmHero",
      countryCode: "BD",
      heldCount: 55,
      allowedCount: 7,
      focusMinutes: 90,
      streakDays: 5,
      publicEntry: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries")
      .where("publicEntry", "==", true)
      .where("periodKey", "==", DAY_KEY)
      .get()
  );

  await assertFails(
    aliceDb.collection("leaderboard_entries").where("periodKey", "==", DAY_KEY).get()
  );
});

test("Rejects cross-user hijack, shadow fields, future timestamps, and invalid leaderboard bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceEntryId = `${DAY_KEY}_${ALICE_UID}`;

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).set(validEntry(ALICE_UID))
  );

  await assertFails(
    bobDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      heldCount: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(aliceEntryId).delete()
  );
  await assertFails(
    bobDb.collection("leaderboard_entries").doc("fake_doc_id").set(validEntry(BOB_UID))
  );
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${BOB_UID}`).set(
      validEntry(BOB_UID, { isAdmin: true })
    )
  );
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${BOB_UID}`).set(
      validEntry(BOB_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      periodKey: "2026-12-26",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      heldCount: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cloud backup is strictly owner-only with immutable identity and size bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest");
  const bobAttemptOnAlice = bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest");

  await assertSucceeds(aliceRef.set(validBackup(ALICE_UID)));
  await assertSucceeds(aliceRef.get());

  await assertSucceeds(
    aliceRef.update({
      jsonPayload: '{"version":3,"rules":[{"pkg":"whatsapp"}]}',
      appCount: 11,
      deviceLabel: "Pixel 9 Pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write/delete must fail
  await assertFails(bobAttemptOnAlice.get());
  await assertFails(bobAttemptOnAlice.set(validBackup(ALICE_UID)));
  await assertFails(bobAttemptOnAlice.delete());

  // Immutable createdAt cannot be overwritten
  await assertFails(
    aliceRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Ghost fields and oversized payload rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("backups").doc("latest").set(
      validBackup(BOB_UID, { extra: "bad" })
    )
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("backups").doc("latest").set(
      validBackup(BOB_UID, { jsonPayload: "x".repeat(460000) })
    )
  );
});
