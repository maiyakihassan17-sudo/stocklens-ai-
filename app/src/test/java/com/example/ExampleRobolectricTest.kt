package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.StockLensRepository
import com.example.data.local.SeedData
import com.example.data.local.SkuEntity
import com.example.data.local.StockLensDatabase
import com.example.data.model.LedgerEventType
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.OwnerPinManager
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("StockLens", appName)
    }

    @Test
    fun `ownerPinManager sets verifies locks out after 5 failures and resets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = OwnerPinManager(context)
        val uid = "owner_test_uid"

        assertFalse(manager.hasPin(uid))
        assertFalse(manager.setPin(uid, "12")) // too short
        assertFalse(manager.setPin(uid, "abcd")) // non-digits
        assertTrue(manager.setPin(uid, "2580"))
        assertTrue(manager.hasPin(uid))

        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "2580", nowMs = 1000L))
        assertFalse(manager.hasPin("other_uid"))

        // 4 wrong attempts -> Invalid with remaining attempts
        for (attempt in 1..4) {
            val res = manager.verifyPin(uid, "0000", nowMs = 2000L)
            assertEquals(OwnerPinManager.VerifyResult.Invalid(5 - attempt), res)
        }
        // 5th wrong attempt triggers 30s lockout
        val locked = manager.verifyPin(uid, "0000", nowMs = 2000L)
        assertEquals(OwnerPinManager.VerifyResult.LockedOut(30), locked)

        // Even correct PIN is rejected during lockout window
        assertTrue(manager.verifyPin(uid, "2580", nowMs = 15_000L) is OwnerPinManager.VerifyResult.LockedOut)

        // Succeeds after 30s lockout expires
        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "2580", nowMs = 33_000L))
    }

    @Test
    fun `repository rejects negative stock credit limit excess and queues custom sku opening ledger`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val db = Room.inMemoryDatabaseBuilder(context, StockLensDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val bundle = SeedData.create(now = 1_770_000_000_000L)
            dao.resetAllWithSeed(
                businesses = bundle.businesses,
                branches = bundle.branches,
                skus = bundle.skus,
                ledger = bundle.ledger,
                audits = bundle.audits,
                intakes = bundle.intakes,
                customers = bundle.customers,
                creditTxs = bundle.creditTxs
            )
            val firestore = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            val repo = StockLensRepository(dao, FirestoreSyncRepository(firestore, "test_uid"))

            // Reject sale exceeding book stock (bm_paint has 9 buckets)
            val overStock = repo.submitSale(
                businessId = SeedData.BIZ_BUILDING,
                branchId = SeedData.BR_ORILE,
                templateId = "building_materials",
                skuId = "bm_paint",
                inputQuantity = 10,
                useBulkUnit = false,
                paymentMethod = PaymentMethod.CASH,
                creditCustomerId = null,
                role = UserRole.OWNER,
                staffDisplayName = "Owner",
                isOnline = false
            )
            assertTrue(overStock.isFailure)
            assertEquals(9, dao.getSkuById("bm_paint")?.currentBookStock)

            // Reject credit sale exceeding credit limit (cust_bm_1 limit 850k, owed 345k, 12 coils @ 51k = 612k -> 957k > 850k)
            val overCredit = repo.submitSale(
                businessId = SeedData.BIZ_BUILDING,
                branchId = SeedData.BR_ORILE,
                templateId = "building_materials",
                skuId = "bm_cable",
                inputQuantity = 12,
                useBulkUnit = false,
                paymentMethod = PaymentMethod.ON_CREDIT,
                creditCustomerId = "cust_bm_1",
                role = UserRole.OWNER,
                staffDisplayName = "Owner",
                isOnline = false
            )
            assertTrue(overCredit.isFailure)
            assertEquals(18, dao.getSkuById("bm_cable")?.currentBookStock)

            // Adding new custom SKU creates unsynced OPENING ledger entry scoped to ORILE branch only
            val customSku = SkuEntity(
                id = "custom_test_1",
                businessId = SeedData.BIZ_BUILDING,
                branchId = SeedData.BR_ORILE,
                templateId = "building_materials",
                name = "Test Wheelbarrow",
                skuCode = "CUST-WB-1",
                category = "General Hardware",
                bulkUnitName = "Pack",
                retailUnitName = "Unit",
                unitsPerBulk = 2,
                openingStock = 10,
                currentBookStock = 10,
                lastVerifiedCount = 10,
                reorderPoint = 3,
                costPriceNaira = 28000.0,
                previousCostPriceNaira = 28000.0,
                sellingPriceNaira = 34000.0,
                marginPercentFloor = 15.0,
                regulatoryCode = "",
                expiryDateIso = null,
                sampleDrawableKey = null
            )
            repo.upsertCustomSku(customSku, isNew = true, isOnline = false)
            val orileUnsynced = dao.getUnsyncedLedgerByWorkspace(SeedData.BIZ_BUILDING, SeedData.BR_ORILE)
            val lekkiUnsynced = dao.getUnsyncedLedgerByWorkspace(SeedData.BIZ_BUILDING, SeedData.BR_LEKKI)
            assertTrue(
                orileUnsynced.any {
                    it.skuId == "custom_test_1" &&
                        it.eventType == LedgerEventType.OPENING.name &&
                        it.deltaUnits == 10
                }
            )
            assertTrue(lekkiUnsynced.none { it.skuId == "custom_test_1" })
        } finally {
            db.close()
        }
    }
}
