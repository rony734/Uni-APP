const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_rony";
const OWNER_EMAIL = "rony.shuvo006@gmail.com";
const ALICE_UID = "alice_resident";
const BOB_UID = "bob_resident";
const MOD_UID = "mod_user";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = -2000) {
  return new Date(Date.now() + offsetMs);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("marriage_profiles").where("status", "==", "APPROVED").get());
  await assertFails(unauth.collection("blood_donors").where("listed", "==", true).get());
});

test("User profile PII isolation & self-verification prevention", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const created = ts(-5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Begum",
      email: "alice@example.com",
      phone: "01711000000",
      wardNumber: 3,
      villageName: "Trilochonpur",
      verificationStatus: "NOT_SUBMITTED",
      verifiedResident: false,
      accountStatus: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Self-verification attempt must fail (Shadow Update / Privilege Escalation)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      verifiedResident: true,
      verificationStatus: "APPROVED",
      updatedAt: ts(-1000),
    })
  );

  // Another user cannot read Alice's private PII profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());

  // Cannot create profile with verifiedResident = true
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob",
      email: "bob@example.com",
      wardNumber: 1,
      verificationStatus: "APPROVED",
      verifiedResident: true,
      accountStatus: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Sole Owner email verification & admin hierarchy protection", async () => {
  const spoofedOwner = testEnv.authenticatedContext(ALICE_UID, { email: OWNER_EMAIL, email_verified: false }).firestore();
  const realOwner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Spoofed unverified email cannot appoint admin
  await assertFails(
    spoofedOwner.collection("admins").doc(MOD_UID).set({
      adminUid: MOD_UID,
      email: "mod@example.com",
      displayName: "Moderator",
      role: "CONTENT_MODERATOR",
      permissions: ["MODERATE_CONTENT"],
      active: true,
      assignedBy: ALICE_UID,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Real Owner can appoint admin
  await assertSucceeds(
    realOwner.collection("admins").doc(MOD_UID).set({
      adminUid: MOD_UID,
      email: "mod@example.com",
      displayName: "Moderator",
      role: "CONTENT_MODERATOR",
      permissions: ["MODERATE_CONTENT"],
      active: true,
      assignedBy: OWNER_UID,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Non-owner cannot list or modify admins
  await assertFails(alice.collection("admins").get());
  await assertFails(
    alice.collection("admins").doc(ALICE_UID).set({
      adminUid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Self Admin",
      role: "GENERAL_ADMIN",
      permissions: ["MODERATE_CONTENT"],
      active: true,
      assignedBy: ALICE_UID,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );
});

test("Resident verification privacy & Verification Manager approval", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    alice.collection("resident_verifications").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Begum",
      wardNumber: 4,
      villageName: "Dhopaghat",
      addressDetails: "House 12, Ward 4",
      identityReference: "NID-99887766",
      status: "PENDING",
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Bob cannot read or list verification documents
  await assertFails(bob.collection("resident_verifications").doc(ALICE_UID).get());
  await assertFails(bob.collection("resident_verifications").get());

  // Alice cannot self-approve
  await assertFails(
    alice.collection("resident_verifications").doc(ALICE_UID).update({
      status: "APPROVED",
      updatedAt: ts(-1000),
    })
  );

  // Owner approves Alice
  await assertSucceeds(
    owner.collection("resident_verifications").doc(ALICE_UID).update({
      status: "APPROVED",
      reviewNote: "Verified local resident",
      reviewedBy: OWNER_UID,
      updatedAt: ts(-1000),
    })
  );
});

test("Community posts, atomic likes, comments & query alignment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const mod = testEnv.authenticatedContext(MOD_UID, { email: "mod@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Appoint mod
  await owner.collection("admins").doc(MOD_UID).set({
    adminUid: MOD_UID,
    email: "mod@example.com",
    displayName: "Moderator",
    role: "CONTENT_MODERATOR",
    permissions: ["MODERATE_CONTENT"],
    active: true,
    assignedBy: OWNER_UID,
    createdAt: ts(-10000),
    updatedAt: ts(-10000),
  });

  // Direct category post succeeds as PUBLISHED
  await assertSucceeds(
    alice.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Begum",
      authorVerified: false,
      authorWard: 4,
      category: "GENERAL",
      title: "Road cleaning tomorrow",
      content: "Join us near Ward 4 bazaar at 9 AM.",
      wardNumber: 4,
      status: "PUBLISHED",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Approval-required category cannot bypass moderation
  await assertFails(
    alice.collection("posts").doc("post_job").set({
      authorId: ALICE_UID,
      authorName: "Alice Begum",
      authorVerified: false,
      authorWard: 4,
      category: "JOB_AD",
      content: "Hiring shop assistant",
      wardNumber: 4,
      status: "PUBLISHED",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Aligned filtered query succeeds, unfiltered query by Bob fails
  await assertSucceeds(bob.collection("posts").where("status", "==", "PUBLISHED").get());
  await assertFails(bob.collection("posts").get());

  // Moderator can query pending posts
  await assertSucceeds(mod.collection("posts").where("status", "==", "PENDING").get());

  // Atomic like batch succeeds
  const batch = bob.batch();
  batch.set(bob.collection("posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: ts(-1000),
  });
  batch.update(bob.collection("posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: ts(-1000),
  });
  await assertSucceeds(batch.commit());

  // Comment creation + filtered comment query succeed
  await assertSucceeds(
    bob.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      postStatus: "PUBLISHED",
      authorId: BOB_UID,
      authorName: "Bob",
      authorVerified: false,
      content: "Count me in!",
      createdAt: ts(-500),
    })
  );
  await assertSucceeds(
    alice.collection("posts").doc("post_1").collection("comments").where("postStatus", "==", "PUBLISHED").get()
  );
});

test("Matrimonial privacy: approval mandatory & contact requests scoped", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Direct APPROVED creation must fail
  await assertFails(
    alice.collection("marriage_profiles").doc("mp_1").set({
      authorId: ALICE_UID,
      profileType: "BRIDE",
      displayName: "Nusrat",
      age: 23,
      education: "B.Sc",
      occupation: "Teacher",
      maritalStatus: "Never Married",
      wardNumber: 2,
      villageName: "Trilochonpur",
      about: "Family-oriented",
      status: "APPROVED",
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // PENDING creation succeeds
  await assertSucceeds(
    alice.collection("marriage_profiles").doc("mp_1").set({
      authorId: ALICE_UID,
      profileType: "BRIDE",
      displayName: "Nusrat",
      age: 23,
      education: "B.Sc",
      occupation: "Teacher",
      maritalStatus: "Never Married",
      wardNumber: 2,
      villageName: "Trilochonpur",
      about: "Family-oriented",
      status: "PENDING",
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Bob cannot see PENDING profile directly
  await assertFails(bob.collection("marriage_profiles").doc("mp_1").get());

  // Owner approves profile
  await assertSucceeds(
    owner.collection("marriage_profiles").doc("mp_1").update({
      status: "APPROVED",
      updatedAt: ts(-2000),
    })
  );

  // Bob sends contact request
  await assertSucceeds(
    bob.collection("marriage_requests").doc("mr_1").set({
      profileId: "mp_1",
      profileDisplayName: "Nusrat",
      profileOwnerId: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Bob Family",
      message: "Would like to share family biodata.",
      senderContactInfo: "01800000000",
      status: "PENDING",
      createdAt: ts(-1000),
      updatedAt: ts(-1000),
    })
  );

  // Alice accepts request with reply contact
  await assertSucceeds(
    alice.collection("marriage_requests").doc("mr_1").update({
      status: "ACCEPTED",
      ownerContactReply: "Guardian contact: 01700000001",
      updatedAt: ts(-500),
    })
  );
});

test("Blood donor consent guard & marketplace query alignment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Reject storing contactPhone when consentToShareContact == false
  await assertFails(
    alice.collection("blood_donors").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      bloodGroup: "O+",
      wardNumber: 5,
      available: true,
      listed: true,
      consentToShareContact: false,
      contactPhone: "01711111111",
      updatedAt: ts(-2000),
    })
  );

  // Valid donor profile without phone when consent is false succeeds
  await assertSucceeds(
    alice.collection("blood_donors").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      bloodGroup: "O+",
      wardNumber: 5,
      available: true,
      listed: true,
      consentToShareContact: false,
      updatedAt: ts(-2000),
    })
  );

  await assertSucceeds(bob.collection("blood_donors").where("listed", "==", true).get());
  await assertSucceeds(bob.collection("marketplace_listings").where("status", "==", "APPROVED").get());
  await assertFails(bob.collection("marketplace_listings").get());
});

test("Confidential complaints & corruption reports: privacy, attachment upload & admin review", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const mod = testEnv.authenticatedContext(MOD_UID, { email: "mod@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Appoint Content Moderator (who can also review complaints)
  await owner.collection("admins").doc(MOD_UID).set({
    adminUid: MOD_UID,
    email: "mod@example.com",
    displayName: "Moderator",
    role: "CONTENT_MODERATOR",
    permissions: ["MODERATE_CONTENT"],
    active: true,
    assignedBy: OWNER_UID,
    createdAt: ts(-10000),
    updatedAt: ts(-10000),
  });

  // Cannot submit complaint already marked RESOLVED
  await assertFails(
    alice.collection("complaints").doc("comp_bad").set({
      authorId: ALICE_UID,
      authorName: "Alice Begum",
      targetType: "GOVT_EMPLOYEE",
      targetName: "Local Clerk",
      wardNumber: 2,
      subject: "Bribe demand",
      description: "Demanded extra fee for certificate.",
      corruptionRelated: true,
      status: "RESOLVED",
      createdAt: ts(-3000),
      updatedAt: ts(-3000),
    })
  );

  // Valid confidential complaint with attachment succeeds
  await assertSucceeds(
    alice.collection("complaints").doc("comp_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Begum",
      targetType: "GOVT_ORG",
      targetName: "Upazila Land Office",
      departmentOrCategory: "Bribery / Corruption",
      wardNumber: 2,
      locationDetails: "Counter 3, Kaliganj",
      subject: "Extra fee demanded for mutation",
      description: "Asked for unauthorized cash payment for land record work.",
      corruptionRelated: true,
      attachmentName: "receipt_photo.jpg",
      attachmentMimeType: "image/jpeg",
      attachmentDataBase64: "ZmFrZV9iYXNlNjRfaW1hZ2VfZGF0YQ==",
      status: "SUBMITTED",
      createdAt: ts(-3000),
      updatedAt: ts(-3000),
    })
  );

  // Submitter can query their own complaints
  await assertSucceeds(alice.collection("complaints").where("authorId", "==", ALICE_UID).get());

  // Other resident (Bob) cannot read or list Alice's confidential complaint
  await assertFails(bob.collection("complaints").doc("comp_1").get());
  await assertFails(bob.collection("complaints").get());

  // Submitter cannot self-resolve or tamper with status
  await assertFails(
    alice.collection("complaints").doc("comp_1").update({
      status: "RESOLVED",
      updatedAt: ts(-1000),
    })
  );

  // Moderator & Owner can list and review complaints
  await assertSucceeds(mod.collection("complaints").get());
  await assertSucceeds(
    mod.collection("complaints").doc("comp_1").update({
      status: "UNDER_REVIEW",
      adminResponse: "Escalated to committee for inquiry.",
      reviewedBy: MOD_UID,
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    owner.collection("complaints").doc("comp_1").update({
      status: "RESOLVED",
      adminResponse: "Action completed.",
      reviewedBy: OWNER_UID,
      updatedAt: ts(-500),
    })
  );

  // Author can withdraw/delete own complaint
  await assertSucceeds(alice.collection("complaints").doc("comp_1").delete());
});

test("Full Moderator role: manage organizations, services, marketplaces & publish pending posts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const mod = testEnv.authenticatedContext(MOD_UID, { email: "mod@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Owner appoints user as Full Content & Info Moderator
  await assertSucceeds(
    owner.collection("admins").doc(MOD_UID).set({
      adminUid: MOD_UID,
      email: "mod@example.com",
      displayName: "Union Moderator",
      role: "CONTENT_MODERATOR",
      permissions: ["MODERATE_CONTENT", "MANAGE_INFO", "MANAGE_EMERGENCY", "MANAGE_MARKETPLACE", "MANAGE_JOBS_EDU", "MANAGE_COMPLAINTS"],
      active: true,
      assignedBy: OWNER_UID,
      createdAt: ts(-10000),
      updatedAt: ts(-10000),
    })
  );

  // Owner seeds an organization and emergency service; Alice creates a pending post & marketplace listing
  await owner.collection("local_directory").doc("org_1").set({
    authorId: OWNER_UID,
    domain: "INSTITUTION",
    subCategory: "School",
    name: "Trilochonpur High School",
    description: "Old description",
    wardNumber: 1,
    active: true,
    updatedAt: ts(-5000),
  });
  await owner.collection("emergency_contacts").doc("emg_1").set({
    authorId: OWNER_UID,
    serviceType: "AMBULANCE",
    name: "Union Ambulance",
    phone: "01700000000",
    active: true,
    updatedAt: ts(-5000),
  });
  await alice.collection("posts").doc("pending_job").set({
    authorId: ALICE_UID,
    authorName: "Alice",
    authorVerified: false,
    authorWard: 2,
    category: "JOB_AD",
    title: "Shop Helper",
    content: "Need helper at bazaar.",
    wardNumber: 2,
    status: "PENDING",
    likesCount: 0,
    commentsCount: 0,
    createdAt: ts(-4000),
    updatedAt: ts(-4000),
  });
  await alice.collection("marketplace_listings").doc("mkt_1").set({
    sellerId: ALICE_UID,
    sellerName: "Alice",
    sellerVerified: false,
    title: "Used Motorbike",
    description: "Good condition",
    category: "MOTORCYCLES",
    priceBdt: 95000,
    wardNumber: 2,
    status: "PENDING",
    createdAt: ts(-4000),
    updatedAt: ts(-4000),
  });

  // Moderator updates organization info & emergency service created by Owner
  await assertSucceeds(
    mod.collection("local_directory").doc("org_1").update({
      description: "Updated school timing and contact info",
      contactPhone: "01712345678",
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    mod.collection("emergency_contacts").doc("emg_1").update({
      phone: "01799999999",
      updatedAt: ts(-1000),
    })
  );

  // Moderator approves AND updates marketplace listing data
  await assertSucceeds(
    mod.collection("marketplace_listings").doc("mkt_1").update({
      priceBdt: 92000,
      status: "APPROVED",
      moderationNote: "Verified price & details",
      updatedAt: ts(-1000),
    })
  );

  // Moderator publishes pending post
  await assertSucceeds(
    mod.collection("posts").doc("pending_job").update({
      status: "PUBLISHED",
      updatedAt: ts(-1000),
    })
  );

  // Moderator still cannot self-promote or approve verifications without MANAGE_VERIFICATIONS
  await assertFails(
    mod.collection("admins").doc(MOD_UID).update({
      role: "GENERAL_ADMIN",
      updatedAt: ts(-500),
    })
  );
});

test("Service reports: status-wise blood requests (ACTIVE/FULFILLED) and marketplace (APPROVED/SOLD)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  await alice.collection("blood_requests").doc("req_done").set({
    requesterId: ALICE_UID,
    requesterName: "Alice",
    patientName: "Patient A",
    bloodGroup: "O+",
    unitsNeeded: 2,
    hospitalOrLocation: "Kaliganj Upazila Health Complex",
    wardNumber: 1,
    contactPhone: "01711111111",
    urgency: "URGENT",
    status: "ACTIVE",
    createdAt: ts(-5000),
    updatedAt: ts(-5000),
  });
  await alice.collection("blood_requests").doc("req_done").update({
    status: "FULFILLED",
    updatedAt: ts(-2000),
  });

  await alice.collection("blood_requests").doc("req_cancelled").set({
    requesterId: ALICE_UID,
    requesterName: "Alice",
    patientName: "Patient B",
    bloodGroup: "A+",
    unitsNeeded: 1,
    hospitalOrLocation: "Jhenaidah Sadar",
    wardNumber: 2,
    contactPhone: "01722222222",
    urgency: "NORMAL",
    status: "ACTIVE",
    createdAt: ts(-4000),
    updatedAt: ts(-4000),
  });
  await alice.collection("blood_requests").doc("req_cancelled").update({
    status: "CANCELLED",
    updatedAt: ts(-1000),
  });

  // Any signed-in user can query ACTIVE + FULFILLED blood requests for status reports
  await assertSucceeds(
    bob.collection("blood_requests").where("status", "in", ["ACTIVE", "FULFILLED"]).get()
  );

  // Regular user cannot list all blood requests unfiltered (would expose CANCELLED of others)
  await assertFails(bob.collection("blood_requests").get());

  // Emergency manager / Owner can list all blood requests regardless of status
  await assertSucceeds(owner.collection("blood_requests").get());

  // Marketplace status-wise list (APPROVED + SOLD)
  await alice.collection("marketplace_listings").doc("mkt_sold").set({
    sellerId: ALICE_UID,
    sellerName: "Alice",
    sellerVerified: false,
    title: "Bicycle",
    description: "Good condition",
    category: "BICYCLES",
    priceBdt: 6000,
    wardNumber: 1,
    status: "APPROVED",
    createdAt: ts(-3000),
    updatedAt: ts(-3000),
  });
  await alice.collection("marketplace_listings").doc("mkt_sold").update({
    status: "SOLD",
    updatedAt: ts(-1000),
  });

  await assertSucceeds(
    bob.collection("marketplace_listings").where("status", "in", ["APPROVED", "SOLD"]).get()
  );
  await assertFails(bob.collection("marketplace_listings").get());
  await assertSucceeds(owner.collection("marketplace_listings").get());
});

test("Education & Tuition: resident tutor/tuition posts, Got Tutor/Tuition mark, and official notices guard", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Regular resident cannot post official NOTICE
  await assertFails(
    alice.collection("education_notices").doc("edu_official").set({
      authorId: ALICE_UID,
      category: "NOTICE",
      title: "Fake School Holiday",
      details: "Not authorized",
      wardNumber: 1,
      active: true,
      createdAt: ts(-5000),
      updatedAt: ts(-5000),
    })
  );

  // Resident can post LOOKING_FOR_TUTOR and LOOKING_FOR_TUITION with OPEN status
  await assertSucceeds(
    alice.collection("education_notices").doc("tutor_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Begum",
      category: "LOOKING_FOR_TUTOR",
      title: "Need Class 8 Math & English Tutor",
      details: "5 days a week in the afternoon near Ward 3 bazaar.",
      subjectOrClass: "Class 8 • Math, English",
      scheduleOrFee: "3000 BDT/month",
      wardNumber: 3,
      contactInfo: "01711000001",
      status: "OPEN",
      active: true,
      createdAt: ts(-4000),
      updatedAt: ts(-4000),
    })
  );

  await assertSucceeds(
    bob.collection("education_notices").doc("tuition_1").set({
      authorId: BOB_UID,
      authorName: "Bob Hasan",
      category: "LOOKING_FOR_TUITION",
      title: "HSC Science Student Looking for Tuition",
      details: "Can teach Class 5-10 Science & Math across Ward 1-4.",
      subjectOrClass: "Class 5-10 • Math, Science",
      scheduleOrFee: "Negotiable",
      wardNumber: 2,
      contactInfo: "01811000002",
      status: "OPEN",
      active: true,
      createdAt: ts(-3000),
      updatedAt: ts(-3000),
    })
  );

  // Bob cannot mark Alice's post as FULFILLED
  await assertFails(
    bob.collection("education_notices").doc("tutor_1").update({
      status: "FULFILLED",
      updatedAt: ts(-1000),
    })
  );

  // Alice marks her own tutor search as FULFILLED ("Got Tutor")
  await assertSucceeds(
    alice.collection("education_notices").doc("tutor_1").update({
      status: "FULFILLED",
      updatedAt: ts(-1000),
    })
  );

  // Residents can query active posts; Owner can list all posts for Super Admin Report
  await assertSucceeds(bob.collection("education_notices").where("active", "==", true).get());
  await assertSucceeds(owner.collection("education_notices").get());
});

test("Emergency contacts: PERSON & OTHER categories with profession field", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Regular resident cannot create emergency contacts
  await assertFails(
    alice.collection("emergency_contacts").doc("emg_person").set({
      authorId: ALICE_UID,
      serviceType: "PERSON",
      name: "Md. Karim",
      profession: "UP Chairman",
      phone: "01711112222",
      active: true,
      updatedAt: ts(-2000),
    })
  );

  // Invalid serviceType must fail
  await assertFails(
    owner.collection("emergency_contacts").doc("emg_bad").set({
      authorId: OWNER_UID,
      serviceType: "UNKNOWN_TYPE",
      name: "Test",
      phone: "01700000000",
      active: true,
      updatedAt: ts(-2000),
    })
  );

  // Owner / Emergency Manager can add PERSON and OTHER with profession
  await assertSucceeds(
    owner.collection("emergency_contacts").doc("emg_person").set({
      authorId: OWNER_UID,
      serviceType: "PERSON",
      name: "Md. Karim",
      profession: "UP Chairman",
      phone: "01711112222",
      address: "Trilochonpur Union Parishad",
      wardNumber: 1,
      officialSourceNote: "Verified Public Representative",
      active: true,
      updatedAt: ts(-2000),
    })
  );

  await assertSucceeds(
    owner.collection("emergency_contacts").doc("emg_other").set({
      authorId: OWNER_UID,
      serviceType: "OTHER",
      name: "Kaliganj Police Station",
      profession: "Law Enforcement / Thana",
      phone: "01320146500",
      wardNumber: 0,
      active: true,
      updatedAt: ts(-1500),
    })
  );

  // Update profession succeeds
  await assertSucceeds(
    owner.collection("emergency_contacts").doc("emg_person").update({
      profession: "Acting UP Chairman",
      updatedAt: ts(-500),
    })
  );

  // Signed-in resident can list active emergency contacts
  await assertSucceeds(alice.collection("emergency_contacts").where("active", "==", true).get());
});

test("Local directory (institutions, businesses, agriculture) & community notices with specific fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // Regular resident cannot create directory entries or official notices
  await assertFails(
    alice.collection("local_directory").doc("dir_bad").set({
      authorId: ALICE_UID,
      domain: "BUSINESS",
      subCategory: "GROCERY_BAZAR",
      name: "Alice Store",
      description: "Groceries",
      active: true,
      updatedAt: ts(-2000),
    })
  );
  await assertFails(
    alice.collection("community_notices").doc("notice_bad").set({
      authorId: ALICE_UID,
      noticeType: "EVENT",
      title: "Unofficial Event",
      body: "Test",
      pinned: false,
      active: true,
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Info Manager / Owner creates domain-specific directory entries
  await assertSucceeds(
    owner.collection("local_directory").doc("inst_1").set({
      authorId: OWNER_UID,
      domain: "INSTITUTION",
      subCategory: "SCHOOL",
      name: "Trilochonpur Govt Primary School",
      description: "Classes 1-5 with midday meal support.",
      headOrContactName: "Md. Rafiqul Islam (Head Teacher)",
      hoursOrSeason: "Sun-Thu • 9:00 AM - 4:00 PM",
      extraNote: "EIIN: 112233",
      wardNumber: 1,
      villageName: "Trilochonpur",
      contactPhone: "01711223344",
      active: true,
      updatedAt: ts(-2000),
    })
  );

  await assertSucceeds(
    owner.collection("local_directory").doc("agri_1").set({
      authorId: OWNER_UID,
      domain: "AGRICULTURE",
      subCategory: "FERTILIZER_SEED",
      name: "Kaliganj Agro & Seed Point",
      description: "BRRI dhan-28, urea, DAP & crop protection advisory.",
      headOrContactName: "Boro & Aman Rice / Vegetables",
      hoursOrSeason: "Rabi & Kharif • 7 AM - 8 PM",
      extraNote: "Check govt-fixed fertilizer price chart before buying.",
      wardNumber: 3,
      villageName: "Bazar Para",
      contactPhone: "01811223344",
      active: true,
      updatedAt: ts(-1800),
    })
  );

  // Update optional fields cleanly
  await assertSucceeds(
    owner.collection("local_directory").doc("agri_1").update({
      hoursOrSeason: "Daily 7:00 AM - 9:00 PM",
      extraNote: "Updated subsidy seed stock available.",
      updatedAt: ts(-500),
    })
  );

  // Create & update Community Notice with venue & organizerOrContact
  await assertSucceeds(
    owner.collection("community_notices").doc("notice_1").set({
      authorId: OWNER_UID,
      noticeType: "EVENT",
      title: "Free Vaccination & Health Camp",
      body: "Seasonal immunization and blood pressure checkup for all residents.",
      wardNumber: 0,
      eventDate: "15 Dec 2026, 9:00 AM",
      venue: "Union Parishad Courtyard",
      organizerOrContact: "Upazila Health Team • 01755001122",
      pinned: true,
      active: true,
      createdAt: ts(-1500),
      updatedAt: ts(-1500),
    })
  );

  await assertSucceeds(
    owner.collection("community_notices").doc("notice_1").update({
      venue: "Trilochonpur High School Ground",
      updatedAt: ts(-400),
    })
  );

  await assertSucceeds(alice.collection("local_directory").where("active", "==", true).get());
  await assertSucceeds(alice.collection("community_notices").where("active", "==", true).get());
});



