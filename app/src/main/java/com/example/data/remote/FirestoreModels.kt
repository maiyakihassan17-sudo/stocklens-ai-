package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.AuditLogEntity
import com.example.data.local.CreditCustomerEntity
import com.example.data.local.CreditTransactionEntity
import com.example.data.local.IntakeRecordEntity
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.model.ManagerPermissions
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeTemplateId: String = "building_materials",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreManagerPermissions(
    @DocumentId val id: String = "",
    val viewDashboard: Boolean = true,
    val viewFinancialValues: Boolean = false,
    val viewAuditHistory: Boolean = true,
    val allowCameraAudit: Boolean = true,
    val allowIntakeOcr: Boolean = true,
    val allowPriceUpdates: Boolean = false,
    val allowCounterSales: Boolean = true,
    val viewCreditLedger: Boolean = true,
    val allowWhatsappShare: Boolean = false,
    val allowVoiceAssistant: Boolean = true,
    val allowQuarantineOverride: Boolean = false,
    val updatedByName: String = "Store Owner",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = ManagerPermissions(
        viewDashboard = viewDashboard,
        viewFinancialValues = viewFinancialValues,
        viewAuditHistory = viewAuditHistory,
        allowCameraAudit = allowCameraAudit,
        allowIntakeOcr = allowIntakeOcr,
        allowPriceUpdates = allowPriceUpdates,
        allowCounterSales = allowCounterSales,
        viewCreditLedger = viewCreditLedger,
        allowWhatsappShare = allowWhatsappShare,
        allowVoiceAssistant = allowVoiceAssistant,
        allowQuarantineOverride = allowQuarantineOverride,
        updatedByName = updatedByName
    )
}

fun ManagerPermissions.toCreateMap(): Map<String, Any> = mapOf(
    "viewDashboard" to viewDashboard,
    "viewFinancialValues" to viewFinancialValues,
    "viewAuditHistory" to viewAuditHistory,
    "allowCameraAudit" to allowCameraAudit,
    "allowIntakeOcr" to allowIntakeOcr,
    "allowPriceUpdates" to allowPriceUpdates,
    "allowCounterSales" to allowCounterSales,
    "viewCreditLedger" to viewCreditLedger,
    "allowWhatsappShare" to allowWhatsappShare,
    "allowVoiceAssistant" to allowVoiceAssistant,
    "allowQuarantineOverride" to allowQuarantineOverride,
    "updatedByName" to updatedByName.ifBlank { "Store Owner" },
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun ManagerPermissions.toUpdateMap(): Map<String, Any> = mapOf(
    "viewDashboard" to viewDashboard,
    "viewFinancialValues" to viewFinancialValues,
    "viewAuditHistory" to viewAuditHistory,
    "allowCameraAudit" to allowCameraAudit,
    "allowIntakeOcr" to allowIntakeOcr,
    "allowPriceUpdates" to allowPriceUpdates,
    "allowCounterSales" to allowCounterSales,
    "viewCreditLedger" to viewCreditLedger,
    "allowWhatsappShare" to allowWhatsappShare,
    "allowVoiceAssistant" to allowVoiceAssistant,
    "allowQuarantineOverride" to allowQuarantineOverride,
    "updatedByName" to updatedByName.ifBlank { "Store Owner" },
    "updatedAt" to FieldValue.serverTimestamp()
)

@Keep
@IgnoreExtraProperties
data class FirestoreSku(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val name: String = "",
    val skuCode: String = "",
    val category: String = "",
    val bulkUnitName: String = "",
    val retailUnitName: String = "",
    val unitsPerBulk: Int = 1,
    val openingStock: Int = 0,
    val currentBookStock: Int = 0,
    val lastVerifiedCount: Int = 0,
    val reorderPoint: Int = 0,
    val costPriceNaira: Double = 0.0,
    val previousCostPriceNaira: Double = 0.0,
    val sellingPriceNaira: Double = 0.0,
    val marginPercentFloor: Double = 10.0,
    val regulatoryCode: String = "",
    val expiryDateIso: String? = null,
    val sampleDrawableKey: String? = null,
    val countingMode: String = "Stack / Layers",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = SkuEntity(
        id = id,
        templateId = templateId,
        name = name,
        skuCode = skuCode,
        category = category,
        bulkUnitName = bulkUnitName,
        retailUnitName = retailUnitName,
        unitsPerBulk = unitsPerBulk,
        openingStock = openingStock,
        currentBookStock = currentBookStock,
        lastVerifiedCount = lastVerifiedCount,
        reorderPoint = reorderPoint,
        costPriceNaira = costPriceNaira,
        previousCostPriceNaira = previousCostPriceNaira,
        sellingPriceNaira = sellingPriceNaira,
        marginPercentFloor = marginPercentFloor,
        regulatoryCode = regulatoryCode,
        expiryDateIso = expiryDateIso,
        sampleDrawableKey = sampleDrawableKey,
        countingMode = countingMode.ifBlank { "Stack / Layers" },
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) }
    )
}

