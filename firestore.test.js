const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seeker_1";
const BOB_UID = "bob_owner_2";
const ADMIN_UID = "admin_nsikan_0";
const ADMIN_EMAIL = "nsikanalbert247@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validListingPayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId,
    ownerName: "Ekemini Udoh",
    ownerRole: "owner",
    title: "Modern 3-Bedroom Bungalow in Ibekwe",
    description: "Fenced compound with borehole water, solar inverter wiring, and paved access near Ikot Abasi Urban.",
    purpose: "rent",
    propertyType: "House",
    community: "Ibekwe",
    addressText: "Plot 14, Hospital Road, Ibekwe, Ikot Abasi",
    approximateOnly: false,
    latitude: 4.575,
    longitude: 7.558,
    boundaryVersion: "ikot-abasi-lga-v2026.1",
    priceNgn: 850000,
    rentFrequency: "yearly",
    priceNegotiable: true,
    agencyFeeNgn: 85000,
    cautionFeeNgn: 100000,
    serviceChargeNgn: 0,
    bedrooms: 3,
    bathrooms: 3,
    furnishing: "unfurnished",
    conditionLabel: "newly_built",
    availabilityStatus: "available",
    moderationStatus: "pending_review",
    verificationTier: "none",
    featured: false,
    imageKey: "duplex",
    amenities: ["Borehole Water", "Gated Compound", "Prepaid Meter"],
    viewCount: 0,
    enquiryCount: 0,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated visitor cannot read or write protected collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("moderationStatus", "==", "approved").get());
  await assertFails(unauthDb.collection("listings").doc("lst_1").set(validListingPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profile isolation, self-verification prevention, and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Ekpo",
      role: "seeker",
      verificationStatus: "unverified",
      preferredTheme: "auto",
      reducedMotion: false,
      preferredCurrency: "NGN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-verification escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Valid partial preference update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTheme: "dark",
      reducedMotion: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Geofence enforcement: Ikot Abasi coordinates succeed; out-of-boundary coordinates fail", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid Ikot Abasi listing (pending_review)
  await assertSucceeds(bobDb.collection("listings").doc("lst_ibekwe_1").set(validListingPayload(BOB_UID)));

  // Reject out-of-boundary coordinates (e.g., Lagos 6.5244, 3.3792)
  await assertFails(
    bobDb.collection("listings").doc("lst_lagos_bad").set(
      validListingPayload(BOB_UID, { latitude: 6.5244, longitude: 3.3792 })
    )
  );

  // Reject client self-approval or self-featuring
  await assertFails(
    bobDb.collection("listings").doc("lst_self_approved").set(
      validListingPayload(BOB_UID, { moderationStatus: "approved", featured: true })
    )
  );

  // Reject @DocumentId 'id' field injection
  await assertFails(
    bobDb.collection("listings").doc("lst_with_id").set(
      validListingPayload(BOB_UID, { id: "lst_with_id" })
    )
  );
});

test("Listing query alignment & owner vs public access", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("listings").doc("lst_approved").set(validListingPayload(BOB_UID, { moderationStatus: "approved" }));
    await db.collection("listings").doc("lst_pending").set(validListingPayload(BOB_UID, { moderationStatus: "pending_review" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Public browse filtered by moderationStatus == approved succeeds
  await assertSucceeds(aliceDb.collection("listings").where("moderationStatus", "==", "approved").get());

  // Owner dashboard query filtered by ownerId == uid succeeds
  await assertSucceeds(bobDb.collection("listings").where("ownerId", "==", BOB_UID).get());

  // Unfiltered listings query by non-admin fails
  await assertFails(aliceDb.collection("listings").get());

  // Non-owner cannot read another user's pending listing
  await assertFails(aliceDb.collection("listings").doc("lst_pending").get());

  // Any signed-in user can increment viewCount by +1 on approved listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_approved").update({
      viewCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Changing price without resetting moderationStatus to pending_review fails
  await assertFails(
    bobDb.collection("listings").doc("lst_approved").update({
      priceNgn: 1200000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Updating availability status without changing price/location keeps approval
  await assertSucceeds(
    bobDb.collection("listings").doc("lst_approved").update({
      availabilityStatus: "reserved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin email spoofing prevention & real admin moderation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("lst_pending_1").set(validListingPayload(BOB_UID));
  });

  // Spoofed email (email_verified: false) MUST fail
  const spoofDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("listings").doc("lst_pending_1").update({
      moderationStatus: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin succeeds
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("listings").doc("lst_pending_1").update({
      moderationStatus: "approved",
      verificationTier: "property_inspected",
      featured: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Favourites, Enquiries, Reports, and Notifications isolation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("lst_1").set(validListingPayload(BOB_UID, { moderationStatus: "approved" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Favourites subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favourites").doc("lst_1").set({
      userId: ALICE_UID,
      listingId: "lst_1",
      shortlistFolder: "Visit this week",
      privateNote: "Check borehole pressure",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favourites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favourites").get());

  // Enquiry creation & reply
  await assertSucceeds(
    aliceDb.collection("enquiries").doc("enq_1").set({
      listingId: "lst_1",
      listingTitle: "Modern 3-Bedroom Bungalow in Ibekwe",
      senderId: ALICE_UID,
      senderName: "Alice Ekpo",
      ownerId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      enquiryType: "viewing",
      message: "Is Saturday 10am open for viewing?",
      preferredDate: "2026-12-12",
      preferredWindow: "Morning",
      appointmentStatus: "requested",
      ownerReply: "",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("enquiries").where("participantIds", "array-contains", ALICE_UID).get());
  await assertSucceeds(
    bobDb.collection("enquiries").doc("enq_1").update({
      ownerReply: "Confirmed for Saturday 10am at Ibekwe junction.",
      appointmentStatus: "confirmed",
      status: "replied",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Report creation
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      listingId: "lst_1",
      listingTitle: "Modern 3-Bedroom Bungalow in Ibekwe",
      reporterId: ALICE_UID,
      reason: "wrong_price",
      details: "Displayed price differs from caution fee notes.",
      severity: "medium",
      status: "open",
      resolutionNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
});
