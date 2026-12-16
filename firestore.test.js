const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_explorer_1";
const BOB_UID = "bob_explorer_2";
const EVE_UID = "eve_stranger_3";
const APP_VERSION = "1.0.0";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function futureDate(msOffset = 300000) {
  return new Date(Date.now() + msOffset);
}

function userProfilePayload(uid, nickname = "Cesur Kartal", freeChatEnabled = false) {
  const now = pastDate(2000);
  return {
    userId: uid,
    nickname,
    avatarId: "avatar_kaan",
    online: true,
    appVersion: APP_VERSION,
    onlineEnabled: true,
    freeChatEnabled,
    dailyLimitMinutes: 30,
    lastSeenAt: now,
    createdAt: now,
    updatedAt: now,
  };
}

function sortedChatId(u1, u2) {
  return u1 < u2 ? `${u1}__${u2}` : `${u2}__${u1}`;
}

async function seedMutualFriends(aliceName = "Cesur Kartal", bobName = "Hızlı Tilki", aliceFreeChat = false) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const now = pastDate(5000);
    await adminDb.collection("users").doc(ALICE_UID).set(userProfilePayload(ALICE_UID, aliceName, aliceFreeChat));
    await adminDb.collection("users").doc(BOB_UID).set(userProfilePayload(BOB_UID, bobName, false));
    await adminDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      nickname: bobName,
      avatarId: "avatar_tilki",
      pairingId: "QR_12345678",
      confirmed: true,
      freeChatAllowed: false,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID).set({
      friendUid: ALICE_UID,
      nickname: aliceName,
      avatarId: "avatar_kaan",
      pairingId: "QR_12345678",
      confirmed: true,
      freeChatAllowed: false,
      createdAt: now,
      updatedAt: now,
    });
    const chatId = sortedChatId(ALICE_UID, BOB_UID);
    const [u1, u2] = ALICE_UID < BOB_UID ? [ALICE_UID, BOB_UID] : [BOB_UID, ALICE_UID];
    const [n1, n2] = ALICE_UID < BOB_UID ? [aliceName, bobName] : [bobName, aliceName];
    await adminDb.collection("chats").doc(chatId).set({
      memberUids: [u1, u2],
      uid1: u1,
      uid2: u2,
      uid1Name: n1,
      uid2Name: n2,
      lastMessagePreview: "Merhaba!",
      createdAt: now,
      updatedAt: now,
    });
  });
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(userProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("matchRooms").get());
  await assertFails(unauthDb.collection("friendPairings").doc("AN_kedi_tilki_panda").get());
});

test("User profile: owner CRUD succeeds, zero stranger search or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(userProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeChatEnabled: true,
      dailyLimitMinutes: 45,
      updatedAt: pastDate(500),
    })
  );

  // Stranger cannot list users, read Alice's profile, or inject ghost field
  await assertFails(eveDb.collection("users").get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    eveDb.collection("users").doc(EVE_UID).set({
      ...userProfilePayload(EVE_UID),
      email: "leak@example.com",
    })
  );
  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      online: false,
      updatedAt: futureDate(60000),
    })
  );
});

