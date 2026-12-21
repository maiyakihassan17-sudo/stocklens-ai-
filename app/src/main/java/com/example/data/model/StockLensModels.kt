package com.example.data.model

enum class UserRole(val label: String, val staffName: String, val badgeText: String) {
    OWNER("Owner", "Oga Emeka", "OWNER"),
    MANAGER("Manager", "Tunde (Manager)", "MANAGER"),
    ATTENDANT("Attendant", "Chinedu (Sales)", "ATTENDANT");

    val refSlug: String
        get() = when (this) {
            OWNER -> "oga-emeka"
            MANAGER -> "tunde-manager"
            ATTENDANT -> "chinedu-sales"
        }
}

enum class CountingMode(val label: String) {
    STACK_LAYERS("Stack / Layers"),
    ROWS_COLUMNS("Rows & Columns"),
    BOX_CARTON("Box / Carton Count"),
    LOOSE_UNITS("Loose Units");

    companion object {
        fun fromLabel(label: String?): CountingMode =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: STACK_LAYERS
    }
}

enum class StoreDepartment(val label: String) {
    BUILDING_MATERIALS("Building Materials"),
    ELECTRICAL_PLUMBING("Electrical & Plumbing"),
    PHARMACY_OTC("Pharmacy / OTC"),
    FOOD_BEVERAGES("Food & Beverages"),
    GENERAL_PROVISIONS("General Provisions"),
    CUSTOM("Custom")
}

data class BuyerShopConfig(
    val aiAgentEnabled: Boolean = true,
    val safetyStockBuffer: Int = 5,
    val priceFloorLocked: Boolean = true,
    val escalateCreditAndDiscount: Boolean = true,
    val enabledDepartments: Set<StoreDepartment> = setOf(
        StoreDepartment.BUILDING_MATERIALS,
        StoreDepartment.ELECTRICAL_PLUMBING,
        StoreDepartment.PHARMACY_OTC,
        StoreDepartment.FOOD_BEVERAGES,
        StoreDepartment.GENERAL_PROVISIONS
    ),
    val storeTagline: String = "Verified Physical Stock • Direct Depot Prices"
)

data class BuyerChatMessage(
    val id: Long,
    val isBuyer: Boolean,
    val text: String,
    val matchedSkuId: String? = null,
    val suggestedQty: Int = 0,
    val escalated: Boolean = false
)

data class BuyerAgentReply(
    val replyText: String,
    val matchedSkuId: String?,
    val suggestedOrderQty: Int,
    val escalateToOwner: Boolean,
    val escalationReason: String
)

enum class SocialCardFormat(val label: String) {
    STATUS_9_16("9:16 Status / Story"),
    POST_1_1("1:1 Square Post")
}

enum class CaptionLanguage(val label: String) {
    ENGLISH("Professional English"),
    PIDGIN("Nigerian Pidgin")
}

data class ManagerPermissions(
    val viewDashboard: Boolean = true,
    val viewFinancialValues: Boolean = false,
    val viewAuditHistory: Boolean = true,
    val allowCameraAudit: Boolean = true,
    val allowIntakeOcr: Boolean = true,
    val allowPriceUpdates: Boolean = false,
    val allowCounterSales: Boolean = true,
    val viewCreditLedger: Boolean = true,
    val allowWhatsappShare: Boolean = true,
    val allowVoiceAssistant: Boolean = true,
    val allowQuarantineOverride: Boolean = false,
    val updatedByName: String = "Oga Emeka"
) {
    fun canAccessRoute(route: String): Boolean = when (route) {
        "command" -> viewDashboard
        "scan_audit" -> allowCameraAudit
        "intake" -> allowIntakeOcr
        "counter" -> allowCounterSales || viewCreditLedger
        "restock" -> true
        else -> true
    }

    fun firstAllowedRoute(): String {
        val candidates = listOf("command", "scan_audit", "intake", "counter", "restock")
        return candidates.firstOrNull { canAccessRoute(it) } ?: "scan_audit"
    }
}