fun SkuEntity.toCreateMap(): Map<String, Any> = buildMap {
    put("templateId", templateId)
    put("businessId", businessId.take(80))
    put("branchId", branchId.take(80))
    put("name", name.take(160))
    put("skuCode", skuCode.take(60))
    put("category", category.take(80))
    put("bulkUnitName", bulkUnitName.take(40))
    put("retailUnitName", retailUnitName.take(40))
    put("unitsPerBulk", unitsPerBulk.coerceAtLeast(1))
    put("openingStock", openingStock.coerceAtLeast(0))
    put("currentBookStock", currentBookStock.coerceAtLeast(0))
    put("lastVerifiedCount", lastVerifiedCount.coerceAtLeast(0))
    put("reorderPoint", reorderPoint.coerceAtLeast(0))
    put("costPriceNaira", costPriceNaira.coerceAtLeast(0.0))
    put("previousCostPriceNaira", previousCostPriceNaira.coerceAtLeast(0.0))
    put("sellingPriceNaira", sellingPriceNaira.coerceAtLeast(0.0))
    put("marginPercentFloor", marginPercentFloor.coerceIn(0.0, 99.0))
    put("regulatoryCode", regulatoryCode.take(100))
    expiryDateIso?.let { put("expiryDateIso", it.take(30)) }
    sampleDrawableKey?.let { put("sampleDrawableKey", it.take(300)) }
    put("countingMode", countingMode.ifBlank { "Stack / Layers" }.take(60))
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
}

fun SkuEntity.toUpdateMap(): Map<String, Any> = buildMap {
    put("name", name.take(160))
    put("category", category.take(80))
    put("bulkUnitName", bulkUnitName.take(40))
    put("retailUnitName", retailUnitName.take(40))
    put("unitsPerBulk", unitsPerBulk.coerceAtLeast(1))
    put("currentBookStock", currentBookStock.coerceAtLeast(0))
    put("lastVerifiedCount", lastVerifiedCount.coerceAtLeast(0))
    put("reorderPoint", reorderPoint.coerceAtLeast(0))
    put("costPriceNaira", costPriceNaira.coerceAtLeast(0.0))
    put("previousCostPriceNaira", previousCostPriceNaira.coerceAtLeast(0.0))
    put("sellingPriceNaira", sellingPriceNaira.coerceAtLeast(0.0))
    put("marginPercentFloor", marginPercentFloor.coerceIn(0.0, 99.0))
    put("regulatoryCode", regulatoryCode.take(100))
    expiryDateIso?.let { put("expiryDateIso", it.take(30)) }
    sampleDrawableKey?.let { put("sampleDrawableKey", it.take(300)) }
    put("countingMode", countingMode.ifBlank { "Stack / Layers" }.take(60))
    put("updatedAt", FieldValue.serverTimestamp())
}

