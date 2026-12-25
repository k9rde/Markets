const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_partner_editor";
const CHARLIE_UID = "charlie_partner_viewer";
const EVE_UID = "eve_outsider";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sha256Hex(input) {
  return crypto.createHash("sha256").update(input, "utf8").digest("hex");
}

function validItemPayload(storeOwnerUid, overrides = {}) {
  const now = Date.now();
  const prod = now - 7 * 24 * 60 * 60 * 1000;
  const exp = now + 10 * 24 * 60 * 60 * 1000;
  const ts = new Date(now - 1000);
  return {
    userId: storeOwnerUid,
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

function validLogPayload(storeOwnerUid, itemId = "item_1", overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: storeOwnerUid,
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

function validDebtPayload(storeOwnerUid, overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: storeOwnerUid,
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

function validExpensePayload(storeOwnerUid, overrides = {}) {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: storeOwnerUid,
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

function validStorePayload(ownerUid, ownerName = "أسواق الكرادة", overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    ownerUid,
    storeName: ownerName,
    currencySymbol: "د.ع",
    memberUids: [ownerUid],
    editorUids: [ownerUid],
    memberRoles: { [ownerUid]: "OWNER" },
    memberNames: { [ownerUid]: "صاحب الأسواق" },
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validInvitePayload(ownerUid, role = "EDITOR", overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    storeId: ownerUid,
    ownerUid,
    storeName: "أسواق الكرادة",
    role,
    codeHint: "ASW-••••-••••-9K2M",
    active: true,
    singleUse: true,
    usedByUid: "",
    expiresAtMillis: Date.now() + 24 * 60 * 60 * 1000,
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

test("Unauthenticated user: denied all reads and writes across stores, invites, inventory, logs, debts, and expenses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("stores").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("store_invites").doc(sha256Hex("ASW123::9999")).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").set(
      validItemPayload(ALICE_UID)
    )
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get());
});

test("Authenticated owner: valid inventory create, updates, debts, expenses, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1");

  await assertSucceeds(itemRef.set(validItemPayload(ALICE_UID, { category: "SWEETS" })));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertSucceeds(
    itemRef.update({
      quantity: 22,
      lastCountedAtMillis: Date.now() - 500,
      updatedByUid: ALICE_UID,
      updatedByName: "المالك",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(itemRef.delete());

  const debtRef = aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1");
  await assertSucceeds(debtRef.set(validDebtPayload(ALICE_UID)));
  await assertSucceeds(
    debtRef.update({
      paidAmount: 30000,
      updatedByUid: ALICE_UID,
      updatedByName: "المالك",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(debtRef.delete());

  const expRef = aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1");
  await assertSucceeds(expRef.set(validExpensePayload(ALICE_UID)));
  await assertSucceeds(expRef.delete());
});

test("Two-factor invite security: partner with exact code + PIN joins as EDITOR and syncs inventory/debts/logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  const inviteKey = sha256Hex("ASW7H9K2P4M8Q::482910");
  const wrongPinKey = sha256Hex("ASW7H9K2P4M8Q::000000");

  // Alice atomically initializes shared store + single-use EDITOR invite + existing item
  const storeRef = aliceDb.collection("stores").doc(ALICE_UID);
  const inviteRef = aliceDb.collection("store_invites").doc(inviteKey);
  const batch = aliceDb.batch();
  batch.set(storeRef, validStorePayload(ALICE_UID));
  batch.set(inviteRef, validInvitePayload(ALICE_UID, "EDITOR"));
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").set(
      validItemPayload(ALICE_UID)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set(
      validDebtPayload(ALICE_UID)
    )
  );

  // Wrong PIN yields non-existent invite
  const wrongSnap = await assertSucceeds(bobDb.collection("store_invites").doc(wrongPinKey).get());
  if (wrongSnap.exists) {
    throw new Error("Wrong PIN should not match any invite");
  }

  // Outsider cannot list invites
  await assertFails(eveDb.collection("store_invites").where("ownerUid", "==", ALICE_UID).get());

  // Bob cannot join without a valid inviteKey or by trying to elevate to OWNER
  await assertFails(
    bobDb.collection("stores").doc(ALICE_UID).update({
      memberUids: [ALICE_UID, BOB_UID],
      editorUids: [ALICE_UID, BOB_UID],
      memberRoles: { [ALICE_UID]: "OWNER", [BOB_UID]: "EDITOR" },
      memberNames: { [ALICE_UID]: "صاحب الأسواق", [BOB_UID]: "شريك محرر" },
      lastInviteKey: wrongPinKey,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob (non-member) MUST NOT be able to read Alice's store doc before joining (root cause fix!)
  await assertFails(bobDb.collection("stores").doc(ALICE_UID).get());

  // Bob atomically joins Alice's store using exact inviteKey, consumes single-use invite, and sets his active pointer
  // Uses FieldValue.arrayUnion / FieldPath-style dot updates just like InventoryRepository.joinStoreWithInvite
  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("stores").doc(ALICE_UID), {
    memberUids: [ALICE_UID, BOB_UID],
    editorUids: [ALICE_UID, BOB_UID],
    [`memberRoles.${BOB_UID}`]: "EDITOR",
    [`memberNames.${BOB_UID}`]: "شريك محرر",
    lastInviteKey: inviteKey,
    updatedAt: new Date(Date.now() - 200),
  });
  joinBatch.update(bobDb.collection("store_invites").doc(inviteKey), {
    active: false,
    usedByUid: BOB_UID,
    updatedAt: new Date(Date.now() - 200),
  });
  joinBatch.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    activeStoreId: ALICE_UID,
    role: "EDITOR",
    displayName: "شريك محرر",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(joinBatch.commit());

  // Charlie cannot reuse the consumed single-use invite!
  await assertFails(
    charlieDb.collection("stores").doc(ALICE_UID).update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      editorUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      memberRoles: { [ALICE_UID]: "OWNER", [BOB_UID]: "EDITOR", [CHARLIE_UID]: "EDITOR" },
      memberNames: { [ALICE_UID]: "صاحب الأسواق", [BOB_UID]: "شريك محرر", [CHARLIE_UID]: "متسلل" },
      lastInviteKey: inviteKey,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Bob (EDITOR) can read, create, update, stocktake, log, and delete in Alice's store
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_bob").set(
      validItemPayload(ALICE_UID, { updatedByUid: BOB_UID, updatedByName: "شريك محرر" })
    )
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_bob").set(
      validLogPayload(ALICE_UID, "item_bob", { updatedByUid: BOB_UID, updatedByName: "شريك محرر" })
    )
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paidAmount: 25000,
      updatedByUid: BOB_UID,
      updatedByName: "شريك محرر",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Eve (outsider) still completely blocked
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("debts").get());
});

test("VIEWER partner: can read everything in real time, strictly denied all writes and role escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const viewerInviteKey = sha256Hex("ASWVIEWER1234::778899");
  const initBatch = aliceDb.batch();
  initBatch.set(aliceDb.collection("stores").doc(ALICE_UID), validStorePayload(ALICE_UID, "أسواق الكرادة", { lastInviteKey: viewerInviteKey }));
  initBatch.set(aliceDb.collection("store_invites").doc(viewerInviteKey), validInvitePayload(ALICE_UID, "VIEWER"));
  await assertSucceeds(initBatch.commit());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").set(
      validItemPayload(ALICE_UID)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set(
      validDebtPayload(ALICE_UID)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set(
      validExpensePayload(ALICE_UID)
    )
  );

  // Charlie cannot self-promote to EDITOR when joining with a VIEWER invite
  await assertFails(
    charlieDb.collection("stores").doc(ALICE_UID).update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      editorUids: [ALICE_UID, CHARLIE_UID],
      [`memberRoles.${CHARLIE_UID}`]: "EDITOR",
      [`memberNames.${CHARLIE_UID}`]: "مشاهد",
      lastInviteKey: viewerInviteKey,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Charlie joins properly as VIEWER without reading stores/{ALICE_UID} first (and with matching lastInviteKey)
  const joinBatch = charlieDb.batch();
  joinBatch.update(charlieDb.collection("stores").doc(ALICE_UID), {
    memberUids: [ALICE_UID, CHARLIE_UID],
    [`memberRoles.${CHARLIE_UID}`]: "VIEWER",
    [`memberNames.${CHARLIE_UID}`]: "مشاهد",
    lastInviteKey: viewerInviteKey,
    updatedAt: new Date(Date.now() - 100),
  });
  joinBatch.update(charlieDb.collection("store_invites").doc(viewerInviteKey), {
    active: false,
    usedByUid: CHARLIE_UID,
    updatedAt: new Date(Date.now() - 100),
  });
  joinBatch.set(charlieDb.collection("users").doc(CHARLIE_UID), {
    userId: CHARLIE_UID,
    activeStoreId: ALICE_UID,
    role: "VIEWER",
    displayName: "مشاهد",
    updatedAt: new Date(Date.now() - 100),
  });
  await assertSucceeds(joinBatch.commit());

  // Charlie (VIEWER) CAN read all store collections
  await assertSucceeds(charlieDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertSucceeds(charlieDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
  await assertSucceeds(charlieDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertSucceeds(charlieDb.collection("users").doc(ALICE_UID).collection("expenses").get());

  // Charlie (VIEWER) is STRICTLY DENIED creating, updating, or deleting anything
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_bad").set(
      validItemPayload(ALICE_UID)
    )
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").update({
      quantity: 999,
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("item_1").delete()
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paidAmount: 50000,
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").delete()
  );

  // Owner Alice revokes Charlie -> Charlie immediately loses even read access!
  await assertSucceeds(
    aliceDb.collection("stores").doc(ALICE_UID).update({
      memberUids: [ALICE_UID],
      editorUids: [ALICE_UID],
      memberRoles: { [ALICE_UID]: "OWNER" },
      memberNames: { [ALICE_UID]: "صاحب الأسواق" },
      updatedAt: new Date(Date.now() - 25),
    })
  );
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("inventory_items").get());
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("debts").get());
});