enum class IndustryTemplate(
    val id: String,
    val displayName: String,
    val shortName: String,
    val depotName: String,
    val defaultGps: String
) {
    BUILDING_MATERIALS(
        id = "building_materials",
        displayName = "Building Materials & Hardware",
        shortName = "Building",
        depotName = "Orile-Iganmu Yard Depot",
        defaultGps = "6.4698° N, 3.3568° E"
    ),
    PHARMACY(
        id = "pharmacy",
        displayName = "Pharmacy & Chemist",
        shortName = "Pharmacy",
        depotName = "Wuse II MedStore Abuja",
        defaultGps = "9.0765° N, 7.4750° E"
    ),
    BEVERAGE(
        id = "beverage",
        displayName = "Beverage Distributor",
        shortName = "Beverages",
        depotName = "Onitsha Main Depot",
        defaultGps = "6.1498° N, 6.7857° E"
    ),
    FMCG(
        id = "fmcg",
        displayName = "FMCG Supermarket",
        shortName = "FMCG",
        depotName = "Ikeja Wholesale Mart",
        defaultGps = "6.6018° N, 3.3515° E"
    );

    companion object {
        fun fromId(id: String?): IndustryTemplate =
            entries.firstOrNull { it.id == id } ?: BUILDING_MATERIALS
    }
}

enum class LedgerEventType(val label: String) {
    OPENING("Opening"),
    AUDIT("Camera Audit"),
    INTAKE("Waybill Intake"),
    SALE("Counter Sale"),
    DAMAGE_WRITEOFF("Damage Write-off")
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    TRANSFER_POS("Transfer / POS"),
    ON_CREDIT("On-Credit"),
    DAMAGE_WRITEOFF("Damaged / Broken")
}

enum class ComplianceStatus(val label: String) {
    CLEARED("Cleared"),
    QUARANTINED("Quarantined for Owner Review")
}

data class StockCountAiResult(
    val detectedItemName: String,
    val matchedSkuHint: String,
    val unitType: String,
    val detectedCount: Int,
    val rowColumnExplanation: String,
    val confidenceScore: Int,
    val lightingOrObstructionFlag: Boolean,
    val obstructionNote: String
)

data class WaybillOcrResult(
    val supplierName: String,
    val waybillNumber: String,
    val itemDescription: String,
    val quantity: Int,
    val unitType: String,
    val unitCostNaira: Double,
    val batchNumber: String,
    val expiryDateIso: String,
    val nafdacNumber: String,
    val sonStandard: String,
    val complianceFormatWarning: String,
    val ocrConfidence: Int
)

sealed interface AiOperationState<out T> {
    data object Idle : AiOperationState<Nothing>
    data object Loading : AiOperationState<Nothing>
    data class Success<T>(val data: T, val modelUsed: String) : AiOperationState<T>
    data class Error(val message: String) : AiOperationState<Nothing>
}

enum class SupplierTier(val label: String) {
    PREFERRED("Preferred"),
    RELIABLE("Reliable"),
    AT_RISK("At Risk")
}

enum class SupplierSortOrder(val label: String) {
    RELIABILITY_DESC("Highest Score"),
    DELIVERY_SPEED_DESC("Fastest Delivery"),
    INVOICE_ACCURACY_DESC("Invoice Accuracy")
}

data class SupplierReliabilitySummary(
    val supplierName: String,
    val overallScore: Int,
    val deliverySpeedScore: Int,
    val invoiceAccuracyScore: Int,
    val onTimePercent: Int,
    val avgDeliveryHours: Int,
    val invoiceAccuracyPercent: Int,
    val totalDeliveries: Int,
    val clearedDeliveries: Int,
    val tier: SupplierTier,
    val lastDeliveryTimestampMs: Long
)

data class SupplierAiEvaluation(
    val supplierName: String,
    val recommendedAction: String,
    val deliveryAssessment: String,
    val invoiceAssessment: String,
    val calibrationNote: String
)

enum class BillingCycle(val label: String, val shortSuffix: String) {
    MONTHLY("Monthly", "/ mo"),
    QUARTERLY("Quarterly • Save 15%", "/ qtr")
}

enum class SubscriptionPlanId(val displayName: String, val badgeLabel: String) {
    TRIAL("14-Day Free Trial", "Trial"),
    STARTER("Starter Plan", "Starter"),
    GROWTH("Growth Plan", "Growth"),
    MULTI_BRANCH("Multi-Branch / Wholesale", "Multi-Branch")
}

enum class PlanCheckoutMethod(val label: String, val detail: String) {
    BANK_TRANSFER("Bank Transfer (Naira)", "Instant Naira bank transfer activation"),
    CARD("Card Activation", "Verve, Mastercard, or Visa Naira card")
}

data class SubscriptionUiState(
    val activePlan: SubscriptionPlanId = SubscriptionPlanId.TRIAL,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val trialDaysRemaining: Int = 14,
    val lastPaymentMethod: PlanCheckoutMethod? = null,
    val activatedAtMs: Long? = null
)

data class ComingSoonFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val planTierLabel: String,
    val notifiedByUser: Boolean,
    val voteCount: Int
)