@Keep
@IgnoreExtraProperties
data class FirestoreAuditLog(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val skuId: String = "",
    val skuName: String = "",
    val bookStockAtAudit: Int = 0,
    val aiDetectedCount: Int = 0,
    val confirmedPhysicalCount: Int = 0,
    val varianceUnits: Int = 0,
    val varianceValueNaira: Double = 0.0,
    val aiExplanation: String = "",
    val confidenceScore: Int = 0,
    val lightingFlag: Boolean = false,
    val imageUriOrDrawable: String = "",
    val staffName: String = "",
    val staffRole: String = "",
    val gpsCoordinates: String = "",
    val deviceId: String = "",
    val timestampMs: Long = 0L,
    val varianceReason: String = "",
    val voiceNoteOrEvidence: String = "",
    val auditChainStatus: String = "Verified",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity() = AuditLogEntity(
        id = id,
        templateId = templateId,
        skuId = skuId,
        skuName = skuName,
        bookStockAtAudit = bookStockAtAudit,
        aiDetectedCount = aiDetectedCount,
        confirmedPhysicalCount = confirmedPhysicalCount,
        varianceUnits = varianceUnits,
        varianceValueNaira = varianceValueNaira,
        aiExplanation = aiExplanation,
        confidenceScore = confidenceScore,
        lightingFlag = lightingFlag,
        imageUriOrDrawable = imageUriOrDrawable,
        staffName = staffName,
        staffRole = staffRole,
        gpsCoordinates = gpsCoordinates,
        deviceId = deviceId,
        timestampMs = timestampMs,
        synced = true,
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) },
        varianceReason = varianceReason,
        voiceNoteOrEvidence = voiceNoteOrEvidence,
        auditChainStatus = auditChainStatus.ifBlank {
            com.example.data.model.AuditChainStatus.compute(varianceUnits, true).label
        }
    )
}

fun AuditLogEntity.toCreateMap(): Map<String, Any> = mapOf(
    "templateId" to templateId,
    "businessId" to businessId.take(80),
    "branchId" to branchId.take(80),
    "skuId" to skuId,
    "skuName" to skuName,
    "bookStockAtAudit" to bookStockAtAudit,
    "aiDetectedCount" to aiDetectedCount,
    "confirmedPhysicalCount" to confirmedPhysicalCount,
    "varianceUnits" to varianceUnits,
    "varianceValueNaira" to varianceValueNaira,
    "aiExplanation" to aiExplanation.take(500),
    "confidenceScore" to confidenceScore.coerceIn(0, 100),
    "lightingFlag" to lightingFlag,
    "imageUriOrDrawable" to imageUriOrDrawable.take(300),
    "staffName" to staffName.ifBlank { "Staff" },
    "staffRole" to staffRole.ifBlank { "Staff" },
    "gpsCoordinates" to gpsCoordinates,
    "deviceId" to deviceId,
    "timestampMs" to timestampMs,
    "varianceReason" to varianceReason.take(100),
    "voiceNoteOrEvidence" to voiceNoteOrEvidence.take(400),
    "auditChainStatus" to com.example.data.model.AuditChainStatus.compute(varianceUnits, true).label,
    "createdAt" to FieldValue.serverTimestamp()
)

