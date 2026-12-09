const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-ascend-d08e9e2f-d999-4a72-94b5-64b508accd1f";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085
    }
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test("unauthenticated user cannot read or write user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc("user123").get());
  await assertFails(unauthDb.collection("users").doc("user123").set({
    userId: "user123",
    email: "test@example.com",
    createdAt: new Date()
  }));
});

test("authenticated user can create and read their own user profile", async () => {
  const aliceDb = testEnv.authenticatedContext("alice_123").firestore();
  await assertSucceeds(aliceDb.collection("users").doc("alice_123").set({
    userId: "alice_123",
    email: "alice@example.com",
    displayName: "Alice",
    level: 1,
    createdAt: new Date()
  }));

  const doc = await assertSucceeds(aliceDb.collection("users").doc("alice_123").get());
});

test("authenticated user cannot read or write another user profile", async () => {
  const aliceDb = testEnv.authenticatedContext("alice_123").firestore();
  const bobDb = testEnv.authenticatedContext("bob_456").firestore();

  await assertSucceeds(aliceDb.collection("users").doc("alice_123").set({
    userId: "alice_123",
    email: "alice@example.com",
    createdAt: new Date()
  }));

  await assertFails(bobDb.collection("users").doc("alice_123").get());
  await assertFails(bobDb.collection("users").doc("alice_123").update({
    displayName: "Hacked"
  }));
});

test("user can create habit under their own collection and cannot access other user habits", async () => {
  const aliceDb = testEnv.authenticatedContext("alice_123").firestore();
  const bobDb = testEnv.authenticatedContext("bob_456").firestore();

  await assertSucceeds(aliceDb.collection("users").doc("alice_123").collection("habits").doc("habit_1").set({
    userId: "alice_123",
    title: "Meditate 10 mins",
    type: "GOOD",
    createdAt: new Date()
  }));

  await assertSucceeds(aliceDb.collection("users").doc("alice_123").collection("habits").doc("habit_1").get());
  await assertFails(bobDb.collection("users").doc("alice_123").collection("habits").doc("habit_1").get());
});