test("Two-sided parent-approved 3-animal friend pairing creates mutual friends & chat atomically", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(userProfilePayload(ALICE_UID, "Cesur Kartal")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(userProfilePayload(BOB_UID, "Hızlı Tilki")));

  const codeId = "AN_kedi_tilki_panda";
  const now = pastDate(2000);
  const exp = futureDate(300000);

  // 1. Parent A creates single-use 5-min 3-animal pairing code
  await assertSucceeds(
    aliceDb.collection("friendPairings").doc(codeId).set({
      codeType: "animals",
      creatorUid: ALICE_UID,
      creatorNickname: "Cesur Kartal",
      creatorAvatarId: "avatar_kaan",
      status: "open",
      expiresAt: exp,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Strangers cannot list friendPairings
  await assertFails(eveDb.collection("friendPairings").get());
  // Creator cannot self-join
  await assertFails(
    aliceDb.collection("friendPairings").doc(codeId).update({
      joinerUid: ALICE_UID,
      joinerNickname: "Cesur Kartal",
      joinerAvatarId: "avatar_kaan",
      status: "awaiting_creator",
      updatedAt: pastDate(1000),
    })
  );

  // 2. Parent B looks up exact code & sends confirmation request
  await assertSucceeds(bobDb.collection("friendPairings").doc(codeId).get());
  await assertSucceeds(
    bobDb.collection("friendPairings").doc(codeId).update({
      joinerUid: BOB_UID,
      joinerNickname: "Hızlı Tilki",
      joinerAvatarId: "avatar_tilki",
      status: "awaiting_creator",
      updatedAt: pastDate(1000),
    })
  );

  // Eve cannot hijack an already claimed code
  await assertFails(
    eveDb.collection("friendPairings").doc(codeId).update({
      joinerUid: EVE_UID,
      joinerNickname: "Korsan",
      joinerAvatarId: "avatar_panda",
      status: "awaiting_creator",
      updatedAt: pastDate(500),
    })
  );

  // 3. Parent A approves atomically in a WriteBatch
  const batch = aliceDb.batch();
  const pairingRef = aliceDb.collection("friendPairings").doc(codeId);
  const aliceFriendRef = aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID);
  const bobFriendRef = aliceDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID);
  const chatId = sortedChatId(ALICE_UID, BOB_UID);
  const [u1, u2] = ALICE_UID < BOB_UID ? [ALICE_UID, BOB_UID] : [BOB_UID, ALICE_UID];
  const [n1, n2] = ALICE_UID < BOB_UID ? ["Cesur Kartal", "Hızlı Tilki"] : ["Hızlı Tilki", "Cesur Kartal"];
  const chatRef = aliceDb.collection("chats").doc(chatId);

  const tApprove = pastDate(500);
  batch.update(pairingRef, { status: "completed", updatedAt: tApprove });
  batch.set(aliceFriendRef, {
    friendUid: BOB_UID,
    nickname: "Hızlı Tilki",
    avatarId: "avatar_tilki",
    pairingId: codeId,
    confirmed: true,
    freeChatAllowed: false,
    createdAt: tApprove,
    updatedAt: tApprove,
  });
  batch.set(bobFriendRef, {
    friendUid: ALICE_UID,
    nickname: "Cesur Kartal",
    avatarId: "avatar_kaan",
    pairingId: codeId,
    confirmed: true,
    freeChatAllowed: false,
    createdAt: tApprove,
    updatedAt: tApprove,
  });
  batch.set(chatRef, {
    memberUids: [u1, u2],
    uid1: u1,
    uid2: u2,
    uid1Name: n1,
    uid2Name: n2,
    lastMessagePreview: "Arkadaş oldunuz! 👋",
    createdAt: tApprove,
    updatedAt: tApprove,
  });

  await assertSucceeds(batch.commit());

  // Mutual friend read succeeds; stranger still denied
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).get());
  // Owner can list own friends cleanly (empty or populated)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
});

