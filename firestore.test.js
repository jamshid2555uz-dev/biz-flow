const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";
const BIZ_ALICE = "biz_alice_1";
const BIZ_BOB = "biz_bob_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

async function seedBusinessFor(uid, businessId) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const now = pastDate(20000);
    await db.collection("users").doc(uid).set({
      userId: uid,
      displayName: uid === ALICE_UID ? "Alice Shop" : "Bob Barber",
      preferredLanguage: "uz",
      activeBusinessId: businessId,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("businesses").doc(businessId).set({
      ownerId: uid,
      name: uid === ALICE_UID ? "Alice Studio" : "Bob Barbershop",
      businessType: "BEAUTY_SALON",
      phone: "+998901234567",
      currency: "UZS",
      language: "uz",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("memberships").doc(`${businessId}_${uid}`).set({
      businessId,
      userId: uid,
      role: "OWNER",
      status: "ACTIVE",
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
  await seedBusinessFor(ALICE_UID, BIZ_ALICE);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("businesses").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("customers").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("orders").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("transactions").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("reminders").where("ownerId", "==", ALICE_UID).get());

  await assertFails(
    unauthDb.collection("customers").doc("cust_1").set({
      businessId: BIZ_ALICE,
      ownerId: ALICE_UID,
      name: "Anvar",
      phone: "+998901112233",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile & atomic business+membership onboarding batch succeed and reject spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aziza",
      email: "aziza@example.com",
      preferredLanguage: "uz",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Batch create business + membership + update user activeBusinessId (matches OnboardingRepository)
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("businesses").doc(BIZ_ALICE), {
    ownerId: ALICE_UID,
    name: "Aziza Salon",
    businessType: "BEAUTY_SALON",
    phone: "+998901234567",
    currency: "UZS",
    language: "uz",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("memberships").doc(`${BIZ_ALICE}_${ALICE_UID}`), {
    businessId: BIZ_ALICE,
    userId: ALICE_UID,
    role: "OWNER",
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    activeBusinessId: BIZ_ALICE,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Reject ghost field on user update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user profile creation
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Customer CRUD, validation bounds, and cross-business isolation", async () => {
  await seedBusinessFor(ALICE_UID, BIZ_ALICE);
  await seedBusinessFor(BOB_UID, BIZ_BOB);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Valid customer create (no @DocumentId id field, optional notes omitted)
  await assertSucceeds(
    aliceDb.collection("customers").doc("cust_1").set({
      businessId: BIZ_ALICE,
      ownerId: ALICE_UID,
      name: "Sardorbek",
      phone: "+998901112233",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("customers").doc("cust_1").update({
      name: "Sardorbek Karimov",
      notes: "VIP mijoz",
      updatedAt: pastDate(1000),
    })
  );

  // Reject creating customer in Bob's business
  await assertFails(
    aliceDb.collection("customers").doc("cust_hack").set({
      businessId: BIZ_BOB,
      ownerId: ALICE_UID,
      name: "Hacker",
      phone: "+998901112233",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("customers").doc("cust_future").set({
      businessId: BIZ_ALICE,
      ownerId: ALICE_UID,
      name: "Future",
      phone: "+998901112233",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: now,
    })
  );

  // Reject Bob reading or updating Alice's customer
  await assertFails(bobDb.collection("customers").doc("cust_1").get());
  await assertFails(
    bobDb.collection("customers").doc("cust_1").update({
      name: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("customers").where("ownerId", "==", ALICE_UID).where("businessId", "==", BIZ_ALICE).get()
  );
  await assertFails(aliceDb.collection("customers").get());
});

test("Atomic Order + Customer + Initial Payment batch, status transitions & terminal locking", async () => {
  await seedBusinessFor(ALICE_UID, BIZ_ALICE);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(10000);
  const due = Date.now() + 86400000;

  // Atomic batch: create customer + create order + create initial payment transaction
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("customers").doc("cust_new"), {
    businessId: BIZ_ALICE,
    ownerId: ALICE_UID,
    name: "Dilnoza",
    phone: "+998935554433",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("orders").doc("ord_1"), {
    businessId: BIZ_ALICE,
    ownerId: ALICE_UID,
    customerId: "cust_new",
    customerName: "Dilnoza",
    serviceName: "Tozalash xizmati",
    unitPrice: 200000,
    quantity: 2,
    totalAmount: 400000,
    paidAmount: 150000,
    remainingAmount: 250000,
    status: "NEW",
    orderDateMillis: Date.now() - 1000,
    dueDateMillis: due,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("transactions").doc("tx_1"), {
    businessId: BIZ_ALICE,
    ownerId: ALICE_UID,
    type: "INCOME",
    amount: 150000,
    paymentMethod: "CARD",
    transactionDateMillis: Date.now() - 1000,
    orderId: "ord_1",
    orderTitle: "Tozalash xizmati",
    customerName: "Dilnoza",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Transition NEW -> IN_PROGRESS -> COMPLETED
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(2000),
    })
  );

  // Completed order allows remaining payment settlement
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      paidAmount: 400000,
      remainingAmount: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Completed order rejects status regression or serviceName tamper
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "NEW",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      serviceName: "Tampered",
      updatedAt: pastDate(500),
    })
  );

  // Cancelled order is permanently locked
  await aliceDb.collection("orders").doc("ord_cancel").set({
    businessId: BIZ_ALICE,
    ownerId: ALICE_UID,
    customerId: "cust_new",
    customerName: "Dilnoza",
    serviceName: "Oyna yuvish",
    unitPrice: 100000,
    quantity: 1,
    totalAmount: 100000,
    paidAmount: 0,
    remainingAmount: 100000,
    status: "NEW",
    orderDateMillis: Date.now() - 1000,
    dueDateMillis: due,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_cancel").update({
      status: "CANCELLED",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_cancel").update({
      notes: "Should fail",
      updatedAt: pastDate(200),
    })
  );

  // Transactions cannot be updated or deleted
  await assertFails(
    aliceDb.collection("transactions").doc("tx_1").update({
      amount: 999999,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(aliceDb.collection("transactions").doc("tx_1").delete());
});

test("Reminders CRUD and cross-user isolation", async () => {
  await seedBusinessFor(ALICE_UID, BIZ_ALICE);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("reminders").doc("rem_1").set({
      businessId: BIZ_ALICE,
      ownerId: ALICE_UID,
      type: "PAYMENT_DUE",
      title: "Qoldiq to'lovni eslatish",
      remindAtMillis: Date.now() + 3600000,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("reminders").doc("rem_1").update({
      completed: true,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(bobDb.collection("reminders").doc("rem_1").get());
  await assertFails(bobDb.collection("reminders").doc("rem_1").delete());
  await assertSucceeds(aliceDb.collection("reminders").doc("rem_1").delete());
});
