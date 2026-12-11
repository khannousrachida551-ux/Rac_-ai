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

test("Unauthenticated user cannot read or write user profiles, sessions, or creations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredTone: "professional",
      preferredModel: "gemini-4-hydrogen",
      totalMessages: 0,
      totalGenerations: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update UserProfile; rejects ghost fields and cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      email: "ahmed@example.com",
      preferredTone: "professional",
      preferredModel: "gemini-4-hydrogen",
      totalMessages: 0,
      totalGenerations: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTone: "creative",
      totalMessages: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject Bob reading or writing Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage sessions and immutable messages; rejects @DocumentId field and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      title: "محادثة الذكاء الاصطناعي",
      toolCategory: "chat",
      lastMessagePreview: "مرحباً",
      messageCount: 1,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject writing explicit 'id' field when @DocumentId is used
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_2").set({
      id: "sess_2",
      userId: ALICE_UID,
      title: "Invalid",
      toolCategory: "chat",
      lastMessagePreview: "",
      messageCount: 0,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update on session succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({
      lastMessagePreview: "تم الرد",
      messageCount: 2,
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Add message succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("sessions").doc("sess_1")
      .collection("messages").doc("msg_1").set({
        userId: ALICE_UID,
        sessionId: "sess_1",
        role: "user",
        content: "اشرح الحوسبة السحابية",
        toolTag: "chat",
        createdAt: past,
      })
  );

  // Message updates are forbidden (immutable)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("sessions").doc("sess_1")
      .collection("messages").doc("msg_1").update({
        content: "Edited",
      })
  );

  // List queries scoped to owner succeed, cross-user fail
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
});

test("Owner can create, list, and delete SavedCreation; future timestamps rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("cr_1").set({
      userId: ALICE_UID,
      creationType: "quiz",
      title: "اختبار البرمجة",
      prompt: "أنشئ اختباراً عن Kotlin",
      resultSummary: "5 أسئلة تفاعلية",
      createdAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("creations").get());

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("cr_future").set({
      userId: ALICE_UID,
      creationType: "quiz",
      title: "Future",
      prompt: "Prompt",
      resultSummary: "Summary",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("cr_1").delete()
  );
});
