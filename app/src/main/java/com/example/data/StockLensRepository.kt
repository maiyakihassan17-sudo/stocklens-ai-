package com.example.data

import android.util.Log
import com.example.data.local.AuditLogEntity
import com.example.data.local.BranchEntity
import com.example.data.local.BusinessEntity
import com.example.data.local.CreditCustomerEntity
import com.example.data.local.CreditTransactionEntity
import com.example.data.local.IntakeRecordEntity
import com.example.data.local.SeedData
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.local.StockLensDao
import com.example.data.model.AuditChainStatus
import com.example.data.model.ComplianceStatus
import com.example.data.model.LedgerEventType
import com.example.data.model.ManagerPermissions
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.data.model.VerticalPack
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.NairaFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import java.util.Collections
import java.util.UUID

private const val TAG = "StockLensRepository"

class StockLensRepository(
    private val dao: StockLensDao,
    private val remote: FirestoreSyncRepository
) {
    private val _managerPermissions = MutableStateFlow(ManagerPermissions())
    val managerPermissions: Flow<ManagerPermissions> = _managerPermissions.asStateFlow()

    private val dirtySkuIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    private val dirtyCustomerIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    fun observeRemotePermissions(): Flow<ManagerPermissions> =
        remote.observeManagerPermissions().catch { e ->
            Log.w(TAG, "Permissions snapshot fallback to local defaults: ${e.message}")
            emit(_managerPermissions.value)
        }

    // Multi-business & branch registry
    fun observeBusinesses(): Flow<List<BusinessEntity>> = dao.observeBusinesses()

    fun observeAllBranches(): Flow<List<BranchEntity>> = dao.observeAllBranches()

    fun observeBranches(businessId: String): Flow<List<BranchEntity>> = dao.observeBranches(businessId)

    suspend fun createBusinessWithPrimaryBranch(
        name: String,
        verticalPack: VerticalPack,
        branchName: String,
        areaOrCity: String,
        bulkUnit: String,
        retailUnit: String,
        unitsPerBulk: Int,
        gpsCoordinates: String
    ): Pair<BusinessEntity, BranchEntity> {
        val now = System.currentTimeMillis()
        val bizId = "biz_${UUID.randomUUID().toString().take(8)}"
        val brId = "br_${UUID.randomUUID().toString().take(8)}"
        val cleanName = name.trim().take(80).ifBlank { verticalPack.displayName }
        val cleanBranch = branchName.trim().take(80).ifBlank { "Main Depot" }
        val cleanArea = areaOrCity.trim().take(80).ifBlank { "Lagos" }
        val safeBulk = bulkUnit.trim().take(24).ifBlank { verticalPack.defaultBulkUnit }
        val safeRetail = retailUnit.trim().take(24).ifBlank { verticalPack.defaultRetailUnit }
        val safeRatio = unitsPerBulk.coerceIn(1, 10_000)

        val business = BusinessEntity(
            id = bizId,
            name = cleanName,
            verticalPackId = verticalPack.id,
            templateId = verticalPack.templateCompat.id,
            defaultBulkUnit = safeBulk,
            defaultRetailUnit = safeRetail,
            defaultUnitsPerBulk = safeRatio,
            currencySymbol = "₦",
            createdAtMs = now
        )
        val branch = BranchEntity(
            id = brId,
            businessId = bizId,
            name = cleanBranch,
            cityOrArea = cleanArea,
            gpsCoordinates = gpsCoordinates.ifBlank { verticalPack.templateCompat.defaultGps },
            isPrimary = true,
            createdAtMs = now
        )
        dao.insertBusiness(business)
        dao.insertBranch(branch)
        return business to branch
    }

    suspend fun createBranch(
        businessId: String,
        name: String,
        areaOrCity: String,
        gpsCoordinates: String
    ): BranchEntity {
        val now = System.currentTimeMillis()
        val branch = BranchEntity(
            id = "br_${UUID.randomUUID().toString().take(8)}",
            businessId = businessId,
            name = name.trim().take(80).ifBlank { "Annex Branch" },
            cityOrArea = areaOrCity.trim().take(80).ifBlank { "Lagos" },
            gpsCoordinates = gpsCoordinates.ifBlank { "6.4698° N, 3.3568° E" },
            isPrimary = false,
            createdAtMs = now
        )
        dao.insertBranch(branch)
        return branch
    }

    // Strictly partitioned workspace streams (businessId + branchId)
    fun observeSkus(businessId: String, branchId: String): Flow<List<SkuEntity>> =
        dao.observeSkusByWorkspace(businessId, branchId)

    fun observeLedger(businessId: String, branchId: String): Flow<List<StockLedgerEntity>> =
        dao.observeLedgerByWorkspace(businessId, branchId)

    fun observeAuditLogs(businessId: String, branchId: String): Flow<List<AuditLogEntity>> =
        dao.observeAuditLogsByWorkspace(businessId, branchId)

    fun observeIntakeRecords(businessId: String, branchId: String): Flow<List<IntakeRecordEntity>> =
        dao.observeIntakeRecordsByWorkspace(businessId, branchId)

    fun observeCreditCustomers(businessId: String, branchId: String): Flow<List<CreditCustomerEntity>> =
        dao.observeCreditCustomersByWorkspace(businessId, branchId)

    fun observeCreditTransactions(businessId: String, branchId: String): Flow<List<CreditTransactionEntity>> =
        dao.observeCreditTransactionsByWorkspace(businessId, branchId)

    fun observePendingSyncCount(businessId: String, branchId: String): Flow<Int> =
        dao.observePendingSyncCountByWorkspace(businessId, branchId)

    fun observeRemoteSkus(businessId: String, branchId: String) =
        remote.observeSkus(businessId, branchId)

    fun observeRemoteAudits(businessId: String, branchId: String) =
        remote.observeAuditLogs(businessId, branchId)

    fun observeRemoteIntakes(businessId: String, branchId: String) =
        remote.observeIntakeRecords(businessId, branchId)

    fun observeRemoteLedger(businessId: String, branchId: String) =
        remote.observeLedger(businessId, branchId)

    fun observeRemoteCustomers(businessId: String, branchId: String) =
        remote.observeCreditCustomers(businessId, branchId)

    fun observeRemoteCreditTxs(businessId: String, branchId: String) =
        remote.observeCreditTransactions(businessId, branchId)

    suspend fun cacheRemoteSkus(businessId: String, branchId: String, items: List<SkuEntity>) {
        if (items.isEmpty()) return
        val protectedIds = buildSet {
            synchronized(dirtySkuIds) { addAll(dirtySkuIds) }
            dao.getUnsyncedAuditsByWorkspace(businessId, branchId).forEach { add(it.skuId) }
            dao.getUnsyncedIntakesByWorkspace(businessId, branchId).forEach { it.skuId?.let(::add) }
            dao.getUnsyncedLedgerByWorkspace(businessId, branchId).forEach { add(it.skuId) }
        }
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in protectedIds
        }
        if (safeItems.isNotEmpty()) dao.insertSkus(safeItems)
    }

    suspend fun cacheRemoteAudits(businessId: String, branchId: String, items: List<AuditLogEntity>) {
        if (items.isEmpty()) return
        val unsyncedIds = dao.getUnsyncedAuditsByWorkspace(businessId, branchId).map { it.id }.toSet()
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in unsyncedIds
        }
        if (safeItems.isNotEmpty()) dao.insertAuditLogs(safeItems)
    }

    suspend fun cacheRemoteIntakes(businessId: String, branchId: String, items: List<IntakeRecordEntity>) {
        if (items.isEmpty()) return
        val unsyncedIds = dao.getUnsyncedIntakesByWorkspace(businessId, branchId).map { it.id }.toSet()
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in unsyncedIds
        }
        if (safeItems.isNotEmpty()) dao.insertIntakeRecords(safeItems)
    }

    suspend fun cacheRemoteLedger(businessId: String, branchId: String, items: List<StockLedgerEntity>) {
        if (items.isEmpty()) return
        val unsyncedIds = dao.getUnsyncedLedgerByWorkspace(businessId, branchId).map { it.id }.toSet()
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in unsyncedIds
        }
        if (safeItems.isNotEmpty()) dao.insertLedgerEntries(safeItems)
    }

    suspend fun cacheRemoteCustomers(businessId: String, branchId: String, items: List<CreditCustomerEntity>) {
        if (items.isEmpty()) return
        val protectedIds = buildSet {
            synchronized(dirtyCustomerIds) { addAll(dirtyCustomerIds) }
            dao.getUnsyncedCreditTransactionsByWorkspace(businessId, branchId).forEach { add(it.customerId) }
        }
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in protectedIds
        }
        if (safeItems.isNotEmpty()) dao.insertCreditCustomers(safeItems)
    }

    suspend fun cacheRemoteCreditTxs(businessId: String, branchId: String, items: List<CreditTransactionEntity>) {
        if (items.isEmpty()) return
        val unsyncedIds = dao.getUnsyncedCreditTransactionsByWorkspace(businessId, branchId).map { it.id }.toSet()
        val safeItems = items.filter {
            it.businessId == businessId && it.branchId == branchId && it.id !in unsyncedIds
        }
        if (safeItems.isNotEmpty()) dao.insertCreditTransactions(safeItems)
    }

    fun updateCachedPermissions(perms: ManagerPermissions) {
        _managerPermissions.value = perms
    }

    suspend fun ensureSeededAndInitialized(displayName: String, email: String) {
        val bundle = SeedData.create()
        if (dao.countBusinesses() == 0 || dao.countSkus() == 0) {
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
        }
        remote.ensureWorkspaceInitialized(displayName, email, bundle)
    }

    suspend fun resetDemoData(isOnline: Boolean) {
        val bundle = SeedData.create()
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
        dirtySkuIds.clear()
        dirtyCustomerIds.clear()
        if (isOnline) {
            remote.resetEditableCatalogToSeed(bundle)
        }
    }

    suspend fun saveManagerPermissions(permissions: ManagerPermissions, isOnline: Boolean): Result<Unit> {
        _managerPermissions.value = permissions
        return if (isOnline) {
            try {
                remote.saveManagerPermissions(permissions)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        } else {
            Result.success(Unit)
        }
    }

    suspend fun updateActiveTemplateRemote(templateId: String, isOnline: Boolean) {
        if (isOnline) {
            remote.updateActiveTemplate(templateId)
        }
    }

    suspend fun syncPendingQueue(businessId: String, branchId: String) {
        val audits = dao.getUnsyncedAuditsByWorkspace(businessId, branchId)
        val intakes = dao.getUnsyncedIntakesByWorkspace(businessId, branchId)
        val ledger = dao.getUnsyncedLedgerByWorkspace(businessId, branchId)
        val creditTxs = dao.getUnsyncedCreditTransactionsByWorkspace(businessId, branchId)

        val targetSkuIds = buildSet {
            synchronized(dirtySkuIds) { addAll(dirtySkuIds) }
            audits.forEach { add(it.skuId) }
            intakes.forEach { it.skuId?.let(::add) }
            ledger.forEach { add(it.skuId) }
        }
        val targetCustomerIds = buildSet {
            synchronized(dirtyCustomerIds) { addAll(dirtyCustomerIds) }
            creditTxs.forEach { add(it.customerId) }
        }

        val skus = dao.getSkusOnceByWorkspace(businessId, branchId).filter { it.id in targetSkuIds }
        val customers = dao.getCreditCustomersOnceByWorkspace(businessId, branchId).filter { it.id in targetCustomerIds }

        remote.flushPendingRecords(
            skus = skus,
            customers = customers,
            audits = audits,
            intakes = intakes,
            ledger = ledger,
            creditTxs = creditTxs,
            onSkuSynced = { dirtySkuIds.remove(it) },
            onCustomerSynced = { dirtyCustomerIds.remove(it) },
            onAuditSynced = { dao.markAuditSynced(it) },
            onIntakeSynced = { dao.markIntakeSynced(it) },
            onLedgerSynced = { dao.markLedgerEntrySynced(it) },
            onCreditTxSynced = { dao.markCreditTxSyncedById(it) }
        )
    }

    suspend fun submitAudit(
        businessId: String,
        branchId: String,
        templateId: String,
        skuId: String,
        aiDetectedCount: Int,
        confirmedPhysicalCount: Int,
        aiExplanation: String,
        confidenceScore: Int,
        lightingFlag: Boolean,
        imageUriOrDrawable: String,
        varianceReason: String,
        voiceNoteOrEvidence: String,
        role: UserRole,
        staffDisplayName: String,
        gpsCoordinates: String,
        deviceId: String,
        isOnline: Boolean
    ): Result<AuditLogEntity> {
        val sku = dao.getSkuByIdInWorkspace(businessId, branchId, skuId)
            ?: return Result.failure(IllegalArgumentException("Selected SKU not found in this branch."))
        if (confirmedPhysicalCount !in 0..1_000_000 || aiDetectedCount !in 0..1_000_000) {
            return Result.failure(IllegalArgumentException("Physical count must be between 0 and 1,000,000."))
        }
        val now = System.currentTimeMillis()
        val varianceUnits = confirmedPhysicalCount - sku.currentBookStock
        val varianceValue = varianceUnits * sku.costPriceNaira
        val effectiveStaff = staffDisplayName.ifBlank { role.staffName }
        val cleanReason = varianceReason.trim().take(80)
        val cleanEvidence = voiceNoteOrEvidence.trim().take(320)
        val queuedChainStatus = AuditChainStatus.compute(varianceUnits, synced = false).label
        val syncedChainStatus = AuditChainStatus.compute(varianceUnits, synced = true).label

        val audit = AuditLogEntity(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            skuId = sku.id,
            skuName = sku.name,
            bookStockAtAudit = sku.currentBookStock,
            aiDetectedCount = aiDetectedCount,
            confirmedPhysicalCount = confirmedPhysicalCount,
            varianceUnits = varianceUnits,
            varianceValueNaira = varianceValue,
            aiExplanation = aiExplanation,
            confidenceScore = confidenceScore,
            lightingFlag = lightingFlag,
            imageUriOrDrawable = imageUriOrDrawable,
            staffName = effectiveStaff,
            staffRole = role.label,
            gpsCoordinates = gpsCoordinates,
            deviceId = deviceId,
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId,
            varianceReason = cleanReason,
            voiceNoteOrEvidence = cleanEvidence,
            auditChainStatus = queuedChainStatus
        )

        val updatedSku = sku.copy(
            lastVerifiedCount = confirmedPhysicalCount,
            sampleDrawableKey = imageUriOrDrawable.ifBlank { sku.sampleDrawableKey }
        )
        val reasonSuffix = if (cleanReason.isNotBlank()) " • Reason: $cleanReason" else ""
        val ledgerEntry = StockLedgerEntity(
            id = "led_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            skuId = sku.id,
            skuName = sku.name,
            eventType = LedgerEventType.AUDIT.name,
            deltaUnits = 0,
            balanceAfter = sku.currentBookStock,
            unitValueNaira = sku.costPriceNaira,
            note = "Camera Audit: Verified $confirmedPhysicalCount ${sku.retailUnitName}(s) vs Book ${sku.currentBookStock} (Var: ${if (varianceUnits >= 0) "+$varianceUnits" else "$varianceUnits"})$reasonSuffix",
            staffName = effectiveStaff,
            staffRole = role.label,
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId
        )

        dirtySkuIds.add(updatedSku.id)
        dao.insertAuditLog(audit)
        dao.updateSku(updatedSku)
        dao.insertLedgerEntry(ledgerEntry)

        if (isOnline) {
            try {
                remote.pushAudit(audit.copy(auditChainStatus = syncedChainStatus), updatedSku, ledgerEntry)
                dao.markAuditSynced(audit.id)
                dao.markLedgerEntrySynced(ledgerEntry.id)
                dirtySkuIds.remove(updatedSku.id)
                return Result.success(audit.copy(synced = true, auditChainStatus = syncedChainStatus))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Audit queued locally after remote push failed: ${e.message}")
            }
        }
        return Result.success(audit)
    }

    suspend fun submitIntake(
        businessId: String,
        branchId: String,
        templateId: String,
        supplierName: String,
        waybillNumber: String,
        matchedSkuId: String?,
        itemDescription: String,
        quantityAdded: Int,
        orderedQuantity: Int,
        deliveredOnTime: Boolean,
        deliveryHours: Int,
        invoiceMatched: Boolean,
        unitCostNaira: Double,
        batchNumber: String,
        expiryDateIso: String,
        nafdacNumber: String,
        sonStandard: String,
        complianceStatus: ComplianceStatus,
        complianceNotes: String,
        nearExpiryFlag: Boolean,
        applyRecommendedSellPrice: Boolean,
        role: UserRole,
        staffDisplayName: String,
        isOnline: Boolean
    ): Result<IntakeRecordEntity> {
        if (quantityAdded !in 1..1_000_000 || orderedQuantity !in 1..1_000_000) {
            return Result.failure(IllegalArgumentException("Quantities must be between 1 and 1,000,000."))
        }
        if (!unitCostNaira.isFinite() || unitCostNaira < 0.0 || unitCostNaira > 1_000_000_000.0) {
            return Result.failure(IllegalArgumentException("Enter a valid Naira unit cost."))
        }
        val now = System.currentTimeMillis()
        val sku = matchedSkuId?.let { dao.getSkuByIdInWorkspace(businessId, branchId, it) }
        if (sku != null && sku.currentBookStock.toLong() + quantityAdded.toLong() > 10_000_000L) {
            return Result.failure(IllegalArgumentException("Stock balance exceeds maximum trackable limit."))
        }
        val effectiveCost = if (role == UserRole.ATTENDANT && sku != null && unitCostNaira <= 0.0) {
            sku.costPriceNaira
        } else {
            unitCostNaira
        }
        val prevCost = sku?.costPriceNaira ?: effectiveCost
        val marginFloor = sku?.marginPercentFloor ?: 12.0
        val recommendedSell = kotlin.math.ceil((effectiveCost / (1.0 - marginFloor / 100.0)) / 50.0) * 50.0
        val priceJumpPct = if (prevCost > 0.0) ((effectiveCost - prevCost) / prevCost) * 100.0 else 0.0
        val effectiveStaff = staffDisplayName.ifBlank { role.staffName }
        val cleanReceived = quantityAdded
        val cleanOrdered = orderedQuantity

        val record = IntakeRecordEntity(
            id = "int_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            supplierName = supplierName.trim().take(160).ifBlank { "Walk-in Wholesale Supplier" },
            waybillNumber = waybillNumber.trim().take(80).ifBlank { "WB-${(now % 100000)}" },
            skuId = sku?.id,
            itemDescription = itemDescription.trim().take(200).ifBlank { sku?.name ?: "Wholesale Intake Batch" },
            quantityAdded = cleanReceived,
            orderedQuantity = cleanOrdered,
            deliveredOnTime = deliveredOnTime,
            deliveryHours = deliveryHours.coerceIn(0, 720),
            invoiceMatched = invoiceMatched && cleanReceived == cleanOrdered,
            unitCostNaira = effectiveCost,
            previousCostNaira = prevCost,
            recommendedMinSellPriceNaira = recommendedSell,
            priceJumpPercent = priceJumpPct,
            batchNumber = batchNumber.trim().take(80).ifBlank { "BATCH-${(now % 10000)}" },
            expiryDateIso = expiryDateIso.trim().take(30),
            nafdacNumber = nafdacNumber.trim().take(60),
            sonStandard = sonStandard.trim().take(80),
            complianceStatus = complianceStatus.name,
            complianceNotes = complianceNotes.trim().take(500),
            nearExpiryFlag = nearExpiryFlag,
            staffName = effectiveStaff,
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId
        )

        dao.insertIntakeRecord(record)

        var updatedSku: SkuEntity? = null
        var ledgerEntry: StockLedgerEntity? = null

        if (sku != null) {
            val newBookStock = if (complianceStatus == ComplianceStatus.CLEARED) {
                sku.currentBookStock + cleanReceived
            } else {
                sku.currentBookStock
            }
            val newSelling = if (role != UserRole.ATTENDANT && applyRecommendedSellPrice && recommendedSell > sku.sellingPriceNaira) {
                recommendedSell
            } else {
                sku.sellingPriceNaira
            }
            val nextCost = if (role == UserRole.ATTENDANT) sku.costPriceNaira else effectiveCost
            val nextPrevCost = if (role == UserRole.ATTENDANT) sku.previousCostPriceNaira else sku.costPriceNaira
            updatedSku = sku.copy(
                currentBookStock = newBookStock,
                previousCostPriceNaira = nextPrevCost,
                costPriceNaira = nextCost,
                sellingPriceNaira = newSelling,
                expiryDateIso = expiryDateIso.trim().take(30).ifBlank { sku.expiryDateIso }
            )
            dirtySkuIds.add(updatedSku.id)
            dao.updateSku(updatedSku)

            if (complianceStatus == ComplianceStatus.CLEARED) {
                ledgerEntry = StockLedgerEntity(
                    id = "led_${UUID.randomUUID().toString().take(8)}",
                    templateId = templateId,
                    skuId = sku.id,
                    skuName = sku.name,
                    eventType = LedgerEventType.INTAKE.name,
                    deltaUnits = cleanReceived,
                    balanceAfter = newBookStock,
                    unitValueNaira = nextCost,
                    note = "Waybill ${record.waybillNumber} from ${record.supplierName} (+$cleanReceived ${sku.retailUnitName}s)",
                    staffName = effectiveStaff,
                    staffRole = role.label,
                    timestampMs = now,
                    synced = false,
                    businessId = businessId,
                    branchId = branchId
                )
                dao.insertLedgerEntry(ledgerEntry)
            }
        }

        if (isOnline) {
            try {
                remote.pushIntake(record, updatedSku, ledgerEntry)
                dao.markIntakeSynced(record.id)
                ledgerEntry?.let { dao.markLedgerEntrySynced(it.id) }
                updatedSku?.let { dirtySkuIds.remove(it.id) }
                return Result.success(record.copy(synced = true))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Intake queued locally after remote push failed: ${e.message}")
            }
        }
        return Result.success(record)
    }

    suspend fun clearQuarantinedIntake(
        intake: IntakeRecordEntity,
        role: UserRole,
        staffDisplayName: String,
        isOnline: Boolean
    ) {
        if (intake.complianceStatus == ComplianceStatus.CLEARED.name) return
        val effectiveStaff = staffDisplayName.ifBlank { role.staffName }
        val updated = intake.copy(
            complianceStatus = ComplianceStatus.CLEARED.name,
            complianceNotes = "${intake.complianceNotes} • Released by $effectiveStaff",
            synced = false
        )
        dao.insertIntakeRecord(updated)
        val sku = intake.skuId?.let {
            dao.getSkuByIdInWorkspace(intake.businessId, intake.branchId, it)
        }
        var updatedSku: SkuEntity? = null
        var ledgerEntry: StockLedgerEntity? = null

        if (sku != null) {
            val newBalance = sku.currentBookStock + intake.quantityAdded
            updatedSku = sku.copy(currentBookStock = newBalance)
            dirtySkuIds.add(updatedSku.id)
            dao.updateSku(updatedSku)
            ledgerEntry = StockLedgerEntity(
                id = "led_${UUID.randomUUID().toString().take(8)}",
                templateId = intake.templateId,
                skuId = sku.id,
                skuName = sku.name,
                eventType = LedgerEventType.INTAKE.name,
                deltaUnits = intake.quantityAdded,
                balanceAfter = newBalance,
                unitValueNaira = intake.unitCostNaira,
                note = "Quarantine Cleared: Waybill ${intake.waybillNumber} (+${intake.quantityAdded})",
                staffName = effectiveStaff,
                staffRole = role.label,
                timestampMs = System.currentTimeMillis(),
                synced = false,
                businessId = intake.businessId,
                branchId = intake.branchId
            )
            dao.insertLedgerEntry(ledgerEntry)
        }

        if (isOnline) {
            try {
                remote.pushClearQuarantine(updated, updatedSku, ledgerEntry)
                dao.markIntakeSynced(updated.id)
                ledgerEntry?.let { dao.markLedgerEntrySynced(it.id) }
                updatedSku?.let { dirtySkuIds.remove(it.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Quarantine release queued locally: ${e.message}")
            }
        }
    }

    suspend fun updateSkuSellingPrice(
        businessId: String,
        branchId: String,
        skuId: String,
        newSellingPrice: Double,
        isOnline: Boolean
    ) {
        if (!newSellingPrice.isFinite() || newSellingPrice <= 0.0) return
        val sku = dao.getSkuByIdInWorkspace(businessId, branchId, skuId) ?: return
        val updated = sku.copy(sellingPriceNaira = newSellingPrice)
        dirtySkuIds.add(updated.id)
        dao.updateSku(updated)
        if (isOnline) {
            try {
                remote.pushSkuPriceUpdate(updated)
                dirtySkuIds.remove(updated.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Price update deferred: ${e.message}")
            }
        }
    }

    suspend fun upsertCustomSku(sku: SkuEntity, isNew: Boolean, isOnline: Boolean) {
        dirtySkuIds.add(sku.id)
        dao.insertSkus(listOf(sku))
        val openingLedger = if (isNew) {
            StockLedgerEntity(
                id = "led_${UUID.randomUUID().toString().take(8)}",
                templateId = sku.templateId,
                skuId = sku.id,
                skuName = sku.name,
                eventType = LedgerEventType.OPENING.name,
                deltaUnits = sku.openingStock,
                balanceAfter = sku.currentBookStock,
                unitValueNaira = sku.costPriceNaira,
                note = "Custom item added (${sku.openingStock} ${sku.retailUnitName}s)",
                staffName = "Store Owner",
                staffRole = UserRole.OWNER.label,
                timestampMs = System.currentTimeMillis(),
                synced = false,
                businessId = sku.businessId,
                branchId = sku.branchId
            ).also { dao.insertLedgerEntry(it) }
        } else {
            null
        }
        if (isOnline) {
            try {
                remote.pushCustomSku(sku, isNew, openingLedger)
                openingLedger?.let { dao.markLedgerEntrySynced(it.id) }
                dirtySkuIds.remove(sku.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Custom SKU sync deferred: ${e.message}")
            }
        }
    }

    suspend fun submitBuyerReservation(
        businessId: String,
        branchId: String,
        templateId: String,
        skuId: String,
        quantity: Int,
        buyerName: String,
        staffRef: String,
        isOnline: Boolean
    ): Result<StockLedgerEntity> {
        val sku = dao.getSkuByIdInWorkspace(businessId, branchId, skuId)
            ?: return Result.failure(IllegalArgumentException("Product not found in this branch"))
        if (quantity !in 1..100_000) {
            return Result.failure(IllegalArgumentException("Order quantity must be between 1 and 100,000"))
        }
        if (quantity > sku.currentBookStock) {
            return Result.failure(
                IllegalArgumentException("Insufficient stock: only ${sku.currentBookStock} ${sku.retailUnitName}(s) available.")
            )
        }
        val newBalance = sku.currentBookStock - quantity
        val now = System.currentTimeMillis()
        val cleanBuyer = buyerName.trim().take(80).ifBlank { "Online Buyer" }
        val cleanRef = staffRef.trim().take(40).ifBlank { "direct" }

        val updatedSku = sku.copy(currentBookStock = newBalance)
        dirtySkuIds.add(updatedSku.id)
        dao.updateSku(updatedSku)

        val entry = StockLedgerEntity(
            id = "led_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            skuId = sku.id,
            skuName = sku.name,
            eventType = LedgerEventType.SALE.name,
            deltaUnits = -quantity,
            balanceAfter = newBalance,
            unitValueNaira = sku.sellingPriceNaira,
            note = "Transfer / POS Buyer Shop Order ($cleanBuyer • $quantity ${sku.retailUnitName}s • ref:$cleanRef)",
            staffName = "AI Shop ($cleanRef)",
            staffRole = "Buyer Shop",
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId
        )
        dao.insertLedgerEntry(entry)

        if (isOnline) {
            try {
                remote.pushSale(updatedSku, entry, null, null)
                dao.markLedgerEntrySynced(entry.id)
                dirtySkuIds.remove(updatedSku.id)
                return Result.success(entry.copy(synced = true))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Buyer reservation queued locally: ${e.message}")
            }
        }
        return Result.success(entry)
    }

    suspend fun submitSale(
        businessId: String,
        branchId: String,
        templateId: String,
        skuId: String,
        inputQuantity: Int,
        useBulkUnit: Boolean,
        paymentMethod: PaymentMethod,
        creditCustomerId: String?,
        role: UserRole,
        staffDisplayName: String,
        isOnline: Boolean
    ): Result<StockLedgerEntity> {
        val sku = dao.getSkuByIdInWorkspace(businessId, branchId, skuId)
            ?: return Result.failure(IllegalArgumentException("SKU not found in this branch"))
        if (inputQuantity !in 1..100_000) {
            return Result.failure(IllegalArgumentException("Quantity must be between 1 and 100,000"))
        }

        val retailUnitsLong = if (useBulkUnit) {
            inputQuantity.toLong() * sku.unitsPerBulk.toLong()
        } else {
            inputQuantity.toLong()
        }
        if (retailUnitsLong <= 0L || retailUnitsLong > 1_000_000L) {
            return Result.failure(IllegalArgumentException("Order quantity exceeds valid limit"))
        }
        val retailUnitsSold = retailUnitsLong.toInt()
        if (retailUnitsSold > sku.currentBookStock) {
            return Result.failure(
                IllegalArgumentException("Insufficient stock: only ${sku.currentBookStock} ${sku.retailUnitName}(s) available.")
            )
        }

        val newBalance = sku.currentBookStock - retailUnitsSold
        val now = System.currentTimeMillis()
        val unitLabel = if (useBulkUnit) sku.bulkUnitName else sku.retailUnitName
        val totalAmount = retailUnitsSold * sku.sellingPriceNaira
        val effectiveStaff = staffDisplayName.ifBlank { role.staffName }

        val eventType = if (paymentMethod == PaymentMethod.DAMAGE_WRITEOFF) {
            LedgerEventType.DAMAGE_WRITEOFF
        } else {
            LedgerEventType.SALE
        }

        val customer = if (paymentMethod == PaymentMethod.ON_CREDIT && creditCustomerId != null) {
            dao.getCreditCustomerByIdInWorkspace(businessId, branchId, creditCustomerId)
        } else null

        if (paymentMethod == PaymentMethod.ON_CREDIT) {
            if (customer == null) {
                return Result.failure(IllegalArgumentException("Select a customer or contractor for credit sale"))
            }
            if (customer.creditLimitNaira > 0.0 &&
                customer.outstandingBalanceNaira + totalAmount > customer.creditLimitNaira
            ) {
                return Result.failure(
                    IllegalArgumentException(
                        "Credit limit exceeded for ${customer.customerName} (Limit: ${NairaFormatter.format(customer.creditLimitNaira)})."
                    )
                )
            }
        }

        val note = when (paymentMethod) {
            PaymentMethod.ON_CREDIT -> "On-Credit: ${customer!!.customerName} ($inputQuantity $unitLabel = $retailUnitsSold ${sku.retailUnitName}s)"
            PaymentMethod.DAMAGE_WRITEOFF -> "Damage Write-off ($inputQuantity $unitLabel = $retailUnitsSold ${sku.retailUnitName}s)"
            else -> "${paymentMethod.label} sale ($inputQuantity $unitLabel = $retailUnitsSold ${sku.retailUnitName}s)"
        }

        val updatedSku = sku.copy(currentBookStock = newBalance)
        dirtySkuIds.add(updatedSku.id)
        dao.updateSku(updatedSku)

        val entry = StockLedgerEntity(
            id = "led_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            skuId = sku.id,
            skuName = sku.name,
            eventType = eventType.name,
            deltaUnits = -retailUnitsSold,
            balanceAfter = newBalance,
            unitValueNaira = if (eventType == LedgerEventType.DAMAGE_WRITEOFF) sku.costPriceNaira else sku.sellingPriceNaira,
            note = note,
            staffName = effectiveStaff,
            staffRole = role.label,
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId
        )
        dao.insertLedgerEntry(entry)

        var updatedCustomer: CreditCustomerEntity? = null
        var creditTx: CreditTransactionEntity? = null

        if (customer != null) {
            updatedCustomer = customer.copy(
                outstandingBalanceNaira = customer.outstandingBalanceNaira + totalAmount,
                lastPurchaseSummary = "$inputQuantity $unitLabel ${sku.name}"
            )
            dirtyCustomerIds.add(updatedCustomer.id)
            dao.updateCreditCustomer(updatedCustomer)
            creditTx = CreditTransactionEntity(
                id = "ctx_${UUID.randomUUID().toString().take(8)}",
                templateId = templateId,
                customerId = customer.id,
                customerName = customer.customerName,
                type = "CHARGE",
                amountNaira = totalAmount,
                note = "$inputQuantity $unitLabel ${sku.name}",
                staffName = effectiveStaff,
                timestampMs = now,
                synced = false,
                businessId = businessId,
                branchId = branchId
            )
            dao.insertCreditTransaction(creditTx)
        }

        if (isOnline) {
            try {
                remote.pushSale(updatedSku, entry, updatedCustomer, creditTx)
                dao.markLedgerEntrySynced(entry.id)
                creditTx?.let { dao.markCreditTxSyncedById(it.id) }
                dirtySkuIds.remove(updatedSku.id)
                updatedCustomer?.let { dirtyCustomerIds.remove(it.id) }
                return Result.success(entry.copy(synced = true))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sale queued locally: ${e.message}")
            }
        }

        return Result.success(entry)
    }

    suspend fun recordCreditRepayment(
        businessId: String,
        branchId: String,
        templateId: String,
        customerId: String,
        amountNaira: Double,
        role: UserRole,
        staffDisplayName: String,
        isOnline: Boolean
    ): Result<Unit> {
        val customer = dao.getCreditCustomerByIdInWorkspace(businessId, branchId, customerId)
            ?: return Result.failure(IllegalArgumentException("Customer not found in this branch"))
        if (!amountNaira.isFinite() || amountNaira <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid repayment amount"))
        }
        if (customer.outstandingBalanceNaira <= 0.0) {
            return Result.failure(IllegalArgumentException("Customer has no outstanding balance"))
        }
        val now = System.currentTimeMillis()
        val applied = amountNaira.coerceAtMost(customer.outstandingBalanceNaira)
        val remaining = (customer.outstandingBalanceNaira - applied).coerceAtLeast(0.0)
        val effectiveStaff = staffDisplayName.ifBlank { role.staffName }

        val updatedCustomer = customer.copy(
            outstandingBalanceNaira = remaining,
            lastPaymentTimestampMs = now
        )
        val creditTx = CreditTransactionEntity(
            id = "ctx_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            customerId = customer.id,
            customerName = customer.customerName,
            type = "REPAYMENT",
            amountNaira = applied,
            note = "Credit repayment received (${role.label})",
            staffName = effectiveStaff,
            timestampMs = now,
            synced = false,
            businessId = businessId,
            branchId = branchId
        )

        dirtyCustomerIds.add(updatedCustomer.id)
        dao.updateCreditCustomer(updatedCustomer)
        dao.insertCreditTransaction(creditTx)

        if (isOnline) {
            try {
                remote.pushCreditRepayment(updatedCustomer, creditTx)
                dao.markCreditTxSyncedById(creditTx.id)
                dirtyCustomerIds.remove(updatedCustomer.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Repayment queued locally: ${e.message}")
            }
        }
        return Result.success(Unit)
    }
}
