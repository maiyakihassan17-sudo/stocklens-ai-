package com.example

import android.content.SharedPreferences
import com.example.data.local.LocalSubscriptionStore
import com.example.data.local.SeedData
import com.example.data.model.AuditChainStatus
import com.example.data.model.PlanCheckoutMethod
import com.example.data.model.SubscriptionPlanId
import com.example.util.ComplianceValidator
import com.example.util.NairaFormatter
import com.example.util.OwnerPinManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun seedData_ledgerBalancesMatchOpeningAndCurrentBookStock() {
        val bundle = SeedData.create(now = 1_770_000_000_000L)
        for (sku in bundle.skus) {
            val deltas = bundle.ledger
                .filter { it.skuId == sku.id }
                .sumOf { it.deltaUnits }
            assertEquals(
                "Ledger mismatch for SKU ${sku.id}",
                sku.currentBookStock,
                sku.openingStock + deltas
            )
        }
    }

    @Test
    fun complianceValidator_validatesNafdacAndSonFormats() {
        assertTrue(ComplianceValidator.isNafdacFormatValid("NAFDAC A4-1029"))
        assertTrue(ComplianceValidator.isNafdacFormatValid("04-8821"))
        assertFalse(ComplianceValidator.isNafdacFormatValid("INVALID"))
        assertTrue(ComplianceValidator.isSonFormatValid("SON NIS 444-1:2018"))
        assertFalse(ComplianceValidator.isSonFormatValid(""))
    }

    @Test
    fun nairaFormatter_formatsCurrencyAndCompactValues() {
        assertEquals("₦8,900", NairaFormatter.format(8900.0))
        assertEquals("-₦500", NairaFormatter.format(-500.0))
        assertEquals("₦1.50M", NairaFormatter.formatCompact(1_500_000.0))
        assertEquals("₦250K", NairaFormatter.formatCompact(250_000.0))
    }

    @Test
    fun ownerPinManager_setsVerifiesLocksOutAfter5FailuresAndResets() {
        val manager = OwnerPinManager(InMemorySharedPreferences())
        val uid = "owner_test_uid"

        assertFalse(manager.hasPin(uid))
        assertFalse(manager.setPin(uid, "12"))
        assertFalse(manager.setPin(uid, "abcd"))
        assertTrue(manager.setPin(uid, "2580"))
        assertTrue(manager.hasPin(uid))

        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "2580", nowMs = 1000L))
        assertFalse(manager.hasPin("other_uid"))

        for (attempt in 1..4) {
            val res = manager.verifyPin(uid, "0000", nowMs = 2000L)
            assertEquals(OwnerPinManager.VerifyResult.Invalid(5 - attempt), res)
        }
        val locked = manager.verifyPin(uid, "0000", nowMs = 2000L)
        assertEquals(OwnerPinManager.VerifyResult.LockedOut(30), locked)
        assertTrue(manager.verifyPin(uid, "2580", nowMs = 15_000L) is OwnerPinManager.VerifyResult.LockedOut)
        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "2580", nowMs = 33_000L))
    }

    @Test
    fun seedData_partitionsBranchesAndBusinessesWithZeroCrossTenantLeakage() {
        val bundle = SeedData.create(now = 1_770_000_000_000L)

        assertTrue(bundle.businesses.size >= 4)
        assertTrue(bundle.branches.size >= 5)

        val orileSkus = bundle.skus.filter { it.businessId == SeedData.BIZ_BUILDING && it.branchId == SeedData.BR_ORILE }
        val lekkiSkus = bundle.skus.filter { it.businessId == SeedData.BIZ_BUILDING && it.branchId == SeedData.BR_LEKKI }
        assertTrue(orileSkus.isNotEmpty())
        assertTrue(lekkiSkus.isNotEmpty())
        assertTrue(orileSkus.map { it.id }.intersect(lekkiSkus.map { it.id }.toSet()).isEmpty())

        val orileCustomers = bundle.customers.filter { it.businessId == SeedData.BIZ_BUILDING && it.branchId == SeedData.BR_ORILE }
        val lekkiCustomers = bundle.customers.filter { it.businessId == SeedData.BIZ_BUILDING && it.branchId == SeedData.BR_LEKKI }
        assertTrue(orileCustomers.map { it.id }.intersect(lekkiCustomers.map { it.id }.toSet()).isEmpty())

        val branchIds = bundle.branches.map { it.id }.toSet()
        assertTrue(bundle.skus.all { it.branchId in branchIds })
        assertTrue(bundle.ledger.all { it.branchId in branchIds })
        assertTrue(bundle.customers.all { it.branchId in branchIds })
    }

    @Test
    fun ownerPinManager_isolatesPinsAndLockoutsPerBusiness() {
        val manager = OwnerPinManager(InMemorySharedPreferences())
        val uid = "owner_multi_uid"

        assertTrue(manager.setPin(uid, "biz_alpha", "1234"))
        assertFalse(manager.hasPin(uid, "biz_beta"))
        assertTrue(manager.setPin(uid, "biz_beta", "9876"))

        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "biz_alpha", "1234", nowMs = 1000L))
        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "biz_beta", "9876", nowMs = 1000L))
        assertTrue(manager.verifyPin(uid, "biz_alpha", "9876", nowMs = 1000L) is OwnerPinManager.VerifyResult.Invalid)
        assertTrue(manager.verifyPin(uid, "biz_beta", "1234", nowMs = 1000L) is OwnerPinManager.VerifyResult.Invalid)

        repeat(5) {
            manager.verifyPin(uid, "biz_alpha", "0000", nowMs = 2000L)
        }
        assertTrue(manager.verifyPin(uid, "biz_alpha", "1234", nowMs = 3000L) is OwnerPinManager.VerifyResult.LockedOut)
        assertEquals(OwnerPinManager.VerifyResult.Success, manager.verifyPin(uid, "biz_beta", "9876", nowMs = 3000L))
    }

    @Test
    fun localSubscriptionStore_isolatesPlansAndRoadmapVotesPerBusiness() {
        val prefs = InMemorySharedPreferences()
        val store = LocalSubscriptionStore(prefs, initialBusinessId = "biz_one")

        assertEquals(SubscriptionPlanId.TRIAL, store.subscriptionState.value.activePlan)
        store.activatePlan(SubscriptionPlanId.GROWTH, PlanCheckoutMethod.BANK_TRANSFER)
        val firstFeatureId = store.comingSoonFeatures.value.first().id
        val voted = store.toggleFeatureNotifyMe(firstFeatureId)
        assertTrue(voted?.notifiedByUser == true)

        store.switchBusiness("biz_two")
        assertEquals(SubscriptionPlanId.TRIAL, store.subscriptionState.value.activePlan)
        assertFalse(store.comingSoonFeatures.value.first { it.id == firstFeatureId }.notifiedByUser)

        store.switchBusiness("biz_one")
        assertEquals(SubscriptionPlanId.GROWTH, store.subscriptionState.value.activePlan)
        assertTrue(store.comingSoonFeatures.value.first { it.id == firstFeatureId }.notifiedByUser)
    }

    @Test
    fun auditChainStatus_computesQueuedVarianceFlaggedAndVerified() {
        assertEquals(AuditChainStatus.QUEUED, AuditChainStatus.compute(varianceUnits = 0, synced = false))
        assertEquals(AuditChainStatus.QUEUED, AuditChainStatus.compute(varianceUnits = -5, synced = false))
        assertEquals(AuditChainStatus.VARIANCE_FLAGGED, AuditChainStatus.compute(varianceUnits = -3, synced = true))
        assertEquals(AuditChainStatus.VARIANCE_FLAGGED, AuditChainStatus.compute(varianceUnits = 2, synced = true))
        assertEquals(AuditChainStatus.VERIFIED, AuditChainStatus.compute(varianceUnits = 0, synced = true))
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = map.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var cleared = false
        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
        override fun clear() = apply { cleared = true }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() {
            if (cleared) map.clear()
            pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
        }
    }
}
