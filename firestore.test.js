const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "merchant_alice";
const BOB_UID = "merchant_bob";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleProduct(ts) {
  return {
    sku: "KOP-001",
    name: "Es Kopi Susu Gula Aren",
    category: "Minuman",
    unit: "cup",
    costPrice: 8000,
    sellPrice: 18000,
    discountPercent: 0,
    stock: 45,
    minStock: 10,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleCustomer(ts) {
  return {
    name: "Budi Santoso",
    phone: "081234567890",
    tier: "GOLD",
    discountPercent: 10,
    points: 120,
    totalSpent: 450000,
    notes: "Pelanggan tetap",
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleTransaction(ts) {
  return {
    receiptNumber: "KK-20261224-001",
    customerId: "cust_1",
    customerName: "Budi Santoso",
    customerPhone: "081234567890",
    items: [
      {
        productId: "prod_1",
        productName: "Es Kopi Susu Gula Aren",
        quantity: 2,
        unitSellPrice: 18000,
        unitCostPrice: 8000,
        discountPercent: 0,
        lineTotal: 36000,
      },
    ],
    itemCount: 2,
    subtotal: 36000,
    productDiscount: 0,
    memberDiscount: 3600,
    manualDiscount: 0,
    taxPercent: 11,
    taxAmount: 3564,
    taxInclusive: false,
    totalAmount: 35964,
    costOfGoodsTotal: 16000,
    grossProfit: 16400,
    paymentMethod: "QRIS",
    amountPaid: 35964,
    changeAmount: 0,
    notes: "Less ice",
    dateYmd: "2026-12-24",
    monthYm: "2026-12",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated access is denied across POS collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauth.collection(`users/${ALICE_UID}/products`).doc("prod_1").set(sampleProduct(ts))
  );
  await assertFails(unauth.collection(`users/${ALICE_UID}/transactions`).get());
});

test("Merchant owner can create, update, list products; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_1").set(sampleProduct(ts))
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      stock: 42,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/products`).get());

  // Cross-user isolation
  await assertFails(bob.collection(`users/${ALICE_UID}/products`).doc("prod_1").get());
  await assertFails(bob.collection(`users/${ALICE_UID}/products`).get());

  // Reject ghost field / @DocumentId id field
  await assertFails(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_2").set({
      ...sampleProduct(ts),
      id: "prod_2",
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_3").set(
      sampleProduct(new Date(Date.now() + 60000))
    )
  );
});

test("Customer membership & transaction ledger rules enforced", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/customers`).doc("cust_1").set(sampleCustomer(ts))
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").set(sampleTransaction(ts))
  );
  // Deleting sales receipts is blocked for ledger integrity
  await assertFails(
    alice.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").delete()
  );
  // Invalid payment method rejected
  await assertFails(
    alice.collection(`users/${ALICE_UID}/transactions`).doc("tx_2").set({
      ...sampleTransaction(ts),
      paymentMethod: "CRYPTO",
    })
  );
});

test("Stock movements, expenses, shifts, and theme/printer settings validated", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/stock_movements`).doc("mov_1").set({
      productId: "prod_1",
      productName: "Es Kopi Susu Gula Aren",
      movementType: "IN",
      quantity: 20,
      unitCost: 8000,
      note: "Restock supplier",
      reference: "PO-001",
      dateYmd: "2026-12-24",
      monthYm: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Owner can edit & delete stock movements
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/stock_movements`).doc("mov_1").update({
      quantity: 25,
      note: "Revisi jumlah masuk",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection(`users/${ALICE_UID}/stock_movements`).doc("mov_1").delete()
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/stock_movements`).doc("mov_1").delete()
  );

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      title: "Listrik & Air",
      category: "Listrik",
      amount: 350000,
      note: "Tagihan Desember",
      paidFromDrawer: true,
      dateYmd: "2026-12-24",
      monthYm: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/shifts`).doc("shift_1").set({
      cashierName: "Rani",
      status: "OPEN",
      openingCash: 200000,
      expectedCash: 200000,
      actualCash: 0,
      cashSales: 0,
      nonCashSales: 0,
      drawerExpenses: 0,
      variance: 0,
      txCount: 0,
      notes: "Shift pagi",
      openedAtMillis: Date.now() - 3600000,
      closedAtMillis: 0,
      dateYmd: "2026-12-24",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/shifts`).doc("shift_1").update({
      status: "CLOSED",
      expectedCash: 450000,
      actualCash: 450000,
      cashSales: 250000,
      nonCashSales: 120000,
      drawerExpenses: 0,
      variance: 0,
      txCount: 8,
      closedAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection(`users/${ALICE_UID}/shifts`).doc("shift_1").get()
  );

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/settings`).doc("store_config").set({
      storeName: "Kopi KasirKita",
      storeAddress: "Jl. Sudirman No. 12, Jakarta",
      storePhone: "081298765432",
      receiptFooter: "Terima kasih atas kunjungan Anda!",
      taxEnabled: true,
      taxPercent: 11,
      taxInclusive: false,
      globalDiscountPercent: 0,
      paperWidthMm: 58,
      printerName: "RPP02N",
      printerAddress: "AA:BB:CC:DD:EE:FF",
      themeKey: "OCEAN",
      fontKey: "POPPINS",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Invalid paper width or themeKey rejected
  await assertFails(
    alice.collection(`users/${ALICE_UID}/settings`).doc("store_config").update({
      paperWidthMm: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection(`users/${ALICE_UID}/settings`).doc("store_config").update({
      themeKey: "NEON_INVALID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
