package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey val id: String,
    val name: String,
    val verticalPackId: String,
    val templateId: String,
    val defaultBulkUnit: String,
    val defaultRetailUnit: String,
    val defaultUnitsPerBulk: Int,
    val currencySymbol: String = "₦",
    val createdAtMs: Long = 0L
)

@Entity(
    tableName = "branches",
    indices = [Index(value = ["businessId"])]
)
data class BranchEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val name: String,
    val cityOrArea: String,
    val gpsCoordinates: String,
    val isPrimary: Boolean = false,
    val createdAtMs: Long = 0L
)

@Entity(
    tableName = "skus",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class SkuEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val name: String,
    val skuCode: String,
    val category: String,
    val bulkUnitName: String,
    val retailUnitName: String,
    val unitsPerBulk: Int,
    val openingStock: Int,
    val currentBookStock: Int,
    val lastVerifiedCount: Int,
    val reorderPoint: Int,
    val costPriceNaira: Double,
    val previousCostPriceNaira: Double,
    val sellingPriceNaira: Double,
    val marginPercentFloor: Double,
    val regulatoryCode: String,
    val expiryDateIso: String?,
    val sampleDrawableKey: String?,
    val countingMode: String = "Stack / Layers",
    val businessId: String = "biz_building",
    val branchId: String = "br_orile"
)

@Entity(
    tableName = "stock_ledger",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class StockLedgerEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val skuId: String,
    val skuName: String,
    val eventType: String,
    val deltaUnits: Int,
    val balanceAfter: Int,
    val unitValueNaira: Double,
    val note: String,
    val staffName: String,
    val staffRole: String,
    val timestampMs: Long,
    val synced: Boolean,
    val businessId: String = "biz_building",
    val branchId: String = "br_orile"
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val skuId: String,
    val skuName: String,
    val bookStockAtAudit: Int,
    val aiDetectedCount: Int,
    val confirmedPhysicalCount: Int,
    val varianceUnits: Int,
    val varianceValueNaira: Double,
    val aiExplanation: String,
    val confidenceScore: Int,
    val lightingFlag: Boolean,
    val imageUriOrDrawable: String,
    val staffName: String,
    val staffRole: String,
    val gpsCoordinates: String,
    val deviceId: String,
    val timestampMs: Long,
    val synced: Boolean,
    val businessId: String = "biz_building",
    val branchId: String = "br_orile",
    val varianceReason: String = "",
    val voiceNoteOrEvidence: String = "",
    val auditChainStatus: String = "Verified"
)

@Entity(
    tableName = "intake_records",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class IntakeRecordEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val supplierName: String,
    val waybillNumber: String,
    val skuId: String?,
    val itemDescription: String,
    val quantityAdded: Int,
    val unitCostNaira: Double,
    val previousCostNaira: Double,
    val recommendedMinSellPriceNaira: Double,
    val priceJumpPercent: Double,
    val batchNumber: String,
    val expiryDateIso: String,
    val nafdacNumber: String,
    val sonStandard: String,
    val complianceStatus: String,
    val complianceNotes: String,
    val nearExpiryFlag: Boolean,
    val staffName: String,
    val timestampMs: Long,
    val synced: Boolean,
    val orderedQuantity: Int = quantityAdded,
    val deliveredOnTime: Boolean = true,
    val deliveryHours: Int = 6,
    val invoiceMatched: Boolean = true,
    val businessId: String = "biz_building",
    val branchId: String = "br_orile"
)

@Entity(
    tableName = "credit_customers",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class CreditCustomerEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val customerName: String,
    val phoneNumber: String,
    val businessOrSiteName: String,
    val creditLimitNaira: Double,
    val outstandingBalanceNaira: Double,
    val lastPurchaseSummary: String,
    val oldestInvoiceTimestampMs: Long,
    val lastPaymentTimestampMs: Long,
    val businessId: String = "biz_building",
    val branchId: String = "br_orile"
)

@Entity(
    tableName = "credit_transactions",
    indices = [Index(value = ["businessId", "branchId"])]
)
data class CreditTransactionEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val customerId: String,
    val customerName: String,
    val type: String,
    val amountNaira: Double,
    val note: String,
    val staffName: String,
    val timestampMs: Long,
    val synced: Boolean,
    val businessId: String = "biz_building",
    val branchId: String = "br_orile"
)