@Keep
@IgnoreExtraProperties
data class FirestoreIntakeRecord(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val supplierName: String = "",
    val waybillNumber: String = "",
    val skuId: String? = null,
    val itemDescription: String = "",
    val quantityAdded: Int = 1,
    val orderedQuantity: Int = 0,
    val deliveredOnTime: Boolean = true,
    val deliveryHours: Int = 6,
    val invoiceMatched: Boolean = true,
    val unitCostNaira: Double = 0.0,
    val previousCostNaira: Double = 0.0,
    val recommendedMinSellPriceNaira: Double = 0.0,
    val priceJumpPercent: Double = 0.0,
    val batchNumber: String = "",
    val expiryDateIso: String = "",
    val nafdacNumber: String = "",
    val sonStandard: String = "",
    val complianceStatus: String = "CLEARED",
    val complianceNotes: String = "",
    val nearExpiryFlag: Boolean = false,
    val staffName: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = IntakeRecordEntity(
        id = id,
        templateId = templateId,
        supplierName = supplierName,
        waybillNumber = waybillNumber,
        skuId = skuId,
        itemDescription = itemDescription,
        quantityAdded = quantityAdded,
        orderedQuantity = if (orderedQuantity > 0) orderedQuantity else quantityAdded,
        deliveredOnTime = deliveredOnTime,
        deliveryHours = deliveryHours.coerceIn(0, 720),
        invoiceMatched = invoiceMatched,
        unitCostNaira = unitCostNaira,
        previousCostNaira = previousCostNaira,
        recommendedMinSellPriceNaira = recommendedMinSellPriceNaira,
        priceJumpPercent = priceJumpPercent,
        batchNumber = batchNumber,
        expiryDateIso = expiryDateIso,
        nafdacNumber = nafdacNumber,
        sonStandard = sonStandard,
        complianceStatus = complianceStatus,
        complianceNotes = complianceNotes,
        nearExpiryFlag = nearExpiryFlag,
        staffName = staffName,
        timestampMs = timestampMs,
        synced = true,
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) }
    )
}

fun IntakeRecordEntity.toCreateMap(): Map<String, Any> = buildMap {
    put("templateId", templateId)
    put("businessId", businessId.take(80))
    put("branchId", branchId.take(80))
    put("supplierName", supplierName.take(160))
    put("waybillNumber", waybillNumber.take(80))
    skuId?.let { put("skuId", it) }
    put("itemDescription", itemDescription.take(200))
    put("quantityAdded", quantityAdded.coerceAtLeast(1))
    put("orderedQuantity", orderedQuantity.coerceAtLeast(1))
    put("deliveredOnTime", deliveredOnTime)
    put("deliveryHours", deliveryHours.coerceIn(0, 720))
    put("invoiceMatched", invoiceMatched)
    put("unitCostNaira", unitCostNaira)
    put("previousCostNaira", previousCostNaira)
    put("recommendedMinSellPriceNaira", recommendedMinSellPriceNaira)
    put("priceJumpPercent", priceJumpPercent)
    put("batchNumber", batchNumber.take(80))
    put("expiryDateIso", expiryDateIso.take(30))
    put("nafdacNumber", nafdacNumber.take(60))
    put("sonStandard", sonStandard.take(80))
    put("complianceStatus", complianceStatus)
    put("complianceNotes", complianceNotes.take(500))
    put("nearExpiryFlag", nearExpiryFlag)
    put("staffName", staffName.ifBlank { "Staff" })
    put("timestampMs", timestampMs)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
}

fun IntakeRecordEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "complianceStatus" to complianceStatus,
    "complianceNotes" to complianceNotes.take(500),
    "updatedAt" to FieldValue.serverTimestamp()
)

@Keep
@IgnoreExtraProperties
data class FirestoreStockLedgerEntry(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val skuId: String = "",
    val skuName: String = "",
    val eventType: String = "SALE",
    val deltaUnits: Int = 0,
    val balanceAfter: Int = 0,
    val unitValueNaira: Double = 0.0,
    val note: String = "",
    val staffName: String = "",
    val staffRole: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity() = StockLedgerEntity(
        id = id,
        templateId = templateId,
        skuId = skuId,
        skuName = skuName,
        eventType = eventType,
        deltaUnits = deltaUnits,
        balanceAfter = balanceAfter,
        unitValueNaira = unitValueNaira,
        note = note,
        staffName = staffName,
        staffRole = staffRole,
        timestampMs = timestampMs,
        synced = true,
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) }
    )
}

fun StockLedgerEntity.toCreateMap(): Map<String, Any> = mapOf(
    "templateId" to templateId,
    "businessId" to businessId.take(80),
    "branchId" to branchId.take(80),
    "skuId" to skuId,
    "skuName" to skuName.take(160),
    "eventType" to eventType,
    "deltaUnits" to deltaUnits,
    "balanceAfter" to balanceAfter,
    "unitValueNaira" to unitValueNaira,
    "note" to note.take(400),
    "staffName" to staffName.ifBlank { "Staff" },
    "staffRole" to staffRole.ifBlank { "Staff" },
    "timestampMs" to timestampMs,
    "createdAt" to FieldValue.serverTimestamp()
)

