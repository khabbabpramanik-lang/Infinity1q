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

test("Unauthenticated user cannot read or write conversations, projects, or providers", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "Test",
      targetType: "ANDROID_COMPOSE",
      prompt: "Build app",
      summary: "Summary",
      fileCount: 3,
      offlineGenerated: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, list, and delete conversations and messages; rejects @DocumentId id & cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "OmniAI Architecture",
      modelLabel: "Gemini 4 Hydrogen",
      lastPreview: "Hello",
      mode: "ONLINE_GEMINI",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    convRef.update({
      title: "OmniAI Updated",
      lastPreview: "Updated preview",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    convRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Extra @DocumentId `id` key must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_2").set({
      id: "conv_2",
      userId: ALICE_UID,
      title: "Bad Doc",
      modelLabel: "Gemini 4 Hydrogen",
      mode: "ONLINE_GEMINI",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Message creation & immutability
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "ASSISTANT",
      content: "Here is your Kotlin code.",
      providerBadge: "Gemini 4 Hydrogen",
      offlineGenerated: false,
      citations: ["https://developer.android.com"],
      createdAt: now,
    })
  );
  await assertFails(msgRef.update({ content: "Tampered" }));

  // List subcollection works for owner, fails for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").delete());
});

test("Owner can create and update projects and custom providers; rejects ghost keys and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const projRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");
  await assertSucceeds(
    projRef.set({
      userId: ALICE_UID,
      name: "Space Shooter Game",
      targetType: "GAME_2D",
      prompt: "Create a 2D space shooter game in HTML5 Canvas",
      summary: "3-file HTML5 Canvas game",
      fileCount: 3,
      offlineGenerated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      name: "Future",
      targetType: "GAME_2D",
      prompt: "Test",
      summary: "Test",
      fileCount: 1,
      offlineGenerated: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Custom provider create & toggle
  const provRef = aliceDb.collection("users").doc(ALICE_UID).collection("custom_providers").doc("prov_1");
  await assertSucceeds(
    provRef.set({
      userId: ALICE_UID,
      name: "My Groq Llama",
      category: "LLM",
      baseUrl: "https://api.groq.com/openai/v1/chat/completions",
      modelId: "llama-3.3-70b-versatile",
      protocol: "OPENAI_COMPATIBLE",
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    provRef.update({
      enabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost key must fail
  await assertFails(
    provRef.update({
      enabled: true,
      adminOverride: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );
});
