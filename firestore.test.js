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

test("Unauthenticated user cannot read or write profiles, subjects, sessions, or tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set({
      userId: ALICE_UID,
      name: "Physics",
      iconName: "science",
      colorHex: 0xFF3B82F6,
      languageTag: "en",
      totalChapters: 10,
      completedChapters: 2,
      currentChapterIndex: 3,
      currentChapterTitle: "Newton Laws",
      bookTitle: "University Physics",
      bookRangeLabel: "Ch 3",
      bookContent: "F = ma",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and partially update profile, subject, session (quiz upgrade), and task", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. User profile create + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Student",
      email: "amina@example.com",
      totalPoints: 120,
      currentStreak: 3,
      bestStreak: 7,
      dailyGoalMinutes: 60,
      todayMinutes: 25,
      lastStudyDate: "2026-12-15",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalPoints: 200,
      todayMinutes: 50,
      updatedAt: updated,
    })
  );

  // 2. Subject create + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_phys").set({
      userId: ALICE_UID,
      name: "Physics",
      iconName: "science",
      colorHex: 0xFF3B82F6,
      languageTag: "en",
      totalChapters: 12,
      completedChapters: 3,
      currentChapterIndex: 4,
      currentChapterTitle: "Friction & Inclined Planes",
      bookTitle: "Classical Mechanics",
      bookRangeLabel: "Ch 3.2",
      bookContent: "Static friction opposes motion...",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_phys").update({
      completedChapters: 4,
      updatedAt: updated,
    })
  );

  // 3. Session create + quiz upgrade update (locked after quizPassed == true)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      subjectId: "sub_phys",
      subjectName: "Physics",
      subjectColorHex: 0xFF3B82F6,
      chapterTitle: "Friction & Inclined Planes",
      bookRangeLabel: "Ch 3.2",
      plannedMinutes: 45,
      focusedMinutes: 20,
      pointsEarned: 40,
      treeTier: "SAPLING",
      completionKind: "SIGNIFICANT_EARLY",
      quizPassed: false,
      quizScorePercent: 0,
      pomodoroCycles: 1,
      studyDate: "2026-12-15",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({
      pointsEarned: 54,
      treeTier: "GOLDEN_VERIFIED",
      quizPassed: true,
      quizScorePercent: 100,
      updatedAt: updated,
    })
  );
  // Terminal lock: cannot re-award quiz bonus after quizPassed is already true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({
      pointsEarned: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Task create + list + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Solve Ch 3 problems",
      notes: "Questions 1-10",
      subjectId: "sub_phys",
      chapterIndex: 3,
      completed: false,
      googleTaskId: "",
      googleTaskListId: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: updated,
    })
  );
});

test("Cross-user access, ghost fields, @DocumentId id injection, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("subjects").doc("bob_sub").set({
      userId: BOB_UID,
      name: "Chemistry",
      iconName: "biotech",
      colorHex: 0xFF10B981,
      languageTag: "en",
      totalChapters: 8,
      completedChapters: 1,
      currentChapterIndex: 2,
      currentChapterTitle: "Alkenes",
      bookTitle: "Organic Chem",
      bookRangeLabel: "Ch 2",
      bookContent: "Double bonds",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write blocked
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("subjects").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("subjects").doc("bob_sub").get());

  // Ghost field & @DocumentId id injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
      id: "task_bad",
      userId: ALICE_UID,
      title: "Bad task",
      notes: "",
      subjectId: "sub_1",
      chapterIndex: 1,
      completed: false,
      googleTaskId: "",
      googleTaskListId: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_future").set({
      userId: ALICE_UID,
      title: "Future task",
      notes: "",
      subjectId: "sub_1",
      chapterIndex: 1,
      completed: false,
      googleTaskId: "",
      googleTaskListId: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