@Keep
@IgnoreExtraProperties
data class FirestoreCreditCustomer(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val businessOrSiteName: String = "",
    val creditLimitNaira: Double = 0.0,
    val outstandingBalanceNaira: Double = 0.0,
    val lastPurchaseSummary: String = "",
    val oldestInvoiceTimestampMs: Long = 0L,
    val lastPaymentTimestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = CreditCustomerEntity(
        id = id,
        templateId = templateId,
        customerName = customerName,
        phoneNumber = phoneNumber,
        businessOrSiteName = businessOrSiteName,
        creditLimitNaira = creditLimitNaira,
        outstandingBalanceNaira = outstandingBalanceNaira,
        lastPurchaseSummary = lastPurchaseSummary,
        oldestInvoiceTimestampMs = oldestInvoiceTimestampMs,
        lastPaymentTimestampMs = lastPaymentTimestampMs,
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) }
    )
}

fun CreditCustomerEntity.toCreateMap(): Map<String, Any> = mapOf(
    "templateId" to templateId,
    "businessId" to businessId.take(80),
    "branchId" to branchId.take(80),
    "customerName" to customerName.take(140),
    "phoneNumber" to phoneNumber.take(40),
    "businessOrSiteName" to businessOrSiteName.take(160),
    "creditLimitNaira" to creditLimitNaira,
    "outstandingBalanceNaira" to outstandingBalanceNaira,
    "lastPurchaseSummary" to lastPurchaseSummary.take(250),
    "oldestInvoiceTimestampMs" to oldestInvoiceTimestampMs,
    "lastPaymentTimestampMs" to lastPaymentTimestampMs,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun CreditCustomerEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "outstandingBalanceNaira" to outstandingBalanceNaira,
    "lastPurchaseSummary" to lastPurchaseSummary.take(250),
    "lastPaymentTimestampMs" to lastPaymentTimestampMs,
    "updatedAt" to FieldValue.serverTimestamp()
)

@Keep
@IgnoreExtraProperties
data class FirestoreCreditTransaction(
    @DocumentId val id: String = "",
    val templateId: String = "",
    val businessId: String = "",
    val branchId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: String = "CHARGE",
    val amountNaira: Double = 0.0,
    val note: String = "",
    val staffName: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity() = CreditTransactionEntity(
        id = id,
        templateId = templateId,
        customerId = customerId,
        customerName = customerName,
        type = type,
        amountNaira = amountNaira,
        note = note,
        staffName = staffName,
        timestampMs = timestampMs,
        synced = true,
        businessId = businessId.ifBlank { defaultBusinessId(templateId) },
        branchId = branchId.ifBlank { defaultBranchId(templateId) }
    )
}

fun CreditTransactionEntity.toCreateMap(): Map<String, Any> = mapOf(
    "templateId" to templateId,
    "businessId" to businessId.take(80),
    "branchId" to branchId.take(80),
    "customerId" to customerId,
    "customerName" to customerName.take(140),
    "type" to type,
    "amountNaira" to amountNaira.coerceAtLeast(1.0),
    "note" to note.take(300),
    "staffName" to staffName.ifBlank { "Staff" },
    "timestampMs" to timestampMs,
    "createdAt" to FieldValue.serverTimestamp()
)

private fun defaultBusinessId(templateId: String): String = when (templateId) {
    "pharmacy" -> "biz_pharmacy"
    "beverage" -> "biz_beverage"
    "fmcg" -> "biz_fmcg"
    else -> "biz_building"
}

private fun defaultBranchId(templateId: String): String = when (templateId) {
    "pharmacy" -> "br_wuse"
    "beverage" -> "br_onitsha"
    "fmcg" -> "br_ikeja"
    else -> "br_orile"
}
