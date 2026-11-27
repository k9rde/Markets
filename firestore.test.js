const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_other_store";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validItemPayload(uid, overrides = {}) {
  const now = Date.now();
  const prod = now - 7 * 24 * 60 * 60 * 1000;
  const exp = now + 10 * 24 * 60 * 60 * 1000;
  const ts = new Date(now - 1000);
  return {
    userId: uid,
    name: "جبن أبيض طازج",
    barcode: "6281001234567",
    category: "CHEESE",
    unit: "عبوة",
    quantity: 24,
    minStock: 10,
    costPrice: 4.5,
    sellingPrice: 6.0,
    productionDateMillis: prod,
    expirationDateMillis: exp,
    batchNumber: "LOT-2026-A",
    supplierName: "المراعي",
    notes: "ثلاجة رقم ٢",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLogPayload(uid, itemId = "item_1", overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: uid,
    itemId,
    itemName: "جبن أبيض طازج",
    barcode: "6281001234567",
    actionType: "COUNT",
    previousQty: 24,
    newQty: 22,
    difference: -2,
    note: "جرد مسائي",
    createdAt: ts,
    ...overrides,
  };
}

function validDebtPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: uid,
    personName: "أحمد علي",
    phoneNumber: "07701234567",
    debtType: "CUSTOMER_OWES_US",
    totalAmount: 50000,
    paidAmount: 10000,
    dueDateMillis: Date.now() + 7 * 24 * 60 * 60 * 1000,
    notes: "مسحوبات أسبوعية",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validExpensePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "فاتورة الكهرباء للمتجر",
    category: "UTILITIES",
    amount: 75000,
    expenseDateMillis: Date.now(),
    notes: "شهر نوفمبر",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated user: denied all reads and writes across inventory, logs, and debts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").set(
      validItemPayload(ALICE_UID)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("audit_logs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("debts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set(
      validDebtPayload(ALICE_UID)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set(
      validExpensePayload(ALICE_UID)
    )
  );
});

test("Authenticated owner: valid inventory create with new departments, updates, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1");

  await assertSucceeds(itemRef.set(validItemPayload(ALICE_UID, { category: "SWEETS" })));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_2").set(
      validItemPayload(ALICE_UID, { category: "SOFT_DRINKS" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_3").set(
      validItemPayload(ALICE_UID, { category: "NATURAL_DRINKS" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_4").set(
      validItemPayload(ALICE_UID, { category: "FROZEN" })
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").get()
  );

  await assertSucceeds(
    itemRef.update({
      quantity: 22,
      lastCountedAtMillis: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(itemRef.delete());
});

test("Debts ledger: owner can create, list, record payment, edit, and delete; invalid bounds rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const debtRef = aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1");

  await assertSucceeds(debtRef.set(validDebtPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("debts").get());

  // Partial payment update
  await assertSucceeds(
    debtRef.update({
      paidAmount: 30000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Full edit
  await assertSucceeds(
    debtRef.update({
      notes: "تم الاتفاق على السداد غداً",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject paidAmount > totalAmount
  await assertFails(
    debtRef.update({
      paidAmount: 60000,
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    debtRef.update({
      createdAt: new Date(Date.now() - 50),
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Reject invalid debtType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_bad").set(
      validDebtPayload(ALICE_UID, { debtType: "INVALID" })
    )
  );

  await assertSucceeds(debtRef.delete());
});

test("Cross-user isolation: Bob cannot read or write Alice's inventory, logs, or debts", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1")
      .set(validItemPayload(ALICE_UID));
    await ctx.firestore()
      .collection("users").doc(ALICE_UID).collection("debts").doc("debt_1")
      .set(validDebtPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paidAmount: 50000,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").delete());
});

test("Expenses ledger: owner CRUD succeeds, invalid amounts/categories rejected, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const expRef = aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1");

  await assertSucceeds(expRef.set(validExpensePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("expenses").get());

  await assertSucceeds(
    expRef.update({
      title: "فاتورة الكهرباء والمولد",
      amount: 85000,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject zero or negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_zero").set(
      validExpensePayload(ALICE_UID, { amount: 0 })
    )
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_bad_cat").set(
      validExpensePayload(ALICE_UID, { category: "LUXURY" })
    )
  );

  // Reject immutable createdAt mutation
  await assertFails(
    expRef.update({
      createdAt: new Date(Date.now() - 50),
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").delete());

  await assertSucceeds(expRef.delete());
});
