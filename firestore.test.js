const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("User profile: owner can create/read/update allowed fields, cannot inject billing fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Cyber",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Shadow update with paid entitlement field MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read Alice's profile, entitlement, or payments", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    });
    await adminDb.collection("entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "PRO",
      subscriptionStatus: "active",
      cancelAtPeriodEnd: false,
      updatedAt: ts,
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      eventType: "checkout.session.completed",
      plan: "PRO",
      amountTotal: 1200,
      currency: "usd",
      status: "paid",
      createdAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("entitlements").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("payments").get());
});

test("Entitlements & payments: owner can read own, CANNOT create, update, or delete", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await adminDb.collection("entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "FREE",
      subscriptionStatus: "none",
      cancelAtPeriodEnd: false,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("entitlements").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("entitlements").get());
  await assertFails(
    aliceDb.collection("entitlements").doc(ALICE_UID).update({ plan: "PREMIUM" })
  );
  await assertFails(
    aliceDb.collection("entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "PREMIUM",
      subscriptionStatus: "active",
      cancelAtPeriodEnd: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("fake_pay").set({
      eventType: "checkout.session.completed",
      plan: "PREMIUM",
      amountTotal: 0,
      currency: "usd",
      status: "paid",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("stripeEvents ledger: denied to all clients", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("stripeEvents").doc("evt_123").get());
  await assertFails(
    aliceDb.collection("stripeEvents").doc("evt_123").set({
      eventType: "checkout.session.completed",
      processedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Saved scan summaries: owner can create, list, and delete; future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const validTs = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").set({
      userId: ALICE_UID,
      label: "Bio Check",
      overallScore: 64,
      executiveSummary: "Moderate exposure from location tags.",
      directCount: 3,
      inferredCount: 2,
      demoFlag: false,
      modelUsed: "gemini-4-hydrogen",
      createdAt: validTs,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scans").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_future").set({
      userId: ALICE_UID,
      label: "Future Tamper",
      overallScore: 10,
      executiveSummary: "Tampered timestamp",
      directCount: 0,
      inferredCount: 0,
      demoFlag: false,
      modelUsed: "gemini-4-hydrogen",
      createdAt: new Date(Date.now() + 60000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").delete());
});
