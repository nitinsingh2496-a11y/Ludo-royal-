const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_royal_123";
const BOB_UID = "bob_royal_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "RoyalAlice",
    avatar: "👑",
    preferredColor: "BLUE",
    coins: 12500,
    xp: 2400,
    gamesPlayed: 0,
    ludoWins: 0,
    saanpWins: 0,
    tokensCaptured: 0,
    soundEnabled: true,
    hapticsEnabled: true,
    dailySpinsLeft: 3,
    lastSpinDay: 0,
    lastChestClaimDay: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validMatchPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    mode: "VS_COMPUTER",
    playerColor: "GREEN",
    won: true,
    winnerName: "RoyalAlice",
    coinsDelta: 700,
    captures: 3,
    createdAt: now,
  };
}

function validLeaderboardPayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    visibility: "PUBLIC",
    displayName: "RoyalAlice",
    avatar: "👑",
    preferredColor: "BLUE",
    level: 12,
    totalWins: 5,
    coins: 12500,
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

// ==================== UNAUTHENTICATED DENIAL ====================

test("Unauthenticated user: denied on users, match_history, and leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("match_history").get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );
});

// ==================== USER PROFILE TESTS ====================

test("User profile: owner create, partial preference/spin/match updates succeed; ghost/immutable/cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching LudoFirestoreRepository.ensureProfileInitialized
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid Action 1: Update profile & preferred color
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "QueenAlice",
      avatar: "🦁",
      preferredColor: "YELLOW",
      soundEnabled: false,
      hapticsEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid Action 2: Record Daily Spin reward
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 13000,
      xp: 2425,
      dailySpinsLeft: 2,
      lastSpinDay: 20400,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid Action 3: Record Match completion
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gamesPlayed: 1,
      ludoWins: 1,
      saanpWins: 0,
      tokensCaptured: 3,
      coins: 13500,
      xp: 2545,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject invalid preferredColor enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredColor: "PURPLE",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacker",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "TimeTraveler",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

// ==================== MATCH HISTORY SUBCOLLECTION TESTS ====================

test("Match history: owner create & list succeed; update immutable; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty user-scoped subcollection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").limit(30).get()
  );

  // Valid create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("match_history")
      .doc("match_001")
      .set(validMatchPayload(ALICE_UID))
  );

  // Reject @DocumentId "id" injected into payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("match_history")
      .doc("match_002")
      .set({ ...validMatchPayload(ALICE_UID), id: "match_002" })
  );

  // Match history is immutable (update denied)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("match_history")
      .doc("match_001")
      .update({ won: false })
  );

  // Cross-user list & get denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("match_history").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("match_history")
      .doc("match_001")
      .get()
  );
});

// ==================== LEADERBOARD TESTS ====================

test("Leaderboard: owner create/update & filtered public list succeed; unfiltered query & cross-user write fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Owner checking non-existent leaderboard doc before first-time initialization must succeed
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());
  // Non-owner reading non-existent leaderboard doc must fail
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID, created))
  );

  // Partial update by owner succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "QueenAlice",
      avatar: "🦁",
      preferredColor: "GREEN",
      level: 14,
      totalWins: 8,
      coins: 15000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Signed-in Bob can query filtered PUBLIC leaderboard (matches Kotlin repository)
  await assertSucceeds(
    bobDb.collection("leaderboard").where("visibility", "==", "PUBLIC").limit(50).get()
  );

  // Unfiltered list query MUST be rejected (Rules Are Not Filters)
  await assertFails(bobDb.collection("leaderboard").get());

  // Cross-user leaderboard modification MUST be rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
