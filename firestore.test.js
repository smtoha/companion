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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserSettings(uid, ts = pastDate()) {
  return {
    userId: uid,
    displayName: "Ayesha Rahman",
    email: "ayesha@example.com",
    themeMode: "dark",
    language: "en",
    currencyCode: "BDT",
    cityName: "Dhaka",
    latitude: 23.8103,
    longitude: 90.4125,
    calculationMethod: "KARACHI",
    asrJuristic: "HANAFI",
    fajrOffset: 0,
    dhuhrOffset: 0,
    asrOffset: 0,
    maghribOffset: 0,
    ishaOffset: 0,
    monthlyBudget: 20000,
    ramadanMode: false,
    ramadanDayOffset: 0,
    fajrAlarm: true,
    dhuhrAlarm: true,
    asrAlarm: true,
    maghribAlarm: true,
    ishaAlarm: true,
    sehriAlarm: true,
    iftarAlarm: true,
    prayerNotifyMinutesBefore: 10,
    prayerAlarmSound: "adhan",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserSettings(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("prayerLogs").get());
});

test("User settings: owner create, partial update, cross-user denial, and shadow update rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserSettings(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "light",
      language: "bn",
      monthlyBudget: 25000,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cityName: "Chattogram",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ cityName: "Hijack", updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("users").get());
});

test("PrayerLogs & TasbihLogs: valid writes, partial updates, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const prayerRef = aliceDb.collection("users").doc(ALICE_UID).collection("prayerLogs").doc("2026-12-21");
  await assertSucceeds(
    prayerRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-21",
      fajrDone: true,
      dhuhrDone: true,
      asrDone: false,
      maghribDone: false,
      ishaDone: false,
      fastingStatus: "none",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    prayerRef.update({
      asrDone: true,
      fastingStatus: "fasting",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("prayerLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("prayerLogs").get());

  // Tasbih log
  const tasbihRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasbihLogs").doc("tasbih_1");
  await assertSucceeds(
    tasbihRef.set({
      userId: ALICE_UID,
      dhikrTitle: "SubhanAllah",
      arabicText: "سُبْحَانَ اللَّهِ",
      count: 33,
      target: 33,
      dateKey: "2026-12-21",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasbihLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasbihLogs").doc("tasbih_1").get());
});

test("Transactions, CategoryBudgets & SavingsGoals: strict schema validation and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      type: "expense",
      amount: 500,
      category: "Food",
      title: "Lunch with friends",
      note: "Biryani",
      paymentMethod: "bKash",
      dateKey: "2026-12-21",
      monthKey: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject negative/zero amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      type: "expense",
      amount: -100,
      category: "Food",
      title: "Invalid",
      paymentMethod: "Cash",
      dateKey: "2026-12-21",
      monthKey: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId 'id' injected into payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_id_leak").set({
      id: "tx_id_leak",
      userId: ALICE_UID,
      type: "expense",
      amount: 200,
      category: "Food",
      title: "Bad payload",
      paymentMethod: "Cash",
      dateKey: "2026-12-21",
      monthKey: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // CategoryBudget
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("cat_food").set({
      userId: ALICE_UID,
      categoryName: "Food",
      monthlyLimit: 6000,
      customCategory: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // SavingsGoal
  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("goal_laptop");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      title: "Buy a Laptop",
      targetAmount: 80000,
      savedAmount: 60000,
      deadlineDateKey: "2027-06-01",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(goalRef.update({ savedAmount: 65000, updatedAt: pastDate(1000) }));

  // Bob cannot list Alice's finance collections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get());
});

test("Tasks & Alarms: valid create, toggle completion, repeat validation, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Attend university class",
      description: "Data Structures lecture",
      dateKey: "2026-12-22",
      timeHHmm: "07:00",
      priority: "high",
      category: "University",
      completed: false,
      reminderEnabled: true,
      repeatRule: "none",
      soundType: "default",
      vibrate: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(taskRef.update({ completed: true, updatedAt: pastDate(1000) }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Alarm
  const alarmRef = aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_1");
  await assertSucceeds(
    alarmRef.set({
      userId: ALICE_UID,
      label: "Pay electricity bill",
      timeHHmm: "21:00",
      dateKey: "2026-12-21",
      repeatRule: "none",
      enabled: true,
      soundType: "urgent",
      vibrate: true,
      snoozeMinutes: 10,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(alarmRef.update({ enabled: false, updatedAt: pastDate(1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alarms").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete());
});
