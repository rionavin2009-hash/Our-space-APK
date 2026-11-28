const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SPACE_ID = "us_couple_space";
const RION_UID = "rion_google_uid";
const SYLVITA_UID = "sylvita_google_uid";
const STRANGER_UID = "stranger_uid";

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

async function seedSpaceAndMembers() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("spaces").doc(SPACE_ID).set({
      ownerId: RION_UID,
      name: "Us",
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated user: cannot read or write any collection", async () => {
  await seedSpaceAndMembers();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("spaces").doc(SPACE_ID).get());
  await assertFails(
    unauthDb.collection("spaces").doc(SPACE_ID).collection("posts")
      .where("memberUids", "array-contains", RION_UID).get()
  );
  await assertFails(
    unauthDb.collection("spaces").doc(SPACE_ID).collection("messages").doc("m1").set({
      senderKey: "rion",
      senderName: "Rion",
      senderUid: RION_UID,
      text: "hi",
      messageType: "text",
      readBy: ["rion"],
      memberUids: [RION_UID],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Stranger: cannot read or write couple posts, profiles, or messages", async () => {
  await seedSpaceAndMembers();
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("spaces").doc(SPACE_ID).collection("posts").doc("p1").set({
      authorKey: "rion",
      authorName: "Rion",
      authorUid: RION_UID,
      caption: "Private sunset",
      likedBy: [],
      commentCount: 0,
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    });
  });

  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await assertFails(strangerDb.collection("spaces").doc(SPACE_ID).get());
  const strangerQuerySnap = await assertSucceeds(
    strangerDb.collection("spaces").doc(SPACE_ID).collection("posts")
      .where("memberUids", "array-contains", STRANGER_UID).get()
  );
  if (!strangerQuerySnap.empty) {
    throw new Error("Stranger query must never return couple documents");
  }
  await assertFails(
    strangerDb.collection("spaces").doc(SPACE_ID).collection("posts").get()
  );
  await assertFails(
    strangerDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("p1").get()
  );
  await assertFails(
    strangerDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("p2").set({
      authorKey: "rion",
      authorName: "Rion",
      authorUid: STRANGER_UID,
      caption: "Spoof",
      likedBy: [],
      commentCount: 0,
      memberUids: [STRANGER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Space creation and second-device join flow", async () => {
  const rionDb = testEnv.authenticatedContext(RION_UID).firestore();
  const sylvitaDb = testEnv.authenticatedContext(SYLVITA_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    rionDb.collection("spaces").doc(SPACE_ID).set({
      ownerId: RION_UID,
      name: "Us",
      memberUids: [RION_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sylvita joins existing space preserving Rion's UID
  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).update({
      memberUids: [RION_UID, SYLVITA_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(sylvitaDb.collection("spaces").doc(SPACE_ID).get());
});

test("Posts, likes, comments, and unfiltered query rejection", async () => {
  await seedSpaceAndMembers();
  const rionDb = testEnv.authenticatedContext(RION_UID).firestore();
  const sylvitaDb = testEnv.authenticatedContext(SYLVITA_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Create post without @DocumentId `id` field
  await assertSucceeds(
    rionDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_1").set({
      authorKey: "rion",
      authorName: "Rion",
      authorUid: RION_UID,
      caption: "Our rooftop evening",
      imagePreset: "sunset",
      likedBy: [],
      commentCount: 0,
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId id injection
  await assertFails(
    rionDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorKey: "rion",
      authorName: "Rion",
      authorUid: RION_UID,
      caption: "Bad",
      likedBy: [],
      commentCount: 0,
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts")
      .where("memberUids", "array-contains", SYLVITA_UID).get()
  );
  await assertFails(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts").get()
  );

  // Sylvita can like Rion's post
  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_1").update({
      likedBy: ["sylvita"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Sylvita cannot overwrite Rion's caption
  await assertFails(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_1").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Sylvita can add comment and increment commentCount
  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_1")
      .collection("comments").doc("c1").set({
        postId: "post_1",
        authorKey: "sylvita",
        authorName: "Sylvita",
        authorUid: SYLVITA_UID,
        text: "Love this moment!",
        memberUids: [RION_UID, SYLVITA_UID],
        createdAt: new Date(Date.now() - 1000),
      })
  );
  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("posts").doc("post_1").update({
      commentCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Stories, Reels, Profiles, and Direct Messages with read receipts", async () => {
  await seedSpaceAndMembers();
  const rionDb = testEnv.authenticatedContext(RION_UID).firestore();
  const sylvitaDb = testEnv.authenticatedContext(SYLVITA_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    rionDb.collection("spaces").doc(SPACE_ID).collection("profiles").doc("rion").set({
      profileKey: "rion",
      displayName: "Rion",
      username: "rion",
      bio: "Always yours",
      avatarPreset: "rion",
      ownerUid: RION_UID,
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    rionDb.collection("spaces").doc(SPACE_ID).collection("stories").doc("s1").set({
      authorKey: "rion",
      authorName: "Rion",
      authorUid: RION_UID,
      caption: "Coffee date",
      imagePreset: "coffee",
      viewedBy: ["rion"],
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("stories").doc("s1").update({
      viewedBy: ["rion", "sylvita"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("reels").doc("r1").set({
      authorKey: "sylvita",
      authorName: "Sylvita",
      authorUid: SYLVITA_UID,
      caption: "Purple twilight",
      audioTitle: "Starlight • Us",
      imagePreset: "sunset",
      accentStyle: "violet_pulse",
      likedBy: [],
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    rionDb.collection("spaces").doc(SPACE_ID).collection("messages").doc("msg1").set({
      senderKey: "rion",
      senderName: "Rion",
      senderUid: RION_UID,
      text: "Miss you!",
      messageType: "text",
      readBy: ["rion"],
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    sylvitaDb.collection("spaces").doc(SPACE_ID).collection("messages").doc("msg1").update({
      readBy: ["rion", "sylvita"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    rionDb.collection("spaces").doc(SPACE_ID).collection("messages").doc("msg_future").set({
      senderKey: "rion",
      senderName: "Rion",
      senderUid: RION_UID,
      text: "Future",
      messageType: "text",
      readBy: ["rion"],
      memberUids: [RION_UID, SYLVITA_UID],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
