const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_racer_123";
const BOB_UID = "bob_racer_456";
const ADMIN_UID = "admin_talha_001";
const ADMIN_EMAIL = "talhasajidh3@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Talha GT",
    email: "talha@example.com",
    selectedCar: "VELOCE_GT",
    selectedPaint: "CRIMSON",
    selectedEnvironment: "ALPINE_DAY",
    selectedRaceMode: "RACE_3_LAPS",
    steeringMode: "BUTTONS",
    soundEnabled: true,
    autoDayNightCycle: false,
    coins: 48500,
    diamonds: 120,
    trophies: 1450,
    wins: 3,
    totalRaces: 5,
    engineLevel: 0,
    turboLevel: 0,
    tiresLevel: 0,
    nitroLevel: 0,
    refitSpoiler: "GT_WING",
    refitWheels: "ALLOY_SILVER",
    refitExhaust: "QUAD_TITANIUM",
    refitLivery: "RACING_STRIPES",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validRacePayload(uid, timestamp = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    trackTitle: "Golden Bridge Sprint",
    raceMode: "BRIDGE_RACE",
    carName: "911 RSR GT",
    position: 1,
    earnedCoins: 5200,
    earnedDiamonds: 16,
    pvpDuel: false,
    bestLapMs: 74210,
    createdAt: timestamp,
  };
}

function validGameConfigPayload(timestamp = new Date(Date.now() - 1000)) {
  return {
    maintenanceMode: false,
    welcomeBonusCoins: 50000,
    rewardMultiplierPercent: 200,
    announcementTitle: "Double Coins Weekend",
    announcementBody: "Earn 2x coins across Highway and Bridge races!",
    featuredEventId: "route66_sunset",
    updatedByEmail: ADMIN_EMAIL,
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("game_config").doc("live_settings").get()
  );
  await assertFails(
    unauthDb.collection("admins").doc(ADMIN_UID).get()
  );
});

test("Owner: create profile and execute all 3 user update actions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Talha Apex",
      photoUrl: "https://example.com/avatar.png",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCar: "VENENO_HYPER",
      selectedPaint: "SAPPHIRE",
      refitSpoiler: "HYPER_CARBON",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 52000,
      diamonds: 136,
      trophies: 1495,
      wins: 4,
      totalRaces: 6,
      bestLapMs: 71800,
      engineLevel: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-admin user cannot set forceSignOutAt on their own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      forceSignOutAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-admin user cannot promote themselves to admin
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation & email spoofing rejection", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const created = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("raceHistory")
      .doc("race_1")
      .set(validRacePayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed admin email with email_verified = false MUST be rejected!
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(
    spoofedAdminDb
      .collection("game_config")
      .doc("live_settings")
      .set(validGameConfigPayload())
  );

  // Another verified non-owner email MUST also be rejected from admin operations!
  const otherUserDb = testEnv
    .authenticatedContext("other_verified_uid", {
      email: "someone.else@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(otherUserDb.collection("users").get());
  await assertFails(
    otherUserDb
      .collection("game_config")
      .doc("live_settings")
      .set(validGameConfigPayload())
  );
  await assertFails(
    otherUserDb.collection("admins").doc("other_verified_uid").set({
      uid: "other_verified_uid",
      email: "someone.else@gmail.com",
      role: "SUPER_ADMIN",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Verified Admin: can list users, grant player coins/cars, and manage live game_config", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const created = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Admin can list all players
  await assertSucceeds(adminDb.collection("users").get());

  // Admin Action 4: Grant coins, diamonds, and unlock Veneno Hyper
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      coins: 120000,
      diamonds: 500,
      selectedCar: "VENENO_HYPER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot tamper with immutable createdAt
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin creates and updates live game_config including globalSignOutBefore
  const createdCfg = new Date(Date.now() - 5000);
  await assertSucceeds(
    adminDb
      .collection("game_config")
      .doc("live_settings")
      .set(validGameConfigPayload(createdCfg))
  );
  await assertSucceeds(
    adminDb
      .collection("game_config")
      .doc("live_settings")
      .update({
        rewardMultiplierPercent: 250,
        maintenanceMode: false,
        announcementTitle: "Turbo Boost Weekend",
        globalSignOutBefore: new Date(Date.now() - 600),
        updatedByEmail: ADMIN_EMAIL,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Admin can trigger forceSignOutAt for an individual player
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      forceSignOutAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Even owner cannot create extra admins (strictly owner-only)
  await assertFails(
    adminDb.collection("admins").doc("second_admin").set({
      uid: "second_admin",
      email: "second@gmail.com",
      role: "MODERATOR",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Admin can configure HTTPS hosted checkout URL (non-HTTPS rejected)
  await assertSucceeds(
    adminDb.collection("game_config").doc("live_settings").update({
      paymentEnabled: true,
      paymentProviderLabel: "Official Merchant Pay",
      paymentDisplayAlias: "Apex Drive Store",
      paymentCheckoutUrl: "https://pay.example.com/apex-drive",
      updatedByEmail: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    adminDb.collection("game_config").doc("live_settings").update({
      paymentCheckoutUrl: "http://insecure.example.com",
      updatedByEmail: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Player can submit a PENDING payment order, cannot self-approve, cannot list others' orders
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderTime = new Date(Date.now() - 300);
  await assertSucceeds(
    aliceDb.collection("payment_orders").doc("order_1").set({
      userId: ALICE_UID,
      playerName: "Talha GT",
      playerEmail: "talha@example.com",
      packId: "PACK_STARTER",
      packTitle: "Starter Pack (50k Coins + 100 Diamonds)",
      amountPkr: 250,
      coinsReward: 50000,
      diamondsReward: 100,
      transactionRef: "TRX99887766",
      paymentChannelLabel: "Official Merchant Pay",
      status: "PENDING",
      createdAt: orderTime,
      updatedAt: orderTime,
    })
  );
  await assertFails(
    aliceDb.collection("payment_orders").doc("order_cheat").set({
      userId: ALICE_UID,
      playerName: "Talha GT",
      packId: "PACK_STARTER",
      packTitle: "Starter Pack",
      amountPkr: 250,
      coinsReward: 50000,
      diamondsReward: 100,
      transactionRef: "TRX99887767",
      paymentChannelLabel: "Official Merchant Pay",
      status: "APPROVED",
      createdAt: orderTime,
      updatedAt: orderTime,
    })
  );
  await assertFails(
    aliceDb.collection("payment_orders").doc("order_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner approves order in Admin Panel
  await assertSucceeds(
    adminDb.collection("payment_orders").doc("order_1").update({
      status: "APPROVED",
      adminNote: "Verified merchant settlement",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Non-admin player can read specific game_config doc, but cannot list or modify it
  await assertSucceeds(aliceDb.collection("game_config").doc("live_settings").get());
  await assertFails(aliceDb.collection("game_config").get());
  await assertFails(
    aliceDb.collection("game_config").doc("live_settings").update({
      rewardMultiplierPercent: 500,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});
