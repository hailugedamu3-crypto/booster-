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
const ADMIN_UID = "admin_999";
const ADMIN_EMAIL = "yonigedamu92@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users are denied across all Boostora collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("platforms").get());
  await assertFails(unauthDb.collection("services").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User registration prevents role escalation and enforces strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-assigned admin role MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      email: "alice@example.com",
      language: "en",
      themeMode: "dark",
      role: "admin",
      status: "active",
      referralCode: "ALICE12",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid user profile create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      email: "alice@example.com",
      language: "en",
      themeMode: "dark",
      role: "user",
      status: "active",
      referralCode: "ALICE12",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user profile read and list MUST fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // User cannot escalate own role via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // User can update own language and themeMode
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "am",
      themeMode: "light",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Wallet prevents self-crediting and allows atomic order deduction + ledger creation", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("services").doc("svc_ig_promo").set({
      platformId: "instagram",
      platformName: "Instagram",
      category: "Followers",
      title: "Verified Creator Campaign Reach",
      titleAm: "የተረጋገጠ የፈጣሪ ዘመቻ",
      description: "Authorized creator discovery campaign.",
      descriptionAm: "የተፈቀደ የፈጣሪ ማስተዋወቂያ።",
      fulfillmentMethod: "authorized_api",
      pricePer1000Etb: 250.0,
      minQuantity: 100,
      maxQuantity: 10000,
      enabled: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableBalanceEtb: 500.0,
      totalDepositedEtb: 500.0,
      totalSpentEtb: 0.0,
      currency: "ETB",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Direct balance inflation MUST fail
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      availableBalanceEtb: 9999.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Order without wallet deduction MUST fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_free").set({
      orderNumber: "BST-1001",
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      platformId: "instagram",
      platformName: "Instagram",
      serviceId: "svc_ig_promo",
      serviceTitle: "Verified Creator Campaign Reach",
      category: "Followers",
      fulfillmentMethod: "authorized_api",
      targetUrl: "https://instagram.com/alice",
      quantity: 1000,
      unitPricePer1000Etb: 250.0,
      totalPriceEtb: 250.0,
      status: "Pending",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch: wallet deduction + order creation + transaction record succeeds
  const batch = aliceDb.batch();
  const txTime = new Date(Date.now() - 1000);
  batch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    availableBalanceEtb: 250.0,
    totalSpentEtb: 250.0,
    updatedAt: txTime,
  });
  batch.set(aliceDb.collection("orders").doc("ord_1001"), {
    orderNumber: "BST-1001",
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    platformId: "instagram",
    platformName: "Instagram",
    serviceId: "svc_ig_promo",
    serviceTitle: "Verified Creator Campaign Reach",
    category: "Followers",
    fulfillmentMethod: "authorized_api",
    targetUrl: "https://instagram.com/alice",
    quantity: 1000,
    unitPricePer1000Etb: 250.0,
    totalPriceEtb: 250.0,
    status: "Pending",
    createdAt: txTime,
    updatedAt: txTime,
  });
  batch.set(aliceDb.collection("transactions").doc("tx_1001"), {
    userId: ALICE_UID,
    type: "order_deduction",
    amountEtb: -250.0,
    balanceAfterEtb: 250.0,
    status: "Completed",
    referenceId: "ord_1001",
    description: "Order BST-1001",
    createdAt: txTime,
    updatedAt: txTime,
  });
  await assertSucceeds(batch.commit());

  // User-scoped list query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());
});

test("Ethiopian deposit workflow & admin authorization checks", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const unverifiedSpoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // User submits deposit in 'Pending verification'
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      provider: "Telebirr",
      providerAccountName: "Boostora PLC",
      providerAccountNumber: "0911000000",
      amountEtb: 1000.0,
      transactionRef: "TB-9823412",
      receiptNote: "Paid from 0911...",
      status: "Pending verification",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User CANNOT self-approve deposit
  await assertFails(
    aliceDb.collection("deposits").doc("dep_1").update({
      status: "Approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Email spoofing with email_verified: false MUST fail admin operations
  await assertFails(
    unverifiedSpoofAdminDb.collection("deposits").get()
  );

  // Verified admin CAN list and approve deposits
  await assertSucceeds(verifiedAdminDb.collection("deposits").get());
  await assertSucceeds(
    verifiedAdminDb.collection("deposits").doc("dep_1").update({
      status: "Approved",
      adminNote: "Verified in Telebirr",
      reviewedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: approved deposit cannot be re-updated
  await assertFails(
    verifiedAdminDb.collection("deposits").doc("dep_1").update({
      status: "Rejected",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Referral codes allow single-doc lookup, deny listing, and prevent self or duplicate referrals", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      email: "alice@example.com",
      language: "en",
      themeMode: "dark",
      role: "user",
      status: "active",
      referralCode: "BST_ALICE123",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("referralCodes").doc("BST_ALICE123").set({
      code: "BST_ALICE123",
      referrerUid: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob",
      email: "bob@example.com",
      language: "en",
      themeMode: "dark",
      role: "user",
      status: "active",
      referralCode: "BST_BOB456",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Listing referralCodes collection MUST fail; single-doc get succeeds
  await assertFails(bobDb.collection("referralCodes").get());
  await assertSucceeds(bobDb.collection("referralCodes").doc("BST_ALICE123").get());

  // Self-referral MUST fail
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE_UID).set({
      referrerUid: ALICE_UID,
      referredUid: ALICE_UID,
      referredEmail: "alice@example.com",
      referralCode: "BST_ALICE123",
      rewardAmountEtb: 0,
      status: "Pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid referral batch by Bob succeeds
  const batch = bobDb.batch();
  const t2 = new Date(Date.now() - 1000);
  batch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referrerUid: ALICE_UID,
    referredUid: BOB_UID,
    referredEmail: "bob@example.com",
    referralCode: "BST_ALICE123",
    rewardAmountEtb: 0,
    status: "Pending",
    createdAt: t2,
    updatedAt: t2,
  });
  batch.update(bobDb.collection("users").doc(BOB_UID), {
    referredBy: "BST_ALICE123",
    updatedAt: t2,
  });
  await assertSucceeds(batch.commit());

  // User cannot credit their own referral or modify referredBy again
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      referredBy: "BST_OTHER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("referrals").doc(BOB_UID).update({
      status: "Credited",
      rewardAmountEtb: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