test("Safe chat: preset works for all friends; free_text requires parent unlock; messages immutable", async () => {
  await seedMutualFriends("Cesur Kartal", "Hızlı Tilki", false);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const chatId = sortedChatId(ALICE_UID, BOB_UID);
  const [u1, u2] = ALICE_UID < BOB_UID ? [ALICE_UID, BOB_UID] : [BOB_UID, ALICE_UID];

  // Preset message allowed by default
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m1").set({
      chatId,
      senderUid: ALICE_UID,
      senderNickname: "Cesur Kartal",
      memberUids: [u1, u2],
      messageType: "preset",
      body: "Haydi adaya uçalım! 🚀",
      createdAt: pastDate(500),
    })
  );

  // Free-text rejected while freeChatEnabled == false
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m2").set({
      chatId,
      senderUid: ALICE_UID,
      senderNickname: "Cesur Kartal",
      memberUids: [u1, u2],
      messageType: "free_text",
      body: "gizli mesaj",
      createdAt: pastDate(400),
    })
  );

  // Parent enables freeChatEnabled -> free_text succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeChatEnabled: true,
      updatedAt: pastDate(350),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m3").set({
      chatId,
      senderUid: ALICE_UID,
      senderNickname: "Cesur Kartal",
      memberUids: [u1, u2],
      messageType: "free_text",
      body: "Buluşalım mı yıldız kapısında?",
      createdAt: pastDate(300),
    })
  );

  // Message update forbidden (immutable history for parent audit)
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m3").update({
      body: "değiştirildi",
    })
  );

  // Client list query matches memberUids; unfiltered or Eve read denied
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").get()
  );
  await assertFails(
    eveDb.collection("chats").doc(chatId).collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("MatchRooms: version-locked matchmaking, 10s Bot backfill, friend invites, and live players sync", async () => {
  await seedMutualFriends();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(2000);

  // 1. Alice creates a public Quick Match room
  await assertSucceeds(
    aliceDb.collection("matchRooms").doc("room_pub_1").set({
      hostUid: ALICE_UID,
      hostNickname: "Cesur Kartal",
      hostAvatarId: "avatar_kaan",
      visibility: "public",
      status: "waiting",
      appVersion: APP_VERSION,
      botJoined: false,
      playerCount: 1,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Version-locked Quick Match query succeeds; unfiltered query fails
  await assertSucceeds(
    eveDb.collection("matchRooms")
      .where("visibility", "==", "public")
      .where("status", "==", "waiting")
      .where("appVersion", "==", APP_VERSION)
      .get()
  );
  await assertFails(eveDb.collection("matchRooms").get());

  // 2. Host adds Bot after 10s
  await assertSucceeds(
    aliceDb.collection("matchRooms").doc("room_pub_1").update({
      botJoined: true,
      status: "playing",
      playerCount: 2,
      updatedAt: pastDate(500),
    })
  );

  // Host writes own player doc & bot_explorer doc
  await assertSucceeds(
    aliceDb.collection("matchRooms").doc("room_pub_1").collection("players").doc(ALICE_UID).set({
      playerUid: ALICE_UID,
      nickname: "Cesur Kartal",
      avatarId: "avatar_kaan",
      botPlayer: false,
      memberUids: [ALICE_UID],
      x: 1.5,
      y: 0.2,
      z: -3.0,
      yawDeg: 180.0,
      starsCollected: 1,
      completed: false,
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("matchRooms").doc("room_pub_1").collection("players").doc("bot_explorer").set({
      playerUid: "bot_explorer",
      nickname: "Bot Robo-Kâşif",
      avatarId: "avatar_bot",
      botPlayer: true,
      memberUids: [ALICE_UID],
      x: 0.0,
      y: 0.2,
      z: -2.0,
      yawDeg: 180.0,
      starsCollected: 0,
      completed: false,
      updatedAt: pastDate(400),
    })
  );

  // Stranger cannot read or spoof into Alice's private playing room
  await assertFails(
    eveDb.collection("matchRooms").doc("room_pub_1").collection("players").doc(ALICE_UID).get()
  );

  // 3. Friend invite: approved friend allowed, stranger invite rejected
  await assertSucceeds(
    aliceDb.collection("matchRooms").doc("room_fr_1").set({
      hostUid: ALICE_UID,
      hostNickname: "Cesur Kartal",
      hostAvatarId: "avatar_kaan",
      invitedUid: BOB_UID,
      visibility: "friends",
      status: "waiting",
      appVersion: APP_VERSION,
      botJoined: false,
      playerCount: 1,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("matchRooms").doc("room_bad_fr").set({
      hostUid: ALICE_UID,
      hostNickname: "Cesur Kartal",
      hostAvatarId: "avatar_kaan",
      invitedUid: EVE_UID,
      visibility: "friends",
      status: "waiting",
      appVersion: APP_VERSION,
      botJoined: false,
      playerCount: 1,
      memberUids: [ALICE_UID, EVE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Friend joins friend room cleanly
  await assertSucceeds(
    bobDb.collection("matchRooms").doc("room_fr_1").update({
      guestUid: BOB_UID,
      guestNickname: "Hızlı Tilki",
      guestAvatarId: "avatar_tilki",
      status: "playing",
      playerCount: 2,
      updatedAt: pastDate(200),
    })
  );
});
