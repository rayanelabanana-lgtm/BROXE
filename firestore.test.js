const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid";
const OWNER_EMAIL = "rayanelabanana@gmail.com";
const EDITOR_UID = "editor_sam";
const COURIER_UID = "courier_yassine";
const CLIENT_UID = "client_alice";
const OTHER_UID = "client_bob";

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

function sampleProduct(creatorUid) {
  const now = new Date(Date.now() - 2000);
  return {
    creatorUid,
    title: "Hoodie Heavyweight Noir",
    category: "HOODIES",
    priceEur: 89.0,
    stock: 12,
    newDrop: true,
    description: "Coupe oversize 480g.",
    details: "100% coton biologique",
    sizesCsv: "S,M,L,XL",
    sizeStockCsv: "S:3,M:4,L:3,XL:2",
    quality: "Coton bio 480g/m² · Premium",
    fitGuide: "Oversize — prenez votre taille habituelle",
    colorName: "Noir délavé",
    imageRef: "preset:hoodie",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleOrder(clientUid = CLIENT_UID) {
  const now = new Date(Date.now() - 2000);
  return {
    orderCode: "BRX-1234",
    clientUid,
    courierUid: "",
    clientName: "Alice Martin",
    clientPhone: "0612345678",
    deliveryAddress: "14 Rue de Rivoli, Paris",
    landmarkNotes: "Portail noir, interphone 12",
    itemsSummary: "1x Hoodie Heavyweight Noir (L)",
    subtotalEur: 89.0,
    deliveryFeeEur: 4.9,
    totalEur: 93.9,
    paymentMethod: "CASH",
    cashChangeNote: "Billet de 100 EUR",
    status: "CONFIRMED",
    courierName: "Livreur BROXE",
    courierProgress: 0.08,
    etaMinutes: 28,
    createdAt: now,
    updatedAt: now,
  };
}

test("Only owner can read/write secret access codes", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(alice.collection("app_config").doc("access_codes").set({
    creatorCode: "TEST-EDIT",
    courierCode: "TEST-LIVR",
    updatedAt: now,
  }));

  await assertSucceeds(owner.collection("app_config").doc("access_codes").set({
    creatorCode: "BRX-EDIT-91",
    courierCode: "BRX-LIVR-42",
    updatedAt: now,
  }));

  // Non-owners can NEVER read the secret codes
  await assertFails(alice.collection("app_config").doc("access_codes").get());
  await assertSucceeds(owner.collection("app_config").doc("access_codes").get());
});

test("Collaborator redeems secret creator code to publish garments; wrong code fails", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const editor = testEnv.authenticatedContext(EDITOR_UID, { email: "sam@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(owner.collection("app_config").doc("access_codes").set({
    creatorCode: "BRX-EDIT-91",
    courierCode: "BRX-LIVR-42",
    updatedAt: now,
  }));

  // Editor cannot publish before redeeming valid code
  await assertFails(editor.collection("products").doc("p1").set(sampleProduct(EDITOR_UID)));

  // Wrong code rejected
  await assertFails(editor.collection("authorized_editors").doc(EDITOR_UID).set({
    uid: EDITOR_UID,
    displayName: "Sam",
    role: "EDITOR",
    codeUsed: "WRONG-CODE",
    createdAt: now,
  }));

  // Correct creator code succeeds
  await assertSucceeds(editor.collection("authorized_editors").doc(EDITOR_UID).set({
    uid: EDITOR_UID,
    displayName: "Sam",
    role: "EDITOR",
    codeUsed: "BRX-EDIT-91",
    createdAt: now,
  }));

  // Editor can now publish clothes
  await assertSucceeds(editor.collection("products").doc("p1").set(sampleProduct(EDITOR_UID)));

  // Editor CANNOT access courier space orders or secret codes
  await assertFails(editor.collection("app_config").doc("access_codes").get());

  // Owner revokes editor -> immediately loses publish access
  await assertSucceeds(owner.collection("authorized_editors").doc(EDITOR_UID).delete());
  await assertFails(editor.collection("products").doc("p2").set(sampleProduct(EDITOR_UID)));
});

test("Courier redeems secret courier code to view locations, update status, and chat with client", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const bob = testEnv.authenticatedContext(OTHER_UID).firestore();
  const courier = testEnv.authenticatedContext(COURIER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(owner.collection("app_config").doc("access_codes").set({
    creatorCode: "BRX-EDIT-91",
    courierCode: "BRX-LIVR-42",
    updatedAt: now,
  }));

  await assertSucceeds(alice.collection("orders").doc("o1").set(sampleOrder(CLIENT_UID)));

  // Before redeeming code, courier cannot list orders or read Alice's location
  await assertFails(courier.collection("orders").get());
  await assertFails(bob.collection("orders").doc("o1").get());

  // Redeem courier code
  await assertSucceeds(courier.collection("authorized_couriers").doc(COURIER_UID).set({
    uid: COURIER_UID,
    displayName: "Yassine",
    role: "COURIER",
    codeUsed: "BRX-LIVR-42",
    createdAt: now,
  }));

  // Courier can now view orders and locations, update status & GPS, and chat
  await assertSucceeds(courier.collection("orders").get());
  await assertSucceeds(courier.collection("orders").doc("o1").update({
    courierUid: COURIER_UID,
    courierName: "Yassine",
    status: "ON_THE_WAY",
    courierProgress: 0.72,
    etaMinutes: 8,
    courierLat: 48.858,
    courierLng: 2.35,
    updatedAt: now,
  }));
  await assertSucceeds(courier.collection("orders").doc("o1").collection("messages").doc("m1").set({
    orderId: "o1",
    clientUid: CLIENT_UID,
    courierUid: COURIER_UID,
    senderUid: COURIER_UID,
    senderRole: "COURIER",
    senderName: "Yassine",
    text: "J'arrive dans 5 minutes !",
    createdAt: now,
  }));

  // Courier CANNOT modify totalEur or publish clothes
  await assertFails(courier.collection("orders").doc("o1").update({
    totalEur: 1.0,
    updatedAt: now,
  }));
  await assertFails(courier.collection("products").doc("p9").set(sampleProduct(COURIER_UID)));
});
