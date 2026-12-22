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

function buildProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "سارا محمدی",
    age: 28,
    gender: "FEMALE",
    heightCm: 165.0,
    weightKg: 62.5,
    activityLevel: "MODERATE",
    goal: "LOSE_WEIGHT",
    equipment: "DUMBBELLS",
    workoutDaysPerWeek: 4,
    dailyStepGoal: 8500,
    dailyCalorieTarget: 1750,
    proteinTargetG: 120,
    carbsTargetG: 185,
    fatTargetG: 55,
    fiberTargetG: 28,
    waterTargetGlasses: 8,
    onboardingCompleted: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("foodEntries").get());
});

test("UserProfile: owner create/update/get succeed; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ weightKg: 99.0, updatedAt: new Date(Date.now() - 1000) }));

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightKg: 61.0,
      dailyCalorieTarget: 1700,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("DailyLog: create, partial step/water updates, and dateKey validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const dateKey = "2026-12-21";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(dateKey).set({
      userId: ALICE_UID,
      dateKey,
      sensorSteps: 3400,
      manualSteps: 500,
      waterGlasses: 4,
      workoutCaloriesBurned: 220,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial updates matching repository operations
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(dateKey).update({
      sensorSteps: 4100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(dateKey).update({
      waterGlasses: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid dateKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("invalid-date").set({
      userId: ALICE_UID,
      dateKey: "invalid-date",
      sensorSteps: 0,
      manualSteps: 0,
      waterGlasses: 0,
      workoutCaloriesBurned: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get());
});

test("FoodEntry: Cronometer-style create, filtered list, update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const foodDoc = {
    userId: ALICE_UID,
    dateKey: "2026-12-21",
    mealType: "LUNCH",
    foodName: "قورمه‌سبزی با برنج",
    servingLabel: "۱ پرس (۳۵۰ گرم)",
    servings: 1.0,
    calories: 560.0,
    proteinG: 26.0,
    carbsG: 64.0,
    fatG: 22.0,
    fiberG: 6.5,
    vitAMcg: 210.0,
    vitCMg: 18.0,
    vitDMcg: 0.2,
    vitB12Mcg: 1.8,
    ironMg: 4.5,
    calciumMg: 85.0,
    potassiumMg: 540.0,
    magnesiumMg: 62.0,
    zincMg: 3.4,
    sodiumMg: 680.0,
    sourceType: "CATALOG",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("foodEntries").doc("entry_1").set(foodDoc)
  );

  // Mirror Kotlin query: collection("foodEntries").whereEqualTo("dateKey", dateKey)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("foodEntries").where("dateKey", "==", "2026-12-21").get()
  );

  // Reject @DocumentId 'id' leakage inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("foodEntries").doc("entry_2").set({
      id: "entry_2",
      ...foodDoc,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("foodEntries").doc("entry_3").set({
      ...foodDoc,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/delete fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("foodEntries").doc("entry_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("foodEntries").doc("entry_1").delete());
});

test("WorkoutPlan & WorkoutLog: owner create/update/list succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("plan_1").set({
      userId: ALICE_UID,
      title: "برنامه چربی‌سوزی خانگی",
      goal: "LOSE_WEIGHT",
      equipment: "DUMBBELLS",
      daysPerWeek: 4,
      summary: "چهار روز تمرین ترکیبی قدرتی و هوازی",
      generatedByAi: true,
      active: true,
      days: [
        {
          dayIndex: 1,
          dayTitle: "روز اول: بالاتنه",
          focusArea: "سینه و شانه",
          estimatedMinutes: 35,
          estimatedCalories: 240,
          exercises: [
            { name: "پرس سینه دمبل", muscleGroup: "سینه", sets: 3, reps: "12", restSeconds: 60, notes: "کنترل‌شده" },
          ],
        },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("plan_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-21",
      planTitle: "برنامه چربی‌سوزی خانگی",
      dayTitle: "روز اول: بالاتنه",
      durationMinutes: 35,
      caloriesBurned: 240,
      completedExercises: 5,
      totalExercises: 5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutPlans").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
});
