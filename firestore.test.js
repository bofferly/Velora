const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_velora_1";
const BOB_UID = "bob_velora_2";
const ADMIN_EMAIL = "bofferlyofficial@gmail.com";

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

test("Unauthenticated users cannot read or write Velora collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("liveRooms").where("status", "==", "LIVE").get());
  await assertFails(unauth.collection("userProfiles").where("profileVisible", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("wallets").doc(ALICE_UID).get());
});

test("Private PII isolation: user cannot read another user's private doc", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      termsAccepted: true,
      privacyAccepted: true,
      ageVerified: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("User profile prevents self role escalation and shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  const validProfile = {
    userId: ALICE_UID,
    numericId: "10042881",
    username: "alice_luxe",
    displayName: "Alice Luxe",
    bio: "Late night vinyl & voice.",
    country: "UK",
    language: "English",
    role: "USER",
    level: 1,
    xp: 0,
    vipTier: "NONE",
    followersCount: 0,
    followingCount: 0,
    giftsReceivedCount: 0,
    onlineStatus: "online",
    profileVisible: true,
    hostApproved: false,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("userProfiles").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(
    aliceDb.collection("userProfiles").doc(ALICE_UID).update({
      bio: "Updated bio!",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Role escalation denied
  await assertFails(
    aliceDb.collection("userProfiles").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Shadow field denied
  await assertFails(
    aliceDb.collection("userProfiles").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Direct self-create as ADMIN denied
  await assertFails(
    aliceDb.collection("userProfiles").doc(BOB_UID).set({
      ...validProfile,
      userId: BOB_UID,
      role: "ADMIN",
    })
  );
  // Public filtered query succeeds, unfiltered fails
  await assertSucceeds(aliceDb.collection("userProfiles").where("profileVisible", "==", true).get());
  await assertFails(aliceDb.collection("userProfiles").get());
});

test("Wallets are strictly read-only for clients", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      coinBalance: 999999,
      bonusBalance: 0,
      updatedAt: ts,
    })
  );
});

test("Live room lifecycle, seats, and chat align with rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("liveRooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "Alice Luxe",
      title: "Midnight Jazz Lounge",
      category: "Music",
      coverKey: "lounge",
      privateRoom: false,
      seatCount: 8,
      status: "LIVE",
      participantCount: 1,
      language: "English",
      country: "UK",
      liveKitRoomName: "velora_room_1",
      moderatorIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds, unfiltered fails
  await assertSucceeds(aliceDb.collection("liveRooms").where("status", "==", "LIVE").get());
  await assertFails(aliceDb.collection("liveRooms").get());

  // Host initializes seat 0
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc("room_1").collection("seats").doc("0").set({
      roomId: "room_1",
      roomHostId: ALICE_UID,
      seatIndex: 0,
      occupied: true,
      userId: ALICE_UID,
      username: "Alice Luxe",
      muted: false,
      speaking: false,
      seatRole: "HOST",
      updatedAt: ts,
    })
  );

  // Bob sends chat message (GIFT spoof denied)
  await assertSucceeds(
    bobDb.collection("liveRooms").doc("room_1").collection("messages").doc("msg_1").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Great room vibe!",
      messageType: "CHAT",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("liveRooms").doc("room_1").collection("messages").doc("msg_2").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Fake gift!",
      messageType: "GIFT",
      createdAt: ts,
    })
  );

  // Close room (terminal lock blocks Bob)
  await assertFails(bobDb.collection("liveRooms").doc("room_1").update({ status: "CLOSED", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(aliceDb.collection("liveRooms").doc("room_1").update({ status: "CLOSED", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("liveRooms").doc("room_1").update({ status: "LIVE", updatedAt: new Date(Date.now() - 500) }));
});

test("Email spoofing test: unverified admin email denied", async () => {
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext("real_admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(spoofAdmin.collection("adminAuditLogs").get());
  await assertSucceeds(realAdmin.collection("adminAuditLogs").get());
});
