const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing/dist/index.cjs.js');
const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');

const PROJECT_ID = 'gen-lang-client-0686476242';
const DATABASE_ID = 'ai-studio-android-stocklen-2a825a23-b30c-4afb-956e-0c842df17c68';

let testEnv;

const pastTime = () => new Date(Date.now() - 2000);

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085
    }
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function dbFor(uid) {
  return testEnv.authenticatedContext(uid).firestore(DATABASE_ID);
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

test('Unauthenticated users are blocked from reading, listing, or writing', async () => {
  const db = unauthDb();
  await assertFails(db.collection('users').doc('owner1').get());
  await assertFails(db.collection('users/owner1/skus').where('templateId', '==', 'building_materials').get());
  await assertFails(db.collection('users').doc('owner1').set({ uid: 'owner1' }));
});

test('Owner can manage profile and manager permissions while cross-tenant access fails', async () => {
  const ownerDb = dbFor('YxmdWd7uLbSuhguwPdOhfMK2YCB3');
  const otherDb = dbFor('other_user_999');
  const ts = pastTime();

  await assertSucceeds(
    ownerDb.doc('users/YxmdWd7uLbSuhguwPdOhfMK2YCB3').set({
      uid: 'YxmdWd7uLbSuhguwPdOhfMK2YCB3',
      displayName: 'Hassan Maiyaki',
      email: 'maiyakihassan17@gmail.com',
      activeTemplateId: 'building_materials',
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertSucceeds(
    ownerDb.doc('users/YxmdWd7uLbSuhguwPdOhfMK2YCB3/managerPermissions/default').set({
      viewDashboard: true,
      viewFinancialValues: false,
      viewAuditHistory: true,
      allowCameraAudit: true,
      allowIntakeOcr: true,
      allowPriceUpdates: false,
      allowCounterSales: true,
      viewCreditLedger: true,
      allowWhatsappShare: false,
      allowVoiceAssistant: true,
      allowQuarantineOverride: false,
      updatedByName: 'Hassan Maiyaki',
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertFails(otherDb.doc('users/YxmdWd7uLbSuhguwPdOhfMK2YCB3/managerPermissions/default').get());
  await assertFails(
    otherDb.doc('users/YxmdWd7uLbSuhguwPdOhfMK2YCB3/managerPermissions/default').update({
      viewFinancialValues: true,
      updatedAt: ts
    })
  );
});

test('Owner can list all scoped subcollections (empty & populated) matching Kotlin queries; cross-user list denied', async () => {
  const uid = 'YxmdWd7uLbSuhguwPdOhfMK2YCB3';
  const ownerDb = dbFor(uid);
  const otherDb = dbFor('attacker_uid');
  const ts = pastTime();

  // Empty collection list queries MUST succeed for owner (exact Kotlin queries)
  await assertSucceeds(ownerDb.collection(`users/${uid}/skus`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/audits`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/intakes`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/ledger`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/creditCustomers`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/creditTxs`).where('templateId', '==', 'building_materials').get());

  // Cross-user list queries MUST fail
  await assertFails(otherDb.collection(`users/${uid}/skus`).where('templateId', '==', 'building_materials').get());
  await assertFails(otherDb.collection(`users/${uid}/creditCustomers`).where('templateId', '==', 'building_materials').get());
  await assertFails(otherDb.collection(`users/${uid}/ledger`).where('templateId', '==', 'building_materials').get());

  // Populate documents matching Kotlin toCreateMap()
  await assertSucceeds(
    ownerDb.doc(`users/${uid}/skus/bm_cement`).set({
      templateId: 'building_materials',
      name: 'Dangote 42.5R Cement 50kg',
      skuCode: 'DNG-425R-50',
      category: 'Cement & Aggregates',
      bulkUnitName: 'Ton',
      retailUnitName: 'Bag',
      unitsPerBulk: 20,
      openingStock: 160,
      currentBookStock: 142,
      lastVerifiedCount: 138,
      reorderPoint: 60,
      costPriceNaira: 8100,
      previousCostPriceNaira: 7650,
      sellingPriceNaira: 8900,
      marginPercentFloor: 10,
      regulatoryCode: 'SON NIS 444-1:2018',
      sampleDrawableKey: 'drawable:img_sample_cement_stack',
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertSucceeds(
    ownerDb.doc(`users/${uid}/creditCustomers/cust_bm_1`).set({
      templateId: 'building_materials',
      customerName: 'Engr. Tunde Adebayo',
      phoneNumber: '+2348034419021',
      businessOrSiteName: 'Lekki Phase 2 Duplex Site',
      creditLimitNaira: 850000,
      outstandingBalanceNaira: 345000,
      lastPurchaseSummary: '30 Bags Dangote Cement',
      oldestInvoiceTimestampMs: 1700000000000,
      lastPaymentTimestampMs: 1700100000000,
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertSucceeds(ownerDb.collection(`users/${uid}/skus`).where('templateId', '==', 'building_materials').get());
  await assertSucceeds(ownerDb.collection(`users/${uid}/creditCustomers`).where('templateId', '==', 'building_materials').get());
});

test('SKU updates respect allowlist while immutable logs block update/delete', async () => {
  const uid = 'owner_a';
  const ownerDb = dbFor(uid);
  const ts = pastTime();

  await assertSucceeds(
    ownerDb.doc(`users/${uid}/skus/bm_cement`).set({
      templateId: 'building_materials',
      name: 'Dangote 42.5R Cement 50kg',
      skuCode: 'DNG-425R-50',
      category: 'Cement & Aggregates',
      bulkUnitName: 'Ton',
      retailUnitName: 'Bag',
      unitsPerBulk: 20,
      openingStock: 160,
      currentBookStock: 142,
      lastVerifiedCount: 138,
      reorderPoint: 60,
      costPriceNaira: 8100,
      previousCostPriceNaira: 7650,
      sellingPriceNaira: 8900,
      marginPercentFloor: 10,
      regulatoryCode: 'SON NIS 444-1:2018',
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertSucceeds(
    ownerDb.doc(`users/${uid}/skus/bm_cement`).update({
      currentBookStock: 140,
      sellingPriceNaira: 9100,
      updatedAt: new Date(Date.now() - 500)
    })
  );

  await assertFails(
    ownerDb.doc(`users/${uid}/skus/bm_cement`).update({
      createdAt: new Date(1000),
      updatedAt: ts
    })
  );

  await assertSucceeds(
    ownerDb.doc(`users/${uid}/audits/aud_1`).set({
      templateId: 'building_materials',
      skuId: 'bm_cement',
      skuName: 'Dangote 42.5R Cement 50kg',
      bookStockAtAudit: 142,
      aiDetectedCount: 138,
      confirmedPhysicalCount: 138,
      varianceUnits: -4,
      varianceValueNaira: -32400,
      aiExplanation: '6 pallets x 20 + 18 open bags',
      confidenceScore: 96,
      lightingFlag: false,
      imageUriOrDrawable: 'drawable:img_sample_cement_stack',
      staffName: 'Chinedu Okafor',
      staffRole: 'Attendant',
      gpsCoordinates: '6.4698° N, 3.3568° E',
      deviceId: 'SL-AND-8821',
      timestampMs: 1730000000000,
      createdAt: ts
    })
  );

  await assertFails(ownerDb.doc(`users/${uid}/audits/aud_1`).update({ confirmedPhysicalCount: 142 }));
  await assertFails(ownerDb.doc(`users/${uid}/audits/aud_1`).delete());
});

test('Intake records validate supplier delivery speed and invoice accuracy fields', async () => {
  const uid = 'owner_intake';
  const ownerDb = dbFor(uid);
  const ts = pastTime();

  await assertSucceeds(
    ownerDb.doc(`users/${uid}/intakes/int_valid_1`).set({
      templateId: 'building_materials',
      supplierName: 'Dangote Cement Distributors Ltd',
      waybillNumber: 'WB-DNG-88412',
      skuId: 'bm_cement',
      itemDescription: 'Dangote 42.5R Cement 50kg',
      quantityAdded: 40,
      orderedQuantity: 40,
      deliveredOnTime: true,
      deliveryHours: 5,
      invoiceMatched: true,
      unitCostNaira: 8100,
      previousCostNaira: 7650,
      recommendedMinSellPriceNaira: 9000,
      priceJumpPercent: 5.9,
      batchNumber: 'DNG-OBJ-2025-11A',
      expiryDateIso: '',
      nafdacNumber: '',
      sonStandard: 'SON NIS 444-1:2018',
      complianceStatus: 'CLEARED',
      complianceNotes: 'SON & quantity verified.',
      nearExpiryFlag: false,
      staffName: 'Oga Emeka',
      timestampMs: 1730000000000,
      createdAt: ts,
      updatedAt: ts
    })
  );

  await assertFails(
    ownerDb.doc(`users/${uid}/intakes/int_bad_hours`).set({
      templateId: 'building_materials',
      supplierName: 'Bad Logistics',
      waybillNumber: 'WB-BAD-1',
      itemDescription: 'Tiles',
      quantityAdded: 10,
      orderedQuantity: 10,
      deliveredOnTime: false,
      deliveryHours: 9999,
      invoiceMatched: false,
      unitCostNaira: 5000,
      previousCostNaira: 5000,
      recommendedMinSellPriceNaira: 6000,
      priceJumpPercent: 0,
      batchNumber: 'B-1',
      expiryDateIso: '',
      nafdacNumber: '',
      sonStandard: '',
      complianceStatus: 'QUARANTINED',
      complianceNotes: 'Mismatch',
      nearExpiryFlag: false,
      staffName: 'Oga Emeka',
      timestampMs: 1730000000000,
      createdAt: ts,
      updatedAt: ts
    })
  );
});

