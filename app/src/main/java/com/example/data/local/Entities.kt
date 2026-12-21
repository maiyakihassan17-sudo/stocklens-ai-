package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "skus")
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
    val countingMode: String = "Stack / Layers"
)

@Entity(tableName = "stock_ledger")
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
    val synced: Boolean
)

@Entity(tableName = "audit_logs")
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
    val synced: Boolean
)

@Entity(tableName = "intake_records")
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
    val invoiceMatched: Boolean = true
)

@Entity(tableName = "credit_customers")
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
    val lastPaymentTimestampMs: Long
)

@Entity(tableName = "credit_transactions")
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
    val synced: Boolean
)
