const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_123";
const BOB_UID = "bob_farmer_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validProfilePayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    farmName: "Sunmeadow Farm",
    coins: 120,
    xp: 0,
    level: 1,
    totalHarvests: 0,
    totalOrdersCompleted: 0,
    unlockedPlots: 4,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlotPayload(uid, plotIndex = 0, ts = pastDate()) {
  return {
    userId: uid,
    plotIndex,
    cropType: "WHEAT",
    plantedAtMs: Date.now() - 1000,
    growthDurationMs: 10000,
    watered: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAnimalPayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    species: "HEN",
    nickname: "Clover",
    happiness: 85,
    lastCollectedAtMs: Date.now() - 1000,
    productionDurationMs: 25000,
    fed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBarnItemPayload(uid, itemKey = "WHEAT", quantity = 5, ts = pastDate()) {
  return {
    userId: uid,
    itemKey,
    quantity,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validOrderPayload(uid, slotIndex = 0, ts = pastDate()) {
  return {
    userId: uid,
    slotIndex,
    customerName: "Baker Clara",
    title: "Fresh Morning Loaves",
    itemKey: "WHEAT",
    requiredQty: 3,
    rewardCoins: 45,
    rewardXp: 25,
    status: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any farm collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plots").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("animals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("FarmProfile: owner create, partial updates, rename, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Create valid profile (NO @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Get own profile succeeds; listing users collection fails
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Progress update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 180,
      xp: 40,
      level: 2,
      totalHarvests: 4,
      unlockedPlots: 5,
      updatedAt: pastDate(1000),
    })
  );

  // Rename action succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      farmName: "Golden Meadow",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 99999, updatedAt: pastDate(500) }));

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt tampering rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 210,
      updatedAt: futureDate(),
    })
  );

  // Out-of-range coins rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -10,
      updatedAt: pastDate(500),
    })
  );
});

test("FarmPlot: owner create, plant/water/harvest updates, list query, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const plotsRef = aliceDb.collection("users").doc(ALICE_UID).collection("plots");

  // Empty list succeeds on user-scoped subcollection
  await assertSucceeds(plotsRef.get());

  // Create plot_0
  await assertSucceeds(plotsRef.doc("plot_0").set(validPlotPayload(ALICE_UID, 0, created)));

  // Water plot partial update succeeds
  await assertSucceeds(
    plotsRef.doc("plot_0").update({
      watered: true,
      growthDurationMs: 5000,
      updatedAt: pastDate(1000),
    })
  );

  // Harvest (clear) plot partial update succeeds
  await assertSucceeds(
    plotsRef.doc("plot_0").update({
      cropType: "NONE",
      plantedAtMs: 0,
      growthDurationMs: 0,
      watered: false,
      updatedAt: pastDate(500),
    })
  );

  // Immutable plotIndex tampering rejected
  await assertFails(
    plotsRef.doc("plot_0").update({
      plotIndex: 5,
      updatedAt: pastDate(500),
    })
  );

  // Invalid cropType enum rejected
  await assertFails(
    plotsRef.doc("plot_1").set({
      ...validPlotPayload(ALICE_UID, 1, created),
      cropType: "MAGIC_BEAN",
    })
  );

  // Extra @DocumentId 'id' key rejected
  await assertFails(
    plotsRef.doc("plot_2").set({
      id: "plot_2",
      ...validPlotPayload(ALICE_UID, 2, created),
    })
  );

  // Cross-user list & update rejected
  const bobPlotsRef = bobDb.collection("users").doc(ALICE_UID).collection("plots");
  await assertFails(bobPlotsRef.get());
  await assertFails(bobPlotsRef.doc("plot_0").update({ watered: true, updatedAt: pastDate(500) }));
});

test("FarmAnimal: owner create, feed/collect updates, and species immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const animalsRef = aliceDb.collection("users").doc(ALICE_UID).collection("animals");

  await assertSucceeds(animalsRef.get());
  await assertSucceeds(animalsRef.doc("hen_1").set(validAnimalPayload(ALICE_UID, created)));

  // Feed and boost happiness
  await assertSucceeds(
    animalsRef.doc("hen_1").update({
      fed: true,
      happiness: 95,
      productionDurationMs: 12500,
      updatedAt: pastDate(1000),
    })
  );

  // Mutating immutable species rejected
  await assertFails(
    animalsRef.doc("hen_1").update({
      species: "COW",
      updatedAt: pastDate(500),
    })
  );

  // Happiness > 100 rejected
  await assertFails(
    animalsRef.doc("hen_1").update({
      happiness: 150,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("animals").get());
});

test("BarnItem: owner create, quantity updates, and doc ID key matching", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory");

  await assertSucceeds(invRef.get());
  await assertSucceeds(invRef.doc("WHEAT").set(validBarnItemPayload(ALICE_UID, "WHEAT", 5, created)));

  await assertSucceeds(
    invRef.doc("WHEAT").update({
      quantity: 8,
      updatedAt: pastDate(1000),
    })
  );

  // Mismatched doc ID vs itemKey rejected
  await assertFails(
    invRef.doc("CARROT").set(validBarnItemPayload(ALICE_UID, "WHEAT", 2, created))
  );

  // Negative quantity rejected
  await assertFails(
    invRef.doc("WHEAT").update({
      quantity: -1,
      updatedAt: pastDate(500),
    })
  );
});

test("MarketOrder: owner create, fulfill terminal state lock, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const ordersRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  await assertSucceeds(ordersRef.get());
  await assertSucceeds(ordersRef.doc("ord_1").set(validOrderPayload(ALICE_UID, 0, created)));

  // Creating already COMPLETED order rejected
  await assertFails(
    ordersRef.doc("ord_bad").set({
      ...validOrderPayload(ALICE_UID, 1, created),
      status: "COMPLETED",
    })
  );

  // Fulfilling OPEN -> COMPLETED succeeds
  await assertSucceeds(
    ordersRef.doc("ord_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: updating COMPLETED order rejected
  await assertFails(
    ordersRef.doc("ord_1").update({
      status: "OPEN",
      updatedAt: pastDate(500),
    })
  );

  // Owner can delete fulfilled order when rotating board; cross-user cannot
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").delete());
  await assertSucceeds(ordersRef.doc("ord_1").delete());
});
