const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_axl_123";
const ADMIN_EMAIL = "axeldelvalle737@gmail.com";
const USER_A_UID = "user_alice_456";
const USER_A_EMAIL = "alice@gmail.com";
const USER_B_UID = "user_bob_789";
const USER_B_EMAIL = "bob@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function buildValidProjectPayload(uid, projectId, now) {
  return {
    projectId,
    userId: uid,
    name: "Midnight Track",
    aspectRatio: "VERTICAL_9_16",
    exportQuality: "FULL_HD_1080P",
    videoFitMode: "FIT_BLUR_BACKDROP",
    rawLyrics: "Line one\nLine two",
    spanishLyrics: "Linea uno\nLinea dos",
    syncGranularity: "WORD_BY_WORD",
    syncEngineUsed: "MANUAL",
    trimStartMs: 0,
    trimEndMs: 12000,
    audioVolumePercent: 1.0,
    audioFadeInMs: 500,
    audioFadeOutMs: 1000,
    subtitleStyle: {
      preset: "KARAOKE",
      font: "SPACE_GROTESK",
      primaryColorArgb: -1,
      highlightColorArgb: -13058056,
    },
    phrases: [
      {
        id: "phrase_1",
        text: "Line one",
        startMs: 500,
        endMs: 2500,
        confidence: 1.0,
        translationText: "Linea uno",
        words: [
          { id: "w_1", text: "Line", startMs: 500, endMs: 1400, confidence: 1.0 },
          { id: "w_2", text: "one", startMs: 1400, endMs: 2500, confidence: 1.0 },
        ],
        translationWords: [],
      },
    ],
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated users cannot read or write /users, /admins, or user projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(USER_A_UID).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(unauthDb.collection("users").doc(USER_A_UID).collection("projects").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(USER_A_UID)
      .collection("projects")
      .doc("proj_1")
      .set(buildValidProjectPayload(USER_A_UID, "proj_1", now))
  );
  await assertFails(
    unauthDb.collection("users").doc(USER_A_UID).set({
      uid: USER_A_UID,
      email: USER_A_EMAIL,
      displayName: "Alice",
      role: "user",
      watermarkEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Standard new user can create and update own profile ONLY with role='user' and watermarkEnabled=true", async () => {
  const aliceDb = testEnv
    .authenticatedContext(USER_A_UID, {
      email: USER_A_EMAIL,
      email_verified: true,
    })
    .firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).set({
      uid: USER_A_UID,
      email: USER_A_EMAIL,
      displayName: "Alice",
      photoUrl: "https://example.com/a.jpg",
      role: "user",
      watermarkEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).update({
      displayName: "Alice Studio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(USER_A_UID).update({
      watermarkEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(USER_A_UID).update({
      role: "admin",
      watermarkEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("admins").doc(USER_A_UID).set({
      uid: USER_A_UID,
      email: USER_A_EMAIL,
      grantedAt: new Date(Date.now() - 500),
    })
  );
});

test("Standard user cannot create profile bypassing watermarkEnabled=true", async () => {
  const bobDb = testEnv
    .authenticatedContext(USER_B_UID, {
      email: USER_B_EMAIL,
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    bobDb.collection("users").doc(USER_B_UID).set({
      uid: USER_B_UID,
      email: USER_B_EMAIL,
      displayName: "Bob",
      role: "user",
      watermarkEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Standard users cannot read or mutate other users profiles or list /users", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(USER_B_UID).set({
      uid: USER_B_UID,
      email: USER_B_EMAIL,
      displayName: "Bob",
      role: "user",
      watermarkEnabled: true,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv
    .authenticatedContext(USER_A_UID, {
      email: USER_A_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(USER_B_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(USER_B_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin email can create admin record and watermark-free admin profile", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      grantedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Axl",
      role: "admin",
      watermarkEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(adminDb.collection("users").get());
});

test("Unverified admin email spoof is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofDb.collection("admins").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: ADMIN_EMAIL,
      grantedAt: now,
    })
  );
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: ADMIN_EMAIL,
      displayName: "Spoof",
      role: "admin",
      watermarkEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Project backups under /users/{uid}/projects/{projectId} enforce strict per-user isolation and schema", async () => {
  const aliceDb = testEnv
    .authenticatedContext(USER_A_UID, {
      email: USER_A_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(USER_B_UID, {
      email: USER_B_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = new Date(Date.now() - 5000);
  const projectId = "proj-123-abc";
  const validPayload = buildValidProjectPayload(USER_A_UID, projectId, created);

  // Alice can create, list, get, update, and delete her own backup
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).set(validPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).update({
      name: "Midnight Track Remix",
      videoFitMode: "CROP_FILL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & immutable createdAt overwrite MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").doc("proj-2").set({
      ...buildValidProjectPayload(USER_A_UID, "proj-2", created),
      ghostField: true,
    })
  );

  // Cross-user isolation: Bob cannot read, list, update, or delete Alice's projects
  await assertFails(bobDb.collection("users").doc(USER_A_UID).collection("projects").get());
  await assertFails(
    bobDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).get()
  );
  await assertFails(
    bobDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).delete()
  );

  // Alice can delete her own backup
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_A_UID).collection("projects").doc(projectId).delete()
  );
});

test("app_config/updates is readable by signed-in users and writable ONLY by verified admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv
    .authenticatedContext(USER_A_UID, {
      email: USER_A_EMAIL,
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const now = new Date(Date.now() - 1000);
  const validConfig = {
    latestVersionCode: 2,
    latestVersionName: "1.1",
    releaseNotes: "Mejoras de audio y exportación MP4",
    releaseUrl: "https://play.google.com/store/apps/details?id=com.aistudio.nexa17.vxkrmq",
    githubRepoSlug: "",
    mandatory: true,
    updatedAt: now,
  };

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("app_config").doc("updates").get());
  await assertFails(unauthDb.collection("app_config").doc("updates").set(validConfig));

  // Standard user cannot write, list, or delete app_config/updates
  await assertFails(aliceDb.collection("app_config").doc("updates").set(validConfig));
  await assertFails(aliceDb.collection("app_config").get());

  // Verified admin can publish valid update config (mandatory true or false)
  await assertSucceeds(adminDb.collection("app_config").doc("updates").set(validConfig));
  await assertSucceeds(
    adminDb.collection("app_config").doc("updates").set({
      ...validConfig,
      mandatory: false,
    })
  );

  // Admin cannot set invalid non-bool mandatory type
  await assertFails(
    adminDb.collection("app_config").doc("updates").set({
      ...validConfig,
      mandatory: "yes",
    })
  );

  // Signed-in user can read the published update config
  await assertSucceeds(aliceDb.collection("app_config").doc("updates").get());

  // Standard user cannot overwrite or delete it; admin cannot inject ghost fields
  await assertFails(
    aliceDb.collection("app_config").doc("updates").update({ latestVersionCode: 99 })
  );
  await assertFails(adminDb.collection("app_config").doc("updates").delete());
  await assertFails(
    adminDb.collection("app_config").doc("updates").set({
      ...validConfig,
      ghostField: "bad",
    })
  );
});

