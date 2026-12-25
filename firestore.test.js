const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "rakibul866988747@gmail.com";
const ADMIN_UID = "admin_owner_uid";
const USER_UID = "regular_user_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function validConfig(overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    configVersion: 1,
    displayAppName: "MR Calculator",
    appDescription: "White Liquid Glass calculator with encrypted vault.",
    developerName: "MR Calculator Team",
    developerInfo: "Independent Android engineering.",
    contactEmail: "support@mrcalculator.app",
    websiteUrl: "https://mrcalculator.app",
    aboutContent: "Built for precision and privacy.",
    supportInfo: "Email support for assistance.",
    copyrightText: "© 2026 MR Calculator.",
    brandingTagline: "Precision in Liquid Glass",
    latestVersionName: "2.0",
    latestVersionCode: 2,
    minSupportedVersion: "1.0",
    releaseDate: "December 2026",
    releaseNotes: "V2.0 Premium Edition release notes.",
    privacyPolicyVersion: "2.0",
    privacyPolicyUpdated: "December 25, 2026",
    privacyPolicyIntro: "Local-first privacy policy.",
    privacyDataNote: "No personal vault files ever leave the device.",
    termsSummary: "Informational calculator tools.",
    announcementTitle: "Welcome to V2",
    announcementMessage: "Remote config enabled.",
    announcementActive: true,
    maintenanceMode: false,
    maintenanceTitle: "Scheduled Maintenance",
    maintenanceMessage: "Online services are temporarily unavailable.",
    defaultThemeMode: "LIGHT",
    scientificEnabled: true,
    converterEnabled: true,
    toolsEnabled: true,
    historyEnabled: true,
    vaultEnabled: true,
    liquidGlassControlEnabled: true,
    themeOptionsEnabled: true,
    updatedBy: ADMIN_EMAIL,
    createdAt: past,
    updatedAt: past,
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

test("Public client: can read app_config/current and list open_source_licenses, cannot write or read admin logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("app_config").doc("current").set(validConfig());
    await db.collection("open_source_licenses").doc("lib_compose").set({
      name: "Jetpack Compose",
      version: "2026.06.01",
      organization: "Google",
      licenseType: "Apache License 2.0",
      copyrightNotice: "Copyright AOSP",
      licenseText: "Apache 2.0",
      sortOrder: 1,
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    });
  });

  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauth.collection("app_config").doc("current").get());
  await assertSucceeds(unauth.collection("open_source_licenses").get());

  // Denied writes & admin-only collections
  await assertFails(unauth.collection("app_config").doc("current").update({ displayAppName: "Hacked" }));
  await assertFails(unauth.collection("app_config").get());
  await assertFails(unauth.collection("admin_activity_logs").get());
  await assertFails(unauth.collection("config_history").get());
  await assertFails(unauth.collection("admins").get());
});

test("Email spoofing defense: unverified matching admin email is denied", async () => {
  const spoofed = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofed.collection("app_config").doc("current").set(validConfig()));
  await assertFails(spoofed.collection("admin_activity_logs").get());
});

test("Regular authenticated user: denied all admin writes and private reads", async () => {
  const userDb = testEnv
    .authenticatedContext(USER_UID, { email: "someone@example.com", email_verified: true })
    .firestore();
  await assertFails(userDb.collection("app_config").doc("current").set(validConfig()));
  await assertFails(userDb.collection("admins").doc(USER_UID).set({ email: "someone@example.com", role: "OWNER", enabled: true }));
  await assertFails(userDb.collection("config_history").get());
});

test("Verified admin: can create/update app_config/current, append history & logs, cannot delete or mutate history/logs", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("app_config").doc("current").set(validConfig()));

  // Shadow field rejected
  await assertFails(
    adminDb.collection("app_config").doc("current").set(validConfig({ evilField: true }))
  );

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("app_config").doc("current").update({
      configVersion: 2,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    adminDb.collection("app_config").doc("current").update({
      configVersion: 2,
      displayAppName: "MR Calculator V2",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    adminDb.collection("app_config").doc("current").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Append-only audit log create allowed, update/delete denied
  const logRef = adminDb.collection("admin_activity_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      action: "CONFIG_PUBLISHED",
      detail: "Published v2",
      actorEmail: ADMIN_EMAIL,
      actorUid: ADMIN_UID,
      source: "WEB_ADMIN",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(logRef.update({ detail: "tampered" }));
  await assertFails(logRef.delete());

  // Immutable config history create allowed, update/delete denied
  const histRef = adminDb.collection("config_history").doc("v2");
  await assertSucceeds(
    histRef.set({
      versionNumber: 2,
      changeSummary: "Initial v2 config",
      actorEmail: ADMIN_EMAIL,
      snapshot: { displayAppName: "MR Calculator V2" },
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(histRef.update({ changeSummary: "tampered" }));
  await assertFails(histRef.delete());
});
