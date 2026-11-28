const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_UID = "super_admin_1";
const CONTENT_UID = "content_mgr_2";
const NOTIF_UID = "notif_mgr_3";
const ALICE_UID = "alice_user_4";
const BOB_UID = "bob_user_5";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

async function seedBootstrapSuperAdmin() {
  const db = testEnv.authenticatedContext(SUPER_UID).firestore();
  const batch = db.batch();
  const now = pastDate();
  batch.set(db.collection("platform_meta").doc("bootstrap"), {
    claimed: true,
    superAdminUid: SUPER_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(db.collection("admins").doc(SUPER_UID), {
    uid: SUPER_UID,
    email: "super@hanyartsira.org",
    displayName: "Super Admin",
    role: "SUPER_ADMIN",
    active: true,
    passcodeHash: "hash_0123456789abcdef0123456789abcdef",
    passcodeSalt: "salt_0123456789abcdef",
    createdBy: SUPER_UID,
    createdAt: now,
    updatedAt: now,
  });
  await batch.commit();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("scholars").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("audios").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("videos").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("platform_meta").doc("bootstrap").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      status: "ACTIVE",
      preferredLanguage: "en",
      totalPlays: 0,
      totalDownloads: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Atomic initial Super Admin bootstrap succeeds once and blocks subsequent claims", async () => {
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  // Standalone admin creation without bootstrap lock fails
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "SUPER_ADMIN",
      active: true,
      passcodeHash: "hash_0123456789abcdef0123456789abcdef",
      passcodeSalt: "salt_0123456789abcdef",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Atomic batch succeeds for first Super Admin
  await assertSucceeds(seedBootstrapSuperAdmin());

  // Second claim attempt fails
  const batch2 = aliceDb.batch();
  batch2.set(aliceDb.collection("platform_meta").doc("bootstrap"), {
    claimed: true,
    superAdminUid: ALICE_UID,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  batch2.set(aliceDb.collection("admins").doc(ALICE_UID), {
    uid: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice",
    role: "SUPER_ADMIN",
    active: true,
    passcodeHash: "hash_0123456789abcdef0123456789abcdef",
    passcodeSalt: "salt_0123456789abcdef",
    createdBy: ALICE_UID,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertFails(batch2.commit());
});

test("Super Admin creates Content Manager & Notification Manager; RBAC bounds enforced", async () => {
  await seedBootstrapSuperAdmin();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const contentDb = testEnv.authenticatedContext(CONTENT_UID).firestore();
  const notifDb = testEnv.authenticatedContext(NOTIF_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    superDb.collection("admins").doc(CONTENT_UID).set({
      uid: CONTENT_UID,
      email: "content@hanyartsira.org",
      displayName: "Content Manager",
      role: "CONTENT_MANAGER",
      active: true,
      passcodeHash: "hash_0123456789abcdef0123456789abcdef",
      passcodeSalt: "salt_0123456789abcdef",
      createdBy: SUPER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    superDb.collection("admins").doc(NOTIF_UID).set({
      uid: NOTIF_UID,
      email: "notif@hanyartsira.org",
      displayName: "Notification Manager",
      role: "NOTIFICATION_MANAGER",
      active: true,
      passcodeHash: "hash_0123456789abcdef0123456789abcdef",
      passcodeSalt: "salt_0123456789abcdef",
      createdBy: SUPER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Content manager can create Scholar and Published Audio, but CANNOT create Notification or Admin
  await assertSucceeds(
    contentDb.collection("scholars").doc("scholar_1").set({
      name: "Sheikh Ahmad",
      bio: "Islamic scholar",
      description: "Detailed biography",
      categories: ["Tafsir"],
      featured: true,
      active: true,
      status: "PUBLISHED",
      createdBy: CONTENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    contentDb.collection("notifications").doc("notif_1").set({
      title: "Hello",
      body: "Body",
      type: "ANNOUNCEMENT",
      targetType: "ALL",
      status: "SENT",
      createdBy: CONTENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notification manager can send Notification, CANNOT create Scholar
  await assertSucceeds(
    notifDb.collection("notifications").doc("notif_1").set({
      title: "New Lecture",
      body: "Listen now",
      type: "NEW_AUDIO",
      targetType: "ALL",
      status: "SENT",
      createdBy: NOTIF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    notifDb.collection("scholars").doc("scholar_2").set({
      name: "Sheikh Two",
      bio: "Bio",
      description: "Desc",
      categories: [],
      featured: false,
      active: true,
      status: "PUBLISHED",
      createdBy: NOTIF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot create scholar or read draft scholar
  await assertSucceeds(
    contentDb.collection("scholars").doc("scholar_draft").set({
      name: "Draft Scholar",
      bio: "Bio",
      description: "Desc",
      categories: [],
      featured: false,
      active: true,
      status: "DRAFT",
      createdBy: CONTENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("scholars").doc("scholar_draft").get());
  await assertSucceeds(aliceDb.collection("scholars").where("status", "==", "PUBLISHED").get());
  await assertFails(aliceDb.collection("scholars").get());
});

test("Audio & Video publish, +1 counter increment, and shadow-field rejection", async () => {
  await seedBootstrapSuperAdmin();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(10000);

  await superDb.collection("scholars").doc("sch_1").set({
    name: "Scholar One",
    bio: "Bio",
    description: "Desc",
    categories: ["Fiqh"],
    featured: true,
    active: true,
    status: "PUBLISHED",
    createdBy: SUPER_UID,
    createdAt: now,
    updatedAt: now,
  });

  // Reject payload containing `@DocumentId` "id" field
  await assertFails(
    superDb.collection("audios").doc("aud_bad").set({
      id: "aud_bad",
      title: "Bad Audio",
      scholarId: "sch_1",
      scholarName: "Scholar One",
      audioUrl: "https://example.com/a.mp3",
      durationSeconds: 120,
      fileSizeBytes: 1024,
      featured: true,
      status: "PUBLISHED",
      sortOrder: 0,
      playCount: 0,
      downloadCount: 0,
      createdBy: SUPER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    superDb.collection("audios").doc("aud_1").set({
      title: "Tafsir Lecture",
      description: "Full tafsir",
      scholarId: "sch_1",
      scholarName: "Scholar One",
      audioUrl: "https://example.com/a.mp3",
      durationSeconds: 600,
      fileSizeBytes: 4096000,
      featured: true,
      status: "PUBLISHED",
      sortOrder: 1,
      playCount: 0,
      downloadCount: 0,
      createdBy: SUPER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User can increment playCount by +1 only
  await assertSucceeds(
    aliceDb.collection("audios").doc("aud_1").update({
      playCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // User cannot jump playCount by +10 or tamper with title
  await assertFails(
    aliceDb.collection("audios").doc("aud_1").update({
      playCount: 11,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("audios").doc("aud_1").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

test("User profile PII isolation and library subcollection ownership", async () => {
  await seedBootstrapSuperAdmin();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "ACTIVE",
      preferredLanguage: "ha",
      totalPlays: 0,
      totalDownloads: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or list Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Super Admin can read users and suspend Alice
  await assertSucceeds(superDb.collection("users").get());
  await assertSucceeds(
    superDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot un-suspend herself
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );

  // Library subcollection isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("aud_1").set({
      mediaId: "aud_1",
      mediaType: "AUDIO",
      title: "Tafsir Lecture",
      scholarName: "Scholar One",
      favorite: true,
      lastPositionMs: 12000,
      durationMs: 600000,
      downloaded: false,
      playCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("library").get());
});
