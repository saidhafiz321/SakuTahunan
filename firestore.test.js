const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/profile/settings`).get()
  );
  await assertFails(
    db.collection(`users/${ALICE_UID}/expenses`).doc("exp1").set({
      userId: ALICE_UID,
      title: "Kopi",
      amount: 25000,
      category: "HIBURAN",
      spendingType: "KEINGINAN",
      paymentMethod: "EWALLET",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner can create, update, list, and delete expenses; rejects invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Valid create (no @DocumentId `id` field, optional note omitted)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set({
      userId: ALICE_UID,
      title: "Makan siang nasi padang",
      amount: 35000,
      category: "MAKANAN",
      spendingType: "KEBUTUHAN",
      paymentMethod: "TUNAI",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      note: "Warung dekat kantor",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List own subcollection
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).get()
  );

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).update({
      title: "Makan siang spesial",
      amount: 45000,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(100),
    })
  );

  // Reject shadow ghost field on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_shadow`).set({
      userId: ALICE_UID,
      title: "Tes ghost",
      amount: 10000,
      category: "LAINNYA",
      spendingType: "KEINGINAN",
      paymentMethod: "TUNAI",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId `id` field inside document map
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_id`).set({
      id: "exp_id",
      userId: ALICE_UID,
      title: "Tes id",
      amount: 10000,
      category: "LAINNYA",
      spendingType: "KEINGINAN",
      paymentMethod: "TUNAI",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative amount
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_neg`).set({
      userId: ALICE_UID,
      title: "Minus",
      amount: -5000,
      category: "LAINNYA",
      spendingType: "KEINGINAN",
      paymentMethod: "TUNAI",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_future`).set({
      userId: ALICE_UID,
      title: "Masa depan",
      amount: 5000,
      category: "LAINNYA",
      spendingType: "KEINGINAN",
      paymentMethod: "TUNAI",
      dateKey: "2026-12-26",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 26,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).delete());
});

test("Cross-user access is denied across all collections", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${BOB_UID}/expenses/bob_1`).set({
      userId: BOB_UID,
      title: "Sewa Kos Bob",
      amount: 1500000,
      category: "HUNIAN",
      spendingType: "WAJIB",
      paymentMethod: "TRANSFER",
      dateKey: "2026-12-01",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 1,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/expenses/bob_1`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/expenses`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/expenses/bob_1`).update({
      title: "Dibajak",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/expenses/bob_1`).delete());
});

test("Settings, monthlyEvaluations, and recurringExpenses enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).set({
      userId: ALICE_UID,
      startYear: 2027,
      startMonth: 1,
      defaultMonthlyBudget: 5000000,
      cycleStartDay: 25,
      categoryBudgets: { MAKANAN: 1500000, HUNIAN: 1200000 },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid cycleStartDay > 28
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      cycleStartDay: 31,
      updatedAt: pastDate(500),
    })
  );

  // Reject wrong settings docId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/other`).set({
      userId: ALICE_UID,
      startYear: 2027,
      startMonth: 1,
      defaultMonthlyBudget: 5000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/monthlyEvaluations/2027-01`).set({
      userId: ALICE_UID,
      yearMonth: "2027-01",
      budgetOverride: 4500000,
      reflectionNote: "Awal tahun lebih disiplin masak sendiri.",
      focusGoal: "Kurangi jajan kopi di akhir pekan.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mismatched docId vs yearMonth
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/monthlyEvaluations/2027-02`).set({
      userId: ALICE_UID,
      yearMonth: "2027-03",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/recurringExpenses/rec_1`).set({
      userId: ALICE_UID,
      title: "Internet WiFi",
      amount: 350000,
      category: "TAGIHAN",
      spendingType: "WAJIB",
      paymentMethod: "TRANSFER",
      dueDay: 10,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/recurringExpenses/rec_1`).update({
      active: false,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/recurringExpenses/rec_30`).set({
      userId: ALICE_UID,
      title: "Cicilan Akhir Bulan",
      amount: 500000,
      category: "CICILAN",
      spendingType: "WAJIB",
      paymentMethod: "TRANSFER",
      dueDay: 30,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject dueDay > 31
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/recurringExpenses/rec_bad`).set({
      userId: ALICE_UID,
      title: "Listrik",
      amount: 250000,
      category: "TAGIHAN",
      spendingType: "WAJIB",
      paymentMethod: "TRANSFER",
      dueDay: 32,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Income records enforce ownership, valid enum category, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/incomes/inc_1`).set({
      userId: ALICE_UID,
      title: "Gaji Desember",
      amount: 10000000,
      category: "GAJI",
      paymentMethod: "TRANSFER",
      dateKey: "2026-12-25",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 25,
      note: "Transfer kantor",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/incomes`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/incomes/inc_1`).update({
      amount: 10500000,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/incomes`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/incomes/inc_1`).get());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/incomes/inc_bad`).set({
      userId: ALICE_UID,
      title: "Invalid",
      amount: 500000,
      category: "UNKNOWN_CAT",
      paymentMethod: "TRANSFER",
      dateKey: "2026-12-25",
      yearMonth: "2026-12",
      year: 2026,
      month: 12,
      dayOfMonth: 25,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/incomes/inc_1`).delete());
});

test("Savings goals enforce ownership, valid category, and non-negative amounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/savingsGoals/goal_1`).set({
      userId: ALICE_UID,
      title: "Dana Darurat",
      targetAmount: 20000000,
      currentAmount: 5000000,
      targetDateKey: "2027-12-31",
      category: "DARURAT",
      note: "6 bulan biaya hidup",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/savingsGoals`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/savingsGoals/goal_1`).update({
      currentAmount: 6500000,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/savingsGoals`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/savingsGoals/goal_1`).get());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/savingsGoals/goal_1`).update({
      currentAmount: -1000,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/savingsGoals/goal_bad`).set({
      userId: ALICE_UID,
      title: "Invalid",
      targetAmount: 1000000,
      currentAmount: 0,
      category: "UNKNOWN",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/savingsGoals/goal_1`).delete());
});


